#!/usr/bin/env bash
# Checklist 4.0 automatizado con Maestro (maestro/, F14). Guía para José: maestro/README.md.
#
#   .claude/tools/checklist-auto.sh [--device <serial>] [--apk <ruta>] [--no-install] [--clean]
#                                   [--include-tags auto,s2,…] [--flows <ruta>]
#
# Por orden:
#   1. Instala la build de los testers: `staging -PpreAsPro` (com.hitbosss, firma de release, contra PRE, sin
#      DEV_HOOKS). --apk <ruta> instala ese APK en su lugar; --no-install usa lo que haya. Nunca desinstala nada: si
#      el móvil tiene com.hitbosss con otra firma, para y lo dice.
#   2. Comprueba que el dispositivo tiene red y que https://pre.api.hitbosss.com/api/config responde.
#   3. Pone la app en español mientras dura (los recorridos buscan textos en español; `set-app-locales` es de
#      Android 13+) y apunta sus permisos. --clean borra antes los datos de la app (se pierde la sesión).
#   4. Lanza `maestro test` con salida JUnit y capturas en build/checklist-auto/<fecha>/maestro/.
#   5. Al salir (también si se corta): devuelve el idioma y los permisos de la app como estaban y borra de los logs
#      de Maestro el valor de MAESTRO_EMAIL, MAESTRO_PASSWORD y MAESTRO_GOOGLE_ACCOUNT.
#   6. Escribe build/checklist-auto/<fecha>/informe.md: una fila por punto del checklist (✅ ❌ ⏭ 👤).
#
# Etiquetas: por defecto solo `auto` (lectura). `write` escribe en PRE y solo entra pidiéndola (--include-tags write)
# y con permiso de José. La sesión: si la app ya está dentro, se usa; si no, en un móvil físico se entra con Google
# (MAESTRO_GOOGLE_ACCOUNT elige la cuenta) o con MAESTRO_EMAIL/MAESTRO_PASSWORD; en el emulador hay que entrar a mano
# antes. Las credenciales van como variables de entorno (Maestro lee solas las MAESTRO_*), nunca como argumentos.
set -uo pipefail
export MAESTRO_CLI_NO_ANALYTICS=1

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADB="${ADB:-$HOME/Library/Android/sdk/platform-tools/adb}"
PKG="com.hitbosss"
PRE_CONFIG="https://pre.api.hitbosss.com/api/config"
DEVICE="" APK="" INSTALL=1 CLEAN=0 TAGS="auto" FLOWS=""

die() { echo "✖ $1" >&2; exit "${2:-1}"; }
while [[ $# -gt 0 ]]; do
  case "$1" in
    --device) DEVICE="$2"; shift 2 ;;
    --apk) APK="$2"; shift 2 ;;
    --no-install) INSTALL=0; shift ;;
    --clean) CLEAN=1; shift ;;
    --include-tags) TAGS="$2"; shift 2 ;;
    --flows) FLOWS="$2"; shift 2 ;;  # un recorrido suelto (.yaml)
    -h|--help) sed -n '2,22p' "$0"; exit 0 ;;
    *) die "Opción desconocida: $1 (mira --help)" 2 ;;
  esac
done
command -v maestro >/dev/null || die "Falta Maestro: brew install mobile-dev-inc/tap/maestro" 2
[[ -x "$ADB" ]] || die "No encuentro adb en $ADB" 2
# Con --flows <fichero>, Maestro no aplica el filtro de etiquetas: se comprueba aquí. El recorrido tiene que llevar
# alguna de TAGS, y si es `write` o `partial`, esa etiqueta tiene que estar pedida.
if [[ -n "$FLOWS" ]]; then
  [[ -f "$FLOWS" && "$FLOWS" == *.yaml ]] || die "--flows es un recorrido suelto (.yaml): $FLOWS" 2
  python3 -B - "$ROOT/.claude/tools" "$FLOWS" "$TAGS" <<'PY' || die "El recorrido $FLOWS no entra con las etiquetas «${TAGS}»" 2
import sys
sys.path.insert(0, sys.argv[1])
from checklist_report import flow_tags
tags, wanted = set(flow_tags(sys.argv[2])), {t.strip() for t in sys.argv[3].split(",") if t.strip()}
blocked = [t for t in ("write", "partial") if t in tags and t not in wanted]
if blocked or not (tags & wanted):
    print(f"Etiquetas del recorrido: {', '.join(sorted(tags)) or '—'}; pedidas: {', '.join(sorted(wanted))}", file=sys.stderr)
    sys.exit(1)
PY
fi

# Dispositivo: el pedido, o el único conectado.
if [[ -z "$DEVICE" ]]; then
  DEVICES=($("$ADB" devices | awk 'NR>1 && $2=="device" {print $1}'))
  [[ ${#DEVICES[@]} -eq 1 ]] || die "Hay ${#DEVICES[@]} dispositivos listos; elige uno con --device (adb devices)" 2
  DEVICE="${DEVICES[0]}"
fi
export ANDROID_SERIAL="$DEVICE"
[[ "$("$ADB" get-state 2>/dev/null)" == "device" ]] || die "$DEVICE no está listo (¿depuración USB autorizada?)" 2
QEMU="$("$ADB" shell 'getprop ro.kernel.qemu; getprop ro.boot.qemu' | tr -d '\r\n')"
if [[ "$QEMU" == *1* ]]; then KIND="emulador"; else KIND="móvil"; fi
MODEL="$("$ADB" shell getprop ro.product.model | tr -d '\r')"
echo "▶ Dispositivo: $DEVICE ($KIND, $MODEL)"

# 1. Build.
if [[ $INSTALL -eq 1 ]]; then
  if [[ -z "$APK" ]]; then
    [[ -f "$ROOT/keystore.properties" ]] || die "Sin keystore.properties no sale com.hitbosss con firma de release (preAsPro)" 2
    LOG="$(mktemp "${TMPDIR:-/tmp/}checklist-build.XXXXXX")"
    echo "▶ Compilando staging -PpreAsPro (log: $LOG)…"
    "$ROOT/.claude/tools/gw" :app:assembleStaging -PpreAsPro --max-workers=2 -Pkotlin.daemon.jvmargs=-Xmx3g >"$LOG" 2>&1 \
      || die "Falló la compilación: mira $LOG"
    APK="$ROOT/app/build/outputs/apk/staging/app-staging.apk"
  fi
  [[ -f "$APK" ]] || die "No existe el APK $APK" 2
  echo "▶ Instalando $(basename "$APK")…"
  OUT="$("$ADB" install -r "$APK" 2>&1)"
  if [[ "$OUT" == *INSTALL_FAILED_UPDATE_INCOMPATIBLE* ]]; then
    die "El dispositivo tiene $PKG con otra firma (p. ej. la de Play o una build debug). Este script no desinstala nada: desinstálala a mano (se pierden sus datos) y vuelve a lanzarlo." 3
  fi
  [[ "$OUT" == *Success* ]] || die "No se pudo instalar: $OUT"
fi
"$ADB" shell pm path "$PKG" >/dev/null 2>&1 || die "$PKG no está instalada en $DEVICE" 2
VERSION="$("$ADB" shell dumpsys package "$PKG" | sed -n 's/.*versionName=//p' | head -1 | tr -d '\r')"

# 2. Red.
"$ADB" shell dumpsys connectivity 2>/dev/null | grep -q VALIDATED || die "$DEVICE no tiene internet" 2
CODE="$(curl -s -m 20 -o /dev/null -w '%{http_code}' "$PRE_CONFIG")"
[[ "$CODE" == "200" ]] || die "PRE no responde ($PRE_CONFIG → $CODE)" 2
echo "▶ Red OK; PRE responde."

# 3. Idioma, permisos y, si se pide, datos limpios. Lo que se toca se deja como estaba al salir (trap EXIT).
RUN="$ROOT/build/checklist-auto/$(date +%Y-%m-%d_%H%M%S)"
mkdir -p "$RUN"
PREV_LOCALES="$("$ADB" shell cmd locale get-app-locales "$PKG" 2>/dev/null | sed -n 's/.*are \[\(.*\)\].*/\1/p' | tr -d '\r ')"
# Permisos de ejecución de la app («nombre granted=true|false»), para devolverlos tal cual: los recorridos abren la
# app con `permissions: all: unset` (Maestro no concede nada, pero sí revoca), y un tester no debe perder los suyos.
PERMS="$("$ADB" shell dumpsys package "$PKG" | tr -d '\r' | awk '
  /runtime permissions:/ {on=1; ind=match($0,/[^ ]/); next}
  on { if (match($0,/[^ ]/) <= ind) {on=0; next}
       if ($1 ~ /:$/) { name=$1; sub(/:$/,"",name); g=$2; sub(/,$/,"",g); print name, g } }' | sort -u)"
restore_state() {
  if [[ -n "$PREV_LOCALES" ]]; then
    "$ADB" shell cmd locale set-app-locales "$PKG" --locales "$PREV_LOCALES" >/dev/null 2>&1
  else
    "$ADB" shell cmd locale set-app-locales "$PKG" >/dev/null 2>&1
  fi
  local name granted
  while read -r name granted; do
    [[ -n "$name" ]] || continue
    if [[ "$granted" == "granted=true" ]]; then
      "$ADB" shell pm grant "$PKG" "$name" </dev/null >/dev/null 2>&1  # sin stdin: adb se comería el resto de la lista
    else
      "$ADB" shell pm revoke "$PKG" "$name" </dev/null >/dev/null 2>&1
    fi
  done <<<"$PERMS"
  # Sin credenciales en lo que queda en disco: Maestro vuelca el entorno MAESTRO_* y lo tecleado en sus logs. También
  # su forma escapada en JSON. Va en el trap para que se haga aunque el script se corte.
  python3 -I - "$RUN" <<'PY'
import json, os, sys
secrets = [os.environ.get(k, "") for k in ("MAESTRO_PASSWORD", "MAESTRO_EMAIL", "MAESTRO_GOOGLE_ACCOUNT")]
forms = set()
for s in secrets:
    if len(s) >= 3:
        forms.update({s, json.dumps(s)[1:-1], json.dumps(s, ensure_ascii=False)[1:-1]})
for d, _, files in os.walk(sys.argv[1]):
    for f in files:
        if not forms or not f.endswith((".json", ".log", ".txt", ".xml", ".md", ".html")):
            continue
        p = os.path.join(d, f)
        data = open(p, encoding="utf-8", errors="surrogateescape").read()
        new = data
        for s in sorted(forms, key=len, reverse=True):
            new = new.replace(s, "«oculto»")
        if new != data:
            open(p, "w", encoding="utf-8", errors="surrogateescape").write(new)
PY
}
trap restore_state EXIT
if [[ $CLEAN -eq 1 ]]; then
  echo "▶ --clean: borrando los datos de la app (se cierra la sesión)…"
  "$ADB" shell pm clear "$PKG" >/dev/null
fi
"$ADB" shell cmd locale set-app-locales "$PKG" --locales es-ES >/dev/null 2>&1

# 4. Maestro. Google solo en un móvil físico (en el emulador no hay cuenta y no se pulsa).
if [[ "$KIND" == "móvil" ]]; then export MAESTRO_HB_GOOGLE=1; else unset MAESTRO_HB_GOOGLE; fi
EXCLUDE=()
[[ ",$TAGS," == *",write,"* ]] || EXCLUDE=(--exclude-tags write)
TARGET="${FLOWS:-$ROOT/maestro}"
echo "▶ maestro test (etiquetas: $TAGS) → $RUN"
(cd "$ROOT" && maestro --device "$DEVICE" test \
  --include-tags "$TAGS" ${EXCLUDE[@]+"${EXCLUDE[@]}"} \
  --format junit --output "$RUN/junit.xml" \
  --debug-output "$RUN/maestro" --flatten-debug-output \
  "$TARGET") 2>&1 | grep -v '^WARNING' | tee "$RUN/maestro-salida.txt"

# 5. Las credenciales se borran de los logs en restore_state (trap EXIT).
[[ -s "$RUN/junit.xml" ]] || die "Maestro no llegó a ejecutarse (no hay $RUN/junit.xml): mira $RUN/maestro-salida.txt"

# 6. Informe.
python3 "$ROOT/.claude/tools/checklist_report.py" \
  --checklist "$ROOT/docs/checklist-pruebas-4.0.md" --flows "$ROOT/maestro/flows" \
  --junit "$RUN/junit.xml" --debug "$RUN/maestro" --out "$RUN/informe.md" \
  --title "$(date '+%Y-%m-%d %H:%M') · $KIND $MODEL ($DEVICE) · $PKG $VERSION · etiquetas: $TAGS"
