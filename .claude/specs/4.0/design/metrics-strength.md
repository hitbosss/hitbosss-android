# Diseño 4.0 — Métricas · Fuerza

> Fuente: `Scope-ref/Metricas/Fuerza`, `Scope-ref/Indice/Área · Métricas`, `Scope-ref/Pantallas Especiales/03 · Métricas`
> (solo para situar; no dibuja Fuerza) y, como referencia cruzada, `Scope-ref/Ranking/Flujo 11–13` (Guardar como
> registro), `Scope-ref/Metricas/Fisico/Flujo 03 y 10` y las fichas del Design System (Stat, Empty State · Fantasma,
> Exercise Selector).
> Leído: Flujo 15 · Cambiar de ejercicio, 16 · Información de cada módulo, 17 · Ver más detalles, 18 · Añadir un
> objetivo de fuerza, 19 · Eliminar un objetivo de fuerza, 20 · Añadir un registro desde Progreso, 21 · Ver un
> registro, 22 · Editar un registro, 23 · Eliminar un registro (text.md, overview y todas las teselas; zooms de las
> zonas medidas). Última revisión: 2026-11-17.
> **Revisado contra el Figma del 2026-11-28 (F15.10)**: Flujos 15–23 sin cambios de texto ni de notas.
>
> Convenciones: medidas en pt del Figma = dp en Android (390 × 844). «≈» = medido con zoom, no viene de una ficha
> del DS. Los textos van como están en `text.md` (sin mayúsculas); `[MAYÚS]` = el estilo los pinta en mayúsculas.
> `{x}` = parte dinámica. API: Métricas sigue en **v1** (`/api/metrics/...`, P18) salvo lo que se marca.

## Resumen

Fuerza es la segunda sub-pestaña de **Progreso** (pestaña de la barra inferior «Progreso», Segmented Control
«Físico | Fuerza»). Muestra los datos de **un ejercicio** elegido en un selector arriba. De arriba abajo:

1. **Objetivos** — tarjeta «Tu objetivo» (objetivo de peso del ejercicio, progreso, historial con borrado).
2. **Datos competitivos** — 4 datos (Mejora acumulada, Ritmo de progreso, Ventaja comunidad, Porcentaje de
   ranking) + tarjeta «Próximo rival a superar». Cada uno con icono «i» que abre una hoja explicativa.
3. **Estadísticas** — tarjeta «Evolución» (gráfica Semana/Mes con Registro, Hit y Objetivo; Semana actual/pasada;
   variación; botón «Añadir registro») y enlace «Más detalles» a la pantalla de evolución completa.

Un **registro** es un levantamiento sin vídeo (entrenamiento, `strength_log`): suma al progreso, no entra en el
ranking. Un **Hit** es registro + vídeo. Desde Progreso se crea con la hoja «Nuevo registro» (barra + discos =
peso total, fecha) y el resultado es el mismo modal «Registro guardado» que «Guardar como registro» en Subir Hit
(ver `upload.md`). Los registros se ven, editan y borran desde la lista «Registros» de la pantalla de evolución.

Entradas: barra inferior → Progreso → Fuerza. «Ver en mi progreso» del modal «Registro guardado» (desde Subir Hit)
también lleva aquí. Salidas: «Convertir en Hit» → Subir Hit (`upload.md`); (no dibujado) tocar el rival → perfil.

```mermaid
flowchart TD
  P[Progreso · Fuerza MTS-15.1] -->|selector| S[Hoja Elige el ejercicio MTS-15.2] -->|elige| P
  P -->|icono i| I[Hoja de información MTS-16.1]
  P -->|+ Tu objetivo| O[Hoja Objetivo · ejercicio MTS-18.1] -->|Guardar objetivo| P
  P -->|Historial de objetivos| H[Historial desplegado MTS-19.1] -->|papelera| DO[Diálogo eliminar objetivo MTS-19.2]
  P -->|Añadir registro| N[Hoja Nuevo registro MTS-20.1] -->|Guardar registro| G[Modal Registro guardado MTS-20.2]
  G -->|Editar| E[Hoja Editar registro MTS-22.1]
  G -->|Ver en mi progreso| P
  G -->|Convertir en Hit| U[Subir Hit · upload.md]
  P -->|Más detalles| D[Evolución del ejercicio MTS-17.1]
  D -->|⋯ de una fila| M[Menú MTS-21.1]
  M -->|Ver registro| V[Hoja Registro MTS-21.2]
  M -->|Editar| E -->|Guardar cambios| D
  M -->|Eliminar| DR[Diálogo eliminar registro MTS-23.1] -->|Eliminar| D
```

## Inventario

El Figma tiene 37 marcos de pantalla en los 9 PDFs; aquí se agrupan en 16 pantallas, hojas y diálogos.

| Id | Pantalla | PDF · teselas | Estados dibujados |
|---|---|---|---|
| MTS-15.1 | Progreso · Fuerza (pantalla principal) | F15 r0c0, r1c0 (texto completo del scroll); visible desplazada en F16 r0c0/r1c0, F17 r0c0/r1c0, F20 r0c0/r1c0; con ejercicio cambiado F15 r0c1–r0c2 | Happy path (Press banca y Sentadilla), objetivo recién cambiado (F18 r0c2) |
| MTS-15.2 | Hoja «Elige el ejercicio» | F15 r0c1, r1c1 | Happy path (Press banca seleccionado) |
| MTS-15.3 | Fuerza · vacío «Sin datos de fuerza» | F15 r0c2, r1c2 | Vacío |
| MTS-15.4 | Fuerza · cargando | F15 r0c3, r1c3 | Cargando (skeleton) |
| MTS-16.1 | Hoja de información de un módulo (5 variantes) | F16 r0c1–r0c3, r1c1–r1c3 | Happy path ×5 |
| MTS-17.1 | Evolución del ejercicio («Más detalles») con lista de registros | F17 r0c1, r1c1; parte superior oculta en el texto de F21–F23 r0c0 | Happy path (Mes). Semana, 6 meses y Año no dibujados para Fuerza |
| MTS-18.1 | Hoja «Objetivo · {ejercicio}» | F18 r0c1, r1c1 | Vacía, rellena (140) |
| MTS-18.2 | Fuerza con el objetivo nuevo | F18 r0c2, r1c2 | Happy path |
| MTS-19.1 | «Historial de objetivos» desplegado | F19 r0c1, r1c1 | Happy path (En curso + Conseguido) |
| MTS-19.2 | Diálogo «¿Eliminar este objetivo?» y resultado | F19 r0c1–r0c2, r1c2 | Happy path |
| MTS-20.1 | Hoja «Nuevo registro» | F20 r0c1, r1c1 | Vacía (discos sin rellenar), rellena (Sentadilla, 160 + 20) |
| MTS-20.2 | Modal «Registro guardado» | F20 r0c2, r1c2 | Nueva marca personal |
| MTS-21.1 | Menú ⋯ de una fila de registro | F21 r0c1; F22 r0c1; F23 r0c1 | Happy path |
| MTS-21.2 | Hoja «Registro» (solo consulta) | F21 r0c2, r1c1–r1c2 | Happy path |
| MTS-22.1 | Hoja «Editar registro» + toast «Registro actualizado» | F22 r0c1–r0c2, r1c1–r1c2 | Happy path |
| MTS-23.1 | Diálogo «¿Eliminar este registro?» + toast «Registro eliminado» | F23 r0c1–r0c2, r1c1–r1c2 | Happy path |

No hay en el Figma: error al cargar, sin conexión, objetivo sin crear, objetivo conseguido, rival inexistente,
validación de formularios ni selector de fecha. El índice (`Indice/Área · Métricas`) anuncia «20 · Invitado y
estados — Qué ve un invitado en Métricas y los estados de la pantalla: cargando, sin conexión y error al cargar»,
pero **ese PDF no existe** (ver Preguntas).

---

## Piezas propias del área

Componentes que se repiten en varias pantallas. Los del DS se citan por su nombre (`ds-*.md`); aquí solo lo que
no sale del DS.

### Tarjeta «Tu objetivo» (`HbStrengthGoalCard`)
- Tarjeta blanca ≈340 × 276, radio ≈16, sombra suave (Card del DS). Va dentro de un **carrusel horizontal**: a la
  derecha asoma el borde de una segunda tarjeta (separación ≈10, se ven ≈3 pt) — ver Preguntas P3.
- Cabecera: «Tu objetivo» [MAYÚS] en tipografía Display (título de tarjeta) a la izquierda; a la derecha botón
  circular con borde gris y «+» (≈32 de diámetro) → abre MTS-18.1.
- Bloque interior gris (surface secundaria, radio ≈12, padding 16):
  - `{actual}` en Display grande (≈40) + `/{objetivo} KG` en Display pequeño gris (`125 /135 KG`).
  - Fila «Progreso» (izquierda, cuerpo 16 medio) · `{p}%` (derecha, Display 16).
  - Barra de progreso del DS (Progress Bar), rojo marca (primary) sobre gris, alto ≈6, extremos redondeados.
  - Icono «i» blanco sobre círculo verde (success) + `Te faltan {n} KG para alcanzar tu objetivo` en verde
    (success), cuerpo 14 medio.
- Pie: «Historial de objetivos» (cuerpo 16 medio) con chevron abajo a la derecha. Al tocarlo se despliega la
  lista **en una segunda tarjeta blanca pegada debajo** (separación ≈11), dentro de la misma página del carrusel
  (MTS-19.1). El Figma no rota el chevron al desplegar.

### Dato competitivo (`HbStrengthStatTile`) — Stat del DS con «i»
- Tarjeta blanca ≈174 × 92, radio ≈12, borde gris claro; rejilla 2 × 2 con separación ≈9 (horizontal y vertical ≈13).
- Etiqueta arriba a la izquierda [MAYÚS] 12 semibold gris oscuro con tracking (puede ir a dos líneas: «Porcentaje de
  ranking»); icono «i» (círculo ≈20 con borde gris, «i» gris) arriba a la derecha.
- Valor en Display ≈30 negro + unidad [MAYÚS] 14 gris a su derecha, alineados por la base (`30 KG`, `0,25 KG/MES`,
  `+23 KG`, `8 %`).

### Tarjeta «Próximo rival a superar» (`HbNextRivalCard`)
- Tarjeta blanca 358 × ≈162, radio ≈12. Título «Próximo rival a superar» [MAYÚS] Display ≈18 + icono «i» a la derecha.
- Fila interior gris (radio ≈12, alto ≈64): Avatar 40 (negro con iniciales blancas «JL» si no hay foto — ver P11),
  `{USERNAME}` Display 18, debajo bandera + `{código país}` gris 14; a la derecha `{n} KG` Display 18 y debajo
  `#{posición}` gris 14.
- Pie: icono de tendencia (trending_up) + `Te saca una ventaja de {n} KG`, azul (secondary), cuerpo 16 medio.

### Tarjeta «Evolución» (`HbStrengthEvolutionCard`)
- Tarjeta blanca ≈340 de ancho (también en carrusel con una segunda tarjeta asomando, ver P3), padding 16.
- Cabecera: «Evolución» [MAYÚS] Display + enlace «Más detalles» [MAYÚS] subrayado a la derecha.
- Segmented Control del DS «Semana | Mes» (≈308 × 40, seleccionado negro con texto blanco).
- Subtítulo `Semana del {d} al {d} de {mes}` [MAYÚS] 13 gris con tracking.
- Gráfica (ver abajo), alto ≈170 de área de trazado.
- Leyenda: círculo hueco rojo «Registro» · rombo rojo «Hit» · trazo discontinuo verde «Objetivo» ([MAYÚS] 13 gris).
- Dos tiles ≈150 × 79 (radio ≈12, borde gris): «Semana actual» y «Semana pasada» [MAYÚS] con «i»; valor Display
  (`125 KG`, `122,5 KG`).
- Variación: icono trending_up + `Has subido {n} KG respecto a la semana pasada`, verde (success), cuerpo 14 medio.
- Botón primario **negro** del DS a todo el ancho, alto 44: «Añadir registro» [MAYÚS] → MTS-20.1.

### Gráfica de fuerza (`HbLineChart`, reutiliza `LineChart.kt`)
- Eje Y con 4 líneas de rejilla gris claro y etiquetas gris 13 a la izquierda (`110 120 130 140`, paso 10 en el
  ejemplo). Eje X: `L M X J V S D` en Semana; `1 5 10 15 20 25 30` en Mes (pantalla de detalle).
- Serie: línea roja (primary) de ≈2 de grosor con relleno rosa claro (primary 100) hasta la base; marcadores:
  **Registro** = círculo blanco con borde rojo; **Hit** = rombo rojo relleno. El último punto (o el seleccionado)
  va resaltado: círculo mayor con halo rosa translúcido (≈24 de diámetro).
- Línea de **Objetivo**: discontinua verde (success) de lado a lado a la altura del objetivo activo.
- Días sin marca no tienen punto (en el ejemplo, X y S); la línea une los puntos existentes.
- En el ejemplo el rombo del Hit (J) queda **por encima** de la línea, no sobre ella (ver P8).
- No se dibuja ninguna interacción con la gráfica (tocar un punto, tooltip).

### Fila de registro (`HbStrengthRecordRow`) — List Item del DS
- Tarjeta blanca que agrupa filas separadas por divisor; fila ≈56 de alto, padding 16.
- Izquierda: fecha `{d MMM yyyy}` (`30 jun 2026`) cuerpo 16 regular. Derecha: variación `{±n} KG` [MAYÚS] 12 bold
  verde (success) + peso `{n} KG` Display 18 negro + botón ⋯ (more_vert, 24) → MTS-21.1.
- Variación = peso de la fila − peso del registro anterior en el tiempo (`+5 KG`, `+2,5 KG`). Negativa: el Figma
  de Fuerza no la dibuja (la de F17 viene copiada de Físico y es verde). Color de la variación: ver P27.

---

## MTS-15.1 — Progreso · Fuerza (pantalla principal)

- **Referencia**: F15 r0c0 + r1c0, marco x 520–910, y 262–1106 (pt). El texto de r1c0 (y hasta 1984) es el scroll
  completo recortado por el marco; lo que no se ve en F15 se ve desplazado en F16 r0c0 (Datos competitivos),
  F17 r0c0 y F20 r0c0 (Estadísticas y barra inferior).
- **Estructura** (de arriba abajo):
  1. Status bar. Header con título grande «Progreso» [MAYÚS] (Display) sobre **fondo blanco**.
  2. Segmented Control del DS «Físico | Fuerza», 358 × 36, a 16 de margen; Fuerza seleccionado (negro).
  3. Selector de ejercicio: **campo con borde** gris (no el Exercise Selector del DS en Display, ver P22),
     358 × 48, radio ≈12, texto `{ejercicio}` Body/M/Regular 15/20, chevron abajo 20 `content/secondary` a la derecha; fondo `bg/surface`,
     padding 16 izquierda / 12 derecha (instancia del Text Field, como MTS-20.1; `fig dump` 14854:135413 en el
     .fig del 2026-12-02, antes 14526:23556; F15.41). El bloque blanco termina ≈44 por debajo del selector; el resto de la pantalla va sobre fondo gris claro.
  4. Section Header «Objetivos» [MAYÚS] (texto bold 14 + línea fina hasta el margen derecho) + carrusel con
     `HbStrengthGoalCard`.
  5. Section Header «Datos competitivos» + rejilla 2 × 2 de `HbStrengthStatTile` (Mejora acumulada, Ritmo de
     progreso / Ventaja comunidad, Porcentaje de ranking) + `HbNextRivalCard`.
  6. Section Header «Estadísticas» + carrusel con `HbStrengthEvolutionCard`.
  7. Tab Bar del DS (Ranking · Comunidad · Progreso · Perfil, Progreso activo). Ver P29 (Comunidad sale en la 4.0).
  - Espaciado: ≈28 entre el final de un bloque y el siguiente Section Header; ≈12 entre el Section Header y su
    contenido; márgenes laterales 16.
  - Scroll vertical único. En F16 y F17 el título «Progreso» queda fijo arriba (fondo blanco) y el segmented y el
    selector se han ido con el scroll; en F20 r0c0 el título tampoco se ve (ver P21).
- **Textos**:
  - «Progreso» [MAYÚS] · «Físico» · «Fuerza» [MAYÚS] · selector `{ejercicio}` (p. ej. «Press banca»).
  - «Objetivos» [MAYÚS] · «Tu objetivo» [MAYÚS] · `{actual}` · `/{objetivo} KG` · «Progreso» · `{p}%` ·
    `Te faltan {n} KG para alcanzar tu objetivo` · «Historial de objetivos».
  - «Datos competitivos» [MAYÚS] · «Mejora acumulada» `{n} KG` · «Ritmo de progreso» `{n} KG/MES` · «Ventaja
    comunidad» `{±n} KG` (con signo: `+23`) · «Porcentaje de ranking» `{n} %`.
  - «Próximo rival a superar» [MAYÚS] · `{USERNAME}` · `{código país}` · `{n} KG` · `#{posición}` ·
    `Te saca una ventaja de {n} KG`.
  - «Estadísticas» [MAYÚS] · «Evolución» [MAYÚS] · «Más detalles» [MAYÚS] · «Semana» · «Mes» ·
    `Semana del {d} al {d} de {mes}` · `L M X J V S D` · «Registro» · «Hit» · «Objetivo» · «Semana actual» ·
    «Semana pasada» · `{n} KG` · `Has subido {n} KG respecto a la semana pasada` · «Añadir registro» [MAYÚS].
  - Formatos: decimales con coma (`0,25`, `122,5`), hasta 2 decimales sin ceros sobrantes; unidad `KG`/`LBS`
    según el sistema del usuario (y `KG/MES`/`LBS/MES`); porcentaje entero.
- **Estados**: ver MTS-15.3 (vacío) y MTS-15.4 (cargando). Cambiar de ejercicio vuelve a cargar los módulos
  (QUÉ OCURRE del cargando: «Skeleton de las tarjetas mientras cargan los módulos.»). Sin dibujar: error, sin
  conexión, sin objetivo, objetivo conseguido, sin rival, datos `null` (ver Preguntas).
- **Interacción y navegación**:
  - Selector → hoja MTS-15.2. Al elegir, la pantalla muestra ese ejercicio (F15 r0c2: «Fuerza con los datos de
    sentadilla.»).
  - «+» de «Tu objetivo» → MTS-18.1. «Historial de objetivos» → despliega MTS-19.1.
  - Cada «i» → MTS-16.1 con su texto. Los «i» de «Semana actual» y «Semana pasada» no tienen texto en el Figma (P9).
  - «Más detalles» → MTS-17.1 (push, con flecha atrás). «Añadir registro» → MTS-20.1.
  - Sin dibujar: tocar la tarjeta del rival, tocar puntos de la gráfica, pull-to-refresh.
- **Datos** (todo v1 salvo el rival):

  | Dato | Origen | Notas |
  |---|---|---|
  | Lista de ejercicios | local (`Exercise`/`RankingCategory` sin «Oficial») | 7 ejercicios de la API; el Figma añade 3 StreetHit (P23) |
  | Objetivo: `{objetivo}` | `GET /api/metrics/strength/{exercise}/goal?unit` → `target.value` | `null` = sin objetivo (estado no dibujado) |
  | Objetivo: `{actual}` | mismo GET → `current.value` | mejor marca de entrenamientos ∪ HITs (`getBestLift`) |
  | `{p}%` y barra | app: `round(current / target × 100)`; barra `min(1, current/target)` | 125/135 → 93 %; 125/140 → 89 % |
  | `Te faltan {n} KG` | app: `target − current` | si ≤ 0: estado conseguido (no dibujado) |
  | Historial de objetivos | `GET /api/metrics/strength/{exercise}/goal/history?unit` → `[{id, target, createdAt, archivedAt, reached}]` | ver MTS-19.1 |
  | Mejora acumulada | `GET /api/metrics/strength/{exercise}/stats?unit` → `accumulatedImprovement.value` | mejor − primera marca (entrenos ∪ HITs); `null` con < 2 marcas |
  | Ritmo de progreso | stats → `progressRate.value` | regresión de **todas** las marcas, no de 6 meses (hueco H4) |
  | Ventaja comunidad | stats → `communityAdvantage.value` | mejor HIT − media de **todos** (hueco H3) |
  | Porcentaje de ranking | stats → `rankingPercentage` = % de usuarios superados (92) | el Figma pinta el **top** (8): ver H2 |
  | Próximo rival | **no existe en Métricas**. Propuesta: v2 `GET /api/v2/ranking/{sport}/{exercise}?limit=1` → `me.position` (P); si P > 1, `?offset=P-2&limit=1` → `items[0]`: `user.username`, `user.countryCode`, `user.profilePic`, `total.value`, `position` | vista «sin filtros» de D4 (`order=kg`, `gender=all`, `place=world`). Hueco H1 |
  | `Te saca una ventaja de {n} KG` | app: `rival.total − me.total` (v2) | `me.total` = HIT que cuenta (no entrenamientos) |
  | Gráfica Semana/Mes, Semana actual/pasada | `GET /api/metrics/strength/{exercise}/evolution?range=all&unit` → `[{weight, createdAt, type: training|hit, trainingId?, hitId?, …}]`; ventana y cálculos en la app | H10–H12 |
  | Línea de objetivo | `goal.target.value` | sin objetivo, no se pinta |

  - Semana: lunes–domingo de la semana actual (zona del móvil). Un punto por día = **la mejor marca del día**
    (empate: gana el Hit) — es lo que hace hoy Android/iOS (`StrengthEvolutionCard`). El tipo del punto
    (Registro/Hit) es el de esa mejor marca.
  - «Semana actual» y «Semana pasada»: en el Figma `125` coincide con la mejor (y última) marca de la semana, no
    con la media de mejores por día que calcula hoy la app (≈121,6 con esos datos). Ver P9.
  - Variación = Semana actual − Semana pasada. Si falta una de las dos, no hay frase (no dibujado).
  - `Semana del {d} al {d} de {mes}`: fechas de lunes y domingo de esa semana; si cruza de mes, formato no dibujado
    (propuesta: `Semana del 29 de junio al 5 de julio`). En el ejemplo «9 al 15 de junio» de 2026 no cae en
    lunes–domingo (dato de relleno).
  - «Mes» de la tarjeta: no dibujado en Fuerza (ver P9).
- **Notas del Figma**: F15 «Fuerza muestra los datos de un ejercicio. Se cambia desde el selector superior.»
  QUÉ OCURRE: «Muestra los datos de un ejercicio.» F16: «Cada dato tiene un icono "i".»
- **Android**: el Figma solo dibuja iPhone. Pull-to-refresh (patrón actual de la app con `RefreshCoordinator`) no
  está dibujado pero se mantiene. La versión tablet/plegable de Métricas (`Pantallas Especiales/03`) solo dibuja
  Físico: ver `adaptive.md`.

## MTS-15.2 — Hoja «Elige el ejercicio»

- **Referencia**: F15 r0c1/r1c1, marco x 1030–1420.
- **Estructura**: hoja modal (bottom sheet) con grabber, esquinas superiores redondeadas ≈24, fondo blanco, alta
  (empieza ≈104 por debajo del borde superior de la pantalla); fondo atenuado. Sheet Header: «Elige el ejercicio»
  [MAYÚS] bold 16 a la izquierda, enlace «Cerrar» [MAYÚS] subrayado a la derecha. Lista vertical con scroll de
  filas 358 × 56, radio ≈10, separación 8, padding 16: nombre del ejercicio [MAYÚS] bold 16 + debajo el deporte
  [MAYÚS] 12 gris con tracking. Fila sin elegir: fondo gris claro. Fila elegida: **fondo negro**, textos blanco y
  gris claro, check blanco a la derecha.
- **Textos**: «Elige el ejercicio» · «Cerrar» · filas (ejercicio / deporte):
  «Sentadilla / Powerhit», «Press banca / Powerhit», «Peso muerto / Powerhit», «Peso muerto sumo / Powerhit»,
  «Snatch / Crosshit», «Clean / Crosshit», «Clean & Jerk / Crosshit», «Dominada / Streethit»,
  «Muscle-up / Streethit», «Fondo / Streethit».
- **Estados**: solo happy path.
- **Interacción**: tocar una fila cierra la hoja y cambia el ejercicio (F15: «Tap en Sentadilla»). «Cerrar»,
  deslizar abajo o atrás del sistema cierran sin cambiar.
- **Datos**: local. Los 3 StreetHit no existen en la API (`RANK_EXERCISE_NOT_ALLOWED` / `MET_EXERCISE_NOT_TRACKABLE`):
  no se muestran hasta que existan (P23). Los rótulos de deporte del Figma son «Powerhit», «Crosshit», «Streethit»;
  hoy la app usa «Powerlifting» y «CrossHIT».
- **Notas del Figma**: QUÉ OCURRE «Lista de ejercicios.»
- **Android**: `ModalBottomSheet` con el Sheet Header del DS. Es la misma hoja «Elige el ejercicio» que abre el
  Exercise Selector del DS (ver `ds-forms.md`); conviene un único componente.

## MTS-15.3 — Fuerza · vacío «Sin datos de fuerza»

- **Referencia**: F15 r0c2/r1c2, marco x 2040–2430. Estado «Vacío».
- **Estructura**: header, segmented y selector como en MTS-15.1 (todo sobre blanco). El resto de la pantalla
  (Objetivos, Datos competitivos, Estadísticas) **desaparece**. Centrado verticalmente: Empty State del DS con la
  ilustración «Empty State · Fantasma» variante **Tarjetas** (dos tarjetas de trazo discontinuo gris ≈250 × 60 con
  líneas skeleton), título «Sin datos de fuerza» [MAYÚS] Display ≈26, cuerpo 16 regular gris centrado a 2 líneas.
  No hay botón. Tab Bar abajo.
- **Textos**: «Sin datos de fuerza» · `Sube tu primer Hit de {ejercicio} para ver tu progreso, tu ritmo y tu
  próximo rival.` (en el Figma el selector dice «Press banca» y el texto «Sentadilla»: debe ser el ejercicio
  elegido, ver P1).
- **Interacción**: QUÉ OCURRE «Lleva directo a subir uno.» — pero no hay ningún botón ni enlace dibujado (P2).
- **Datos**: condición propuesta = la evolución del ejercicio está vacía (ni registros ni Hits)
  (`GET .../evolution?range=all` → `[]`). Con solo registros (sin Hits) la pantalla es la normal (los registros
  suman a Mejora acumulada, Ritmo, gráfica y objetivo).
- **Android**: el selector y el segmented siguen activos.

## MTS-15.4 — Fuerza · cargando

- **Referencia**: F15 r0c3/r1c3, marco x 2550–2940. Estado «Cargando».
- **Estructura**: header, segmented y selector visibles (son locales). Debajo, a ≈56 del selector, Skeleton del DS:
  **3 filas** de 358 × ≈33 (borde gris claro, radio ≈12) con una píldora gris ≈80 × 8 dentro, separadas ≈17. Tab Bar.
- **Textos**: ninguno propio.
- **Notas del Figma**: QUÉ OCURRE «Skeleton de las tarjetas mientras cargan los módulos.»
- **Android**: mismo skeleton al cambiar de ejercicio mientras llegan stats/objetivo/evolución.

## MTS-16.1 — Hoja de información de un módulo

- **Referencia**: F16 r0c1–r0c3 (pantalla atenuada desplazada a «Datos competitivos») y r1c1–r1c3 (hojas). Marcos
  x 1030, 1540, 2050, 2560, 3070.
- **Estructura**: hoja modal baja sobre la pantalla atenuada: grabber; Sheet Header con el **nombre del módulo**
  [MAYÚS] bold 16 a la izquierda y «Cerrar» [MAYÚS] subrayado a la derecha; texto explicativo cuerpo 16 regular
  gris (2–3 líneas); botón primario **rojo** del DS a todo el ancho, alto 44: «Entendido» [MAYÚS].
- **Textos** (título → cuerpo):
  - «Mejora acumulada» → «Kilos que has sumado en este ejercicio desde tu primer registro: tu mejor marca actual
    menos tu primera marca.»
  - «Ritmo de progreso» → «Media de kilos que mejoras al mes en este ejercicio, calculada con tus registros de los
    últimos 6 meses.»
  - «Ventaja comunidad» → «Diferencia entre tu mejor marca y la media de los competidores de tu nivel, género y
    peso corporal.»
  - «Porcentaje de ranking» → `Tu posición en el ranking expresada en porcentaje: estás por delante del {p} % de los
    competidores.` (en el Figma `92` con el dato pintado `8 %`: `{p}` = 100 − top%; ver H2).
  - «Próximo rival a superar» → «Competidor inmediatamente por encima de ti en el ranking de este ejercicio y los
    kilos que te saca.»
  - Botones: «Cerrar», «Entendido».
- **Interacción**: «Entendido», «Cerrar», deslizar abajo o atrás → cierra.
- **Datos**: textos locales; `{p}` del dato de ranking.
- **Notas del Figma**: F16 «El icono "i" de cada dato competitivo explica cómo se calcula.» QUÉ OCURRE «Qué
  significa y cómo se calcula.» **Diseño**: «Las cinco explicaciones usan la misma hoja; cada una se abre desde su
  propio icono "i".»
- **Android**: un solo `HbInfoSheet(title, body)`; los textos hablan de «kilos» también para usuarios imperiales
  (P26).

## MTS-17.1 — Evolución del ejercicio («Más detalles»)

- **Referencia**: F17 r0c1 + r1c1 (marco x 1170–1560, vista Mes). La misma pantalla, con datos de fuerza, aparece
  desplazada en F21–F23 r0c0/r0c1 (su parte superior solo está en `text.md`, y = 58–535).
- **Estructura** (de arriba abajo):
  1. Header con flecha atrás y título [MAYÚS] Display: «Evolución · {ejercicio}» (F17) o «Evolución de fuerza»
     (F21–F23) — ver P4. Fondo blanco. Sin Tab Bar.
  2. Segmented Control del DS de 4 opciones: «Semana | Mes | 6 meses | Año» (Mes seleccionado, negro).
  3. Navegación de periodo: flecha ← a la izquierda, periodo centrado Display 16 [MAYÚS] (`Junio 2026`), flecha →.
  4. Dos Stat (tarjeta blanca ≈190 × 86, radio ≈12): «Mejor marca» `{n} KG` (F21–F23) o «Media» (F17, ver P5) y
     «Registros» `{n}`.
  5. Tarjeta de gráfica (blanca, radio ≈12): eje Y (ej. `60…80` en F17, `140…180` en F21–F23), eje X `1 5 10 15 20
     25 30` (días del mes), línea de Objetivo discontinua verde, leyenda. Ver P6 (color y leyenda).
  6. Section Header «Registros» [MAYÚS] + tarjeta con `HbStrengthRecordRow` (una por registro del periodo, de más
     reciente a más antiguo).
- **Textos**: «Evolución · {ejercicio}» / «Evolución de fuerza» · «Semana» · «Mes» · «6 meses» · «Año» ·
  `{Mes yyyy}` · «Mejor marca» (o «Media») · «Registros» · `{n}` · leyenda «Registro» (F21–F23) / «Peso» (F17) ·
  «Objetivo» · «Registros» · filas `{d MMM yyyy}` `{±n} KG` `{n} KG`.
  Periodos según Físico (`metrics-physical.md`, Fisico F10): Mes `Junio 2026`, 6 meses `Enero – junio 2026`,
  Año `2026`; Semana no dibujada (propuesta: `Semana del {d} al {d} de {mes}` como en la tarjeta).
- **Estados**: solo happy path Mes. Sin dibujar: periodo sin registros, cargando, error, Semana/6 meses/Año en
  Fuerza (P7). Tras borrar un registro, «Registros» pasa de 12 a 11 (texto oculto de F23 r0c2).
- **Interacción**: atrás → MTS-15.1. Segmented cambia el rango; ←/→ mueven un periodo (→ deshabilitado en el
  periodo actual: no dibujado). ⋯ de una fila → MTS-21.1. Sin dibujar: tocar la gráfica.
- **Datos**:
  - Registros y gráfica: `GET /api/metrics/strength/{exercise}/evolution?range=all&unit` y filtro por periodo en la
    app (la API solo tiene rangos relativos a hoy: `week|month|3m|6m|1y|all`; hueco H10).
  - Cada fila: `weight.value`, fecha `createdAt` (en Hits = fecha de publicación, ver H12), `type`,
    `trainingId`/`hitId`. Variación: con el registro anterior en el tiempo (aunque sea de otro periodo).
  - «Mejor marca» = máximo del periodo; «Registros» = nº de marcas del periodo (¿incluye Hits? P5).
  - Objetivo: `GET .../goal` → `target.value`.
- **Notas del Figma**: F17 «Evolución completa del ejercicio por semana, mes, 6 meses y año.» QUÉ OCURRE
  «Punto de partida: en Estadísticas, el usuario toca «Más detalles».» · «Vista mensual del ejercicio; también
  semana, 6 meses y año.» F21 «Cada fila de la lista de registros lleva un botón ⋯ (todas, también las que tienen
  Hit).»
- **Android**: ruta actual `metric_detail/{type}` con `type` = clave del ejercicio. Volver con atrás del sistema.

## MTS-18.1 — Hoja «Objetivo · {ejercicio}»

- **Referencia**: F18 r0c1/r1c1, marcos x 1030 (vacía) y 1540 (rellena).
- **Estructura**: hoja modal sobre la pantalla atenuada. Sheet Header «Objetivo · {ejercicio}» [MAYÚS] + «Cerrar».
  Texto de ayuda cuerpo 16 gris. Etiqueta [MAYÚS] 12 + Text Field del DS (358 × 48) para el objetivo; etiqueta +
  Text Field de fecha. Botón primario **rojo** «Guardar objetivo» [MAYÚS] a todo el ancho, alto 44. El campo con
  foco/valor se pinta con borde negro de 2 (Text Field en foco).
- **Textos**: `Objetivo · {ejercicio}` · «Cerrar» · «Marca un objetivo y sigue tu progreso semana a semana.» ·
  «Objetivo (KG)» (unidad del usuario) · placeholder «Ej. 75» (P15) · «Fecha límite (opcional)» · placeholder
  «dd/mm/aaaa» · «Guardar objetivo».
- **Estados**: vacía y con «140». Validación no dibujada; el botón se dibuja rojo en los dos estados (P14).
- **Interacción**: escribir el objetivo (teclado decimal) → «Guardar objetivo» → cierra y la tarjeta muestra el
  nuevo objetivo (MTS-18.2). Fecha: selector no dibujado.
- **Datos**: `POST /api/metrics/strength/{exercise}/goal?tzOffset` body `{target, unit}` → `{target, createdAt}`.
  Si ya hay objetivo activo: el servidor lo archiva (con `reached` congelado) y crea el nuevo; si el activo es de
  hoy, lo actualiza en sitio. **La fecha límite no existe en la API** (H5). Errores: `MET_TARGET_INVALID`,
  `MET_EXERCISE_NOT_TRACKABLE`.
- **Notas del Figma**: F18 «Desde Fuerza: añadir un objetivo de peso para el ejercicio seleccionado.» QUÉ OCURRE
  «Punto de partida: en Fuerza, el usuario toca + para fijar un objetivo.» · «Objetivo de peso para el ejercicio
  seleccionado.» · «Con el objetivo escrito, «Guardar objetivo» lo activa.»

## MTS-18.2 — Fuerza con el objetivo nuevo

- **Referencia**: F18 r0c2/r1c2. Igual que MTS-15.1 con `125 /140 KG`, «Progreso 89%», `Te faltan 15 KG para
  alcanzar tu objetivo`. QUÉ OCURRE «Nuevo objetivo activo.»
- **Datos**: tras el POST se vuelve a pedir `GET .../goal` y `.../goal/history` (el POST no devuelve `current`).

## MTS-19.1 — Historial de objetivos desplegado

- **Referencia**: F19 r0c1/r1c1, marco x 1030.
- **Estructura**: debajo de la tarjeta «Tu objetivo», tarjeta blanca (radio ≈12) con una fila por objetivo
  (≈56 de alto, divisor entre filas): a la izquierda `{objetivo} KG` Display 16 y debajo la fecha 13 gris; a la
  derecha un Tag del DS y un icono de papelera **rojo** (error) ≈20.
- **Textos**: `{objetivo} KG` · fecha `{dd/MM/yy}` (activo: fecha de creación, `01/05/26`) o
  `{dd/MM/yy} – {dd/MM/yy}` (archivado: creación – archivo, `01/01/26 – 20/04/26`) · Tags «En curso» (azul,
  info/secondary) y «Conseguido» (verde, success). Archivado no conseguido: no dibujado (P12).
- **Estados**: con dos filas. Historial vacío: no dibujado.
- **Interacción**: «Historial de objetivos» despliega/pliega. Papelera → MTS-19.2.
- **Datos**: `GET /api/metrics/strength/{exercise}/goal/history?unit` → `id`, `target.value`, `createdAt`,
  `archivedAt` (`null` = activo → «En curso»), `reached` (`true` → «Conseguido»; `false`/`null` en archivado → P12).
- **Notas del Figma**: F19 «Historial de objetivos del ejercicio con confirmación al borrar.» QUÉ OCURRE «Punto
  de partida: en Fuerza, el usuario abre el historial de objetivos del ejercicio.» · «Objetivos del ejercicio.»

## MTS-19.2 — Diálogo «¿Eliminar este objetivo?» y resultado

- **Referencia**: F19 r0c1 (marco x 1540, diálogo) y r0c2/r1c2 (marco x 2050, resultado).
- **Estructura**: Dialog del DS centrado sobre la pantalla atenuada (ancho ≈226 en el dibujo, radio ≈16): icono
  de aviso (círculo con «!» en rojo/naranja error), título Display [MAYÚS], cuerpo 15 gris, dos botones en fila:
  «Cancelar» (secundario con borde) y «Eliminar» (relleno color error, naranja-rojo).
- **Textos**: «¿Eliminar este objetivo?» · «Perderás el objetivo y todo su progreso. No se puede deshacer.» ·
  «Cancelar» · «Eliminar».
- **Interacción**: «Eliminar» → borra y la fila desaparece del historial. «Cancelar» → cierra.
- **Datos**: `DELETE /api/metrics/strength/goals/{goalId}` → 204 (`MET_GOAL_NOT_FOUND` si no existe). Después,
  recargar objetivo e historial. Si se borra el **activo**, ya no hay objetivo (la tarjeta pasa a un estado sin
  objetivo no dibujado; P13).
- **Notas del Figma**: QUÉ OCURRE «Diálogo de confirmación.» · «Desaparece del historial.»
- **Android**: Dialog del DS (Material con identidad HitBosss; hoy `HitPopup`).

## MTS-20.1 — Hoja «Nuevo registro»

- **Referencia**: F20 r0c1/r1c1, marcos x 1030 (vacía, Press banca) y 1540 (rellena, Sentadilla).
- **Estructura** (hoja modal alta sobre Fuerza atenuada, padding 16):
  1. Sheet Header «Nuevo registro» [MAYÚS] + «Cerrar».
  2. Etiqueta «Ejercicio» [MAYÚS] + campo selector con borde 358 × 48 y chevron (abre MTS-15.2).
  3. Caja gris (surface secundaria) 358 × ≈58, radio ≈12: izquierda «Peso total» [MAYÚS] 12 + «Discos + barra» 14
     gris; derecha el total en Display ≈26 + `KG` 14, o un guion largo «—» si no hay discos.
  4. Dos campos en fila (≈173 cada uno, separación 12): «Discos (KG)» con placeholder «Ej. 160»; «Barra (KG)» con
     valor por defecto `20`.
  5. Etiqueta «Fecha» + campo con la fecha (`15/06/2026`).
  6. Aviso (Alert del DS, variante info: fondo azul muy claro, radio ≈12, icono «i» negro relleno): título
     «Es un registro, no un Hit» bold 14 + cuerpo 14 gris.
  7. Botón primario **rojo** «Guardar registro» [MAYÚS], 358 × 44.
- **Textos**: «Nuevo registro» · «Cerrar» · «Ejercicio» · `{ejercicio}` · «Peso total» · «Discos + barra» · «—» ·
  «KG» · «Discos (KG)» · «Ej. 160» · «Barra (KG)» · «20» · «Fecha» · `{dd/MM/yyyy}` · «Es un registro, no un Hit» ·
  «Suma a tu progreso, pero no entra en el ranking. Para competir, sube un Hit con vídeo.» · «Guardar registro».
  En imperial, «(LBS)» y la barra por defecto en libras (P26).
- **Estados**: vacía (total «—») y rellena (`160` + `20` → `180 KG`). Sin dibujar: error de validación, guardando,
  error al guardar. **No hay repeticiones** ni ningún otro campo.
- **Interacción**: el ejercicio viene preseleccionado con el de la pantalla y se puede cambiar. El total se
  recalcula al escribir. Fecha: por defecto hoy (Ranking F11: «la fecha de hoy»); selector de fecha no dibujado
  (P25). «Guardar registro» → guarda y abre MTS-20.2.
- **Datos**: `POST /api/metrics/strength/{exercise}/trainings` body
  `{ "load": [{ "type": "plates", "weight": 160 }, { "type": "bar", "weight": 20 }], "unit": "metric", "performedAt": <Unix s> }`
  (P14; el servidor acepta pesos ≥ 0 y total > 0; se propone no enviar entradas de peso 0, como guarda
  `hit.load` según D7). Respuesta **201 `{success: true}`** (sin id; H8). El
  servidor guarda **solo el total** (`strength_log.lift_kg`, D19; H6). Errores: `RANK_LOAD_INVALID` (desglose no
  válido), `MET_WEIGHT_INVALID`, `MET_EXERCISE_NOT_TRACKABLE`, `UNIT_INVALID`. Analítica: evento
  `training_saved` (Firebase, P19). Tras guardar: `RefreshCoordinator.invalidateMetrics()`.
  Validación propuesta (la del servidor): discos y barra ≥ 0, total > 0.
- **Notas del Figma**: F20 «Desde Progreso > Fuerza, el usuario anota un levantamiento sin vídeo. Es la misma hoja
  y el mismo resultado que «Guardar como registro» en Subir Hit.» QUÉ OCURRE «La hoja «Nuevo registro» se abre
  desde Progreso > Fuerza, con el botón «Añadir registro».» · «Peso total (discos + barra) se calcula solo. El
  usuario escribe los discos; la barra viene a 20 KG.» · «Con los datos válidos, «Guardar registro» guarda el
  levantamiento sin vídeo.»
- **Android**: teclado numérico decimal; el campo de fecha abre el DatePicker de Material con estilo del DS.

## MTS-20.2 — Modal «Registro guardado»

- **Referencia**: F20 r0c2/r1c2, marco x 2050. Es el mismo modal de Ranking F11–F13 (`upload.md`).
- **Estructura**: hoja modal con grabber, enlace «Editar» [MAYÚS] subrayado arriba a la derecha (no hay «Cerrar»);
  icono de éxito (check en círculo verde sobre disco verde muy claro, ≈36); título «Registro guardado» [MAYÚS]
  Display ≈24 centrado; subtítulo `{ejercicio} · {d MMM yyyy}` 16 gris centrado; Tag verde «Nueva marca personal ·
  +{n} KG» [MAYÚS]; tres filas con divisor (≈39 de alto): etiqueta [MAYÚS] 14 gris a la izquierda y valor Display
  18 + `KG` a la derecha (el total en **rojo** primary); caja gris (radio ≈12) con «Es un registro, no un Hit»
  bold 14 + cuerpo 14 gris; botón primario **negro** «Ver en mi progreso» 358 × 44; botón secundario con borde
  «Convertir en Hit» 358 × 44.
- **Textos**: «Editar» · «Registro guardado» · `{ejercicio} · {d MMM yyyy}` (`Sentadilla · 30 jun 2026`) ·
  `Nueva marca personal · +{n} KG` · «Peso discos» `{n} KG` · «Peso barra» `{n} KG` · «Peso total» `{n} KG` ·
  «Es un registro, no un Hit» · «Suma a tu progreso, pero no entra en el ranking. Para competir, añade un vídeo y
  conviértelo en Hit.» · «Ver en mi progreso» · «Convertir en Hit».
  Otras etiquetas según Ranking F11 (Diseño): «Etiqueta: Marca personal, Igualada, Inferior (sin etiqueta) o
  Primer registro.» — sus textos exactos los fija `upload.md`.
- **Interacción**: «Editar» → MTS-22.1 con este registro (Ranking F12: «Abre la hoja «Editar registro» con los
  datos del registro recién creado (record_id).»): discos, barra y fecha, la misma hoja y lógica que MTS-22.3 (F15.52;
  si falla, el error va en la hoja). «Ver en mi progreso» → cierra y deja Fuerza en el ejercicio del
  registro (P20). «Convertir en Hit» → cierra y abre Subir Hit con ejercicio, discos y barra (Ranking F13).
- **Datos**: desglose y total = lo enviado. La etiqueta compara el total con la **mejor marca previa** del
  ejercicio (Hits y registros): la app la obtiene antes de guardar con `GET .../{exercise}/evolution?range=all`
  (máximo) — el POST no la devuelve (H8). Para «Editar» hace falta el id del registro creado (H8).
- **Notas del Figma**: QUÉ OCURRE «Se muestra el modal «Registro guardado» con el desglose.» Ranking F11
  (Desarrollo): «La marca se compara con el mejor peso total del usuario en ese ejercicio (Hits y registros). El
  registro aparece en la gráfica con la leyenda «Registro».» Ranking F13 (Desarrollo): «El Hit se vincula al
  registro existente (record_id): al subirlo no se duplica el punto en la gráfica, el registro pasa a ser Hit.»
  (H9).

## MTS-21.1 — Menú ⋯ de una fila de registro

- **Referencia**: F21 r0c1 (marco x 1030, y ≈420–545), igual en F22 r0c1 y F23 r0c1.
- **Estructura**: menú flotante blanco (≈218 de ancho, radio ≈12, sombra) anclado bajo el ⋯ de la fila, alineado
  a la derecha de la tarjeta. Tres opciones de ≈45 de alto con icono 20 + texto cuerpo 16 medio: ojo «Ver
  registro», lápiz «Editar», papelera **roja** + texto **rojo** «Eliminar».
- **Textos**: «Ver registro» · «Editar» · «Eliminar».
- **Interacción**: cada opción abre MTS-21.2, MTS-22.1 o MTS-23.1. Tocar fuera cierra.
- **Notas del Figma**: QUÉ OCURRE «El menú ofrece Ver registro, Editar y Eliminar.» · «Eliminar va en rojo, con
  icono rojo.» F21 r1c0: «(todas, también las que tienen Hit)» → qué hacen estas opciones en una fila Hit: P18.
- **Android**: `DropdownMenu` con estilo del DS e iconos Material Symbols (visibility, edit, delete).

## MTS-21.2 — Hoja «Registro» (solo consulta)

- **Referencia**: F21 r0c2/r1c1–r1c2, marco x 1540.
- **Estructura**: hoja modal: grabber; «Cerrar» [MAYÚS] subrayado arriba a la derecha; título «Registro» [MAYÚS]
  Display ≈24 alineado a la izquierda; subtítulo `{ejercicio} · {d MMM yyyy}` 16 gris; tres filas con divisor
  como en MTS-20.2 («Peso discos», «Peso barra», «Peso total» con el total en rojo).
- **Textos**: «Cerrar» · «Registro» · `{ejercicio} · {d MMM yyyy}` · «Peso discos» · «Peso barra» · «Peso total» ·
  `{n} KG`.
- **Interacción**: «Cerrar» → vuelve a la lista sin cambios.
- **Datos**: total = `weight.value` de la evolución. Discos y barra: `load` de `GET
  /api/metrics/strength/{exercise}/trainings?range=all` (F6.7 del API; la evolución no lo trae), unido por `trainingId`
  (F15.48). Si esa lista falla, el desglose viene vacío o no suma el total, o en una fila Hit, solo «Peso total».
- **Notas del Figma**: F21 «Desde la lista de registros, el botón ⋯ ofrece «Ver registro». Abre una hoja de
  consulta con el desglose (discos, barra y total). Para modificarlo, se usa «Editar» en el menú ⋯.» QUÉ OCURRE
  «Hoja de solo consulta: desglose de discos, barra y peso total. «Cerrar» arriba a la derecha.» · «Al cerrar se
  vuelve a la lista, sin cambios.» (la última pantalla de F21 muestra 182,5 KG: copia de F22, P19).

## MTS-22.1 — Hoja «Editar registro» y toast

- **Referencia**: F22 r0c1–r0c2 (marco x 1540, hoja), r1c2 (marco x 2050, resultado y toast).
- **Estructura**: igual que MTS-20.1 con los datos ya rellenos y el callout de otro texto: Sheet Header «Editar
  registro» + «Cerrar»; «Ejercicio» (campo con chevron, `Sentadilla`); caja «Peso total / Discos + barra» con el
  total recalculado (`182,5 KG`); «Discos (KG)» `162,5` · «Barra (KG)» `20`; «Fecha» `30/06/2026`; aviso info
  «Sigue siendo un registro» + cuerpo; botón primario rojo «Guardar cambios». Tras guardar: Toast del DS de éxito
  (fondo negro, barra verde a la izquierda, check blanco, texto blanco bold 14; ≈358 × 50) en la parte baja de
  la pantalla.
- **Textos**: «Editar registro» · «Cerrar» · «Ejercicio» · «Peso total» · «Discos + barra» · «Discos (KG)» ·
  «Barra (KG)» · «Fecha» · «Sigue siendo un registro» · «Si cambias los pesos, se actualiza tu gráfica. No afecta
  al ranking.» · «Guardar cambios» · toast «Registro actualizado».
- **Interacción**: «Guardar cambios» → cierra, la fila y la gráfica se actualizan (`182,5 KG`, variación `+7,5 KG`)
  y sale el toast. Cambiar el ejercicio: P17.
- **Datos**: `PATCH /api/metrics/strength/trainings/{trainingId}` body `{weight, load, unit, performedAt?}` (F6.7 del
  API: `load` manda sobre `weight`; con solo `weight` el API vuelve al desglose por defecto) → `{id, weight, load,
  performedAt}`. El ejercicio no se cambia (H7, B20). La hoja (F15.48) se precarga con el `load` de la lista de
  registros; si no se conoce (la lista falló, vacío o no suma el total), «Editar» vuelve a pedir la lista y, si sigue
  sin saberse, Toast de error y no se abre (nunca se parte del desglose por defecto). Solo se redondea el campo que se
  cambia; el otro manda su valor original (cambiar solo la fecha no cambia los pesos). «Guardar cambios» con total > 0
  y discos ≥ 0 (vale un registro solo de barra) y sin pasar el tope del Hit. Errores: `MET_WEIGHT_INVALID`,
  `MET_TRAINING_NOT_FOUND`, `MET_TRAINING_ID_INVALID`, `RANK_LOAD_INVALID`.
- **Notas del Figma**: F22 «Desde la lista de registros de Progreso > Fuerza, el botón ⋯ abre el menú con Ver
  registro, Editar y Eliminar. Editar abre la hoja «Editar registro» con discos, barra y total.» QUÉ OCURRE «Hoja
  «Editar registro» con ejercicio, discos, barra, peso total y fecha ya rellenos. El usuario cambia los discos a
  162,5 KG y el total se recalcula a 182,5 KG.» · «El registro se actualiza en la lista (182,5 KG) y en la
  gráfica. Toast de confirmación.»

## MTS-23.1 — Diálogo «¿Eliminar este registro?» y toast

- **Referencia**: F23 r0c1 (marco x 1540, diálogo) y r0c2/r1c2 (marco x 2050, resultado y toast).
- **Estructura**: Dialog del DS como MTS-19.2. Tras eliminar, la fila desaparece y sale el Toast de éxito.
- **Textos**: «¿Eliminar este registro?» · `Se eliminará el registro del {d MMM yyyy} ({n} KG). No se puede
  deshacer.` · «Cancelar» · «Eliminar» · toast «Registro eliminado».
- **Datos**: `DELETE /api/metrics/strength/trainings/{trainingId}` → 204 (`MET_TRAINING_NOT_FOUND`). Recargar
  evolución, objetivo (su `current` puede bajar) y stats.
- **Notas del Figma**: F23 «… Eliminar pide confirmación antes de borrar.» QUÉ OCURRE «Diálogo de confirmación.
  La acción no se puede deshacer.» · «El registro desaparece de la lista y de la gráfica. Toast de confirmación.»

---

## Relación con v2

- `GET /api/v2/users/{id}/progress` (primera y mejor marca por ejercicio, HITs + entrenamientos): **ninguna
  pantalla de Fuerza lo necesita**. «Mejora acumulada» ya llega de `/stats`. Solo serviría para elegir el
  ejercicio por defecto (el primero con datos) si se decide así (P24); hoy es de Perfil › Progreso.
- Fuerza sí usaría v2 para el **próximo rival** y, opcionalmente, para el **porcentaje de ranking**
  (`GET /api/v2/ranking/{sport}/{exercise}`), y `GET /api/v2/hits/{hitId}` para «Ver registro» de una fila Hit.
- «Convertir en Hit» usa el flujo v2 de subida (`POST /api/v2/hits` …), ver `upload.md`.

## Huecos frente al API

| # | Hueco | Propuesta |
|---|---|---|
| H1 | **Próximo rival**: Métricas no lo da. Hoy Android descarga el ranking v1 entero del deporte y lo calcula en el móvil. | App: 2 llamadas a `GET /v2/ranking/{sport}/{exercise}` (vista D4) como en la tabla de MTS-15.1. Si escala mal o se quiere en una: añadir `nextRival` a `/stats` (v1) o a v2. |
| H2 | **Porcentaje de ranking**: la API da % de usuarios **superados** (`rankingPercentage` = 92); el Figma pinta el **top** (`8 %`) y el texto dice «por delante del 92 %». Con el #1 la API da 100 → «0 %». | Mostrar `top% = ceil(me.position / total × 100)` de v2 (misma vista que el rival, coherente con `#posición`) y en la hoja `{p} = 100 − top%`. O `100 − rankingPercentage` si no se usa v2 (el #1 saldría 0 %). Decidir. |
| H3 | **Ventaja comunidad**: el servidor resta la media de **todos** los mejores HITs del ejercicio; el texto dice «de tu nivel, género y peso corporal». | Cambiar el cálculo (filtrar por nivel, género y peso) o el texto. Decidir con producto. |
| H4 | **Ritmo de progreso**: el servidor hace la regresión con **todas** las marcas; el texto dice «últimos 6 meses». | Filtrar a 6 meses en `getStrengthStats` o cambiar el texto. |
| H5 | **Fecha límite del objetivo**: la hoja la pide; la API (`strength_goal`) no tiene ese campo y ninguna pantalla la muestra. | Quitar el campo, o añadir `deadline` (BBDD + POST/GET + dónde se pinta). |
| H6 | **Desglose de un registro**: «Ver registro» y «Editar registro» muestran discos y barra, pero D19 guarda solo el total («Ninguna pantalla usa el desglose de un entrenamiento» — el Figma lo contradice). Los registros 3.x solo tienen total. | Guardar `strength_log.load jsonb` (como `hit.load`) y devolverlo en `evolution`/`trainings`; registros antiguos sin desglose → mostrar solo «Peso total» (o barra 20 + discos el resto, como los HITs antiguos, P12). Revisar D19. |
| H7 | **Editar registro**: `PATCH /strength/trainings/{id}` solo acepta `weight` (+ `performedAt`); no `load`, no cambio de ejercicio. | Aceptar `load` (igual que el POST) y decidir el cambio de ejercicio (P17). |
| H8 | **POST de registro** responde `{success: true}`: sin id (lo necesita «Editar» del modal, «record_id» en Ranking F12) ni mejor marca previa (etiqueta «Nueva marca personal · +7,5 KG»). | Responder 201 `{ id, weight, load, performedAt, previousBest }`. Mientras tanto: la app pide la evolución antes (mejor previa) y después (busca el registro nuevo). |
| H9 | **Convertir en Hit** debe «vincular» el Hit al registro para no duplicar el punto (Ranking F13). `POST /v2/hits` no tiene campo para ello. | Añadir `trainingId` opcional a `POST /v2/hits` (al publicar, se borra el `strength_log`) o que la app borre el registro tras publicar. Decidir. |
| H10 | **Periodos de la evolución**: la API solo filtra desde «hoy − rango» (`week|month|3m|6m|1y|all`), sin `from/to`; la pantalla navega por periodos pasados. | App: `range=all` y filtrar en el móvil (como hoy). Si crece el volumen, añadir `from`/`to`. |
| H11 | **Semana actual / pasada** y su variación: no hay endpoint para Fuerza (sí para Físico: `body-composition/trend`). | Cálculo en la app desde la evolución, con la fórmula que se decida (P9). |
| H12 | **Fecha de los Hits en la evolución**: v1 usa `hit.created_at` (publicación); v2 define `performedAt = recorded_at ?? created_at` (D5) y Progreso v2 usa esa. Un Hit grabado ayer y publicado hoy cae en días distintos según la pantalla. | Usar `COALESCE(recorded_at, created_at)` en `getUserExerciseEvolution` y `getUserExerciseMarks`. |
| H13 | **Hits ocultos**: la evolución y las stats los excluyen; `/v2/users/{id}/progress` los incluye para el dueño. | Alinear (probablemente incluirlos para el dueño en Métricas). |
| H14 | **StreetHit** (Dominada, Muscle-up, Fondo) en «Elige el ejercicio»: no existen en la API (StreetHit es «Después» en el plan). | No mostrarlos en la 4.0. |

## Preguntas y contradicciones del Figma

1. **Vacío**: el selector dice «Press banca» y el texto «Sube tu primer Hit de Sentadilla…» (F15 r0c2). Se asume
   `{ejercicio}` = el elegido.
2. **Vacío sin acción**: QUÉ OCURRE «Lleva directo a subir uno.» pero no hay botón ni enlace (F15 r0c2/r1c2). Y sin
   «Añadir registro», quien no tiene datos no puede anotar un registro desde Progreso. ¿Botón «Subir Hit»,
   «Añadir registro», ambos?
3. **Carruseles**: a la derecha de «Tu objetivo» y de «Evolución» asoma una segunda tarjeta (F15 r0c0, F17 r0c0,
   F19 r0c2) cuyo contenido no se dibuja nunca. ¿Hay más de un objetivo/estadística por ejercicio o es un resto
   del diseño de Físico (que sí tiene carrusel con indicador de página)?
4. **Título del detalle**: «Evolución · Press banca» (F17 r0c1) vs «Evolución de fuerza» (F21–F23 r0c0).
5. **Datos del detalle**: F17 pinta «Media 70,4 KG», leyenda «Peso», eje 60–80 y variaciones negativas en verde (es
   el detalle de peso corporal copiado); F21–F23 dicen «Mejor marca 180KG» y «Registros 12». Se asume «Mejor
   marca». ¿«Registros» cuenta también los Hits?
6. **Gráfica del detalle**: roja con puntos (F17) vs relleno azul sin línea y leyenda «Registro» azul (F21–F23);
   ninguna incluye «Hit» en la leyenda, a diferencia de la tarjeta (Registro · Hit · Objetivo).
7. **Rangos del detalle**: Semana, 6 meses y Año no están dibujados para Fuerza; en Físico (F10) 6 meses y Año
   repiten el eje X `1…30`. ¿Qué eje X y qué agregación (un punto por día, por semana, por mes)?
8. **Gráfica de la tarjeta**: el rombo del Hit (J) queda por encima de la línea (F17 r0c0). ¿La línea une solo
   registros, o todos los puntos (como hoy) y es imprecisión del dibujo?
9. **Semana actual / pasada**: `125` = mejor marca de la semana, no la media de mejores por día que usa hoy la app;
   sus iconos «i» no tienen texto (las «cinco explicaciones» de F16 no los incluyen); no hay frase para bajada o
   igualdad («Has bajado…» no existe en el Figma); la pestaña «Mes» de la tarjeta no está dibujada (¿«Mes actual /
   Mes pasado»?).
10. **Porcentaje de ranking**: dato `8 %` con explicación «por delante del 92 %» (F16). Ver H2. ¿Qué se muestra
    siendo el #1 o sin Hit en el ejercicio?
11. **Próximo rival**: sin estados para #1, sin Hit en el ejercicio, rival con cuenta borrada; ¿tocarlo abre su
    perfil (hoy sí)? El avatar sin foto lleva iniciales «JL»; la regla actual de la app es el icono «S» (ver DS
    Avatar). ¿Con qué filtros (todos los géneros, mundo, por kilos = D4)?
12. **Objetivos**: no hay estado «sin objetivo» en Fuerza (Físico F03 dibuja un vacío de pantalla completa «Sin
    objetivos»), ni «objetivo conseguido», ni Tag para archivado **no** conseguido; la fecha límite no se muestra
    en ningún sitio (H5).
13. **Eliminar objetivo** (F19): se toca la papelera de «135 KG · En curso» pero desaparece «125 KG · Conseguido», y
    la tarjeta sigue mostrando 125/135. ¿Se puede borrar el activo y qué muestra la tarjeta después?
14. **Botones de guardar**: «Guardar objetivo» y «Guardar registro» se dibujan rojos (activos) con el campo vacío,
    pero las notas dicen que se activan con datos válidos (F18 r0c1, F20 r0c1). Se propone deshabilitado hasta
    que sea válido.
15. **Placeholder «Ej. 75»** en el objetivo de Press banca (viene de peso corporal, F18 r0c1).
16. **Ver/Editar registro con desglose** contradice D19 (H6).
17. **Editar registro**: el campo «Ejercicio» tiene chevron (F22 r0c1). ¿Se puede cambiar el ejercicio de un
    registro? La API no lo permite (H7).
18. **Filas Hit en la lista**: «todas, también las que tienen Hit» llevan ⋯ (F21 r1c0), pero no se dibuja cómo se
    distingue una fila Hit ni qué hacen «Editar» y «Eliminar» en ella (¿editar/borrar el Hit con v2, que cambia el
    ranking?).
19. F21 r0c2 (tras «Cerrar», «sin cambios») muestra la primera fila con `+7,5 KG 182,5 KG`: copia del resultado de
    F22.
20. **«Ver en mi progreso»** abierto desde Progreso (F20): ¿solo cierra, o cambia el selector al ejercicio del
    registro (Sentadilla) y baja a Estadísticas?
21. **Título «Progreso» al hacer scroll**: fijo en F16/F17, desaparece en F20 r0c0.
22. **Selector de ejercicio**: es un campo con borde y texto regular, no el Exercise Selector del DS (nombre en
    Display + flecha). ¿Variante nueva del DS o se usa el Exercise Selector?
23. **Deportes y ejercicios** del selector: «Powerhit / Crosshit / Streethit» y 3 ejercicios StreetHit (H14).
24. **Ejercicio por defecto** al entrar: el Figma muestra Press banca; hoy la app abre Sentadilla. ¿Último elegido,
    primero con datos o fijo?
25. **Fecha del registro**: sin selector dibujado; ¿se permiten fechas futuras? (el servidor no lo impide). Formato
    de campo `dd/MM/yyyy`.
26. **Imperial**: «la barra viene a 20 KG» y las explicaciones hablan de «kilos». ¿Barra por defecto 45 lbs (o
    20 kg convertidos) y textos con «libras»? (coordinar con `upload.md`).
27. **Variación negativa** en la lista de registros: color no dibujado en Fuerza (Stat del DS: error).
    **Resuelto (F15.42, decisión de José)**: sin rojo. Tarjeta «Evolución» y lista con la misma regla que Físico
    (`TrendRule`): verde si el cambio acerca al objetivo activo del ejercicio, gris (`content/secondary`) si aleja o no
    cambia; sin objetivo, subir = verde y bajar = gris. La barra de «Tu objetivo» va en `bg/brand` (no `content/brand`,
    rosa en oscuro).
28. **Índice**: anuncia el flujo «20 · Invitado y estados» (cargando, sin conexión, error al cargar) que no existe
    como PDF; además numera los flujos de Fuerza 13–20 (los ficheros son 15–23) y no lista 21–23. Error y sin
    conexión de Fuerza quedan sin diseño: se propone el Empty State de error del DS en la zona de módulos (con
    «Reintentar») y Toast de error para acciones fallidas. No hay modo invitado (P3).
29. **Tab Bar** con «Comunidad» en todos los marcos, pero P2 saca Comunidad de la 4.0 (barra de 3 pestañas). Lo
    resuelve `ds-navigation-feedback.md`/navegación.

## Código Android actual

| Fichero | Qué hay | Qué se hace |
|---|---|---|
| `presentation/feature/metrics/StrengthMetricsViewModel.kt` | Estado de Fuerza: stats, evolución `all`, objetivo, historial, mejores (`/bests`), perfil y rankings v1 de los dos deportes (para el rival), CRUD de entrenos con `weight`, `RefreshCoordinator`. | **Se adapta**: se mantiene la carga por ejercicio y la invalidación. Fuera `getUserProfile` (participations) y los rankings v1 completos: rival y top% con v2 (H1, H2). Registros con `load`, fecha elegida, estado de las hojas (nuevo, guardado con etiqueta, editar, ver), toasts, skeleton al cambiar de ejercicio, vacío. |
| `presentation/feature/metrics/StrengthMetricsScreen.kt` | UI actual de Fuerza (selector gris, `GoalCard` compartida con Físico, 4 `StatTile` con «Usuarios superados», rival, `StrengthEvolutionCard` con línea de comunidad, `ExercisePickerSheet`, `EditTrainingSheet` desde la gráfica, popups de info). | **UI se rehace** con el DS y las piezas de arriba. Se reaprovecha la lógica pura (mejor marca por día, ventanas Semana/Mes, Semana actual/pasada) sacándola a funciones testeables. Se elimina: línea «Comunidad», editar tocando la gráfica (pasa a la lista ⋯ del detalle), `EditTrainingSheet`, `ExercisePickerSheet` (sustituida por la hoja del DS). |
| `presentation/feature/metrics/StrengthDetailScreen.kt` | Detalle con chips 1M/3M/6M/1A/Todo, gráfica entreno + HIT (tocar HIT abre su vídeo), sin lista. | **Se rehace**: Segmented Semana/Mes/6 meses/Año, navegación de periodo, Stat «Mejor marca»/«Registros», lista de registros con menú ⋯ y hojas Ver/Editar/Eliminar. Abrir el vídeo al tocar un Hit no está en el Figma (decidir si se conserva). |
| `presentation/feature/metrics/MetricsUi.kt` | `MetricsSectionLabel`, `MetricsCard`, `MetricsSegmented`, `InfoIcon`, `StatTile`, `PagerDots`, `BmiSlider` (compartidos con Físico). | **Se sustituye** por componentes del DS (Section Header, Card, Segmented Control, Stat, Page Indicator); se borra cuando Físico también migre. |
| `presentation/designsystem/components/LineChart.kt` | Gráfica Canvas: series con marcadores círculo/rombo, relleno, línea de objetivo, toque al punto más cercano. | **Se reutiliza y adapta** a `HbLineChart`: halo del punto resaltado, rejilla de 4 líneas con paso redondo, colores por token (claro/oscuro), leyenda del DS. |
| `presentation/feature/metrics/MetricsScreen.kt` | Contenedor Progreso (pestañas Físico/Fuerza) y `GoalCard`/`GoalHistoryRow` compartidas. | Se adapta al Header + Segmented del DS; `GoalCard` se rehace (`HbStrengthGoalCard`, Tags «En curso»/«Conseguido», papelera roja). |
| `data/repository/MetricsRepositoryImpl.kt`, `domain/repository/MetricsRepository.kt` | Llamadas v1 de Métricas. | **Se reutilizan**. Cambia `createTraining(exercise, load, performedAt, unit)` (y devolver el registro cuando H8 exista); `updateTraining` con `load` cuando H7 exista. El rival y el top% van por el repositorio de ranking v2. |
| `data/remote/HitbosssApi.kt`, `data/remote/dto/MetricsDtos.kt` | Endpoints y DTOs v1. | `CreateTrainingRequestDto`: `weight` opcional + `load: List<LoadInputDto>?` (el `LoadInput` de v2). `TrainingEntryDto` sin `id` (el GET `trainings` sí lo devuelve). `StrengthStatsDto` se mantiene. |
| `domain/model/Metrics.kt` | `StrengthStats`, `StrengthMark`, `MetricGoal`, `GoalHistoryEntry`. | Se reutilizan; `StrengthMark` gana `load` cuando la API lo dé (H6); `MetricGoal` gana `deadline` si se decide (H5). |
| `res/values*/strings.xml` | `metrics_surpassed` («Usuarios superados»), `*_info` con los textos 3.x, `metrics_no_rival`, `metrics_strength_week_info`, `metrics_legend_community`. | Textos nuevos del Figma (lista arriba); «Usuarios superados» → «Porcentaje de ranking»; fuera la leyenda «Comunidad». El inglés no está en el Figma (se traduce aparte, como en `android-localization`). |
| `presentation/navigation` (`Routes.METRIC_DETAIL = "metric_detail/{type}"`) | Detalle de Físico o Fuerza según `type`. | Se mantiene la ruta para el detalle de Fuerza. |
