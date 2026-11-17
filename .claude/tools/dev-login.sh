#!/usr/bin/env bash
# Inicia sesión en la app de DEBUG del emulador como el usuario de pruebas, sin contraseña.
#   .claude/tools/dev-login.sh            # uid de pruebas por defecto (el «tester» de la BBDD local del API)
#   .claude/tools/dev-login.sh <uid>
#
# Firma un custom token de Firebase con la cuenta de servicio de ../hitbosss-api/.env.pre (solo de un usuario que YA
# existe: nunca crea usuarios en el Firebase compartido con PRO) y abre la app con el extra `dev_custom_token`, que
# solo atiende la build debug (F0.4) llamando a FirebaseAuth.signInWithCustomToken. El token no se imprime.
set -euo pipefail
API="${HITBOSSS_API:-/Users/joselopez/Documents/Fitboss/repos/hitbosss-api}"
UID_ARG="${1:-hPje68kgNAZf0xDmDjzvE457Asl2}"
ADB="${ADB:-$HOME/Library/Android/sdk/platform-tools/adb}"
PKG="${HB_PACKAGE:-com.hitbosss}"
[[ -f "$API/.env.pre" ]] || { echo "Falta $API/.env.pre" >&2; exit 2; }
TOKEN="$(cd "$API" && node -e "$(node -e "process.stdout.write(require('./scripts/v1-diff').childScript(process.argv[1]))" "$UID_ARG")" 2>/dev/null | tail -1)"
[[ -n "$TOKEN" && "$TOKEN" == *.*.* ]] || { echo "No se pudo firmar el custom token (¿existe el uid en Firebase?)" >&2; exit 1; }
"$ADB" shell am start -n "$PKG/.MainActivity" -a android.intent.action.MAIN --es dev_custom_token "$TOKEN" >/dev/null
echo "Abierta la app con sesión de $UID_ARG (si la build es debug y tiene el hook de F0.4)."
