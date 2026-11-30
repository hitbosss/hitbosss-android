---
name: figma-check
description: Comprueba la paridad visual de una pantalla o componente Compose con su marco del Figma (captura Roborazzi vs Figma a la misma escala) y lista las diferencias. Obligatoria en toda tarea de UI de la 4.0. Uso: /figma-check <id de pantalla o componente>
---

Paridad visual de: $ARGUMENTS

## 1. Localiza el marco en el Figma

1. En la spec de diseño (`.claude/specs/4.0/design/*.md`) busca el id (`RNK-01.1`) o el componente: la sección da el
   PDF, las teselas y el marco en pt (`X Y W H`). Si no da el marco, sácalo de `text.md` de ese PDF en
   `/Users/joselopez/Documents/Fitboss/Remodelacion/Figma/Scope-ref/<PDF sin .pdf>/` (la hora «9:41» marca el borde
   superior de cada pantalla de iPhone, que mide 390 × 844 pt) y compruébalo con
   `python3 .claude/tools/figma_ref.py zoom "<PDF original>" X Y W H --scale 1` (la imagen va a
   `build/figma-check/zoom.png`, ignorado por git; ~1 s).
   PDF original = `/Users/joselopez/Documents/Fitboss/Remodelacion/Figma/Scope/<ruta>.pdf`.
2. Oscuro: los **componentes** tienen columna Dark en su ficha (se compara igual). Las **pantallas** solo están
   dibujadas en claro: su captura oscura se revisa contra los tokens oscuros de `foundations.md`, sin compare (A23).

3. **Medidas del .fig**: `.claude/tools/fig/fig dump <id>` (p. ej. `RNK-07.1`; si no casa, `fig find <nombre>` y
   el id del nodo) da el árbol del marco Android con tamaños y posiciones en dp, auto-layout (gap, padding), radios,
   bordes, colores con su variable y el estilo de texto. Las variables con nombre antiguo del SCOPE
   (`content/interface/primary`) se traducen con `design/fig-tokens.md` §4. Primera vez:
   `(cd .claude/tools/fig && npm ci)`; README en `.claude/tools/fig/`.

## 2. Captura la versión Compose

Test Roborazzi de la pantalla pasiva (o del componente) con el **mismo contenido de ejemplo** que el Figma, **en
español**: `@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")` y, para oscuro,
`@Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")` (el SDK 35 sale de `robolectric.properties`).
`createComposeRule()` + `compose.onRoot().captureRoboImage()`; hojas y diálogos con `captureScreenRoboImage()` tras
avanzar `mainClock` (`04-testing.md` §3). Grabar: `.claude/tools/gw :app:recordRoborazziDebug --tests '<Clase>'`. Las
imágenes quedan en `app/src/test/screenshots/` (ignoradas por git). Para un componente suelto, captura un lienzo del
tamaño del grupo de variantes de su ficha.

## 3. Compara

```bash
python3 .claude/tools/figma_ref.py compare "<PDF original>" X Y W H app/src/test/screenshots/<captura>.png --out build/figma-check/cmp-<id>.png
```
Lee `build/figma-check/cmp-<id>.png` (Figma a la izquierda, Compose a la derecha, misma escala; tarda ~5 s). Si algo pequeño no se ve, haz
`zoom` de esa zona en los dos.

Además de la imagen, **compara las medidas** con el `fig dump` del paso 1.3: cada `gap`, padding, alto, radio, borde,
color y estilo de texto del código (con sus tokens `HbSpacing`/`HbRadius`/`HbTheme.type`…) debe salir del árbol; si el
dibujo del PDF y el árbol no coinciden, manda el árbol (es el dato exacto) salvo nota en contra.

Revisa, por este orden: (1) qué elementos hay y en qué orden; (2) textos exactos (y mayúsculas por estilo);
(3) tamaños, alturas y márgenes (a esta escala 1 dp = 3 px); (4) tipografía (familia, peso, tamaño); (5) colores
de fondo, texto, bordes y estados; (6) iconos (glifo, tamaño, relleno); (7) radios y sombras; (8) estados (pulsado,
deshabilitado, error, seleccionado).

## 4. Diferencias aceptadas (no se corrigen)

- Barra de estado: el Figma pinta la de iPhone (9:41, isla); Android pinta la suya.
- Datos de ejemplo que no se pudieron igualar (foto real del Figma vs placeholder).
- Diferencias de antialiasing/hinting de fuentes de ±1 px.
- Lo que el Figma marque como solo iOS y tenga equivalente Android en su ficha (se compara con la ficha Android).

Cualquier otra diferencia se corrige o se justifica en el informe (p. ej. contradicción del Figma resuelta con
A20). Repite captura + comparación hasta que no quede nada sin justificar.

## 5. Resultado (en tu informe)

`<id> claro: OK | <diferencias>` · `<id> medidas (fig dump): OK | <diferencias>` · `<id> oscuro: OK (tokens) | …` · imágenes en `build/figma-check/` (no se versionan).
