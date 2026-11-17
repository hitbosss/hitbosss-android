#!/usr/bin/env bash
# Inicia sesión en la app del emulador (builds con DEV_HOOKS) como el usuario de pruebas, sin contraseña.
#   .claude/tools/dev-login.sh            # uid de pruebas por defecto (el «tester» de la BBDD local del API)
#   .claude/tools/dev-login.sh <uid>
#
# Firma un custom token de Firebase con la cuenta de servicio de ../hitbosss-api/.env.pre (solo de un usuario que YA
# existe: nunca crea usuarios en el Firebase compartido con PRO) y abre la app con el extra `dev_custom_token`, que
# solo atienden las builds con DEV_HOOKS (debug, lan, qaRelease; F0.4) llamando a
# FirebaseAuth.signInWithCustomToken. El token no se imprime.
set -euo pipefail
API="${HITBOSSS_API:-/Users/joselopez/Documents/Fitboss/repos/hitbosss-api}"
UID_ARG="${1:-hPje68kgNAZf0xDmDjzvE457Asl2}"
ADB="${ADB:-$HOME/Library/Android/sdk/platform-tools/adb}"
PKG="${HB_PACKAGE:-com.hitbosss}"
[[ -f "$API/.env.pre" ]] || { echo "Falta $API/.env.pre" >&2; exit 2; }
TOKEN="$(cd "$API" && node -e "$(node -e "process.stdout.write(require('./scripts/v1-diff').childScript(process.argv[1]))" "$UID_ARG")" 2>/dev/null | tail -1)"
[[ -n "$TOKEN" && "$TOKEN" == *.*.* ]] || { echo "No se pudo firmar el custom token (¿existe el uid en Firebase?)" >&2; exit 1; }
# Por stdin: adbd escribe en logcat la línea de comando de `adb shell`, así que el token no puede ir en ella.
# --activity-clear-task: si no, con la tarea abierta por este script el intent «coincide» y Android lo descarta.
printf '%s\n' "$TOKEN" | "$ADB" shell "read -r t; am start --activity-clear-task -n $PKG/.MainActivity -a android.intent.action.MAIN --es dev_custom_token \"\$t\"" >/dev/null
echo "Abierta la app con sesión de $UID_ARG (si la build tiene DEV_HOOKS)."
