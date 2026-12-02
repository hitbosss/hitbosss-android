# Tokens del Design System frente al .fig (LIBRARY del 2026-11-28)

> F15.26. Fuente: `assets-4.0/HITBOSSS LIBRARY.fig` (variables y estilos) y `HITBOSSS SCOPE.fig` (pantallas), leídos con
> `.claude/tools/fig` (README allí). Se regenera con `fig ds-check` (tablas de §2) y `fig aliases` (§4).

## 1. Resumen

- **Ningún valor estaba mal transcrito.** Las 109 primitivas de color, los 55 tokens semánticos que tenía la app
  (claro y oscuro, incluidos los casos B7: `content/tertiary` claro = #6B6B6B, `content/warning` oscuro = amber/200 y
  los `surface` oscuros de los metales), los 33 estilos de texto, la escala de espacio, los radios, los bordes y las
  dos sombras coinciden con la LIBRARY.
- **Faltaban tokens** que la LIBRARY tiene y la app no. Se han añadido (no cambian nada de lo que ya se pinta):

| Token de la LIBRARY | En la app | Notas |
|---|---|---|
| `bg/media` (claro base/black #111111 · oscuro grey/700 #2B2B2B) | `HbColors.bgMedia` | Fondo de vídeo y foto (Revisar Hit, Perfil, Ajustes). `fig usage bg/media` |
| `content/on-media` (blanco en los dos) | `HbColors.contentOnMedia` | Texto e iconos sobre vídeo/foto (438 usos en el SCOPE) |
| `bg/transparent`, `base/transparent` | — | Es `Color.Transparent`; no hace falta token |
| `Figure/XL·L·M·S·XS·2XS/ExtraBold` (40/40, 28/32, 20/24, 16/20, 14/20, 12/16) | `figureXlExtraBold` … `figure2xsExtraBold` | Las cifras del ranking, el Avatar, las hojas de peso, Métricas… usan **ExtraBold**, no el Figure/* Bold (`fig usage "Figure/M/ExtraBold"`) |
| `Display/2XL` (Saira Condensed ExtraBold 96/96, −1 %, MAYÚS) | `display2xl` | Hit publicado, Subir Hit, Calculadora |
| `radius/lg` = 20 | `HbRadius.lg` | foundations.md P4 decía que no existía |
| `motion/duration/*` (instant 120, fast 220, base 320, moderate 430, slow 570, loop 1900, spinner 800) | `HbMotion.duration*Ms` | P6 resuelto |

- `HbStatsCard` ya pintaba su total en Figure/XL con peso ExtraBold a mano: ahora usa `figureXlExtraBold` (mismo
  estilo, la captura no cambia).
- La lámina de colores de las capturas de Foundations (`HbFoundationsScreenshotTest`) ponía los rótulos viejos del PDF
  (`content/tertiary → grey/500`, `content/warning` oscuro `→ amber/400`, `surface` oscuro de los metales `→ grey/700`).
  Ahora pone los alias de la LIBRARY (`grey/550`, `amber/200`, `metal/*-surface-dark`); se regrabaron sus capturas
  (solo cambian esos textos).

## 2. Comparación completa (`fig ds-check`)

Estado tras F15.26. Solo se listan las diferencias; el resto, «Iguales: N».

- **Primitivas**: iguales 109; falta `base/transparent` (no se usa: transparente).
- **Color semántico**: iguales 57 en claro y oscuro; falta `bg/transparent` (ídem).
- **Tipografía**: iguales los 40 estilos.
- **Espacio, radios y bordes**: iguales los 23.
- **Motion**: duraciones iguales las 7. Las curvas (`motion/easing/*`: standard, out, spring y sheet =
  `cubic-bezier(0.5, 0, 0.15, 1)`; exit = `cubic-bezier(0.5, 0, 0.5, 1)`; linear) y los hápticos
  (`motion/haptic/*`: selection, toggle, impact-light, impact-soft, success, error, warning) no tienen token en la app:
  los usa cada componente donde la ficha lo pide.
- **Sombras**: `Shadow/Raised` (#111111 8 %, 0,2, blur 8) y `Shadow/Floating` (#111111 16 %, 0,8, blur 24), iguales.

### Colección «iOS / Android» (valores de componente, modo Android)

No son tokens de la app sino medidas de sus componentes; están ya en cada `Hb*` (comprobado el botón: L 44/radio 12,
M 36/radio 8, S 28/radio 8, icono 40/32).

| Variable | Android | iOS |
|---|---|---|
| `button/radius/l` · `m` · `s` | 12 · 8 · 8 | 999 |
| `chip/radius` | 8 | 999 |
| `segmented/container/radius` · `segmented/item/radius` | 8 · 4 | 999 |
| `input/default/border-width` | 1 | 0 |
| `input/default/background` | #FFFFFF (bg/surface) | #F4F4F4 (bg/subtle) |
| `sheet/radius/top` | 24 | 34 |
| `button/height/m` · `s-plain` · `s-filled` | 36 · 28 · 28 | 44 · 44 · 34 |
| `button/size/icon-m` · `icon-s-plain` · `icon-s-filled` | 40 · 32 · 32 | 44 · 44 · 36 |

## 3. Para diseño

- La LIBRARY tiene dos juegos de cifras, Figure/* Bold y Figure/*/ExtraBold, con los mismos tamaños salvo XS y 2XS (solo
  ExtraBold). Las fichas y pantallas usan casi siempre ExtraBold; la hoja de tipografía (03 · Typography) solo enseña los
  Bold. ¿Se quitan los Bold o tienen un uso?
- `Display/2XL` (96) tampoco sale en la hoja de tipografía.
- El SCOPE usa copias de las variables con nombres de una versión anterior de la librería (§4): mismos valores, otros
  nombres (`background/interface/canvas` = `bg/canvas`). Conviene sustituirlas por las de la LIBRARY actual.

## 4. Nombres de variable del SCOPE → token (`fig aliases`)

Los `fig dump` de pantallas enseñan la variable del SCOPE. Las que no son iguales a las de la LIBRARY:

| Variable en el SCOPE | Token de la app |
|---|---|
| `background/interface/canvas` | `bgCanvas` |
| `background/interface/subtle` | `bgSubtle` |
| `background/interface/muted` | `bgMuted` |
| `background/interface/inverse` | `bgInverse` |
| `background/brand/default` | `bgBrand` |
| `background/feedback/info-subtle` | `bgInfoSubtle` |
| `background/feedback/success-subtle` | `bgSuccessSubtle` |
| `content/interface/primary` | `contentPrimary` |
| `content/interface/secondary` | `contentSecondary` |
| `content/interface/tertiary` | `contentTertiary` |
| `content/brand/on-brand` | `contentOnBrand` |
| `border/interface/strong` | `borderStrong` |
| `border/interface/focus` | `borderFocus` |

Con el SCOPE del 2026-12-02 (F15.55) solo quedan `background/brand/default`, `content/interface/primary`,
`content/interface/secondary` y `content/brand/on-brand`: las demás filas ya salen con el nombre de la LIBRARY
(`figma-2026-12-02.md` §4).

El resto (`bg/*`, `content/*`, `border/*`, `metal/*`) tiene el mismo nombre que en la LIBRARY: `bg/surface` →
`bgSurface`, `metal/gold-surface` → `gold.surface`. Las variables de componente (`button/tertiary/default/border`,
`input/default/background`…) resuelven a un semántico: `fig --lib tokens` da la cadena.

## 5. Para las pasadas por área (F15.28–F15.33)

1. `fig dump <id de pantalla>` del marco (Android) y compararlo con el código: tamaños, `gap`, padding, radios, bordes,
   colores (con §4) y estilo de texto (`[Figure/M/ExtraBold]` → `figureMExtraBold`).
2. Revisar en cada área dónde el Figma pide `Figure/*/ExtraBold` y el código usa `figure*` (Bold) o un `copy(...)` a
   mano (`fig usage "ExtraBold" --in <página>`), y `bg/media`/`content/on-media` en reproductores y visores.
