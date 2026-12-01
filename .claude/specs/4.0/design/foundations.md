# Diseño 4.0 — Foundations y marca

> Fuente: `Scope-ref/Design System/Foundations`, `Scope-ref/Design System/Brand`, `Scope-ref/Indice/Portada`.
> Leído (texto, vista general y todas las teselas): Foundations · Portada, 02 · Colour, 03 · Typography,
> 04 · Space & Radius, 05 · Elevation, 06 · Icons, Iconos · Equivalencias Android / iOS, Iconos · Android (Material
> Symbols Sharp) / iOS (SF Symbols); Brand · Portada, Ficha · Marca/Logo, Ficha · Isotipo, Ficha · Icono de app,
> Ficha · Ilustración, Marca/Logo, Marca/Isotipo, Marca/Icono de app, Ilustración/Levantamiento, Etiqueta ·
> componente principal (×4); Indice · Portada.
> Valores que el Figma no rotula (hex de metales, radios, sombras, tamaños de marca) se han **medido en el vector del
> PDF** (rellenos y trazados exactos), no a ojo; se indica «medido». Última revisión: 2026-11-17.

## Resumen

Foundations define los valores base del sistema y «las variables que los gobiernan (Primitives, Theme, Components,
Plataforma y Motion)» (Portada · Foundations). Todo se documenta para «Android · iOS» y «Light · Dark».

- **Color**: 9 escalas primitivas 100–800 generadas en OKLCH + base + dos escalas alfa (90 primitivas), 15 colores de
  metal, y **55 tokens semánticos** con valor en claro y oscuro. «Las primitivas están ocultas: en diseño se usan
  siempre los tokens semánticos.»
- **Tipografía**: dos familias de Google Fonts, **Saira Condensed** (Display, Title, Figure) y **Barlow** (Body,
  Label); **33 estilos**.
- **Espacio** (13 pasos, escala de 4), **radio** (7), **borde** (2), **elevación** (plano + 2 sombras).
- **Iconos**: Material Symbols Sharp en Android y SF Symbols en iOS, 24×24, Regular/Semibold; **85 conceptos** con
  su equivalencia, más iconos propios (aplauso) y de marca.
- **Marca**: Logo (Horizontal, Vertical, Isotipo), Isotipo, Icono de app (App, Notificación) e Ilustración
  «Levantamiento». «Marca pura»: idénticos en Android e iOS; en Dark solo cambia el color de la palabra.

Unidades: el Figma mide en pt/px sobre el marco de 390×844; en Android se traducen 1:1 a **dp** (y a **sp** en
tipografía) — ver `README.md`.

---

## 1. Color

### 1.1 Primitivas (02 · Colour, r0–r2)

«Escalas 100–800 generadas en OKLCH. 500 es el tono base de cada color.» El nombre de cada escala lleva su papel.

| Escala (papel) | 100 | 200 | 300 | 400 | 500 | 600 | 700 | 800 |
|---|---|---|---|---|---|---|---|---|
| grey | #F4F4F4 | #E6E6E6 | #CCCCCC | #949494 | #737373 | #4D4D4D | #2B2B2B | #1C1C1C |
| red (Marca) | #FEF0EF | #FFD8D7 | #FEB4B3 | #FF7D7F | #E00038 | #B2032B | #82001C | #55000F |
| orange (Error) | #FEF0EC | #FED9D0 | #FFB6A4 | #FF8063 | #D63A10 | #AD2800 | #7F1B00 | #530E00 |
| green (Success) | #E8F8EC | #CBEDD3 | #A2DBB2 | #6EC088 | #108246 | #016533 | #004521 | #012811 |
| amber (Warning) | #FEF1E1 | #FDDDB6 | #F3C07E | #F6B04A | #F2A100 | #CD8805 | #A66D01 | #805300 |
| blue (Info) | #EEF4FE | #D5E4FE | #B0CBFE | #7EA9FF | #2563EB | #0E47C6 | #002D96 | #00195F |
| gold (Medalla) | #FAF3E1 | #F1E2BC | #E0C989 | #D6B558 | #C9A227 | #AA8706 | #876A02 | #654F00 |
| silver (Medalla) | #F2F4F6 | #E0E3E8 | #C5CBD2 | #AFB7C1 | #9AA3AE | #7F8892 | #636A73 | #484E55 |
| bronze (Medalla) | #FEF1E8 | #F8DDCC | #EBC1A5 | #D59D77 | #B5764A | #965D33 | #74431E | #522B0C |

| Base | Valor |
|---|---|
| base/white | #FFFFFF |
| base/black | **#111111** (no es #000000: el «negro» de toda la app es #111111) |

| Alfa | 100 | 200 | 300 | 400 | 500 | 600 | 700 | 800 |
|---|---|---|---|---|---|---|---|---|
| alpha-black (#111111 ·) | 4 % | 8 % | 16 % | 24 % | 40 % | 56 % | 72 % | 88 % |
| alpha-white (#FFFFFF ·) | 4 % | 8 % | 16 % | 24 % | 40 % | 56 % | 72 % | 88 % |

En Compose, las alfas como `HbPalette.Black.copy(alpha = 0.08f)` (no redondear a ARGB a mano).

### 1.2 Metal (02 · Colour, «Metal · Gold, Silver, Bronze», r5–r6)

Texto literal: «Sacados de la Ranking Card sin cambiar los valores. Cada metal tiene: surface (fondo de la fila),
start/end (paradas del degradado de la medalla), edge (borde de la medalla, al 70 %) e ink (número). El degradado
está guardado como estilo de color Metal/Gold · Metal/Silver · Metal/Bronze con las paradas enlazadas a las
variables. En Dark, surface usa un gris oscuro teñido del metal (metal/*-surface-dark: #4E4731 · #484B4E · #4B4137)
para que se siga leyendo oro, plata y bronce; la medalla se mantiene igual.»

Hex **medidos** en el relleno vectorial de cada muestra (el texto del Figma no los da):

| Token | Light | Dark | Uso |
|---|---|---|---|
| metal/gold-surface | #F7EDD4 | #4E4731 ⚠ | fondo de la fila (Ranking Card) |
| metal/gold-start | #F2D992 | igual | parada superior del degradado de la medalla |
| metal/gold-end | #DEC16B | igual | parada inferior del degradado |
| metal/gold-edge | #C7A653 | igual | borde de la medalla, al 70 % de opacidad |
| metal/gold-ink | #2B1F00 | igual | número sobre la medalla |
| metal/silver-surface | #EEF2F7 | #484B4E ⚠ | fila |
| metal/silver-start | #E7ECF1 | igual | degradado |
| metal/silver-end | #C7D0DC | igual | degradado |
| metal/silver-edge | #A9B4C3 | igual | borde 70 % |
| metal/silver-ink | #111827 | igual | número |
| metal/bronze-surface | #F7E4D4 | #4B4137 ⚠ | fila |
| metal/bronze-start | #E6C7A7 | igual | degradado |
| metal/bronze-end | #D1AA83 | igual | degradado |
| metal/bronze-edge | #BD9773 | igual | borde 70 % |
| metal/bronze-ink | #000000 | igual | número (negro puro, no #111111) |

Degradado de la medalla (medido en la muestra de r6c0): **lineal vertical, start arriba → end abajo**
(`Brush.verticalGradient(listOf(start, end))`), borde `edge` con alfa 0,7. ⚠ En la columna Dark el rótulo dice
«→ grey/700», pero la muestra y el texto dan #4E4731 · #484B4E · #4B4137: se usan estos (Pregunta P3).

### 1.3 Tokens semánticos (02 · Colour, «Tokens semánticos · Light / Dark», r2–r6)

«Es lo que se usa en los componentes. En Dark: canvas #111111, superficie Grey 800 y zonas sutiles Grey 700. Lo que
en Light es negro para destacar (bg/inverse) en Dark pasa a claro.»

Columna «Uso»: lo que dice el Figma (Colour, Elevation o la ficha citada). Si lleva **†**, el Figma no lo dice y el
uso sale solo del nombre del token. ⚠ = el rótulo de alias y el color real de la muestra no coinciden (ver §9).

**BG**

| Token | Light (alias → hex) | Dark (alias → hex) | Uso |
|---|---|---|---|
| bg/canvas | base/white #FFFFFF | base/black #111111 | fondo de pantalla («canvas») |
| bg/surface | base/white #FFFFFF | grey/800 #1C1C1C | superficie sobre el canvas: cards, sheets, modales («fondo background/interface/surface» en Hit publicado) |
| bg/subtle | grey/100 #F4F4F4 | grey/700 #2B2B2B | «zonas sutiles»; campo de texto relleno («Campo relleno, sin borde», Text Field); fondo de las pantallas de tarjetas (Ajustes, Métricas, Hits pendientes) en los dos modos (F15.39) |
| bg/muted | grey/200 #E6E6E6 | grey/600 #4D4D4D | pista de Progress Bar y bloques de Skeleton («background/interface/muted»); Switch Off en Android («muted con borde») |
| bg/inverse | base/black #111111 | grey/100 #F4F4F4 | lo que se destaca en negro: Chip y Option Row seleccionados («negro, claro en Dark»), Snackbar Android («fondo invertido») |
| bg/inverse-pressed | grey/700 #2B2B2B | grey/300 #CCCCCC | bg/inverse pulsado † |
| bg/pressed | alpha-black/200 (#111111 · 8 %) | alpha-white/200 (#FFFFFF · 8 %) | velo de pulsado sobre superficies/filas † (sobre blanco = #ECECEC; sobre #111111 = #242424) |
| bg/brand | red/500 #E00038 | red/500 #E00038 | rojo de marca: isotipo, Switch On, relleno de Progress Bar, fondo del Icono de app, CTA principal † |
| bg/brand-pressed | red/600 #B2032B | red/600 #B2032B | bg/brand pulsado † |
| bg/brand-subtle | red/100 #FEF0EF | red/800 #55000F | fondo suave de marca † |
| bg/disabled | grey/100 #F4F4F4 | grey/700 #2B2B2B | fondo de controles deshabilitados † |
| bg/overlay | alpha-black/600 (#111111 · 56 %) | alpha-black/700 (#111111 · 72 %) | velo bajo sheets y diálogos (scrim) † |
| bg/error | orange/500 #D63A10 | orange/500 #D63A10 | fondo de error sólido † |
| bg/error-pressed | orange/600 #AD2800 | orange/600 #AD2800 | bg/error pulsado † |
| bg/error-subtle | orange/100 #FEF0EC | orange/800 #530E00 | fondo suave de error † |
| bg/success-subtle | green/100 #E8F8EC | green/800 #012811 | fondo suave de éxito † |
| bg/warning-subtle | amber/100 #FEF1E1 | amber/800 #805300 | fondo suave de aviso † |
| bg/info-subtle | blue/100 #EEF4FE | blue/800 #00195F | fondo suave de info † |

No hay bg/success, bg/warning ni bg/info sólidos: solo las versiones *-subtle.

**CONTENT** (texto e iconos: «Color siempre con tokens content/*», 06 · Icons)

| Token | Light | Dark | Uso |
|---|---|---|---|
| content/primary | base/black #111111 | base/white #FFFFFF | texto e iconos principales; la palabra «HitBosss» del logo |
| content/secondary | grey/600 #4D4D4D | grey/300 #CCCCCC | texto secundario † |
| content/tertiary | grey/500 #737373 ⚠ muestra **#6B6B6B** | grey/400 #949494 | texto terciario/meta †; color de Switch Off en iOS |
| content/disabled | grey/300 #CCCCCC | grey/600 #4D4D4D | texto/icono deshabilitado † |
| content/inverse | base/white #FFFFFF | base/black #111111 | texto sobre bg/inverse (acción del Snackbar Android «en blanco (content/interface/inverse)») |
| content/inverse-secondary | grey/300 #CCCCCC | grey/600 #4D4D4D | texto secundario sobre bg/inverse † |
| content/on-brand | base/white #FFFFFF | base/white #FFFFFF | texto/icono sobre bg/brand; color por defecto de la Ilustración; isotipo del Icono de app |
| content/on-color | base/black #111111 | base/black #111111 | texto sobre fondos de color † (uso no documentado, P8) |
| content/brand | red/500 #E00038 | red/400 #FF7D7F | texto/icono en rojo de marca (en Dark sube a 400 por contraste) |
| content/error | orange/600 #AD2800 | orange/400 #FF8063 | texto de error |
| content/success | green/600 #016533 | green/400 #6EC088 | texto de éxito † |
| content/warning | amber/800 #805300 | amber/400 #F6B04A ⚠ muestra **#FDDDB6** (= amber/200) | texto de aviso † |
| content/info | blue/600 #0E47C6 | blue/400 #7EA9FF | texto de info † |

**BORDER**

| Token | Light | Dark | Uso |
|---|---|---|---|
| border/default | grey/200 #E6E6E6 | grey/700 #2B2B2B | contorno de cards en listas (Elevation «Flat»), Divider («1 px en border/interface/default») |
| border/strong | grey/300 #CCCCCC | grey/600 #4D4D4D | contorno marcado † |
| border/inverse | base/black #111111 | base/white #FFFFFF | contorno en negro (claro en Dark) † |
| border/brand | red/500 #E00038 | red/500 #E00038 | contorno de marca (modal de Hit publicado: «borde de 2 px en color de marca») |
| border/error | orange/500 #D63A10 | orange/400 #FF8063 | contorno de campo con error † |
| border/gold | gold/500 #C9A227 | gold/400 #D6B558 | contorno oro † |
| border/silver | silver/500 #9AA3AE | silver/400 #AFB7C1 | contorno plata † |
| border/bronze | bronze/500 #B5764A | bronze/400 #D59D77 | contorno bronce † |
| border/focus | blue/600 #0E47C6 | blue/400 #7EA9FF | anillo de foco (con border/thick 2 px: «Foco y selección») |

**METAL**: los 15 de §1.2 (mismo valor en ambos modos salvo los tres `*-surface`).

Total: 18 bg + 13 content + 9 border + 15 metal = **55 tokens semánticos**. Valores reales de cada muestra
comprobados en el relleno vectorial del PDF (coinciden con el alias salvo los tres ⚠).

### 1.4 Reglas de uso

Del Figma:
- En componentes y pantallas, **solo tokens semánticos**; las primitivas no se usan directamente (en Kotlin,
  `HbPalette` es `internal` al paquete `theme`).
- Iconos: color siempre `content/*`.
- Seleccionado = negro en Light, claro en Dark → `bg/inverse` + `content/inverse` (Chip, Option Row).
- Cards en listas: planas con borde `border/default`; destacadas y barras fijas, `Shadow/Raised` (§3.4).
- ~~En Dark la elevación se expresa con superficies más claras (Grey 800 → 700): `bg/surface` → `bg/subtle`.~~
  **Resuelto (José, 2026-12-01, F15.39)**: manda lo que resuelven las variables del .fig, no esta prosa. Las
  superficies elevadas (Raised/Floating) son `bg/surface` en los dos modos (#FFFFFF / #1C1C1C); las pantallas de
  tarjetas (Ajustes SET-05.x…, Métricas MTF/MTS, Hits pendientes UPL-14.2) van sobre `bg/subtle` (#F4F4F4 /
  #2B2B2B) también en Dark, sin pasar al lienzo.
- Marca: el isotipo y `bg/brand` son #E00038 en los dos modos; lo que cambia es `content/brand` (red/400 en Dark).
- Algunas piezas fijan el modo Dark aunque la app esté en claro (§6).

Contraste WCAG calculado (no está en el Figma; sirve para no degradar al implementar):

| Par | Ratio | AA texto normal (4,5) |
|---|---|---|
| content/primary sobre bg/canvas (L / D) | 18,9 / 18,9 | sí |
| content/secondary sobre canvas (L #4D4D4D / D #CCCCCC) | 8,5 / 11,8 | sí |
| content/tertiary L #737373 / #6B6B6B sobre blanco | 4,74 / 5,33 | sí / sí |
| content/tertiary D #949494 sobre #111111 / sobre #1C1C1C / sobre #2B2B2B | 6,2 / 5,6 / 4,7 | sí |
| content/disabled (L #CCCCCC sobre blanco / D #4D4D4D sobre #111111) | 1,6 / 2,2 | no (aceptable solo en deshabilitado) |
| content/on-brand (blanco) sobre bg/brand #E00038 | 4,97 | sí |
| blanco sobre bg/error #D63A10 | 4,70 | sí |
| content/brand L #E00038 sobre blanco | 4,97 | sí |
| red/500 sobre #111111 (por eso content/brand Dark = red/400 #FF7D7F: 7,6) | 3,80 | no |
| content/error L #AD2800 / D #FF8063 | 6,8 / 7,7 | sí |
| content/warning L #805300 sobre bg/warning-subtle #FEF1E1 | 6,0 | sí |
| content/warning D amber/400 #F6B04A / muestra #FDDDB6 sobre bg/warning-subtle D #805300 | 3,6 / 5,1 | no / sí |

### 1.5 Nombres antiguos de token que aparecen en otras fichas

Varias fichas del DS y de Animaciones citan tokens con otra nomenclatura que no existe en 02 · Colour. Equivalencia
que se propone (para que las demás specs los traduzcan igual):

| Nombre citado | Dónde | Token de Colour |
|---|---|---|
| background/brand/default | Marca/Logo, Switch, Hit publicado, Splash | bg/brand |
| background/interface/surface | Hit publicado (modal) | bg/surface |
| background/interface/subtle | Text Field (relleno) | bg/subtle |
| background/interface/muted | Skeleton, Progress Bar | bg/muted |
| content/interface/primary | Marca/Logo (palabra) | content/primary |
| content/interface/tertiary | Switch (Off, iOS) | content/tertiary |
| content/interface/inverse | Toast (acción en Android) | content/inverse |
| content/feedback/error | Stat | content/error |
| content/brand/on-brand | Ilustración | content/on-brand |
| border/interface/default | Divider | border/default |
| content/interface/on-color | Splash (palabra sobre rojo) | **dudoso**: sobre rojo debe ser blanco = content/on-brand; content/on-color es negro (P8) |

---

## 2. Tipografía (03 · Typography)

### 2.1 Familias y ficheros

| Familia | Papel (literal del Figma) | Pesos usados | Origen y licencia | Ficheros `res/font/` |
|---|---|---|---|---|
| **Saira Condensed** | «Display, títulos y cifras. Siempre en mayúsculas salvo cifras.» | Bold 700, ExtraBold 800 | Google Fonts, SIL OFL 1.1 (familia estática «Saira Condensed») | `saira_condensed_bold.ttf`, `saira_condensed_extrabold.ttf` |
| **Barlow** | «Texto, etiquetas, botones y meta-datos.» | Regular 400, Medium 500, SemiBold 600, Bold 700 | Google Fonts, SIL OFL 1.1 | `barlow_regular.ttf`, `barlow_medium.ttf`, `barlow_semibold.ttf`, `barlow_bold.ttf` |

- Descarga: estáticos TTF de Google Fonts (`github.com/google/fonts`, carpetas `ofl/sairacondensed/` y `ofl/barlow/`;
  comprobar los nombres al descargar). No hay itálicas en el sistema. Los PDFs tienen el texto convertido a curvas,
  así que el nombre de la fuente sale de los rótulos del Figma, no del PDF.
- **Empaquetar los TTF** en `res/font` (6 ficheros). No usar Downloadable Fonts de Google Play Services: carga
  asíncrona (parpadeo con la fuente del sistema) y dependencia de GMS.
- Incluir el aviso de licencia OFL de ambas familias (pantalla de licencias o `assets/licenses/`).

Hoy (`res/font`): `inter_regular.ttf`, `inter_semibold.ttf`, `inter_italic.ttf` (Inter, de la 3.x). Ninguno sirve en
la 4.0; se borran cuando desaparezca `HitbosssType` (F10, decisión A4).

### 2.2 Estilos (33)

Notación del Figma «tamaño/interlineado». Tracking del Figma en % del tamaño → en Compose `em` (−1 % = `-0.01.em`).
Texto de muestra del Figma entre comillas.

| Estilo Figma | Kotlin (`HbTheme.type.`) | Familia · peso | Tamaño (sp) | Interlineado (sp) | Tracking | MAYÚS | Subrayado | Uso / muestra |
|---|---|---|---|---|---|---|---|---|
| Display/XL | `displayXl` | Saira Condensed ExtraBold (800) | 48 | 48 | −1 % (−0.01em) | sí | no | display; «Sentadilla» (nombre de ejercicio) |
| Display/L | `displayL` | Saira Condensed ExtraBold | 36 | 40 | −0,5 % (−0.005em) | sí | no | display |
| Display/M | `displayM` | Saira Condensed ExtraBold | 28 | 32 | 0 | sí | no | display |
| Title/L | `titleL` | Saira Condensed Bold (700) | 24 | 28 | 0 | sí | no | títulos; muestra: un nombre de usuario |
| Title/M | `titleM` | Saira Condensed Bold | 20 | 24 | 0 | sí | no | títulos |
| Title/S | `titleS` | Saira Condensed Bold | 16 | 20 | 0,5 % (0.005em) | sí | no | títulos |
| Figure/XL | `figureXl` | Saira Condensed Bold | 40 | 40 | 0 | no | no | cifras; «162,5» |
| Figure/L | `figureL` | Saira Condensed Bold | 28 | 32 | 0 | no | no | cifras |
| Figure/M | `figureM` | Saira Condensed Bold | 20 | 24 | 0 | no | no | cifras |
| Figure/S | `figureS` | Saira Condensed Bold | 16 | 20 | 0 | no | no | cifras |
| Body/L/Regular | `bodyL` | Barlow Regular (400) | 17 | 24 | 0 | no | no | texto; «Sube tu Hit y compite en el ranking global.» |
| Body/L/SemiBold | `bodyLSemiBold` | Barlow SemiBold (600) | 17 | 24 | 0 | no | no | texto |
| Body/L/Bold | `bodyLBold` | Barlow Bold (700) | 17 | 24 | 0 | no | no | texto |
| Body/L/Underline | `bodyLUnderline` | Barlow Regular | 17 | 24 | 0 | no | sí | texto enlazado |
| Body/M/Regular | `bodyM` | Barlow Regular | 15 | 20 | 0 | no | no | texto |
| Body/M/SemiBold | `bodyMSemiBold` | Barlow SemiBold | 15 | 20 | 0 | no | no | texto |
| Body/M/Bold | `bodyMBold` | Barlow Bold | 15 | 20 | 0 | no | no | texto |
| Body/M/Underline | `bodyMUnderline` | Barlow Regular | 15 | 20 | 0 | no | sí | texto enlazado |
| Body/S/Regular | `bodyS` | Barlow Regular | 13 | 16 | 0 | no | no | texto |
| Body/S/SemiBold | `bodySSemiBold` | Barlow SemiBold | 13 | 16 | 0 | no | no | texto |
| Body/S/Bold | `bodySBold` | Barlow Bold | 13 | 16 | 0 | no | no | texto |
| Body/S/Underline | `bodySUnderline` | Barlow Regular | 13 | 16 | 0 | no | sí | texto enlazado |
| Label/L/Medium | `labelL` | Barlow Medium (500) | 15 | 20 | 4 % (0.04em) | sí | no | etiquetas; «Subir Hit» |
| Label/L/SemiBold | `labelLSemiBold` | Barlow SemiBold | 15 | 20 | 4 % | sí | no | etiquetas |
| Label/L/Bold | `labelLBold` | Barlow Bold | 15 | 20 | 4 % | sí | no | **botones** («Los botones usan Label Bold») |
| Label/L/Underline | `labelLUnderline` | Barlow **SemiBold** | 15 | 20 | 4 % | sí | sí | **enlaces** («los enlaces, Label Underline») |
| Label/M/Medium | `labelM` | Barlow Medium | 13 | 16 | 4 % | sí | no | etiquetas |
| Label/M/SemiBold | `labelMSemiBold` | Barlow SemiBold | 13 | 16 | 4 % | sí | no | etiquetas |
| Label/M/Bold | `labelMBold` | Barlow Bold | 13 | 16 | 4 % | sí | no | botones |
| Label/M/Underline | `labelMUnderline` | Barlow SemiBold | 13 | 16 | 4 % | sí | sí | enlaces |
| Label/S/Medium | `labelS` | Barlow Medium | 11 | 16 | 6 % (0.06em) | sí | no | etiquetas |
| Label/S/SemiBold | `labelSSemiBold` | Barlow SemiBold | 11 | 16 | 6 % | sí | no | etiquetas |
| Label/S/Bold | `labelSBold` | Barlow Bold | 11 | 16 | 6 % | sí | no | botones S |

No existe Label/S/Underline. Body/*/Underline es Regular; Label/*/Underline es SemiBold (así en el Figma).

### 2.3 Cómo se construye en Compose

- `fontSize` y `lineHeight` en **sp**; `letterSpacing` en **em** según la tabla.
- Interlineado como en Figma (texto centrado en la línea, sin recortes):
  `lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)` y
  `platformStyle = PlatformTextStyle(includeFontPadding = false)`.
- **Mayúsculas**: Compose no tiene `textTransform`. El estilo lleva la marca `allCaps` y `HbText` hace
  `text.toUpperCase(LocaleList.current)` al pintar. Los strings de `strings.xml` van en caja normal (README).
- Subrayado: `textDecoration = TextDecoration.Underline`.
- Tamaños en sp: escalan con el tamaño de letra del sistema; los componentes no fijan alturas que corten texto.

---

## 3. Espacio, radio, borde, elevación y rejilla

### 3.1 Espacio (04 · Space & Radius)

«Todo espacio interno (padding) y entre elementos (gap) sale de esta escala, siempre por su nombre (xs, md, xl…) y no
por el número. 3xs (2 px) existe solo como excepción para detalles muy pequeños (p. ej. badge, separación icono-texto
en tags).»

| Token | dp | Kotlin `HbSpacing.` |
|---|---|---|
| space/none | 0 | `none` |
| space/3xs | 2 (excepción) | `xs3` |
| space/2xs | 4 | `xs2` |
| space/xs | 8 | `xs` |
| space/sm | 12 | `sm` |
| space/md | 16 | `md` |
| space/lg | 20 | `lg` |
| space/xl | 24 | `xl` |
| space/2xl | 32 | `xl2` |
| space/3xl | 40 | `xl3` |
| space/4xl | 48 | `xl4` |
| space/5xl | 64 | `xl5` |
| space/6xl | 80 | `xl6` |

(Kotlin no admite identificadores que empiecen por cifra: `xs3` = «3xs», `xl2` = «2xl».)

### 3.2 Radio (04 · Space & Radius; valores medidos en el vector, el Figma no los rotula)

| Token | dp | Uso (literal) | Kotlin `HbRadius.` |
|---|---|---|---|
| radius/none | 0 | Imágenes a sangre | `none` |
| radius/2xs | 4 | Tags, badges | `xs2` |
| radius/xs | 8 | Chips, inputs, botones S | `xs` |
| radius/sm | 12 | Botones, cards | `sm` |
| radius/md | 16 | Cards grandes, sheets | `md` |
| radius/xl | 24 | Bottom sheet | `xl` |
| radius/full | 50 % (círculo/cápsula) | Avatar, pills | `full` → `CircleShape` |

No hay `radius/lg` (P4; **superado**: la LIBRARY del 2026-11-28 sí tiene `radius/lg` = 20, `HbRadius.lg`, ver `fig-tokens.md`). Coincide con la ficha Button de Android: «Radios 12 / 8 / 8 (L / M / S)».

### 3.3 Borde

| Token | dp | Uso (literal) | Kotlin `HbBorder.` |
|---|---|---|---|
| border/thin | 1 | Contornos y divisores | `thin` |
| border/thick | 2 | Foco y selección | `thick` |

(Los anchos `border/*` son de grosor; los colores `border/*` de §1.3. Mismo prefijo en el Figma.)

### 3.4 Elevación (05 · Elevation)

«Dos sombras, nada más. En Dark la elevación se expresa con superficies más claras (Grey 800 → 700), la sombra apenas
se percibe.» **Resuelto (F15.39)**: las fichas y las pantallas del .fig rellenan Raised/Floating con la variable
`bg/surface` (#1C1C1C en Dark), y eso es lo que se implementa; la frase no se aplica. Los parámetros de sombra **no están rotulados**: medidos en la máscara de las sombras del PDF
(extensión de la imagen, centro del degradado y opacidad de la meseta).

| Nivel | Sombra (medida) | Superficie Light / Dark | Uso (literal) | Kotlin |
|---|---|---|---|---|
| Flat · sin sombra | ninguna; borde `border/thin` en `border/default` | bg/surface / bg/surface | «Cards en listas: borde border/default» | `HbElevation.Flat` |
| Shadow/Raised | x 0, y 2, blur 8, spread 0, #111111 al 8 % (= alpha-black/200) | bg/surface / bg/surface | «Cards destacadas, sticky bars» | `HbElevation.Raised` |
| Shadow/Floating | x 0, y 8, blur 24, spread 0, #111111 al 16 % (= alpha-black/300) | bg/surface / bg/surface | «FAB, bottom sheet, tab bar flotante» | `HbElevation.Floating` |

Implementación: `Modifier.shadow(elevation)` de Compose usa el modelo de luz de Android (sombra ambiente + foco) y no
equivale a un desenfoque gaussiano. Para igualar al Figma, la API de sombras con desenfoque y desplazamiento de
Compose UI 1.9+ (`Modifier.dropShadow(…)`: radio = blur del Figma, desplazamiento y color con alfa; el BOM actual
`2024.12.01` no la trae → subir el BOM y comprobar la firma). Si no se sube, aproximar con `Modifier.shadow(…, ambientColor/spotColor con alfa)` y ajustar contra la captura del Figma
(Roborazzi). En Dark se mantiene la sombra y la superficie sigue en `bg/surface` (F15.39).

### 3.5 Rejilla y márgenes de pantalla

Foundations **no define rejilla ni márgenes**. En las pantallas se mide margen lateral de **16 dp (space/md)**
(p. ej. `Ajustes/Flujo 03 · Cambiar idioma`: marco en x 520, contenido en x 536). Propuesta: alias
`HbSpacing.screenHorizontal = md`, que cada spec de pantalla confirma. Marco de referencia compact 390 × 844 dp;
tablets y plegables en `adaptive.md` (P13).

### 3.6 Motion (citado fuera de Foundations)

La Portada nombra una colección «Motion» que ninguna página de Foundations documenta. Tokens que aparecen en otras
fichas:

| Token | Valor | Dónde |
|---|---|---|
| motion/duration/spinner | 800 ms, lineal («Una vuelta cada 800 ms») | Feedback · Spinner |
| motion/duration/fast | 220 ms (fundido) | Animaciones · Splash («Reducir movimiento») |
| motion/haptic/impact-light | Android `HapticFeedbackConstants.CONFIRM` / Compose `HapticFeedbackType.ContextClick` | Animaciones · Splash |

`HapticFeedbackType.ContextClick`/`Confirm` existen desde Compose UI 1.8; con el BOM actual usar
`LocalView.current.performHapticFeedback(HapticFeedbackConstants.CONFIRM)` (API 30+; en 26–29, `CONTEXT_CLICK`).
Resto de duraciones: P6 (**resuelto**: la colección «Motion» de la LIBRARY las da todas, `HbMotion` y `fig-tokens.md`).

---

## 4. Iconos (06 · Icons, Iconos · Equivalencias, Iconos · Android/iOS)

### 4.1 Sistema

Literal (06 · Icons): «Iconos propios por plataforma: Android con Material Symbols Sharp e iOS con SF Symbols, ambos
como vectores (se ven igual en cualquier ordenador). Cada concepto es un set con Plataforma (Android / iOS) y Grosor
(Regular / Semibold), de 24×24. Color siempre con tokens content/*. En los componentes el icono es una propiedad
Instance swap.»

Literal (Equivalencias): «Cada icono es un componente con la propiedad Plataforma. Android = Material Symbols Sharp
(Google, fuente oficial con relleno y grosor). iOS = SF Symbols (Apple, dentro de la fuente SF Pro, 9 grosores).
Grosor iOS: Regular en barras y listas, Semibold dentro de botones. Los iconos de marca (slash de «Subir Hit»,
metales, banderas) no cambian por plataforma.»

Parámetros Android:

| Eje | Valor |
|---|---|
| Estilo | **Sharp** (no Outlined ni Rounded) |
| Tamaño | 24 × 24 dp (tamaño óptico 24). Otros tamaños, solo si la ficha del componente lo pide (se escala el de 24) |
| Grosor | Regular = **wght 400**; Semibold = **wght 600** (el catálogo dibuja la variante Semibold de Android; ver P10 para cuándo se usa en Android) |
| Grado | 0 |
| Relleno | según el icono: columna «FILL» de §4.3 (lo dibujado en el Figma) |
| Color | `tint` con un token `content/*` (nunca el negro del vector) |
| Accesibilidad | decorativo → `contentDescription = null`; «Icon only necesita contentDescription (Android)» (ficha Button) |

Catálogo «Iconos · Android (Material Symbols Sharp) / iOS (SF Symbols)»: 85 conceptos en rejilla 5 × 17; cada concepto
son 4 glifos en este orden: Android Regular, iOS Regular, iOS Semibold, Android Semibold. 06 · Icons enseña los 40 más
usados (los del catálogo con su nombre Material).

### 4.2 Cómo traerlos a Android (recomendación)

| Opción | Peso en la app | Fidelidad | Veredicto |
|---|---|---|---|
| **Vector drawables generados de los ficheros oficiales** (`.claude/tools/symbols.py`, decisión A14) | ~0,5–1 KB por icono; solo los usados | exacta (mismo contorno que el Figma) | **Recomendada** |
| Fuente variable `MaterialSymbolsSharp[FILL,GRAD,opsz,wght].ttf` + ligaduras | 8,9 MB (TTF) en el APK | exacta y con ejes animables | No: peso, iconos como texto (semántica y RTL raras) |
| `material-icons-extended` (lo que hay hoy) | librería enorme (R8 la recorta) | **distinta**: son Material Icons, no Symbols Sharp | No; quitar la dependencia cuando no quede uso (34 ficheros hoy) |

Por qué la primera: sin dependencias ni fuentes en tiempo de ejecución, se tiñen con `Icon(tint = …)`, R8 no tiene
nada que recortar y es la misma geometría que pinta el Figma. Verificado (consulta a la API de GitHub):
`google/material-design-icons/symbols/web/<nombre>/materialsymbolssharp/<nombre>[_wght600][fill1]_24px.svg`
(peso 400 sin sufijo: `search_24px.svg`, `search_fill1_24px.svg`, `search_wght600_24px.svg`,
`search_wght600fill1_24px.svg`); el repo trae también los `.xml` de Android en `symbols/android/…` con el mismo nombre.
`symbols.py` ya construye esas URL.

Uso: `python3 .claude/tools/symbols.py <nombre>[:fill][:w600] …` → `res/drawable/ic_ms_<nombre>[_fill][_w600].xml`.
Acceso tipado: `HbIcons.Search = R.drawable.ic_ms_search`, etc. Iconos direccionales (chevrons, flechas): la app es
es/en (LTR); si algún día hay RTL, añadir `android:autoMirrored="true"`.

Comando con la lista completa en Regular (§4.3), para generar de una vez:

```
python3 .claude/tools/symbols.py search add chevron_forward chevron_backward arrow_back arrow_forward \
  arrow_downward arrow_upward keyboard_arrow_down keyboard_arrow_up notifications:fill close check person \
  person:fill error schedule:fill more_vert more_horiz swap_vert star star:fill stars settings:fill share:fill \
  favorite edit:fill delete:fill menu videocam:fill cameraswitch play_arrow upload groups groups:fill image:fill \
  photo:fill send:fill location_on:fill list account_circle check_indeterminate_small remove mic:fill \
  radio_button_checked check_box check_box_outline_blank wifi wifi_off videocam_off:fill mail:fill trophy \
  trophy:fill history trending_up trending_down info:fill logout language lock:fill gavel calculate:fill \
  forum:fill help:fill person_add:fill warning:fill lightbulb:fill visibility:fill cake:fill military_tech:fill \
  verified flag:fill chat_bubble:fill weight:fill calendar_today fitness_center leaderboard leaderboard:fill \
  monitoring group group:fill wc menu_book:fill
```

(Las variantes `:w600` solo cuando una ficha de componente pida Semibold en Android.)

### 4.3 Equivalencias Android / iOS (tabla completa, 85 conceptos)

Orden y nombres del PDF «Iconos · Equivalencias Android / iOS» (3 columnas). **FILL** = lo que dibuja el glifo de
Android en el Figma (revisado a 8× en el vector): `1` relleno, `0` contorno, `—` el icono no cambia con el relleno.
«Uso»: el Figma no asigna uso a cada icono; se indica cuando una ficha lo dice, si no, el concepto es el propio nombre.

| # | Concepto (Figma) | Material Symbol | FILL | Generar | SF Symbol (iOS) | Notas / uso |
|---|---|---|---|---|---|---|
| 1 | search | search | — | `search` | magnifyingglass | Search Field («Icono de búsqueda») |
| 2 | add | add | — | `add` | plus | |
| 3 | chevron_forward | chevron_forward | — | `chevron_forward` | chevron.right | |
| 4 | chevron_backward | chevron_backward | — | `chevron_backward` | chevron.left | |
| 5 | arrow_back | arrow_back | — | `arrow_back` | arrow.left | |
| 6 | arrow_forward | arrow_forward | — | `arrow_forward` | arrow.right | |
| 7 | arrow_downward | arrow_downward | — | `arrow_downward` | arrow.down | trazo más grueso que arrow_back: es el diseño del símbolo |
| 8 | arrow_upward | arrow_upward | — | `arrow_upward` | arrow.up | |
| 9 | keyboard_arrow_down | keyboard_arrow_down | — | `keyboard_arrow_down` | chevron.down | |
| 10 | keyboard_arrow_up | keyboard_arrow_up | — | `keyboard_arrow_up` | chevron.up | |
| 11 | notifications | notifications | 1 | `notifications:fill` | bell.fill | |
| 12 | close | close | — | `close` | xmark | Sheet Header («botón de cerrar») |
| 13 | check | check | — | `check` | checkmark | Option Row seleccionado |
| 14 | person | person | 1 (dibujado) | `person` y `person:fill` | person.fill | la fila no dice FILL 1 pero se dibuja relleno (P9) |
| 15 | person (FILL 1) | person | 1 | `person:fill` | person.fill | |
| 16 | error | error | 0 | `error` | exclamationmark.circle.fill | iOS relleno, Android contorno |
| 17 | schedule | schedule | 1 | `schedule:fill` | clock.fill | |
| 18 | more_vert | more_vert | — | `more_vert` | ellipsis | iOS es horizontal |
| 19 | more_horiz | more_horiz | — | `more_horiz` | ellipsis | |
| 20 | swap_vert | swap_vert | — | `swap_vert` | arrow.up.arrow.down | |
| 21 | star | star | 0 | `star` | star | |
| 22 | star (FILL 1) | star | 1 | `star:fill` | star.fill | en 06 · Icons se rotula «star_filled» |
| 23 | stars | stars | 0 | `stars` | star.circle.fill | |
| 24 | settings | settings | 1 | `settings:fill` | gearshape.fill | |
| 25 | share | share | 1 | `share:fill` | square.and.arrow.up.fill | glifo distinto por plataforma (nodos en Android) |
| 26 | favorite | favorite | 0 | `favorite` | heart | |
| 27 | aplauso (icono propio) | — (propio) | — | `ic_hb_clap` desde PDF (§5.6) | hands.clap | Comment Row: «Contador de apoyos (Claps)» |
| 28 | aplauso propio (en rojo) | — (propio) | — | mismo `ic_hb_clap`, teñido en rojo | hands.clap.fill | en Android es el mismo dibujo en rojo (P11) |
| 29 | edit | edit | 1 | `edit:fill` | pencil | |
| 30 | delete | delete | 1 | `delete:fill` | trash.fill | |
| 31 | menu | menu | — | `menu` | line.3.horizontal | |
| 32 | videocam | videocam | 1 | `videocam:fill` | video.fill | |
| 33 | cameraswitch | cameraswitch | 0 | `cameraswitch` | camera.rotate | |
| 34 | play_arrow | play_arrow | 0 | `play_arrow` | play.fill | Android triángulo en contorno; iOS relleno |
| 35 | upload | upload | — | `upload` | tray.and.arrow.up.fill | |
| 36 | groups | groups | 1 (dibujado) | `groups` y `groups:fill` | person.3.fill | P9 |
| 37 | groups (FILL 1) | groups | 1 | `groups:fill` | person.3.fill | |
| 38 | image | image | 1 | `image:fill` | photo.fill | |
| 39 | photo | photo | 1 | `photo:fill` | photo.fill | |
| 40 | send | send | 1 | `send:fill` | paperplane.fill | |
| 41 | location_on | location_on | 1 | `location_on:fill` | mappin | |
| 42 | list | list | — | `list` | list.bullet | |
| 43 | account_circle | account_circle | 0 | `account_circle` | person.crop.circle.fill | círculo en contorno con figura maciza |
| 44 | check_indeterminate_small | check_indeterminate_small | — | `check_indeterminate_small` | minus | Checkbox indeterminado (el PDF parte el nombre en «check_indeterminate_sm / all») |
| 45 | remove | remove | — | `remove` | minus | |
| 46 | mic | mic | 1 | `mic:fill` | mic.fill | |
| 47 | radio_button_checked | radio_button_checked | — | `radio_button_checked` | largecircle.fill.circle | Radio |
| 48 | check_box | check_box | 0 | `check_box` | checkmark.circle.fill | Checkbox; iOS usa círculo |
| 49 | check_box_outline_blank | check_box_outline_blank | — | `check_box_outline_blank` | circle | Checkbox vacío; iOS círculo |
| 50 | wifi | wifi | — | `wifi` | wifi | |
| 51 | wifi_off | wifi_off | — | `wifi_off` | wifi.slash | |
| 52 | videocam_off | videocam_off | 1 | `videocam_off:fill` | video.slash.fill | |
| 53 | mail | mail | 1 | `mail:fill` | envelope.fill | |
| 54 | trophy | trophy | 1 (dibujado) | `trophy` y `trophy:fill` | trophy.fill | P9 |
| 55 | trophy (FILL 1) | trophy | 1 | `trophy:fill` | trophy.fill | |
| 56 | history | history | — | `history` | clock.arrow.circlepath | |
| 57 | trending_up | trending_up | — | `trending_up` | chart.line.uptrend.xyaxis | |
| 58 | trending_down | trending_down | — | `trending_down` | chart.line.downtrend.xyaxis | |
| 59 | info | info | 1 | `info:fill` | info.circle.fill | |
| 60 | logout | logout | — | `logout` | rectangle.portrait.and.arrow.right.fill | |
| 61 | language | language | — | `language` | globe | |
| 62 | lock | lock | 1 | `lock:fill` | lock.fill | |
| 63 | gavel | gavel | — | `gavel` | building.columns.fill | concepto distinto por plataforma (mazo / edificio) |
| 64 | calculate | calculate | 1 | `calculate:fill` | plus.forwardslash.minus | |
| 65 | forum | forum | 1 | `forum:fill` | bubble.left.and.bubble.right | |
| 66 | help | help | 1 | `help:fill` | questionmark.circle.fill | |
| 67 | person_add | person_add | 1 | `person_add:fill` | person.badge.plus.fill | |
| 68 | warning | warning | 1 | `warning:fill` | exclamationmark.triangle.fill | |
| 69 | lightbulb | lightbulb | 1 | `lightbulb:fill` | lightbulb.fill | |
| 70 | visibility | visibility | 1 | `visibility:fill` | eye.fill | |
| 71 | cake | cake | 1 | `cake:fill` | birthday.cake.fill | |
| 72 | military_tech | military_tech | 1 | `military_tech:fill` | medal.fill | |
| 73 | verified | verified | 0 | `verified` | checkmark.seal.fill | |
| 74 | flag | flag | 1 | `flag:fill` | flag.fill | |
| 75 | chat_bubble | chat_bubble | 1 | `chat_bubble:fill` | bubble.left.fill | |
| 76 | weight | weight | 1 | `weight:fill` | scalemass.fill | |
| 77 | calendar_today | calendar_today | 0 | `calendar_today` | calendar | contorno con cabecera maciza |
| 78 | fitness_center | fitness_center | — | `fitness_center` | dumbbell.fill | |
| 79 | leaderboard | leaderboard | 1 (dibujado) | `leaderboard` y `leaderboard:fill` | chart.bar.fill | P9 |
| 80 | monitoring | monitoring | — | `monitoring` | chart.line.uptrend.xyaxis | |
| 81 | group · fill | group | 1 | `group:fill` | person.2.fill | |
| 82 | wc | wc | — | `wc` | person.2.fill (provisional) | |
| 83 | group | group | 1 (dibujado) | `group` y `group:fill` | person.2.fill | P9 |
| 84 | leaderboard · fill | leaderboard | 1 | `leaderboard:fill` | chart.bar.fill | |
| 85 | menu_book | menu_book | 1 | `menu_book:fill` | book.fill | |

Iconos de marca que «no cambian por plataforma» y no están en esta tabla: slash de «Subir Hit» (Buttons · FAB / Tab
Bar · Subir hit), metales (ranking) y banderas (ranking · FLAGS). Se extraen de su PDF con el método de §5.6 y los
documenta su spec (`ds-actions.md`, `ranking.md`).

---

## 5. Marca (Design System/Brand)

Brand · Portada: «Marca de HitBosss: logo, isotipo, icono de app e ilustración.» «4 componentes · Android · iOS ·
Light · Dark». Categoría de los cuatro: **Marca pura** — «Idéntico en Android e iOS.» En todas las fichas: «Igual en
Android e iOS. Cambia el modo de la variable Theme, no el componente.» Las cuatro «Etiqueta · componente principal»
son solo rótulos del lienzo («COMPONENTE PRINCIPAL · MARCA/LOGO», «· ISOTIPO», «· ICONO DE APP», «· ILUSTRACIÓN»).

### 5.1 Marca/Logo (Ficha · Marca/Logo, 11.01; vector en `Brand/Marca/Logo.pdf`, 337 × 470 pt)

- Descripción: «Logo de HitBosss. Horizontal: cabeceras y tarjetas compartibles. Vertical: Splash y formatos
  cuadrados o verticales. Isotipo: icono de app y espacios menores de 120 px.»
- Cuándo usarlo: «Horizontal en cabeceras y tarjetas compartibles.» «Vertical en Splash y formatos cuadrados o
  verticales.» «Isotipo en espacios menores de 120 px.» → en Android: si el ancho disponible < 120 dp, isotipo.
- Cuándo no: «Deformarlo o recolorearlo fuera de los tokens de marca.»
- Anatomía: 1 **Isotipo** «Rojo de marca (background/brand/default)» = `bg/brand` #E00038 en ambos modos;
  2 **Palabra** «HitBosss en content/interface/primary» = `content/primary` (#111111 en Light, #FFFFFF en Dark).
- Variantes: «Ejes de variante: Variante (3). Sin propiedades adicionales.» Horizontal · Vertical · Isotipo.
- Desarrollo: «Igual en Android e iOS.» «Usar siempre el componente, no recortes.»
- Accesibilidad: «Etiqueta «HitBosss» cuando el logo es el único identificador.»

Medidas (medidas en el vector de `Marca/Logo.pdf`, pt = dp):

| Variante | Caja del dibujo | Isotipo | Palabra | Separación | Recorte para extraer (`--crop X Y W H`) |
|---|---|---|---|---|---|
| Horizontal | 233 × 50 | 47,6 × 49,7 (a la izquierda) | 176 × 26,3, centrada en vertical | 8,5 entre isotipo y palabra | `38 39 233 50` |
| Vertical | 255 × 151 | 80,6 × 85,7, centrado arriba | 255 × 38 debajo | 27 entre isotipo y palabra | `41 135 255 151` |
| Isotipo | 91,6 × 97,7 | — | — | — | `38 333 92 98` |

Zona de respeto y tamaños mínimos: **no definidos** (P12). Se escala proporcionalmente (vector) al tamaño que pida
cada pantalla (Splash, cabeceras, tarjeta compartible).

### 5.2 Isotipo (Ficha · Isotipo, 11.02; vector en `Brand/Marca/Isotipo.pdf`, 24 × 24 pt)

- «Isotipo oficial de HitBosss. Proporción 229×250, centrado en 24×24. Relleno en rojo de marca; cambia el color en
  la instancia (blanco sobre fondos de color o fotos).»
- Cuándo: «Marca pequeña en 24×24.» «Blanco sobre fondos de color o fotos.» Cuándo no: «Cambiar su proporción
  (229×250).»
- Anatomía: «Vector en rojo de marca; el color se cambia en la instancia.» Sin variantes. Light y Dark: rojo igual.
- Accesibilidad: «Decorativo salvo que sea el único identificador de la marca.»
- Medido: dibujo de 21,98 × 24 dentro del marco 24 × 24 (x 1,01–22,99). Un solo trazado, relleno #E00038.

Vector drawable (extraído del PDF y verificado contra el render de Ghostscript; `tint` para blanco):

```xml
<!-- res/drawable/ic_brand_isotipo.xml -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#E00038"
        android:pathData="M6.057,10.681L11.504,3.815C12.102,3.062 12.912,2.639 13.758,2.639L17.939,2.639L13.781,7.328L15.951,7.328C16.454,7.328 16.938,7.076 17.296,6.625L22.990,0L13.760,0C12.361,0 11.018,0.701 10.029,1.949L1.008,13.319L17.939,13.319L12.492,20.185C11.890,20.945 11.090,21.361 10.238,21.361L6.057,21.361L10.156,16.652L7.986,16.652C7.482,16.652 6.998,16.904 6.641,17.355L1.008,24L10.240,24C11.649,24 12.974,23.308 13.971,22.051L22.992,10.681Z" />
</vector>
```

### 5.3 Icono de app (Ficha · Icono de app, 11.03; vector en `Brand/Marca/Icono de app.pdf`, 96 × 56 pt)

- «Marca de HitBosss para Live Activity (App: cuadrado redondeado) y notificación de Android (Notificación:
  círculo). Isotipo blanco sobre rojo de marca.»
- Cuándo: «App en la Live Activity de iOS.» «Notificación en la notificación de Android.» Cuándo no: «Como logo de
  cabecera: usa Marca/Logo.»
- Anatomía: 1 **Fondo** «Rojo de marca; cuadrado redondeado o círculo según Forma.» 2 **Isotipo** «Blanco.»
- Variantes: «Ejes de variante: Forma (2).» App · Notificación. Igual en Light y Dark. Accesibilidad: «Decorativo.»
- Medido: ambas formas 24 × 24 dp; **App** = cuadrado con radio 6,5 dp; **Notificación** = círculo de 24 dp;
  isotipo blanco de 12,09 × 13,2 dp centrado (x 5,96–18,05, y 5,40–18,60). Recortes: App `16 16 24 24`,
  Notificación `56 16 24 24` (con `--skip-color 000000`).
- Uso en Android: la ficha «Notificación de subida» usa «Icono de app (Notificación)». En Android el icono pequeño de
  una notificación **tiene que ser una silueta monocroma**: `ic_stat_hitbosss` = isotipo en blanco (el trazado de
  §5.2 escalado a ~20 dp de alto dentro de 24 dp) y `setColor(#E00038)`; el sistema dibuja el círculo de color.

**Icono del launcher (adaptive icon)**: el Figma **no lo da** (Icono de app es para Live Activity y notificación).
Propuesta, a confirmar (P14), siguiendo la variante «App»:
- `ic_launcher_background`: color sólido #E00038 (`bg/brand`).
- `ic_launcher_foreground`: isotipo blanco en un lienzo de 108 dp; alto del isotipo = 55 % del icono visible (13,2/24,
  como en «App») ≈ 40 dp sobre los 72 dp visibles, centrado (cabe en la zona segura de 66 dp).
- `ic_launcher_monochrome`: el mismo isotipo (iconos temáticos de Android 13+).
- Icono de Play Store 512 × 512 con la misma composición.
Hoy `mipmap-anydpi-v26/ic_launcher.xml` usa `drawable-nodpi/ic_launcher_image.png` (3.x) como fondo y un primer
plano transparente; `drawable/ic_launcher_foreground.xml` (provisional: «mancuerna blanca centrada») y
`ic_launcher_background.xml` (#D41568) no se usan. Todo se sustituye.

### 5.4 Ilustración «Levantamiento» (Ficha · Ilustración, 11.04; vector en `Brand/Ilustración/Levantamiento.pdf`, 40 × 40 pt)

- «Ilustración de marca, igual en Android e iOS: persona levantando una barra. Se usa en el botón de grabación del
  paso 2 («Pasar al levantamiento»).»
- Cuándo: «Botón de grabación del paso 2.» Cuándo no: «Sobre otro fondo sin cambiar el relleno de «icon».»
- Anatomía: 1 **Icono** «Vector. Color por defecto content/brand/on-brand.» = `content/on-brand` (blanco).
- Desarrollo: «Igual en Android e iOS.» «Cambiar el relleno de «icon» si va sobre otro fondo.» → `tint`.
- Accesibilidad: «Decorativa.»
- Medido: dibujo de 36,5 × 37,5 en 40 × 40, **un trazado con relleno par-impar** (`android:fillType="evenOdd"`
  obligatorio, si no se rellenan los huecos). En la ficha Light la muestra es blanca sobre blanco (invisible): es así
  en el Figma.

### 5.5 Light y Dark de la marca

| Pieza | Light | Dark |
|---|---|---|
| Isotipo (en Logo y suelto) | #E00038 | #E00038 |
| Palabra «HitBosss» | content/primary #111111 | content/primary #FFFFFF |
| Icono de app | fondo #E00038, isotipo blanco | igual |
| Ilustración | content/on-brand (blanco) | igual |

Cómo se pinta en Android: el logo tiene dos colores (isotipo rojo fijo + palabra que cambia con el modo) y un `tint`
lo pintaría todo de un color. Se generan **dos drawables por variante**: `ic_brand_logo_horizontal.xml` (palabra
#111111, la del PDF) y `ic_brand_logo_horizontal_dark.xml` (misma geometría, palabra #FFFFFF); igual para
`ic_brand_logo_vertical`. `HbLogo(variant)` elige con `HbTheme.colors.isDark`. No usar `drawable-night/`: los
recursos siguen al modo del sistema y no respetarían las piezas con modo Dark forzado (§6).

### 5.6 Extracción de los assets (herramientas comprobadas en esta máquina)

`which`: **gs** (Ghostscript 10.07), **rsvg-convert**, **magick** (ImageMagick 7.1) y Python 3 con Pillow y
fontTools. **No** hay `inkscape`, `pdf2svg`, `mutool` ni `pdftocairo`.

Los PDFs de Brand son vectores puros (rellenos planos, sin degradados; el Logo usa grupos de transparencia sin
efecto visible). Camino recomendado: **vector drawable** con un conversor propio PDF → VectorDrawable/SVG (Anexo A,
`pdf2vec.py`, ~90 líneas, solo Ghostscript para descomprimir). Verificado: el render de cada SVG generado
(`rsvg-convert`) coincide con el de Ghostscript (≤ 14 píxeles distintos de 2,5 M en el logo; 0 en la ilustración).
PNG por densidad (`gs -sDEVICE=pngalpha -r<ppp>`; nunca `qlmanage`, que rellena de blanco) solo si algún asset no se
pudiera vectorizar; no es el caso de ninguno de Brand.

| Asset | Comando (desde la raíz del repo, PDF en `…/Figma/Scope/Design System/…`) | Recurso |
|---|---|---|
| Isotipo | `pdf2vec.py "Brand/Marca/Isotipo.pdf" ic_brand_isotipo.xml` | `drawable/ic_brand_isotipo.xml` (o copiar el XML de §5.2) |
| Logo horizontal | `pdf2vec.py "Brand/Marca/Logo.pdf" ic_brand_logo_horizontal.xml --skip-color 000000 --crop 38 39 233 50` | `drawable/ic_brand_logo_horizontal.xml` + copia `_dark` con la palabra en #FFFFFF |
| Logo vertical | `… --skip-color 000000 --crop 41 135 255 151` | `drawable/ic_brand_logo_vertical.xml` + copia `_dark` |
| Isotipo del Logo | `… --skip-color 000000 --crop 38 333 92 98` | solo si se necesita el grande (si no, `ic_brand_isotipo`) |
| Icono de app · App | `pdf2vec.py "Brand/Marca/Icono de app.pdf" ic_brand_app.xml --skip-color 000000 --crop 16 16 24 24` | `drawable/ic_brand_app.xml` |
| Icono de app · Notificación | `… --skip-color 000000 --crop 56 16 24 24` | `drawable/ic_brand_app_circle.xml` |
| Ilustración | `pdf2vec.py "Brand/Ilustración/Levantamiento.pdf" ic_brand_lift.xml` | `drawable/ic_brand_lift.xml` (`evenOdd`) |
| Aplauso (Android) | `pdf2vec.py "Foundations/Iconos · Equivalencias Android/iOS.pdf" ic_hb_clap.xml --skip-color FFFFFF --crop 40 1112 24 24` | `drawable/ic_hb_clap.xml` (contorno, 24 dp; teñir) |

`--skip-color 000000` descarta la máscara/fondo del marco que Figma mete como relleno negro; `FFFFFF`, el fondo
blanco de la página. Tras generar, cambiar el `fillColor` a `#000000` en los que se tiñen (isotipo, ilustración,
aplauso) o dejar el color y usar `tint` (el tint sustituye el color).

---

## 6. Modo oscuro

- El Figma documenta todo en «Light · Dark» y define los valores Dark de cada token (§1.3), pero **no dice cómo se
  elige el modo**. En Ajustes no hay ningún flujo de apariencia/tema (los 13 flujos: perfil, privacidad, idioma,
  sistema de medida, Hits pendientes, reglas, guía, calculadora, soporte, feedback, invitar, cerrar sesión,
  eliminar cuenta). → **Sigue al sistema**: `HbTheme(darkTheme = isSystemInDarkTheme())` (decisión A5). Sin ajuste
  propio (P15).
- Piezas con **modo fijo** aunque el sistema esté en claro (de otras fichas): Hero «Fija el modo Dark… Modo Dark
  fijo»; Live Activity / notificación de subida «Siempre en oscuro (modo Theme=Dark)»; Header colapsado «con fondo
  oscuro fijo»; Visor · Foto de perfil «Fondo siempre oscuro». En Compose: envolver esa pieza en
  `HbTheme(darkTheme = true) { … }` (solo cambia los `CompositionLocal`; no toca el resto de la pantalla).
- Diferencias de token Light → Dark (resumen): canvas blanco → #111111; surface blanco → grey/800; subtle/disabled
  grey/100 → grey/700; muted grey/200 → grey/600; inverse negro → grey/100; los *-subtle de color pasan a su tono 800;
  los content de color pasan a su tono 400 (salvo warning, P2); los border de metal a 400; border/error y border/focus
  a 400; bg/brand y bg/error no cambian; metal-surface a los grises teñidos; overlay de 56 % a 72 %; pressed de
  negro 8 % a blanco 8 %.
- Ventana: hoy `themes.xml` usa `android:Theme.Material.Light.NoActionBar` con `windowBackground` blanco → en Dark se
  vería un destello blanco al abrir. Añadir `values-night/themes.xml` con `windowBackground` #111111 (bg/canvas
  Dark) y barras del sistema transparentes con iconos según el modo (`enableEdgeToEdge()` con `SystemBarStyle.auto`).

---

## 7. Propuesta del theme Compose

Paquete `presentation/designsystem/theme/` (nombres de `01-architecture.md`). Acceso con los nombres del Figma en
camelCase: `bg/canvas` → `HbTheme.colors.bgCanvas`, `content/primary` → `HbTheme.colors.contentPrimary` (el ejemplo
`textPrimary` de la arquitectura se llama `contentPrimary`), `Title/L` → `HbTheme.type.titleL`.

```kotlin
// HbPalette.kt — primitivas (internal: las pantallas no las ven)
internal object HbPalette {
    val White = Color(0xFFFFFFFF); val Black = Color(0xFF111111)
    val Grey100 = Color(0xFFF4F4F4) /* … todas las de §1.1 … */; val Grey800 = Color(0xFF1C1C1C)
    val Red100 = Color(0xFFFEF0EF) /* … */; val Red500 = Color(0xFFE00038)
    // Orange, Green, Amber, Blue, Gold, Silver, Bronze 100–800 (§1.1)
    fun alphaBlack(a: Float) = Black.copy(alpha = a)   // 0.04, 0.08, 0.16, 0.24, 0.40, 0.56, 0.72, 0.88
    fun alphaWhite(a: Float) = White.copy(alpha = a)
}

// HbColors.kt
@Immutable data class HbMetal(val surface: Color, val start: Color, val end: Color, val edge: Color, val ink: Color) {
    val medalBrush: Brush get() = Brush.verticalGradient(listOf(start, end))
    val medalBorder: Color get() = edge.copy(alpha = 0.7f)
}

@Immutable data class HbColors(
    // bg (18)
    val bgCanvas: Color, val bgSurface: Color, val bgSubtle: Color, val bgMuted: Color,
    val bgInverse: Color, val bgInversePressed: Color, val bgPressed: Color,
    val bgBrand: Color, val bgBrandPressed: Color, val bgBrandSubtle: Color,
    val bgDisabled: Color, val bgOverlay: Color,
    val bgError: Color, val bgErrorPressed: Color, val bgErrorSubtle: Color,
    val bgSuccessSubtle: Color, val bgWarningSubtle: Color, val bgInfoSubtle: Color,
    // content (13)
    val contentPrimary: Color, val contentSecondary: Color, val contentTertiary: Color, val contentDisabled: Color,
    val contentInverse: Color, val contentInverseSecondary: Color, val contentOnBrand: Color, val contentOnColor: Color,
    val contentBrand: Color, val contentError: Color, val contentSuccess: Color, val contentWarning: Color,
    val contentInfo: Color,
    // border (9)
    val borderDefault: Color, val borderStrong: Color, val borderInverse: Color, val borderBrand: Color,
    val borderError: Color, val borderFocus: Color, val borderGold: Color, val borderSilver: Color, val borderBronze: Color,
    // metal (15)
    val gold: HbMetal, val silver: HbMetal, val bronze: HbMetal,
    val isDark: Boolean,
)

val LightHbColors = HbColors(
    bgCanvas = HbPalette.White, bgSurface = HbPalette.White, bgSubtle = HbPalette.Grey100, /* … tabla §1.3, Light … */
    bgPressed = HbPalette.alphaBlack(0.08f), bgOverlay = HbPalette.alphaBlack(0.56f),
    contentTertiary = Color(0xFF6B6B6B), /* valor de la muestra; P1 */
    gold = HbMetal(Color(0xFFF7EDD4), Color(0xFFF2D992), Color(0xFFDEC16B), Color(0xFFC7A653), Color(0xFF2B1F00)),
    /* … */ isDark = false,
)
val DarkHbColors = HbColors(
    bgCanvas = HbPalette.Black, bgSurface = HbPalette.Grey800, bgSubtle = HbPalette.Grey700, /* … §1.3, Dark … */
    bgPressed = HbPalette.alphaWhite(0.08f), bgOverlay = HbPalette.alphaBlack(0.72f),
    gold = LightHbColors.gold.copy(surface = Color(0xFF4E4731)), /* silver #484B4E, bronze #4B4137 */
    /* … */ isDark = true,
)

// HbTypography.kt
@Immutable data class HbTextStyle(val style: TextStyle, val allCaps: Boolean = false)
@Immutable data class HbTypography(
    val displayXl: HbTextStyle, val displayL: HbTextStyle, val displayM: HbTextStyle,
    val titleL: HbTextStyle, val titleM: HbTextStyle, val titleS: HbTextStyle,
    val figureXl: HbTextStyle, val figureL: HbTextStyle, val figureM: HbTextStyle, val figureS: HbTextStyle,
    val bodyL: HbTextStyle, val bodyLSemiBold: HbTextStyle, val bodyLBold: HbTextStyle, val bodyLUnderline: HbTextStyle,
    val bodyM: HbTextStyle, val bodyMSemiBold: HbTextStyle, val bodyMBold: HbTextStyle, val bodyMUnderline: HbTextStyle,
    val bodyS: HbTextStyle, val bodySSemiBold: HbTextStyle, val bodySBold: HbTextStyle, val bodySUnderline: HbTextStyle,
    val labelL: HbTextStyle, val labelLSemiBold: HbTextStyle, val labelLBold: HbTextStyle, val labelLUnderline: HbTextStyle,
    val labelM: HbTextStyle, val labelMSemiBold: HbTextStyle, val labelMBold: HbTextStyle, val labelMUnderline: HbTextStyle,
    val labelS: HbTextStyle, val labelSSemiBold: HbTextStyle, val labelSBold: HbTextStyle,
)
val SairaCondensed = FontFamily(Font(R.font.saira_condensed_bold, FontWeight.Bold),
                                Font(R.font.saira_condensed_extrabold, FontWeight.ExtraBold))
val Barlow = FontFamily(Font(R.font.barlow_regular, FontWeight.Normal), Font(R.font.barlow_medium, FontWeight.Medium),
                        Font(R.font.barlow_semibold, FontWeight.SemiBold), Font(R.font.barlow_bold, FontWeight.Bold))
private fun hb(family: FontFamily, weight: FontWeight, size: Int, line: Int, trackingEm: Float = 0f,
               caps: Boolean = false, underline: Boolean = false) = HbTextStyle(
    TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp,
        letterSpacing = trackingEm.em, textDecoration = if (underline) TextDecoration.Underline else null,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        platformStyle = PlatformTextStyle(includeFontPadding = false)),
    allCaps = caps)
// p. ej. displayXl = hb(SairaCondensed, FontWeight.ExtraBold, 48, 48, -0.01f, caps = true)
//        labelLUnderline = hb(Barlow, FontWeight.SemiBold, 15, 20, 0.04f, caps = true, underline = true)  (tabla §2.2)

@Composable fun HbText(text: String, style: HbTextStyle, modifier: Modifier = Modifier,
                       color: Color = HbTheme.colors.contentPrimary, /* maxLines, overflow, textAlign… */) =
    Text(if (style.allCaps) text.toUpperCase(LocaleList.current) else text, modifier, color = color, style = style.style)

// HbDimens.kt — no dependen del modo
object HbSpacing { val none = 0.dp; val xs3 = 2.dp; val xs2 = 4.dp; val xs = 8.dp; val sm = 12.dp; val md = 16.dp
    val lg = 20.dp; val xl = 24.dp; val xl2 = 32.dp; val xl3 = 40.dp; val xl4 = 48.dp; val xl5 = 64.dp; val xl6 = 80.dp
    val screenHorizontal = md }
object HbRadius { val none = 0.dp; val xs2 = 4.dp; val xs = 8.dp; val sm = 12.dp; val md = 16.dp; val xl = 24.dp }
object HbBorder { val thin = 1.dp; val thick = 2.dp }
@Immutable data class HbShadow(val offsetY: Dp, val blur: Dp, val alpha: Float)
enum class HbElevation(val shadow: HbShadow?) {
    Flat(null), Raised(HbShadow(2.dp, 8.dp, 0.08f)), Floating(HbShadow(8.dp, 24.dp, 0.16f)) }
// Modifier.hbElevation(level, shape): Flat → border(HbBorder.thin, colors.borderDefault, shape);
// Raised/Floating → sombra #111111 con alpha (dropShadow si Compose UI ≥ 1.9) y fondo bgSurface (Light y Dark, F15.39).
object HbMotion { const val durationFastMs = 220; const val durationSpinnerMs = 800 }

// HbTheme.kt
val LocalHbColors = staticCompositionLocalOf { LightHbColors }
val LocalHbTypography = staticCompositionLocalOf { DefaultHbTypography }

object HbTheme {
    val colors: HbColors @Composable @ReadOnlyComposable get() = LocalHbColors.current
    val type: HbTypography @Composable @ReadOnlyComposable get() = LocalHbTypography.current
    val spacing = HbSpacing; val radius = HbRadius; val border = HbBorder
}

@Composable
fun HbTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkHbColors else LightHbColors
    CompositionLocalProvider(LocalHbColors provides colors, LocalHbTypography provides DefaultHbTypography) {
        MaterialTheme(colorScheme = colors.toColorScheme(), typography = DefaultHbTypography.toMaterial(),
                      shapes = HbShapes) {
            CompositionLocalProvider(LocalContentColor provides colors.contentPrimary, content = content)
        }
    }
}
```

**Mapeo a Material 3** (para que los componentes Material que se usen tal cual — `ModalBottomSheet`, `Snackbar`,
`Switch`, `TextField` si se reutiliza, `DatePicker`… — salgan con los tokens):

| `ColorScheme` | Token | | `ColorScheme` | Token |
|---|---|---|---|---|
| primary | bgBrand | | background | bgCanvas |
| onPrimary | contentOnBrand | | onBackground | contentPrimary |
| primaryContainer | bgBrandSubtle | | surface | bgSurface |
| onPrimaryContainer | contentBrand | | onSurface | contentPrimary |
| inversePrimary | content/brand del modo contrario (red/400 en Light, red/500 en Dark) | | surfaceVariant | bgSubtle |
| secondary | bgInverse | | onSurfaceVariant | contentSecondary |
| onSecondary | contentInverse | | surfaceTint | **Color.Transparent** (sin tinte rojo por elevación tonal) |
| secondaryContainer | bgMuted | | inverseSurface | bgInverse |
| onSecondaryContainer | contentPrimary | | inverseOnSurface | contentInverse |
| tertiary | contentInfo | | outline | borderStrong |
| onTertiary | contentInverse | | outlineVariant | borderDefault |
| tertiaryContainer | bgInfoSubtle | | scrim | bgOverlay |
| onTertiaryContainer | contentInfo | | surfaceContainerLowest | bgCanvas |
| error | contentError (texto de error legible en Dark) | | surfaceContainerLow / surfaceContainer | bgSurface |
| onError | contentInverse | | surfaceContainerHigh | bgSurface (F15.41: diálogos y selectores Material como las superficies elevadas) |
| errorContainer | bgErrorSubtle | | surfaceContainerHighest | bgMuted |
| onErrorContainer | contentError | | surfaceBright / surfaceDim | bgSubtle / bgCanvas |

| `Typography` M3 | Estilo | | `Shapes` M3 | Radio |
|---|---|---|---|---|
| displayLarge / Medium / Small | Display/XL / L / M | | extraSmall | radius/2xs 4 |
| headlineLarge / Medium / Small | Title/L / M / S | | small | radius/xs 8 |
| titleLarge / Medium / Small | Body/L / M / S SemiBold | | medium | radius/sm 12 |
| bodyLarge / Medium / Small | Body/L / M / S Regular | | large | radius/md 16 |
| labelLarge / Medium / Small | Label/L Bold / Label/M SemiBold / Label/S Medium | | extraLarge | radius/xl 24 (bottom sheet) |

Los estilos M3 no ponen mayúsculas: los componentes `Hb*` usan `HbText`/`allCaps`; el mapeo M3 es solo red de
seguridad. Ripple: lo pinta M3 con el color de contenido; los estados «pressed» con token propio
(bg/brand-pressed, bg/error-pressed, bg/inverse-pressed, bg/pressed) los aplica cada `Hb*` según su spec.

---

## 8. Comparación con el theme actual (`presentation/designsystem/theme/`)

| Hoy | Qué es | 4.0 |
|---|---|---|
| `Color.kt` | Paleta 3.x portada de `Colors.xcassets` de iOS: Primary rosa #D41568, Secondary azul #156CD5, grises cálidos (#66575D…), Error granate #962828, Success, Warning, Yellow, Green, LemonGreen, Blue, SkyBlue, Aqua, Orange, Brown, Purple, Red (83 `val`) | **Se sustituye entero** por `HbPalette` (§1.1) + `HbColors` claro/oscuro (§1.3). Marca #D41568 → **#E00038**; grises neutros puros; error pasa a naranja (#D63A10/#AD2800); nuevos oro/plata/bronce y metal. Ningún valor se reutiliza |
| `Type.kt` (`HitbosssType`, `InterFontFamily`) | Inter Regular/SemiBold/Italic; titleScreen 30/36 … bodySmall 12/16 | **Se sustituye** por `HbTypography` (33 estilos, Saira Condensed + Barlow). Sin itálicas. Se borran `inter_*.ttf` |
| `Theme.kt` (`HitbosssTheme`) | `lightColorScheme` solo claro («La app iOS es light-only»), sin shapes | **Se sustituye** por `HbTheme` (claro/oscuro por sistema, `CompositionLocal`, `colorScheme` completo con `surfaceTint` transparente, `typography`, `shapes`) |
| `res/values/themes.xml` | `android:Theme.Material.Light.NoActionBar`, fondo blanco | Añadir `values-night` con fondo #111111 (§6) |
| `material-icons-extended` + `Icons.Filled/Outlined/AutoMirrored…` (34 ficheros) | Material Icons | `ic_ms_*` (Material Symbols Sharp) + `HbIcons`; quitar la dependencia al final |
| `drawable-nodpi/im_logo_color_white.png`, `im_logo_white_horizontal.png`, `im_launch.png`, `ic_launcher_image.png`, `drawable/ic_launcher_foreground.xml` (provisional), `ic_launcher_background.xml` (#D41568) | Marca 3.x en PNG | Vectores de §5 y adaptive icon nuevo (§5.3) |
| `Color(0x…)` sueltos | 93 apariciones en `app/src/main/java` | Prohibidos: siempre `HbTheme.colors.*` |

Transición (A4): conviven `HitbosssTheme` y `HbTheme`. Las áreas ya migradas se envuelven en `HbTheme`; las viejas
siguen en `HitbosssTheme` (claro), porque con colores fijos 3.x se romperían en Dark. Cuando migre la última área,
`HbTheme` pasa a la raíz y F10 borra `Color.kt`, `Type.kt`, `Theme.kt`, las Inter y los PNG de marca 3.x.

---

## 9. Preguntas y contradicciones del Figma

| # | Qué | Dónde | Propuesta mientras tanto |
|---|---|---|---|
| P1 | `content/tertiary` Light: el rótulo dice «→ grey/500» (#737373) pero la muestra es **#6B6B6B** (no es ninguna primitiva) | 02 · Colour, r3c0 [169,3451] | Usar #6B6B6B (la muestra es el valor real de la variable). Ambos pasan AA |
| P2 | `content/warning` Dark: rótulo «→ amber/400» (#F6B04A) pero la muestra es **#FDDDB6** (= amber/200) | 02 · Colour, r4c1 [901,3867] | Usar #FDDDB6: sobre bg/warning-subtle Dark da 5,1:1 (amber/400 da 3,6:1) |
| P3 | `metal/*-surface` Dark: rótulo «→ grey/700» pero muestra y texto dan #4E4731 · #484B4E · #4B4137 | 02 · Colour, r5c1 [1421,4559…5079] y r6c0 [80,5587] | Usar los grises teñidos |
| P4 | No hay `radius/lg` (salta de md 16 a xl 24) | 04 · Space & Radius, r1c0 | No crearlo; si una ficha pide 20, preguntar |
| P5 | Las sombras no tienen valores rotulados; medidos: Raised y2 b8 8 %, Floating y8 b24 16 % | 05 · Elevation, r0c0 | Usar lo medido y validar con capturas |
| P6 | La Portada cita colecciones **Motion**, **Components** y **Plataforma** que ninguna página documenta; solo aparecen 3 tokens de motion en otras fichas | Portada · Foundations r0c0 [80,243] | `HbMotion` con lo conocido (§3.6); pedir la lista completa |
| P7 | Las fichas usan nombres de token antiguos (`background/interface/*`, `content/interface/*`, `content/feedback/error`, `content/brand/on-brand`, `border/interface/default`) que no están en Colour | §1.5 | Traducir con la tabla de §1.5 |
| P8 | `content/on-color` es negro en Light y Dark y no se dice para qué es; la Splash pide la palabra en «content/interface/on-color» sobre rojo, que debería ser blanca | 02 · Colour r4c0 [169,3659]; Animaciones · Splash [320,2833] | Splash: `content/on-brand` (blanco). `contentOnColor` para texto sobre fondos de color claros (metal, avisos) hasta que se aclare |
| P9 | Filas sin «(FILL 1)» (person, groups, trophy, group, leaderboard) se dibujan **rellenas** igual que su gemela «(FILL 1)» / «· fill» | Equivalencias r0c0, r0c1, r1c1 | Generar las dos variantes; la spec de Tab Bar decide (¿contorno = no seleccionado?) |
| P10 | Grosor Semibold: el texto lo regula solo para iOS («Semibold dentro de botones»); en la ficha Button de Android no se menciona | Equivalencias r0c0 [40,104]; Buttons · Button [576,3726] | Android siempre wght 400 salvo que una ficha diga lo contrario |
| P11 | «aplauso propio (en rojo)»: en Android es el mismo dibujo; no dice qué token de rojo | Equivalencias r1c0 [120,1165] | `content/brand` cuando el usuario ha aplaudido |
| P12 | Logo sin zona de respeto ni tamaño mínimo (solo «Isotipo en espacios menores de 120 px») | Ficha · Marca/Logo | Margen mínimo = alto de la palabra; < 120 dp de ancho → isotipo |
| P13 | Foundations no define rejilla ni márgenes de pantalla | — | 16 dp laterales (medido en pantallas) |
| P14 | No hay icono de launcher Android (adaptive/monocromo) ni de Play Store; «Icono de app» es para Live Activity y notificación | Ficha · Icono de app | Propuesta de §5.3, a validar por diseño |
| P15 | Cómo se elige claro/oscuro no está dibujado; no hay ajuste de apariencia en Ajustes | — | Seguir al sistema (A5) |
| P16 | ¿Cifras tabulares en Figure/*? (columnas de pesos y puestos alineadas) | 03 · Typography | No activar `tnum` salvo que lo pida ranking.md |
| P17 | El isotipo dentro de Marca/Logo mide ~0,95:1 (47,6 × 49,7) y el componente Isotipo 229×250 (0,916:1) | Marca/Logo.pdf vs Marca/Isotipo.pdf (medido) | Extraer cada variante del Logo de su PDF, no componerla con el isotipo suelto |
| P18 | Typography: «Body y Label tienen … peso (Regular/Medium · SemiBold · Bold · Underline)», pero Label/S no tiene Underline y los Underline de Label son SemiBold | 03 · Typography r0c0 [80,572], r2c1 | Seguir la tabla (§2.2) |

---

## Anexo A — `pdf2vec.py` (conversor PDF de Figma → VectorDrawable/SVG)

Probado en esta máquina con todos los PDFs de Brand y con el icono de aplauso; ampliado en F1.9 para las banderas
(`.claude/tools/flags.py`). Está en `.claude/tools/pdf2vec.py` (copia abajo). Opciones: `--crop X Y W H` (pt, origen
arriba a la izquierda; el viewport pasa a W × H), `--skip-color RRGGBB` y `--precision N` (decimales de las
coordenadas, 3 por defecto; las banderas usan 2). Soporta la opacidad de relleno del ExtGState (`/ca` →
`android:fillAlpha` / `fill-opacity`) y las máscaras suaves de Figma (`/SMask` → `<clip-path>` con la forma de la
máscara, anidadas como los grupos de PDF: la opacidad y la máscara activas al pintar un Form XObject se aplican al
grupo entero); una máscara que sobresale del recorte por los cuatro lados (el marco de la hoja) se ignora, así que la
marca sale igual byte a byte. Limitaciones: solo rellenos planos (los degradados se sustituyen por gris con aviso);
ignora trazos sin rellenar (Figma exporta los trazos como rellenos, así que no afecta); `--crop` incluye un trazado si
toca el recorte; de la máscara solo se usa la geometría (en Figma es una forma opaca).

```python
"""PDF vectorial exportado de Figma -> VectorDrawable (.xml) o SVG (.svg). Solo necesita Ghostscript.
Uso: python3 -I pdf2vec.py IN.pdf OUT.(xml|svg) [--crop X Y W H] [--skip-color RRGGBB] [--precision N]
  --crop        recorte en pt (origen arriba-izquierda, como text.md); el viewport pasa a W x H
  --skip-color  descarta rellenos de ese color (p. ej. 000000 = máscaras/fondos de marco de Figma)
  --precision   decimales de las coordenadas (3 por defecto; 2 basta en iconos pequeños y pesa menos)
Opacidad de relleno (`/ca` del ExtGState) -> fillAlpha / fill-opacity. Máscara suave de Figma (`/SMask`, p. ej. las
esquinas redondeadas de las banderas) -> clip-path con la forma de la máscara (solo su geometría: la máscara de Figma
es una forma opaca). Como en PDF, la opacidad y la máscara de cuando se pinta un grupo (Form XObject) se aplican al
grupo entero: dentro empiezan en 1 y sin máscara, y lo de dentro queda recortado por las dos (grupos anidados)."""
import os, re, subprocess, sys, tempfile

args = sys.argv[1:]
src, out = args[0], args[1]
skip = args[args.index('--skip-color') + 1].upper() if '--skip-color' in args else None
prec = int(args[args.index('--precision') + 1]) if '--precision' in args else 3
tmp = tempfile.mktemp(suffix='.pdf')
# Sin flujos de objetos: los ExtGState (opacidad, máscaras) quedan como objetos legibles.
subprocess.run(['gs', '-q', '-dNOPAUSE', '-dBATCH', '-sDEVICE=pdfwrite', '-dCompressPages=false',
                '-dWriteObjStms=false', '-dWriteXRefStm=false', '-o', tmp, src], check=True)
pdf = open(tmp, 'rb').read().decode('latin-1')
os.remove(tmp)
PW, PH = [float(v) for v in re.search(r'/MediaBox\s*\[\s*\S+\s+\S+\s+(\S+)\s+(\S+)\s*\]', pdf).groups()]
CX, CY, W, H = [float(v) for v in args[args.index('--crop') + 1:args.index('--crop') + 5]] if '--crop' in args else (0, 0, PW, PH)


def stream(num):
    m = re.search(r'\n%d 0 obj\s*(<<.*?>>)\s*stream\r?\n(.*?)endstream' % num, pdf, re.S)
    return m.group(1), m.group(2)


def obj(num):
    m = re.search(r'\n%d 0 obj\s*(.*?)endobj' % num, pdf, re.S)
    return m.group(1) if m else ''


def ref(name):  # recurso con nombre (/R12) -> número de objeto (gs nombra cada recurso por su objeto)
    m = re.search(r'%s\s+(\d+) 0 R' % re.escape(name), pdf)
    return int(m.group(1)) if m else None


def mul(m, n):  # aplica m y luego n
    a, b, c, d, e, f = m
    A, B, C, D, E, F = n
    return [a*A + b*C, a*B + b*D, c*A + d*C, c*B + d*D, e*A + f*C + E, e*B + f*D + F]


TOK = re.compile(r'\((?:\\.|[^\\()])*\)|<[0-9A-Fa-f\s]*>|/[^\s/\[\]()<>]+|\[|\]|<<|>>|[-+]?\d*\.?\d+|[A-Za-z\'"*]+')
paths = []  # (pathData, RRGGBB, regla, opacidad, recortes: tupla de pathData, de fuera adentro)


def run(content, ctm, sink, group_alpha=1.0, outer=()):
    stack, saved, cur, last, start, fill, alpha, clip = [], [], '', '', '', '000000', 1.0, None

    def pt(x, y):  # coordenadas PDF -> viewport (origen arriba-izquierda, recortado)
        return '%.*f,%.*f' % (prec, ctm[0]*x + ctm[2]*y + ctm[4] - CX, prec, PH - (ctm[1]*x + ctm[3]*y + ctm[5]) - CY)

    for t in TOK.findall(content):
        if re.fullmatch(r'[-+]?\d*\.?\d+', t):
            stack.append(float(t)); continue
        if t[0] in '/(<' or t in ('[', ']', '>>'):
            stack.append(t); continue
        n = len(stack)
        if t == 'q': saved.append((ctm[:], fill, alpha, clip))
        elif t == 'Q': ctm, fill, alpha, clip = saved.pop()
        elif t == 'cm': ctm = mul(stack[-6:], ctm)
        elif t == 'm': last = start = pt(*stack[-2:]); cur += 'M' + last
        elif t == 'l': last = pt(*stack[-2:]); cur += 'L' + last
        elif t == 'c':
            p = [pt(*stack[n+i:n+i+2]) for i in (-6, -4, -2)]
            cur += 'C' + ' '.join(p); last = p[-1]
        elif t == 'v':  # el primer punto de control es el punto actual
            p = [pt(*stack[n+i:n+i+2]) for i in (-4, -2)]
            cur += 'C' + ' '.join([last] + p); last = p[-1]
        elif t == 'y':  # el segundo punto de control es el punto final
            p = [pt(*stack[n+i:n+i+2]) for i in (-4, -2)]
            cur += 'C' + ' '.join(p + [p[-1]]); last = p[-1]
        elif t == 're':
            x, y, w, h = stack[-4:]
            cur += 'M%sL%sL%sL%sZ' % (pt(x, y), pt(x+w, y), pt(x+w, y+h), pt(x, y+h)); last = start = pt(x, y)
        elif t == 'h': cur += 'Z'; last = start  # cerrar vuelve al inicio del subtrayecto
        elif t in ('scn', 'sc', 'rg', 'g'):
            nums = [v for v in stack if isinstance(v, float)]
            if not nums:  # patrón/degradado: VectorDrawable necesita <gradient> a mano
                print('aviso: relleno con patrón/degradado sustituido por gris', file=sys.stderr); fill = '808080'
            else:
                rgb = nums[-3:] if len(nums) >= 3 and t != 'g' else nums[-1:] * 3
                fill = '%02X%02X%02X' % tuple(round(v * 255) for v in rgb)
        elif t == 'gs':  # opacidad de relleno y máscara suave
            num = ref(stack[-1])
            state = obj(num) if num else ''
            m = re.search(r'/ca\s+([\d.]+)', state)
            if m: alpha = float(m.group(1))
            if re.search(r'/SMask\s*/None', state): clip = None
            else:
                m = re.search(r'/SMask\s+(\d+) 0 R', state)
                g = re.search(r'/G\s+(\d+) 0 R', obj(int(m.group(1)))) if m else None
                if g:
                    hdr, body = stream(int(g.group(1)))
                    mm = re.search(r'/Matrix\s*\[([^\]]*)\]', hdr)
                    shape = []
                    run(body, mul([float(v) for v in mm.group(1).split()] if mm else [1, 0, 0, 1, 0, 0], ctm), shape)
                    clip = ''.join(p for p, _, _, _, _ in shape) or None
                    xy = [float(v) for v in re.findall(r'-?\d+\.\d+', clip or '')]
                    # Una máscara que sobresale del viewport por todos los lados (el marco de la hoja) no recorta nada.
                    if xy and min(xy[0::2]) < -0.5 < W + 0.5 < max(xy[0::2]) \
                            and min(xy[1::2]) < -0.5 < H + 0.5 < max(xy[1::2]):
                        clip = None
        elif t in ('f', 'f*', 'F'):
            xy = [float(v) for v in re.findall(r'-?\d+\.\d+', cur)]
            inside = xy and max(xy[0::2]) > 0 and min(xy[0::2]) < W and max(xy[1::2]) > 0 and min(xy[1::2]) < H
            if inside and fill != skip:
                rule = 'evenOdd' if t == 'f*' else 'nonZero'
                sink.append((cur, fill, rule, group_alpha * alpha, outer + ((clip,) if clip else ())))
            cur = ''
        elif t in ('n', 'S', 's'): cur = ''
        elif t == 'Do':  # Form XObject (grupos de transparencia de Figma)
            hdr, body = stream(ref(stack[-1]))
            if '/Form' in hdr:
                mm = re.search(r'/Matrix\s*\[([^\]]*)\]', hdr)
                run(body, mul([float(v) for v in mm.group(1).split()] if mm else [1, 0, 0, 1, 0, 0], ctm), sink,
                    group_alpha * alpha, outer + ((clip,) if clip else ()))
        stack = []


page = re.search(r'/Type\s*/Page\b.*?/Contents\s+(\d+) 0 R', pdf, re.S)
run(stream(int(page.group(1)))[1], [1, 0, 0, 1, 0, 0], paths)


def runs():  # tramos seguidos con el mismo recorte
    group = []
    for p in paths:
        if group and group[-1][4] != p[4]:
            yield group[0][4], group; group = []
        group.append(p)
    if group: yield group[0][4], group


if out.endswith('.svg'):
    defs, body, n = '', '', 0
    for clips, group in runs():
        items = ''.join('<path fill="#%s" fill-rule="%s"%s d="%s"/>'
                        % (c, r.lower(), ' fill-opacity="%g"' % a if a < 1 else '', p) for p, c, r, a, _ in group)
        for clip in reversed(clips):
            n += 1
            defs += '<clipPath id="c%d"><path d="%s"/></clipPath>' % (n, clip)
            items = '<g clip-path="url(#c%d)">%s</g>' % (n, items)
        body += items
    open(out, 'w').write('<svg xmlns="http://www.w3.org/2000/svg" width="%g" height="%g" viewBox="0 0 %g %g">%s%s</svg>'
                         % (W, H, W, H, '<defs>%s</defs>' % defs if defs else '', body))
else:
    body = ''
    for clips, group in runs():
        pad = '    ' * (len(clips) + 1)
        text = ''.join('\n%s<path android:fillColor="#%s" android:fillType="%s"%s\n%s    android:pathData="%s" />'
                       % (pad, c, r, ' android:fillAlpha="%g"' % a if a < 1 else '', pad, p) for p, c, r, a, _ in group)
        for depth in range(len(clips), 0, -1):  # de dentro afuera
            ind = '    ' * depth
            text = '\n%s<group>\n%s    <clip-path android:pathData="%s" />%s\n%s</group>' % (ind, ind, clips[depth - 1], text, ind)
        body += text
    open(out, 'w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
                         '    android:width="%gdp" android:height="%gdp"\n'
                         '    android:viewportWidth="%g" android:viewportHeight="%g">%s\n</vector>\n'
                         % (W, H, W, H, body))
print('%s: %d paths, viewport %gx%g' % (out, len(paths), W, H))
```

Comprobación rápida de cualquier asset: generar también el `.svg`, renderizar con `rsvg-convert -z 4 x.svg -o a.png`,
el PDF con `gs -sDEVICE=pngalpha -r288 -o b.png x.pdf` (recortado igual) y `magick compare -metric AE -fuzz 20% a.png
b.png null:` → debe dar unas pocas decenas de píxeles como mucho.
