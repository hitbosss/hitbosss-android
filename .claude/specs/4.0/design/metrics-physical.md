# Diseño 4.0 — Métricas · Físico

> Fuente: `Scope-ref/Metricas/Fisico` (14 PDFs) e `Scope-ref/Indice/Área · Métricas`. Leído: Flujo 01 · Actualizar
> peso, 02 · Actualizar músculo y grasa, 03 · Añadir un objetivo de peso, 04 · …de grasa, 05 · …de masa muscular,
> 06 · Eliminar un objetivo, 07 · Añadir un registro de peso, 08 · …de grasa, 09 · …de músculo, 10 · Ver más detalles
> de la evolución, 11 · Editar un registro de peso, 12 · Eliminar un registro de peso, 13 · Subir una foto, 14 ·
> Comparar una foto con otra; índice del área. Consultado de apoyo: fichas DS Page Indicator, Toast, Dialog, Sheet
> Header, Segmented Control, Empty State, Progress Bar, Stat, Alert, Tag, Button. API v1: `routes/api/metrics.js`,
> `metricsController.js`, `metricsService.js`, `errors/catalog.js`, DAO `postgres.js`. Última revisión: 2026-11-17.
> **Revisado contra el Figma del 2026-11-28 (F15.10)**: Flujos 01–14 sin cambios de texto ni de notas; el Figma sigue
> sin dibujar borrar fotos de progreso. **D9 → F15.14** (hecho): pulsación larga en una foto → reemplazar o borrar
> con Dialog Destructive, como iOS (deja B23 en lo de borrar; ver M5).

## Resumen

**Qué es.** La sub-pestaña **Físico** de la pestaña **Progreso**: estado físico (medidas, IMC, composición),
objetivos de peso/grasa/masa muscular, estadísticas de evolución con gráfica y registros, y fotos de progreso.

**Cómo se entra.** Pestaña de la barra inferior **«Progreso»** (icono de gráfica de barras con línea; rojo de marca
y cápsula rosa claro cuando está activa). En el Figma la barra tiene 4 pestañas: «Ranking», «Comunidad»,
«Progreso», «Perfil»; **manda API·P2** (Comunidad sale: 3 pestañas + Subir Hit, ver A20). La pantalla se titula
**«Progreso»** (Header grande). Debajo, Segmented Control de 2 opciones **«Físico» | «Fuerza»**; Físico es la
seleccionada en todos los marcos. Fuerza está en `metrics-strength.md`. «Métricas» es solo el nombre interno del
área en el índice («Métricas — Tu evolución: peso, composición corporal, objetivos, fuerza y fotos de progreso.
19 flujos · 81 pantallas»), no aparece en la UI salvo en los textos «Qué ocurre».

**Contenido de Físico (scroll vertical, en este orden)** — sale del texto completo del lienzo, que incluye lo que el
marco recorta:

1. Sección **«ESTADO FÍSICO»**: carrusel horizontal de 2 tarjetas («Medidas corporales», «Composición corporal»)
   + Page Indicator (2).
2. Sección **«OBJETIVOS»**: carrusel de 3 tarjetas («Objetivo de peso», «Objetivo de grasa», «Objetivo de masa
   muscular») + Page Indicator (3).
3. Sección **«ESTADÍSTICAS»**: carrusel de 3 tarjetas («Evolución de peso», «Evolución de grasa», «Evolución de
   músculo»). No se dibuja Page Indicator en esta sección.
4. Sección **«EVOLUCIÓN VISUAL»**: una tarjeta a ancho completo «Fotos de progreso».
5. Tab Bar.

**Pantallas y hojas que cuelgan de Físico**: hoja Medidas corporales, hoja Composición corporal, hoja Añadir
objetivo (×3 métricas), historial de objetivos (desplegable en la tarjeta) + diálogo de borrado, hoja Añadir
registro (×3), pantalla apilada **Evolución de {métrica}** (detalle con rangos y lista de registros) + menú ⋯ +
hoja Editar registro + diálogo de borrado, hoja Añadir foto, hoja Galería, estado Permiso.

```mermaid
flowchart TD
  TAB[Tab «Progreso»] --> FIS[MTF-01.1 Progreso · Físico]
  FIS -- lápiz Medidas --> SM[MTF-01.2 Hoja Medidas corporales]
  FIS -- lápiz Composición --> SC[MTF-02.2 Hoja Composición corporal]
  FIS -- + en tarjeta de objetivo --> SG[MTF-03.2 Hoja Añadir objetivo]
  FIS -- Historial de objetivos --> GH[MTF-06.2 Historial desplegado]
  GH -- papelera --> DG[MTF-06.3 Diálogo ¿Eliminar este objetivo?]
  FIS -- Añadir registro --> SR[MTF-07.2 Hoja Añadir registro]
  FIS -- Más detalles --> DET[MTF-10.2 Evolución de métrica]
  DET -- ⋯ --> MEN[MTF-11.2 Menú Editar/Eliminar]
  MEN -- Editar --> SE[MTF-11.3 Hoja Editar registro]
  MEN -- Eliminar --> DR[MTF-12.3 Diálogo ¿Eliminar este registro?]
  FIS -- + en Fotos --> SP[MTF-13.2 Hoja Añadir foto]
  SP -- Elegir de la galería --> GAL[MTF-13.3 Hoja Galería]
  SP -- Hacer una foto --> CAM[Cámara: no dibujada]
  SP -. sin permiso .-> PER[MTF-13.6 Necesitamos tus fotos]
  FIS -- Comparado --> CMP[MTF-14.2 Modo comparado]
```

**Numeración del índice ≠ numeración de los PDFs.** El índice (`Indice/Área · Métricas`) numera 01 Actualizar peso,
02 Actualizar músculo y grasa, 03–05 Añadir objetivo, 06–08 Añadir registro, 09 Ver más detalles, 10 Subir una foto,
11 Comparar, 12 Eliminar un objetivo, 13–19 Fuerza, 20 Invitado y estados. Los PDFs (y estos ids) usan la de las
carpetas: 06 = Eliminar un objetivo, 07–09 = Añadir registro, 10 = Más detalles, 11 = Editar registro, 12 = Eliminar
registro, 13 = Subir foto, 14 = Comparar. «Editar/Eliminar un registro de peso» no está en el índice; «20 Invitado y
estados» está en el índice pero **no hay PDF** en `Scope` (ver Preguntas). El nº de pantallas de cada flujo del
índice coincide con su PDF; el total «81 pantallas» incluye Fuerza.

### Convenciones del área (valen para todas las pantallas)

- **Marco**: 390 × 844 dp. Fondo de página `#F4F4F4`; tarjetas blancas `#FFFFFF` con borde/sombra suave
  (`#E6E6E6`). Márgenes laterales **16 dp**. Tokens exactos en `foundations.md`; los hex de aquí son los muestreados
  en los PDFs para que se identifique el token.
- **Carruseles** (Estado físico, Objetivos, Estadísticas): tarjeta de **342 dp** de ancho, separación **8 dp**,
  la siguiente asoma **24 dp** por la derecha (medidas del .fig, F15.31; las tarjetas llevan borde y sombra Raised). Scroll horizontal con *snap* por tarjeta. Las tarjetas de un
  carrusel no tienen por qué medir lo mismo de alto: Medidas corporales ≈369 dp, Composición corporal ≈240 dp; el
  Page Indicator queda pegado bajo la tarjeta visible (MTF-02.1 lo dibuja así).
- **Page Indicator** (DS): el paso activo es la **barra de 20 px** negra; el resto, puntos grises. Ojo: en
  MTF-02.x, 04.x y 05.x el Figma pinta la barra gris en la 1.ª posición y un punto negro en la activa: es un error
  del mock; manda la ficha del DS (A20).
- **Color por métrica** (línea de gráfica, barra de progreso del objetivo):

  | Métrica | Línea / barra | Relleno del área de la gráfica | Barra de objetivo |
  |---|---|---|---|
  | Peso | azul `#0E47C6` | `#E2E9F8` | azul `#0E47C6` |
  | Grasa | ocre `#805300` | `#F0EAE0` | ocre `#805300` |
  | Músculo | rojo de marca `#E00038` | `#FBE0E7` | rojo ladrillo `#AD2800` (y «Progreso» en rojo) |

  Línea de objetivo en gráficas: verde `#016533`, discontinua. Texto «Te faltan…» y deltas negativos: verde
  `#016533`. En «Reparto del peso» la **grasa es ocre y el músculo azul** (no rojo): ver Preguntas.
  **F15.42 (decisión de José)**: músculo unificado en **rojo de marca**: rellenos (barra del objetivo y reparto del
  peso) en `bg/brand` (#E00038 también en oscuro); texto («Progreso» del objetivo) y línea de la gráfica en
  `content/brand` (en oscuro #FF7D7F, rosa, por contraste AA sobre las superficies oscuras). Grasa sigue en ocre. Color de deltas y tendencias: ver Pregunta 11.
- **Números**: coma decimal; máximo 1 decimal, sin «,0» final («70», «70,1», «16», «22,1») **salvo** en la lista de
  registros del detalle, que siempre lleva 1 decimal («71,0 KG»). Unidad tras espacio y más pequeña («70 KG»,
  «17,8 %»). Signo menos de los deltas: `−` (U+2212). Rangos de fechas con `–` (U+2013) entre espacios.
- **Unidades**: el Figma solo dibuja sistema métrico (KG, CM). Imperial (LBS, IN) no está dibujado: ver Preguntas.
  La grasa se pinta **siempre en %**: ver Huecos (el API la guarda en masa).
- **Hojas** (bottom sheet modal): Sheet Header Android = asa + título (MAYÚSCULAS por estilo) + «Cerrar» (link
  subrayado a la derecha). Fondo de la pantalla oscurecido. Descripción gris, luego campos (Text Field con
  etiqueta encima en MAYÚSCULAS), luego botón Primary rojo a ancho completo. Campos en pareja van lado a lado
  (≈166 dp cada uno, separación ≈12 dp, alto 48 dp); botón 44 dp. **Teclado**: no dibujado (ver Android).
- **Toasts** (Android = snackbar inferior, fondo `#111111`, franja de 4 px a la izquierda): éxito con franja verde e
  icono ✓ blanco; error con franja rojo-naranja, icono «!» en círculo y acción «REINTENTAR».
- **Diálogos de borrado** (DS Dialog, Destructive): icono «!» en círculo rojo-naranja, título en display condensada
  MAYÚSCULAS, mensaje gris, botones «CANCELAR» (contorno) y «ELIMINAR» (relleno rojo-naranja `#D63A10`) lado a lado.
- **Textos**: van a `strings_metrics.xml` (A13). Abajo se dan tal como los escribe el Figma; las MAYÚSCULAS las pone el
  estilo (en `text.md` los títulos de sección vienen ya en mayúsculas: el string debe ir en frase normal).

## Inventario

Marcos de 390 pt de ancho; x de cada marco (F1…F6) = 520, 1030, 1540, 2050, 2560, 3070 pt; y ≈ 265–1110 pt.
Teselas: c0 = x 0–960, c1 = 880–1840, c2 = 1760–2720, c3 = 2640–3540; r0 = y 0–960, r1 = y 880–fin.

| Id | Pantalla | PDF · marco · teselas | Estados dibujados |
|---|---|---|---|
| MTF-01.1 | Progreso · Físico (Medidas corporales, IMC bajo) | 01 · F1 · r0c0, r1c0 | Happy path |
| MTF-01.2 | Hoja «Medidas corporales» (valores actuales) | 01 · F2 · r0c1, r1c1 | Happy path |
| MTF-01.3 | Hoja con el peso escrito (campo enfocado) | 01 · F3 · r0c1–c2, r1c1–c2 | Happy path |
| MTF-01.4 | Físico tras guardar (IMC saludable) | 01 · F4 · r0c2, r1c2 | Happy path |
| MTF-01.5 | Físico vacío «Empieza a registrar» | 01 · F5 · r0c2–c3, r1c3 | Vacío |
| MTF-01.6 | Error al guardar el peso (snackbar) | 01 · F6 · r0c3, r1c3 | Error |
| MTF-02.1 | Tarjeta «Composición corporal» (2.ª del carrusel) | 02 · F1 · r0c0, r1c0 | Happy path |
| MTF-02.2 | Hoja «Composición corporal» | 02 · F2 · r0c1, r1c1 | Happy path |
| MTF-02.3 | Hoja con valores escritos | 02 · F3 · r0c1–c2, r1c1–c2 | Happy path |
| MTF-02.4 | Composición actualizada | 02 · F4 · r0c2, r1c2 | Happy path |
| MTF-03.1 | Objetivos con objetivo de peso (scroll) | 03 · F1 · r0c0, r1c0 | Happy path |
| MTF-03.2 | Hoja «Añadir objetivo de peso» vacía | 03 · F2 · r0c1, r1c1 | Happy path |
| MTF-03.3 | Hoja con objetivo escrito | 03 · F3 · r0c1–c2, r1c1–c2 | Happy path |
| MTF-03.4 | Objetivo de peso activo | 03 · F4 · r0c2, r1c2 | Happy path |
| MTF-03.5 | Físico vacío «Sin objetivos» | 03 · F5 · r0c2–c3, r1c3 | Vacío |
| MTF-04.1–4 | Igual que 03.1–03.4 para grasa | 04 · F1–F4 | Happy path |
| MTF-05.1–4 | Igual que 03.1–03.4 para masa muscular | 05 · F1–F4 | Happy path |
| MTF-06.1 | Objetivos (tap en «Historial de objetivos») | 06 · F1 · r0c0, r1c0 | Happy path |
| MTF-06.2 | Historial de objetivos desplegado | 06 · F2 · r0c1, r1c1 | Happy path |
| MTF-06.3 | Diálogo «¿Eliminar este objetivo?» | 06 · F3 · r0c1–c2 | Happy path |
| MTF-06.4 | Historial sin el objetivo borrado | 06 · F4 · r0c2, r1c2 | Happy path |
| MTF-07.1 | Estadísticas · Evolución de peso (Semana) | 07 · F1 · r0c0, r1c0 | Happy path |
| MTF-07.2 | Hoja «Añadir registro de peso» | 07 · F2 · r0c1, r1c1 | Happy path |
| MTF-07.3 | Hoja con valor escrito | 07 · F3 · r0c1–c2, r1c1–c2 | Happy path |
| MTF-07.4 | Nuevo punto en la gráfica | 07 · F4 · r0c2, r1c2 | Happy path |
| MTF-08.1–4 | Igual que 07.x para grasa | 08 · F1–F4 | Happy path |
| MTF-09.1–4 | Igual que 07.x para músculo | 09 · F1–F4 | Happy path |
| MTF-10.1 | Estadísticas (tap en «Más detalles») | 10 · F1 · r0c0, r1c0 | Happy path |
| MTF-10.2 | Detalle «Evolución de peso» · Mes | 10 · F2 · r0c1, r1c1 | Happy path |
| MTF-10.3 | Detalle · 6 meses | 10 · F3 · r0c1–c2, r1c1–c2 | Happy path |
| MTF-10.4 | Detalle · Año | 10 · F4 · r0c2, r1c2 | Happy path |
| MTF-11.1 | Lista de registros (scroll) | 11 · F1 · r0c0, r1c0 | Happy path |
| MTF-11.2 | Menú ⋯ «Editar / Eliminar» | 11 · F2 · r0c1, r1c1 | Happy path |
| MTF-11.3 | Hoja «Editar registro de peso» | 11 · F3 · r0c1–c2, r1c1 | Happy path |
| MTF-11.4 | Registro actualizado + toast | 11 · F4 · r0c2, r1c2 | Happy path |
| MTF-12.1–2 | Igual que 11.1–11.2 | 12 · F1–F2 | Happy path |
| MTF-12.3 | Diálogo «¿Eliminar este registro?» | 12 · F3 · r0c1–c2 | Happy path |
| MTF-12.4 | Registro eliminado + toast | 12 · F4 · r0c2, r1c2 | Happy path |
| MTF-13.1 | Evolución visual · Individual (tap en +) | 13 · F1 · r0c0, r1c0 | Happy path |
| MTF-13.2 | Hoja «Añadir foto de progreso» | 13 · F2 · r0c1, r1c1 | Happy path |
| MTF-13.3 | Hoja «Galería» | 13 · F3 · r0c1–c2, r1c1–c2 | Happy path |
| MTF-13.4 | Nueva foto en la tarjeta | 13 · F4 · r0c2, r1c2 | Happy path |
| MTF-13.5 | Físico vacío «Tu evolución visual» | 13 · F5 · r0c2–c3, r1c3 | Vacío |
| MTF-13.6 | «Necesitamos tus fotos» | 13 · F6 · r0c3, r1c3 | Permiso |
| MTF-14.1 | Individual (tap en «Comparado») | 14 · F1 · r0c0, r1c0 | Happy path |
| MTF-14.2 | Comparado: primera y última | 14 · F2 · r0c1, r1c1 | Happy path |
| MTF-14.3 | Comparado con otra miniatura | 14 · F3 · r0c1–c2, r1c1–c2 | Happy path |

Total: **60 pantallas dibujadas**. No dibujados en este Scope: cargando, sin conexión, error al cargar, invitado
(índice «20 Invitado y estados»), vista Mes de la tarjeta de Estadísticas, vista Semana del detalle, detalle de
grasa/músculo, cámara, recorte, subida en curso, borrar foto, objetivo alcanzado, IMC sobrepeso/obesidad.

---

## MTF-01.1 — Progreso · Físico (pantalla principal)

- **Referencia**: 01 · F1 (x 520–910) · r0c0, r1c0. Es el marco base de todos los flujos (01–09, 13, 14 lo
  repiten con scroll).
- **Estructura** (de arriba abajo):
  1. Status bar.
  2. **Header grande** blanco: título «Progreso» (display condensada, ≈24 dp, MAYÚSCULAS).
  3. **Segmented Control** (Segment, 2 items) dentro del header, ancho completo menos 16+16: contenedor gris
     `#F4F4F4`, ítem seleccionado negro `#111111` con texto blanco, alto del ítem ≈32 dp. «Físico» / «Fuerza».
  4. Contenido con scroll vertical sobre fondo `#F4F4F4`. Cada sección empieza con **Section Header**: texto
     MAYÚSCULAS negro bold con una línea fina gris que llega hasta el margen derecho.
  5. Secciones en el orden del Resumen. Las tarjetas de cada sección se especifican abajo como módulos
     (M1 Medidas corporales, M2 Composición corporal, M3 Objetivo, M4 Evolución, M5 Fotos de progreso).
  6. Tab Bar (Progreso activa).
- **Scroll**: en los marcos con scroll (03.1, 06.x, 07.x, 13.x, 14.x) el header queda **fijo solo con el título
  «Progreso»** y el Segmented Control se ha ido con el contenido. Se implementa como título fijo + segmented que
  scrollea (ver Preguntas por si es un header colapsable).
- **Textos**: «Progreso» (título y pestaña), «Físico», «Fuerza», «ESTADO FÍSICO», «OBJETIVOS», «ESTADÍSTICAS»,
  «EVOLUCIÓN VISUAL».
- **Estados**:
  - *Vacío total* (MTF-01.5, usuario sin ninguna medida): debajo del segmented, todo el contenido se sustituye por
    **Empty State · Fantasma** centrado: dos tarjetas fantasma con borde discontinuo gris y barras grises, título
    «Empieza a registrar» (display condensada MAYÚSCULAS) y texto «Añade tu peso y tus medidas para ver tu evolución y
    compararte con la comunidad.» **No hay botón** (ver Preguntas: el «Qué ocurre» habla de «un único punto de
    partida, añadir medidas»).
  - *Sin objetivos* (MTF-03.5) y *sin fotos* (MTF-13.5): el Figma los dibuja también ocupando toda la pantalla bajo
    el segmented; el «Qué ocurre» dice que es **la sección** la que invita. Se especifican en M3 y M5.
  - *Error al guardar* (MTF-01.6): ver M1.
  - *Cargando / sin conexión / error al cargar*: **no dibujados**. Usar Skeleton (fantasma de las tarjetas) al
    cargar y Empty State tipo Error / Sin conexión (siempre con texto y acción «Reintentar», ficha Empty State) para
    fallo de carga sin datos previos. Con datos en memoria y fallo de recarga, mantener los datos (A22). Copy: ver
    Preguntas.
- **Interacción**: segmented cambia de vista sin navegar (Fuerza → `metrics-strength.md`). Pull-to-refresh no
  dibujado (hoy existe con RefreshCoordinator: se conserva). Carruseles con swipe horizontal.
- **Datos**: ver cada módulo. Carga inicial en paralelo: `GET /api/users/{uid}/personal-info` (sistema de unidades)
  → `GET metrics/body-composition`, `GET metrics/goals?metric=weight|fat|muscle` (×3), `GET
  metrics/progress-photos`, `GET metrics/body-composition/trend?period=week&tzOffset`, todo con `unit` del usuario.
- **Notas del Figma** (01 · F1, «Qué ocurre»): «Punto de partida: en Métricas, la tarjeta de estado físico, con el
  botón para editar las medidas.» Flujo 01: «Editar las medidas corporales desde la tarjeta de estado físico. El IMC
  se recalcula al guardar.» MTF-01.5: «Usuario nuevo en Métricas: un único punto de partida, añadir medidas.»
- **Android**: la barra se pinta con 3 pestañas + Subir Hit (API·P2). Botón atrás del sistema en esta raíz = salir
  de la app / comportamiento estándar de la barra.

### M1 · Tarjeta «Medidas corporales» (MTF-01.1, 01.4)

- **Referencia**: 01 · F1 y F4 · r0c0, r0c2; zoom 536–877 × 461–830 pt.
- **Estructura** (tarjeta blanca ≈340 × 369 dp, padding 16 dp):
  1. Fila de cabecera: título «Medidas corporales» (display condensada bold MAYÚSCULAS, ≈16 dp) + a la derecha
     **botón icono circular** (≈32 dp, borde gris, icono lápiz negro).
  2. Dos **Stat** lado a lado (caja con borde `#E6E6E6`, radio ≈12): etiqueta «Altura» / «Peso» (MAYÚSCULAS
     pequeñas grises) y valor grande condensado + unidad pequeña («178 CM», «51 KG»).
  3. Caja **IMC** (borde `#E6E6E6`): fila «IMC» (etiqueta) — valor a la derecha («16», «22,1», condensada bold
     ≈22 dp). Debajo, **marcador** (anillo gris ≈10 dp) encima de la barra; barra de **4 segmentos de igual ancho**
     separados ≈4 dp y redondeados: azul `#0E47C6` (16–18,5), verde `#016533` (18,5–25), ocre `#805300` (25–30),
     rojo ladrillo `#AD2800` (30–35). Bajo la barra, etiquetas «16», «18,5», «25», «30», «35» en los bordes de los
     segmentos (equiespaciadas, no proporcionales al valor).
  4. **Alert** de estado del IMC a ancho completo, radio ≈12:
     - IMC < 18,5 → tipo Info: fondo azul muy claro `#EEF4FE`, icono «i» negro en círculo, título «IMC bajo»,
       mensaje «Tu IMC está por debajo de 18,5. Consúltalo con un especialista y revisa tu alimentación.»
     - 18,5 ≤ IMC < 25 → tipo Success: fondo verde claro, icono ✓ verde, título «IMC saludable», mensaje «Tu IMC
       está dentro del rango recomendado (18,5 – 24,9). ¡Sigue así!»
     - 25–30 y ≥ 30: **no dibujados** (ver Preguntas).
- **Marcador**: el Figma lo deja a la izquierda tanto con IMC 16 como con 22,1 (mock sin actualizar). Regla:
  posición lineal **dentro de su segmento** (los 4 segmentos miden lo mismo), con el valor acotado a [16, 35].
  Color del anillo: gris en el Figma (ver Preguntas).
- **Textos**: «Medidas corporales», «Altura», «Peso», «IMC», «16», «18,5», «25», «30», «35», «IMC bajo», «Tu IMC
  está por debajo de 18,5. Consúltalo con un especialista y revisa tu alimentación.», «IMC saludable», «Tu IMC
  está dentro del rango recomendado (18,5 – 24,9). ¡Sigue así!». Valores `{altura} CM`, `{peso} KG`.
- **Estados**: con datos (dibujado). Sin altura o sin peso → IMC no calculable: no dibujado (hoy hay copy «No se
  puede calcular IMC»; ver Preguntas).
- **Interacción**: lápiz → hoja MTF-01.2. Al guardar, peso e IMC se actualizan en la tarjeta (MTF-01.4).
- **Datos**: `GET metrics/body-composition?unit=` → `height {value, unit cm|in}`, `weight {value, unit kg|lbs}`
  (último valor no nulo de cada columna; `*MeasuredAt` en segundos). **IMC lo calcula la app**
  (`BmiCalculator.bmi(kg, cm)`; en imperial convertir antes). No hay IMC en el API.
- **Notas del Figma**: MTF-01.4 «Peso e IMC actualizados.» **DESARROLLO**: «El IMC se recalcula al guardar el nuevo
  peso.»

### M2 · Tarjeta «Composición corporal» (MTF-02.1, 02.4)

- **Referencia**: 02 · F1 y F4 · r0c0, r0c2; zoom 536–877 × 461–701 pt.
- **Estructura** (tarjeta ≈340 × 240 dp, segunda página del carrusel Estado físico):
  1. Cabecera: «Composición corporal» + botón icono lápiz (igual que M1).
  2. Dos Stat: «Grasa corporal» `{n} %` y «Masa muscular» `{n} KG`.
  3. Caja «REPARTO DEL PESO» (etiqueta MAYÚSCULAS gris): barra de 3 segmentos redondeados separados ≈8 dp, de
     ancho **proporcional al peso total**: grasa (ocre `#805300`, = % de grasa), músculo (azul `#0E47C6`,
     = masa muscular / peso), otros (gris claro `#D3D3D3`, el resto). Medido: con 81,2 kg, 17,8 % y 38,9 kg los
     segmentos miden 17 % / 48 % / 34 %. Leyenda debajo en una fila: punto ocre «Grasa 17,8 %», punto azul «Músculo
     38,9 KG», punto gris «Otros» (sin valor).
- **Textos**: «Composición corporal», «Grasa corporal», «Masa muscular», «REPARTO DEL PESO», «Grasa {n} %»,
  «Músculo {n} KG», «Otros».
- **Estados**: con datos (dibujado). Sin grasa/músculo/peso: no dibujado. En MTF-02.4 la leyenda sigue diciendo
  «Grasa 17,8 % / Músculo 38,9 KG» con los Stat ya en 16,9 % / 39,4 KG: mock sin actualizar; la leyenda pinta los
  valores actuales.
- **Interacción**: lápiz → hoja MTF-02.2. El carrusel llega aquí con swipe (no hay flechas).
- **Datos**: `GET metrics/body-composition` → `fat`, `muscle`, `weight`. «Otros» = peso − grasa − músculo (app, ≥ 0).
  **La grasa en % no existe en el API** (ver Huecos H1): hoy % = `fat.value / weight.value × 100`.
- **Notas del Figma**: «Segunda tarjeta del carrusel de estado físico.» / «Músculo y grasa actualizados.»

### M3 · Tarjeta de objetivo + historial (MTF-03.1/03.4, 04.1/04.4, 05.1/05.4, 06.x)

- **Referencia**: 03/04/05 · F1, F4 · r0c0, r0c2; 06 · F1–F4. Zoom 536–877 × 400–700 pt.
- **Estructura** (una tarjeta por métrica en el carrusel Objetivos: peso, grasa, masa muscular):
  1. Cabecera: «Objetivo de peso» / «Objetivo de grasa» / «Objetivo de masa muscular» + botón icono circular «+».
  2. Caja gris `#F4F4F4` (radio ≈12, padding 20):
     - Valor actual grande (display condensada ≈40 dp) + «/{objetivo} {UNIDAD}» gris (≈16 dp): «70 /75 KG»,
       «18,6 /15 %», «38,9 /42 KG».
     - Fila «Progreso» (izquierda; en **músculo** va en rojo de marca, en peso/grasa en negro) — «{n}%» bold a la
       derecha.
     - Barra de progreso de 8 dp redondeada (el .fig, F15.31), pista gris claro, relleno del color de la métrica (azul / ocre / rojo
       ladrillo).
     - Línea de ayuda: icono «i» blanco en círculo verde + texto verde bold «Te faltan {diferencia} {UNIDAD} para
       alcanzar tu objetivo» («Te faltan 5 KG…», «Te faltan 3,6 % …», «Te faltan 3,1 KG …»).
  3. Fila «Historial de objetivos» con chevron ▾ a la derecha (toda la fila tocable).
  4. **Historial desplegado** (MTF-06.2): una **segunda tarjeta** blanca justo debajo, dentro de la misma página del
     carrusel, con una fila por objetivo separadas por divisor:
     - Izquierda: objetivo «75 KG» (condensada bold) y debajo la fecha gris: si está en curso, solo inicio
       «01/03/26»; si está archivado, «01/11/25 – 15/02/26» (inicio – fin, `dd/MM/yy`).
     - Derecha: **Tag** «EN CURSO» (Info: fondo `#EEF4FE`, texto azul) o «CONSEGUIDO» (Success: fondo `#E8F8EC`, texto
       verde) + **icono papelera** rojo ladrillo (botón icono).
     - Orden: más reciente arriba.
  5. Page Indicator (3) bajo la página.
- **Textos**: «Objetivo de peso», «Objetivo de grasa», «Objetivo de masa muscular», «Progreso», «{n}%», «Te faltan {x}
  {UNIDAD} para alcanzar tu objetivo», «Historial de objetivos», «En curso», «Conseguido», «{objetivo} KG».
- **Cálculos (app)**:
  - *Te faltan* = |objetivo − actual| en la unidad de la métrica.
  - *Progreso* = actual/objetivo si el objetivo es subir; objetivo/actual si es bajar; acotado 0–100 %, redondeado
    sin decimales. Con los ejemplos: 15/18,6 = 81 %, 38,9/42 = 92 %; el «95 %» de 70/75 (= 93 %) es mock (ver
    Preguntas). Subir/bajar: por el valor de partida (baseline) si se conoce; si no, peso y músculo = subir, grasa =
    bajar (lo mismo que hace el servidor con `legacyDirection`).
- **Estados**:
  - Objetivo activo (dibujado).
  - **Sin objetivos** (MTF-03.5): Empty State · Fantasma (dos tarjetas fantasma con borde discontinuo), título «Sin
    objetivos», texto «Marca un objetivo de peso, grasa o músculo y te diremos cuánto te falta cada semana.» Sin botón.
    Dibujado a pantalla completa; el «Qué ocurre» («La sección invita a crear el primero.») apunta a que va dentro de
    la sección. Ver Preguntas.
  - Una métrica sin objetivo y otras con objetivo: no dibujado (ver Preguntas).
  - Objetivo alcanzado: no dibujado (el servidor da `reached`; ver Preguntas).
  - Historial vacío / objetivo archivado no conseguido: no dibujado (ver Preguntas).
- **Interacción**:
  - «+» → hoja MTF-03.2 de esa métrica (también si ya hay uno activo: el nuevo sustituye al activo, ver Datos).
  - «Historial de objetivos» → despliega/pliega la tarjeta de historial (el chevron sigue ▾ en el Figma desplegado;
    se recomienda girarlo ▴ al abrir). El historial se carga al desplegar.
  - Papelera → diálogo MTF-06.3. Confirmar → la fila desaparece (MTF-06.4).
- **Datos**:
  - Activo: `GET metrics/goals?metric=weight|fat|muscle&unit=` → `{metric, target {value, unit}, reached, createdAt}`
    o `null`. **No trae `id` ni valor de partida ni valor actual.** El actual sale de `GET metrics/body-composition`.
  - Historial: `GET metrics/goals/history?metric=&unit=` → `[{id, target, createdAt, archivedAt, reached}]`, orden
    `createdAt DESC`. Incluye el activo (`archivedAt == null` → «En curso»; su `reached` se calcula al vuelo).
    Archivado con `reached == true` → «Conseguido».
  - Borrar: `DELETE metrics/goals/{goalId}` → 204; `MET_GOAL_NOT_FOUND` (6011, 404), `MET_GOAL_ID_INVALID` (6010).
    Para borrar el activo hace falta el `id` del historial.
- **Notas del Figma**: 03/04/05: «Punto de partida: en la sección Objetivos, el usuario toca + en el objetivo de
  {peso | grasa | masa muscular}.» / «Objetivo activo con su progreso.» / 03.5: «La sección invita a crear el
  primero.» 06: «Desde el historial de objetivos se puede borrar uno, con confirmación.» / «Punto de partida: en
  Objetivos, el usuario abre el historial de objetivos.» / «En el historial, el usuario toca eliminar en el objetivo
  que quiere borrar.» / «Diálogo de confirmación.» / «Desaparece del historial.»
- **Contradicción**: en MTF-06.2 se toca la papelera de la **1.ª fila** («75 KG · En curso») y en MTF-06.4 desaparece
  la **3.ª** («70 KG · Conseguido») y la tarjeta activa sigue igual. Ver Preguntas.

### M4 · Tarjeta de evolución (MTF-07.1/07.4, 08.x, 09.x, 10.1)

- **Referencia**: 07/08/09 · F1, F4 · r0c0, r1c0, r0c2, r1c2. Zoom 536–877 × 420–990 pt.
- **Estructura** (tarjeta ≈340 dp, una por métrica en el carrusel Estadísticas):
  1. Cabecera: «Evolución de peso» / «Evolución de grasa» / «Evolución de músculo» + a la derecha link subrayado
     «Más detalles» (Button Link, MAYÚSCULAS).
  2. Segmented Control (Segment, 2 items) a ancho completo: «Semana» | «Mes». Semana seleccionada en todo el Figma.
  3. Etiqueta del período (MAYÚSCULAS gris pequeña): «Semana del 9 al 15 de junio».
  4. **Gráfica** (alto de área ≈165 dp; ver «Gráfica» abajo): eje Y a la izquierda con 5 marcas («80», «75», «70»,
     «65», «60»), rejilla horizontal gris muy clara; eje X «L M X J V S D».
  5. Leyenda: anillo del color de la métrica + «Peso»; tres guiones verdes + «Objetivo».
  6. Dos **Stat** lado a lado con botón «i» (círculo con borde) arriba a la derecha: «Semana actual» `{n} KG`,
     «Semana pasada» `{n} KG`.
  7. Línea de tendencia: icono flecha de tendencia (↘) verde + «Has perdido 0,1 KG esta semana» (verde bold).
  8. Botón **«Añadir registro»** negro a ancho completo (Button Secondary oscuro, 44 dp).
- **Gráfica (semana)**:
  - Un punto por día con dato (lunes a domingo); los días sin dato no se pintan y la línea une los puntos que hay
    (en el Figma hay L, M, J, V; X vacío).
  - Línea 2 dp del color de la métrica; marcadores = anillo (relleno blanco, borde del color); **área** bajo la línea
    desde el primer al último punto, color claro de la métrica.
  - El último punto (o el seleccionado) lleva **halo** circular `#D4DEF5` (≈20 dp). El punto recién añadido en
    MTF-07.4 aparece como punto relleno (sin anillo) y el área no se extiende hasta él: mock; se pinta igual que el
    resto y el área llega al último punto.
  - **Línea de objetivo**: horizontal discontinua verde `#016533` a la altura del objetivo activo de esa métrica;
    sin objetivo, no se pinta (y la leyenda «Objetivo» tampoco).
  - Eje Y: en el Figma siempre 60–80 de 5 en 5 (también en grasa y músculo: mock). Regla: 5 marcas con paso
    «redondo» que contengan los datos y el objetivo.
  - **Tocar un punto**: no dibujado (ver Preguntas).
- **Textos**: «Evolución de peso», «Evolución de grasa», «Evolución de músculo», «Más detalles», «Semana», «Mes»,
  «Semana del {d1} al {d2} de {mes}», «L», «M», «X», «J», «V», «S», «D», «Peso», «Objetivo», «Semana actual»,
  «Semana pasada», «Has perdido {x} KG esta semana», «Añadir registro». (En las tarjetas de grasa/músculo el Figma
  repite «Peso» en la leyenda y valores en KG: mock; ver Preguntas.)
- **Estados**: semana con datos (dibujado). Vista **Mes**, semana sin datos, sin semana pasada, ganancia de peso o
  sin cambio: **no dibujados** (ver Preguntas).
- **Interacción**: «Semana/Mes» cambia la vista. «Más detalles» → pantalla MTF-10.2 de esa métrica. «Añadir
  registro» → hoja MTF-07.2 de esa métrica. Al guardar, nuevo punto en la gráfica (MTF-07.4). «i» → no dibujado.
- **Datos**:
  - `GET metrics/body-composition/trend?period=week&unit=&tzOffset=` → `current.{weight|fat|muscle}.points[7]`
    (`{date, value|null}`, lunes 00:00 local → domingo), `current.X.average`, `previous.X.average`,
    `current.rangeStart/rangeEnd`. Semanas **de lunes a domingo** en hora local (`tzOffset` en minutos).
  - «Semana actual» = `current.X.average`; «Semana pasada» = `previous.X.average` (media de la última lectura de
    cada día; el cliente no recalcula).
  - Tendencia = `current.average − previous.average`: negativo → «Has perdido {|Δ|} …».
  - Mes: `period=month` → `points[]` por semana `{weekStart, weekEnd, average, days[7]}`.
  - Objetivo: `target` del objetivo activo (M3).
- **Notas del Figma**: 07/08/09: «Desde Estadísticas: añadir un registro de {peso | grasa | músculo} y verlo en la
  gráfica.» / «Punto de partida: en Estadísticas, el usuario toca «Añadir registro».» / «Nuevo punto en la
  gráfica.» 10: «Punto de partida: en Estadísticas, el usuario toca «Más detalles».»

### M5 · Tarjeta «Fotos de progreso» (MTF-13.1/13.4, 14.1–14.3)

- **Referencia**: 13 · F1, F4; 14 · F1–F3 (r0c0–c2, r1c0–c2).
- **Estructura** (tarjeta a ancho completo, sin carrusel):
  1. Cabecera: «Fotos de progreso» + botón icono circular «+».
  2. Segmented Control (Segment, 2 items): «Individual» | «Comparado».
  3. **Individual**: foto ≈322 × 300 dp (recorte centrado tipo *fill*, radio ≈8) con **chip de fecha** arriba a la
     izquierda (fondo negro, texto blanco MAYÚSCULAS «28 FEB 2026»). Debajo, Page Indicator (un paso por foto; en el
     Figma 6 pasos con el 3.º activo).
  4. **Comparado** (MTF-14.2): dos fotos lado a lado ≈157 × 240 dp, cada una con su chip de fecha. Debajo, fila de
     **6 miniaturas** cuadradas ≈48 dp (en el Figma son placeholders grises); las 2 que están en comparación llevan
     borde azul `#0E47C6` de 2 dp.
  5. Tres Stat pequeños lado a lado: «Peso» `{n} KG`, «Grasa» `{n} %`, «Músculo» `{n} KG` (datos de la foto).
- **Textos**: «Fotos de progreso», «Individual», «Comparado», fecha `{d} {mes abreviado} {aaaa}` («28 feb 2026»,
  MAYÚSCULAS por estilo), «Peso», «Grasa», «Músculo».
- **Estados**:
  - **Vacío** (MTF-13.5): Empty State · Fantasma con 3 huecos de foto en vertical (borde discontinuo; el 1.º con icono
    de imagen), título «Tu evolución visual», texto «Sube tu primera foto para comparar tu cuerpo con el paso del
    tiempo. Solo la ves tú.» Sin botón. Dibujado a pantalla completa (mismo problema que «Sin objetivos»).
  - Subiendo / error de subida / límite diario: no dibujados (ver Huecos y Preguntas).
- **Interacción**:
  - «+» → hoja MTF-13.2.
  - Individual: swipe horizontal entre fotos (lo sugiere el Page Indicator).
  - Mantener pulsada una foto (Individual, las dos de Comparado o una miniatura) → menú «Reemplazar foto» · «Eliminar
    foto»: **no está en el Figma**; D9 lo mete como iOS (**F15.14**, hecho): tarjeta de «Menú · Hit» (C10) anclada a la
    foto; «Reemplazar foto» abre la misma hoja con título y texto propios y manda `PATCH
    /api/metrics/progress-photos/:photoId` (multipart: conserva fecha y composición; Toast «Foto reemplazada»);
    «Eliminar foto» → Dialog Destructive «¿Eliminar esta foto?» · «Se eliminará la foto del {fecha}. No se puede
    deshacer.» y `DELETE` (Toast «Foto eliminada»; 404 = ya borrada; fallo = Toast con «Reintentar»). Ambos olvidan la
    imagen cacheada por `progress-photo-<id>`. Textos de iOS.
  - «Comparado» (MTF-14.2): por defecto **primera y última foto** (izquierda la más antigua, derecha la más reciente);
    seleccionadas la 1.ª y la última miniatura.
  - Tocar otra miniatura (MTF-14.3): **sustituye la foto de la izquierda** (pasa de 12 oct 2025 a 14 dic 2025); la de
    la derecha (28 feb 2026) se queda. Cómo cambiar la de la derecha: no dibujado (ver Preguntas).
  - Stats en Comparado: el Figma pinta un solo juego (81,2 KG / 17,8 % / 38,9 KG) sin decir de qué foto (ver
    Preguntas).
- **Datos**: `GET metrics/progress-photos?unit=` → `[{id, photoUrl, takenAt, weight, fat, muscle}]` ordenadas
  **más reciente primero** (`taken_at DESC`); `weight/fat/muscle` = foto fija de la composición al subirla
  (`{value, unit}`, masa). Grasa en % = `fat/weight × 100` (H1). Las miniaturas y el orden antiguo→nuevo de
  Comparado los monta la app invirtiendo la lista.
- **Notas del Figma**: 13: «Punto de partida: en Evolución visual, el usuario toca + para añadir una foto.» /
  «Nueva foto con los datos del día.» **PRODUCTO**: «Las fotos de evolución son privadas: solo las ve el usuario.» /
  13.5: «Se recuerda que las fotos son privadas.» 14: «Modo comparado: dos fotos lado a lado elegidas desde las
  miniaturas.» / «Punto de partida: en Evolución visual, el usuario toca «Comparado».» / «Primera y última foto, lado
  a lado.» / «Se compara con la miniatura elegida.»

---

## MTF-01.2 — Hoja «Medidas corporales» (y 01.3)

- **Referencia**: 01 · F2–F3 · r0c1, r1c1 (hoja desde y ≈822 pt).
- **Estructura**: Sheet Header «Medidas corporales» + «Cerrar»; descripción; dos Text Field lado a lado «Altura
  (CM)» y «Peso (KG)» rellenos con los valores actuales («178», «51»); botón Primary «Guardar». En 01.3 el campo
  Peso está enfocado (borde negro 2 dp) con «70».
- **Textos**: «Medidas corporales», «Cerrar», «Actualiza tu altura y tu peso para recalcular tu IMC.», «Altura
  (CM)», «Peso (KG)», «Guardar».
- **Estados**: normal, campo enfocado. Validación / botón deshabilitado / guardando: no dibujados (ver Preguntas;
  límites en Huecos H6).
- **Interacción**: «Guardar» → cierra la hoja y la tarjeta muestra el nuevo peso e IMC (MTF-01.4). «Cerrar» o
  arrastrar → descarta. **Error** (MTF-01.6): la hoja se cierra, la tarjeta **conserva los datos anteriores** y
  aparece snackbar de error «No se ha podido guardar el peso» con acción «REINTENTAR» (reintenta el mismo envío).
- **Datos**: `POST metrics/body-composition?tzOffset=` body `{weight, height, unit}` (solo los campos cambiados) →
  201 `{success: true}`. Errores: `MET_COMPOSITION_FIELD_REQUIRED` (6003), `MET_COMPOSITION_FIELD_INVALID` (6004,
  valores ≤ 0). El servidor **sobrescribe** el valor del día si ya hay uno de esa métrica hoy y actualiza también el
  peso del perfil (`user_metric`, el que usa HitPoints, API·P13) → refrescar perfil además de métricas.
- **Notas del Figma**: «Hoja con las medidas actuales.» / «El usuario escribe su nuevo peso y toca «Guardar».» /
  01.6: «Se mantienen los datos anteriores y el snackbar permite reintentar.»
- **Android**: teclado numérico decimal (`KeyboardType.Decimal`, acepta coma). La hoja sube con el teclado.

## MTF-02.2 — Hoja «Composición corporal» (y 02.3)

- **Referencia**: 02 · F2–F3 · r0c1, r1c1.
- **Estructura**: igual que MTF-01.2 con campos «Grasa corporal (%)» y «Masa muscular (KG)» («17,8», «38,9»; en
  02.3 «16,9», «39,4» con Masa muscular enfocado).
- **Textos**: «Composición corporal», «Cerrar», «Escribe tu porcentaje de grasa y tu masa muscular.», «Grasa
  corporal (%)», «Masa muscular (KG)», «Guardar».
- **Interacción**: «Guardar» → tarjeta M2 actualizada (MTF-02.4). Error: no dibujado; se aplica el patrón de 01.6
  (snackbar con «REINTENTAR»), copy no dibujado.
- **Datos**: `POST metrics/body-composition` `{fat, muscle, unit}`. **La grasa se escribe en % y el API espera
  masa** (H1).
- **Notas del Figma**: «Hoja con músculo y grasa.» / «El usuario escribe los nuevos valores de músculo y grasa y toca
  «Guardar».»

## MTF-03.2 — Hoja «Añadir objetivo» (03.2–03.3, 04.2–04.3, 05.2–05.3)

- **Referencia**: 03/04/05 · F2–F3 · r0c1, r1c1.
- **Estructura**: Sheet Header con título por métrica + «Cerrar»; descripción; Text Field a ancho completo
  «Objetivo (KG)» / «Objetivo (%)» con placeholder «Ej. 75»; Text Field a ancho completo «Fecha límite (opcional)»
  con placeholder «dd/mm/aaaa»; botón Primary «Guardar objetivo». En F3 el objetivo escrito («75», «15», «42»)
  con el campo enfocado.
- **Textos**: «Añadir objetivo de peso», «Añadir objetivo de grasa», «Añadir objetivo de masa muscular», «Cerrar»,
  «Marca un objetivo y sigue tu progreso semana a semana.», «Objetivo (KG)» (peso y masa muscular), «Objetivo (%)»
  (grasa), «Ej. 75» (en las tres; en grasa parece mock, ver Preguntas), «Fecha límite (opcional)», «dd/mm/aaaa»,
  «Guardar objetivo».
- **Estados**: vacío (botón ya pintado activo), escrito. Validación y error: no dibujados.
- **Interacción**: «Guardar objetivo» → cierra y la tarjeta M3 muestra el objetivo activo con su progreso (MTF-03.4).
  Fecha límite: selector de fecha no dibujado (Android: DatePicker de Material).
- **Datos**: `POST metrics/goals?tzOffset=` `{metric, target, unit}` → 201 `{metric, target, reached, createdAt}`.
  Si hay un activo creado **hoy**, el servidor le cambia el objetivo; si es de otro día, lo **archiva** (congela
  `reached`) y crea uno nuevo. Errores: `MET_GOAL_METRIC_INVALID` (6008), `MET_TARGET_INVALID` (6009). **No hay
  fecha límite en el API** (H3). Grasa en % vs masa (H1).
- **Notas del Figma**: «Hoja para el objetivo de {peso | grasa | masa muscular}.» / «Con el objetivo escrito,
  «Guardar objetivo» lo crea.»

## MTF-06.3 — Diálogo «¿Eliminar este objetivo?»

- **Referencia**: 06 · F3 (x 1540–1930) · r0c1–c2; zoom 1560–1900 × 620–800 pt.
- **Estructura**: DS Dialog Destructive centrado sobre la pantalla oscurecida (ver Convenciones).
- **Textos**: «¿Eliminar este objetivo?», «Perderás el objetivo y todo su progreso. No se puede deshacer.»,
  «Cancelar», «Eliminar».
- **Interacción**: «Cancelar» cierra. «Eliminar» → `DELETE metrics/goals/{id}` → la fila sale del historial
  (MTF-06.4). Si era el activo, la tarjeta pasa a «sin objetivo» (no dibujado). Error: no dibujado.

## MTF-07.2 — Hoja «Añadir registro» (07.2–07.3, 08.2–08.3, 09.2–09.3)

- **Referencia**: 07/08/09 · F2–F3 · r0c1, r1c1.
- **Estructura**: Sheet Header + «Cerrar»; descripción; dos Text Field lado a lado: valor (placeholder «Ej. 70,5»)
  y «Fecha» (rellena con **hoy**, «15/06/2026»); botón Primary «Guardar registro». En F3 el valor escrito
  («72,4», «17,2», «39,1») con el campo enfocado.
- **Textos**: «Añadir registro de peso» / «Añadir registro de grasa» / «Añadir registro de músculo», «Cerrar»,
  «Registra tu medición de hoy para ver tu evolución.», «Peso (KG)» / «Grasa (%)» / «Músculo (KG)», «Ej. 70,5» (las
  tres), «Fecha», «Guardar registro».
- **Interacción**: «Guardar registro» → nuevo punto en la gráfica de M4 (MTF-07.4) y se recalculan medias. Fecha:
  tocar abre selector (no dibujado).
- **Datos**: `POST metrics/body-composition?tzOffset=` con **solo** la métrica (`{weight}` | `{fat}` | `{muscle}`,
  `unit`). **El API siempre guarda en hoy**: no acepta fecha (H2). Si ya hay valor de esa métrica hoy, lo
  sobrescribe (un registro por métrica y día). Peso → también actualiza el perfil.
- **Notas del Figma**: «Hoja de registro.» / «Con el valor escrito, «Guardar registro» lo añade a la gráfica.»

## MTF-10.2 — Detalle «Evolución de {métrica}» (10.2–10.4, 11.1, 12.1, 11.4, 12.4)

- **Referencia**: 10 · F2–F4 · r0c1–c2, r1c1–c2; 11/12 · F1, F4.
- **Estructura** (pantalla apilada, **sin Tab Bar**):
  1. Header blanco fijo: flecha atrás + «Evolución de peso» (display condensada MAYÚSCULAS).
  2. Selector de rango sobre el fondo gris, sin contenedor: «Semana», «Mes», «6 meses», «Año»; el seleccionado es
     un rectángulo negro (radio ≈4, ≈84 × 32 dp) con texto blanco; el resto texto gris oscuro. Abre en **«Mes»**.
  3. Navegación de período: flecha ← a la izquierda, etiqueta centrada (display condensada MAYÚSCULAS) «Junio 2026»
     / «Enero – junio 2026» / «2026», flecha → a la derecha.
  4. Dos Stat lado a lado: «Media» `{n} KG`, «Registros» `{n}`.
  5. Tarjeta de gráfica (alto de área ≈200 dp): mismas reglas que M4; eje X en Mes = días «1 5 10 15 20 25 30». En
     6 meses y Año el Figma repite el eje 1–30 y los mismos datos (mock; ver Preguntas). Leyenda «Peso» / «Objetivo».
  6. Section Header «REGISTROS».
  7. Lista en tarjeta (List Item, divisores): fecha a la izquierda «30 jun 2026»; a la derecha delta verde pequeño
     «−0,2 KG», valor bold condensado «70,4 KG» y botón ⋮ (el texto lo llama «⋯»).
- **Scroll**: header fijo; selector, período, stats y gráfica se van con el scroll (11.1 lo muestra así).
- **Textos**: «Evolución de peso» (y «Evolución de grasa», «Evolución de músculo» por coherencia con M4: no
  dibujados), «Semana», «Mes», «6 meses», «Año», «{Mes} {aaaa}», «{Mes inicio} – {mes fin} {aaaa}», «{aaaa}»,
  «Media», «Registros», «Peso», «Objetivo», «REGISTROS», «{d} {mes abrev.} {aaaa}», «−{x} KG», «{n,1 decimal} KG».
- **Cálculos (app)**:
  - Registros del período = puntos del historial con fecha dentro del período, **más reciente arriba**.
  - «Registros» = cuántos son. «Media» = media de la última lectura de cada día del período (mismo criterio que el
    servidor en `trend`).
  - Delta de cada fila = valor − valor del **registro anterior** (el de fecha inmediatamente anterior, aunque esté
    fuera del período). Comprobado con 11.4: 70,2 − 70,6 = −0,4. Verde si negativo; positivo no dibujado.
- **Estados**: con datos (dibujado). Vista Semana, período vacío, cargando, error: no dibujados. Toast de éxito tras
  editar/borrar (11.4, 12.4); en 12.4 «Registros» pasa de 12 a 11 y la fila desaparece.
- **Interacción**: atrás → Físico. Rango cambia período (por defecto el que contiene hoy). ← / → mueven un período
  (la → con el período actual: no dibujado, ver Preguntas). ⋮ → menú MTF-11.2.
- **Datos**: `GET metrics/body-composition/history?metric=weight|fat|muscle&range=&unit=` → `[{id, value, unit,
  measuredAt}]` ascendente. Rangos del API: `week|month|3m|6m|1y|all` = **ventanas móviles** (ahora − N días), no
  meses de calendario (H4): para «Junio 2026» con flechas, pedir `all` (o la ventana que cubra el período) y filtrar
  en la app. Objetivo: `GET metrics/goals`.
- **Notas del Figma**: 10: ««Más detalles» abre la evolución completa con rangos de semana, mes, 6 meses y año.» /
  «Vista mensual y lista de registros.» / «Últimos 6 meses.» / «Año completo. También hay vista semanal.» 11/12.1:
  «La lista de registros de Evolución de peso muestra, a la derecha de cada registro, un botón ⋯.»
- **Android**: atrás del sistema = flecha atrás.

## MTF-11.2 — Menú ⋯ del registro (11.2, 12.2)

- **Referencia**: 11 · F2 · r0c1; zoom 1040–1420 × 600–720 pt.
- **Estructura**: menú flotante blanco con sombra, anclado bajo el ⋮ y alineado a la derecha de la lista, dos
  opciones: icono lápiz negro + «Editar»; icono papelera **rojo** + «Eliminar» en **rojo** (`#AD2800`).
- **Textos**: «Editar», «Eliminar».
- **Interacción**: «Editar» → hoja MTF-11.3. «Eliminar» → diálogo MTF-12.3. Tocar fuera cierra.
- **Notas del Figma**: «El menú ofrece Editar y Eliminar. Eliminar va en rojo, con icono rojo.» Flujo 11: «Desde la
  lista de registros de Evolución de peso, el botón ⋯ abre el menú con Editar y Eliminar. Editar abre la hoja
  «Editar registro de peso» con el peso y la fecha.»
- **Android**: `DropdownMenu` de Material con estilo del DS.

## MTF-11.3 — Hoja «Editar registro de peso»

- **Referencia**: 11 · F3 · r0c1–c2, r1c1.
- **Estructura**: como MTF-07.2 con los campos ya rellenos («70,4», «30/06/2026») y botón «Guardar cambios».
- **Textos**: «Editar registro de peso», «Cerrar», «Cambia el peso o la fecha de tu registro.», «Peso (KG)», «Fecha»,
  «Guardar cambios». Toast: «Registro actualizado».
- **Interacción**: «Guardar cambios» → cierra, la fila y la gráfica se actualizan (70,2 KG, delta −0,4) y toast de
  éxito «Registro actualizado» (MTF-11.4).
- **Datos**: `PATCH metrics/body-composition/{metric}/points/{pointId}` `{value, unit}` → 200 `{id, value, unit,
  measuredAt}`. **Solo cambia el valor: el API no permite cambiar la fecha** (H2). Errores: `MET_POINT_ID_INVALID`
  (6005), `MET_POINT_VALUE_INVALID` (6006), `MET_POINT_NOT_FOUND` (6007, 404).
- **Notas del Figma**: «Hoja «Editar registro de peso» con peso y fecha ya rellenos. El usuario cambia los valores y
  toca «Guardar cambios».» / «El registro se actualiza en la lista (70,2 KG) y en la gráfica. Toast de
  confirmación.»

## MTF-12.3 — Diálogo «¿Eliminar este registro?»

- **Referencia**: 12 · F3 · r0c1–c2.
- **Textos**: «¿Eliminar este registro?», «Se eliminará el registro del {fecha} ({valor} {UNIDAD}). No se puede
  deshacer.» (ej. «Se eliminará el registro del 30 jun 2026 (70,4 KG). No se puede deshacer.»), «Cancelar»,
  «Eliminar». Toast: «Registro eliminado».
- **Interacción**: «Eliminar» → la fila desaparece de la lista y de la gráfica, «Registros» baja en 1 y toast
  «Registro eliminado» (MTF-12.4).
- **Datos**: `DELETE metrics/body-composition/{metric}/points/{pointId}` → 204; `MET_POINT_NOT_FOUND` (6007).
  Borra solo esa métrica de esa fila (los demás valores del día se conservan).
- **Notas del Figma**: «Diálogo de confirmación. La acción no se puede deshacer.» / «El registro desaparece de la
  lista y de la gráfica. Toast de confirmación.» Flujo 12: «…Eliminar pide confirmación antes de borrar.»

## MTF-13.2 — Hoja «Añadir foto de progreso»

- **Referencia**: 13 · F2 · r0c1, r1c1; zoom 1040–1440 × 820–1100 pt.
- **Estructura**: Sheet Header + «Cerrar»; descripción; tarjeta con 2 filas (List Item con divisor): icono imagen +
  «Hacer una foto» + chevron ›; icono imagen + «Elegir de la galería» + chevron ›. (Las dos filas usan el mismo icono
  de imagen; se recomienda cámara para la 1.ª, ver Preguntas.)
- **Textos**: «Añadir foto de progreso», «Cerrar», «Haz una foto o elige una de tu galería. Se guardará con tu peso,
  grasa y músculo de ese día.», «Hacer una foto», «Elegir de la galería».
- **Interacción**: «Elegir de la galería» → MTF-13.3. «Hacer una foto» → cámara (no dibujada). Sin permiso →
  MTF-13.6.
- **Notas del Figma**: «Se ofrece elegir entre hacer una foto con la cámara o subirla desde la galería.»

## MTF-13.3 — Hoja «Galería»

- **Referencia**: 13 · F3 · r0c1–c2, r1c1–c2; zoom 1560–1960 × 560–1080 pt.
- **Estructura**: hoja alta con Sheet Header «Galería» + «Cerrar»; rejilla de 3 columnas de miniaturas cuadradas
  (≈115 dp, separación ≈4 dp); botón Primary «Subir foto» abajo. Estado de selección: **no dibujado**.
- **Textos**: «Galería», «Cerrar», «Subir foto».
- **Interacción**: elegir una foto → «Subir foto» → la hoja se cierra y la nueva foto aparece en la tarjeta con su
  fecha y los datos del día (MTF-13.4: chip «15 JUN 2026»). Recorte: no dibujado.
- **Datos**: `POST metrics/progress-photos?tzOffset=` multipart, campo `photo` (imagen, **máx. 5 MB**) → 201
  `{id, photoUrl, takenAt, weight, fat, muscle}`. `takenAt` = momento de la subida (no la fecha de la foto). Errores:
  `MET_METRICS_REQUIRED` (6020, 409: no hay ninguna medida **hoy**), `MET_PHOTO_LIMIT_REACHED` (6021, 409: **10
  fotos al día**), `MET_PHOTO_FILE_REQUIRED` (6012), `UPLOAD_NOT_IMAGE` (1007), `PAYLOAD_TOO_LARGE` (1005, 413).
  Ninguno está dibujado (H5).
- **Notas del Figma**: «En la galería el usuario elige la foto y la sube.»
- **Android**: ver Android en MTF-13.6 (Photo Picker).

## MTF-13.6 — «Necesitamos tus fotos» (permiso)

- **Referencia**: 13 · F6 (x 3070–3460) · r0c3, r1c3.
- **Estructura**: bajo el segmented, Empty State tipo Permiso centrado: emblema circular (anillo gris claro + círculo
  gris con icono imagen negro), título, texto, botón Primary «Dar permiso» y botón contorno «Ahora no» (≈260 dp de
  ancho, apilados).
- **Textos**: «Necesitamos tus fotos», «Para añadir una foto, HitBosss necesita acceso a tu galería. Puedes
  cambiarlo en Ajustes.», «Dar permiso», «Ahora no».
- **Interacción**: «Dar permiso» → pide el permiso o, si está denegado para siempre, abre los Ajustes del sistema de
  la app. «Ahora no» → vuelve a Físico.
- **Notas del Figma**: «Acceso denegado: explicamos el motivo y llevamos a Ajustes.»
- **Android**: con el **Photo Picker** del sistema (`PickVisualMedia`, Android 13+ y backport) no hace falta permiso
  de galería; la hoja «Galería» del Figma (MTF-13.3) se sustituiría por el picker del sistema y este estado solo
  aplicaría a la **cámara** (permiso `CAMERA`) con otro texto. Decisión en Preguntas.

---

## Huecos frente al API

Métricas sigue en v1 «igual que hoy» (API·P18); el contrato v2 no toca Físico. Lo que el diseño pinta y v1 no da:

| # | Qué pinta el Figma | Qué hay en v1 | Propuesta |
|---|---|---|---|
| H1 | **Grasa en %** en tarjeta, hoja, objetivo («18,6/15 %»), registro («Grasa (%)»), gráfica y fotos. | El servidor guarda y devuelve **masa** (`fat_kg`, `{value, unit: kg/lbs}`); la convierte kg↔lbs. Android 3.x la pide en kg; iOS 3.x la pide en % (1–70) y la envía tal cual a ese campo (los datos actuales pueden mezclar % y kg). | Decidir con el API. Opción cliente: % = fat/weight × 100 al leer; kg = % × peso / 100 al escribir (con el peso del mismo día; en la gráfica, por punto). Opción API: guardar `fat_pct`. Bloquea H1 en objetivos y gráfica. |
| H2 | **Fecha** en «Añadir registro» (rellena con hoy) y «Cambia el peso **o la fecha**» al editar. | `POST body-composition` siempre guarda en hoy (`tzOffset`); `PATCH …/points/{id}` solo `{value, unit}`. | Mientras no haya cambio de API: campo Fecha fijo en hoy y no editable al editar (o pedir `measuredAt` en POST/PATCH). |
| H3 | **Fecha límite (opcional)** del objetivo. | `POST metrics/goals` = `{metric, target, unit}`; ni columna ni respuesta. | Ocultar el campo o añadir `deadline` al API. |
| H4 | Detalle por **períodos de calendario** con flechas («Junio 2026», «Enero – junio 2026», «2026») y vista **Semana**. | `history?range=` (`week`, `month`, `3m`, `6m`, `1y`, `all`) = ventanas móviles desde hoy; `trend/summary` solo período actual y anterior. | Pedir `range=all` y agrupar/filtrar en la app (Media y Registros también en la app). Vigilar tamaño con años de datos. |
| H5 | Subida de foto sin errores dibujados; texto «Se guardará con tu peso, grasa y músculo **de ese día**». | 409 `METRICS_REQUIRED` si no hay medida **hoy**; 409 `PHOTO_LIMIT_REACHED` (10/día); 5 MB; solo imágenes; la foto toma la **última** composición, no la del día de la foto, y `takenAt` = ahora. | Diseñar los errores (hoy existen copys 3.x: «Actualiza tus métricas» / «Solo puedes subir 10 fotos al día.»). Comprimir a ≤5 MB antes de subir. |
| H6 | Validaciones/límites de los campos: no dibujados. | Servidor: solo número > 0 (`MET_*_INVALID`). | Usar los límites de la 3.x (iOS `MeasurementLimits`): peso 45–200 kg / 99–441 lb; altura 130–230 cm / 51–90 in; grasa 1–70 %; músculo ≥ 5 kg / 11 lb y ≤ peso máx. Confirmar. |
| H7 | Progreso % del objetivo y «En curso/Conseguido». | `GET goals` da `target`, `reached`, `createdAt`; **sin `id`, sin baseline, sin actual**. El historial da `id` (y el servidor calcula el baseline pero no lo devuelve). | Actual = composición; progreso en la app; dirección por baseline: hoy no llega → usar la regla por defecto o pedir `baseline` en `GET goals`. Para borrar el activo, usar el `id` del historial. |
| H8 | IMC. | No existe en el API. | Calcular en la app (`BmiCalculator`), ya es así. |
| H9 | Borrar / sustituir foto. | Existen `DELETE` y `PATCH metrics/progress-photos/{id}`. | El Figma no los dibuja (la 3.x sí borra). Ver Preguntas: con API·P1 «lo que no está en el Figma desaparece». |

## Preguntas y contradicciones del Figma

1. **Grasa en % vs masa** (H1) — afecta a M2, M3, M4, M5 y hojas. ¿Se convierte en la app o cambia el API? ¿Qué se
   hace con los datos 3.x mezclados (iOS envió %)?
2. **Empty states sin botón** (01 · F5, 03 · F5, 13 · F5): «Empieza a registrar» no tiene acción aunque el «Qué
   ocurre» dice «un único punto de partida, añadir medidas». ¿Botón (p. ej. que abra MTF-01.2) o tarjetas visibles
   con «+»? «Sin objetivos» y «Tu evolución visual» se dibujan a pantalla completa pero el texto dice «la sección»:
   ¿estado por sección (dentro de Objetivos / Evolución visual) o de pantalla?
3. **Una métrica sin objetivo** con otras sí: ¿la tarjeta muestra un vacío propio? No dibujado.
4. **Objetivo alcanzado** (`reached`) y **objetivo archivado no conseguido**: sin diseño (tarjeta, color de barra,
   tag del historial). ¿«No conseguido»?
5. **Borrado de objetivo** (06 · F2→F4): se toca la papelera de «75 KG · En curso» y desaparece «70 KG · Conseguido»;
   la tarjeta activa no cambia. ¿Qué pasa al borrar el activo (la tarjeta queda sin objetivo)? ¿Se puede borrar el
   activo desde el historial?
6. **Progreso 95 %** con 70/75 (= 93 %): ¿mock o fórmula distinta? 81 % y 92 % sí cuadran con actual/objetivo.
7. **Colores del músculo**: rojo de marca en la gráfica, rojo ladrillo `#AD2800` en la barra del objetivo y en
   «Progreso» en rojo; azul en «Reparto del peso» (donde el azul es del peso en el resto). ¿Cuál es el color del
   músculo? ¿«Progreso» rojo es intencionado?
8. **Progress Bar**: la ficha del DS dice 4 px y relleno rojo de marca; las barras de objetivo miden ≈6 dp y van en el
   color de la métrica. ¿Variante nueva?
9. **Page Indicator**: en 02/04/05 la barra gris queda en la 1.ª posición y el activo es un punto (contra la ficha:
   activo = barra de 20 px). Se sigue la ficha. ¿Lleva indicador el carrusel de Estadísticas (no se dibuja)?
10. **IMC**: sobrepeso (25–30) y obesidad (≥ 30) sin dibujar (título, mensaje, tipo de Alert); IMC sin datos sin
    dibujar; color del marcador (gris) y posición (no se mueve en el mock).
11. **Tarjeta Evolución**: vista **Mes** sin dibujar (etiquetas «Mes actual/Mes pasado», eje X, título del período);
    texto de **ganancia** («Has ganado…»), sin cambio y sin semana pasada; color del delta según objetivo (perder peso
    no es bueno si el objetivo es subir); qué explica el botón «i» de «Semana actual/pasada»; interacción al **tocar un
    punto** (tooltip, selección) no dibujada; leyenda y unidades de grasa/músculo (el mock repite «Peso» y KG).
    **Resuelto (F15.42, decisión de José)**: el color de la tendencia sigue al objetivo, igual en la tarjeta y en la
    lista de registros: verde (`content/success`) si el cambio deja la cifra más cerca del objetivo activo de esa
    métrica; gris (`content/secondary`) si la aleja, la deja igual de lejos o no cambia. Sin objetivo: peso y grasa
    bajar = verde, músculo subir = verde; lo contrario, gris. Nunca rojo. La regla está en `TrendRule` (Trend.kt).
12. **Etiqueta de semana**: «Semana del 9 al 15 de junio» con L–D; en 2026 el 9 de junio es martes y el API usa semanas
    de lunes a domingo (sería «del 8 al 14»). ¿Formato cuando la semana cruza meses?
13. **Detalle**: abre en «Mes» aunque la tarjeta estuviera en «Semana» ¿siempre Mes? Eje X y agrupación de «6 meses» y
    «Año» (el mock repite 1–30); flecha → en el período actual (¿deshabilitada?); ¿la lista muestra solo los registros
    del período? ¿Detalle de grasa y músculo igual que el de peso? ¿Editar/borrar registros de grasa y músculo igual?
14. **Fecha en registros** (H2) y **fecha límite** (H3): ¿se quitan del diseño o se amplía el API?
15. **Fotos**: Android Photo Picker (sin permiso de galería) vs hoja «Galería» propia + pantalla de permiso del Figma;
    cámara del sistema o propia; recorte; progreso de subida; errores de H5; cuántas miniaturas caben (Page Indicator
    del DS admite hasta 13 pasos); orden del carrusel Individual (el API da más reciente primero); en Comparado,
    cómo se cambia la foto de la derecha y de qué foto son los 3 Stats (o si deben ser diferencias); borrar foto (H9);
    icono de «Hacer una foto».
16. **Validaciones** (H6), **botón Guardar deshabilitado** con campos vacíos (03.2 lo pinta activo) y placeholder «Ej.
    75» en el objetivo de grasa (%) y «Ej. 70,5» en grasa/músculo: ¿mock?
17. **Unidades imperiales**: etiquetas «(LBS)», «(IN)» y si la altura en imperial se pide en pulgadas o pies+pulgadas.
18. **Errores no dibujados**: solo existe «No se ha podido guardar el peso». Copys para composición, objetivo, registro,
    edición, borrado y carga de pantalla (Cargando / Sin conexión / Error del índice «20 Invitado y estados», cuyo
    PDF no está en Scope; el invitado no aplica por API·P3).
19. **Header al hacer scroll**: ¿el título «Progreso» queda fijo y el segmented se va (como se dibuja), o es un header
    colapsable con el segmented fijo?
20. Copy «…compararte con la comunidad.» en el vacío: con API·P2 (Comunidad sale) ¿se mantiene?

## Código Android actual

Rutas bajo `app/src/main/java/com/hitbosss/`.

| Pieza | Qué es hoy | En la 4.0 |
|---|---|---|
| `data/remote/HitbosssApi.kt` (bloque «Métricas») | Endpoints v1 de composición, history, trend, points, goals, history de goals, fotos. | **Se conserva** tal cual (P18). No falta ningún endpoint para lo dibujado; `summary` no hace falta (trend trae el período actual). |
| `data/remote/dto/MetricsDtos.kt` | DTOs (`BodyCompositionDto`, `BodyHistoryPointDto`, `TrendDto`, `GoalDto`, `GoalHistoryEntryDto`, `ProgressPhotoDto`…). | **Se conserva**. `GoalDto.current` nunca llega del servidor (se puede quitar). |
| `data/mapper/` (metrics) + `app/src/test/.../MetricsContractTest.kt` | Desenvuelve `{value, unit}`; tests de contrato. | **Se conserva y amplía** (conversión de grasa si se decide H1; delta y agregación por período de H4). |
| `data/repository/MetricsRepositoryImpl.kt`, `domain/repository/MetricsRepository` | `Result<…>` por endpoint; `tzOffsetMin()`; multipart de foto. | **Se conserva**. Adaptar el mapeo de errores a `ApiError.errorCode` (A8) en lugar de leer `errorBody` con `contains`. |
| `domain/model/Metrics.kt` | `BodyComposition` (con `fatPercent`, `otherKg`…), `MetricGoal`, `GoalHistoryEntry`, `BodyTrend`, `ProgressPhoto`. | **Se conserva**; añadir lo que pida la UI (delta por registro, agregados de período). |
| `domain/util/BmiCalculator.kt` | IMC y bandas (<18,5 / <25 / <30 / ≥30). | **Se conserva**. La posición del marcador (4 segmentos iguales, etiquetas 16/18,5/25/30/35) es nueva y va en la UI. |
| `presentation/designsystem/components/LineChart.kt` | Gráfica Canvas: series, `fill`, `goalLine` discontinua verde, marcadores, tap con tooltip; eje Y automático con 15 etiquetas. | **Se adapta** (o se convierte en `HbLineChart`): 5 marcas con paso redondo, marcador anillo + halo del último/seleccionado, área con color claro de la métrica, sin tooltip hasta que se decida (Pregunta 11). El modo de Fuerza (diamante, tap a HIT) se mantiene. |
| `presentation/feature/metrics/MetricsViewModel.kt` | Carga con la unidad de `personalInfo`, `RefreshCoordinator`, caché de history/trend, progreso de objetivo (`withProgress`), borrado optimista del historial, foto con 409. | **Lógica reutilizable**; se rehace el estado para: snackbar con reintento, toasts, estados vacío por sección, cargando/sin conexión (A22). |
| `MetricDetailScreen.kt` (+ `MetricDetailViewModel`, `DetailRange` 1M/3M/6M/1A/Total) | Detalle con chips de rango móvil. | **Se rehace**: Semana/Mes/6 meses/Año con períodos de calendario y flechas, Media/Registros, lista con delta y menú ⋮, edición y borrado. `DetailRange` se sustituye (ojo: Fuerza también lo usa). |
| `MetricsScreen.kt` (1641 líneas), `MetricsUi.kt` | UI 3.x de Físico (y contenedor Físico/Fuerza): `MetricsSegmented`, `PagerDots`, `StatTile`, `BmiSlider`, hojas, `HitPopup`, `PhotoSourceSheet`, fotos con diferencias. | **Se rehace** con el DS 4.0 (`HbHeader`, `HbSegmentedControl`, `HbSectionHeader`, `HbStat`, `HbPageIndicator`, `HbAlert`, `HbTag`, `HbSheetHeader`, `HbTextField`, `HbButton`, `HbDialog`, `HbToast`, `HbEmptyState`) y se borra lo viejo en la misma tarea (A4). |
| `presentation/navigation` (`Routes.METRIC_DETAIL = "metric_detail/{type}"`) | Ruta en cadena. | Ruta tipada `@Serializable` en el grafo del área (A6). |
| `res/values*/strings.xml` (`metrics_*`) | Textos 3.x (incluidos IMC sobrepeso/obesidad, «Has ganado…», errores de foto). | Nuevos en `strings_metrics.xml` con los literales del Figma (A13); los 3.x sin equivalente en el Figma solo se reutilizan si se aprueba su respuesta en Preguntas. |
