# Diseño 4.0 — Pantallas especiales: plegables y tablets (adaptive)

> Fuente: `Scope-ref/Pantallas Especiales/`. Leído: `00 · Fundamentos`, `01 · Ranking`, `02 · Ver Hit`,
> `03 · Métricas`, `04 · Perfil` (text.md completo, overview y todas las teselas; zooms de los marcos Android).
> Última revisión: 2026-11-17.
>
> Medidas: en dp (1 pt del Figma = 1 dp). Las marcadas con «≈» están medidas sobre el render (±2 dp); las demás
> salen de las coordenadas del PDF. Esta spec cubre **solo la adaptación**. El contenido de cada pantalla (textos,
> componentes, estados, datos) es el de compact y está en `ranking.md`, `upload.md`, `metrics-physical.md` y
> `profile.md`; los componentes, en `ds-*.md`. Si algo de aquí choca con esas specs, ver «Preguntas».

## Resumen

El Figma documenta cómo se adaptan 4 pantallas (Ranking, Ver Hit, Métricas y Perfil) a 10 soportes: 6 de iOS
(iPhone, iPhone Duo cerrado, abierto y abierto girado, iPad vertical y horizontal) y 4 de Android (móvil compact,
plegable abierto expanded, tablet vertical medium y tablet horizontal large). Regla de fondo: **la pantalla ancha
enseña un nivel más, no otra app**. En compact todo queda igual que en móvil.

Lo que gana cada pantalla en Android a partir de medium (≥ 600 dp):

| Pantalla | Layout canónico M3 | Panel 1 | Panel 2 |
|---|---|---|---|
| Ranking | Lista-detalle | Ranking (la lista de compact) | Hit seleccionado (visor) |
| Ver Hit | Panel de apoyo | Hit (visor) | Comprobar peso (en compact es una hoja) |
| Métricas | Feed en cuadrícula | 2 columnas (medium, expanded) o 3 (large) de secciones | — |
| Perfil | Dos paneles | Identidad + estadísticas (fijo) | Pestañas + contenido |

La navegación pasa de **barra abajo** (compact) a **navigation rail a la izquierda con el FAB «Subir Hit» arriba**
(medium, expanded y large).

Estado del producto: el plan del rediseño deja «iPhone Duo e iPad» para la **4.2**. Esta spec describe el destino
completo y, al final, qué dejar preparado en la 4.0 aunque salga solo en compact (ver «Qué dejar preparado»).
Ojo: la app **ya se muestra a pantalla completa en tablets y plegables** (no bloquea orientación) y, con
`targetSdk 36`, Android 16 no deja impedirlo de forma permanente aunque no haya layout adaptativo (ver «Android 16»).

```mermaid
flowchart LR
  subgraph compact["Compact (< 600 dp)"]
    B[Barra abajo + FAB solo en Ranking] --> RL[Ranking] -->|fila| VH[Ver Hit pantalla completa, sin barra]
    VH -->|Peso| HS[Comprobar peso en hoja]
  end
  subgraph wide["Medium / Expanded / Large (≥ 600 dp)"]
    R[Rail + FAB arriba] --> RLD["Ranking | Hit"]
    RLD -->|fila| RLD
    RLD -->|Peso| HP["Hit | Comprobar peso"]
    HP -->|Cerrar / atrás| RLD
  end
```

## Inventario

Las 4 PDFs de pantalla tienen el mismo lienzo (6164 × 3820 pt) y los marcos en las mismas coordenadas. Fila
superior = iOS (banda «01 iOS · iPhone, iPhone Duo y iPad»); fila inferior = Android (banda «02 Android · móvil,
plegable y tablet»).

Marcos Android (iguales en las 4 PDFs):

| Soporte | Clase | Marco (pt) | Teselas |
|---|---|---|---|
| Móvil · 390 × 844 dp · compact | compact | x 520–910, y 2176–3020 | r2c0, r3c0 |
| Plegable abierto · 840 × 720 dp · expanded | expanded | x 1030–1870, y 2176–2896 | r2c1, r3c1 (borde derecho en r2c2/r3c2) |
| Tablet vertical · 800 × 1280 dp · medium | medium | x 1990–2790, y 2176–3456 | r2c2, r3c2, borde derecho en r2c3/r3c3; nota en r4c2 |
| Tablet horizontal · 1280 × 800 dp · large | large | x 2910–4190, y 2176–2976 | r2c3, r2c4, r3c3, r3c4 |

| Id | Pantalla · soporte | PDF | Estados dibujados |
|---|---|---|---|
| ADP-00 | Fundamentos (reglas) | 00 · Fundamentos (r0c0–r0c4) | — (solo texto) |
| ADP-00.R | Marco común Android: rail con FAB, barra, paneles | sale de los marcos de 01–04 | — |
| ADP-01.1 | Ranking · móvil compact (referencia) | 01 · Ranking | Happy path |
| ADP-01.2 | Ranking · plegable expanded | 01 · Ranking | Happy path (Hit #16 seleccionado) |
| ADP-01.3 | Ranking · tablet vertical medium | 01 · Ranking | Happy path |
| ADP-01.4 | Ranking · tablet horizontal large | 01 · Ranking | Happy path |
| ADP-02.1 | Ver Hit · móvil compact (referencia) | 02 · Ver Hit | Happy path |
| ADP-02.2 | Ver Hit + Comprobar peso · plegable expanded | 02 · Ver Hit | Happy path (Comprobar peso abierto) |
| ADP-02.3 | Ver Hit + Comprobar peso · tablet vertical medium | 02 · Ver Hit | Happy path |
| ADP-02.4 | Ver Hit + Comprobar peso · tablet horizontal large | 02 · Ver Hit | Happy path |
| ADP-03.1 | Métricas (Progreso · Físico) · móvil compact (referencia) | 03 · Métricas | Happy path |
| ADP-03.2 | Métricas · plegable expanded (2 columnas) | 03 · Métricas | Happy path |
| ADP-03.3 | Métricas · tablet vertical medium (2 columnas) | 03 · Métricas | Happy path |
| ADP-03.4 | Métricas · tablet horizontal large (3 columnas) | 03 · Métricas | Happy path |
| ADP-04.1 | Perfil (mi ficha, Resumen) · móvil compact (referencia) | 04 · Perfil | Happy path |
| ADP-04.2 | Perfil · plegable expanded | 04 · Perfil | Happy path |
| ADP-04.3 | Perfil · tablet vertical medium | 04 · Perfil | Happy path |
| ADP-04.4 | Perfil · tablet horizontal large | 04 · Perfil | Happy path |

No hay estados dibujados (cargando, vacío, error, sin conexión, invitado) en ningún soporte ancho: ver «Preguntas».
Los 24 marcos iOS (6 por pantalla) se resumen en «iOS (referencia)».

---

## ADP-00 — Fundamentos (literales)

Fuente: `00 · Fundamentos.pdf`, lienzo 3960 × 648, título [80,102] «Fundamentos · cómo se adapta HitBosss a cada
soporte». Seis tarjetas, copiadas tal cual:

**01 · Soportes y medidas** (r0c0)
- iPhone · 390 × 844 pt · compact (referencia actual)
- iPhone Duo cerrado · 466 × 678 pt · compact
- iPhone Duo abierto · 951 × 669 pt · regular (posición natural, horizontal)
- iPhone Duo abierto girado · 669 × 951 pt · regular
- iPad · 1032 × 1376 pt en vertical y 1376 × 1032 en horizontal · regular
- Android móvil · 390 × 844 dp · compact (< 600 dp)
- Android plegable abierto · 840 × 720 dp · expanded (≥ 840 dp)
- Android tablet vertical · 800 × 1280 dp · medium (600–839 dp)
- Android tablet horizontal · 1280 × 800 dp · large (≥ 1200 dp)

**02 · iOS: lo nativo primero** (r0c0)
- Se decide por size class, no por modelo ni por orientación.
- iPhone Duo cerrado y abierto en horizontal: estado, Dynamic Island, botones y tab bar van en una columna de 84 pt a
  la derecha. Nunca tab bar abajo.
- Duo abierto girado a vertical: única postura con barras horizontales.
- Duo abierto: dos paneles con el divisor en el pliegue (ArrangementView). Número par de columnas.
- iPad: la tab bar pasa a barra lateral (o pestañas arriba) con las mismas secciones y el mismo orden (TabView
  .sidebarAdaptable).
- Misma jerarquía en todos los tamaños: la pantalla ancha enseña un nivel más, no otra app.

**03 · Android: lo nativo primero** (r0c1)
- Se decide por window size class (ancho de la ventana), no por tipo de dispositivo.
- Compact: barra de navegación abajo y FAB, como hoy.
- Medium, expanded y large: navigation rail a la izquierda con el FAB «Subir Hit» arriba (NavigationSuiteScaffold).
- Layouts canónicos de Material 3: lista-detalle (Ranking), panel de apoyo (Ver Hit) y feed en cuadrícula (Métricas).
- Plegables: un panel a cada lado de la bisagra; nada importante encima.

**04 · Qué gana cada pantalla** (r0c2)
- Ranking: lista y Hit a la vez. Tocar una fila cambia el vídeo sin salir del ranking.
- Ver Hit: Comprobar peso se abre en un panel junto al vídeo en vez de en una hoja.
- Métricas: las tarjetas se reparten en dos o tres columnas.
- Perfil: identidad y estadísticas fijas a un lado; pestañas y contenido al otro.
- En compact (móvil y Duo cerrado) todo sigue igual que hoy: al abrir o cerrar el Duo, el usuario sigue en el mismo
  sitio.

**05 · Formatos no dibujados (a tener en cuenta)** (r0c3)
- iPhone y móvil Android en horizontal: alto compact, un solo panel.
- iPhone Duo en modo libro (medio plegado): cada panel en una mitad y las hojas en una sola mitad.
- Split View y dos ventanas (Duo, iPad) y multiventana en Android: la app puede quedar en compact aunque la pantalla
  sea grande.
- iPad con ventanas redimensionables, teclado y puntero.
- Plegable Android en postura mesa: vídeo arriba y controles abajo en Ver Hit.
- Plegable tipo concha: pantalla exterior pequeña.
- ChromeOS y escritorio: ventanas de más de 1600 dp.

**06 · Pendiente de validar con desarrollo** (r0c3)
- Medidas del iPhone Duo: salen de la especificación de capturas de App Store; Apple no ha publicado plantilla de
  Figma. Confirmar en Xcode 27.1.
- Los tamaños Android son representativos de cada clase, no de un modelo concreto.
- Tamaño base de iPhone: 390 × 844 (pendiente 402 × 874).
- En Ver Hit el bloque de vídeo se ha escalado para caber en cada panel; falta definir sus tamaños reales.
- Tablet Android en vertical (medium): Material recomienda un panel; aquí se proponen dos.
- Los paneles se han montado con copias sueltas de los másters: no se actualizan solos si cambia el máster.

> Consecuencia de la última línea: en estos marcos los componentes son **copias** y pueden estar desfasados o rotos
> (hay al menos dos casos: ver Preguntas P12 y P17). **Para el aspecto de cada componente manda la spec del Design
> System y la de la pantalla en compact**; de estos marcos se toma solo la distribución (paneles, anchos, qué va
> dónde, qué pasa al tocar).

### Clases de tamaño en Android (regla de la app)

| Clase | Ancho de ventana | Soporte de referencia | Navegación | Paneles (Ranking, Ver Hit, Perfil) | Columnas Métricas |
|---|---|---|---|---|---|
| compact | < 600 dp | móvil 390 × 844; plegable cerrado; multiventana estrecha | Barra abajo; FAB solo en Ranking | 1 | 1 |
| medium | 600–839 dp | tablet vertical 800 × 1280 | Rail + FAB | 2 a mitades (a validar) | 2 |
| expanded | 840–1199 dp | plegable abierto 840 × 720 | Rail + FAB | 2 a mitades | 2 |
| large | ≥ 1200 dp | tablet horizontal 1280 × 800 | Rail + FAB («valorar drawer») | 2: 400 dp + resto | 3 |
| extra-large | ≥ 1600 dp | ChromeOS / escritorio | No dibujado | No dibujado | No dibujado |

Reglas de decisión (propuesta, para que todo el equipo use la misma):
- Se mide **la ventana**, no la pantalla ni el dispositivo (multiventana, ventanas de escritorio y plegables cambian la
  clase en caliente).
- **Alto compact (< 480 dp)**, p. ej. móvil en horizontal: **un solo panel** (literal de 05). Ver P14 para la
  navegación en ese caso.
- Los anchos de panel se calculan sobre la ventana **menos el rail** (80 dp).

---

## ADP-00.R — Marco común Android (medium, expanded y large)

Sale de los 12 marcos anchos de 01–04 (son idénticos en las cuatro PDFs). Zoom de referencia:
`01 · Ranking.pdf` x 1020–1320, y 2166–2526 (rail del plegable).

### Barra de estado
- 40 dp de alto, **fondo blanco e iconos oscuros en todos los marcos anchos**, también encima de paneles negros
  (Hit) o de la cabecera oscura de Perfil: esos paneles empiezan debajo de la barra de estado (y = 40).
- Diferencia con compact: en Perfil compact la cabecera oscura sí llega bajo la barra de estado (iconos blancos). Ver
  P16.
- Cámara (punch hole) dibujada arriba, en la mitad izquierda del plegable y de las tablets: no tapa contenido
  interactivo.

### Navigation rail con «Subir Hit»
Componente nuevo: **no existe en el Design System** (no hay ficha); se define aquí. Nombre propuesto `HbNavigationRail`.

- **Posición**: columna fija a la izquierda, de y = 40 (bajo la barra de estado) hasta abajo. Ancho **80 dp**.
- **Contenedor**: mismo fondo que la superficie de la página (blanco en claro), sin borde ni divisor con el panel de
  al lado. Alrededor del FAB y de cada destino se ve un halo blanco difuso: parece un resto del estilo de vidrio de
  iOS (P18).
- **Cabecera = FAB «Subir Hit»**: `HbFab` variante Icon (icono «+», ver `ds-actions.md` · FAB), 56 × 56 dp ≈, radio ≈
  16, rojo de marca con icono blanco, con sombra. Centrado en el rail (12 dp a cada lado), con el borde superior a 16
  dp de la barra de estado.
- **Destinos** (mismo orden que la barra): «Ranking», «Comunidad», «Progreso», «Perfil». Cada uno: icono de 24 dp
  encima y etiqueta debajo (mayúsculas por estilo, mismo estilo de etiqueta que la Navigation bar de compact, ver
  `ds-navigation-feedback.md`). Alineados arriba, no centrados en el alto.
  - Primer destino: indicador a 28 dp ≈ bajo el FAB (FAB acaba en y = 112 del marco; indicador empieza en y = 140).
  - Paso entre destinos: 68 dp ≈ (centro de icono a centro de icono).
  - Seleccionado: píldora rosa claro de 64 × 32 dp ≈ (radio 16) detrás del icono; icono en rojo de marca; etiqueta en
    negro y negrita.
  - No seleccionado: sin píldora; icono y etiqueta en gris.
  - Iconos: los mismos assets que la barra de compact (ranking = barras; comunidad = grupo; progreso = gráfica; perfil
    = avatar circular).
- **Visible en**: las cuatro pestañas y **también dentro de Ver Hit / Comprobar peso** (02 · Ver Hit dibuja el rail con
  «Ranking» seleccionado). En compact, en cambio, Ver Hit oculta la barra (ADP-02.1).
- **El FAB va en el rail en todas las pestañas** (Métricas y Perfil anchos lo dibujan). En compact solo aparece en
  Ranking (ADP-01.1, ADP-03.1 y ADP-04.1 lo confirman, y es lo que hace la app hoy). Ver P2.
- Accesibilidad: el FAB necesita contentDescription «Subir Hit» (ficha FAB del DS); cada destino anuncia su etiqueta y
  su estado seleccionado; foco visible con teclado (el DS define «Focus On» para el FAB).
- Large: el Figma dice «Navigation rail (valorar drawer)» pero dibuja rail. Se hace rail (P13).

### Barra de navegación (compact)
Igual que en el resto de specs (`ds-navigation-feedback.md`): Navigation bar de Material 3 con 4 destinos y la misma
píldora de 64 × 32 en el seleccionado. En Ranking, el FAB flota 16 dp sobre la barra, a la derecha (ficha FAB del DS:
«Flota 16 px por encima de la Navigation bar, a la derecha»).

### Paneles
- Dos paneles **pegados, sin separador ni hueco** (0 dp) y sin línea divisoria. El contraste lo da el color: lista
  blanca / Hit negro; Hit negro / Comprobar peso blanco; Perfil izquierdo (cabecera oscura + blanco) / derecho blanco.
- Anchos medidos (dp):

| Clase (marco) | Rail | Panel 1 | Panel 2 | Pantallas |
|---|---|---|---|---|
| medium (800) | 80 | 360 | 360 | Ranking, Ver Hit, Perfil |
| expanded (840) | 80 | 380 | 380 | Ranking, Ver Hit, Perfil |
| large (1280) | 80 | 400 | 800 | Ranking (lista 400), Perfil (identidad 400) |
| large (1280) | 80 | ≈ 810 | ≈ 390 | Ver Hit (Hit ≈ 810, Comprobar peso ≈ 390) — ver P5 |

  Regla: en medium y expanded, **mitades del ancho que deja el rail**; en large, **el panel «lateral» mide 400 y el
  principal se queda el resto**.
- Cada panel se desplaza por su cuenta (scroll independiente).

---

## ADP-01 — Ranking (lista-detalle)

Cabecera del lienzo (r0c0): «PANTALLA 01 · Ranking · Lista y detalle: en pantallas anchas el ranking se queda a un lado
y el Hit seleccionado se ve al otro, sin cambiar de pantalla. · 10 soportes».

### ADP-01.1 — Móvil · 390 × 844 dp · compact (referencia)
- **Referencia**: 01 · Ranking, r2c0 + r3c0, marco x 520–910, y 2176–3020.
- **Estructura**: la pantalla de Ranking de compact tal cual (`ranking.md`): cabecera «Ranking» + lupa; hero del
  ejercicio («Powerhit», «Sentadilla», «1.412 competidores», «Ver todos», indicador de páginas); chips «Orden»,
  «Género», «Nivel» (+ «Edad», «Lugar» con scroll horizontal); tarjeta «Tu posición · #16» con «104 kg · 76,9 HP» y
  «Ver»; lista con podio (1–3 con fondo oro/plata/bronce) y filas con chevron. FAB rojo «+» a la derecha, 16 dp sobre
  la barra. Barra abajo con «Ranking» seleccionado.
- **Notas del Figma**: Qué ocurre: «Referencia: diseño actual de móvil.»

### ADP-01.2 — Plegable abierto · 840 × 720 dp · expanded
- **Referencia**: 01 · Ranking, r2c1 + r3c1, marco x 1030–1870, y 2176–2896. Zoom usado: x 1020–1880, y 2166–2906.
- **Estructura** (izquierda a derecha):
  1. Rail (ADP-00.R), «Ranking» seleccionado. x 0–80.
  2. **Panel lista**, x 80–460 (380 dp), fondo blanco: exactamente el contenido de compact a 380 dp de ancho, con los
     mismos márgenes de 16 dp (título «Ranking» y lupa; hero a todo el ancho del panel; chips con scroll horizontal,
     cortados en el borde del panel; «Tu posición»; lista). Sin FAB flotante (el FAB está en el rail).
  3. **Panel detalle**, x 460–840 (380 dp), fondo negro (≈ #111), desde y = 40 hasta abajo: el visor del Hit
     seleccionado (mismo bloque que Ver Hit, `upload.md`):
     - Cabecera: flecha atrás «←», avatar, «Marcos Vidal» + «4 Hits subidos», botón contorneado «Ver perfil».
     - Tarjeta del Hit centrada con las vecinas asomando a ambos lados (carrusel horizontal): etiqueta «Powerhit»,
       «Sentadilla», «#16», botón play rojo, acciones verticales «Peso», «Compartir», «Denunciar», barra de progreso
       roja, ficha «Peso levantado 152,5 KG» / «HitPoints 90,2 HP», pie «Avanzado» / «Desde 140 kg».
     - Indicador de páginas debajo.
     - Tarjeta ≈ 267 dp de ancho (vídeo 9:16). Ver «Tamaño del bloque del Hit».
- **Qué se ve al entrar**: el detalle muestra el Hit de «Tu posición» (#16, Marcos Vidal) aunque la lista está arriba
  del todo y la fila #16 no se ve. No hay fila marcada como seleccionada. Ver P6.
- **Interacción**:
  - Tocar una fila → el panel detalle cambia a ese Hit **sin salir del ranking** (la lista no se mueve ni se tapa).
    El vídeo nuevo aparece en pausa con el botón play (así se dibuja; no se pide autoplay).
  - «Peso» en el detalle → pasa a «Hit | Comprobar peso» (ADP-02.2): la lista se oculta.
  - «←» en el detalle cuando la lista está visible: no definido (P7).
  - Deslizar el carrusel del detalle: no definido si mueve la selección de la lista (P8).
  - «Ver perfil», «Ver todos», lupa, chips (hojas de filtros), «Tu posición · Ver»: no dibujados en ancho (P9).
- **Notas del Figma**: Qué ocurre: «Lista a un lado y el Hit seleccionado al otro: al tocar una fila cambia el vídeo sin
  salir del ranking.» Desarrollo: «Ancho expanded (≥ 840 dp). NavigationSuiteScaffold con navigation rail.
  ListDetailPaneScaffold: un panel a cada lado de la bisagra (HingeInfo).»
- **Bisagra**: en un plegable de 840 dp la bisagra física está en x = 420; el dibujo pone la división en x = 460 (80 de
  rail + 380). Ver «Plegables» y P4.

### ADP-01.3 — Tablet vertical · 800 × 1280 dp · medium
- **Referencia**: 01 · Ranking, r2c2 + r3c2 (+ r2c3/r3c3 borde), marco x 1990–2790, y 2176–3456; nota en r4c2.
- **Estructura**: rail (0–80) | lista blanca 80–440 (**360 dp**) | detalle negro 440–800 (**360 dp**). Lista igual que
  en expanded; con el alto se ven más filas (hasta la 13). En el detalle, el bloque del Hit (cabecera + tarjeta +
  indicador) **centrado en vertical**; tarjeta ≈ 284 dp.
- **Interacción**: igual que ADP-01.2.
- **Notas del Figma**: Qué ocurre: igual que 01.2. Desarrollo: «Ancho medium (600–839 dp). Navigation rail. Material
  recomienda un solo panel; aquí dos a mitades porque el contenido cabe. A validar con desarrollo.»
- **Riesgo**: el panel lista a 360 dp es más estrecho que el móvil de referencia (390). Todo el contenido de Ranking
  tiene que caber a 360 sin cortar textos (es además el ancho de muchos móviles compact). Ver P3.

### ADP-01.4 — Tablet horizontal · 1280 × 800 dp · large
- **Referencia**: 01 · Ranking, r2c3 + r2c4 + r3c3 + r3c4, marco x 2910–4190, y 2176–2976. Zoom: x 2900–4200,
  y 2166–2986.
- **Estructura**: rail (0–80) | lista blanca 80–480 (**400 dp**) | detalle negro 480–1280 (**800 dp**). En el detalle el
  bloque del Hit va centrado en horizontal (tarjeta ≈ 300 dp, cabecera alineada con la tarjeta, ≈ 350 dp) y ocupa el
  alto; el resto del panel queda negro.
- **Notas del Figma**: Qué ocurre: igual que 01.2. Desarrollo: «Ancho large (≥ 1200 dp). Navigation rail (valorar
  drawer). ListDetailPaneScaffold / SupportingPaneScaffold.»

### Tamaño del bloque del Hit (Ranking y Ver Hit)
Literal pendiente: «En Ver Hit el bloque de vídeo se ha escalado para caber en cada panel; falta definir sus tamaños
reales.» Medido:

| Soporte | Panel | Tarjeta (ancho) | Qué la limita |
|---|---|---|---|
| móvil compact | 390 × 804 | ≈ 306 | ancho (≈ 42 dp de vecinas + hueco a cada lado) |
| tablet medium | 360 × 1240 | ≈ 284 | ancho |
| plegable expanded | 380 × 680 | ≈ 267 | alto |
| tablet large | 800 × 760 | ≈ 300 | alto |

Propuesta (a validar con diseño): ancho de tarjeta = el menor entre (ancho del panel − 2 × (asomo de vecina + hueco))
y el que hace que cabecera + vídeo 9:16 + ficha + indicador quepan en el alto del panel; nunca mayor que en móvil. El
bloque se centra en horizontal y en vertical dentro del panel.

---

## ADP-02 — Ver Hit (panel de apoyo)

Cabecera del lienzo (r0c0): «PANTALLA 02 · Ver Hit · El vídeo manda. En pantallas anchas, Comprobar peso deja de ser una
hoja y se abre en un panel junto al vídeo. · 10 soportes».

### ADP-02.1 — Móvil · 390 × 844 dp · compact (referencia)
- **Referencia**: 02 · Ver Hit, r2c0 + r3c0, marco x 520–910, y 2176–3020.
- **Estructura**: pantalla completa, **sin barra de navegación**. Fondo **blanco**: cabecera «←», avatar, «Marcos
  Vidal», «4 Hits subidos», «Ver perfil» (contorneado oscuro); tarjeta del Hit con vecinas asomando; ficha de
  estadísticas **clara** («Peso levantado», «HitPoints», «Avanzado», «Desde 140 kg»); indicador de páginas.
  «Peso» abre Comprobar peso en una **hoja** (`upload.md`).
- **Notas del Figma**: «Referencia: diseño actual de móvil.»
- Ojo: el iPhone (r0c0) y todos los paneles Android anchos pintan Ver Hit **oscuro**; este marco Android compact es
  claro. Ver P1.

### ADP-02.2 — Plegable abierto · 840 × 720 dp · expanded
- **Referencia**: 02 · Ver Hit, r2c1 + r3c1 (+ r2c2/r3c2 borde), marco x 1030–1870, y 2176–2896. Zoom del panel:
  x 1480–1880, y 2166–2906.
- **Estructura**: rail («Ranking» seleccionado) | **Hit** 80–460 (380 dp, negro; mismo bloque que ADP-01.2) |
  **Comprobar peso** 460–840 (380 dp, blanco). La lista del ranking ya no se ve.
- **Panel Comprobar peso** (de arriba abajo; márgenes laterales 16 dp):
  - Cabecera (≈ 22 dp bajo la barra de estado): título «Comprobar peso» (mayúsculas por estilo, negrita) a la
    izquierda y botón de texto subrayado «Cerrar» a la derecha. Es la cabecera de hoja de Android del DS («Sheet
    Header: asa, título y «Cerrar»») **sin el asa**.
  - Clip del principio del vídeo: 216 × 384 dp ≈ (9:16), centrado, esquinas ≈ 12 dp, icono play de contorno en el
    centro y el rango «0:02 – 0:08» abajo a la izquierda (blanco). Forma: `{inicio} – {fin}`.
  - Tres filas con divisor, ≈ 39 dp de paso: «Peso discos» → «132,5 KG»; «Peso barra» → «20 KG»; «Peso total» →
    «152,5 KG» (valor en **rojo**). Etiqueta en gris a la izquierda; número grande condensado + unidad pequeña a la
    derecha.
  - Nota: «Primeros segundos del mismo vídeo: los discos en la barra antes del levantamiento. Así cualquiera puede
    comprobar el peso.»
  - Contenido alineado arriba; el resto del panel queda en blanco.
- **Interacción**:
  - Se llega tocando «Peso» en el Hit (en el ranking o en Ver Hit).
  - «Cerrar» o atrás → vuelve a lo anterior (en Ranking: «lista | Hit»).
  - El Hit sigue vivo a la izquierda: «se ven los dos a la vez» (se puede reproducir el Hit con el panel abierto).
  - Cambiar de Hit en el carrusel con el panel abierto: no definido (P8).
- **Notas del Figma**: Qué ocurre: «Al tocar «Peso», Comprobar peso se abre en un panel junto al vídeo (no en una
  hoja): se ven los dos a la vez.» Desarrollo: «Ancho expanded (≥ 840 dp). NavigationSuiteScaffold con navigation
  rail. ListDetailPaneScaffold: un panel a cada lado de la bisagra (HingeInfo).»

### ADP-02.3 — Tablet vertical · 800 × 1280 dp · medium
- **Referencia**: 02 · Ver Hit, r2c2 + r3c2, marco x 1990–2790, y 2176–3456; nota en r4c2.
- **Estructura**: rail | Hit 80–440 (360 dp, negro, bloque centrado en vertical, tarjeta ≈ 282) | Comprobar peso
  440–800 (360 dp, blanco, contenido arriba, mismas medidas que en 02.2).
- **Notas del Figma**: Qué ocurre: igual que 02.2. Desarrollo: «Ancho medium (600–839 dp). Navigation rail. Material
  recomienda un solo panel; aquí dos a mitades porque el contenido cabe. A validar con desarrollo.»

### ADP-02.4 — Tablet horizontal · 1280 × 800 dp · large
- **Referencia**: 02 · Ver Hit, r2c3 + r2c4 + r3c3 + r3c4, marco x 2910–4190, y 2176–2976. Zoom: x 2900–4200,
  y 2166–2986.
- **Estructura**: rail | Hit 80–≈890 (≈ 810 dp, bloque centrado, tarjeta ≈ 300) | Comprobar peso ≈890–1280 (≈ 390 dp;
  clip 216 × 384 igual que en los otros soportes). Ver P5 sobre 810/390 frente a 800/400.
- **Notas del Figma**: Qué ocurre: igual que 02.2. Desarrollo: «Ancho large (≥ 1200 dp). Navigation rail (valorar
  drawer). ListDetailPaneScaffold / SupportingPaneScaffold.»

### Ver Hit fuera del Ranking
El Figma solo dibuja Ver Hit dentro de la pestaña Ranking. Ver Hit también se abre desde Perfil (pestaña Hits), perfil
de otro competidor, grupos/eventos y deeplink: cómo se ve en ancho **antes** de tocar «Peso» no está dibujado. Propuesta:
bloque del Hit centrado a todo el ancho (como el panel detalle de large) con el rail visible; al tocar «Peso», se parte
en «Hit | Comprobar peso» con los anchos de la tabla de paneles. Ver P10.

---

## ADP-03 — Métricas (cuadrícula de secciones)

Cabecera del lienzo (r0c0): «PANTALLA 03 · Métricas · Las tarjetas se reparten en dos o tres columnas según el ancho, en
vez de una columna estirada. · 10 soportes». Todos los marcos dibujan **Progreso · Físico**. Fuerza no está dibujada
(P11).

### ADP-03.1 — Móvil · 390 × 844 dp · compact (referencia)
- **Referencia**: 03 · Métricas, r2c0 + r3c0, marco x 520–910, y 2176–3020.
- **Estructura**: cabecera «Progreso» + segmentado «Físico | Fuerza» a todo el ancho (358 dp); fondo de contenido
  **gris claro**; secciones en una columna, cada una con su título (con línea a la derecha) y su carrusel horizontal
  de tarjetas con indicador de páginas: «Estado físico» (Medidas corporales, 2 páginas), «Objetivos» (Objetivo de peso,
  3 páginas), «Estadísticas», «Evolución visual». Barra abajo con «Progreso» seleccionado; **sin FAB**.
- **Notas del Figma**: «Referencia: diseño actual de móvil.»

### ADP-03.2 — Plegable abierto · 840 × 720 dp · expanded
- **Referencia**: 03 · Métricas, r2c1 + r3c1, marco x 1030–1870, y 2176–2896. Zoom: x 1020–1880, y 2166–2906.
- **Estructura**:
  - Rail con «Progreso» seleccionado.
  - Cabecera a 16 dp del rail: «Progreso»; debajo el segmentado «Físico | Fuerza» **con el ancho de móvil** (≈ 357 dp),
    alineado a la izquierda, sin estirarse.
  - Fondo de la página **blanco** (en compact es gris: P15).
  - **2 columnas** de 350 dp: margen 20 dp a cada lado y 20 dp entre columnas (80 + 20 + 350 + 20 + 350 + 20 = 840).
    - Columna 1: «Estado físico» → «Objetivos».
    - Columna 2: «Estadísticas» → «Evolución visual».
  - Cada sección conserva su título con línea y su **carrusel horizontal** (tarjeta ≈ 342 dp con la siguiente
    asomando ≈ 8 dp, recortada en el borde de la columna) y su indicador de páginas.
  - Las columnas tienen alturas distintas (no se alinean por filas).
- **Notas del Figma**: Qué ocurre: «Las tarjetas se reparten en columnas: se ve más de un bloque sin hacer scroll.»
  Desarrollo: «Ancho expanded (≥ 840 dp). NavigationSuiteScaffold con navigation rail. Contenido a cada lado de la
  bisagra (HingeInfo). Cuadrícula adaptable (LazyVGrid / LazyVerticalGrid) con número par de columnas en el Duo.»

### ADP-03.3 — Tablet vertical · 800 × 1280 dp · medium
- **Referencia**: 03 · Métricas, r2c2 + r3c2 (+ r2c3/r3c3 borde), marco x 1990–2790, y 2176–3456; nota en r4c2.
- **Estructura**: igual que 03.2 con **2 columnas de 330 dp** (80 + 20 + 330 + 20 + 330 + 20 = 800). Por el alto se ve
  todo: columna 1 acaba en «Historial de objetivos»; columna 2 llega a la foto de «Fotos de progreso».
- **Notas del Figma**: Desarrollo: «Ancho medium (600–839 dp). Navigation rail. Dos columnas porque el contenido cabe; a
  validar con desarrollo. Cuadrícula adaptable (LazyVGrid / LazyVerticalGrid) con número par de columnas en el Duo.»

### ADP-03.4 — Tablet horizontal · 1280 × 800 dp · large
- **Referencia**: 03 · Métricas, r2c3 + r2c4 + r3c3 + r3c4, marco x 2910–4190, y 2176–2976. Zoom: x 2900–4200,
  y 2166–2986.
- **Estructura**: **3 columnas de ≈ 373 dp** (80 + 20 + 3 × 373 + 2 × 20 + 20 = 1280):
  - Columna 1: «Estado físico» → «Objetivos».
  - Columna 2: «Estadísticas».
  - Columna 3: «Evolución visual» (Fotos de progreso a todo el ancho de la columna, sin vecina asomando; dentro, el
    carrusel de fotos con su indicador y las tres mini-fichas «Peso 81,2 KG», «Grasa 17,8 %», «Músculo 38,9 KG»).
- **Notas del Figma**: Desarrollo: «Ancho large (≥ 1200 dp). Navigation rail (valorar drawer). Cuadrícula adaptable
  (LazyVGrid / LazyVerticalGrid) con número par de columnas en el Duo.»

Reparto (propuesta para Fuerza y futuras secciones, a validar en P11): las secciones mantienen el orden de compact y se
asignan a columnas de forma explícita, no automática:
- 2 columnas: la primera mitad de secciones a la izquierda, la segunda a la derecha.
- 3 columnas: [1, 2] | [3] | [4] (como Físico).

---

## ADP-04 — Perfil (dos paneles)

Cabecera del lienzo (r0c0): «PANTALLA 04 · Perfil · Identidad y estadísticas fijas a un lado; pestañas y contenido al
otro. · 10 soportes». Todos los marcos dibujan **mi ficha** con la pestaña **Resumen**.

### ADP-04.1 — Móvil · 390 × 844 dp · compact (referencia)
- **Referencia**: 04 · Perfil, r2c0 + r3c0, marco x 520–910, y 2176–3020.
- **Estructura** (`profile.md`): cabecera oscura con textura y franja roja (248 dp bajo la barra de estado, que también
  cubre): «Perfil», acciones compartir / editar / ajustes; avatar con aro rojo, «MARCOS_VIDAL», bandera + «ES ·
  HOMBRE», iconos Instagram y TikTok; tres datos en 3 columnas iguales «Peso 92,4 kg», «Altura 1,83 m», «Edad 27
  años». Pestañas «Resumen | Hits | Progreso» a todo el ancho. Resumen: «Estadísticas» con segmentado «KG | HP»,
  tarjeta «Peso total acumulado» («En 9 ejercicios», «1.269,8 KG», barra Powerhit/Crosshit/Streethit con «49 %», «26 %»,
  «25 %»), «Ejercicio estrella» («Peso muerto», «262,5 KG») y «Ranking global» («#7», «de 18.492», chevron); debajo
  «Mejores marcas». Barra abajo con «Perfil» seleccionado; **sin FAB**.
- **Notas del Figma**: «Referencia: diseño actual de móvil.»

### ADP-04.2 — Plegable abierto · 840 × 720 dp · expanded
- **Referencia**: 04 · Perfil, r2c1 + r3c1, marco x 1030–1870, y 2176–2896. Zoom: x 1020–1880, y 2166–2906.
- **Estructura**:
  - Rail con «Perfil» seleccionado.
  - **Panel izquierdo** 80–460 (380 dp), fijo:
    - Cabecera oscura a todo el ancho del panel, 248 dp, empieza bajo la barra de estado: mismo contenido que en
      compact. **Defecto del Figma**: Peso/Altura/Edad salen apelotonados («92,4 KG1,83 M27 AÑOS»): ver P12; se hace
      como en compact (3 columnas iguales).
    - Bloque «Estadísticas» (márgenes 16 dp): título con línea + segmentado «KG | HP» a la derecha; tarjeta «Peso total
      acumulado» y fila «Ejercicio estrella | Ranking global».
  - **Panel derecho** 460–840 (380 dp), con scroll:
    - Pestañas «Resumen | Hits | Progreso» **alineadas a la izquierda** (no a todo el ancho como en compact), a 20 dp
      del borde, con subrayado bajo la activa y una línea divisoria a todo el ancho del panel.
    - Pestaña Resumen = solo **«Mejores marcas»** (título con línea + tabla «Ejercicio · KG · HP · RK»; filas de grupo
      «POWERHIT», «CROSSHIT», «STREETHIT» en rojo; «—» cuando no hay marca). Márgenes 20 dp.
  - Es decir: «Estadísticas» sale de la pestaña Resumen y se queda fija a la izquierda, se elija la pestaña que se elija.
- **Notas del Figma**: Qué ocurre: «Identidad y estadísticas fijas a un lado; pestañas y contenido al otro.» Desarrollo:
  «Ancho expanded (≥ 840 dp). NavigationSuiteScaffold con navigation rail. Contenido a cada lado de la bisagra
  (HingeInfo).»

### ADP-04.3 — Tablet vertical · 800 × 1280 dp · medium
- **Referencia**: 04 · Perfil, r2c2 + r3c2 (+ r2c3/r3c3 borde), marco x 1990–2790, y 2176–3456; nota en r4c2.
- **Estructura**: izquierdo 80–440 (360 dp) | derecho 440–800 (360 dp). Igual que 04.2; la tabla a 360 dp parte
  «Peso muerto sumo» en dos líneas. Debajo de los paneles sobra alto (blanco).
- **Notas del Figma**: Desarrollo: «Ancho medium (600–839 dp). Navigation rail. Dos columnas porque el contenido cabe; a
  validar con desarrollo.»

### ADP-04.4 — Tablet horizontal · 1280 × 800 dp · large
- **Referencia**: 04 · Perfil, r2c3 + r2c4 + r3c3 + r3c4, marco x 2910–4190, y 2176–2976.
- **Estructura**: izquierdo 80–480 (400 dp) | derecho 480–1280 (800 dp; tabla a todo el ancho menos 20 + 20).
- **Notas del Figma**: Desarrollo: «Ancho large (≥ 1200 dp). Navigation rail (valorar drawer).»

No dibujado en ancho (P12): pestañas Hits y Progreso, perfil de otro competidor, adónde lleva «Ranking global».

---

## Plegables

**Plano (abierto del todo).** Se trata como una tablet de su clase (expanded en 840 × 720). El dibujo reparte los
paneles a mitades del ancho que deja el rail (380 + 380), así que la división cae 40 dp a la derecha de la bisagra
física (x = 420). Con la pantalla plana no hay hueco físico y no molesta.

**Libro (medio plegado, bisagra vertical que separa).** Literales: «un panel a cada lado de la bisagra; nada importante
encima» y, en las notas, «un panel a cada lado de la bisagra (HingeInfo)» / «Contenido a cada lado de la bisagra
(HingeInfo)». Propuesta:
- Ranking y Ver Hit: la división entre paneles se mueve a la bisagra (izquierdo = de la derecha del rail a la bisagra,
  ≈ 340 dp; derecho = de la bisagra al borde, ≈ 420 dp). Nada clicable sobre la franja de la bisagra.
- Perfil: igual (identidad a la izquierda de la bisagra).
- Métricas: el hueco entre las dos columnas se centra en la bisagra.
- Hojas modales (filtros, etc.): en una sola mitad (literal de iOS en «Formatos no dibujados»; se aplica igual).

**Mesa (bisagra horizontal medio plegada).** No dibujado. Literal: «Plegable Android en postura mesa: vídeo arriba y
controles abajo en Ver Hit.» Propuesta: en Ver Hit, mitad de arriba = vídeo (encajado, 9:16 centrado); mitad de abajo
= cabecera (avatar, nombre, «Ver perfil»), barra de progreso, acciones «Peso / Compartir / Denunciar» y ficha de
estadísticas. Nada encima de la bisagra. Resto de pantallas: sin cambio (ver P14 para la navegación).

**Abrir y cerrar (continuidad).** Literal: «al abrir o cerrar el Duo, el usuario sigue en el mismo sitio». En Android:
- Desplegar con Ver Hit abierto en compact → «lista | Hit» (o «Hit | Comprobar peso» si estaba la hoja abierta).
- Plegar con «lista | Hit» → si el usuario había **tocado** una fila, queda Ver Hit a pantalla completa con ese Hit;
  si solo veía el Hit por defecto, queda la lista.
- Se conservan pestaña, Hit seleccionado, página del carrusel, posición del vídeo (y si estaba reproduciendo), scroll
  de cada panel y pestaña de Perfil.

**Concha (pantalla exterior pequeña).** No dibujado: es compact (y puede ser de alto compact). Basta con que compact
no se rompa en ventanas pequeñas (todo con scroll, nada fijo que dependa del alto).

## Formatos no dibujados: qué hacer en Android (propuesta)

| Literal | Propuesta Android |
|---|---|
| «iPhone y móvil Android en horizontal: alto compact, un solo panel.» | Un panel siempre que el alto sea < 480 dp, aunque el ancho sea expanded. Navegación: P14. |
| «Split View y dos ventanas … y multiventana en Android: la app puede quedar en compact aunque la pantalla sea grande.» | La clase se calcula sobre la ventana y se recalcula en caliente (redimensionar = cambiar de layout sin perder estado). |
| «iPad con ventanas redimensionables, teclado y puntero.» | ChromeOS / ventanas de escritorio de Android: foco visible y navegable con teclado (rail, filas, pestañas), estado hover en filas y botones, scroll con rueda. |
| «Plegable Android en postura mesa…» | Ver «Plegables». |
| «Plegable tipo concha: pantalla exterior pequeña.» | Compact. |
| «ChromeOS y escritorio: ventanas de más de 1600 dp.» | Como large; contenido de cada panel con ancho máximo (p. ej. el panel lista no pasa de 400; Métricas no pasa de 3 columnas y se centra). A validar. |

## Pantallas no dibujadas en ancho (propuesta)

El Figma solo adapta Ranking, Ver Hit, Métricas y Perfil. Para el resto (Comunidad, grupos, eventos, ajustes, Ranking
global, editar perfil, ejercicios, etc.) se propone: rail visible y contenido de compact en una columna centrada con
ancho máximo (≈ 600 dp; **decidido: 480 dp**, B32 de `../00-decisions.md`), en vez de estirarlo. Flujos de pantalla completa (grabar y subir un Hit, editar vídeo, login,
onboarding, tutoriales): sin rail, como en compact. Hojas modales: siguen siendo hojas (`ModalBottomSheet` limita su
ancho en pantallas grandes). Ver P19.

---

## Implementación en Compose (propuesta)

### Dependencias y versiones

Proyecto hoy (`gradle/libs.versions.toml`): Compose BOM **2024.12.01**, Kotlin **2.1.0**, AGP 8.13.2, compileSdk/
targetSdk 36, minSdk 26, activity-compose 1.9.3, navigation-compose 2.8.5. No hay ninguna dependencia adaptive.

Lo que trae el BOM 2024.12.01 (comprobado en su POM): Compose ui/foundation **1.7.6**, material3 **1.3.1**,
`material3-adaptive-navigation-suite` **1.3.1** y `androidx.compose.material3.adaptive:adaptive`,
`adaptive-layout`, `adaptive-navigation` **1.0.0**.

| material3-adaptive | Estable | Requiere (POM) | ¿Vale con BOM 2024.12.01? | Qué aporta |
|---|---|---|---|---|
| 1.0.0 | sep 2024 | Compose 1.7, window 1.3.0 | Sí (es la del BOM) | `currentWindowAdaptiveInfo`, `ListDetailPaneScaffold`, `SupportingPaneScaffold`, navegadores (no suspend) |
| **1.1.0** | mar 2025 | Compose animation/ui ≥ 1.7.0, foundation ≥ 1.6.5, window 1.3.0, activity-compose ≥ 1.8.2, kotlin-stdlib 1.8.22 | **Sí, sin subir nada** | `NavigableListDetailPaneScaffold` / `NavigableSupportingPaneScaffold` con **atrás predictivo**, navegador `suspend` con `contentKey`, `PaneExpansionState` (arrastrar la división), `Modifier.preferredWidth(Dp)`, transiciones de panel configurables |
| 1.2.0 | oct 2025 | Compose **1.9.0**, window 1.4.0 | No: arrastra Compose 1.9 | `currentWindowAdaptiveInfo()` con large y extra-large, `preferredWidth` en proporción, estrategias reflow / levitate |
| 1.3.0 | ago 2026 | Compose 1.9.0, window 1.5.0, kotlin-stdlib 2.1.20 | No | márgenes y edge-to-edge en los scaffolds, `adaptive-navigation3`; depreca `currentWindowAdaptiveInfo` por `currentWindowAdaptiveInfoV2` |

`NavigationSuiteScaffold` en material3 **1.3.1** (el del BOM) **no tiene hueco para el FAB** en el rail. El hueco
(`primaryActionContent`) y `NavigationSuiteScaffoldState` (mostrar/ocultar la navegación) llegan con material3 **1.4.0**
(estable el 24-sep-2025), que exige un BOM más nuevo (p. ej. 2026.09.00: material3 1.4.0, adaptive 1.3.0, Compose
1.12.1).

Recomendación:
- **Opción A (sin tocar el BOM)**: material3-adaptive **1.1.0** con versión explícita (sobrescribe la 1.0.0 del BOM) y
  rail propio (`HbNavigationRail` sobre `NavigationRail(header = …)` de material3 1.3.1) en vez de
  `NavigationSuiteScaffold`. Compatible con Kotlin 2.1.0.
- **Opción B (si se sube el BOM para la 4.0)**: BOM con material3 ≥ 1.4.0 y adaptive ≥ 1.2.0 (o 1.3.0), y entonces sí
  `NavigationSuiteScaffold` con `primaryActionContent`. Subir el BOM afecta a toda la app; comprobar Kotlin/AGP antes.
  Decisión fuera de esta spec.

```toml
# Opción A — libs.versions.toml
[versions]
material3Adaptive = "1.1.0"

[libraries]
androidx-material3-adaptive = { group = "androidx.compose.material3.adaptive", name = "adaptive", version.ref = "material3Adaptive" }
androidx-material3-adaptive-layout = { group = "androidx.compose.material3.adaptive", name = "adaptive-layout", version.ref = "material3Adaptive" }
androidx-material3-adaptive-navigation = { group = "androidx.compose.material3.adaptive", name = "adaptive-navigation", version.ref = "material3Adaptive" }
# Solo para pruebas de plegables (simular bisagra):
androidx-window-testing = { group = "androidx.window", name = "window-testing", version = "1.3.0" }
```

WindowManager (`androidx.window:window`) llega transitivo con `adaptive` (1.3.0 en la opción A); solo hace falta
declararlo si se usa `WindowInfoTracker` a mano. Antes de fijar versiones, mirar qué resuelve Gradle:
`./gradlew :app:dependencyInsight --configuration releaseRuntimeClasspath --dependency androidx.window:window-core`
(en la caché local hay window 1.5.x; si otra dependencia ya la arrastra, se resolverá esa, que ya incluye los cortes
large/extra-large). Las APIs de lista-detalle de 1.0/1.1 piden `@OptIn(ExperimentalMaterial3AdaptiveApi::class)`.

> Los fragmentos de código son bocetos para fijar la estructura; las firmas exactas se comprueban contra la versión de
> material3-adaptive que se elija.

### Una sola fuente para la clase de ventana

Nada de decidir por `LocalConfiguration.screenWidthDp`, por tipo de dispositivo ni por orientación. Un único cálculo
arriba del todo, publicado por CompositionLocal:

```kotlin
enum class HbWidth { Compact, Medium, Expanded, Large }

@Immutable
data class HbWindowLayout(
    val width: HbWidth,
    val heightCompact: Boolean,          // alto < 480 dp
    val posture: Posture,                // material3.adaptive: isTabletop + hingeList
) {
    val useRail get() = width != HbWidth.Compact                  // P14: alto compact
    val twoPanes get() = width != HbWidth.Compact && !heightCompact
    val metricsColumns get() = when (width) { HbWidth.Compact -> 1; HbWidth.Large -> 3; else -> 2 }
}

@Composable
fun rememberHbWindowLayout(): HbWindowLayout {
    val info = currentWindowAdaptiveInfo()
    val sizePx = currentWindowSize()                 // material3.adaptive, en px
    val density = LocalDensity.current
    val w = with(density) { sizePx.width.toDp() }
    val h = with(density) { sizePx.height.toDp() }
    return remember(w, h, info.windowPosture) {
        HbWindowLayout(
            width = when { w >= 1200.dp -> HbWidth.Large; w >= 840.dp -> HbWidth.Expanded; w >= 600.dp -> HbWidth.Medium; else -> HbWidth.Compact },
            heightCompact = h < 480.dp,
            posture = info.windowPosture,
        )
    }
}
val LocalHbWindowLayout = staticCompositionLocalOf<HbWindowLayout> { error("HbWindowLayout no provisto") }
```

Los cortes se escriben a mano (600/840/1200) porque window-core 1.3.0 no trae large; si se sube a window ≥ 1.5.0 o
adaptive ≥ 1.2.0 se pueden usar sus constantes, sin cambiar la regla.

### Shell de navegación (rail / barra)

```kotlin
@Composable
fun HbAppShell(
    selected: MainTab, onSelect: (MainTab) -> Unit, onUploadHit: () -> Unit,
    showNavigation: Boolean,          // false en Ver Hit compact y flujos de pantalla completa
    content: @Composable () -> Unit,
) {
    val layout = LocalHbWindowLayout.current
    if (layout.useRail) {
        Row(Modifier.fillMaxSize()) {
            if (showNavigation) HbNavigationRail(selected, onSelect, onUploadHit)   // 80 dp, FAB en header
            Box(Modifier.weight(1f).fillMaxHeight()) { content() }
        }
    } else {
        Scaffold(bottomBar = { if (showNavigation) HbNavigationBar(selected, onSelect) }) { p ->
            Box(Modifier.padding(p)) { content() }     // el FAB lo pone Ranking (como hoy)
        }
    }
}
```

- `HbNavigationRail`: `NavigationRail(header = { HbFab(onClick = onUploadHit) }, containerColor = surface)` con ítems
  propios para la píldora de 64 × 32 y las etiquetas en mayúsculas (o un `Column` propio; el rail de M3 1.3.1 usa
  indicador de 56 × 32). Respeta `WindowInsets.safeDrawing` (barra de estado arriba; recorte de cámara a la izquierda
  en horizontal).
- Mismo enum `MainTab` para barra y rail (mismo orden, mismas etiquetas).
- Al cambiar de compact a ancho y viceversa, la pestaña seleccionada se conserva (`rememberSaveable`).

### Ranking: `ListDetailPaneScaffold` con panel extra

```kotlin
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun RankingAdaptive(vm: RankingViewModel) {
    val layout = LocalHbWindowLayout.current
    val info = currentWindowAdaptiveInfo()
    val listWidth = rememberSidePaneWidth(layout)          // mitad de (ventana - rail) o 400 en large
    val navigator = rememberListDetailPaneScaffoldNavigator<HitKey>(
        scaffoldDirective = hbPaneDirective(info, layout, listWidth),
    )
    val scope = rememberCoroutineScope()
    NavigableListDetailPaneScaffold(                       // 1.1.0: atrás predictivo incluido
        navigator = navigator,
        listPane = { AnimatedPane(Modifier.preferredWidth(listWidth)) {
            RankingListPane(onRowClick = { k -> scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, k) } })
        } },
        detailPane = { AnimatedPane {
            val key = navigator.currentDestination?.contentKey ?: vm.defaultHitKey   // P6
            HitViewerPane(key, onCheckWeight = {
                if (layout.twoPanes) scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Extra, key) }
                else vm.openCheckWeightSheet(key)                                     // compact: hoja
            })
        } },
        extraPane = { AnimatedPane { CheckWeightPane(onClose = { scope.launch { navigator.navigateBack() } }) } },
    )
}
```

- `hbPaneDirective`: `PaneScaffoldDirective(maxHorizontalPartitions = if (layout.twoPanes) 2 else 1,
  horizontalPartitionSpacerSize = 0.dp, maxVerticalPartitions = 1, verticalPartitionSpacerSize = 0.dp,
  defaultPanePreferredWidth = listWidth, excludedBounds = calculatePaneScaffoldDirective(info,
  HingePolicy.AvoidSeparating).excludedBounds)` (firma de 1.1.0; comprobar al implementar). Motivos: el directive por
  defecto pone 1 panel en medium (el Figma quiere 2), 2 paneles en móvil horizontal (el Figma quiere 1) y 24 dp de
  hueco entre paneles (el Figma quiere 0).
- Con 2 particiones el scaffold enseña lista + detalle aunque el destino sea la lista: el detalle pinta el Hit por
  defecto **sin** apilar destino. Así, al plegar se vuelve a la lista si el usuario no había tocado nada (continuidad).
- «Peso» con 2 particiones → destino Extra → el scaffold enseña Detalle + Extra y oculta la lista (justo ADP-02.x).
- Detalle solo (compact): ocultar la barra (`showNavigation = false`) y el FAB, como ADP-02.1.
- Saber si hay dos paneles: `navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Expanded`
  (para decidir si se pinta «←», P7, y si se marca la fila seleccionada, P6).
- Cambiar de Hit dentro del detalle: crossfade por `key` dentro del panel, no animación de panel.

### Ver Hit fuera del Ranking: `SupportingPaneScaffold`

Main = `HitViewerPane`, Supporting = `CheckWeightPane`. Ojo: con 2 particiones el scaffold **siempre** enseña el panel
de apoyo; el Figma lo abre solo al tocar «Peso». Propuesta: directive con `maxHorizontalPartitions = if (twoPanes &&
checkWeightOpen) 2 else 1` (o un `Row` con `AnimatedVisibility` y `BackHandler`). Validar en implementación (P10).

### Componentes que se comparten entre compact y ancho

- `RankingListPane`, `HitViewerPane`, `CheckWeightContent` (lo usan la hoja de compact y el panel ancho; el panel
  añade la cabecera «Comprobar peso / Cerrar» sin asa), `ProfileIdentityPane`, `ProfileStatsBlock`, `ProfileTabsPane`,
  `MetricsSection(…)`.
- Ninguno lleva `Scaffold` propio, ni padding de barra, ni supone el ancho de pantalla: miden con sus constraints.

### Métricas

Cuatro secciones: no hace falta lista perezosa. Una columna de scroll con un `Row` de `metricsColumns` columnas
(`Modifier.weight(1f)`, `Arrangement.spacedBy(20.dp)`, `padding(horizontal = 20.dp)`), cada una un `Column` con sus
secciones en el orden de ADP-03. Las columnas tienen alturas distintas, como en el dibujo. El Figma dice «LazyVGrid /
LazyVerticalGrid», pero una rejilla alinearía por filas y el dibujo no lo hace (P11). Cabecera y segmentado con ancho
de móvil (`widthIn(max = 358.dp)`).

### Perfil

`Row`: `ProfileIdentityPane` (ancho del panel lateral; con su propio `verticalScroll` por si no cabe con letra grande)
+ `ProfileTabsPane` (`weight(1f)`). Pestañas con `ScrollableTabRow`/`PrimaryScrollableTabRow` alineadas al inicio en
ancho y `TabRow` a todo el ancho en compact. En ancho, la pestaña Resumen no pinta «Estadísticas» (ya está a la
izquierda).

### Bisagra y posturas

- `currentWindowAdaptiveInfo().windowPosture`: `isTabletop` y `hingeList` (`HingeInfo`: `bounds` en coordenadas de
  ventana, `isFlat`, `isVertical`, `isSeparating`, `isOccluding`).
- Lista-detalle y panel de apoyo: el `excludedBounds` del directive con `HingePolicy.AvoidSeparating` aparta los
  paneles de la bisagra cuando separa (libro) y no cuando el plegable está plano (dibujo 380 + 380). Con
  `HingePolicy.AlwaysAvoid` la división iría siempre a la bisagra (≈ 340 + 420): decisión en P4.
- Métricas y Perfil (no usan scaffold): si hay bisagra vertical que separa, convertir `bounds` a coordenadas locales
  (`onGloballyPositioned`) y poner la división ahí.
- Ver Hit en mesa: si `isTabletop`, layout vertical partido por la bisagra horizontal (ver «Plegables»).

### Estado y vídeo (continuidad)

- Selección (Hit, página del carrusel, Comprobar peso abierto, pestaña de Perfil) en ViewModel o `rememberSaveable`;
  el navegador del scaffold ya se guarda solo.
- El reproductor (ExoPlayer) fuera de la composición (ViewModel o holder del Activity) para que plegar, desplegar,
  girar o redimensionar no reinicie el vídeo. Valorar `android:configChanges` en la Activity para no recrearla en esos
  cambios (decisión de desarrollo).

### Pruebas

- Previews por clase: `@Preview(widthDp = 390, heightDp = 844)`, `(800, 1280)`, `(840, 720)`, `(1280, 800)`; o
  `@PreviewScreenSizes`.
- Tests de UI forzando tamaño (`DeviceConfigurationOverride.ForcedSize`, experimental en ui-test 1.7) y bisagra con
  `window-testing` (`TestWindowLayoutInfo` + `FoldingFeature` de prueba).
- Emuladores: plegable (Pixel Fold / 9 Pro Fold: plano, libro y mesa), Pixel Tablet en vertical y horizontal,
  emulador «Resizable» y multiventana.

---

## Android 16: la app ya se ve en grande

Hoy `MainActivity` no bloquea orientación ni redimensionado, así que la app **ya** llena la ventana en tablets,
plegables abiertos, multiventana y ChromeOS, girando con el dispositivo. Y no se puede evitar con el manifiesto: con
`targetSdk 36`, en pantallas de **sw ≥ 600 dp** Android 16 ignora `screenOrientation`, `resizableActivity`,
`minAspectRatio`, `maxAspectRatio` y `setRequestedOrientation()`. Conclusión: **la 4.0 se verá estirada en tablets y
plegables aunque solo se diseñe compact**. La única salida por manifiesto es el opt-out temporal
(`<property android:name="android.window.PROPERTY_COMPAT_ALLOW_RESTRICTED_RESIZABILITY" android:value="true"/>`, junto
con bloquear la orientación a vertical), que deja de funcionar al apuntar a API 37. Fuente: cambios de comportamiento de
Android 16 (developer.android.com).

## Qué dejar preparado en la 4.0 (aunque salga solo en compact)

Coste bajo; evita rehacer en la 4.2:
1. `HbWindowLayout` + `LocalHbWindowLayout` desde el primer día (aunque solo se use para el punto 6).
2. `HbAppShell` con un único `MainTab` y la barra detrás de un parámetro, para enchufar el rail sin tocar pantallas.
3. Pantallas partidas en paneles sin `Scaffold` propio (lista de ranking, visor del Hit, contenido de Comprobar peso,
   identidad de Perfil, bloque de estadísticas, pestañas, secciones de Métricas). Comprobar peso como **contenido**
   reutilizable dentro de la hoja, no como una hoja monolítica.
4. Estado de selección y reproductor fuera de la composición (punto «Estado y vídeo»).
5. Nada que dependa del ancho de pantalla, del modelo ni de la orientación; todo medido con constraints. Todo con
   scroll (alto compact, móvil en horizontal, concha).
6. Mientras no haya layouts anchos: en ventanas ≥ 600 dp, contenido centrado con ancho máximo (**480 dp**, B32) en vez de
   estirado (o vertical bloqueado + opt-out temporal de Android 16, que caduca con API 37). Decisión de producto (P20).
7. Si se puede, subir ya a material3-adaptive 1.1.0 (opción A): no exige tocar el BOM y deja el atrás predictivo de
   lista-detalle listo.

---

## iOS (referencia)

Solo para entender el dibujo; el detalle de iOS no aplica a Android.

| Soporte iOS | Marco (fila superior) | Qué hace |
|---|---|---|
| iPhone 390 × 844 · compact | r0c0–r1c0 | Referencia («Referencia: diseño actual de móvil.»). Ver Hit oscuro con «X» en vez de «←». |
| iPhone Duo cerrado 466 × 678 · compact | r0c1–r1c1 | «Misma pantalla que en iPhone. La tab bar y la búsqueda pasan a la columna derecha.» Desarrollo: «Compact × regular. Barras en la columna derecha de 84 pt (toolbarVerticalBehavior, automático con SDK 27.1). Márgenes seguros 82 / 34 / 84.» (Ver Hit: «El Hit ocupa la pantalla y el vídeo se ajusta al alto disponible.») |
| iPhone Duo abierto 951 × 669 · regular | r0c1–r0c2, r1c1 | Dos paneles. «Regular × regular. ArrangementView: el divisor cae en el pliegue (x 455–495). Barras en la columna derecha. En modo libro, nada interactivo sobre el pliegue.» |
| iPhone Duo abierto girado 669 × 951 · regular | r0c3, r1c3 | «Regular × regular girado: única postura del Duo con barras horizontales. NavigationSplitView a dos columnas y TabView abajo.» |
| iPad vertical 1032 × 1376 · regular | r0c3–r0c4, r1c3–r2c4 | Pestañas arriba + FAB rojo. «Regular × regular. TabView .sidebarAdaptable (pestañas arriba) + NavigationSplitView. Soportar puntero, teclado y ventanas redimensionables.» |
| iPad horizontal 1376 × 1032 · regular | r0c5–r0c6, r1c5 | Barra lateral con «HitBosss», «Ranking», «Comunidad», «Progreso», «Perfil» y FAB abajo a la izquierda. «TabView .sidebarAdaptable como barra lateral + NavigationSplitView. Si la ventana se estrecha a compact, vuelve al layout de iPhone.» |

En iOS Métricas añade «Cuadrícula adaptable (LazyVGrid / LazyVerticalGrid) con número par de columnas en el Duo» (para
que el pliegue caiga entre columnas). En iOS Comprobar peso en panel lleva botón «X» a la izquierda y título centrado;
en Android, título a la izquierda y «Cerrar» a la derecha.

## Huecos frente al API

La adaptación no pide datos nuevos; usa los mismos de `ranking.md`, `upload.md`, `profile.md` y
`metrics-physical.md`. A comprobar:
- El Hit por defecto del detalle es el de «Tu posición»: la respuesta del ranking tiene que dar el id del Hit del
  usuario (no solo su puesto y marca) para pedirlo sin otra búsqueda. Si el usuario no tiene Hit en ese ranking, ver P6.
- El detalle carga un Hit por id al tocar cualquier fila: la fila del ranking tiene que traer ese id.
- Comprobar peso necesita peso de discos, peso de barra y el rango del clip (inicio–fin) por Hit (ver `upload.md`).

## Preguntas y contradicciones del Figma

1. **Ver Hit claro u oscuro en Android compact.** ADP-02.1 (02 · Ver Hit r2c0/r3c0) es blanco con ficha clara; el
   iPhone (r0c0) y todos los paneles Android anchos (02 · Ver Hit r2c1–r3c4, 01 · Ranking r2c1–r3c4) son negros con
   ficha oscura. ¿Cuál vale para Android compact? Si compact es claro, ¿el panel ancho también debería serlo?
2. **FAB en compact solo en Ranking; en ancho, en todas las pestañas.** Métricas y Perfil compact (03/04 r3c0) no
   tienen FAB; el rail lo lleva siempre. ¿Es intencionado? (Fundamentos: «Compact: barra de navegación abajo y FAB, como
   hoy».)
3. **Dos paneles en medium.** «Material recomienda un solo panel; aquí dos a mitades … A validar con desarrollo.»
   Propuesta: dos paneles si el panel lista no baja de 360 dp (en 600 dp de ventana quedarían 260 por panel: entonces
   uno). ¿Corte a partir de qué ancho? ¿800? ¿720 (2 × 320 + 80)?
4. **Bisagra frente a mitades.** En el plegable el dibujo parte en x = 460 (380 + 380) y la nota dice «un panel a cada
   lado de la bisagra (HingeInfo)»; la bisagra está en x = 420. Propuesta: plano = mitades (como el dibujo); libro =
   división en la bisagra. ¿O siempre en la bisagra (340 + 420)?
5. **Large en Ver Hit: 810/390 frente a 400/800.** Ranking y Perfil large usan 400 + 800; Ver Hit large mide ≈ 810 +
   390 (02 · Ver Hit r2c4: el panel blanco empieza en x ≈ 3800 pt). ¿Es 800 + 400?
6. **Hit por defecto y fila seleccionada.** Al entrar, el detalle enseña el Hit de «Tu posición» (#16); no hay fila
   marcada. ¿Siempre el de «Tu posición»? ¿Qué si el usuario no tiene Hit en ese ranking, es invitado, o el ranking
   está vacío / cargando / con error (nada dibujado en ancho)? ¿Se marca la fila del Hit visible en la lista?
7. **«←» en el detalle con la lista visible.** ¿Se oculta (Material) o limpia la selección? Propuesta: ocultarlo
   cuando la lista está al lado y mostrarlo cuando el detalle está solo.
8. **Carrusel del detalle.** Deslizar cambia de Hit: ¿se mueve la selección (y el scroll) de la lista? Con Comprobar
   peso abierto, ¿se actualiza al Hit nuevo o se cierra?
9. **Acciones no dibujadas en ancho**: «Ver perfil» (¿sustituye el detalle, abre Perfil de otro a pantalla completa con
   rail?), «Ver todos», lupa, chips de filtro (¿hoja a ancho limitado?), «Tu posición · Ver» (propuesta: carga el Hit
   propio en el detalle).
10. **Ver Hit fuera del Ranking** en ancho (desde Perfil, grupos, eventos, deeplink): no dibujado antes de tocar
    «Peso». ¿Hit a todo el ancho y el panel solo al tocar «Peso» (propuesta), o panel de apoyo siempre visible?
11. **Métricas**: la nota dice «Cuadrícula adaptable (LazyVGrid / LazyVerticalGrid)», pero el dibujo son columnas
    independientes con alturas distintas (una rejilla alinearía por filas). ¿Columnas (propuesta) o rejilla? Fuerza no
    está dibujada: ¿mismo reparto? Título y segmentado van a 16 dp del rail y las columnas a 20 dp: ¿intencionado?
12. **Perfil**: (a) en los tres marcos anchos «Peso / Altura / Edad» salen apelotonados («92,4 KG1,83 M27 AÑOS»;
    04 · Perfil r2c1, r2c2, r2c3): se asume defecto de la copia y se hacen 3 columnas iguales como en compact. (b)
    Pestañas Hits y Progreso en ancho, perfil de otro competidor y destino de «Ranking global»: no dibujados.
13. **Large: rail o drawer** («Navigation rail (valorar drawer)»). Se dibuja rail; ¿se descarta el drawer?
14. **Móvil en horizontal** (ancho ≥ 600, alto < 480): un solo panel (literal), pero ¿rail o barra? Propuesta: rail
    (la barra se come el poco alto que hay). Mismo caso en plegable en mesa.
15. **Fondo de Métricas**: gris claro en compact (03 · Métricas r2c0) y blanco en todos los anchos. ¿Cuál?
16. **Barra de estado en ancho**: siempre blanca con iconos oscuros, también sobre el panel negro del Hit y la cabecera
    oscura de Perfil; en Perfil compact la cabecera oscura sube bajo la barra de estado. ¿Se quiere así o los paneles
    oscuros también deben subir (edge-to-edge)?
17. **Separador decimal en Comprobar peso**: el render pinta «132.5» y «152.5» con punto (02 · Ver Hit r3c1–r3c4,
    también en iOS r0c2); el texto del PDF dice «132,5 KG». Se asume coma (formato es) como en el resto.
18. **Halo blanco** alrededor del FAB y de los destinos del rail (y de la barra en compact): ¿parte del diseño Android o
    resto del vidrio de iOS? Propuesta: no replicarlo.
19. **Pantallas no dibujadas** (Comunidad, grupos, eventos, ajustes, Ranking global, editar perfil, grabar/subir,
    login…) en ancho: ¿vale la propuesta (columna centrada ≈ 600 dp con rail; flujos de pantalla completa sin rail)?
20. **Versión**: el plan deja tablets y plegables para la 4.2, pero con targetSdk 36 la 4.0 ya se ve a pantalla completa
    en tablets y plegables. ¿Columna centrada con ancho máximo, opt-out temporal de Android 16, o adelantar el rail y la
    lista-detalle de Ranking?
21. **Tamaño real del bloque del Hit** («falta definir sus tamaños reales»): ¿vale la regla propuesta en «Tamaño del
    bloque del Hit»?
22. **Selección en la navegación tras Ver Hit**: en ancho, Ver Hit abierto desde Perfil o Comunidad, ¿qué destino
    queda marcado en el rail? (En el dibujo, solo existe el caso Ranking.)

## Código Android actual

- `app/src/main/java/com/hitbosss/presentation/feature/main/MainScreen.kt`: `Scaffold` con `NavigationBar` (fondo
  `Gray100`) y 4 pestañas del enum `MainTab` (Ranking, Community, Metrics, Profile); cambio de pestaña con
  `AnimatedContent` deslizando; banner de subida arriba. Sin window size class, sin rail. → Se sustituye por
  `HbAppShell` (rail/barra). El enum `MainTab` se reutiliza; la etiqueta de Metrics pasa a «Progreso» (hoy
  `tab_metrics` = «Métricas» / «Metrics»).
- FAB: hoy vive dentro de `feature/ranking/RankingScreen.kt` (y en `GroupRankingScreen` / `EventRankingScreen`), no en
  el shell: coincide con el compact del Figma. En ancho tiene que salir de la pantalla y pasar al rail.
- Ninguna pantalla usa `screenWidthDp`, `BoxWithConstraints` ni WindowManager; no hay dependencias adaptive.
- `AndroidManifest.xml`: `MainActivity` sin `screenOrientation` ni `resizeableActivity`; `targetSdk = 36`
  (`app/build.gradle.kts`).
- Ver Hit hoy (memoria del proyecto): desde ranking es una hoja inferior con arrastre y desde perfil un overlay negro a
  pantalla completa; en la 4.0 se rehace según `ranking.md` / `upload.md`, ya partido en paneles (ver «Qué dejar
  preparado»).
