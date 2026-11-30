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
#      adb-letra: letra grande; adb-giro: giro automático; adb-idioma: español; adb-permisos y adb-camara: volver a
#      preguntar la ubicación, o la cámara y el micro; adb-avion: modo avión como estaba).
#      Antes de la pasada y de cada recorrido aparte: cierra cualquier diálogo de permisos (permissioncontroller),
#      despierta la pantalla y comprueba que no está bloqueado (si lo está, para con aviso en vez de encadenar fallos).
#      Mantiene la pantalla encendida (svc power stayon + screen_off_timeout) y avisa si el móvil no lo respeta.
#   5. Al salir (también si se corta): devuelve idioma, permisos, modo avión, wifi, datos, letra, giro, «pantalla
#      siempre encendida» y apagado de pantalla como estaban y
#      borra de los logs de Maestro el valor de MAESTRO_EMAIL, MAESTRO_PASSWORD y MAESTRO_GOOGLE_ACCOUNT.
#   6. Escribe build/checklist-auto/<fecha>/informe.md: una fila por punto del checklist (✅ ❌ ⏭ 👤).
#
# Etiquetas: por defecto solo `auto` (lectura). `write` escribe en PRE y lo deja como estaba: solo entra pidiéndola
# (--include-tags auto,write); `partial` (necesita algo del entorno: cámara, la app recién instalada), igual.
# `ubicacion` (2.5 con permiso: guarda la ubicación del móvil en el perfil, no se puede deshacer), igual. Antes de
# nada mira a qué API va la app instalada (la URL de su BuildConfig, en sus .dex): `write` y `ubicacion` solo contra
# PRE o el API local; `publish` (publica Hits de prueba de verdad: el vídeo va al bucket de S3, que PRE comparte con
# PRO; José lo permite en PRE) solo contra PRE, y ahí entra solo con `write`. Contra PRO, Render, lan o un destino que
# no se pueda leer, se niega a escribir. La sesión: si la app ya
# está dentro, se usa; si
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
    -h|--help) sed -n '2,/^set -uo/{/^set -uo/!p;}' "$0"; exit 0 ;;
    *) die "Opción desconocida: $1 (mira --help)" 2 ;;
  esac
done
command -v maestro >/dev/null || die "Falta Maestro: brew install mobile-dev-inc/tap/maestro" 2
[[ -x "$ADB" ]] || die "No encuentro adb en $ADB" 2
TARGET="${FLOWS:-$ROOT/maestro/flows}"
if [[ -n "$FLOWS" ]]; then
  [[ -f "$FLOWS" && "$FLOWS" == *.yaml ]] || die "--flows es un recorrido suelto (.yaml): $FLOWS" 2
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

# Destino real de la app instalada: la URL del API de su BuildConfig (app/build.gradle.kts), leída de sus .dex.
#   pre  → https://pre.api.hitbosss.com/api/ (staging)       local → http://10.0.2.2:3001/api/ (debug, qaRelease)
#   pro  → https://api.hitbosss.com/api/ (release)           lan   → http://192.168.x.x:3001/api/ (lan)
#   render → https://hitbosss-api.onrender.com/api/ (internal)   desconocido → no se ha podido leer
# Se busca la URL entera, con su /api/: los .dex no llevan las de otros buildTypes.
detect_target() {
  local tmp apk_path dex found=()
  apk_path="$("$ADB" shell pm path "$PKG" 2>/dev/null | tr -d '\r' | sed -n 's/^package://p' | grep 'base\.apk$' | head -1)"
  [[ -n "$apk_path" ]] || { echo desconocido; return; }
  tmp="$(mktemp -d "${TMPDIR:-/tmp/}checklist-apk.XXXXXX")"
  if "$ADB" pull "$apk_path" "$tmp/base.apk" >/dev/null 2>&1; then
    dex="$(unzip -p "$tmp/base.apk" 'classes*.dex' 2>/dev/null | LC_ALL=C grep -aoE 'https://pre\.api\.hitbosss\.com/api/|https://api\.hitbosss\.com/api/|http://10\.0\.2\.2:3001/api/|http://192\.168\.[0-9.]+:3001/api/|https://[a-z0-9.-]*onrender\.com/api/' | sort -u)"
    [[ "$dex" == *"https://pre.api.hitbosss.com/api/"* ]] && found+=(pre)
    grep -qx 'https://api.hitbosss.com/api/' <<<"$dex" && found+=(pro)
    [[ "$dex" == *"http://10.0.2.2:3001/api/"* ]] && found+=(local)
    [[ "$dex" == *"http://192.168."* ]] && found+=(lan)
    [[ "$dex" == *"onrender.com/api/"* ]] && found+=(render)
  fi
  rm -f "$tmp/base.apk"; rmdir "$tmp" 2>/dev/null
  # Una sola URL de API: si sale ninguna o más de una, no se sabe a dónde va.
  if [[ ${#found[@]} -eq 1 ]]; then echo "${found[0]}"; else echo desconocido; fi
}
TARGET_API="$(detect_target)"
echo "▶ Destino de la app instalada: $TARGET_API"
# `write` escribe (y deshace): solo contra PRE o contra el API local. `ubicacion`, igual. `publish` publica Hits de
# prueba de verdad (el vídeo va al bucket de S3 que PRE comparte con PRO; José lo permite en PRE): solo contra PRE,
# nunca contra el API local (§3.2), y entra con `write`. MAESTRO_HB_PUBLISH=1 no se salta nada: solo hace falta
# pedirla si se lanza `publish` sin `write`. PRO, Render, lan o desconocido: el script se niega a escribir.
has_tag() { [[ ",$TAGS," == *",$1,"* ]]; }
if has_tag write || has_tag ubicacion || has_tag publish; then
  case "$TARGET_API" in
    pre|local) ;;
    *) die "La app instalada va contra «$TARGET_API»: los recorridos que escriben (write, ubicacion, publish) solo van contra PRE o el API local" 2 ;;
  esac
fi
PUBLISH=0
if has_tag publish || has_tag write; then
  if [[ "$TARGET_API" == "pre" ]]; then
    PUBLISH=1
  elif has_tag publish; then
    die "publish solo contra PRE (la app instalada va contra «$TARGET_API»: ahí no se publica nunca)" 2
  fi
fi
TAGS_RUN="$TAGS"
[[ $PUBLISH -eq 1 ]] && ! has_tag publish && TAGS_RUN="$TAGS,publish"
if has_tag write && [[ $PUBLISH -eq 0 ]]; then
  echo "▶ Sin publicar: los recorridos publish solo van contra PRE (esta app va contra «$TARGET_API»)."
fi
# Recorridos que entran, por número de punto («id<TAB>ruta<TAB>etiquetas»). Con --flows <fichero>, el recorrido
# tiene que llevar alguna de las etiquetas, y si es `write`, `partial`, `ubicacion` o `publish`, esa tiene que entrar.
SELECTED="$(python3 -B "$ROOT/.claude/tools/checklist_report.py" select --flows "$TARGET" --tags "$TAGS_RUN")" \
  || die "No se pudieron leer los recorridos de $TARGET" 2
if [[ -z "$SELECTED" ]]; then
  [[ -n "$FLOWS" ]] && die "El recorrido $FLOWS no entra con las etiquetas «${TAGS_RUN}» (write, partial, ubicacion y publish hay que pedirlas)" 2
  die "Ningún recorrido lleva las etiquetas «${TAGS_RUN}»" 2
fi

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
  # Un apunte de antes de F14.4 no lleva la pantalla: esa pasada no la tocaba, así que vale la de ahora.
  if [[ -z "${PREV_STAY_ON+x}" ]]; then
    PREV_STAY_ON="$(sys_get global stay_on_while_plugged_in)" PREV_SCREEN_OFF="$(sys_get system screen_off_timeout)"
    printf '%s=%q\n' PREV_STAY_ON "$PREV_STAY_ON" PREV_SCREEN_OFF "$PREV_SCREEN_OFF" >>"$STATE"
  fi
else
  PREV_LOCALES="$(read_locales)"
  PERMS="$(read_perms)"
  PREV_WIFI="$(sys_get global wifi_on)" PREV_DATA="$(sys_get global mobile_data)"
  PREV_FONT="$(sys_get system font_scale)" PREV_ACC_ROT="$(sys_get system accelerometer_rotation)"
  PREV_USER_ROT="$(sys_get system user_rotation)" PREV_AIRPLANE="$(sys_get global airplane_mode_on)"
  PREV_STAY_ON="$(sys_get global stay_on_while_plugged_in)" PREV_SCREEN_OFF="$(sys_get system screen_off_timeout)"
  for v in PREV_LOCALES PERMS PREV_WIFI PREV_DATA PREV_FONT PREV_ACC_ROT PREV_USER_ROT PREV_AIRPLANE PREV_STAY_ON PREV_SCREEN_OFF; do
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
# Pantalla encendida durante la pasada: un móvil que se apaga o se bloquea entre recorridos los hace fallar todos en
# cadena (capturas negras). `svc power stayon true` (stay_on_while_plugged_in, mientras carga) y un apagado de 30 min;
# los dos se devuelven al salir (lo de antes va en el apunte de $STATE, como el resto).
SCREEN_OFF_RUN=1800000
keep_screen_on() {
  "$ADB" shell svc power stayon true </dev/null >/dev/null 2>&1
  "$ADB" shell settings put system screen_off_timeout "$SCREEN_OFF_RUN" </dev/null >/dev/null 2>&1
  local stay off
  stay="$(sys_get global stay_on_while_plugged_in)" off="$(sys_get system screen_off_timeout)"
  if [[ "$(on_off "$stay")" == "0" || "$off" != "$SCREEN_OFF_RUN" ]]; then
    echo "⚠ El móvil no deja mantener la pantalla encendida (stay_on_while_plugged_in=$stay, screen_off_timeout=$off): ponla a mano en Opciones de desarrollador › «Pantalla siempre encendida» o vigila que no se bloquee." >&2
  fi
}
wakefulness() { "$ADB" shell dumpsys power 2>/dev/null | tr -d '\r' | sed -n 's/.*mWakefulness=\([A-Za-z]*\).*/\1/p' | head -1; }
is_locked() {
  "$ADB" shell dumpsys window 2>/dev/null | tr -d '\r' \
    | grep -qE 'isKeyguardShowing=true|mShowingLockscreen=true|mDreamingLockscreen=true'
}
# Cierra cualquier ventana del controlador de permisos de Android (un diálogo que un recorrido dejó abierto tapa todos los
# siguientes): atrás y, si sigue, se para el proceso.
close_permission_dialogs() {
  local i
  for i in 1 2 3; do
    "$ADB" shell dumpsys window 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' | grep -q permissioncontroller || return 0
    if [[ $i -lt 3 ]]; then
      echo "  · Cierro un diálogo de permisos que quedó abierto"
      "$ADB" shell input keyevent KEYCODE_BACK </dev/null >/dev/null 2>&1
    else
      "$ADB" shell am force-stop com.google.android.permissioncontroller </dev/null >/dev/null 2>&1
      "$ADB" shell am force-stop com.android.permissioncontroller </dev/null >/dev/null 2>&1
    fi
    sleep 1
  done
  "$ADB" shell dumpsys window 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp' | grep -q permissioncontroller \
    && echo "  ✖ El diálogo de permisos sigue abierto" >&2
  return 0
}
# Antes de cada tanda: sin diálogos de permisos, pantalla despierta y sin bloqueo. Si la pantalla se había apagado con
# stayon puesto, el móvil no lo respeta (lo dice). Con bloqueo (PIN, patrón, huella) devuelve 1: el que llama se para.
WARNED_SLEEP=0
prepare_device() {
  local wake
  close_permission_dialogs
  wake="$(wakefulness)"
  if [[ -n "$wake" && "$wake" != "Awake" ]]; then
    if [[ "${SCREEN_KEPT_ON:-0}" -eq 1 && $WARNED_SLEEP -eq 0 ]]; then
      echo "⚠ La pantalla estaba apagada ($wake) aunque se pidió mantenerla encendida: el móvil no lo respeta (¿no está cargando por el cable? ¿ahorro de batería?)." >&2
      WARNED_SLEEP=1
    fi
    "$ADB" shell input keyevent KEYCODE_WAKEUP </dev/null >/dev/null 2>&1
    sleep 1
  fi
  # Un bloqueo sin seguridad (deslizar) se quita solo (dismiss-keyguard y, si no basta, la tecla Menú); uno con PIN o
  # patrón, no.
  local i
  for i in 1 2 3 4 5 6; do
    is_locked || break
    case $i in
      1) "$ADB" shell wm dismiss-keyguard </dev/null >/dev/null 2>&1 ;;
      3|5) "$ADB" shell input keyevent KEYCODE_MENU </dev/null >/dev/null 2>&1 ;;
    esac
    sleep 1
  done
  if is_locked; then
    echo "✖ $DEVICE está bloqueado: desbloquéalo (o quita el bloqueo mientras dura la pasada) y vuelve a lanzarlo." >&2
    return 1
  fi
  return 0
}
restore_network() {
  # Modo avión (4.9 lo enciende con setAirplaneMode de Maestro). Antes que wifi y datos: al apagarlo vuelven solos.
  if [[ "$(on_off "${PREV_AIRPLANE:-0}")" == "0" ]]; then
    "$ADB" shell cmd connectivity airplane-mode disable </dev/null >/dev/null 2>&1
  else
    "$ADB" shell cmd connectivity airplane-mode enable </dev/null >/dev/null 2>&1
  fi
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
    if [[ -n "${PREV_STAY_ON+x}" ]]; then
      sys_put global stay_on_while_plugged_in "$PREV_STAY_ON"
      sys_put system screen_off_timeout "$PREV_SCREEN_OFF"
    fi
    if [[ -n "$PREV_LOCALES" ]]; then
      "$ADB" shell cmd locale set-app-locales "$PKG" --locales "$PREV_LOCALES" >/dev/null 2>&1
    else
      "$ADB" shell cmd locale set-app-locales "$PKG" >/dev/null 2>&1
    fi
    restore_perms
    sleep 3  # svc wifi/data tarda un poco en reflejarse en los ajustes
    local cur
    cur="$(sys_get global airplane_mode_on)"; [[ "$(on_off "$cur")" == "$(on_off "${PREV_AIRPLANE:-0}")" ]] || warn_restore "el modo avión" "${PREV_AIRPLANE:-0}" "$cur"
    cur="$(sys_get global wifi_on)"; [[ "$(on_off "$cur")" == "$(on_off "$PREV_WIFI")" ]] || warn_restore "el wifi" "$PREV_WIFI" "$cur"
    cur="$(sys_get global mobile_data)"; [[ "$(on_off "$cur")" == "$(on_off "$PREV_DATA")" ]] || warn_restore "los datos móviles" "$PREV_DATA" "$cur"
    local key prev
    local keys=(system/font_scale system/accelerometer_rotation system/user_rotation)
    [[ -n "${PREV_STAY_ON+x}" ]] && keys+=(global/stay_on_while_plugged_in system/screen_off_timeout)
    for key in "${keys[@]}"; do
      case "$key" in
        */font_scale) prev="$PREV_FONT" ;; */accelerometer_rotation) prev="$PREV_ACC_ROT" ;; */user_rotation) prev="$PREV_USER_ROT" ;;
        */stay_on_while_plugged_in) prev="$PREV_STAY_ON" ;; *) prev="$PREV_SCREEN_OFF" ;;
      esac
      cur="$(sys_get "${key%%/*}" "${key#*/}")"
      [[ "$cur" == "$prev" || ( "$prev" == "null" && -z "$cur" ) || ( -z "$prev" && "$cur" == "null" ) ]] \
        || warn_restore "$key" "$prev" "$cur"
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
if [[ "$KIND" == "emulador" && "$TARGET_API" == "local" ]] && "$ADB" shell dumpsys package "$PKG" | grep -q "pkgFlags=.*DEBUGGABLE" \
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
keep_screen_on
SCREEN_KEPT_ON=1
prepare_device || die "Sin desbloquear no se lanza nada (los recorridos fallarían todos con la pantalla negra)" 2
[[ $CLEAN -eq 1 ]] && dev_relogin

# 4. Maestro. Google solo en un móvil físico (en el emulador no hay cuenta y no se pulsa).
if [[ "$KIND" == "móvil" ]]; then export MAESTRO_HB_GOOGLE=1; else unset MAESTRO_HB_GOOGLE; fi
# Los recorridos `publish` lo comprueban también ellos (por si se lanzan con maestro a mano): solo se pone con destino PRE.
if [[ $PUBLISH -eq 1 ]]; then export MAESTRO_HB_PUBLISH=1; else unset MAESTRO_HB_PUBLISH; fi
if [[ $DEV_RELOGIN -eq 1 ]]; then export MAESTRO_HB_DEV_RELOGIN=1; else unset MAESTRO_HB_DEV_RELOGIN; fi
export MAESTRO_HB_VERSION="$VERSION"
MAIN=() APARTE=()
while IFS=$'\t' read -r _id path tags; do
  if [[ ",$tags," == *",adb-"* ]]; then APARTE+=("$path|$tags"); else MAIN+=("$path"); fi
done <<<"$SELECTED"
echo "▶ $(( ${#MAIN[@]} + ${#APARTE[@]} )) recorridos (etiquetas: $TAGS_RUN): ${#MAIN[@]} en la pasada principal y ${#APARTE[@]} aparte → $RUN"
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
# Recorridos aparte: antes de cada uno, prepare_device (sin diálogos de permisos, pantalla despierta, sin bloqueo). Si
# el móvil está bloqueado, los que quedan no se lanzan (⏭ con el motivo) en vez de fallar uno tras otro.
LOCKED=0
# Recorridos aparte, uno a uno, con lo que prepara cada etiqueta adb-… antes y lo que deshace después.
aparte_setup() {
  case "$1" in
    adb-sin-red) "$ADB" shell svc wifi disable; "$ADB" shell svc data disable; sleep 3 ;;
    adb-letra) "$ADB" shell settings put system font_scale 1.3 ;;
    adb-permisos)  # Como si nunca se hubiera respondido: Android deja de preguntar tras dos «No».
      for perm in ACCESS_COARSE_LOCATION ACCESS_FINE_LOCATION; do
        "$ADB" shell pm clear-permission-flags "$PKG" "android.permission.$perm" user-set user-fixed
      done ;;
    adb-camara)  # Lo mismo con la cámara y el micro: «Grabar Hit» tiene que pedirlos (4.4).
      for perm in CAMERA RECORD_AUDIO; do
        "$ADB" shell pm clear-permission-flags "$PKG" "android.permission.$perm" user-set user-fixed
      done ;;
  esac </dev/null >/dev/null 2>&1
}
aparte_teardown() {
  case "$1" in
    adb-sin-red|adb-avion)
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
  if [[ $WIRELESS -eq 1 && ( ",$tags," == *",adb-sin-red,"* || ",$tags," == *",adb-avion,"* ) ]]; then
    echo "▶ Omitido: $name (adb por wifi: apagar la red cortaría la conexión con el móvil; conéctalo por USB)"
    printf '%s\t%s\n' "$name" "Omitido: el móvil está conectado por wifi y apagar la red cortaría adb; conéctalo por USB" >>"$RUN/omitidos.txt"
    continue
  fi
  if [[ $LOCKED -eq 0 ]] && ! prepare_device; then
    LOCKED=1
    echo "✖ Paro los recorridos aparte que quedan: el móvil se ha bloqueado." >&2
  fi
  if [[ $LOCKED -eq 1 ]]; then
    printf '%s\t%s\n' "$name" "Omitido: el móvil estaba bloqueado; desbloquéalo y lánzalo otra vez" >>"$RUN/omitidos.txt"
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
  --title "$(date '+%Y-%m-%d %H:%M') · $KIND $MODEL ($DEVICE) · $PKG $VERSION · etiquetas: $TAGS_RUN"
