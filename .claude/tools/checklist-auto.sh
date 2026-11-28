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
#      Android 13+) y apunta sus permisos y lo que algún recorrido toca del sistema (wifi, datos, letra, giro).
#      --clean borra antes los datos de la app (se pierde la sesión).
#   4. Elige los recorridos por etiquetas (checklist_report.py select) y los lanza por número de punto: primero, en una
#      sola pasada de `maestro test`, los normales; luego, uno a uno, los que llevan una etiqueta `adb-…`, con su
#      preparación antes y su vuelta atrás después (adb-sesion: volver a abrir la sesión; adb-sin-red: wifi y datos;
#      adb-letra: letra grande; adb-giro: giro automático; adb-idioma: español; adb-permisos: volver a preguntar).
#   5. Al salir (también si se corta): devuelve idioma, permisos, wifi, datos, letra y giro como estaban y borra de los
#      logs de Maestro el valor de MAESTRO_EMAIL, MAESTRO_PASSWORD y MAESTRO_GOOGLE_ACCOUNT.
#   6. Escribe build/checklist-auto/<fecha>/informe.md: una fila por punto del checklist (✅ ❌ ⏭ 👤).
#
# Etiquetas: por defecto solo `auto` (lectura). `write` escribe en PRE y solo entra pidiéndola (--include-tags write)
# y con permiso de José; `partial` (necesita algo del entorno), igual. La sesión: si la app ya está dentro, se usa; si
# no, en un móvil físico se entra con Google (MAESTRO_GOOGLE_ACCOUNT elige la cuenta) o con
# MAESTRO_EMAIL/MAESTRO_PASSWORD; en el emulador hay que entrar a mano antes, salvo con una build de desarrollo
# (debuggable, con DEV_HOOKS): ahí el script abre la sesión con dev-login.sh cuando hace falta (--clean y adb-sesion).
# Las credenciales van como variables de entorno (Maestro lee solas las MAESTRO_*), nunca como argumentos.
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
    -h|--help) sed -n '2,28p' "$0"; exit 0 ;;
    *) die "Opción desconocida: $1 (mira --help)" 2 ;;
  esac
done
command -v maestro >/dev/null || die "Falta Maestro: brew install mobile-dev-inc/tap/maestro" 2
[[ -x "$ADB" ]] || die "No encuentro adb en $ADB" 2
# Recorridos que entran, por número de punto («id<TAB>ruta<TAB>etiquetas»). Con --flows <fichero>, el recorrido
# tiene que llevar alguna de TAGS, y si es `write` o `partial`, esa etiqueta tiene que estar pedida.
TARGET="${FLOWS:-$ROOT/maestro/flows}"
if [[ -n "$FLOWS" ]]; then
  [[ -f "$FLOWS" && "$FLOWS" == *.yaml ]] || die "--flows es un recorrido suelto (.yaml): $FLOWS" 2
fi
SELECTED="$(python3 -B "$ROOT/.claude/tools/checklist_report.py" select --flows "$TARGET" --tags "$TAGS")" \
  || die "No se pudieron leer los recorridos de $TARGET" 2
if [[ -z "$SELECTED" ]]; then
  [[ -n "$FLOWS" ]] && die "El recorrido $FLOWS no entra con las etiquetas «${TAGS}» (write y partial hay que pedirlas)" 2
  die "Ningún recorrido lleva las etiquetas «${TAGS}»" 2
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
# Una red conectada y validada (las líneas NetworkAgentInfo; en las de NetworkRequest «VALIDATED» sale siempre).
has_internet() { "$ADB" shell dumpsys connectivity 2>/dev/null | grep "NetworkAgentInfo{" | grep -q VALIDATED; }
has_internet || die "$DEVICE no tiene internet" 2
CODE="$(curl -s -m 20 -o /dev/null -w '%{http_code}' "$PRE_CONFIG")"
[[ "$CODE" == "200" ]] || die "PRE no responde ($PRE_CONFIG → $CODE)" 2
echo "▶ Red OK; PRE responde."

# 3. Idioma, permisos y, si se pide, datos limpios. Lo que se toca se deja como estaba al salir (trap EXIT).
RUN="$ROOT/build/checklist-auto/$(date +%Y-%m-%d_%H%M%S)"
mkdir -p "$RUN"
sys_get() { "$ADB" shell settings get "$1" "$2" 2>/dev/null | tr -d '\r'; }
# Permisos de ejecución de la app, una línea «nombre granted=true|false marcas», con las marcas que pone quien
# responde al diálogo (USER_SET, USER_FIXED, ONE_TIME; «-» si ninguna). Los recorridos abren la app con
# `permissions: all: unset` (Maestro no concede nada, pero sí revoca) y 2.5 borra las marcas de la ubicación: un
# tester no debe perder lo suyo.
read_perms() {
  "$ADB" shell dumpsys package "$PKG" | tr -d '\r' | awk '
    /runtime permissions:/ {on=1; ind=match($0,/[^ ]/); next}
    on { if (match($0,/[^ ]/) <= ind) {on=0; next}
         if ($1 ~ /:$/) {
           name=$1; sub(/:$/,"",name); g=$2; sub(/,$/,"",g); f=""
           if ($0 ~ /USER_SET/) f=f "USER_SET,"
           if ($0 ~ /USER_FIXED/) f=f "USER_FIXED,"
           if ($0 ~ /ONE_TIME/) f=f "ONE_TIME,"
           sub(/,$/,"",f); if (f=="") f="-"
           print name, g, f } }' | sort -u
}
read_locales() { "$ADB" shell cmd locale get-app-locales "$PKG" 2>/dev/null | sed -n 's/.*are \[\(.*\)\].*/\1/p' | tr -d '\r '; }
# «Lo de antes» se guarda en disco al empezar y se borra al devolverlo todo: si el script muere sin trap (SIGKILL,
# cable fuera), la pasada siguiente lo encuentra y devuelve lo de entonces, no lo que dejó la pasada cortada.
STATE="$ROOT/build/checklist-auto/.estado-previo-$(printf '%s' "$DEVICE" | tr -c 'A-Za-z0-9._-' '_')"
if [[ -f "$STATE" ]]; then
  echo "⚠ Una pasada anterior no llegó a devolver el móvil como estaba: uso lo que apuntó entonces ($STATE)." >&2
  # shellcheck disable=SC1090
  source "$STATE"
else
  PREV_LOCALES="$(read_locales)"
  PERMS="$(read_perms)"
  PREV_WIFI="$(sys_get global wifi_on)" PREV_DATA="$(sys_get global mobile_data)"
  PREV_FONT="$(sys_get system font_scale)" PREV_ACC_ROT="$(sys_get system accelerometer_rotation)"
  PREV_USER_ROT="$(sys_get system user_rotation)"
  for v in PREV_LOCALES PERMS PREV_WIFI PREV_DATA PREV_FONT PREV_ACC_ROT PREV_USER_ROT; do
    printf '%s=%q\n' "$v" "${!v}"
  done >"$STATE"
fi
# Devolver un ajuste: con «null» (no estaba puesto) se borra, para que el sistema vuelva a su valor por defecto.
sys_put() {
  if [[ -z "$3" || "$3" == "null" ]]; then
    "$ADB" shell settings delete "$1" "$2" </dev/null >/dev/null 2>&1
  else
    "$ADB" shell settings put "$1" "$2" "$3" </dev/null >/dev/null 2>&1
  fi
}
on_off() { [[ -z "$1" || "$1" == "null" || "$1" == "0" ]] && echo 0 || echo 1; }
restore_network() {
  if [[ "$(on_off "$PREV_WIFI")" == "0" ]]; then "$ADB" shell svc wifi disable; else "$ADB" shell svc wifi enable; fi </dev/null >/dev/null 2>&1
  if [[ "$(on_off "$PREV_DATA")" == "0" ]]; then "$ADB" shell svc data disable; else "$ADB" shell svc data enable; fi </dev/null >/dev/null 2>&1
}
restore_perms() {
  local name granted flags perm_flags
  while read -r name granted flags; do
    [[ -n "$name" ]] || continue
    if [[ "$granted" == "granted=true" ]]; then
      "$ADB" shell pm grant "$PKG" "$name" </dev/null >/dev/null 2>&1  # sin stdin: adb se comería el resto de la lista
    else
      "$ADB" shell pm revoke "$PKG" "$name" </dev/null >/dev/null 2>&1
    fi
    # `pm` sabe poner y quitar user-set y user-fixed; ONE_TIME («solo esta vez») no se puede poner desde adb.
    "$ADB" shell pm clear-permission-flags "$PKG" "$name" user-set user-fixed </dev/null >/dev/null 2>&1
    perm_flags=()
    [[ "$flags" == *USER_SET* ]] && perm_flags+=(user-set)
    [[ "$flags" == *USER_FIXED* ]] && perm_flags+=(user-fixed)
    if [[ ${#perm_flags[@]} -gt 0 ]]; then
      "$ADB" shell pm set-permission-flags "$PKG" "$name" "${perm_flags[@]}" </dev/null >/dev/null 2>&1
    fi
  done <<<"$PERMS"
}
# ¿Sigue la app con sesión? Se abre y se lee la pantalla con uiautomator: la barra (Perfil) o la bienvenida.
check_session() {
  "$ADB" shell am start -S -n "$PKG/.MainActivity" </dev/null >/dev/null 2>&1  # -S: de cero, en el Ranking
  local xml="" i
  for i in 1 2 3 4 5 6; do
    sleep 4
    xml="$("$ADB" shell 'uiautomator dump /sdcard/hb-sesion.xml >/dev/null 2>&1 && cat /sdcard/hb-sesion.xml; rm -f /sdcard/hb-sesion.xml' 2>/dev/null)"
    grep -qiE 'text="(perfil|profile)"' <<<"$xml" && return 0
    grep -qiE 'text="(crear cuenta|create account)"' <<<"$xml" && break
  done
  echo "✖ La app se ha quedado sin sesión: entra de nuevo antes de la próxima pasada." >&2
  return 1
}
# Lo devuelve todo y luego lo comprueba leyéndolo otra vez. Lo que no cuadre (o si adb ya no responde), se dice.
FAILED_RESTORE=0
no_one_time() { local f="${1//ONE_TIME/}"; f="${f//,,/,}"; f="${f#,}"; f="${f%,}"; echo "${f:--}"; }
warn_restore() { echo "✖ No he podido devolver $1 (estaba en «$2», ahora «$3»): ponlo a mano." >&2; FAILED_RESTORE=1; }
restore_state() {
  set +e
  if [[ "$("$ADB" get-state 2>/dev/null)" != "device" ]]; then
    echo "✖ $DEVICE ya no responde: no he podido devolver idioma, permisos, wifi, datos, letra ni giro." >&2
    echo "  Lo de antes queda en $STATE; la próxima pasada en este dispositivo lo devolverá." >&2
  else
    restore_network
    "$ADB" shell pm path "$PKG" >/dev/null 2>&1 && check_session
    sys_put system font_scale "$PREV_FONT"
    sys_put system accelerometer_rotation "$PREV_ACC_ROT"
    sys_put system user_rotation "$PREV_USER_ROT"
    if [[ -n "$PREV_LOCALES" ]]; then
      "$ADB" shell cmd locale set-app-locales "$PKG" --locales "$PREV_LOCALES" >/dev/null 2>&1
    else
      "$ADB" shell cmd locale set-app-locales "$PKG" >/dev/null 2>&1
    fi
    restore_perms
    sleep 3  # svc wifi/data tarda un poco en reflejarse en los ajustes
    local cur
    cur="$(sys_get global wifi_on)"; [[ "$(on_off "$cur")" == "$(on_off "$PREV_WIFI")" ]] || warn_restore "el wifi" "$PREV_WIFI" "$cur"
    cur="$(sys_get global mobile_data)"; [[ "$(on_off "$cur")" == "$(on_off "$PREV_DATA")" ]] || warn_restore "los datos móviles" "$PREV_DATA" "$cur"
    local key prev
    for key in font_scale accelerometer_rotation user_rotation; do
      case "$key" in font_scale) prev="$PREV_FONT" ;; accelerometer_rotation) prev="$PREV_ACC_ROT" ;; *) prev="$PREV_USER_ROT" ;; esac
      cur="$(sys_get system "$key")"
      [[ "$cur" == "$prev" || ( "$prev" == "null" && -z "$cur" ) || ( -z "$prev" && "$cur" == "null" ) ]] \
        || warn_restore "system/$key" "$prev" "$cur"
    done
    cur="$(read_locales)"; [[ "$cur" == "$PREV_LOCALES" ]] || warn_restore "el idioma de la app" "${PREV_LOCALES:-el del sistema}" "${cur:-el del sistema}"
    # Permisos: concedido y marcas user-set/user-fixed. ONE_TIME no se puede devolver: si estaba, se avisa.
    local now name granted flags n_granted n_flags
    now="$(read_perms)"
    while read -r name granted flags; do
      [[ -n "$name" ]] || continue
      read -r _ n_granted n_flags <<<"$(grep "^$name " <<<"$now")"
      [[ "$n_granted" == "$granted" && "$(no_one_time "$n_flags")" == "$(no_one_time "$flags")" ]] \
        || warn_restore "el permiso $name" "$granted $flags" "${n_granted:-?} ${n_flags:-?}"
      [[ "$flags" == *ONE_TIME* ]] && echo "⚠ $name estaba concedido «solo esta vez»: adb no puede volver a marcarlo así; queda como concedido normal." >&2
    done <<<"$PERMS"
    [[ $FAILED_RESTORE -eq 0 ]] && rm -f "$STATE"
  fi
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
# Emulador con una build de desarrollo (debuggable, con DEV_HOOKS): la sesión se puede abrir sin interfaz con
# dev-login.sh (usuario de pruebas del API local). Es lo que permite cerrar la sesión en el emulador (adb-sesion).
DEV_RELOGIN=0
if [[ "$KIND" == "emulador" ]] && "$ADB" shell dumpsys package "$PKG" | grep -q "pkgFlags=.*DEBUGGABLE" \
  && [[ -x "$ROOT/.claude/tools/dev-login.sh" ]]; then
  DEV_RELOGIN=1
fi
dev_relogin() {
  [[ $DEV_RELOGIN -eq 1 ]] || return 0
  "$ROOT/.claude/tools/dev-login.sh" >/dev/null 2>&1 || echo "  ✖ dev-login.sh no pudo abrir la sesión" >&2
  sleep 8
}
if [[ $CLEAN -eq 1 ]]; then
  echo "▶ --clean: borrando los datos de la app (se cierra la sesión)…"
  "$ADB" shell pm clear "$PKG" >/dev/null
fi
"$ADB" shell cmd locale set-app-locales "$PKG" --locales es-ES >/dev/null 2>&1
[[ $CLEAN -eq 1 ]] && dev_relogin

# 4. Maestro. Google solo en un móvil físico (en el emulador no hay cuenta y no se pulsa).
if [[ "$KIND" == "móvil" ]]; then export MAESTRO_HB_GOOGLE=1; else unset MAESTRO_HB_GOOGLE; fi
if [[ $DEV_RELOGIN -eq 1 ]]; then export MAESTRO_HB_DEV_RELOGIN=1; else unset MAESTRO_HB_DEV_RELOGIN; fi
export MAESTRO_HB_VERSION="$VERSION"
MAIN=() APARTE=()
while IFS=$'\t' read -r _id path tags; do
  if [[ ",$tags," == *",adb-"* ]]; then APARTE+=("$path|$tags"); else MAIN+=("$path"); fi
done <<<"$SELECTED"
echo "▶ $(( ${#MAIN[@]} + ${#APARTE[@]} )) recorridos (etiquetas: $TAGS): ${#MAIN[@]} en la pasada principal y ${#APARTE[@]} aparte → $RUN"
run_maestro() {  # run_maestro <junit> <config o ""> <objetivo>
  local cfg=()
  [[ -n "$2" ]] && cfg=(--config "$2")
  (cd "$ROOT" && maestro --device "$DEVICE" test ${cfg[@]+"${cfg[@]}"} \
    --format junit --output "$1" \
    --debug-output "$RUN/maestro" --flatten-debug-output \
    "$3") 2>&1 | grep -v '^WARNING' | tee -a "$RUN/maestro-salida.txt"
}
# Pasada principal: un config con justo esos recorridos y en orden de punto (sin él, Maestro los lanza en cualquier
# orden; 1.6 tiene que ir el primero).
if [[ ${#MAIN[@]} -gt 0 ]]; then
  {
    echo "flows:"
    for f in "${MAIN[@]}"; do echo "  - \"${f#$ROOT/maestro/}\""; done
    echo "executionOrder:"
    echo "  continueOnFailure: true"
    echo "  flowsOrder:"
    for f in "${MAIN[@]}"; do echo "    - \"$(basename "$f" .yaml)\""; done
  } >"$RUN/config.yaml"
  run_maestro "$RUN/junit-principal.xml" "$RUN/config.yaml" "$ROOT/maestro"
fi
# Recorridos aparte, uno a uno, con lo que prepara cada etiqueta adb-… antes y lo que deshace después.
aparte_setup() {
  case "$1" in
    adb-sin-red) "$ADB" shell svc wifi disable; "$ADB" shell svc data disable; sleep 3 ;;
    adb-letra) "$ADB" shell settings put system font_scale 1.3 ;;
    adb-permisos)  # Como si nunca se hubiera respondido: Android deja de preguntar tras dos «No».
      for perm in ACCESS_COARSE_LOCATION ACCESS_FINE_LOCATION; do
        "$ADB" shell pm clear-permission-flags "$PKG" "android.permission.$perm" user-set user-fixed
      done ;;
  esac </dev/null >/dev/null 2>&1
}
aparte_teardown() {
  case "$1" in
    adb-sin-red)
      restore_network
      for _ in $(seq 1 20); do has_internet && break; sleep 2; done
      has_internet || echo "  ✖ $DEVICE no ha recuperado internet" >&2 ;;
    adb-letra) sys_put system font_scale "$PREV_FONT" ;;
    adb-giro) sys_put system accelerometer_rotation "$PREV_ACC_ROT"; sys_put system user_rotation "$PREV_USER_ROT" ;;
    adb-idioma) "$ADB" shell cmd locale set-app-locales "$PKG" --locales es-ES </dev/null >/dev/null 2>&1 ;;
    adb-sesion) dev_relogin ;;
  esac
}
# Sin cable no se apaga la red: adb va por esa misma red (IP:puerto o _adb-tls-connect) y se perdería el móvil.
WIRELESS=0
[[ "$DEVICE" == *:* || "$DEVICE" == *_adb-tls-connect* ]] && WIRELESS=1
for entry in ${APARTE[@]+"${APARTE[@]}"}; do
  path="${entry%%|*}" tags="${entry#*|}" name="$(basename "${entry%%|*}" .yaml)"
  adb_tags=($(tr ',' '\n' <<<"$tags" | grep '^adb-'))
  if [[ $WIRELESS -eq 1 && ",$tags," == *",adb-sin-red,"* ]]; then
    echo "▶ Omitido: $name (adb por wifi: apagar la red cortaría la conexión con el móvil; conéctalo por USB)"
    printf '%s\t%s\n' "$name" "Omitido: el móvil está conectado por wifi y apagar la red cortaría adb; conéctalo por USB" >>"$RUN/omitidos.txt"
    continue
  fi
  echo "▶ Aparte: $name (${adb_tags[*]})"
  for t in "${adb_tags[@]}"; do aparte_setup "$t"; done
  run_maestro "$RUN/junit-$name.xml" "" "$path"
  for t in "${adb_tags[@]}"; do aparte_teardown "$t"; done
done

# 5. Las credenciales se borran de los logs en restore_state (trap EXIT).
shopt -s nullglob
JUNITS=("$RUN"/junit-*.xml)
shopt -u nullglob
if [[ ${#JUNITS[@]} -eq 0 || ! -s "${JUNITS[0]}" ]]; then
  [[ -s "$RUN/omitidos.txt" ]] || die "Maestro no llegó a ejecutarse (no hay $RUN/junit-*.xml): mira $RUN/maestro-salida.txt"
fi

# 6. Informe.
python3 "$ROOT/.claude/tools/checklist_report.py" \
  --checklist "$ROOT/docs/checklist-pruebas-4.0.md" --flows "$ROOT/maestro/flows" \
  --junit ${JUNITS[@]+"${JUNITS[@]}"} --omitted "$RUN/omitidos.txt" --debug "$RUN/maestro" --out "$RUN/informe.md" \
  --title "$(date '+%Y-%m-%d %H:%M') · $KIND $MODEL ($DEVICE) · $PKG $VERSION · etiquetas: $TAGS"
