#!/usr/bin/env bash
# Aplana la cabecera del modal de bienvenida de la Ficha (LOG-06.1, «Modal · Bienvenida > Cabecera», 326 × 188 pt):
# las 4 filas de ranking de muestra del Figma (datos inventados del diseño) detrás del brazo de `perfil-cabecera` en modo
# trama y el brazo recortado encima. Se renderiza del PDF exportado del Figma (texto vectorial nítido, la misma foto que
# `assets-4.0/figma-imagenes/02-Configurar-perfil/perfil-cabecera.png`) a ×3 y se pasa a WebP.
#   .claude/tools/flatten_welcome.sh   (desde la raíz del repo)
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
PDF="/Users/joselopez/Documents/Fitboss/Remodelacion/Figma/Scope/Login/Flujo 06 · Configurar perfil.pdf"
TMP="$(mktemp -d)"
# Marco LOG-06.1 en x520 y264; el modal va en (32, 226) del marco.
python3 "$ROOT/.claude/tools/figma_ref.py" zoom "$PDF" 552 490 326 188 --scale 3 --out "$TMP/welcome.png" >/dev/null
cwebp -quiet -q 82 "$TMP/welcome.png" -o "$ROOT/app/src/main/res/drawable-nodpi/im_profile_setup_welcome.webp"
rm -rf "$TMP"
