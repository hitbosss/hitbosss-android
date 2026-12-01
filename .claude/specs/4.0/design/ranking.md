# Diseño 4.0 — Ranking

> Fuente: `Scope-ref/Ranking` (Flujos 01–08 y Exploración), `Scope-ref/Design System/ranking` (16 PDFs),
> `Scope-ref/Indice/Área · Ranking`. Leído: Flujo 01 · Pantalla inicial, 02 · Cambiar de ejercicio, 03 · Ver todos los
> ejercicios, 04 · Filtros, 05 · Scroll del ranking, 06 · Tu puesto, 07 · Ver un Hit, 08 · Ver la foto de un
> competidor, Exploración · Tu posición fija; Portada · Ranking, Ranking Card (+ Nivel, País), Tu posición, FLAGS,
> Fichas (Ranking Card, Ranking Card/Nivel, Ranking Card/País, Tu posición, FLAGS), 5 Etiquetas; Indice/Área · Ranking.
> Consultado de apoyo: Foundations (Typography, Space & Radius), Navigation (Page Indicator, Header), Perfil/Flujo 09
> (hoja de denuncia). API: `hitbosss-api/.claude/specs/4.0/02-contract-v2.md`, `openapi-v2.yaml`, `00-decisions.md`,
> `sources.md`, `src/utils/helpers/getLevels.js`. Última revisión: 2026-11-17.
> **Puesta al día (F15.10, 2026-11-29)** con el Figma del 2026-11-28 (`figma-2026-11-28.md`) y con F13.2, F13.fix-1,
> F15.1, F15.3 y F15.7: secciones nuevas de la página Ranking («Hero · Los 12 ejercicios» y «33 · Live Activity y
> notificación de subida»), carrusel de Ver Hit, menú de tu Hit y enlace de Hit no disponible. En los Flujos 01–14,
> 09B y la Exploración el Figma nuevo no cambia textos ni notas.

## Resumen

Ranking es la pestaña principal de la app: el ranking global del ejercicio activo (al abrir, el último visto; la primera vez **Powerhit · Sumatorio**, F15.43 y F15.44),
con un carrusel de ejercicios en la cabecera, una fila de filtros deslizable, la tarjeta **«Tu posición»** fija bajo
los filtros, la lista continua de competidores y el botón flotante **Subir Hit** (+). Al hacer scroll la cabecera se
colapsa en una barra oscura fija; filtros y «Tu posición» quedan anclados debajo.

Desde aquí se sale a: hoja «Todos los ejercicios» (RNK-03.2), hojas de filtro (RNK-04.x), Ver un Hit (RNK-07.1) y su
hoja Comprobar peso (RNK-07.2), visor de foto (RNK-08.2), perfil de otro competidor (`profile.md`, Perfil · Flujo 06),
Subir un Hit (`upload.md`, UPL-09.1) y compartir Hit (`profile.md`, Animaciones · Compartir Hit).

**Los frames del Figma de estos flujos son Android**: barra de estado con cámara perforada centrada, barra de gestos
abajo y tab bar Material 3 (pastilla tras el icono activo). Las medidas en pt van 1:1 a dp (README).

**Cambio de modelo respecto a la app actual**: ordenar, filtrar, numerar y buscar lo hace **el servidor**
(`GET /v2/ranking/{sport}/{exercise}`). La app no reordena ni renumera nada. Cada filtro crea un ranking nuevo con
puestos 1..N (P6, notas de Desarrollo del Flujo 04); buscar no cambia los puestos.

```mermaid
flowchart TD
  R[RNK-01.1 Ranking] -- desliza cabecera --> R
  R -- Ver todos / título barra compacta --> S[RNK-03.2 Todos los ejercicios]
  S -- elige ejercicio --> R
  R -- chip Orden/Género/Nivel/Edad/Lugar --> F[RNK-04.x Hoja de filtro]
  F -- elige --> R
  R -- lupa (barra compacta) --> B[RNK-05.5 Buscar]
  R -- Tu posición · Ver --> Y[RNK-06.2 Lista en tu fila]
  R -- fila --> H[RNK-07.1 Ver Hit]
  Y -- tu fila --> H
  H -- Peso --> P[RNK-07.2 Comprobar peso]
  H -- desliza --> H
  H -- Compartir --> SH[profile.md · Compartir Hit · ANI-SH → SHR con F15.13]
  H -- ⋯ en tu Hit --> MH[profile.md · C10 Menú · Hit]
  H -- Denunciar --> D[Hoja de denuncia · propuesta]
  H -- Ver perfil --> PR[profile.md · Perfil de otro]
  R -- foto de una fila --> V[RNK-08.2 Visor de foto]
  V -- Ver perfil --> PR
  R -- + --> U[upload.md · UPL-09.1 Subir un Hit]
```

### Correspondencia Figma ↔ API v2

| Figma | API v2 |
|---|---|
| POWERHIT | `sport=powerlifting` |
| CROSSHIT | `sport=crossfit` |
| STREETHIT (Dominada, Muscle-up, Fondo) | **No existe** (ver Huecos H1) |
| «{Disciplina} · Sumatorio» | `exercise=official` |
| Sentadilla · Press de banca · Peso muerto · Peso muerto sumo | `squat` · `benchpress` · `deadlift` · `sumoDeadlift` |
| Snatch · Clean · Clean & Jerk | `snatch` · `clean` · `cleanAndJerk` |
| Orden: Peso levantado / HitPoints | `order=kg` (defecto) / `order=hitpoints` |
| Género: Ambos / Hombre / Mujer | `gender=all` (defecto) / `male` / `female` |
| Nivel: Élite / Avanzado / Intermedio / Novato / Principiante | `levels=elite,advanced,intermediate,noob,beginner` (csv) |
| Edad: Subjunior / Junior / Open / Masters | `ages=subjunior,junior,open,masters` (csv, unión) |
| Lugar: Global / Nacional / Actual | `place=world` (defecto) / `national` / `near` |
| Buscar | `q` (subcadena del `username`, sin mayúsculas) |
| Unidades | `unit=metric|imperial` (defecto: `measurement_system` del usuario); pesos `{value, unit}` |

## Inventario

Coordenadas de cada marco en pt (x, y) dentro de su PDF; todos miden 390 × 844.

| Id | Pantalla | PDF · teselas | Estados dibujados |
|---|---|---|---|
| RNK-01.1 | Ranking · pantalla inicial | Flujo 01 · r0c0, r1c0 (520, 264) | Happy path |
| RNK-01.2 | Ranking · cargando | Flujo 01 · r0c1, r1c1 (1030, 264) | Cargando |
| RNK-01.3 | Ranking · todavía no hay Hits | Flujo 01 · r0c1–r0c2, r1c1–r1c2 (1540, 264) | Vacío |
| RNK-01.4 | Ranking · un único Hit con niveles libres | Flujo 01 · r0c2–r0c3, r1c2–r1c3 (2560, 264) | Caso límite |
| RNK-01.5 | Ranking · sin conexión | Flujo 01 · r0c3, r1c3 (3070, 264) | Sin conexión |
| RNK-01.6 | Ranking · error | Flujo 01 · r0c4, r1c4 (3580, 264) | Error |
| RNK-02.1–02.4 | Recorrer ejercicios (Powerhit · Sumatorio, Sentadilla, Press de banca, Peso muerto) | Flujo 02 · r0c0–r0c2, r1c0–r1c2 (520/1030/1540/2050, 264) | Happy path |
| RNK-03.1 | Punto de partida (= RNK-01.1, tap en «Ver todos») | Flujo 03 · r0c0, r1c0 (520, 264) | Happy path |
| RNK-03.2 | Hoja «Todos los ejercicios» | Flujo 03 · r0c1, r1c1 (1030, 264) | Happy path |
| RNK-03.3 | Resultado: cabecera en Peso muerto | Flujo 03 · r0c1–r0c2, r1c1–r1c2 (1540, 264) | Happy path |
| RNK-04.1 | Fila de filtros deslizada | Flujo 04 · r0c0, r1c0 (520, 264) | Happy path |
| RNK-04.2 | Hoja «Ordenar por» | Flujo 04 · r0c1, r1c1 (1030, 264) | Happy path |
| RNK-04.3 | Resultado HitPoints | Flujo 04 · r0c1–r0c2, r1c1–r1c2 (1540, 264) | Happy path |
| RNK-04.4 | Hoja «Género» | Flujo 04 · r0c2, r1c2 (2050, 264) | Happy path |
| RNK-04.5 | Resultado Mujer (con cabeceras de nivel) | Flujo 04 · r0c2–r0c3, r1c2–r1c3 (2560, 264) | Happy path |
| RNK-04.6 | Hoja «Nivel del levantamiento» | Flujo 04 · r0c3, r1c3 (3070, 264) | Happy path |
| RNK-04.7 | Resultado Avanzado | Flujo 04 · r0c4, r1c4 (3580, 264) | Happy path |
| RNK-04.8 | Hoja «Categoría de edad» | Flujo 04 · r0c4–r0c5, r1c4–r1c5 (4090, 264) | Happy path |
| RNK-04.9 | Resultado Masters | Flujo 04 · r0c5, r1c5 (4600, 264) | Happy path |
| RNK-04.10 | Hoja «Localización» | Flujo 04 · r0c5–r0c6, r1c5–r1c6 (5110, 264) | Happy path |
| RNK-04.11 | Resultado Nacional | Flujo 04 · r0c6, r1c6 (5620, 264) | Happy path |
| RNK-04.12 | Sin resultados | Flujo 04 · r0c7, r1c7 (6640, 264) | Sin resultados |
| RNK-05.1 | Barra compacta (scroll) | Flujo 05 · r0c0, r1c0 (520, 264) | Happy path |
| RNK-05.2–05.4 | Scroll con franjas de nivel (empuje) | Flujo 05 · r0c1–r0c2, r1c1–r1c2 (1030/1540/2050, 264) | Happy path |
| RNK-05.5 | Buscar | Flujo 05 · r0c2–r0c3, r1c2–r1c3 (2560, 264) | Happy path |
| RNK-06.1 | Tu posición (tap en «Ver») | Flujo 06 · r0c0, r1c0 (520, 264) | Happy path |
| RNK-06.2 | Lista desplazada a tu fila | Flujo 06 · r0c1, r1c1 (1030, 264) | Happy path |
| RNK-06.3 | Tu Hit (= RNK-07.1 con tu Hit) | Flujo 06 · r0c1–r0c2, r1c1–r1c2 (1540, 264) | Happy path |
| RNK-07.1 | Ver un Hit | Flujo 07 · r0c0, r1c0 (520, 264) | Happy path |
| RNK-07.2 | Hoja «Comprobar peso» | Flujo 07 · r0c1, r1c1 (1030, 264) | Happy path |
| RNK-08.1 | Punto de partida (= RNK-01.1, tap en la foto) | Flujo 08 · r0c0, r1c0 (520, 264) | Happy path |
| RNK-08.2 | Visor de la foto de un competidor | Flujo 08 · r0c1, r1c1 (1030, 264) | Happy path |
| — | Exploración · Tu posición fija (A Android, B Android scroll, C iOS) | Exploración · r0c0–r1c2 | Wireframe: **no se construye** (ver nota en RNK-06) |
| RNK-HERO | Sección «Hero · Los 12 ejercicios» (Figma 2026-11-28) | `.fig`, página Ranking | Referencia de fotos (no es pantalla) |
| RNK-LA | Sección «33 · Live Activity y notificación de subida» (Figma 2026-11-28) | `.fig`, página Ranking | → `upload.md` UPL-NOT |

Pantallas distintas a construir: Ranking (con sus estados, barra compacta y búsqueda), hoja Todos los ejercicios,
5 hojas de filtro, Ver un Hit, hoja Comprobar peso y visor de foto. Total documentado: **37 marcos** de los flujos
(10 pantallas u hojas distintas) más los 3 wireframes de la Exploración.

---

## RNK-01.1 — Ranking · pantalla inicial

- **Referencia**: Flujo 01 · Pantalla inicial.pdf, teselas r0c0 y r1c0, marco (520, 264). Repetido como punto de
  partida en Flujos 02, 03, 04, 06, 08 y en Tutorial 01.
- **Estructura** (de arriba abajo; y relativo al marco, dp):
  1. **Barra de estado** (0–44), iconos oscuros sobre blanco.
  2. **Header Large** (DS `Header` · Large, `ds-navigation-feedback.md`), 44–96 (52 dp), fondo blanco: título
     «Ranking» a 16 dp (Title/L, Saira Condensed Bold 24, `#111111`, mayúsculas por estilo) y acción **lupa** (24 dp,
     `#111111`) a 16 dp del borde derecho. Sin overline.
  3. **Hero del carrusel de ejercicios**, 96–296 (200 dp), a sangre (ancho completo, sin radio). Ver detalle abajo.
  4. **Fila de filtros** (DS `Chip` filtro, `ds-actions.md`): chips de 36 dp de alto en y 308–344 (12 dp bajo el
     hero), padding inicial 16, separación 8, **scroll horizontal** (el quinto chip queda cortado a la derecha).
  5. **Divisor** 1 dp `#E6E6E6` a ancho completo, 12 dp bajo los chips (y 356).
  6. **Tarjeta «Tu posición»** (`HbYourPosition`, estado Inicial), márgenes 16, y 369–434 (≈65 dp).
  7. **Lista del ranking**: contenedor de 358 dp (márgenes 16), 20 dp bajo la tarjeta, radio `radius/sm`, borde
     1 dp `#E6E6E6`; dentro, `HbRankingCard` contiguas (64 dp + separador 1 dp `#E6E6E6`). Puesto 1 Gold, 2 Silver,
     3 Bronze, resto Default. En ranking mixto (Género = Ambos) **sin cabeceras de nivel**.
  8. **FAB Subir Hit** (DS `FAB`, `ds-actions.md`): 56 × 56 dp, radio `radius/md` (≈16), `#E00038`, icono «+» blanco
     24 dp, sombra; a 16 dp del borde derecho y ≈22 dp por encima del tab bar (y 676–732).
  9. **Tab bar** (DS `Tab Bar`), y 754–844: Ranking (activo) · Comunidad · Progreso · Perfil (ver Preguntas Q21).
- **Hero (una página del carrusel)**:
  - Foto a sangre del ejercicio (local, no del API) con degradado oscuro a la izquierda/abajo para legibilidad.
    **Las 9 páginas llevan foto desde F15.1** (RNK-HERO).
  - Overline a (16, 24): nombre de la disciplina en ejercicios («Powerhit») o «Sumatorio» en el sumatorio;
    Label/M (Barlow 13, 4 %, mayúsculas), `#CCCCCC`.
  - Título: nombre del ejercicio («Sentadilla», «Press de banca» en dos líneas) o de la disciplina en el sumatorio
    («Powerhit»); Display/L (Saira Condensed ExtraBold 36/40, mayúsculas), blanco. Si ocupa dos líneas, empuja la
    línea siguiente hacia abajo (RNK-02.3).
  - Línea de datos: «{n} competidores» (ejercicio) o «{n} competidores · 3 ejercicios» (sumatorio); Label/L
    (Barlow 15, 4 %, mayúsculas), blanco.
  - **Indicador de página** (DS `Page Indicator`) a 16 dp del borde izquierdo y ≈34 dp del borde inferior del hero:
    barra activa 20 × 4 dp, puntos de 4 dp con paso de 8 dp; blanco = activo, `#949494` = resto. El Figma dibuja 13
    pasos (ver Q1 y H1).
  - Botón **«Ver todos ›»** abajo a la derecha (16 dp de margen derecho e inferior): pastilla ≈126 × 36 dp,
    `radius/full`, fondo `#1C1C1C`, borde 1 dp ≈`#333437`, texto Label/L/Bold blanco + chevron derecho 16 dp.
- **Chip de filtro** (estado por defecto): fondo `#F4F4F4`, radio `radius/xs` (8), icono 18 dp `#4D4D4D`, texto
  Label/L/SemiBold `#111111` en mayúsculas, chevron abajo 18 dp `#111111`. Iconos (Material Symbols Sharp): Orden =
  flechas arriba/abajo (`swap_vert`), Género = hombre y mujer (`wc`), Nivel = medalla (`military_tech`), Edad =
  tarta (`cake`), Lugar = pin (`location_on`). Anchos medidos: Orden ≈113, Género ≈121, Nivel ≈108 dp (el ancho lo da
  el contenido). Estado activo: ver RNK-04.
- **Textos** (es):
  - «Ranking» (título) · «Powerhit» / «Sumatorio» (overline) · «Sentadilla» (título) · «{n} competidores»
    (ej. «1.412 competidores»; separador de miles «.») · «Ver todos».
  - Chips: «Orden», «Género», «Nivel», «Edad», «Lugar».
  - Tarjeta: «Tu posición · #{posición}», «{kg} kg · {hp} HP» (ej. «104 kg · 76,9 HP»), «Ver».
  - Fila: «{USERNAME}», «{CC}» (código de país), «{kg} KG», «{hp} HP».
  - Tab bar: «Ranking», «Comunidad», «Progreso», «Perfil».
- **Estados**: ver RNK-01.2 a RNK-01.6, RNK-04.12 y RNK-05.5.
- **Interacción y navegación**:
  - Deslizar el hero en horizontal cambia de ejercicio (RNK-02). «Ver todos» abre RNK-03.2.
  - Lupa → búsqueda (RNK-05.5; desde el header Large no está dibujado, ver Q30).
  - Chip → su hoja (RNK-04). «Ver» de la tarjeta → RNK-06.2.
  - Tocar la **foto** de una fila → visor RNK-08.2; tocar **el resto** de la fila → Ver Hit RNK-07.1 (nota de
    Desarrollo del Flujo 08).
  - Scroll vertical → la cabecera se colapsa (RNK-05). Carga incremental al acercarse al final (ver «Paginación»).
  - FAB «+» → Subir un Hit (`upload.md`, UPL-09.1 «Preparar»).
- **Datos**:
  - Lista: `GET /api/v2/ranking/{sport}/{exercise}?order&gender&levels&ages&place&q&offset&limit&unit`
    → `items[]`: `position`, `user.{id, username, profilePic, countryCode}`, `total.{value, unit}`, `hitPoints`,
    `levelWeight`, `levelHitPoints`, `hitId` (o `hits[]` en `official`).
  - Tarjeta «Tu posición»: `me` de la misma respuesta (`me.position`, `me.user.profilePic`, `me.user.countryCode`,
    `me.total`, `me.hitPoints`, `me.hitId`). `me` ignora `q` y es `null` si no compites con esos filtros.
  - Contador del hero: `GET /api/v2/ranking/{sport}/summary?order&gender&levels&ages&place` → `items[].total` del
    ejercicio (una llamada por deporte: `powerlifting` y `crossfit`). Ver Q24 sobre si el contador refleja filtros.
  - Nombre y foto del hero: locales (recursos de la app por `sport`/`exercise`).
- **Notas del Figma**:
  - Qué ocurre: «Carrusel de ejercicios, filtros, tu posición fija, ranking por niveles y el botón Subir Hit.»
  - Diseño: «PENDIENTE DE VER: valorar llevar «Tu posición» al nuevo bottom accessory de la tab bar (iOS 26). Ahora no
    se hace.»
  - Desarrollo: «Ranking mixto (por defecto): lista continua sin cabeceras de nivel. Las cabeceras de nivel solo
    aparecen al filtrar por Hombres o por Mujeres.»
  - Producto: «Es la pantalla principal de la app: el ranking global del ejercicio activo, ordenado por niveles.»
- **Android**: el marco ya es Android. Lupa, chevrons, flechas y tab bar con iconos Material Symbols Sharp
  (`foundations.md`). La nota de Diseño sobre el bottom accessory es solo iOS: en Android no aplica.

### Paginación y carga incremental (aplica a toda la lista)

- Páginas con `offset`/`limit` (`limit` 1–100, defecto 50; D16). Respuesta `{ items, total, offset, limit, me }`.
- Al acercarse al final de lo cargado (propuesta: a 10 filas del final) se pide `offset = cargadas`. Se para cuando
  `offset + items.size >= total`. No hay paginación dibujada: el Figma dibuja la lista continua con puestos de 1 a
  10000 (Flujo 01 r1c0, para probar los anchos de 1 a 5 cifras).
- Indicador de carga de la página siguiente y error al cargarla: **no dibujados** (Q28). Propuesta: fila con el
  `Spinner` del DS al final; si falla, snackbar con «Reintentar» (como RNK-01.5) sin vaciar la lista.
- Cambiar ejercicio, cualquier filtro u orden, o `q` → se descarta la lista y se pide `offset=0` (los puestos cambian).
- Límite del API: 50 peticiones/min por usuario en todo `/api/v2` (D17). Evitar prefetch agresivo, debounce en la
  búsqueda y no encadenar muchas páginas para «Ver» (RNK-06.2).
- Refresco: tras publicar un Hit propio, `RefreshCoordinator.ranking` recarga (lo de hoy). La caché del servidor
  tarda hasta 20 min en reflejar cambios de perfil (D27).

---

## RNK-01.2 — Ranking · cargando

- **Referencia**: Flujo 01 · r0c1, r1c1, marco (1030, 264).
- **Estructura**: header Large igual; **hero en skeleton** (bloque gris claro con degradado y tres barras blancas:
  overline corta, título ancho inclinado, línea de datos); chips **normales y visibles**; divisor; **sin tarjeta
  «Tu posición»**; contenedor de lista con **filas skeleton** (cuadrado pequeño en la columna del puesto, círculo de
  avatar, dos barras de texto a la izquierda, dos barras a la derecha), ≥ 6 filas; tab bar. Sin FAB visible.
- **Textos**: ninguno salvo header, chips y tab bar.
- **Notas del Figma**: Qué ocurre: «Skeleton del hero y de la lista mientras llega el ranking.»
- **Datos**: mientras no llega la primera respuesta del ranking y del summary. DS `Skeleton` (`ds-navigation-feedback.md`).
- **Interacción**: propuesta — chips deshabilitados mientras carga la primera vez (no dibujado).

## RNK-01.3 — Ranking · todavía no hay Hits

- **Referencia**: Flujo 01 · r0c1–r0c2, r1c1–r1c2, marco (1540, 264).
- **Estructura**: header Large; hero normal con «0 competidores»; chips; divisor; **sin tarjeta «Tu posición»**;
  **Empty State** (DS) centrado: ilustración de tres filas con borde discontinuo (`#E6E6E6`) numeradas «1», «2», «3»
  con avatar y barra en gris muy claro (la tercera más tenue); título; cuerpo; **sin botón**. FAB visible.
- **Textos**: «Todavía no hay Hits» (título, Display/Title en mayúsculas) · «Nadie ha subido un Hit en este ejercicio.
  Graba el tuyo y abre el ranking.» (cuerpo, Body/M, `#4D4D4D`, centrado).
- **Notas del Figma**: Qué ocurre: «Nadie ha subido un Hit. Sin botón en el estado: la acción es el + de siempre.»
- **Datos**: `total == 0` sin filtros activos (con filtros → RNK-04.12). Contador del hero de `/summary` = 0.

## RNK-01.4 — Ranking · un único Hit con niveles libres (caso límite)

- **Referencia**: Flujo 01 · r0c2–r0c3, r1c2–r1c3, marco (2560, 264).
- **Estructura**: ya con scroll: **barra compacta** (RNK-05) «Ranking · 1.412 competidores» / «Sentadilla ⌄» y lupa;
  chips con **Género = Hombre** activo (dibujado gris `#E6E6E6`, no negro: ver Q7); sin tarjeta «Tu posición»
  visible; lista **con cabeceras de nivel** porque hay género:
  - Niveles **sin Hits** («niveles libres»): un bloque con borde discontinuo `#E6E6E6` y radio `radius/sm`, una fila
    de 40 dp por nivel con la línea `border/default` por dentro, abajo (Section Header sin fondo, toda al 55 %):
    nombre del nivel a la izquierda y rango a la derecha, los dos en Label/S/SemiBold (`.fig`, F15.28).
  - Nivel **con Hits**: cabecera de nivel (Section Header Band: fondo `#F4F4F4`, nombre Label/S/SemiBold `#111111`,
    rango Label/S/SemiBold `#6B6B6B`, 40 dp con la línea por dentro) y debajo sus filas en el contenedor normal (aquí una sola fila Gold: ELI_BROOKS, 55 KG, 52.10 HP).
  - FAB visible.
- **Textos**: «Élite» «Desde 170 kg» · «Avanzado» «140–169 kg» · «Intermedio» «100–139 kg» · «Novato» «60–99 kg» ·
  «Principiante» «Hasta 59 kg» (umbrales de Sentadilla, hombre, por kilos; ver Anexo A).
- **Notas del Figma**: Qué ocurre: «Igual que 01.4: el único Hit arriba y los demás niveles libres debajo. Sin mensajes
  extra.» (el dibujo pone los niveles libres **encima** y el Hit abajo, en Principiante: ver Q6).
- **Datos**: los niveles libres los calcula la app: los 5 niveles en orden Élite→Principiante; un nivel está libre si
  no hay filas suyas. Como la lista va ordenada, los niveles **por encima** de la primera fila cargada son seguro
  libres; los de **por debajo** de la última solo se saben al cargar la última página (`offset+items.size == total`).
  Nivel de cada fila: `levelWeight` con `order=kg`, `levelHitPoints` con `order=hitpoints`. Rangos: Huecos H2.

## RNK-01.5 — Ranking · sin conexión

- **Referencia**: Flujo 01 · r0c3, r1c3, marco (3070, 264).
- **Estructura** (dibujo): header Large; hero normal; chips; divisor; **Empty State** centrado: icono wifi tachado
  (24 dp, `#111111`) dentro de un círculo `#F4F4F4` de ≈64 dp con anillo exterior 1 dp `#E6E6E6` de ≈88 dp; título;
  cuerpo; **sin botón**; sin tarjeta «Tu posición»; **sin FAB**; tab bar.
- **Textos**: «Sin conexión» (título) · «Error de conexión: no hemos podido cargar el ranking. Revisa tu internet.»
- **Notas del Figma**: Qué ocurre: «Con datos guardados: el ranking sigue visible y un snackbar ofrece reintentar.»
- **Comportamiento a construir** (combina nota y dibujo, ver Q5):
  - Si ya hay datos en pantalla (cargados en esta sesión) y falla un refresco por red → se mantiene la lista y sale un
    snackbar (DS `Toast`/snackbar) con acción «Reintentar».
  - Si no hay datos → este estado. El dibujo no tiene botón: propuesta, reintento al volver la red y con
    pull-to-refresh. El «último ranking sin conexión» persistido es de la 4.1 (`sources.md`): en la 4.0 «datos
    guardados» = lo que ya está en memoria.
- **Datos**: fallo de red (sin respuesta HTTP).

## RNK-01.6 — Ranking · error

- **Referencia**: Flujo 01 · r0c4, r1c4, marco (3580, 264).
- **Estructura**: header Large; hero normal; chips; divisor; **Empty State** de error: icono «!» rojo (`#E00038`)
  dentro de un círculo rosa claro (`#FEF0EF`) con anillo gris claro; título; cuerpo; botón primario **Reintentar**
  (DS `Button` primario, ≈262 × 44 dp, centrado); sin tarjeta; sin FAB.
- **Textos**: «Algo ha fallado» · «No hemos podido cargar el ranking. Inténtalo de nuevo en unos segundos.» ·
  «Reintentar».
- **Notas del Figma**: Qué ocurre: «Sin datos guardados: mensaje claro, icono de error y botón Reintentar.»
- **Datos**: cualquier error del API distinto de red (`INTERNAL`, `RATE_LIMITED`…). `RANK_NEAR_NO_LOCATION` y
  `RANK_FILTER_INVALID` tienen tratamiento propio (RNK-04.10). Traducir por `errorCode`, nunca por status.

---

## RNK-HERO — «Hero · Los 12 ejercicios» (sección nueva del Figma del 2026-11-28)

- **Literal**: «Cada grupo tiene su cabecera (suma de todos sus ejercicios) y debajo los Hero de cada ejercicio. Cada
  Hero lleva su foto: Power Hit con hombre, Cross Hit con mujer y Street Hit con hombre negro; las cabeceras de grupo
  muestran la tarima vacía de la disciplina. En PowerHit, Peso Muerto y Peso Muerto Sumo cuentan como uno: si el
  usuario tiene los dos, se suma su mejor marca.» Grupos: «PowerHit · 4 ejercicios, suma de 3», «CrossHit · 3
  ejercicios», «StreetHit · 3 ejercicios» (fuera, B3).
- La suma de 3 en PowerHit es la de `OFFICIAL_SLOTS` del API («· 3 ejercicios» del sumatorio, `OFFICIAL_LIFTS`).
- **Android (F15.1)**: las 9 fotos de la página Imágenes (sin las 4 de StreetHit) a 1170 × 600 en
  `res/drawable-nodpi/im_hero_*` (`RankingCarousel.heroPhoto()`, nunca nulo): sumatorios con la tarima vacía. Sustituye
  a las 4 de antes y cierra H16. «Exploración · Tu posición fija» de la página Imágenes es solo del wireframe: no se usa.

---

## RNK-02.1 a RNK-02.4 — Cambiar de ejercicio (carrusel)

- **Referencia**: Flujo 02 · Cambiar de ejercicio.pdf, r0c0–r0c2 y r1c0–r1c2; marcos (520/1030/1540/2050, 264):
  02.1 Powerhit · Sumatorio, 02.2 Sentadilla, 02.3 Press de banca, 02.4 Peso muerto.
- **Estructura**: igual que RNK-01.1; cambia el hero y la lista. Anotación «Desliza la cabecera» entre marcos.
- **Orden del carrusel en el Figma** (13 páginas, Flujo 03 r0c1/r1c1 y Tutorial 01): Powerhit · Sumatorio,
  Sentadilla, Press de banca, Peso muerto, Peso muerto sumo, Crosshit · Sumatorio, Snatch, Clean, Clean & Jerk,
  Streethit · Sumatorio, Dominada, Muscle-up, Fondo. **En la 4.0 sin StreetHit** (H1): 9 páginas, Powerhit ·
  Sumatorio, 4 de powerlifting, Crosshit · Sumatorio, 3 de crossfit (el Page Indicator del DS admite 9).
- **Página por defecto al abrir la app**: la última página vista (ejercicio o sumatorio), guardada en local con clave
  estable `sport/exercise`; la primera vez (o si lo guardado ya no está en el carrusel), **Powerhit · Sumatorio**
  (José, 2026-12-01, F15.43; F15.44 la cambió de Crosshit a Powerhit). El Figma (nota de 02.2) dice Sentadilla. Los filtros no se recuerdan. «Ver mi Hit en
  el ranking» (UPL-09.10) y «Todos los ejercicios» mandan sobre lo guardado y también se guardan.
- **Textos**:
  - Sumatorio: overline «Sumatorio», título «Powerhit» (o «Crosshit»), datos «{n} competidores · 3 ejercicios»
    (ej. «874 competidores · 3 ejercicios»).
  - Ejercicio: overline «Powerhit» / «Crosshit», título del ejercicio, «{n} competidores».
- **Lista en el sumatorio**: cada fila suma los ejercicios (ej. «577,5 KG», «142,30 HP»).
- **Interacción**: swipe horizontal con snap por página; al asentarse una página nueva se pide su ranking con los
  mismos filtros (propuesta: los filtros se conservan al cambiar de ejercicio, Q34). El indicador marca la posición.
- **Datos**: `GET /v2/ranking/{sport}/official` para los sumatorios; cada fila trae `hits: [{exercise, hitId}]` en
  lugar de `hitId`. Orden de `/summary`: el del deporte con `official` **al final**; la app lo coloca **primero**.
- **Notas del Figma**:
  - 02.1 Qué ocurre: «Sumatorio de varios ejercicios. El indicador marca la posición en el carrusel.» Desarrollo:
    «Al cambiar de ejercicio el ranking se recalcula con las marcas y niveles de ese ejercicio. POWERHIT, CROSSHIT y
    STREETHIT son sumatorios.»
  - 02.2: «Ejercicio por defecto al abrir la app.» · 02.3: «Cambian las marcas y los niveles del ranking.» · 02.4:
    «Cada ejercicio tiene su propio ranking.»
  - Descripción del flujo: «Deslizando la cabecera se recorren todos los ejercicios y sumatorios (POWERHIT, CROSSHIT,
    STREETHIT). El indicador marca la posición y el ranking se recalcula con las marcas y niveles de cada ejercicio.»
- **Contradicciones**: el indicador dibuja la barra siempre en el primer paso y el activo como punto blanco (Q1);
  «Press de banca» aquí y «Press banca» en la hoja (Q14: la app dice «Press de banca» en los dos); fila 1 de 02.3 con «ES INTERMEDIO» (Q4).

---

## RNK-03.2 — Hoja «Todos los ejercicios»

- **Referencia**: Flujo 03 · Ver todos los ejercicios.pdf, r0c1, r1c1, marco (1030, 264). Entrada: «Ver todos» del
  hero (03.1) o tap en el título de la barra compacta (Flujo 05, descripción: «tap → "Todos los ejercicios"»).
- **Estructura**: bottom sheet (DS `Sheet Header`, `ds-navigation-feedback.md`) casi a pantalla completa (borde
  superior ≈64 dp bajo el marco, radio `radius/xl`), scrim oscuro sobre el ranking. Asa gris `#CCCCCC` centrada.
  Cabecera: título «Todos los ejercicios» (Label/L/Bold, mayúsculas) a la izquierda y enlace «Cerrar» (Label/L,
  subrayado) a la derecha. Contenido con scroll vertical, agrupado por disciplina:
  - Cabecera de sección (Label/M, `#4D4D4D`, mayúsculas) con 24 dp por encima.
  - Opción = tarjeta de 358 × ≈56 dp, radio `radius/sm`, separación 8 dp: nombre (Label/L/Bold, mayúsculas,
    `#111111`) y debajo «{n} competidores» (Label/M, `#4D4D4D`). Fondo `#F4F4F4`.
  - Opción activa: fondo `#111111`, textos blancos (`#CCCCCC` el secundario) y check blanco a la derecha.
- **Textos**: «Todos los ejercicios», «Cerrar», secciones «Powerhit», «Crosshit», «Streethit»; opciones
  «Powerhit · Sumatorio» (874 competidores), «Sentadilla» (1.412), «Press de banca» (1.248; Q14), «Peso muerto» (1.586),
  «Peso muerto sumo» (982), «Crosshit · Sumatorio» (612), «Snatch» (744), «Clean» (801), «Clean & Jerk» (769),
  «Streethit · Sumatorio» (509), «Dominada» (1.104), «Muscle-up» (612), «Fondo» (858).
  En la 4.0 sin la sección Streethit (H1).
- **Interacción**: tocar una opción cierra la hoja y la cabecera «salta» a ese ejercicio (03.3); el carrusel y el
  indicador quedan en esa página. «Cerrar», swipe abajo o atrás del sistema cierran sin cambios.
- **Datos**: `/summary` de `powerlifting` y de `crossfit` (`items[].exercise`, `items[].total`).
- **Notas del Figma**: 03.1 «Punto de partida: el enlace «Ver todos» de la cabecera del ranking abre la lista de
  ejercicios.» · 03.2 «Agrupados por disciplina, con el número de competidores. El activo aparece seleccionado.» ·
  03.3 «El sheet se cierra y la cabecera salta a ese ejercicio.»

---

## RNK-04 — Filtros

**Comportamiento común** (descripción del Flujo 04 y notas de Desarrollo, literales):
- «La fila de filtros se desliza en horizontal (Orden, Género, Nivel, Edad, Lugar). Cada chip abre su sheet. Género
  es de selección única: al elegir una opción se desactiva la otra. Nivel y Edad permiten seleccionar varios a la
  vez. El chip activo (negro) muestra la selección y el ranking se recalcula.»
- «Los filtros no «filtran» la lista: crean un ranking nuevo con puestos nuevos. Si una mujer es la 4.ª del ranking
  mixto y filtras por mujeres, pasa a ser la 1.ª si es la mejor de ellas.»
- «Todos los filtros (Género, Nivel, Edad y Lugar) reconfiguran el ranking: se crea un ranking nuevo con puestos
  nuevos, no se mantienen los puestos globales.»
- Diseño (04.3): «Al elegir una opción el sheet se cierra y el chip queda activo (negro) mostrando la opción elegida.»
- Sin resultados (04.12): «Ningún Hit coincide con los filtros. Se quitan desde los propios chips, sin botón extra.»

**Cómo se combinan**: todos a la vez (AND) en la misma petición: `order` + `gender` + `levels` (csv) + `ages` (csv,
unión de tramos) + `place`. El servidor numera 1..N tras filtrar. `me` se recalcula con los filtros.

**Chip activo**: fondo `#111111`, icono y texto blancos, chevron blanco; el texto pasa a ser la opción elegida
(«HitPoints», «Mujer», «Avanzado», «Masters», «Nacional»). Lugar = Nacional sustituye el pin por la **bandera** del
país del usuario (11 × 8 dp). Con varias opciones en Nivel/Edad: no dibujado (Q26).

**Cómo se borran**: abriendo el chip y eligiendo la opción neutra («Peso levantado», «Ambos», «Todos los niveles»,
«Todas las edades», «Global»), que vuelve el chip a su estado por defecto (texto «Orden», «Género»…).

**Hoja de filtro (patrón común)**: bottom sheet desde abajo con scrim; asa 36 × 4 dp `#CCCCCC`; cabecera DS `Sheet
Header` con título (Label/L/Bold, mayúsculas) y «Cerrar» subrayado; opciones = tarjetas de 358 × ≈54 dp, radio
`radius/sm`, separación ≈10 dp: título Label/L/Bold `#111111` y subtítulo Label/M `#4D4D4D` (mayúsculas);
seleccionada: fondo `#111111`, título blanco, subtítulo `#CCCCCC`, check blanco 24 dp a 16 dp del borde. La hoja
mide lo que su contenido (no a pantalla completa).

### RNK-04.1 — Fila de filtros deslizada
- **Referencia**: Flujo 04 · r0c0, r1c0, marco (520, 264).
- **Estructura**: RNK-01.1 con la fila de chips desplazada a la izquierda (se ven Género, Nivel, Edad); flecha
  discontinua indica el arrastre.
- **Notas del Figma**: Qué ocurre: «La fila de filtros se desliza en horizontal: Edad, Lugar, Círculo, Verificado.»
  (Círculo y Verificado no existen en el resto del Figma ni en el API: Q8).

### RNK-04.2 — Hoja «Ordenar por» → RNK-04.3 Resultado HitPoints
- **Referencia**: 04.2 r0c1/r1c1 (1030, 264); 04.3 r0c1–r0c2/r1c1–r1c2 (1540, 264).
- **Textos**: título «Ordenar por», «Cerrar»; opciones «Peso levantado» / «Kilos en la barra» (seleccionada por
  defecto) y «HitPoints» / «Peso levantado y tu peso corporal».
- **Resultado (04.3)**: chip «HitPoints» activo. En cada fila **la cifra principal pasa a HP** («142,30 HP» grande) y
  los kg quedan debajo como dato secundario («220 KG»). Tarjeta «Tu posición» sin cambios en el dibujo
  («104 kg · 76,9 HP», Q27).
- **Notas del Figma**: 04.2 «Cada filtro abre su propio sheet.» · 04.3 «La cifra principal pasa a HP; los kg quedan
  como dato secundario.» + Diseño citado arriba.
- **Datos**: `order=hitpoints`; niveles pasan a `levelHitPoints` (cabeceras y filtro de nivel).

### RNK-04.4 — Hoja «Género» → RNK-04.5 Resultado Mujer
- **Referencia**: 04.4 r0c2/r1c2 (2050, 264); 04.5 r0c2–r0c3/r1c2–r1c3 (2560, 264).
- **Textos**: título «Género»; opciones «Ambos» / «Hombres y mujeres» (por defecto), «Hombre», «Mujer» (estas dos sin
  subtítulo).
- **Resultado (04.5)**: chip «Mujer» activo; **aparecen las cabeceras de nivel**: la primera fila del contenedor es
  la cabecera «Élite» / «Desde 120 kg» (fondo `#F4F4F4`), y debajo las mujeres de Élite con podio 1-2-3 y puestos
  nuevos. Las cabeceras son **pegajosas** (RNK-05).
- **Notas del Figma**: 04.4 «Hoja de género: el usuario elige una opción (aquí, Mujer) y la hoja se cierra.»
  Desarrollo: «Selección única: al elegir una opción se desactiva la otra. A diferencia de Nivel y Edad, que admiten
  varias a la vez.» · 04.5 «Ranking solo de mujeres: aquí sí aparecen las cabeceras de nivel.» + Desarrollo citado
  arriba («Los filtros no «filtran» la lista…»).
- **Datos**: `gender=female` / `male` / `all`. Rangos femeninos de Sentadilla: Élite desde 120, Avanzado 90–119,
  Intermedio 60–89, Novato 35–59, Principiante hasta 34 (Anexo A).

### RNK-04.6 — Hoja «Nivel del levantamiento» → RNK-04.7 Resultado Avanzado
- **Referencia**: 04.6 r0c3/r1c3 (3070, 264); 04.7 r0c4/r1c4 (3580, 264).
- **Textos**: título «Nivel del levantamiento»; opciones «Todos los niveles» / «De principiante a élite» (por
  defecto), «Élite» / «Desde 170 kg», «Avanzado» / «140–169 kg», «Intermedio» / «100–139 kg», «Novato» / «60–99 kg»,
  «Principiante» / «Hasta 59 kg». Los rangos dependen de ejercicio, género y orden (Anexo A, H2).
- **Selección múltiple**: marcar un nivel no desmarca los demás; «Todos los niveles» = sin filtro (desmarca el
  resto). Si la hoja se cierra al tocar o se queda abierta: Q12.
- **Resultado (04.7)**: chip «Avanzado» activo; lista con los competidores de Avanzado (el dibujo muestra puestos 8,
  9, 10, 11 sin podio, Q9; según las notas deben empezar en 1). Sin cabeceras (Género = Ambos).
- **Notas del Figma**: 04.6 «Hoja de nivel con selección múltiple: se pueden marcar varios niveles a la vez (aquí,
  Avanzado). Elegir uno no desactiva los demás, a diferencia de Género.» Desarrollo: «Importante: Nivel admite varios
  valores a la vez (una lista de niveles), no un valor único como Género.» · 04.7 «Los puestos se recalculan dentro
  del nivel elegido.»
- **Datos**: `levels=advanced[,elite…]` sobre `levelWeight` (kg) o `levelHitPoints` (HP).

### RNK-04.8 — Hoja «Categoría de edad» → RNK-04.9 Resultado Masters
- **Referencia**: 04.8 r0c4–r0c5/r1c4–r1c5 (4090, 264); 04.9 r0c5/r1c5 (4600, 264). En 04.8 la fila de chips está
  desplazada al final (se ven «Edad» y «Lugar»).
- **Textos**: título «Categoría de edad»; «Todas las edades» / «Desde 14 años» (por defecto), «Subjunior» / «14 a
  18 años», «Junior» / «19 a 23 años», «Open» / «Desde 24 años», «Masters» / «Desde 40 años».
- **Resultado (04.9)**: chip «Masters» activo (icono tarta), puestos nuevos dentro del tramo.
- **Notas del Figma**: 04.8 «Hoja de edad con selección múltiple: se pueden marcar varias categorías a la vez (aquí,
  Masters +40). Elegir una no desactiva las demás, a diferencia de Género.» Desarrollo: «Importante: Edad admite
  varios valores a la vez (una lista de categorías), no un valor único como Género.» · 04.9 «Los puestos se
  recalculan dentro de la categoría.» Desarrollo: «Masters también reconfigura el ranking: puestos nuevos dentro del
  grupo de edad.»
- **Datos**: `ages=subjunior,junior,open,masters` (unión). API (D18): `subjunior` ≤ 18 (sin mínimo; el Figma dice
  14), `junior` 19–23, `open` ≥ 24, `masters` ≥ 40 (un usuario de 40+ está en Open y en Masters).

### RNK-04.10 — Hoja «Localización» → RNK-04.11 Resultado Nacional
- **Referencia**: 04.10 r0c5–r0c6/r1c5–r1c6 (5110, 264); 04.11 r0c6/r1c6 (5620, 264).
- **Textos**: título «Localización»; «Global» / «{n} competidores» (ej. «18.492 competidores», por defecto),
  «Nacional» / «{País} · {n} competidores» (ej. «España · 2.104 competidores»), «Actual» / «Tu ubicación · radio de
  50 km».
- **Resultado (04.11)**: chip «Nacional» activo con la **bandera del país del usuario** en lugar del pin; ranking
  solo de ese país con puestos propios.
- **Notas del Figma**: 04.10 «Hoja de localización con tres opciones: Global, Nacional (el país de la ficha del
  usuario) y Actual (su geolocalización, radio de 50 KM). Al elegir una, la hoja se cierra.» · 04.11 «Solo el país del
  usuario, con puestos propios. El chip dice «Nacional» y lleva la bandera del país.» Producto: «NACIONAL es el país
  que el usuario indicó como nacionalidad en la app, no el país donde está. Un rumano que vive en España ve Rumanía.»
- **Datos**:
  - `place=world` / `national` (mismo `country_code` que el usuario; usuarios sin país no salen) / `near` (≤ 50 km
    desde la **ubicación guardada** del usuario; P9).
  - Nombre del país: de `countryCode` del perfil propio (`GET /v2/users/{miId}` → `countryCode`), con el nombre
    localizado del sistema (`Locale`). No viene en el ranking si `me` es `null`.
  - Contadores de cada opción: no los da el API directamente (H3).
- **Flujo «Actual»** (no dibujado; P9 + código actual):
  1. Al elegir «Actual» la primera vez se pide permiso de ubicación (coarse basta: el servidor redondea a ~1 km, C18).
  2. Con permiso: se lee la ubicación (`RankingLocationService.getCurrentLocation`) y se **guarda** en el perfil con
     v1 `PATCH /api/users/{id}/personal-info` (`latitude`, `longitude`; se guarda con 2 decimales), y luego
     `GET …?place=near`. Propuesta: refrescar la ubicación guardada cada vez que se elige «Actual» (el Figma dice
     «Tu ubicación», el API usa la guardada; Q35).
  3. Permiso denegado → `HitPopup` con los textos de hoy (`loc_perm_title`, `loc_perm_msg`) y se mantiene la opción
     anterior.
  4. `409 RANK_NEAR_NO_LOCATION` → popup con los textos propuestos del contrato: «Guarda tu ubicación» / «Para ver
     quién levanta cerca de ti, guarda tu ubicación.»
  5. Chip activo con «Actual»: no dibujado (Q28).
- **Diferencia con la app actual**: hoy «Actual» filtra en cliente a 10 km; en la 4.0 son 50 km en servidor.

### RNK-04.12 — Sin resultados
- **Referencia**: Flujo 04 · r0c7, r1c7, marco (6640, 264).
- **Estructura**: barra compacta (con scroll); chips (dibujados sin activar, Q10); **Empty State**: ilustración de
  tres filas discontinuas «1-2-3» con una lupa en un círculo `#F4F4F4` superpuesta en la fila 2; título; cuerpo; sin
  botón; sin tarjeta «Tu posición»; sin FAB (Q20).
- **Textos**: «Sin resultados» · «Ningún Hit coincide con {filtros}. Prueba a quitar algún filtro.» donde
  `{filtros}` = las etiquetas de los filtros activos unidas por « · » (ej. «Mujer · Élite · Masters»; propuesta: en
  el orden de los chips, solo los activos y sin Orden).
- **Notas del Figma**: «Ningún Hit coincide con los filtros. Se quitan desde los propios chips, sin botón extra.»
- **Datos**: `total == 0` con algún filtro activo (o con `q`, ver RNK-05.5).

---

## RNK-05 — Scroll del ranking (cabecera colapsada y franjas de nivel)

- **Referencia**: Flujo 05 · Scroll del ranking.pdf; 05.1 r0c0/r1c0 (520, 264); 05.2 r0c1/r1c1 (1030, 264); 05.3
  r0c1–r0c2 (1540, 264); 05.4 r0c2/r1c2 (2050, 264); 05.5 r0c2–r0c3/r1c2–r1c3 (2560, 264).
- **Descripción del flujo** (literal): «Al hacer scroll la cabecera se colapsa: el carrusel desaparece y queda una
  barra oscura fija con la sección y el ejercicio (tap → "Todos los ejercicios") y búsqueda. Los filtros y tu posición
  quedan fijos debajo. La franja de cada nivel se queda pegada arriba y el siguiente nivel empuja al anterior.»
- **Barra compacta** (DS `Header` · Compact): fondo `#111111` que incluye la barra de estado (iconos claros), alto
  96 dp con la barra de estado (52 dp de contenido). Overline «Ranking · {n} competidores» (Label/M, `#CCCCCC`,
  mayúsculas) a (16, ≈55); debajo título del ejercicio «Sentadilla» (Title/M, Saira Condensed Bold 20, blanco) +
  chevron abajo blanco; lupa blanca 24 dp a la derecha. Tap en título/chevron → RNK-03.2.
- **Zona fija** bajo la barra: fila de chips (12 dp arriba y abajo) + divisor + tarjeta «Tu posición» en estado
  **Fija** (con borde inferior: divisor 1 dp `#E6E6E6` a ancho completo bajo la tarjeta). La lista se desplaza por
  debajo. Total fijo ≈ 96 + 60 + 85 dp.
- **Franjas de nivel** (solo cuando hay cabeceras, es decir, Género = Hombre o Mujer; ver Q13): la cabecera del nivel
  en pantalla se pega justo debajo de la zona fija; cuando llega la siguiente la **empuja** hacia arriba hasta que la
  anterior desaparece bajo «Tu posición». Siempre hay una sola franja visible.
- **Textos**: «Ranking · 1.412 competidores», «Sentadilla».
- **Notas del Figma**:
  - 05.1 Qué ocurre: «Barra compacta, filtros y tu posición fijos. La franja Élite queda pegada arriba.» Diseño: «Tu
    posición pasa a estar fija bajo los filtros: deja libre la parte baja para el tab bar flotante y el botón Subir
    Hit.»
  - 05.2: «La franja Avanzado llega arriba y empuja a Élite: suben juntas hasta que Élite desaparece bajo tu
    posición.» Desarrollo: «Encabezados pegajosos por nivel con efecto empuje (Compose: stickyHeader en LazyColumn ·
    iOS: secciones con pinnedViews). Se pegan justo debajo de la zona fija: barra compacta + filtros + tu posición.
    Siempre hay una sola franja visible.»
  - 05.3: «La franja Avanzado empuja a Élite y queda fija.» · 05.4: «Siempre se ve una sola franja: la del nivel en
    pantalla.»
- **Interacción**: el colapso sigue al dedo (nested scroll); el hero y el header Large salen por arriba y la barra
  compacta aparece al terminar de salir (transición no especificada: propuesta, fundido de 150 ms). Al volver arriba
  del todo se expande de nuevo. Cambio de color de la barra de estado (oscura en compacto).
- **Android**: Compose `LazyColumn` + `stickyHeader` por nivel (lo pide la nota). La cabecera colapsable con
  `nestedScroll` (comportamiento tipo `exitUntilCollapsed`); chips y tarjeta fuera de la `LazyColumn` o como
  elementos fijos encima.

### RNK-05.5 — Buscar
- **Referencia**: marco (2560, 264), anotación «Tap en la lupa» desde 05.4.
- **Estructura**: la barra compacta crece hasta ≈196 dp (con barra de estado) y muestra bajo el título un **campo de
  búsqueda** (DS `Search Field`, `ds-forms.md`, variante oscura): 358 × ≈48 dp, radio `radius/sm`, fondo `#1C1C1C`,
  borde 1,5–2 dp blanco (foco), placeholder Body/L blanco y lupa gris a la derecha. Debajo, chips, tarjeta y lista
  normales.
- **Textos**: placeholder «Buscar competidor o círculo» (los círculos no existen en la 4.0: Q3).
- **Notas del Figma**: «Buscador de competidor o círculo bajo la barra compacta.»
- **Comportamiento** (no dibujado; propuesta): búsqueda al escribir con debounce de 300 ms; cada búsqueda pide
  `offset=0`; las filas **conservan su puesto** (P6); «Tu posición» no cambia (`me` ignora `q`); `total` = coincidencias.
  Sin coincidencias → RNK-04.12 con otro cuerpo (no dibujado, Q30). Cerrar (lupa otra vez, atrás o X del campo) borra
  `q` y recarga.
- **Datos**: `q={texto}` en `GET /v2/ranking/{sport}/{exercise}`.

---

## RNK-06 — Tu puesto

- **Referencia**: Flujo 06 · Tu puesto.pdf; 06.1 r0c0/r1c0 (520, 264); 06.2 r0c1/r1c1 (1030, 264); 06.3 r0c1–r0c2/
  r1c1–r1c2 (1540, 264).
- **Descripción del flujo** (literal): «La tarjeta «Tu posición», fija bajo los filtros, muestra tu puesto. «Ver»
  desplaza la lista hasta tu fila, que queda resaltada, y la tarjeta sigue anclada. Al pulsar tu fila se abre tu Hit.»
- **06.1**: RNK-01.1 con tap en «Ver». Qué ocurre: «La tarjeta fija bajo los filtros muestra tu puesto (#16).»
- **06.2**: barra compacta, zona fija, lista desplazada (filas 13–18 visibles) y **tu fila resaltada**: fondo rosa
  claro `#FEF0EF` (el mismo del indicador activo del tab bar) y avatar con anillo rojo `#E00038` (ver Q2: el DS dibuja
  la fila «Mi» en negro). Qué ocurre: «La lista se desplaza hasta tu fila, resaltada con el anillo de marca.»
  Desarrollo: «La tarjeta «Tu posición» sigue anclada bajo los filtros durante el scroll.»
- **06.3**: Ver Hit con tu Hit (RNK-07.1). Qué ocurre: «Al pulsar tu fila se abre el detalle de tu Hit.»
- **Cálculo de «Ver»** (D16: «Tu puesto → Ver calcula la página con `me.position`»):
  - Si la fila `me.position` ya está cargada → `animateScrollToItem` hasta ella.
  - Si no → `offset = ((me.position − 1) / limit) * limit` y se carga esa página. Para no encadenar decenas de
    peticiones (límite 50/min), propuesta: lista con **ventana**: se sustituye la lista por la página de tu puesto y se
    cargan páginas **anteriores al subir** y siguientes al bajar (Paging 3 con clave `offset` y `initialKey`).
  - Posición final de la fila: no especificada (propuesta: justo debajo de la zona fija).
  - El resaltado se mantiene mientras la fila esté en la lista (propuesta: siempre que `row.user.id == me.user.id`,
    no solo tras «Ver»).
- **Tu fila en la lista**: es una `HbRankingCard` con `isMine = true`. Tocarla → Ver Hit de `me.hitId`.
- **Tarjeta sin `me`** (no compites con esos filtros, no tienes Hit en el ejercicio, o filtras por otro género): no
  dibujado (Q11). Propuesta: ocultar la tarjeta (como en RNK-01.2/01.3/04.12).
- **Exploración · Tu posición fija** (wireframe, «no toca másters ni librería»): justifica la decisión ya aplicada en
  los flujos: «Tu posición» deja de flotar sobre el tab bar y pasa a una tarjeta fija bajo los filtros; «Ver» desplaza
  hasta tu fila; «Subir Hit vuelve a ser un FAB redondo junto al tab bar.» Variantes: «A · Android · Tab bar a ancho
  completo; FAB Subir Hit flotando encima», «B · Android · Scroll: tarjeta fija bajo los filtros; FAB sobre el tab
  bar», «C · iOS · Mismo patrón con tab bar liquid glass». Su tab bar oscuro, la fila de chips con «Círculo» y
  «Verificado» y las cabeceras en ranking mixto **no** se construyen: mandan los flujos.

---

## RNK-07.1 — Ver un Hit

- **Referencia**: Flujo 07 · Ver un Hit.pdf, r0c0, r1c0, marco (520, 264). También RNK-06.3 (tu Hit). La versión
  adaptativa (plegables/tablet, Comprobar peso en panel) está en `adaptive.md` / Pantallas Especiales · 02 Ver Hit.
- **Descripción del flujo** (literal): «Al pulsar una fila se abre el Hit del competidor: vídeo con sello de
  verificación, acciones (comprobar peso, compartir, denunciar) y datos del Hit. Deslizando el vídeo se ven sus Hits
  en otros ejercicios.»
- **Estructura** (pantalla completa sobre fondo blanco, sin tab bar):
  1. Barra de estado clara.
  2. **Barra superior** (y 44–100): flecha atrás 24 dp a 16 dp; avatar 40 dp (sin anillo) a x 56; a su derecha nombre
     (Title/M, Saira Condensed Bold 20, `#111111`) y debajo «{n} Hits subidos» (Label/M, `#4D4D4D`); a la derecha botón
     secundario pequeño «Ver perfil» (DS `Button` S contorno: ≈98 × 28 dp, borde 1,5 dp `#CCCCCC`, radio `radius/xs`,
     Label/M/Bold `#111111`).
  3. **Tarjeta del Hit** centrada (x 42–348, 306 dp de ancho), y 100–768:
     - **Vídeo** 306 × 544 dp (9:16), radio superior `radius/md`, de borde a borde, con degradados negros arriba y
       abajo (240 dp cada uno; .fig, F15.29).
     - Arriba a la izquierda (16 dp): etiqueta de disciplina «Powerhit» (DS `Tag`: fondo blanco sobre el vídeo,
       radio `radius/2xs`, Label/S/SemiBold blanco, fondo `alpha-white/300`, 16 %; .fig, F15.29); debajo título del ejercicio «Sentadilla» (Display/L, blanco) y
       «#{posición}» (Display/M, blanco).
     - Centro: **botón play** 72 dp: círculo `bg/overlay` (#111111 al 72 %) con anillo 2 dp `#E00038` y triángulo
       blanco (.fig, F15.29).
     - Columna de acciones a la derecha (16 dp del borde, centrada en x ≈ 332): icono blanco 24 dp + etiqueta
       (Label/S/SemiBold blanco, mayúsculas, 2 dp debajo del icono) — «Peso» (icono lupa sobre disco), «Compartir»
       (`share`), «Denunciar» (`flag`); 16 dp entre acciones (58 entre centros) y la columna a 32 del borde inferior del
       vídeo (.fig, F15.29).
     - **Barra de progreso** a 16 dp de los lados y a 12 del borde inferior del vídeo (13 en el .fig): 3 dp, pista
       `alpha-white/400` (24 %), progreso `#E00038`.
     - **Panel de datos** (84 dp: 12 arriba, etiqueta 16 + cifra 48, 8 abajo; fondo blanco): «Peso levantado»
       (Label/S/SemiBold `#4D4D4D`) a la izquierda y «HitPoints» a la derecha; debajo cifras Display/XL (Saira
       Condensed ExtraBold 48, `#111111`) con unidad Label/L/SemiBold `#4D4D4D` a 4: «152,5 KG» y «90,2 HP» (.fig, F15.29).
     - **Pie** (DS Section Header Band, 40 dp, fondo `#F4F4F4`, radio inferior `radius/md`): nivel «Avanzado»
       (Label/S/SemiBold `#111111`) a la izquierda y «Desde 140 kg» (Label/S/SemiBold `#6B6B6B`) a la derecha (.fig, F15.29).
     - Borde 1 dp `#E6E6E6` en el panel y el pie (lados y abajo; el vídeo llega al borde), sin sombra (.fig, F15.29).
  4. **Tarjetas vecinas** asomando a izquierda y derecha (≈34 dp visibles, más bajas y atenuadas) y **Page
     Indicator** centrado bajo la tarjeta (y ≈783). Ver «Deslizar» abajo y «Carrusel de Hits del dueño (F13.2)».
- **Textos**: «{username}» (dibujado «Marcos Vidal», H7), «{n} Hits subidos», «Ver perfil», «Powerhit», «Sentadilla»,
  «#16», «Peso», «Compartir», «Denunciar», «Peso levantado», «HitPoints», «{kg} KG», «{hp} HP», «{Nivel}»,
  «Desde {umbral} kg».
- **Interacción y navegación**:
  - Play → reproduce **desde donde empieza el ejercicio hasta el final, en bucle** («de forma continua»); tocar el
    vídeo pausa/reanuda (propuesta). La barra roja sigue la reproducción.
  - «Peso» → RNK-07.2. «Compartir» → exportar y compartir el Hit (`profile.md`, Animaciones · Compartir Hit; hoy
    `HitActions.shareVideo`). «Denunciar» → hoja de denuncia (no dibujada para Hits; propuesta abajo).
  - «Ver perfil» y tocar avatar/nombre → perfil del competidor (`profile.md`, Perfil · Flujo 06). En tu Hit, ver Q15.
  - Atrás (flecha o sistema) → vuelve al ranking con el scroll y los filtros intactos.
  - **Deslizar** a los Hits del mismo competidor en otros ejercicios: dibujado, pero `sources.md` lo deja para la
    **4.1** («deslizar entre Hits (4.1)»). En la 4.0 propuesta: un solo Hit, sin vecinas ni indicador (Q16). **Superado por F13.2** (José, 2026-11-26): carrusel con `ownerBests`, igual que iOS.
- **Tu Hit** (F15.3): en vez de «Denunciar», el «⋯» abre el «Menú · Hit» (`profile.md` C10: Editar inicio · Archivar
  · Eliminar). Archivar deja el Toast con «Deshacer»; eliminar vuelve atrás.
- **Estados** (no dibujados; el índice cita «el vídeo de un Hit cargando o fallido» en un flujo «Invitado y sesión»
  que no existe en el Figma, Q25). Propuesta:
  - Cargando el Hit: skeleton de la tarjeta. Cargando el vídeo: el `VideoPlayer` de hoy (spinner hasta el primer
    fotograma y fundido de 200 ms).
  - `HIT_NOT_FOUND` (borrado u ocultado; el ranking puede ir 20 min por detrás, D27) → `HitPopup` genérico y cerrar.
    **Hoy (F13.fix-1)**: Dialog y atrás solo si no queda ninguna página; una vecina que da 404 se quita del carrusel.
  - **Abierto por un enlace** (Figma 2026-11-28, Compartir · Flujo 18; **F15.7**): «Hit no disponible» o «Sin
    conexión» a pantalla entera («Pantalla / Enlace no disponible», `profile.md` SHR-18 y PRF-N04), con «Ir al
    ranking» y la flecha al Ranking; solo antes de haber visto el Hit.
  - Error de vídeo → mensaje sobre la tarjeta con «Reintentar».
- **Datos**: `GET /api/v2/hits/{hitId}?unit` → `HitDetail`:

  | Elemento | Campo |
  |---|---|
  | Avatar, nombre | `user.profilePic` (o iniciales), `user.username` |
  | «{n} Hits subidos» | `user.hitsCount` (publicados, visibles, globales) |
  | Etiqueta disciplina | `sport` (`powerlifting` → «Powerhit», `crossfit` → «Crosshit») |
  | Título | `exercise` |
  | «#{n}» | `position` (puesto **sin filtros**, D4; `null` → no se muestra) |
  | Vídeo | `videoUrl`; inicio del bucle `segments.liftStart` (`null` en Hits antiguos → desde 0, H9) |
  | Peso levantado | `total.value` + `total.unit` («KG»/«LBS») |
  | HitPoints | `hitPoints` |
  | Nivel del pie | `levelWeight` (propuesta; Q29) |
  | «Desde {umbral} kg» | límite inferior del nivel (no lo da el API: H2) |
  | Ocultar «Denunciar» | `isOwn == true` (y el «⋯» de C10 en su lugar) |
  | Páginas del carrusel | `ownerBests[] {sport, exercise, hitId}` (F13.2) |

  Desde una fila de `official` (sin `hitId`): abrir `hits[0].hitId` (propuesta, Q17).
- **Notas del Figma**: Qué ocurre: «Vídeo con sello de verificación, acciones y datos del Hit. Al pulsar play, el
  vídeo se reproduce solo desde donde empieza el ejercicio hasta que termina, de forma continua. Para ver el peso que
  se va a levantar hay que pulsar «Peso» (Comprobar peso).» Diseño: «Deslizando el vídeo se ven los Hits del mismo
  competidor en otros ejercicios.» (El sello de verificación no está dibujado: H6.)
- **Denuncia (propuesta, no dibujada para Hits)**: reutilizar la hoja de «Denunciar perfil» de Perfil · Flujo 09
  (`profile.md`): título (para Hit, texto pendiente: Q18), texto «Selecciona el motivo. Revisaremos tu denuncia y
  actuaremos si incumple las normas.», motivos «Contenido inapropiado» / «Imágenes o textos no aptos»
  (`inappropriate_content`), «Spam o engaño» / «Publicidad o información engañosa» (`spam`), «Acoso o lenguaje
  ofensivo» / «Insultos, amenazas o discriminación» (`offensive_language`), «Otro motivo» / «Cuéntanos qué ocurre»
  (`other`, con comentario), botón «Enviar denuncia», confirmación «Denuncia enviada. Gracias por avisarnos.»
  → `POST /api/v2/hits/{hitId}/report` `{ reason, comment? }` (comentario ≤ 1000; no mandar `comment: null`, omitir la
  clave) → 201 `{ reportId }`. Errores: `RANK_SELF_REPORT` (no debería ocurrir: se oculta), `RANK_REPORT_REASON_INVALID`,
  `RANK_COMMENT_INVALID`, `HIT_NOT_FOUND`. Repetir se permite.

### Carrusel de Hits del dueño (F13.2, F13.fix-1)

Sustituye a Q16/H8 («un solo Hit», 4.1) por decisión de José (2026-11-26), igual que iOS.
- **Páginas**: `HitDetail.ownerBests` (los Hits que cuentan del dueño, en el orden de `bests`; ejercicios desconocidos y
  `official` fuera). Un Hit abierto que **no** está en `ownerBests` (un Hit archivado o superado, p. ej.) sustituye a la
  entrada de su ejercicio, como dice el OpenAPI; con una sola página, sin carrusel ni indicador.
- **Pager**: `HorizontalPager`; las vecinas asoman más pequeñas y atenuadas; Page Indicator del DS bajo la tarjeta, con
  la barra en el paso activo (DS, Q1), no los 13 pasos fijos del dibujo.
- **Peticiones**: `GET /v2/hits/{id}` de la página visible y sus 2 vecinas, una sola vez cada una (el género del
  dueño, una vez). Con un cambio de unidades se recargan las páginas cargadas.
- **Vídeo**: reproductor solo en la página asentada (`settledPage`); al deslizar se pausa y se suelta el de la
  anterior. Las vecinas se pintan **sin fotograma** (la tarjeta sin vídeo, `HitCardEmpty` si cargan o fallan): así no
  se descarga el vídeo entero de cada una.
- **Acciones y hojas** (Peso, Compartir, Denunciar / ⋯) son las del Hit visible. Enlaces y notificaciones comparan con
  el Hit visible (`VISIBLE_HIT_ID` en la entrada de la pila).

## RNK-07.2 — Hoja «Comprobar peso»

- **Referencia**: Flujo 07 · r0c1, r1c1, marco (1030, 264), anotación «Tap en Peso».
- **Estructura**: bottom sheet sobre Ver Hit (scrim ≈50 %), borde superior ≈134 dp bajo el marco, radio
  `radius/xl`, asa; DS `Sheet Header`: «Comprobar peso» + «Cerrar». Debajo:
  - **Vídeo** 216 × 384 dp (9:16) centrado, radio `radius/sm`; triángulo de play blanco de contorno (≈24 dp, sin
    círculo) en el centro; abajo a la izquierda (12 dp) la etiqueta del tramo «0:02 – 0:08» (Label/M/Bold blanco).
  - **Desglose** (filas de ≈39 dp con divisor 1 dp `#E6E6E6`, márgenes 16): etiqueta a la izquierda (Label/L/Medium,
    `#4D4D4D`, mayúsculas) y cifra a la derecha (Figure/M, Saira Condensed Bold 20, `#111111`) + unidad («KG», Body/M
    `#4D4D4D`). Fila total con la cifra en `#E00038`.
  - **Nota** al pie (Body/M Regular, `#4D4D4D`).
- **Textos**: «Comprobar peso», «Cerrar», «{m:ss} – {m:ss}», «Peso discos», «Peso barra», «Peso total», «{n} KG»,
  «Primeros segundos del mismo vídeo: los discos en la barra antes del levantamiento. Así cualquiera puede comprobar
  el peso.»
- **Interacción**: play reproduce el **vídeo publicado entero, de 0:00 al final** (B55; no empieza en `liftStart` como Ver Hit); **Superado por F15.22 (José 2026-11-30): de 0:00 a `liftStart`, sin bucle; sin segundo del ejercicio, entero.** «Cerrar», swipe
  abajo o atrás cierran. El vídeo de la pantalla de detrás se pausa mientras la hoja está abierta (propuesta).
- **Datos**: `HitDetail.load[]` → `type == "plates"` → «Peso discos», `type == "bar"` → «Peso barra» (las entradas de
  peso 0 no vienen: mostrar «0»); `total` → «Peso total»; `segments.weighInStart`–`weighInEnd` → etiqueta del tramo (dónde
  están los discos; el vídeo se reproduce entero igual); **Superado por F15.22 (José 2026-11-30): de 0:00 a `liftStart`, sin bucle; sin segundo del ejercicio, entero.** `videoUrl`. Hits antiguos con `segments == null`: vídeo entero,
  **sin etiqueta** del tramo, y el desglose (barra 20 kg + discos con el resto, P12) (B50).
- **Notas del Figma**: Qué ocurre: «Se reproduce el vídeo entero, en bruto y sin recortar: se ve la comprobación del
  peso (discos y barra) y después la ejecución del ejercicio. No empieza en el inicio del ejercicio, como en Ver Hit.» **Superado por F15.22 (José 2026-11-30): de 0:00 a `liftStart`, sin bucle; sin segundo del ejercicio, entero.**
  Nota de Pantallas Especiales · 02 (`adaptive.md`): en pantallas anchas se abre en un panel junto al vídeo.

---

## RNK-08.2 — Visor de la foto de un competidor

- **Referencia**: Flujo 08 · Ver la foto de un competidor.pdf, r0c1, r1c1, marco (1030, 264); 08.1 = RNK-01.1 con
  «Tap en su foto». Componente del DS `Visor · Foto de perfil` (`ds-content.md`); Perfil · Flujo 08 usa el mismo.
- **Estructura**: pantalla completa fondo `#111111` (también bajo la barra de estado, iconos claros); cerrar «X»
  blanca 24 dp arriba a la derecha (16 dp, centro en y ≈72); foto circular de **320 dp** centrada (y 188–508) con anillo de 2 dp
  del color del puesto; nombre (Display/M, Saira Condensed, blanco) centrado ≈36 dp bajo la foto; subtítulo (Body/L,
  gris claro ≈`#BDBDBD`); botón primario «Ver perfil» (DS `Button` primario, 358 × 44 dp, `#E00038`, texto blanco)
  abajo, a 16 dp de los lados y ≈50 dp del borde inferior.
- **Textos**: «{USERNAME}», «{CC} · {Nivel} · #{posición} en {Ejercicio}» (ej. «ES · Élite · #1 en Sentadilla»),
  «Ver perfil».
- **Interacción**: «Ver perfil» → perfil del competidor (Perfil · Flujo 06; la nota dice «flujo 05», Q22). Cierra con
  la X, swipe abajo o atrás.
- **Datos**: los de la fila tocada, sin llamada nueva: `user.profilePic`, `user.username`, `user.countryCode`, nivel
  (`levelWeight`/`levelHitPoints` según el orden), `position` (puesto **con los filtros actuales**), nombre del
  ejercicio activo (en `official`: nombre de la disciplina, propuesta). Sin foto (`profilePic == null`): Q23.
- **Notas del Figma**: 08.1 «Punto de partida: cada fila del ranking muestra la foto del competidor; al tocarla se abre
  a pantalla completa.» · 08.2 «Foto grande con el anillo de su puesto, usuario y nivel. «Ver perfil» abre su ficha
  (Perfil · flujo 05).» Desarrollo: «Color del anillo según el puesto del competidor: puesto 1 = dorado, puesto 2 =
  plateado, puesto 3 = bronce, resto de puestos = rojo de marca (tokens de metal oro, plata y bronce; rojo = marca).
  Tocar la foto abre el visor; tocar el resto de la fila abre el Hit (flujo 07). Se cierra con la X o deslizando hacia
  abajo.»

---

## Componentes del Design System (grupo 07 · Ranking)

Portada: «Todo lo del ranking: tarjeta de ranking, país, nivel, banderas y tu posición.» 5 componentes, Android ·
iOS, Light · Dark. Todos «Marca pura» (idénticos en Android e iOS); se cambia el modo de la variable Theme, no el
componente. Las 5 «Etiqueta · componente principal» son solo los rótulos de las fichas.

Colores medidos en el Figma (los tokens con nombre están en `foundations.md`; aquí el valor para comprobar):

| Rol | Claro | Oscuro |
|---|---|---|
| Texto principal | `#111111` | `#FFFFFF` |
| Texto secundario | `#4D4D4D` | `#CCCCCC` |
| Chevron | `#6B6B6B` | `#949494` (medido en F1.9; Mi: `content/inverse-secondary`) |
| Separador / borde | `#E6E6E6` | `#2B2B2B` (medido en F1.9) |
| Marca | `#E00038` | `#E00038`; el enlace «Ver» va en `content/brand` oscuro `#FF7D7F` (medido en F1.9) |
| Fondo fila Gold / Silver / Bronze | `#F7EDD4` / `#EEF2F7` / `#F7E4D4` | `#4E4731` / `#484B4E` / `#4B4137` |
| Fondo fila Default | `#FFFFFF` | `#1C1C1C` |
| Fondo fila Mi (DS) | `#111111` (textos blancos) | `#F4F4F4` (textos oscuros) |
| Medalla oro: relleno / borde / número | `#E8CD7E` / `#C7A653` / `#2B1F00` | ídem |
| Medalla plata: relleno / borde / número | `#D6DDE6` / `#A9B4C3` / `#111827` | ídem |
| Medalla bronce: relleno / borde / número | `#DBB895` / `#BD9773` / `#111111` | ídem |
| Anillo avatar oro / plata / bronce | `#C9A227` / `#9AA3AE` / `#B5764A` | ídem |
| Anillo avatar Default (DS) / Mi | `#CCCCCC` / `#E00038` | ídem |

### Ranking Card (6.01) — `HbRankingCard`

- **Para qué**: «Fila de ranking: contiguas, sin radio ni sombras exteriores, con separador inferior sutil. Podio
  Gold, Silver y Bronze con tonos metálicos contenidos y números de contraste AA.» Cuándo usarlo: «Rankings y listas
  de competidores.» Cuándo no: «Como tarjeta suelta con sombra.»
- **Anatomía**: 1 Medalla («Posición o metal del podio.»), 2 Avatar y datos («Foto o iniciales, nombre, nivel y
  país.»), 3 Cifras («Peso (KG) y puntos (HP).»), 4 Foco accesible («Capa de foco para accesibilidad (Mostrar foco).»).
- **Variantes**: Tipo (5): **Gold, Silver, Bronze, Default, Mi** · Cifras (3): **1–4, 5, 6** (dígitos del puesto;
  el número del puesto se hace más pequeño con 5 y 6 cifras; Gold/Silver/Bronze solo en 1–4). Propiedades: Nombre,
  Peso (KG), Puntos (HP), Posición, Sin foto, Iniciales (2 letras), Mostrar foco.
- **Medidas** (Default, dp; **medidas en el vector de la hoja y la ficha en F1.9**, que mandan por A20(2)): 64 de
  alto + separador inferior 1 dp `border/default` a todo el ancho (paso de 65 en la lista; mide lo que
  el contenedor). `[16] puesto 32 [8] avatar 48 [10] textos … cifras [9] chevron 20 [9]`:
  - Puesto centrado a 32 del borde: medalla de 32 (degradado `metal/*-start → *-end`, borde de 1 por dentro en
    `metal/*-edge` **opaco** —el vector lo pinta al 100 %— y una sombra suave hacia abajo) con el número en **Figure/S
    16** y la tinta del metal; o el número suelto en **Figure/S 16**, **14** con 5 cifras y **12** con 6 o más. Pesos
    del .fig (F15.28): Figure/S/ExtraBold, Figure/XS/ExtraBold (14/20) y Figure/2XS/ExtraBold (12/16); la cifra
    principal, Figure/M/ExtraBold.
  - Avatar M (48: foto 40 + separación 2 `bg/surface` + anillo 2) de 56 a 104.
  - Nombre a 114: Title/S (16) en una línea con elipsis, línea base a 29,5. Debajo, línea base a 48,5: bandera 11 × 8
    apoyada en la línea base + 4 + código y, si hay nivel, 6 + «·» + 6 + nivel, todo en **Label/M 13** `content/
    secondary` (no Body/M 15).
  - Cifras alineadas a la derecha, terminando a ≈39 del borde: cifra principal Figure/M (20) en la línea base del
    nombre + 4 + unidad **Label/M 13**; debajo la secundaria en **Label/M 13**, en la línea base del país.
  - Chevron `chevron_forward` o48 de **20** (el glifo mide 5,65 × 9,65) a 9 del borde derecho, `content/tertiary`.
  - Lo que decía esta sección antes de medir (puesto Figure/M 20/17/14, código y cifras en Body/M 15, chevron 16 a 12,
    bandera + 6) queda sustituido.
- **Tipo Mi** en el DS: fondo `#111111`, textos blancos, anillo rojo, y ancho completo (390). En los flujos tu fila es
  rosa `#FEF0EF` dentro de la lista (Q2). En el código (F1.9) va sin separador (hueco de 1, mantiene los 65 de alto).
- **Iniciales**: sin foto, círculo `#111111` con dos letras blancas (Saira Condensed Bold) = las dos primeras letras
  del `username` en mayúsculas («PA» para PABLO_GIL, «US» para USERNAME). Sustituye al placeholder «S» de la 3.x.
  **Manda B8** (regla de Perfil, F1.6a): primera letra de cada parte, «PG» para PABLO_GIL.
- **Orden kg / HP**: con `order=hitpoints` se intercambian: principal «142,30 HP», secundaria «220 KG».
- **Comportamiento**: tocar el avatar → visor (si hay foto, Q23); tocar el resto → Hit. Estado pulsado: ripple
  Material sobre el fondo de la fila (no dibujado). «Mostrar foco»: capa de foco (border/thick 2 dp) para teclado.
- **Accesibilidad**: «Activar Mostrar foco para documentar el foco accesible.» Propuesta de etiqueta: «Puesto 4,
  OWEN_LIFTS, Reino Unido, 190 kilos, 124,1 HitPoints».
- **Desarrollo**: «Componente protegido: se usa por instancia, no se edita.» «Igual en Android e iOS.»
- **API Compose propuesta**:
  ```kotlin
  enum class HbRankingCardType { Gold, Silver, Bronze, Default, Mine }

  @Composable
  fun HbRankingCard(
      position: Int,
      username: String,
      profilePicUrl: String?,           // null → iniciales
      countryCode: String?,             // null → sin bandera ni código
      primaryValue: String,             // "220" o "142,30"
      primaryUnit: String,              // "KG"/"LBS" o "HP"
      secondaryText: String,            // "142,30 HP" o "220 KG"
      onClick: () -> Unit,
      modifier: Modifier = Modifier,
      type: HbRankingCardType = HbRankingCardType.fromPosition(position),
      level: HbLevel? = null,           // si no es null: "ES · PRINCIPIANTE"
      onAvatarClick: (() -> Unit)? = null,
  )
  ```
  **API hecha en F1.9** (manda el código): unidades tipadas para que TalkBack las lea —`primaryUnit: HbStatsUnit`,
  `secondaryValue: String` + `secondaryUnit: HbStatsUnit` en vez de `primaryUnit: String`/`secondaryText`— e
  `interactionSource` opcional. Lectura: «Puesto 4, OWEN_LIFTS, Reino Unido, Principiante, 190 kilos, 124,1 HitPoints»
  (Mine: «Puesto 16, tú, …»); ver la foto también es una acción personalizada de esa lectura.

### Ranking Card / País (6.02) — `HbCountryLabel`

- «Selector de país para la Ranking Card: cambia conjuntamente la bandera y el código. Las opciones proceden del
  componente FLAGS.» Uso: «Dentro de la Ranking Card.» No: «Suelto: forma parte de la tarjeta.»
- Anatomía: Bandera («Procede de FLAGS.») + Código de país («Código de dos letras.»). Variante País (201).
- Medidas: bandera 11 × 8 dp, separación ≈6 dp, código Body/M 15 en mayúsculas `#4D4D4D` (oscuro `#CCCCCC`).
- Accesibilidad: «El país se anuncia dentro de la tarjeta.» (nombre del país, no el código).
- `@Composable fun HbCountryLabel(countryCode: String, modifier: Modifier = Modifier)`; con `countryCode == null` no
  se pinta nada.

### Ranking Card / Nivel (6.03) — `HbLevelLabel`

- «Nivel seleccionable: ÉLITE, AVANZADO, INTERMEDIO, NOVATO, PRINCIPIANTE. Con «Nivel completo» desactivado muestra la
  abreviatura (ELT, AVZ, INT, NOV, PRI).» Uso: «Dentro de la Ranking Card.»
- Anatomía: Abreviatura («Tres letras del nivel.») + Terminación («Resto del nombre cuando Nivel completo está
  activo.»). Variante Nivel (5), propiedad Nivel completo. Texto Label/M en mayúsculas `#4D4D4D`, sin color por nivel
  (desaparecen los badges de colores de la 3.x).
- Accesibilidad: «Usar el nombre completo en la etiqueta del lector de pantalla.»
- Nota: las abreviaturas de la 3.x en `strings.xml` son «ÉLT/AVZ/INT/NOV/PRN»; el Figma dice «ELT/AVZ/INT/NOV/PRI».
- `@Composable fun HbLevelLabel(level: HbLevel, full: Boolean = true, modifier: Modifier = Modifier)` con
  `enum class HbLevel { Elite, Advanced, Intermediate, Noob, Beginner }` (= `Level` del API).

### FLAGS (6.04) — `HbFlag`

- «Banderas de países (201). Alimentan el selector País y la Ranking Card.» Uso: «Fuente de las banderas del selector
  País.» No: «Editarlas o recolorearlas.» Anatomía: «Vectores de cada país, identificados por su código.»
- Rectangulares, 11 × 8 dp en filas y tarjeta (esquinas ≈1 dp). Accesibilidad: «Decorativas: el país se comunica con
  texto.» (`contentDescription = null`). «Componente protegido: no se edita.»
- Sustituye a los emoji de bandera de hoy (`countryFlag`). **Hecho en F1.9**: los 201 vectores de
  `Design System/ranking/Ranking Card/País.pdf` (los SVG de iOS son circulares), como `ic_flag_<iso>.xml` + el mapa
  `HbFlags.kt`, generados con `python3 -I .claude/tools/flags.py` (cada bandera, `pdf2vec.py --crop X Y W 8
  --precision 2`). Esquinas de ≈1 y filo negro al 10 % del Figma; Vaticano 9 × 8 y Nepal 7 × 8. **Fallo del Figma**:
  rotula «BH» la bandera de Bahamas y «BS» la de Bahréin (en País y en FLAGS); `flags.py` las cambia. Código sin
  bandera → no pintar bandera (≈50 códigos ISO del selector no están en FLAGS).
- `@Composable fun HbFlag(countryCode: String, modifier: Modifier = Modifier.size(11.dp, 8.dp))`.
  **API hecha en F1.9** (manda el código): `HbFlag(countryCode: String?, modifier: Modifier = Modifier)`; nulo o sin
  bandera → no pinta nada (el código lo muestra `HbCountryLabel`).

### Tu posición (6.05) — `HbYourPosition`

- «Tu posición en el ranking, fija bajo los filtros. Inicial = cabecera abierta. Fija = al hacer scroll, con borde
  inferior.» Uso: «Mostrar tu puesto mientras recorres el ranking.» No: «Para otros usuarios: usa Ranking Card.»
- Anatomía: Card («Tarjeta con tus datos y tu posición (Datos, Posición).»). Variante Estado (2): **Inicial**,
  **Fija** (igual + divisor 1 dp `#E6E6E6` a ancho completo debajo de la zona).
- **Medidas** (**medidas en el vector de la hoja y la ficha en F1.9**, mandan por A20(2)): la zona ocupa todo el ancho
  con fondo `bg/canvas`; tarjeta con 16 a los lados y 12 arriba; debajo, 4 en Inicial (zona de 82) y 12 + divisor 1 dp
  a todo el ancho en Fija (zona de 91; igual en Ranking/Flujo 05). Tarjeta de 66 (borde 1 `border/default` por dentro),
  radio `radius/sm`, `bg/surface` (claro y oscuro, #1C1C1C) y sombra Raised. Avatar 48 con anillo de marca a 9 de los
  bordes; textos a 65 (8 del avatar): título «Tu posición · #{n}» en **Label/M/Bold 13** `content/primary` (línea base
  28) y debajo bandera 11 × 8 + 4 + «{kg} kg · {hp} HP» en **Label/S 11** `content/secondary` (línea base 47). A la
  derecha «Ver» en **Label/M subrayado** `content/brand` (oscuro #FF7D7F) + 4 + chevron o48 de 16 `content/primary`,
  con el glifo a 10,7 del borde. Lo que decía antes (Label/L/Bold, Label/M/Medium, chevron «a 16 del borde», 358 ×
  ≈65) queda sustituido.
- **Textos**: «Tu posición · #16», «152,5 kg · 90,2 HP», «Ver».
- **Notas**: Desarrollo: «Igual en Android e iOS.» «Sustituye a la barra «Tu puesto» sobre el tab bar.»
  Accesibilidad: «Anunciar la posición y los datos juntos.»
- **Interacción**: «Ver» → RNK-06.2. Tocar el resto de la tarjeta: Q31.
- **API Compose propuesta**:
  ```kotlin
  @Composable
  fun HbYourPosition(
      position: Int,
      profilePicUrl: String?,
      countryCode: String?,
      valuesText: String,             // "104 kg · 76,9 HP"
      pinned: Boolean,                // Inicial / Fija
      onSeeClick: () -> Unit,
      modifier: Modifier = Modifier,
      onClick: (() -> Unit)? = null,
  )
  ```
  **API hecha en F1.9** (manda el código): `username` (iniciales sin foto, B8) y las cifras tipadas como en la Ranking
  Card (`primaryValue`/`primaryUnit`/`secondaryValue`/`secondaryUnit`) en vez de `valuesText`. Lectura: «Tu posición:
  puesto 16, España, 152,5 kilos, 90,2 HitPoints»; «Ver» aparte («Ver tu puesto en la lista»).

### Componentes propios de la pantalla (no están en el DS)

- `RankingHeroPage` (página del carrusel), `RankingCompactBar` (si no lo cubre `HbHeader` Compact),
  `RankingLevelHeader` (franja de nivel pegajosa: 358 × 40 dp con la línea por dentro, fondo `#F4F4F4`, nombre
  Label/S/SemiBold `#111111`, rango Label/S/SemiBold `#6B6B6B`; `.fig`, F15.28), `RankingEmptyLevels` (bloque discontinuo de RNK-01.4), `RankingFilterSheet` (patrón de
  hoja de opciones, RNK-04), `ExercisesSheet` (RNK-03.2), `HitCard` (tarjeta de RNK-07.1), `CheckWeightSheet`
  (RNK-07.2). Chips, FAB, Header, Sheet Header, Empty State, Skeleton, Button, Search Field, Tag y Page Indicator
  salen del DS (`ds-*.md`).

### Formato de cifras (todas las pantallas)

- Locale de la app (es: miles «.», decimales «,»). «1.412 competidores».
- Peso: `total.value` (2 decimales) sin ceros sobrantes: «220», «197,5», «152,5». Unidad «KG» o «LBS» según
  `total.unit`.
- HitPoints: **2 decimales fijos** con la coma del idioma («142,30», «90,20», «1.024,50»), como iOS y la Calculadora
  (Q32, F15.37): filas, «Tu posición», Ver Hit y «Hit publicado». El perfil y el vídeo de compartir, hasta 2 sin
  ceros sobrantes (profile.md Q16). En Ver Hit cada columna mide lo que la mayor de su etiqueta y su
  cifra con unidad; si no caben con 16 entre ellas (letra grande, «1.024,50»), las dos cifras encogen en la misma
  proporción (hasta el 40 %) y, si ni así, las etiquetas se parten por palabras en vez de cortarse (F15.37).
- Puesto: «#16» en tarjetas y Hit; número suelto en la fila.

---

## Huecos frente al API

| # | Hueco | Propuesta |
|---|---|---|
| H1 | **StreetHit** (Dominada, Muscle-up, Fondo, Streethit · Sumatorio): en el Figma (carrusel de 13, hoja, Tutorial 01 «12 rankings…»), pero el API solo tiene `powerlifting` y `crossfit`, y `sources.md` lo deja para después de la 4.0. | Carrusel de 9 páginas y hoja sin sección Streethit. Confirmar (Q1/Q14). |
| H2 | **Umbrales de nivel** («Desde 170 kg», «140–169 kg», «Desde 140 kg» del Hit…): el API devuelve el nivel (`levelWeight`/`levelHitPoints`) pero no los rangos. Existen solo en el servidor (`src/utils/helpers/getLevels.js`, por ejercicio, género y kg/HP; y oficiales por deporte). | Añadir al API (p. ej. `GET /v2/ranking/{sport}/levels?gender&order&unit` o dentro de `/summary`). Si no, copiar la tabla del Anexo A en la app (riesgo de desincronía). Faltan además: rangos en HP, en lbs (`unit=imperial`) y qué rangos mostrar con Género = Ambos (Q11). |
| H3 | **Contadores de la hoja Localización** («Global · 18.492 competidores», «España · 2.104 competidores»): no hay campo. | `GET /summary?place=world` y `?place=national` con el resto de filtros y tomar el `total` del ejercicio activo (2 llamadas más), o quitar los contadores. Nota: 18.492 ≠ 1.412 del ejercicio en el propio Figma. |
| H4 | **Buscar «competidor o círculo»**: `q` solo busca por `username`; los círculos/grupos no existen en v2 (P2). | Buscar solo competidores; cambiar el placeholder (Q3). |
| H5 | **Filtros «Círculo» y «Verificado»** (nota de RNK-04.1 y Exploración): no existen en el API. | No construir (Q8). |
| H6 | **Sello de verificación** del Hit (descripción del Flujo 07): ni dibujado ni en `HitDetail`. | Aclarar qué es; si es «Hit con pesaje» se puede derivar de `segments != null`. |
| H7 | **Nombre completo** en Ver Hit («Marcos Vidal»): v2 nunca devuelve `fullname` (P10). | Mostrar `username`. |
| H8 | **Deslizar a otros Hits del competidor** (Flujo 07) + indicador: el API lo permitiría (`GET /v2/users/{id}/hits?status=ranked` o `bests[]` del perfil), pero el plan lo deja para la 4.1. | **F13.2**: carrusel con `ownerBests` (antes: 4.0 un solo Hit, Q16). |
| H9 | **Hits antiguos**: `segments == null` → no se sabe dónde empieza el levantamiento; el segundo de v1 (`hit.performed_at`) no sale en v2 (D5). Ver Hit empezaría en 0:00, peor que la 3.x. | Que el backend devuelva `segments.liftStart = performed_at` (pesaje `null`) o un campo `liftStart` para Hits antiguos. |
| H10 | **Puesto en Ver Hit** = sin filtros (D4); el ranking de origen puede estar filtrado (p. ej. #1 entre mujeres y #16 en el Hit). | Aceptar o pasar el puesto filtrado desde la fila (Q29). |
| H11 | **`me == null`**: no dibujado qué muestra «Tu posición». | Ocultar la tarjeta (Q11). |
| H12 | **«Actual» = geolocalización** en el Figma; el API usa la **ubicación guardada** (P9), que la app guarda con v1 `PATCH /api/users/{id}/personal-info`. Mismo radio (50 km). | Guardar la ubicación al elegir «Actual» y después pedir `place=near`; tratar `RANK_NEAR_NO_LOCATION` (Q35). |
| H13 | **Nacional sin país**: pendiente en backend (lista vacía y `me: null` hoy, o 409). | Si el perfil no tiene país, deshabilitar «Nacional» o mostrar aviso (pendiente de G2). |
| H14 | **Denuncia de Hit**: el API tiene motivo de lista cerrada (`inappropriate_content`, `spam`, `offensive_language`, `other`) + `comment` ≤ 1000; el Figma no dibuja la denuncia de un Hit (sí la de perfil) y la 3.x solo manda comentario. | Reutilizar la hoja de perfil (RNK-07.1). Textos finales de los motivos: los pone la app (STATUS del API). |
| H15 | **Fila `official`** trae `hits[]` en vez de `hitId`: el Figma no dice qué Hit abre. | Abrir `hits[0]` (Q17). |
| H16 | **Fotos del hero** por ejercicio: no vienen del API y el Figma solo dibuja 4 (sumatorio Powerhit, Sentadilla, Press de banca, Peso muerto). | Exportar del Figma las 9 (pedir a diseño las que faltan). **Resuelto** (Figma 2026-11-28, RNK-HERO; F15.1). |
| H17 | **Género por fila**: el ranking no lo devuelve (solo el filtro). No hace falta para pintar, pero sí para saber qué rangos mostrar en ranking mixto. | Ver H2/Q11. |
| H18 | **Ranking sin conexión persistido** (nota de RNK-01.5): 4.1 según `sources.md`. | 4.0: solo lo que está en memoria. |
| H19 | **Límite 50/min** en todo v2: ranking + 2 `/summary` por cambio de filtro + páginas + búsqueda. | Debounce en búsqueda, no prefetch de muchas páginas, «Ver» con ventana (RNK-06). |

## Preguntas y contradicciones del Figma

1. **Page Indicator**: el DS (Navigation · Page Indicator: «El paso activo es la barra de 20 px») mueve la barra al
   paso activo; en los flujos la barra se queda siempre en el primer paso y el activo es un punto blanco (Flujo 02
   r0c0–r0c2, Flujo 01 r0c0). Propuesta: seguir el DS. Además, sin StreetHit son 9 pasos, no 13. (Así se hizo en el
   carrusel del ranking y en el de Ver Hit, F13.2.)
2. **Tu fila en la lista**: DS Ranking Card tipo «Mi» = fila negra `#111111` a ancho completo (Ficha · Ranking Card
   r2c0); Flujo 06 r1c1 = fila rosa `#FEF0EF` dentro del contenedor. ¿Cuál? ¿Y si tu fila es del podio (1–3)?
3. **Placeholder de búsqueda** «Buscar competidor o círculo» (Flujo 05 r0c2): no hay círculos en la 4.0.
   ¿«Buscar competidor»? ¿Se puede abrir la búsqueda desde el header Large?
4. **Nivel en la fila**: el DS pinta «ES · PRINCIPIANTE» en todas las filas; los flujos solo «ES», salvo una fila
   «ES INTERMEDIO» en Flujo 02 r0c1 y «ES ÉLITE» en Flujo 04 r0c5 (Masters). ¿Se muestra el nivel en el ranking
   mixto (donde no hay cabeceras)?
5. **Sin conexión** (Flujo 01 r0c3/r1c3): la nota dice que con datos guardados la lista sigue visible con snackbar;
   el dibujo es un estado vacío sin lista ni botón. Se construye la mezcla de RNK-01.5. ¿Botón «Reintentar» en el
   estado sin datos?
6. **Caso límite** (Flujo 01 r1c3): la nota dice «el único Hit arriba y los demás niveles libres debajo» y «Igual que
   01.4» (se cita a sí mismo); el dibujo pone los niveles libres arriba y el Hit abajo. Se sigue el dibujo (orden de
   niveles).
7. **Chip activo «Hombre»** dibujado gris `#E6E6E6` (Flujo 01 r0c3) en vez de negro como el resto. ¿Error o estado
   pulsado?
8. **Filtros**: la descripción dice «Orden, Género, Nivel, Edad, Lugar»; la nota de RNK-04.1 (Flujo 04 r1c0) dice
   «Edad, Lugar, Círculo, Verificado» y la Exploración los dibuja. Se construyen los 5 primeros.
9. **Puestos tras filtrar por nivel** (Flujo 04 r0c4): el dibujo muestra 8, 9, 10, 11 y la nota dice que se
   recalculan. Datos de ejemplo incoherentes también en Masters (KUBA_NOWAK repetido, r0c5) y Nacional (filas SE/PL/GB
   en un ranking de España, r0c6). Mandan las notas y el API (1..N).
10. **Filtros en estados**: tras «Mujer» (Flujo 04 r0c3) sigue «Tu posición · #16» de un usuario hombre; en «Sin
    resultados» (r0c7) los chips no están activos aunque el texto dice «Mujer · Élite · Masters».
11. **Rangos y «Tu posición» con filtros**: la hoja de Nivel (Flujo 04 r0c3) muestra rangos de hombre aunque se acaba
    de elegir Mujer. ¿Qué rangos se muestran con Ambos? ¿Qué muestra la tarjeta si `me` es `null` (ocultar)?
12. **Selección múltiple de Nivel/Edad**: ¿la hoja se cierra al tocar una opción (como dibuja 04.7/04.9) o se queda
    abierta para marcar varias? ¿Se aplica al tocar o al cerrar?
13. **Franjas en ranking mixto**: el Flujo 05 habla de «La franja Élite queda pegada arriba», pero el Flujo 01 dice que
    en ranking mixto no hay cabeceras y los marcos del 05 no las dibujan. Se entienden solo con Género = Hombre/Mujer.
14. **Nombre del ejercicio**: «Press de banca» (hero, Flujo 02 r0c1) vs «Press banca» (hoja, Flujo 03 r0c1; y la 3.x).
    → **«Press de banca» en toda la app (José, 2026-11-30, F15.37)**; en inglés «Bench press».
15. **Tu propio Hit** (Flujo 06 r0c2): muestra «Denunciar» (el API lo rechaza con `RANK_SELF_REPORT` y el OpenAPI dice
    que la app oculta la opción) y «Ver perfil» (¿a tu perfil, pestaña Perfil?). Datos incoherentes: la tarjeta dice
    «104 kg · 76,9 HP» y tu Hit «152,5 kg · 90,2 HP».
16. **Carrusel de Hits del competidor** en Ver Hit: dibujado, pero es de la 4.1. ¿Se pinta en la 4.0 sin vecinas ni
    indicador? → **Resuelta**: entra en la 4.0 (F13.2, José 2026-11-26).
17. **Sumatorio**: ¿qué Hit abre una fila de `official`? ¿Qué título lleva la barra compacta en el sumatorio
    («Powerhit»)? ¿Qué dice el visor de foto («#1 en Powerhit»)?
18. **Denuncia de Hit**: no dibujada. ¿Se reutiliza la hoja «Denunciar perfil» de Perfil · Flujo 09 con título
    «Denunciar Hit»?
19. **Comprobar peso**: la nota dice «vídeo entero, en bruto y sin recortar»; la etiqueta marca «0:02 – 0:08». ¿Empieza
    en 0:00 o en `weighInStart`? ¿Se para en `weighInEnd`? **Resuelta por diseño (2026-11-17)**: vídeo entero, de 0:00
    al final (B55).
20. **FAB** ausente en Error, Sin conexión y Sin resultados (Flujo 01 r0c3–r0c4, Flujo 04 r0c7) y presente en Vacío.
    Propuesta: siempre visible.
21. **Tab bar**: 4 pestañas con Comunidad en todos los marcos; P2 dice que Comunidad sale y la barra queda en 3. Manda
    P2 (`ds-navigation-feedback.md`).
22. **«Ver perfil» del visor** «abre su ficha (Perfil · flujo 05)»: el flujo 05 de Perfil es «Ranking global»; la
    ficha de otro es el Flujo 06.
23. **Foto sin foto**: ¿qué hace tocar el avatar de iniciales? Propuesta: no abre visor (o visor con iniciales grandes).
24. **Contador del hero con filtros**: `/summary` acepta filtros; el Figma mantiene «1.412 competidores» en todos los
    estados filtrados y en Sin resultados. ¿Contador con o sin filtros?
25. **Índice desactualizado**: `Indice/Área · Ranking` numera distinto (08 Subir un Hit… 13 «Invitado y sesión») y cita
    un flujo «Invitado y sesión» (vídeo cargando o fallido, sesión caducada) que no tiene PDF; además no hay modo
    invitado (P3). Los estados de carga/error de Ver Hit no están dibujados.
26. **Chip con varias opciones** (Nivel/Edad): ¿«Avanzado +1», «2 niveles»…?
27. **Tarjeta «Tu posición» con orden HitPoints**: ¿«76,9 HP · 104 kg» o igual?
28. **Sin dibujar**: chip de Lugar con «Actual», cargando la página siguiente, error al paginar.
29. **Nivel en Ver Hit**: ¿`levelWeight` o `levelHitPoints`? «Desde 140 kg» usa el límite inferior del nivel por kilos.
    ¿Puesto sin filtros (D4) aunque vengas de un ranking filtrado?
30. **Búsqueda**: estado sin coincidencias, cómo se cierra y si se conserva al cambiar de ejercicio: no dibujado.
31. **Tocar la tarjeta «Tu posición»** fuera de «Ver»: en Flujo 06 r0c1 el toque se dibuja sobre la tarjeta y la flecha
    «Tap en tu fila» lleva a tu Hit. ¿Abre tu Hit (`me.hitId`)?
32. **Formato de HP**: 1 decimal («76,9», «90,2») o 2 («142,30»); punto o coma («52.10 HP», «132.5 KG» en Comprobar
    peso). → **Coma y 2 decimales fijos, como iOS (José, 2026-11-30, F15.37)**.
33. **«Ordenado por niveles»** (nota de Producto de RNK-01.1): el orden es por kilos (o HP); los niveles solo agrupan
    con género. Se entiende así.
34. **¿Se conservan los filtros** al cambiar de ejercicio y entre sesiones? No dicho. Propuesta: se conservan al cambiar
    de ejercicio y se reinician al reabrir la app. El ejercicio no: se abre en la última página vista; la primera vez, Powerhit · Sumatorio (F15.43, F15.44).
35. **«Actual»**: ¿se actualiza la ubicación guardada del perfil cada vez que se elige (el Figma dice «Tu ubicación»)?
    ¿Hay que avisar de que se guarda?
36. **Textos en inglés**: el Figma solo está en español; no hay fuente para los textos nuevos en inglés.

## Código Android actual

Rutas bajo `app/src/main/java/com/hitbosss/`.

**Se reutiliza / adapta**
- `presentation/feature/ranking/RankingLocationService.kt` (`getCurrentLocation`, FusedLocation): tal cual para
  «Actual». El lanzador de permiso de `RankingScreen.kt` y el popup `loc_perm_*` con `HitPopup` se adaptan (permiso
  coarse basta).
- `RankingViewModel.onCurrentLocationGranted` → guardar ubicación con `userRepository.updateProfile` (v1 PATCH
  personal-info): se conserva la llamada; desaparece el filtrado por distancia.
- `presentation/feature/ranking/UserDetailModal.kt` → `VideoPlayer` (ExoPlayer con caché, fallback de decodificador,
  fundido al primer fotograma): moverlo a un sitio compartido y adaptarlo a «bucle desde `liftStart` hasta el final»
  (hoy `REPEAT_MODE_OFF` y `seekSeconds` = performedAt v1) y a la reproducción completa de Comprobar peso.
- `presentation/feature/hit/VideoCache.kt`: tal cual.
- **Hoy (4.0)**: Ver Hit en `presentation/feature/hit/HitDetailScreen.kt` / `HitDetailViewModel.kt` / `HitCard.kt`
  (carrusel F13.2), menú de tu Hit en `OwnHitActions*` (F15.3), enlace no disponible en
  `feature/link/LinkUnavailableScreen.kt` (F15.7), fotos del hero en `RankingCarousel.heroPhoto()` (F15.1).
- `presentation/feature/hit/HitActions.kt` → `shareVideo` (exportación con overlay y outro, Media3): se reutiliza
  alimentado desde `HitDetail` (inicio = `segments.liftStart`); `report` pasa a v2 con `reason` + `comment`.
  `HitVideoBranding.kt` y `HitVideoEffects.kt`: los usa la exportación (`profile.md` decide si cambian).
- `core/RefreshCoordinator` (`ranking`): recarga tras subir un Hit.
- `RankingOnboarding.kt` / `TutorialTracker`: mecánica de coach-marks; los pasos los define Tutorial 01 (`login.md`).
- `RankingFilters.kt`: enums `RankingOrder`, `RankingGender`, `RankingLocation`, `AgeCategory` → mapear a valores del
  API (`kg/hitpoints`, `all/male/female`, `world/national/near`, `subjunior…`); `AgeCategory.matches` sobra.
- `RankingLevel.kt` → `levelFilterOptions` (claves = `Level` del API) y strings `level_*`; `ExerciseLabels.kt`
  (nombres por ejercicio).
- `strings.xml`: `level_*`, `exercise_*`, `order_lift`, `loc_*`, `common_male/female`, `gender_both`,
  `report_sent_*` como base; cambian textos según el Figma (p. ej. «Points» → «HitPoints», «Mundial» → «Global»,
  edades «Open (24 a 39 años)» → «Open» + «Desde 24 años»).

**Se sustituye / se borra** (al migrar la pantalla)
- Todo el ranking en cliente: `RankingUiState.displayedEntries` (filtro por búsqueda, nivel, género, edad,
  nacionalidad y distancia de 10 km), `rankedBy`/`RankingSort.kt` (orden y numeración), `ageFrom`, `distanceKm`,
  `currentUserEntry`. Lo hace el servidor.
- `requiredExercises`, `notParticipating`, `NoParticipaCard` («Aún no participas»): no está en el Figma.
- `RankingScreen.kt`: `SportHeader`, `SearchRow`, `ExerciseTabs`, `LevelFilters`, `RankingRow`, `PositionBadge`,
  `LevelBadge`, `CurrentUserRow`, `RankingEmptyState` → sustituidos por hero/carrusel, chips + hojas,
  `HbRankingCard`, `HbYourPosition` y Empty State del DS.
- `RankingFilterSheets.kt` (`RankingSortSheet` y la hoja combinada `RankingFilterSheet`): una hoja por chip.
- `RankingLevel.kt` → `levelStyle` (colores Aqua/SkyBlue/LemonGreen/Brown/Red por nivel) y `countryFlag` (emoji):
  la 4.0 no tiene badges de colores y usa banderas vectoriales (`HbFlag`).
- `UserDetailModal.kt` (modal con páginas de Hits) y `presentation/feature/hit/HitVideoDialog.kt`: sustituidos por
  RNK-07.1/07.2. `HitActionsUi.kt` (`HitActionButtons`, `ReportHitDialog`/`ReportDialog` sin motivo,
  `ExportingOverlay`): las acciones pasan a la columna lateral y la denuncia a la hoja con motivo; `ExportingOverlay`
  puede seguir para la exportación.
- Datos: `HitbosssApi.getRanking` (v1 `/ranking/{sport}`, ranking completo en un mapa), `RankingRepository`,
  `RankingMapper`, `RankingDto`, `domain/model/Ranking.kt` → nuevos endpoints v2 paginados (`/v2/ranking/...`,
  `/summary`, `/v2/hits/{id}`, `/v2/hits/{id}/report`). **No borrar todavía**: `ProfileViewModel`,
  `StrengthMetricsViewModel` y las pantallas de Comunidad (`GroupRankingScreen`, `EventRankingScreen`, que salen por
  P2) aún usan `RankingEntry`/`RankingRepository`; se retiran cuando migren sus áreas.

---

## Anexo A — Umbrales de nivel (copia de `hitbosss-api/src/utils/helpers/getLevels.js`)

Regla: `valor ≤ t0` Principiante · `≤ t1` Novato · `≤ t2` Intermedio · `≤ t3` Avanzado · resto Élite. Textos del Figma:
«Hasta {t0} kg», «{t0+1}–{t1} kg», «{t1+1}–{t2} kg», «{t2+1}–{t3} kg», «Desde {t3+1} kg» (Sentadilla hombre por kilos
= 59 / 99 / 139 / 169, coincide con el Figma; mujer = 34 / 59 / 89 / 119, coincide con RNK-04.5). En HP el API usa la
columna `wilks`. Los valores son kg; en `imperial` habría que convertir (H2).

| Ejercicio | Hombre kg | Hombre HP | Mujer kg | Mujer HP |
|---|---|---|---|---|
| squat | 59, 99, 139, 169 | 55, 75, 95, 110 | 34, 59, 89, 119 | 40, 65, 90, 110 |
| benchpress | 49, 79, 109, 129 | 45, 65, 85, 100 | 24, 39, 59, 79 | 35, 55, 75, 95 |
| deadlift | 69, 119, 159, 189 | 60, 85, 105, 120 | 39, 69, 99, 129 | 45, 70, 95, 115 |
| sumoDeadlift | 79, 129, 169, 199 | 65, 90, 110, 125 | 44, 74, 104, 134 | 45, 72, 98, 118 |
| snatch | 39, 59, 79, 99 | 30, 45, 60, 71 | 24, 39, 54, 69 | 26, 40, 56, 70 |
| clean | 44, 74, 104, 129 | 35, 50, 70, 85 | 24, 44, 64, 79 | 28, 49, 64, 85 |
| cleanAndJerk | 49, 79, 109, 139 | 40, 56, 75, 92 | 29, 49, 69, 89 | 34, 54, 74, 94 |
| official powerlifting | 229, 339, 409, 489 | 139, 209, 269, 319 | 99, 169, 249, 329 | 119, 189, 259, 319 |
| official crossfit | 129, 209, 289, 359 | 109, 159, 209, 259 | 79, 139, 199, 249 | 99, 149, 199, 239 |
