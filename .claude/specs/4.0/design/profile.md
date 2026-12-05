# Diseño 4.0 — Perfil y compartir

> Fuente: `Scope-ref/Perfil` (Flujos 01–09), `Scope-ref/Animaciones` (Animaciones · Compartir Hit, Documentación ·
> Compartir Hit, Storyboard · Compartir Hit), `Scope-ref/Indice/Área · Perfil`.
> Cruzado además con: Design System (Ficha de estadísticas, Visor · Foto de perfil, Toast, Header, Segmented Control,
> Avatar, Empty State · Fantasma), `Tutoriales/Tutorial 02 · Perfil`, `Ranking/Flujo 03, 06, 07`, `Ajustes/Flujo 01`.
> API: hitbosss-api `.claude/specs/4.0/02-contract-v2.md`, `00-decisions.md`, `sources.md` §A–§B,
> `src/docs/openapi-v2.yaml`; v1 que sigue: `app/.../data/remote/HitbosssApi.kt`.
> Leído entero (text.md + overview + todas las teselas no vacías + zooms del header, la ficha, el cromo y el storyboard).
> Última revisión: 2026-11-17.
> **Puesta al día (F15.10, 2026-11-29)** con el Figma del 2026-11-28 (`figma-2026-11-28.md`) y con F13.2, F15.2–F15.4
> y F15.7: numeración nueva (abajo), flujos nuevos PRF-N04 (abrir un enlace), PRF-N11–N13 (archivar, editar el inicio,
> eliminar), componente «Menú · Hit» (C10) y la página Sharering (SHR, hecha en F15.13).

## Resumen

El Perfil es la **ficha del competidor**. La misma ficha sirve para el perfil propio (pestaña Perfil del Tab Bar) y el
de otro competidor (se abre desde el Ranking, desde «Ver perfil» del visor de un Hit o desde un enlace
`hitbosss://profile/<id>`, el que redirige el enlace del API; F15.18). Cambian las acciones de la cabecera y el contenido de Resumen (propio: Mejores marcas;
ajeno: Cara a cara). Nota DISEÑO del Figma (Flujo 06): «Mi perfil y el de otro competidor usan la misma ficha;
cambian las acciones y aparece el cara a cara».

Estructura común: cabecera oscura (foto, usuario, país · género, redes, peso/altura/edad) + pestañas
**Resumen · Hits · Progreso** + contenido.

- **Perfil propio**: compartir (hoja con el **cromo**: imagen 1080×1920 que se guarda o se publica), editar perfil
  (lápiz → Ajustes · Editar perfil) y Ajustes (engranaje).
- **Perfil de otro**: volver, tres puntos → Opciones del perfil (Compartir perfil = solo enlace, sin cromo; Denunciar
  perfil con motivo), tocar la foto → visor a pantalla completa.
- **Compartir un Hit**: no es una pantalla; es un **vídeo** 1080×1920 que la app genera desde un Hit (vídeo + cabecera
  → flash → tarjeta de resultado → cierre de marca) y que se comparte con la hoja del sistema (§ANI-SH).
  **Cambia con el Figma del 2026-11-28** (página Sharering): pasa a ser una hoja «Compartir Hit» con varios formatos
  de vídeo e imagen (§SHR). Entra en la 4.0.0 (D8) con **F15.13** (hecha: a–d).

### Qué dibuja el Figma frente a lo que entra en la 4.0.0

| Elemento | Figma | Plan / decisiones | API v2 | Consecuencia |
|---|---|---|---|---|
| Resumen, Hits, Progreso | Sí | Entra (sources §A) | Sí | Se construye |
| Disciplina **StreetHIT** (Dominada, Muscle-up, Fondo) | En todas las pantallas | «Después» (sources §A, fila Ranking) | **No existe**: `Sport = powerlifting \| crossfit` | Pregunta Q1 |
| **Ranking global** (celda «#7 de 18.492» y pantalla PRF-05) | Sí | «Después: Ranking global (4.1)» | **No hay endpoint** | Pregunta Q2 |
| **Cara a cara** (perfil de otro) | Sí | «Después: cara a cara (4.1)» | Calculable con dos `GET /v2/users/{id}` salvo los puestos | Pregunta Q3 |
| Gestionar Hits propios (ocultar, editar, borrar) | ~~No dibujado~~ → **dibujado en el Figma del 2026-11-28** (Flujos 11–13) | Entra («gestionar Hits propios») | `PATCH …/visibility`, `PATCH /v2/hits/{id}`, `POST …/video`, `DELETE` | PRF-N11–N13 (F15.3, F15.4) |
| Hits ocultos | ~~No dibujado~~ → **Hits archivados** (Ajustes · Flujo 09) | Entra en Ajustes (P18) | `GET /v2/hits/hidden` | `settings.md` SET-N09 (F15.4) |
| Enlace de perfil no disponible / sin conexión | **Nuevo** (Flujo 04, 2026-11-28) | — | `by-username` | PRF-N04 (F15.7) |
| Pestaña Comunidad en el Tab Bar | Dibujada (4 pestañas) | Sale (P2): Tab Bar de 3 | — | Se quita; Tab Bar = Ranking · Progreso · Perfil |
| «Invitado y estados» (Índice, flujo 08) | El Índice lo anuncia; **no hay PDF** | No hay invitado (P3) | — | Sin pantalla de invitado; estados del perfil propio sin dibujar (Q6) |

### Navegación

```mermaid
flowchart LR
  TB[Tab Bar · Perfil] --> P[PRF-01 Mi ficha]
  P -->|icono compartir| SC[PRF-03.1 Hoja Compartir perfil · cromo]
  SC -->|Más| SYS[Hoja de compartir del sistema]
  P -->|lápiz| SET1[Ajustes · Editar perfil · settings.md]
  P -->|engranaje| SET[PRF-04 → Ajustes · settings.md]
  P -->|celda Ranking global| RG[PRF-05 Ranking global]
  RG -->|fila| HV[Ver Hit · carrusel del competidor]
  HV -->|Ver perfil| O[PRF-06 Perfil de otro]
  R[Ranking · ranking.md] -->|fila| O
  LNK[enlace del API · hitbosss://profile/id] --> O
  O -->|foto| F[PRF-08 Visor de foto]
  O -->|tres puntos| OP[PRF-09.1 Opciones del perfil]
  OP --> SH[PRF-09.4 Compartir perfil · solo enlace]
  OP --> REP[PRF-09.2 Denunciar perfil]
  P -->|miniatura de Hit| HV
  P -->|mantener pulsada una miniatura| MH[C10 Menú · Hit]
  HV -->|⋯ en tu Hit| MH
  MH -->|Editar inicio| ES[PRF-N12 Revisar Hit · Guardar cambios]
  MH -->|Archivar| AR[PRF-N11.3 Toast Hit archivado · Deshacer]
  MH -->|Eliminar| DEL[PRF-N13.2 ¿Eliminar este Hit?]
  LNK -->|no disponible / sin conexión| LU[PRF-N04.2 / 04.7 Enlace no disponible]
  HV -->|Compartir| VID[SHR Hoja «Compartir Hit» → destinos · F15.13]
```

### Numeración del Figma del 2026-11-28

El Figma nuevo mete **Flujo 04 · Abrir un enlace de perfil** y corre los demás: las antiguas 04–09 pasan a 05–10, y
11–13 son nuevas. **Los ids de esta spec no cambian** (los citan tareas, STATUS, tests y código); los flujos nuevos
llevan el prefijo `PRF-N` y el número del Figma.

| Figma 2026-11-28 | Id en esta spec |
|---|---|
| 01 · Leer mi ficha · 02 · Mi progreso · 03 · Compartir perfil | PRF-01.x · PRF-02.1 · PRF-03.x (sin cambio) |
| 04 · Abrir un enlace de perfil (04.1–04.7) | **PRF-N04** (nuevo) |
| 05 · Ir a Ajustes | PRF-04.1 |
| 06 · Ranking global | PRF-05.x |
| 07 · Perfil de otro competidor | PRF-06.x |
| 08 · Progreso de otro competidor | PRF-07.1 |
| 09 · Ver la foto de un competidor | PRF-08.1 |
| 10 · Opciones del perfil de otro competidor | PRF-09.x |
| 11 · Archivar un Hit (11.1–11.3) | **PRF-N11** (nuevo) |
| 12 · Editar el inicio de un Hit (12.1–12.4) | **PRF-N12** (nuevo) |
| 13 · Eliminar un Hit (13.1–13.3) | **PRF-N13** (nuevo) |
| Sharering · 15 Compartir un Hit · 16 Instagram Stories · 17 Compartir enlace · Compartir 18 · Enlace de Hit no disponible | **SHR-15–18** (nuevo) |

Ojo al leer el Figma: sus notas internas siguen citando la numeración vieja (p. ej. el visor dice «Perfil · flujo 05»
para la ficha de otro).

## Inventario

| Id | Pantalla | PDF · teselas | Estados dibujados |
|---|---|---|---|
| PRF-01.1 | Mi ficha · Resumen (KG) | Flujo 01 · r0c0, r1c0, r2c0 (también Flujos 02, 03, 04, 05 r0c0) | Happy path |
| PRF-01.2 | Mi ficha · Resumen (HP) | Flujo 01 · r0c1, r1c1, r2c1 | Happy path |
| PRF-01.3 | Mi ficha · Hits · Todos | Flujo 01 · r0c1–r0c2, r1c1–r1c2 | Happy path |
| PRF-01.4 | Hits · En ranking | Flujo 01 · r0c2, r1c2 | Happy path |
| PRF-01.5 | Hits · Superados | Flujo 01 · r0c2–r0c3, r1c2–r1c3 | Happy path |
| PRF-01.6 | Hoja «Filtrar por disciplina» | Flujo 01 · r0c3, r1c3 | Happy path (CrossHIT marcado) |
| PRF-01.7 | Hits con filtro aplicado | Flujo 01 · r0c4, r1c4 | Happy path (badge «1») |
| PRF-01.8 | Hits · usuario nuevo | Flujo 01 · r0c4–r0c5, r1c4 | Vacío |
| PRF-01.9 | Hits · disciplina sin Hits | Flujo 01 · r0c5, r1c5 | Sin resultados |
| PRF-02.1 | Mi progreso (pestaña Progreso) | Flujo 02 · r0c1, r1c1, r2c1 | Happy path |
| PRF-03.1 | Hoja Compartir perfil (cromo) | Flujo 03 · r0c1, r1c1, r2c0 | Happy path |
| PRF-03.2 | Guardando el cromo | Flujo 03 · r0c2, r1c2 | Guardando |
| PRF-03.3 | Cromo guardado | Flujo 03 · r0c2, r1c2 | Happy path |
| PRF-03.4 | Error al guardar | Flujo 03 · r0c4–r0c5, r1c4 | Error |
| PRF-03.5 | Enlace copiado (propio) | Flujo 03 · r2c1, r3c1 | Fin del flujo |
| PRF-03.6 | «Más» → hoja del sistema (propio) | Flujo 03 · r3c1, r4c1 | Sistema |
| PRF-03.7 | Cromo · sin Hits | Flujo 03 · r5c0, r6c0 | Caso límite |
| PRF-03.8 | Cromo · sin foto | Flujo 03 · r5c1, r6c1 | Caso límite |
| (externas) | Google Fotos, Instagram, WhatsApp | Flujo 03 · r0c2–r0c4, r1c3–r1c4, r3c1–r3c2, r6c2–r6c3, r7c2–r7c3 | Sistema / Otra app (no se construyen) |
| PRF-04.1 | Ir a Ajustes | Flujo 04 · r0c0–r1c1 | Happy path |
| PRF-05.1 | Ranking global · Kilos | Flujo 05 · r0c1, r1c1 | Happy path |
| PRF-05.2 | Ranking global · HitPoints | Flujo 05 · r0c1–r0c2, r1c1–r1c2 | Happy path |
| PRF-05.3 | Hit del competidor (desde Ranking global) | Flujo 05 · r0c2, r1c2 | Happy path (pantalla de `ranking.md`) |
| PRF-06.1 | Perfil de otro · Resumen + Cara a cara (Peso levantado) | Flujo 06 · r0c1, r1c1, r2c1 | Happy path |
| PRF-06.2 | Cara a cara en HitPoints | Flujo 06 · r0c1–r0c2, r1c1–r1c2 | Happy path |
| PRF-06.3 | Perfil de otro · todavía sin Hits | Flujo 06 · r0c2, r1c2 | Vacío |
| PRF-06.4 | Perfil de otro · error | Flujo 06 · r0c3, r1c3 | Error |
| PRF-07.1 | Progreso de otro competidor | Flujo 07 · r0c1, r1c1, r2c1 | Happy path |
| PRF-08.1 | Visor de la foto (desde el perfil) | Flujo 08 · r0c1, r1c1 | Happy path |
| PRF-09.1 | Opciones del perfil | Flujo 09 · r0c1, r1c1; Flujo 03 · r7c1 | Happy path |
| PRF-09.2 | Denunciar perfil | Flujo 09 · r0c1–r0c2, r1c1–r1c2 | Happy path |
| PRF-09.3 | Denuncia enviada | Flujo 09 · r0c2 | Confirmación |
| PRF-09.4 | Compartir perfil de otro (solo enlace) + Enlace copiado | Flujo 09 · r0c2–r0c3, r1c3; Flujo 03 · r6c1–r6c4, r7c1–r7c4 | Alternativa / Fin del flujo |
| ANI-SH | Vídeo de Compartir Hit (17 s de referencia) | Animaciones · Compartir Hit; Documentación · Compartir Hit; Storyboard · Compartir Hit | Fases 1–3 + variantes |
| PRF-N04.1–04.7 | Abrir un enlace de perfil (chat, no disponible, ranking, acceso sin sesión, iniciar sesión, perfil del enlace, sin conexión) | Figma 2026-11-28 · Perfil · Flujo 04 (Novedades, petición 09) | Happy path; No disponible; Sin conexión |
| PRF-N11.1–11.3 | Archivar un Hit (Mis Hits · Superados, Menú · Hit, Toast con Deshacer) | Perfil · Flujo 11 (petición 05) | Happy path |
| PRF-N12.1–12.4 | Editar el inicio (menú, Revisar Hit, inicio ajustado, inicio guardado) | Perfil · Flujo 12 (petición 06) | Happy path |
| PRF-N13.1–13.3 | Eliminar un Hit (menú, confirmar, Toast) | Perfil · Flujo 13 (petición 06) | Happy path; Confirmación |
| SHR-15–18 | Compartir un Hit (hoja), Instagram Stories, compartir enlace, enlace de Hit no disponible | Sharering (página nueva) y Compartir · Flujo 18 (Novedades, petición 10) | §SHR |

Total: **32 pantallas de la app** + el vídeo ANI-SH + el cromo (imagen exportada), y los flujos nuevos del
2026-11-28 (PRF-N04, N11–N13: 17 marcos; SHR aparte).

---

## Componentes del área

Se usan en varias pantallas; las pantallas los citan. Medidas en pt = dp (marco 390 × 844), aproximadas («≈») si
salen de medir el PDF y no de una ficha del DS.

### C1 — Cabecera de ficha (`HbProfileHeader`)

- **Fondo**: imagen oscura con textura y un **tajo rojo diagonal** (de arriba a la derecha hacia abajo a la izquierda),
  a sangre bajo la status bar (contenido claro). Alto ≈ 288 incluida la status bar. Es un asset del Figma (no está en
  las fichas del DS leídas): hay que exportarlo.
- **Fila superior** (y ≈ 56–88 desde arriba del marco):
  - Propio: título «Perfil» (display condensado, blanco, mayúsculas por estilo) a 16 de margen; a la derecha tres
    iconos blancos de ≈24 en botones de 44: **compartir** (share), **lápiz** (edit), **engranaje** (settings).
  - Ajeno (Header Nav): flecha atrás + etiqueta del origen «Ranking global» (Label, blanco atenuado) y a la derecha
    **tres puntos verticales** (more_vert). Nota DESARROLLO (Flujo 03): «Los tres puntos solo aparecen en el perfil de
    otra persona. En el tuyo, la barra lleva el icono Compartir con el cromo (carril 1).» y «El icono Compartir y el
    cromo solo existen en tu perfil; en el de otra persona no aparecen.»
- **Bloque identidad** (y ≈ 96–200):
  - **Avatar** ≈104 de diámetro (Avatar XL) con **anillo de marca rojo ≈3**, x ≈ 12–116. Sin foto: iniciales sobre
    círculo (regla de C8). Ajeno: tocar la foto abre PRF-08.1; si no tiene foto, tocar no abre nada (nota DISEÑO
    Flujo 08).
  - A la derecha (x ≈ 128): **usuario** (display condensado ≈32, blanco, mayúsculas por estilo); debajo
    **bandera** (≈22×16) + «ES · HOMBRE» (código de país · género, Label con tracking, blanco atenuado); debajo
    **redes**: botones circulares ≈28, fondo gris translúcido, glifo blanco (Instagram, TikTok), separados 8.
    **Hecho en F15.2**: DS «Botón red social» (`HbSocialNetworkButton`) S Blanco con el logo de la red; TalkBack
    «Instagram de <cuenta>»; con 4 redes caben en una fila (SET-N04); sin redes, sin fila.
- **Fila de datos** (y ≈ 224 etiqueta / 257 valor), tres columnas a x ≈ 16 / 135 / 255:
  etiqueta «Peso» / «Altura» / «Edad» (Label S, gris claro) y valor grande (≈32 condensado, blanco) + unidad pequeña
  gris: «92,4 KG», «1,83 M», «27 AÑOS».
- **Comportamiento al hacer scroll**: no dibujado. El DS (Header) tiene la variante **Compact** «versión colapsada al
  hacer scroll, con fondo oscuro fijo» (Q7).

Datos (`GET /v2/users/{id}` → `UserProfile`; `by-username` ya no se usa, F15.18):

| Elemento | Campo | Regla |
|---|---|---|
| Usuario | `username` | Tal cual (mayúsculas por estilo) |
| Foto | `profilePic` | `null` → iniciales |
| Bandera + «ES» | `countryCode` | `null` → no dibujado (Q8) |
| «HOMBRE» / «MUJER» | `gender` (`male`/`female`) | Otros valores no dibujados (Q8) |
| Redes | `socialNetworks[]` (`name`, `url`) | Un botón por red con icono según `name`; tocar abre `url` (no dibujado, se deduce). Lista vacía → sin fila |
| Peso | `weight` `{value, unit}` | «92,4 KG» / «… LBS» |
| Altura | `height` `{value, unit: cm\|in}` | En métrico se pinta **en metros** («1,83 M» = 183 cm / 100). Imperial no dibujado (Q9) |
| Edad | `age` | «27 AÑOS». Nunca fecha de nacimiento (P10) |
| Cualquiera `null` | — | No dibujado (Q8) |
| Propio / ajeno | `isOwn` | Decide las acciones de la fila superior (también si llegas a tu ficha por el ranking o un enlace) |

### C2 — Pestañas Resumen · Hits · Progreso

Segmented Control variante **Underline** (DS: «Underline separa secciones de una pantalla … pestañas de perfil»).
Fondo `bg/surface`, tres pestañas iguales a 8 de los bordes, alto 44 + divisor de 1 a todo el ancho (45, .fig): «Resumen»,
«Hits», «Progreso» (Label/M/Medium; seleccionada en `content/primary`, resto `content/tertiary`), indicador de 2
`bg/inverse` bajo la seleccionada. Se cambia con toque (no dibujado deslizar).

### C3 — Ficha de estadísticas (DS «Ficha de estadísticas», ancho 358, Unidad = KG | HP)

1. Section Header «ESTADÍSTICAS» + línea + **Segmented Control (Segment)** «KG | HP» (≈112×40; seleccionado fondo
   negro y texto blanco; el otro, texto gris sobre gris claro). Por defecto KG (PRF-01.1).
2. Tarjeta (radio ≈12, borde gris 1, padding 16):
   - Fila: «PESO TOTAL ACUMULADO» (KG) / «HITPOINTS TOTALES ACUMULADOS» (HP) (Label S gris) y a la derecha **Tag**
     neutro «EN 9 EJERCICIOS».
   - Cifra grande (display ≈44) «1.269,8» + unidad pequeña «KG» / «12.000» + «HP».
   - **Barra apilada** ≈8 de alto, extremos redondeados: PowerHIT rojo de marca, CrossHIT negro, StreetHIT gris claro.
   - Leyenda en 3 columnas: punto de color + «POWERHIT» / «CROSSHIT» / «STREETHIT» (Label S) y debajo «49 %» (negrita).
   - Divisor; dos celdas separadas por divisor vertical:
     - «EJERCICIO ESTRELLA» → nombre (título condensado, p. ej. «PESO MUERTO») → valor gris «262,5 KG» (KG) o
       «1.980 HP» (HP).
     - «RANKING GLOBAL» → «#7» (título) → «de 18.492» y **chevron** a la derecha (toda la celda abre PRF-05).

Cálculo (la app, desde `bests` salvo el total en KG, que viene de `totalLifted` si llega (F15.58, API F6.25); nota del contrato: «con ellas la app calcula total acumulado, reparto y ejercicio
estrella»):

| Dato | Regla | Ambigüedad |
|---|---|---|
| Total acumulado (KG) | `totalLifted.value` de `UserProfile` (F15.58, API F6.25: todos los HITs publicados, no solo los que cuentan; mismo valor propio y ajeno). Sin la clave (API anterior): suma de `bests[].total.value` | El Figma pinta 1.269,8 = PowerHIT 625 (sin el sumo) + CrossHIT 327,5 + StreetHIT 317,3; la suma de las 9 marcas da 1.519,8. Tutorial 02: «La suma del peso de todos tus Hits que compiten en el ranking». Q10 |
| Total acumulado (HP) | Suma de `bests[].hitPoints` | El Figma (12.000) sí suma los 4 de PowerHIT. Q10 |
| «En N ejercicios» | `bests.size` | — |
| Reparto % | Subtotal de cada disciplina / total, redondeado a entero; subtotales y total desde `bests` (no desde `totalLifted`) | Mismo criterio de subtotal que Q10 |
| Ejercicio estrella | KG: el best de mayor `total`; HP: el de mayor `hitPoints` | Tutorial 02: «El ejercicio en el que más peso has levantado» |
| Ranking global «#7 de 18.492» | **No hay dato en el API** | Q2 |

### C4 — Tabla «Mejores marcas» (`HbBestMarksTable`), solo perfil propio

Section Header «MEJORES MARCAS» + línea. Tarjeta (radio ≈12, borde gris) con:
- Cabecera de fondo gris: «EJERCICIO» · «KG» · «HP» · «RK» (Label S gris; KG/HP/RK alineados a la derecha).
- Filas ≈45 separadas por divisor. Por disciplina: **fila de disciplina** («POWERHIT» en rojo de marca, mayúsculas,
  con subtotales en negrita) y sus ejercicios en orden de catálogo:
  PowerHIT: Sentadilla, Press banca, Peso muerto, Peso muerto sumo · CrossHIT: Snatch, Clean, Clean & Jerk ·
  StreetHIT: Dominada, Muscle-up, Fondo.
- Ejercicio: nombre (Body regular), KG en negrita negra, HP en negrita gris oscuro, RK «#9».
- Sin marca: «—» en KG, HP y RK (ejemplo Muscle-up). Se listan todos los ejercicios del catálogo, tengan marca o no.
- La tabla es igual en modo KG y HP (el segmento solo cambia C3). Filas sin chevron; tocar una fila no está dibujado.

Datos: KG = `bests[].total`, HP = `bests[].hitPoints`, RK = `bests[].position` (puesto «sin filtros», D4: `order=kg`,
`gender=all`, `place=world`). Subtotales: ver Q10. RK de disciplina (F15.45, API F6.20): `officialPositions[]` de
`UserProfile` (`{ sport, position }`, puesto en el `official` sin filtros), propio y ajeno; un deporte sin el total
completo no viene → «—» (y sin la clave, API anterior, todo «—»). Ya no se pide `GET /v2/ranking/{sport}/official`.

### C5 — Miniatura de Hit (`HbHitThumbnail`)

- Tarjeta **9:16** ≈114×203 en rejilla de 3 columnas con 8 de separación (ancho útil 358), radio ≈8. Nota: «Las
  miniaturas son vídeo vertical 9:16».
- Imagen = **fotograma del vídeo generado en el dispositivo** (C5 de decisiones: no se suben miniaturas; el API da
  `videoUrl`). Qué fotograma: ver H4.
- Arriba a la izquierda (inset 8) **Tag**: «EN RANKING» (fondo rojo de marca, texto blanco) o «SUPERADO» (fondo claro,
  texto oscuro).
- Abajo a la izquierda, sobre degradado oscuro: peso «215 KG» (condensado negrita, blanco).
- Debajo de la tarjeta: nombre corto del ejercicio en mayúsculas («SENTADILLA», «P. MUERTO SUMO», «CLEAN») en Label S
  negrita y fecha «28 JUL 2026» (Label S gris). Hace falta un string corto para «Peso muerto sumo» → «P. muerto sumo».
- Tocar abre el visor del Hit (no dibujado en Perfil; Flujo 05 dice que el visor lleva «el carrusel de todos sus Hits»).

Datos (`HitSummary` de `GET /v2/users/{id}/hits`): `videoUrl` (fotograma), `status` (`ranked` → «En ranking»,
`beaten` → «Superado»), `total`, `exercise`, fecha = `performedAt` (D5: fecha de grabación; a confirmar Q11),
`isHidden` (ver H5).

### C6 — Progreso (`HbImprovementCard` + `HbProgressCard`)

> **Construida en F15.46** con el Figma del 2026-11-28 (marcos Android 02.2 y 08.2) y `goal` del API (F6.21). Lo de
> la 3.x/F6.2b (una tarjeta con filas, mejora en verde, «… al empezar» / «… hoy») queda sustituido. **F15.53** (.fig del
> 2026-12-02, 08.2): el ajeno igual que el propio, con «Objetivo» en la leyenda y la columna Objetivo siempre.

- Tarjeta «MEJORA TOTAL DESDE TU PRIMER HIT» (ajeno: «… SU PRIMER HIT»): «+414» (Figure/XL/ExtraBold, rojo de marca) +
  «kg entre todos los ejercicios» (Body/M, `content/secondary`).
- Leyenda (gap 16): cuadro negro «AL EMPEZAR» · cuadro rojo «TU MEJORA» (ajeno: «SU MEJORA») · raya 2 × 10
  `content/primary` «OBJETIVO», siempre (también en el ajeno sin ningún objetivo, 08.2).
- Lista (gap 12): rótulo de disciplina (Label/S/SemiBold `content/secondary`; 12 más por encima desde la segunda) y una
  tarjeta por ejercicio (`bg/surface`, borde `border/strong`, radio 16, sombra Raised, padding 16, gap 14):
  - Nombre (Body/M/SemiBold) y a la derecha la mejora «+77,5 KG» (Saira Bold 20, **rojo de marca**).
  - Barra 8 (radio 4): **negro** de 0 al inicio, **rojo** del inicio al actual, `bg/muted` hasta el final, y la
    **marca del objetivo** (2 × 16, `content/primary`, sobresale 4) en el objetivo. Sin objetivo, sin marca.
  - Caja (borde `border/strong` al 60 %, radio 10) Inicio · Actual · Objetivo: etiqueta Label/S `content/secondary`,
    valor Label/S/SemiBold (Actual en Body/M/SemiBold). Sin objetivo: «-» en `content/secondary`. **Cumplido**
    (`current ≥ target`): etiqueta y valor en `content/success` con `check_circle` 16. Las tres columnas siempre, también
    en el ajeno sin objetivos (08.2 del .fig del 2026-12-02).
- Escala de la barra común a todas las tarjetas (Q12): la mayor marca actual × 1,1 a la decena (el .fig: ≈297 kg), o el
  mayor objetivo a la decena si queda más allá.
- Orden: por disciplina y, dentro, catálogo; solo ejercicios con marca (Muscle-up no sale). StreetHIT no existe (B3).

Datos: `GET /v2/users/{id}/progress` → `items[]` `{exercise, sport, first{total,date}, current{total,date}, goal}`
(`goal: {target} | null`, API F6.21, público también en el ajeno).
Mejora = `current − first`; «+414» = suma de mejoras (la app). D13: `current` = **mejor** marca hasta hoy, no la
última. Propio: incluye entrenamientos sin vídeo (`strength_log`) y Hits ocultos; ajeno: solo Hits publicados no
ocultos.

### C7 — Cara a cara (`HbHeadToHead`), solo perfil de otro

- Section Header «CARA A CARA» + línea.
- Tarjeta gris (radio ≈16): dos avatares ≈64 con anillo ≈3 (**verde** el que va ganando, **rojo/naranja** el que va
  perdiendo), nombre debajo («JORGE» / «TÚ»), total «13.530 HP» / «12.000 HP» (negrita) y puesto «#3» / «#4» (gris);
  «VS» en medio (display gris).
- Tres tarjetas (≈114×82, borde gris): número grande y Tag: «3» + «GANAS» (Tag success), «1» + «EMPATE» (Tag neutro),
  «5» + «PIERDES» (Tag error). Cuentan desde el punto de vista del usuario de la sesión.
- Segmented Control (Segment) «PESO LEVANTADO | HITPOINTS» (por defecto Peso levantado).
- Tabla: cabecera gris «JORGE · EJERCICIO · TÚ»; filas ≈45: valor del rival a la izquierda, ejercicio centrado,
  el tuyo a la derecha; el mayor en **verde**, el menor en **rojo**, empate ambos en negro.
- Pie: «La comparativa usa la mejor marca registrada de cada persona.» (Body S gris).

Datos: `bests` de los dos perfiles (`GET /v2/users/{otro}` + `GET /v2/users/{yo}`). Ganas/Empate/Pierdes = comparación
por ejercicio (la app). Totales HP = suma de `hitPoints` (la app). Puestos «#3/#4»: no hay dato (Q2/Q3); `officialPositions` (F15.45) es el
puesto por deporte, no un puesto del total de HP de la tarjeta: no encaja sin ambigüedad (C7 sigue sin construir, B4). Ejercicio
con marca de solo uno de los dos: no dibujado (Q13). Nombre «JORGE»: el API no da nombre (P10) (Q14).

### C8 — Cromo (`HbProfileCard`), imagen de compartir el perfil propio

- Formato: **Story 9:16, exportado a 1080×1920** (nota DESARROLLO). Fichero **`hitbosss-cromo-<username>.png`**.
  En la hoja se previsualiza a ≈198×352.
- Capas (de fuera a dentro y de arriba abajo):
  1. Tarjeta negra (≈#111) con esquinas redondeadas y sombra (solo en la vista previa).
  2. Marco interior redondeado con **borde degradado** (rojo de marca arriba a la izquierda → naranja/coral a la
     derecha y abajo → rosa claro abajo a la izquierda), ≈2 de grosor.
  3. Arriba a la izquierda **logo HitBosss** (isotipo rojo + logotipo blanco cursiva); arriba a la derecha **bandera +
     nombre del país en mayúsculas** («ESPAÑA», nombre completo desde `countryCode`, no el código).
  4. **Foto** a sangre en la mitad superior (≈60 % del alto) con fundido a negro por abajo.
  5. **Usuario** muy grande, cursiva condensada, blanco, centrado («MARCOS_VIDAL»).
  6. Tres datos con divisores verticales: «PESO» / «ALTURA» / «EDAD» (Label gris) → «92,4 KG», «1,83 M», «27 AÑOS».
  7. Línea divisoria fina con degradado rojo.
  8. «EJERCICIO ESTRELLA» (Label con tracking, gris) → nombre del ejercicio (cursiva condensada, blanco,
     «PESO MUERTO») → **cifra enorme en rojo de marca** «262,5» + «KG» blanco pequeño.
- **Sin Hits** (PRF-03.7): el ejercicio pasa a «PRIMER HIT EN CAMINO» (dos líneas) y la marca a un guion «—» (barra
  gris). Nota DESARROLLO: «Estado «Sin Hits» cuando no hay ningún Hit en ranking. El enlace y el resto de datos
  funcionan igual.» PRODUCTO: «Decisión: permitir compartir sin Hits. Propuesta: sí, porque invita a quien lo ve a
  unirse.»
- **Sin foto** (PRF-03.8): círculo gris oscuro con **iniciales** blancas («MV») centrado en la zona de la foto; «Los
  fundidos de la foto desaparecen». Nota DESARROLLO: «Iniciales = primera letra de cada parte del username (separadas
  por «_»); si solo hay una, sus dos primeras letras.» (Misma regla para el Avatar de toda la app: DS Avatar «Foto o
  iniciales».)
- Datos: `username`, `profilePic`, `countryCode`, `weight`, `height`, `age` y el ejercicio estrella **en KG** (C3) de
  `bests`. Unidades del usuario (`unit`): en imperial «LBS» (no dibujado).

### C9 — Avisos (Toast) del área

Dibujados **arriba**, sobre la cabecera: cápsula oscura, franja de color a la izquierda (verde éxito; naranja/rojo
error), icono (check / «!») y texto blanco. Textos: «Cromo guardado en la galería», «No se pudo guardar. Reinténtalo»,
«Enlace copiado», «Denuncia enviada. Gracias por avisarnos.». **Contradicción**: la ficha DS Toast dice «Android:
snackbar inferior, fondo invertido, firma slash a la izquierda» (Q15).
Nuevos con el Figma del 2026-11-28 (F15.3/F15.4): «Hit archivado» + «Deshacer» (8 s, B31), «Hit visible en tu
perfil», «Inicio del Hit guardado», «Hit eliminado».

### C10 — «Menú · Hit» (componente nuevo del Figma del 2026-11-28; F15.3)

- **Qué es**: menú flotante de un Hit **propio**, anclado a lo que lo abre. Se abre manteniendo pulsada una miniatura
  de Mis Hits (≈500 ms con háptica en el Figma; Android usa la pulsación larga del sistema, ≈400 ms) o con el «⋯» de
  tu Hit en Ver Hit. Sustituye a la hoja «Opciones del Hit» de F6.4 (B5).
- **Opciones**: contexto Perfil / Ver Hit: «Editar inicio» (`edit`) · «Archivar» (`archive`) · «Eliminar» (`delete`,
  texto e icono en `content/error`). Contexto Archivados (SET-N09): «Mostrar en el perfil» (`unarchive`) · «Eliminar».
- **Medidas** (ficha Android): tarjeta de 220 de ancho, `bg/surface`, borde `border/default`, radio 12, sombra
  Floating; opciones = `List Item` sin chevron ni divisor (56 de alto, icono 20). Se abre a la izquierda de lo que lo
  abrió (a la derecha en RTL) sin salirse de la ventana. Tocar fuera o atrás lo cierra.
- **Accesibilidad**: la miniatura lleva la acción personalizada «Opciones del Hit» para TalkBack.
- **Código**: `designsystem/components/HbFloatingMenu.kt` (`HbFloatingMenu`, `HbFloatingMenuItem`, `HbFloatingMenuPosition`; F15.fix-1) y `feature/hit/OwnHitActionsSheets.kt` (`OwnHitActionsHost`),
  `OwnHitActionsViewModel.kt`. Iconos `archive`/`unarchive`: Material Symbols Sharp rellenos (el Figma dice que aún
  no están en la LIBRARY).

### Formato de números y textos comunes

- Locale de la app: miles con «.», decimales con «,» («1.269,8», «18.492»). Pesos: el valor del API (2 decimales) sin
  ceros a la derecha («262,5», «215»). HitPoints: el Figma pinta enteros en el perfil (mock) y 1–2 decimales en el
  vídeo («74,2», «158,89»): mostrar como el valor, sin ceros a la derecha (Q16).
- Fechas de Hit: «28 JUL 2026» (día 2 dígitos, mes abreviado, año), mayúsculas por estilo.
- Mayúsculas: las pone el estilo de texto; los strings van como en `text.md`.

---

## PRF-01.1 — Mi ficha · Resumen (KG)

- **Referencia**: Perfil/Flujo 01 · Leer mi ficha, r0c0 + r1c0 (marco x 520–910, y 264–1774). Repetida como punto de
  partida en Flujos 02, 03, 04 y 05.
- **Estructura**: Status bar clara sobre C1 (propio) → C2 (Resumen) → C3 (KG) → C4 → Tab Bar (Perfil seleccionado).
  Todo en scroll vertical.
- **Textos**: «Perfil»; «Peso», «Altura», «Edad», «kg», «m», «años»; «Resumen», «Hits», «Progreso»; los de C3 y C4.
- **Estados**: solo happy path. Cargando, sin conexión, error y perfil sin Hits **no dibujados** (Q6).
- **Interacción y navegación**: compartir → PRF-03.1 · lápiz → Ajustes · Editar perfil (`settings.md`, Ajustes/Flujo
  01 «Tap en Editar») · engranaje → Ajustes (PRF-04.1) · «HP» → PRF-01.2 · celda «Ranking global» → PRF-05.1 ·
  pestañas → PRF-01.3 / PRF-02.1.
- **Datos**: C1, C3, C4 desde `GET /v2/users/{uid de la sesión}` (`unit` = sistema de medida del usuario, D15).
- **Notas del Figma**: QUÉ OCURRE «Datos físicos, estadísticas en kilos y tus Hits.» PRODUCTO «La posición es la
  posición total en el ranking: suma de todo el peso (o de los HitPoints) de todos los ejercicios. Sube o baja según
  se mueve el ranking.»
- **Tutorial**: el Tutorial 02 · Perfil (Android) recorre Peso total («La suma del peso de todos tus Hits que
  compiten en el ranking.»), Ejercicio estrella («El ejercicio en el que más peso has levantado.»), Ranking global
  («Tu posición en el ranking de peso total acumulado.») y Compartir («COMPARTE TU PERFIL · Pulsa Compartir y verás tu
  cromo. Guárdalo o publícalo en tus redes para que más gente vea tu perfil.»). Lo especifica `login.md` (TUT).

## PRF-01.2 — Mi ficha · Resumen (HP)

- **Referencia**: Flujo 01 · r0c1, r1c1 (marco x 1030–1420).
- **Estructura**: igual que PRF-01.1 con el segmento «HP» seleccionado.
- **Textos** (cambian): «HITPOINTS TOTALES ACUMULADOS», «12.000» + «HP», reparto «56 %», «22 %», «22 %», estrella
  «PESO MUERTO» + «1.980 HP», ranking global «#4» «de 18.492» (puesto en el ranking global por HitPoints).
- **Interacción**: «KG» vuelve a PRF-01.1. Anotación «Tap en HP». La tabla C4 no cambia.
- **Datos**: los mismos `bests`, sumando `hitPoints`.
- **Notas del Figma**: QUÉ OCURRE «Las mismas estadísticas en HitPoints.» + la misma nota PRODUCTO.

## PRF-01.3 — Hits · Todos

- **Referencia**: Flujo 01 · r0c1–r0c2 y r1c1–r1c2 (marco x 1540–1930). Anotación «Tap en Hits».
- **Estructura**: C1 + C2 (Hits) →
  1. Fila de filtros: **Chips** «Todos» (seleccionado: fondo negro, texto blanco), «En ranking», «Superados»
     (fondo gris claro, texto negro), alto ≈36, radio ≈8; a la derecha **botón de filtrar** circular negro ≈40 con
     icono filter_list blanco.
  2. Sección «EN RANKING · 9 HITS» (Section Header con línea) + descripción «Tu mejor marca en cada ejercicio. Son
     las que puntúan.» (Body gris) + rejilla de C5 con Tag «En ranking».
  3. Sección «SUPERADOS · 6 HITS» + «Marcas que ya has batido. Siguen en tu historial, pero no puntúan.» + rejilla de
     C5 con Tag «Superado».
  4. Tab Bar.
- **Textos**: «Todos», «En ranking», «Superados», «En ranking · {n} Hits», «Superados · {n} Hits», las dos
  descripciones, «En ranking», «Superado», «{peso} KG», nombre corto del ejercicio, fecha.
- **Estados**: ver PRF-01.8 / PRF-01.9. Carga de más páginas (scroll infinito) no dibujada.
- **Interacción**: chips → PRF-01.4 / PRF-01.5; botón filtrar → PRF-01.6; miniatura → visor del Hit.
- **Datos**: `GET /v2/users/{id}/hits` (`HitSummary`, orden `publishedAt` desc). Propuesta: sección En ranking =
  `status=ranked` (≤ un Hit por ejercicio, cabe en una página) y Superados = `status=beaten` paginado con
  `offset/limit`; el contador sale de `total` de cada respuesta. Ocultos: H5.
- **Notas del Figma**: QUÉ OCURRE «Todos los Hits, agrupados por tipo: en ranking y superados. Las miniaturas son
  vídeo vertical 9:16.»

## PRF-01.4 — Hits · En ranking

- **Referencia**: Flujo 01 · r0c2, r1c2 (marco x 2050–2440).
- **Estructura**: como PRF-01.3 con el chip «En ranking» seleccionado y **solo** la sección «EN RANKING · 9 HITS».
- **Datos**: `status=ranked`.
- **Notas del Figma**: QUÉ OCURRE «Solo los Hits que puntúan en el ranking.» (La anotación «Tap en En ranking» está
  dibujada sobre la pestaña Ranking del Tab Bar por error: el toque es el chip.)

## PRF-01.5 — Hits · Superados

- **Referencia**: Flujo 01 · r0c2–r0c3, r1c2–r1c3 (marco x 2560–2950). Anotación «Tap en Superados».
- **Estructura**: chip «Superados» seleccionado y solo la sección «SUPERADOS · 6 HITS» con su descripción.
- **Datos**: `status=beaten` paginado.
- **Notas del Figma**: QUÉ OCURRE «Hits superados: siguen en tu historial, pero ya no puntúan.»

## PRF-01.6 — Hoja «Filtrar por disciplina»

- **Referencia**: Flujo 01 · r0c3, r1c3 (marco x 3070–3460). Anotación «Tap en Filtrar».
- **Estructura**: velo oscuro sobre la ficha + hoja inferior (radio superior ≈24):
  - Sheet Header Android: asa, título «FILTRAR POR DISCIPLINA», enlace subrayado «CERRAR» a la derecha.
  - Tres filas opción (≈56 de alto, radio ≈12, 12 de separación, margen 16): título «POWERHIT» + subtítulo «8 HITS»;
    seleccionada = fondo negro, texto blanco y **check** a la derecha (dibujada «CROSSHIT · 4 HITS» seleccionada);
    no seleccionada = fondo gris claro.
  - Button primario rojo ancho completo «APLICAR FILTRO» (≈44) y debajo Button negro «LIMPIAR».
- **Textos**: «Filtrar por disciplina», «Cerrar», «PowerHIT», «CrossHIT», «StreetHIT», «{n} Hits», «Aplicar filtro»,
  «Limpiar».
- **Interacción**: tocar una fila la marca/desmarca (selección **múltiple**: «marcar las disciplinas»; «el botón
  muestra cuántas están activas»). «Aplicar filtro» cierra y aplica (→ PRF-01.7); «Limpiar» quita el filtro; «Cerrar»
  cierra sin aplicar (se deduce).
- **Datos**: contadores «{n} Hits» por disciplina = total de Hits de esa disciplina (H6).
- **Notas del Figma**: QUÉ OCURRE «El botón de filtrar abre una hoja para marcar las disciplinas (PowerHIT, CrossHIT,
  StreetHIT). «Limpiar» quita el filtro y «Aplicar filtro» lo confirma.»

## PRF-01.7 — Hits con filtro aplicado

- **Referencia**: Flujo 01 · r0c4, r1c4 (marco x 3580–3970). Anotación «Tap en Aplicar filtro».
- **Estructura**: como PRF-01.3; el botón de filtrar lleva un **Badge** rojo con el número de disciplinas activas
  («1»). Secciones «EN RANKING · 3 HITS» y «SUPERADOS · 3 HITS» solo con Hits de CrossHIT.
- **Datos**: `sport=crossfit` (el API admite **un** deporte por petición; con dos marcados = sin filtro, H7).
- **Notas del Figma**: QUÉ OCURRE «Filtro por disciplina aplicado: el botón muestra cuántas están activas y la lista
  solo enseña los Hits de CrossHIT. Se combina con Todos, En ranking y Superados.» (El mock pinta miniaturas de
  Sentadilla/Press banca/Peso muerto con el filtro CrossHIT: error del mock.)

## PRF-01.8 — Hits · usuario nuevo (Vacío)

- **Referencia**: Flujo 01 · r0c4–r0c5, r1c4 (marco x 4090–4480). Estado «Vacío».
- **Estructura**: C1 + C2 (Hits) y, en lugar de chips y rejilla, **Empty State · Fantasma (Fotos)**: tres huecos 9:16
  de borde discontinuo (el primero con icono de imagen), título display «AÚN NO TIENES HITS» y texto «Sube tu primer
  Hit y empieza a sumar HitPoints en tu ficha.». **Sin chips, sin botón de filtrar y sin botón de acción.**
- **Datos**: `GET /v2/users/{id}/hits` con `total = 0` sin filtros.
- **Notas del Figma**: QUÉ OCURRE «Usuario nuevo: la pestaña Hits invita a subir el primero. La cabecera ya muestra
  sus datos.»

## PRF-01.9 — Hits · disciplina sin Hits (Sin resultados)

- **Referencia**: Flujo 01 · r0c5, r1c5 (marco x 4600–4990). Estado «Sin resultados».
- **Estructura**: chips y botón de filtrar (con Badge «1») se mantienen; Empty State · Fantasma con tres huecos
  (icono imagen, lupa en círculo gris, vacío), título «NO TIENES HITS DE CROSSHIT», texto «Prueba con otra disciplina
  o quita el filtro.».
- **Textos**: «No tienes Hits de {disciplina}», «Prueba con otra disciplina o quita el filtro.».
- **Notas del Figma**: QUÉ OCURRE «Si la disciplina elegida no tiene Hits, se muestra «No tienes Hits de
  [disciplina]». El filtro sigue activo y se puede quitar desde la hoja.» (Texto con dos disciplinas marcadas: Q17.)

## PRF-02.1 — Mi progreso

- **Referencia**: Perfil/Flujo 02 · Mi progreso, r0c1 + r1c1 (marco x 1030–1420). Anotación «Tap en Progreso».
  Punto de partida = PRF-01.1 (QUÉ OCURRE «Punto de partida: mi perfil, pestaña Resumen.»).
- **Estructura**: C1 + C2 (Progreso) → C6 (tarjeta de mejora total, leyenda, lista) → Tab Bar.
- **Textos**: «Mejora total desde tu primer Hit», «+{n}» + «kg entre todos los ejercicios», «Al empezar», «Tu mejora»,
  «Objetivo», «{peso} KG al empezar», «{peso} KG hoy», «+{mejora} KG».
- **Estados**: cargando, vacío (sin marcas), error, mejora 0: no dibujados (Q6).
- **Datos**: `GET /v2/users/{uid}/progress` (C6).
- **Notas del Figma**: QUÉ OCURRE «Mi progreso: mejora total desde mi primer Hit y, por ejercicio, el peso inicial,
  mi mejora y el peso actual.» (Los números del mock no cuadran entre sí: la suma de mejoras da 389, no 414, y «hoy»
  no coincide con Mejores marcas. Irrelevante para el diseño.)

## PRF-03.1 — Hoja Compartir perfil (cromo)

- **Referencia**: Perfil/Flujo 03 · Compartir perfil, carril «TU PERFIL · GUARDAR EL CROMO Y SUBIRLO A INSTAGRAM»,
  r0c1 + r1c1 (marco x 1030–1420). Cabecera del flujo: «Compartir el perfil, en cinco carriles: guardar el cromo y
  subirlo a Instagram, copiar el enlace, enviarlo con «Más», casos del cromo (sin Hits, sin foto) y perfil de otra
  persona (tres puntos → Compartir perfil → solo enlace, sin cromo). Rojo = tu perfil; azul = el de otra persona.
  **Android.**»
- **Estructura**: velo sobre PRF-01.1 + hoja inferior:
  - Sheet Header: asa, «COMPARTIR PERFIL», «CERRAR» subrayado.
  - Vista previa del **cromo** (C8) centrada (≈198×352).
  - Cuatro acciones en fila, botón circular gris claro ≈56 con icono negro y etiqueta debajo (Label S):
    «STORIES» (icono imagen), «WHATSAPP» (icono bocadillo), «MÁS» (tres puntos horizontales), «GUARDAR» (flecha
    abajo).
  - Button negro ancho completo «COPIAR ENLACE» con icono share a la izquierda (≈44, radio ≈8).
- **Textos**: «Compartir perfil», «Cerrar», «Stories», «WhatsApp», «Más», «Guardar», «Copiar enlace».
- **Interacción**: Guardar → PRF-03.2; Copiar enlace → PRF-03.5; Más → PRF-03.6; Stories y WhatsApp: el destino no
  está dibujado (Q18). El carril «Subirlo a Instagram» se hace **a mano** fuera de la app: el usuario abre Google Fotos
  (el cromo es la última imagen) y lo sube a una historia (pantallas «Sistema» / «Otra app»: QUÉ OCURRE «El usuario sale
  de HitBosss y abre Google Fotos: el cromo es la última imagen. Es una imagen normal que se puede usar en cualquier
  app.», «En Instagram crea una historia nueva y elige el cromo de su galería…», «La story queda publicada con el
  cromo. Aquí termina el flujo: el cromo ya está fuera de la app.»). Subtítulo del carril: «Ni «Guardar» ni la story
  envían enlace.»
- **Datos**: C8.
- **Notas del Figma**: QUÉ OCURRE (punto de partida) «Estás en tu propio perfil. El icono Compartir de la cabecera abre
  la hoja con tu cromo.» QUÉ OCURRE «La hoja enseña el cromo tal cual se va a compartir y ofrece cuatro salidas:
  Stories, WhatsApp, Más y Guardar. Debajo, «Copiar enlace».» DESARROLLO «Cromo en formato Story 9:16, exportado a
  1080×1920.»

## PRF-03.2 — Guardando el cromo

- **Referencia**: Flujo 03 · r0c2 + r1c2 (marco x 1540–1930). Estado «Guardando». Anotación «Tap en Guardar».
- **Estructura**: igual que PRF-03.1; en «GUARDAR» el icono se sustituye por un **Spinner** rojo de marca.
- **Interacción**: «Guardar» deshabilitado mientras dura (1–2 s); toques repetidos se ignoran. Termina solo → PRF-03.3.
- **Notas del Figma**: QUÉ OCURRE «Al pulsar Guardar, el botón se bloquea y muestra un indicador de progreso. Mientras
  dura (1–2 s) no se puede volver a pulsar, así no se descarga el cromo varias veces.» DISEÑO «Guardando: icono
  sustituido por indicador; el botón no reacciona al toque.» DESARROLLO «Deshabilitar «Guardar» hasta terminar. Si ya
  hay una descarga en curso, ignorar nuevos toques.»

## PRF-03.3 — Cromo guardado

- **Referencia**: Flujo 03 · r0c2 + r1c2 (marco x 2050–2440). Happy path.
- **Estructura**: la acción pasa a **«GUARDADO»** (etiqueta verde success) con icono check verde en círculo verde
  claro; Toast (C9) «Cromo guardado en la galería» con check.
- **Interacción**: háptica de éxito; la hoja sigue abierta; «Guardado» se mantiene hasta cerrar la hoja.
- **Datos**: se guarda `hitbosss-cromo-<username>.png` (1080×1920) en la galería con MediaStore.
- **Notas del Figma**: QUÉ OCURRE «Al terminar, «Guardar» pasa a «Guardado» con un check, aparece el aviso «Cromo
  guardado en la galería» y suena una háptica de éxito. La hoja sigue abierta para poder seguir con Stories o
  WhatsApp.» DISEÑO «Háptica de éxito. «Guardado» se mantiene hasta cerrar la hoja.» DESARROLLO «En Android 10+ no hace
  falta permiso para guardar en la galería.» DESARROLLO «Archivo hitbosss-cromo-username.png, 1080×1920.»
- **Android**: minSdk 26 → en Android 8–9 hace falta `WRITE_EXTERNAL_STORAGE` para guardar (ver PRF-03.4).

## PRF-03.4 — Error al guardar

- **Referencia**: Flujo 03 · r0c4–r0c5, r1c4 (marco x 4090–4480). Estado «Error».
- **Estructura**: «GUARDAR» vuelve a su estado normal; Toast de error (franja naranja, icono «!») «No se pudo guardar.
  Reinténtalo». Hoja abierta.
- **Notas del Figma**: QUÉ OCURRE «Si falla el guardado (sin espacio o permiso denegado), el botón vuelve a su estado
  normal y un aviso de error permite reintentar. La hoja sigue abierta.» DESARROLLO «Con el permiso denegado, llevar a
  Ajustes del sistema.» (Cómo se lleva a Ajustes —acción en el aviso o diálogo— no está dibujado: Q19.)

## PRF-03.5 — Enlace copiado (perfil propio)

- **Referencia**: Flujo 03 · carril «COPIAR EL ENLACE DE TU PERFIL», r2c0–r2c1, r3c1 (marco x 1030–1420). Subtítulo:
  «Con «Copiar enlace» se copia el enlace del perfil, no el cromo. El botón confirma que se ha copiado.»
- **Estructura**: el botón pasa a «ENLACE COPIADO» con icono check verde; Toast «Enlace copiado».
- **Interacción**: copia el enlace de tu perfil al portapapeles (el del API por id, F15.18: ver «Enlaces del perfil y del
  Hit»); háptica de éxito; la hoja no se cierra.
- **Notas del Figma**: QUÉ OCURRE «Hoja abierta desde Compartir (carril anterior). Debajo del cromo está el botón
  «Copiar enlace».» QUÉ OCURRE «Se copia hitbosss.app/username al portapapeles. El botón pasa a «Enlace copiado» con un
  check y aparece un aviso; la hoja sigue abierta. El flujo termina aquí: el usuario pega el enlace donde quiera.»
  DISEÑO «Háptica de éxito al copiar.»
- **Android**: en Android 13+ el sistema ya muestra su propio aviso al copiar; decidir si se muestra también el Toast
  (Q20).

## PRF-03.6 — «Más» → hoja de compartir del sistema

- **Referencia**: Flujo 03 · carril «ENVIAR EL ENLACE CON «MÁS»», r3c0–r3c2, r4c0–r4c1. Subtítulo: «Más» abre la hoja
  de compartir del sistema con el enlace de tu perfil, para enviarlo desde cualquier app.»
- **Estructura**: Android Sharesheet: vista previa con título «MARCOS_VIDAL · Perfil» y «hitbosss.app/marcos_vidal»,
  apps (WhatsApp, Instagram, Facebook, TikTok, X), «Copiar enlace» del sistema. Destino dibujado: WhatsApp con el
  mensaje «Mira mi perfil en HitBosss» y la tarjeta de vista previa «Marcos_Vidal · Perfil de competidor ·
  hitbosss.app/marcos_vidal» con el logo (la tarjeta la pinta WhatsApp con los metadatos Open Graph de la web
  `hitbosss.app`, no la app).
- **Datos**: `Intent.ACTION_SEND`, `text/plain`, `EXTRA_TEXT` = «Mira mi perfil en HitBosss» + enlace (se deduce del
  mensaje dibujado), `EXTRA_TITLE` = «{username} · Perfil».
- **Notas del Figma**: QUÉ OCURRE «Hoja abierta desde Compartir. El botón «Más» queda entre Stories, WhatsApp y
  Guardar.» QUÉ OCURRE ««Más» abre la hoja nativa del sistema con el enlace de tu perfil (no el cromo). El usuario elige
  la app de destino.» DESARROLLO «Compartir nativo con Intent.ACTION_SEND y el enlace hitbosss.app/username.» QUÉ
  OCURRE «La app elegida (aquí WhatsApp) recibe el enlace con su vista previa. Aquí termina el flujo.»

## PRF-03.7 — Cromo · sin Hits

- **Referencia**: Flujo 03 · carril «CASOS DEL CROMO», «A SIN HITS», r5c0 + r6c0 (marco x 520–910). Estado «Caso
  límite». Subtítulo del carril: «Qué enseña el cromo cuando falta un dato. Ni la falta de Hits ni la falta de foto
  impiden compartir.»
- **Estructura**: PRF-03.1 con el cromo en variante sin Hits (C8). Todas las acciones disponibles.
- **Notas del Figma**: QUÉ OCURRE «Si aún no tiene Hits, el cromo no inventa datos: el ejercicio estrella pasa a
  «Primer Hit en camino» y la marca queda en un guion. Se puede compartir igual.» + DESARROLLO y PRODUCTO de C8.

## PRF-03.8 — Cromo · sin foto

- **Referencia**: Flujo 03 · «B SIN FOTO», r5c1 + r6c1 (marco x 1030–1420). Caso límite.
- **Estructura**: PRF-03.1 con el cromo sin foto (C8). (El mock deja la foto en la cabecera del perfil de fondo: error
  del mock.)
- **Notas del Figma**: QUÉ OCURRE «Sin foto de perfil, la cabecera usa las iniciales del username sobre un círculo,
  igual que el avatar de la app. Los fundidos de la foto desaparecen.» + DESARROLLO de iniciales (C8).

## PRF-04.1 — Ir a Ajustes

- **Referencia**: Perfil/Flujo 04 · Ir a Ajustes, r0c0–r1c1. «El icono de ajustes del perfil lleva a Ajustes (ver
  página Ajustes).»
- **Estructura / navegación**: engranaje de C1 → pantalla Ajustes (Header Nav «AJUSTES» con flecha atrás). El
  contenido lo especifica `settings.md`. Para cruzar: CUENTA (Editar perfil «Foto, usuario, redes y datos personales»,
  Idioma «Español», Sistema de medida «Métrico», Privacidad y seguridad), COMPETIR (Hits pendientes con Badge «3»,
  Reglas de HitBosss, Guía para grabar un Hit, Calculadora de HitPoints), COMUNIDAD Y AYUDA (Feedback y comunidad,
  Soporte y ayuda, Invita a tus amigos), SESIÓN (Cerrar sesión, Eliminar cuenta en rojo), pie «HitBosss · versión 2.4».
  ~~No aparece «Hits ocultos»~~ (P18 lo exige: Q5) → en el Figma del 2026-11-28, «Hits archivados» bajo Hits
  pendientes (SET-N09, F15.4). En el Figma nuevo este flujo es el **05**.
- **Notas del Figma**: QUÉ OCURRE «Punto de partida: en Mi perfil, el usuario toca el icono de ajustes.» QUÉ OCURRE
  «Se abre Ajustes; el recorrido continúa en las pantallas de la página Ajustes.»

## PRF-05.1 — Ranking global · Kilos

> Dibujado, pero el plan lo deja para la 4.1 y el API v2 no tiene este ranking (Q2). Se documenta para cuando entre.

- **Referencia**: Perfil/Flujo 05 · Ranking global, r0c1 + r1c1 (marco x 1030–1420). Anotación «Tap en Ranking
  global» sobre la celda de C3. Barra roja «01 RANKING DE HITPOINTS».
- **Estructura**: Header Nav (flecha atrás + «RANKING GLOBAL»), fondo claro →
  - Descripción (Body gris): «Suma de tus mejores pesos en los once ejercicios oficiales. Ordenado de mayor a menor
    peso total.»
  - Segmented Control (Segment) ancho completo «KILOS | HITPOINTS» (Kilos seleccionado).
  - Tarjeta lista con filas ≈65 separadas por divisor: posición (número negrita), Avatar ≈40 con anillo, usuario
    (negrita mayúsculas), bandera + código de país; a la derecha valor principal «2.310 KG» (negrita condensada) y
    secundario «13.080 HP» (gris); chevron. **Tu fila** con fondo rosa claro (tinte de marca) y anillo rojo en el avatar
    (dibujado: #6 MARCOS_VIDAL).
  - Tab Bar (Perfil seleccionado).
- **Textos**: «Ranking global», la descripción, «Kilos», «HitPoints», «{n} KG», «{n} HP».
- **Estados**: solo top 10; sin «Tu posición» fija, sin paginación, sin vacío/error (Q2).
- **Interacción**: «HitPoints» → PRF-05.2; fila → PRF-05.3.
- **Datos**: no existe en v2.
- **Notas del Figma**: QUÉ OCURRE «Ranking global ordenado por kilos totales.» (En Kilos tu fila es #6 y la celda de
  tu perfil decía #7: error del mock.)

## PRF-05.2 — Ranking global · HitPoints

- **Referencia**: Flujo 05 · r0c1–r0c2, r1c1–r1c2 (marco x 1540–1930). Anotación «Tap en HitPoints».
- **Estructura**: igual con «HITPOINTS» seleccionado; valor principal «13.680 HP», secundario «2.280 KG»; reordenado.
- **Textos**: «Suma de tus HitPoints en los once ejercicios oficiales. Tiene en cuenta el peso levantado y tu peso
  corporal.»
- **Notas del Figma**: QUÉ OCURRE «El mismo ranking global ordenado por HitPoints.»

## PRF-05.3 — Hit del competidor desde el Ranking global

- **Referencia**: Flujo 05 · r0c2 + r1c2 (marco x 2050–2440). Anotación «Tap en un competidor».
- **Estructura**: el **visor de Hit** de `ranking.md` (Ranking/Flujo 07): cabecera con flecha atrás, avatar, nombre
  «KAIO SILVA», «4 HITS SUBIDOS» y Button secundario «VER PERFIL»; tarjeta de vídeo con «POWERHIT», «SENTADILLA»,
  «#16», play, acciones «PESO», «COMPARTIR», «DENUNCIAR», barra de progreso; datos «PESO LEVANTADO 152,5 KG»,
  «HITPOINTS 90,2 HP», «AVANZADO», «DESDE 140 KG»; Page Indicator. Carrusel con los Hits del competidor a los lados.
- **Datos**: `GET /v2/hits/{hitId}` (`user.hitsCount` → «4 Hits subidos»). Qué Hit se abre primero desde una fila
  global: no definido (Q2).
- **Notas del Figma**: QUÉ OCURRE «Al tocar una fila se abre el Hit del competidor, con el carrusel de todos sus Hits
  subidos.» (El Page Indicator dibuja ≈13 puntos con «4 Hits subidos»: error del mock.)

## PRF-06.1 — Perfil de otro competidor · Resumen + Cara a cara

- **Referencia**: Perfil/Flujo 06, r0c1 + r1c1 + r2c1 (marco x 1030–1420). Punto de partida: Ranking (Sentadilla,
  «Tap en un competidor»; QUÉ OCURRE «Punto de partida: en el ranking, el usuario toca a un competidor para ver su
  ficha.»).
- **Estructura**: C1 **ajena** (flecha atrás + «RANKING GLOBAL», tres puntos) → C2 (Resumen) → C3 (KG; mismos campos:
  «1.435,8 KG», «45 % / 27 % / 28 %», «PESO MUERTO 270 KG», «#5 de 18.492» con chevron) → **C7 Cara a cara** (Peso
  levantado) — **no hay tabla Mejores marcas** → Tab Bar con **Ranking** seleccionado (la ficha se apila dentro de la
  pestaña de origen).
- **Textos**: los de C1, C3 y C7.
- **Interacción**: atrás → origen; foto → PRF-08.1; tres puntos → PRF-09.1; «HITPOINTS» del cara a cara → PRF-06.2;
  segmento KG/HP de C3 y celda Ranking global como en el propio; pestañas Hits (no dibujada para otro, Q21) y
  Progreso → PRF-07.1.
- **Datos**: `GET /v2/users/{id}` del otro (`isOwn: false`) + `bests` propios para C7.
- **Notas del Figma**: QUÉ OCURRE «Sus datos y el cara a cara contigo.» DISEÑO «Mi perfil y el de otro competidor usan
  la misma ficha; cambian las acciones y aparece el cara a cara.» QUÉ OCURRE (Flujo 03) «Estás visitando el perfil de
  otra persona, no el tuyo. Arriba a la derecha están los tres puntos. Aquí no hay cromo: solo se puede compartir su
  enlace.»
- **Origen**: la etiqueta junto a la flecha dice «RANKING GLOBAL» aunque se llegue desde el ranking de un ejercicio
  (Q22). Ranking/Flujo 07 dice que tocar una fila abre el **Hit**, no la ficha (Q23).

## PRF-06.2 — Cara a cara en HitPoints

- **Referencia**: Flujo 06 · r0c1–r0c2, r1c1–r1c2 (marco x 1540–1930). Anotación «Cambia a HitPoints».
- **Estructura**: C7 con «HITPOINTS» seleccionado. El mock **sigue pintando kilos** en la tabla («227,5 KG»): en HP
  deberían ir los HitPoints de cada mejor marca (Q24).
- **Notas del Figma**: QUÉ OCURRE «El cara a cara también se puede ver en HitPoints.»

## PRF-06.3 — Perfil de otro · todavía sin Hits

- **Referencia**: Flujo 06 · «A Estados», r0c2 + r1c2 (marco x 2050–2440). Estado «Vacío».
- **Estructura**: C1 ajena + C2 con **Resumen** seleccionado y, en lugar del contenido, Empty State · Fantasma
  (Fotos): título «TODAVÍA SIN HITS», texto «Cuando Jorge suba su primer Hit lo verás aquí. Síguele para
  enterarte.». Sin botón.
- **Textos**: «Todavía sin Hits», «Cuando {nombre} suba su primer Hit lo verás aquí. Síguele para enterarte.»
  (no hay «seguir» en la app: Q25; nombre: Q14).
- **Datos**: `bests` vacío (y lista de Hits vacía).
- **Notas del Figma**: QUÉ OCURRE «Aún no ha subido Hits. Sin acción principal.»

## PRF-06.4 — Perfil de otro · error

- **Referencia**: Flujo 06 · r0c3 + r1c3 (marco x 2560–2950). Estado «Error».
- **Estructura**: C1 ajena **completa** (incluidos peso/altura/edad) + C2 + Empty State de error: icono «!» rojo en
  círculo rosa con anillo gris, título «NO SE HA PODIDO CARGAR», texto «La ficha de este competidor no responde ahora
  mismo. Inténtalo de nuevo en unos segundos.», Button primario rojo «REINTENTAR».
- **Interacción**: «Reintentar» repite la carga.
- **Notas del Figma**: QUÉ OCURRE «Se mantiene la cabecera y se ofrece reintentar.» Si falla `GET /v2/users/{id}` no hay
  peso/altura/edad que mantener (H14 / Q26).

## PRF-07.1 — Progreso de otro competidor

- **Referencia**: Perfil/Flujo 07, r0c1 + r1c1 (marco x 1030–1420). Anotación «Tap en Progreso». Punto de partida
  PRF-06.1 (QUÉ OCURRE «Punto de partida: en la ficha del competidor, el usuario toca «Progreso».»).
- **Estructura**: C1 ajena + C2 (Progreso) + C6 con textos en tercera persona + Tab Bar (Ranking).
- **Textos**: «Mejora total desde su primer Hit», «Su mejora», resto como PRF-02.1.
- **Datos**: `GET /v2/users/{id}/progress` (ajeno: solo Hits publicados no ocultos).
- **Notas del Figma**: QUÉ OCURRE «Cuánto ha mejorado en cada ejercicio desde que empezó.»

## PRF-08.1 — Visor de la foto (desde el perfil)

- **Referencia**: Perfil/Flujo 08, r0c1 + r1c1 (marco x 1030–1420). Anotación «Tap en su foto».
- **Estructura**: DS **Visor · Foto de perfil**, Origen = **Perfil**: fondo oscuro a pantalla completa (sin Tab Bar),
  botón cerrar (X blanca) arriba a la derecha, **foto cuadrada a todo el ancho** centrada en vertical, **sin anillo ni
  texto**.
- **Interacción**: se cierra con la X o deslizando hacia abajo.
- **Datos**: `profilePic` del perfil.
- **Notas del Figma**: QUÉ OCURRE «Su foto de perfil está arriba, junto al usuario.» QUÉ OCURRE «La foto tal cual,
  cuadrada y a todo el ancho, sin anillo ni texto: ya estás en su ficha. Se cierra con la X o deslizando hacia
  abajo.» DISEÑO «Desde el ranking el visor muestra la foto en círculo con su anillo, usuario y «Ver perfil». Si no
  tiene foto, tocar las iniciales no abre nada.» DS: «El botón de cerrar necesita etiqueta accesible.» «Fondo siempre
  oscuro.»
- **Propia**: tocar tu foto en tu perfil no está dibujado (el DS dice «Ampliar la foto de perfil desde el ranking o
  desde el perfil») (Q27).

## PRF-09.1 — Opciones del perfil

- **Referencia**: Perfil/Flujo 09, r0c1 + r1c1 (marco x 1030–1420). Anotación «Tap en los tres puntos». También
  Flujo 03 · r7c1. Descripción del flujo: «Los tres puntos del perfil de otro usuario abren sus opciones: denunciar el
  perfil (se elige el motivo y se envía) o compartirlo.»
- **Estructura**: velo + hoja: Sheet Header «OPCIONES DEL PERFIL» + «CERRAR»; dos filas opción (fondo gris claro,
  radio ≈12): «COMPARTIR PERFIL» / «ENVÍA EL ENLACE DE ESTE PERFIL» y «DENUNCIAR PERFIL» / «AVISA SI INCUMPLE LAS
  NORMAS». Sin fila «Cancelar».
- **Textos**: «Opciones del perfil», «Cerrar», «Compartir perfil», «Envía el enlace de este perfil», «Denunciar
  perfil», «Avisa si incumple las normas».
- **Interacción**: Compartir perfil → PRF-09.4; Denunciar perfil → PRF-09.2.
- **Notas del Figma**: QUÉ OCURRE (Flujo 03) «Los tres puntos abren «Opciones del perfil» con dos acciones: «Compartir
  perfil» y «Denunciar perfil». El usuario elige «Compartir perfil».» DESARROLLO ««Denunciar perfil» sigue el Flujo 09.
  «Compartir perfil» abre la hoja de compartir con solo el enlace (siguiente paso).»

## PRF-09.2 — Denunciar perfil

- **Referencia**: Flujo 09 · r0c1–r0c2, r1c1–r1c2 (marco x 1540–1930). Anotación «Tap en Denunciar perfil».
- **Estructura**: hoja: Sheet Header «DENUNCIAR PERFIL» + «CERRAR»; texto «Selecciona el motivo. Revisaremos tu
  denuncia y actuaremos si incumple las normas.»; cuatro filas opción de **selección única** (seleccionada = fondo
  negro, texto blanco, check; dibujada «Contenido inapropiado»); Button primario rojo «ENVIAR DENUNCIA».
- **Textos** (título / subtítulo de cada motivo, mayúsculas por estilo):
  - «Contenido inapropiado» / «Imágenes o textos no aptos» → `inappropriate_content`
  - «Spam o engaño» / «Publicidad o información engañosa» → `spam`
  - «Acoso o lenguaje ofensivo» / «Insultos, amenazas o discriminación» → `offensive_language`
  - «Otro motivo» / «Cuéntanos qué ocurre» → `other`
  - «Enviar denuncia».
- **Estados**: selección inicial (¿ninguna y botón deshabilitado?), enviando y error **no dibujados**; **no hay campo
  de comentario** aunque «Otro motivo» diga «Cuéntanos qué ocurre» (Q28).
- **Interacción**: «Enviar denuncia» → `POST /v2/users/{id}/report` `{reason, comment?}` → PRF-09.3.
- **Datos / errores**: 201 `{reportId}`; `USER_SELF_REPORT` (no puede ocurrir: la opción solo existe en perfiles
  ajenos), `USER_REPORT_REASON_INVALID`, `RANK_COMMENT_INVALID` (comentario > 1000), `USER_NOT_FOUND`. Repetir se
  permite (D21).

## PRF-09.3 — Denuncia enviada

- **Referencia**: Flujo 09 · r0c2 (marco x 2050–2440). Estado «Confirmación». Anotación «Tap en Enviar denuncia».
- **Estructura**: la hoja se cierra; la ficha queda como estaba y aparece el Toast (C9) con check «Denuncia enviada.
  Gracias por avisarnos.».

## PRF-09.4 — Compartir perfil de otro (solo enlace)

- **Referencia**: Flujo 09 · r0c2–r0c3, r1c3 (estado «Alternativa»); Flujo 03 carril azul «AL VISITAR EL PERFIL DE
  OTRA PERSONA · SOLO ENLACE · SIN CROMO», r6c1–r6c4 y r7c1–r7c4.
- **Estructura**: hoja: Sheet Header «COMPARTIR PERFIL» + «CERRAR»; texto; campo de solo lectura (Text Field con borde,
  radio ≈8) con «hitbosss.app/jorge_ruiz» (en la app, el enlace del API sin el esquema, F15.18) e icono share a la
  derecha; Button primario rojo «COMPARTIR ENLACE»; Button
  negro «COPIAR ENLACE».
- **Textos**: «Compartir perfil», «Cerrar», «Comparte el enlace de este perfil para que otros competidores vean sus
  Hits y su posición en el ranking.» (versión del Flujo 09; el Flujo 03 dice «… de tu perfil … tus Hits y tu
  posición…», incorrecto para otro: se usa la del Flujo 09), «hitbosss.app/{username}», «Compartir enlace», «Copiar
  enlace», «Enlace copiado».
- **Interacción**:
  - «Compartir enlace» → hoja del sistema con «JORGE_RUIZ · Perfil» y el enlace; la app elegida recibe el enlace
    (Android `ACTION_SEND`). El mensaje dibujado en WhatsApp es «Mira mi perfil en HitBosss» (incorrecto para otro:
    Q29).
  - «Copiar enlace» → copia el enlace; el botón pasa a «ENLACE COPIADO» (sin icono en este carril); Toast «Enlace
    copiado»; háptica de éxito; la hoja no se cierra.
  - Icono share del campo: no definido; se trata como «Compartir enlace» (se deduce).
- **Notas del Figma**: subtítulo del carril «Solo enlace, sin cromo. Al visitar el perfil de otra persona, los tres
  puntos ofrecen «Compartir perfil» y «Denunciar perfil»; «Compartir perfil» solo comparte o copia su enlace. El
  cromo existe únicamente en tu propio perfil.» QUÉ OCURRE «Sin cromo, la hoja solo ofrece «Compartir enlace» y «Copiar
  enlace». Se abre desde Opciones del perfil (Flujo 09).» QUÉ OCURRE ««Compartir enlace» abre la hoja nativa del
  sistema con el enlace de esa persona.» DESARROLLO «Compartir nativo con Intent.ACTION_SEND y el enlace
  hitbosss.app/username de esa persona.» QUÉ OCURRE «La app elegida recibe el enlace. Aquí termina el flujo.» QUÉ
  OCURRE «Misma hoja, otra salida: el usuario elige «Copiar enlace».» QUÉ OCURRE «Se copia hitbosss.app/username de esa
  persona; el botón pasa a «Enlace copiado» y aparece un aviso. La hoja no se cierra. Aquí termina el flujo.» DISEÑO
  «Háptica de éxito al copiar.»

## Enlaces del perfil y del Hit (F15.18)

> **F15.18 (2026-11-29)**: el dominio `hitbosss.app` no existe ni está previsto. Lo que el Figma pinta como
> `hitbosss.app/<usuario>` (y `hitbosss.com/…`) se sustituye por los enlaces del API.

- Perfil: se comparte y se copia `<base del API>/api/deeplink/profile/<userId>` (por id, no por nombre: cambiar de
  nombre ya no rompe el enlace). El API responde 302 a `hitbosss://profile/<userId>`; la app abre la ficha
  (`GET /v2/users/{id}`; si no existe, «Enlace no disponible», PRF-N04). El campo de PRF-09.4 lo enseña sin el esquema;
  se copia y se comparte con él (Q20).
- Hit: «Copiar enlace» de Compartir Hit copia `<base del API>/api/deeplink/hit/<hitId>` → 302 a `hitbosss://hit/<hitId>`
  → Ver Hit (`GET /v2/hits/{id}`, carrusel por `ownerBests`; `HIT_NOT_FOUND` → «Hit no disponible»). Un id que no es un
  entero positivo (`hitbosss://hit/abc`) → «Hit no disponible» sin pedir nada.
- `hitbosss://group|event/<id>` (Comunidad, fuera de la 4.0) y los desconocidos abren la app sin destino.
- Sin App Links ni `autoVerify` (el manifest solo declara el esquema `hitbosss`). La vista previa Open Graph del Figma
  (tarjeta de WhatsApp) no existe: el enlace del API no tiene página.

## PRF-N04 — Abrir un enlace de perfil (Figma 2026-11-28 · Perfil · Flujo 04; F15.7)

- **Pantallas**: 04.1 chat con el enlace («Días después, alguien toca el enlace de un perfil que le enviaron.») ·
  04.2 **Perfil no disponible** · 04.3 Ranking («Desde el ranking puede buscar al competidor.») · 04.4 Acceso sin
  sesión («Si quien toca el enlace no ha iniciado sesión, primero se abre Acceso.») · 04.5 Iniciar sesión («Rellena
  sus datos y entra.») · 04.6 perfil del enlace («Al entrar se abre directamente el perfil del enlace.») · 04.7 **Sin
  conexión**.
- **Componente nuevo «Pantalla / Enlace no disponible»** (variantes Perfil y Hit; `feature/link/LinkUnavailableScreen`):
  `Header` Nav sin acciones + Empty State centrado sobre 96 de relleno inferior.
  - 04.2: cabecera «Perfil» · «Perfil no disponible» · «No podemos mostrar este perfil. Comprueba el enlace o busca al
    competidor.» · «Ir al ranking». Nota: «El perfil cambió de nombre, se borró o no se puede mostrar. Un único
    mensaje para todos los casos.» Empty State Invitado con el emblema `person`.
  - 04.7: cabecera «Enlace» · «Sin conexión» · «No hemos podido abrir el enlace. Revisa tu internet.» · «Reintentar»
    («Sin internet al abrir el enlace. «Reintentar» vuelve a cargarlo.»).
  - «Ir al ranking», la flecha y el atrás del sistema llevan al **Ranking**; en 04.2 y 04.7 no hay barra de pestañas.
- **Android (F15.7)**: solo cuando el perfil se abre **por un enlace** (`fromLink` en la ruta); desde la app, el perfil
  sigue con su Empty State. Sustituye a `profile_not_found_*` en ese caso. 04.4–04.6 ya estaban (el enlace espera a
  la sesión, `AppLinksViewModel`). D7: formato y parseo de enlaces sin tocar.
- El enlace de **Hit** (Compartir · Flujo 18) usa la misma pantalla: SHR-18 abajo y `ranking.md` RNK-07.1.

---

## ANI-SH — Vídeo de Compartir Hit

> Es un vídeo, no una pantalla: «se genera en el dispositivo (o en servidor) y se comparte como archivo». Se lanza
> desde «Compartir» del visor de un Hit (`ranking.md`) y desde «Compartir» de Hit publicado (`upload.md`: «abre la hoja
> de Compartir Hit»). Referencias de movimiento: `hitbosss-marcos-60kg.mp4`, `hitbosss-rustam-final.mp4`,
> `hitbosss-fran-final.mp4` (no están en el repo de Figma exportado; pedirlos).

- **Referencia**: Animaciones · Compartir Hit (r0c0–r0c1); Documentación · Compartir Hit (r0c0–r2c0); Storyboard ·
  Compartir Hit (r0c0–r3c2, 14 fotogramas + 2 variantes).
- **Formato de salida** (literal): «Vertical 9:16, 1080×1920 px, 30 fps, códec H.264 en MP4, con pista de audio AAC
  (el sonido del levantamiento y la música del cierre).» «Duración total = duración del levantamiento + flash + ≈10,2 s
  fijos. En el vídeo de Marcos son 17,2 s: el flash cae en 7,07 s; en Rustam en 8,0 s y en Fran en 8,57 s.» «Todo lo
  que ocurre desde el flash tiene siempre la misma duración y los mismos tiempos; solo cambia la fase 1, que depende del
  vídeo grabado.»

### Línea de tiempo (vídeo de Marcos; `F` = instante del flash = 7,07 s)

| Tramo | Absoluto | Relativo a F | Qué pasa (literal / storyboard) |
|---|---|---|---|
| Vídeo del Hit con cabecera | 0,00–7,07 s | −duración → 0 | «01 · El vídeo del Hit»: vídeo tal cual con la cabecera superpuesta: avatar, nombre, ejercicio, peso en pequeño y logo. «02 · Fin del levantamiento» (6,97 s): último instante del vídeo sin tratar |
| Flash blanco | 7,07–7,23 s | 0 → +0,16 | «03 · Flash»: un fotograma de blanco: marca el paso del vídeo a la tarjeta de datos |
| Vídeo se apaga | 7,23–7,75 s | +0,16 → +0,68 | «04»: desaparece el color y el vídeo queda en gris oscuro bajo un velo |
| El peso crece | 7,75–8,25 s | +0,68 → +1,18 | «05»: la cabecera pasa a ser el titular: la cifra del peso y KG ocupan el centro. «06 · Solo el peso» (8,25 s) |
| HitPoints (cuenta) | 8,25–9,00 s | +1,18 → +1,93 | «07 · HitPoints entra»: aparece la fila y cuenta hasta su valor (73,1 → 74,2) |
| Ranking global (cuenta) | 9,00–9,75 s | +1,93 → +2,68 | «08»: la posición cuenta hacia abajo hasta el puesto real (#187 de camino al #3) |
| Medalla y nivel | 9,75–10,25 s | +2,68 → +3,18 | «09 · Puesto y nivel»: medalla del puesto (#3, bronce) y el nivel en grande (PRINCIPIANTE) |
| Etiqueta y fecha | 10,25–10,50 s | +3,18 → +3,43 | «10»: entra la etiqueta (SUPERAS TU RÉCORD · +5 KG) y la fecha del Hit |
| Se mantiene la tarjeta | 10,50–13,75 s | +3,43 → +6,68 | «La tarjeta se mantiene unos 3 s para que se pueda leer» |
| Corte rojo | 13,75–14,00 s | +6,68 → +6,93 | «11»: un tajo rojo entra por la esquina y barre la pantalla: transición al cierre |
| Isotipo | 14,00–14,75 s | +6,93 → +7,68 | «12»: fondo de podio oscuro con foco de luz; aparece el isotipo (la S) |
| HitBosss y lema | 14,75–15,25 s | +7,68 → +8,18 | «13»: entra el logotipo con el lema «Demuestra · Compite · Mejora» |
| Botones de tiendas | 15,25–17,20 s | +8,18 → +10,13 | «14»: aparecen los botones de App Store y Google Play; se mantiene hasta el final |

«Los tiempos son aproximados (medidos sobre el vídeo a 4 fotogramas por segundo). Las barras son orientativas: lo
importante es el orden y que desde el flash la secuencia es fija.» Contadores: «cuentan con curva de frenada larga,
igual que el resto de la app (curva standard, cubic-bezier .5, 0, .15, 1)». Valor inicial de los contadores: no se
dice; del storyboard se deduce HitPoints desde 0 y el puesto desde el total «de N» hacia abajo (Q31).

### Capas y composición (medidas sobre el storyboard, en px del vídeo 1080×1920, aprox.)

- **Fase 1 · cabecera** (fija): avatar circular ≈95 con anillo fino dorado, a x ≈78, y ≈265; a su derecha el **usuario**
  en mayúsculas condensado negrita blanco (≈56); **logo HitBosss** (isotipo rojo + logotipo blanco cursiva) arriba a la
  derecha, alineado con el avatar; debajo, nombre del ejercicio en **mayúsculas pequeñas con tracking** («PRESS
  BANCA», ≈24) y el **peso** (cifra grande ≈130 + «KG» pequeño). «Esa cabecera es la misma que luego crece en la fase
  2». Vídeo a pantalla completa «recortado a 9:16», con su audio.
- **Fase 2 · tarjeta de resultado**: fondo = vídeo **sin color y oscurecido bajo un velo** (en el storyboard el
  fotograma de fondo no cambia: se deduce que es el último fotograma congelado, Q32). Avatar, usuario y logo siguen
  arriba; la cifra del peso crece (≈300 de alto; «tamaño de la cifra según los dígitos»). Debajo, filas separadas por
  líneas finas blancas translúcidas, de x ≈78 a ≈905:
  - «HITPOINTS» (Label con tracking, gris) → «74,2» + «HP» (≈90, alineado a la derecha).
  - «RANKING GLOBAL» → **medalla** (rectángulo redondeado: #1 oro, #2 plata, #3 bronce, texto oscuro «#3»; del #4 en
    adelante número sin medalla) + «de 10.482».
  - «NIVEL» → nombre del nivel muy grande («PRINCIPIANTE», «AVANZADO», «ÉLITE»).
  - Última línea: **etiqueta** roja (fondo rojo de marca, texto blanco con tracking) a la izquierda y **fecha**
    («15 NOV 2026», gris con tracking) a la derecha. Sin etiqueta, la fecha pasa a la izquierda (variante Fran).
- **Fase 3 · cierre de marca**: tajo rojo que entra por la esquina superior izquierda y barre; fondo negro con
  **podio** abajo y **foco** de luz desde arriba; **isotipo S** rojo centrado (≈ 40 % del alto), **logotipo
  «HitBosss»** blanco cursiva debajo, **lema** «DEMUESTRA ■ COMPITE ■ MEJORA» (blanco con tracking, cuadrados rojos
  como separadores) y los **badges** «Disponible en App Store» y «Disponible en Google Play».

### Datos variables (literal) y de dónde salen

| Dato (Figma) | Fuente |
|---|---|
| «Cabecera: avatar, nombre de usuario, ejercicio (Press banca, Sentadilla…), peso en KG (60, 100, 285) y tamaño de la cifra según los dígitos.» | `GET /v2/hits/{hitId}` → `user.profilePic`, `user.username`, `exercise`, `total` |
| «HitPoints: valor con 1 o 2 decimales (74,2 · 158,89).» | `hitPoints` |
| «Ranking global: puesto y total (#3 de 10.482 · #1 de 1.412). La medalla cambia con el puesto: #1 oro, #2 plata, #3 bronce; del #4 en adelante, número sin medalla.» | `position` (D4, sin filtros; `null` si el Hit ya no cuenta, Q33) + total de competidores: **no está en `HitDetail`** → `GET /v2/ranking/{sport}/summary` `items[exercise].total` (H10) |
| «Nivel: PRINCIPIANTE, AVANZADO, ÉLITE… en grande, con su nombre.» | `levelWeight` o `levelHitPoints` (Q34). Nombres: beginner «Principiante», noob «Novato», intermediate «Intermedio», advanced «Avanzado», elite «Élite» |
| «Etiqueta: «SUPERAS TU RÉCORD · +5 KG» (rojo) si mejora su marca; «NUEVO RÉCORD» en el vídeo de Rustam; sin etiqueta si no hay récord que superar (Fran).» | `improvement` (> 0 → «Superas tu récord · +{n} KG»; `null` → sin etiqueta). Regla de «NUEVO RÉCORD»: Q35 |
| «Fecha del Hit en formato «15 NOV 2026».» | `performedAt` |
| «Duración del levantamiento (fase 1): variable.» | Vídeo (`videoUrl`); desde dónde se recorta: Q36 (`segments.liftStart`) |

«Los números deben salir del servidor, no calcularse en el dispositivo.» El usuario en el vídeo de Marcos sale «MARCOS
VIDAL» (sin «_») y en el de Fran «FRAN_06H12»: se usa `username` tal cual.

### Para desarrollo (literal del Figma)

1. «Entrada: el vídeo grabado del Hit + los datos del Hit (los de la lista anterior). Los números deben salir del
   servidor, no calcularse en el dispositivo.»
2. «Composición: capa de vídeo con su audio; capa de cabecera; capa de velo oscuro; capas de filas de datos que entran
   en secuencia; escena final de marca (fondo, isotipo, logotipo, lema, botones de tiendas).»
3. «Los tiempos desde el flash son fijos (tabla y línea de tiempo de arriba). Los contadores (HitPoints, ranking)
   cuentan con curva de frenada larga…»
4. «iOS: AVFoundation … Android: **Media3 Transformer con efectos y OverlayEffect**. Alternativa en servidor: generar
   con ffmpeg a partir de plantilla y devolver el MP4.»
5. «Exportar a 1080×1920, 30 fps, H.264 + AAC y abrir la hoja de compartir del sistema con el archivo. No se pide que
   el usuario edite nada antes de compartir.»
6. «A confirmar con producto: si el cierre de marca se puede omitir (por ejemplo en vídeos para el propio perfil) y si
   la música del cierre necesita licencia propia.» (Q37)

### Cómo se genera en Android (Media3 1.5.1, ya en el proyecto)

- `Composition` con una secuencia de vídeo: (1) el vídeo del Hit recortado (`ClippingConfiguration`) con
  `Presentation` a 1080×1920 **recortando para llenar** (hoy `LAYOUT_SCALE_TO_FIT`, que deja bandas) y un
  `OverlayEffect` con la cabecera; (2) un ítem de imagen (último fotograma extraído con `MediaMetadataRetriever`) de
  duración fija ≈10,13 s con efectos: desaturación (`RgbFilter.createGrayscaleFilter()` o `HslAdjustment`), velo y
  **overlays animados por tiempo** (`CanvasOverlay`/`TextureOverlay` que dibujan según `presentationTimeUs`: flash,
  crecimiento del peso, filas con contadores y easing `.5,0,.15,1`, medalla, etiqueta, corte rojo, escena de cierre).
  El cierre puede ir como overlays del mismo ítem o como ítems de imagen del fondo de podio.
- Audio: el del vídeo en la fase 1 y la **música del cierre** como segunda secuencia de audio de la `Composition`
  (se mezclan). Para los ítems de imagen hace falta pista de audio (silencio generado por el Transformer).
- `H.264` + `AAC`, 30 fps (`setFrameRate(30)` en los ítems de imagen). Exportar a caché, compartir con `FileProvider` +
  `ACTION_SEND` `video/mp4` (como hoy).
- Estado de la app mientras se genera (progreso, cancelar, error) **no dibujado** (Q38). Hoy: `HitActionsViewModel.exporting`
  + reintento sin efectos y, si falla, se comparte el vídeo crudo.
- Assets nuevos a exportar del Figma: fondo de podio con foco, isotipo, logotipo, lema, badges oficiales de las dos
  tiendas, música (licencia), tajo rojo. Hoy hay `im_outro_bg` (manAndWoman), `im_logo_color_white`,
  `im_badge_app_store`, `im_badge_google_play` (recreado, no oficial): el cierre nuevo no los usa salvo el logo.

## SHR — Compartir un Hit (página Sharering del Figma del 2026-11-28) — hecho (F15.13a–d)

> Hecho en **F15.13a–d** (D8). El enlace, como está hoy (D7). Fuera: música (B51), vista previa Open Graph y enlace
> diferido (D7) y el «Facebook App ID» de Instagram (B26).
>
> **Cómo quedó en Android (F15.13d)**: `feature/hit/share/ShareHitViewModel` + `ShareHitHost`. Destinos: **Stories**
> → Instagram (con App ID, `com.instagram.share.ADD_TO_STORY` con el vídeo o la tarjeta de fondo y Minimal como sticker
> `interactive_asset_uri`; **sin App ID, que es lo de hoy, `ACTION_SEND` a Instagram como el cromo**, B26; sin
> Instagram, la hoja del sistema); **TikTok** (`com.zhiliaoapp.musically` o `com.ss.android.ugc.trill`) y **WhatsApp**
> (`com.whatsapp`), el archivo directo si están (`<queries>` en el manifiesto); si no, la hoja del sistema; **Más**, la
> hoja del sistema (con `ClipData` y título para su vista previa); **Guardar**, MediaStore (`Movies/HitBosss` o
> `Pictures/HitBosss`; en Android 8–9 pide `WRITE_EXTERNAL_STORAGE` como el cromo, y denegado avisa con «Ajustes»). Con
> un vídeo: diálogo «Preparando tu vídeo» (16.2, la hoja se oculta y vuelve al acabar, al cancelar o con el error);
> error 16.6 = la hoja con el Toast «No se pudo preparar el vídeo. Inténtalo de nuevo.» + «Reintentar» (repite formato y
> destino; sin conexión, el texto de sin conexión). 16.7 = Toast «Vídeo guardado en la galería» / «Imagen guardada en
> la galería» (copy propio) + «Ver» (abre el archivo guardado). Los Toast van abajo dentro de la hoja (B31; el Figma los
> pinta arriba). La barra de 16.2 es la del DS (4 de alto, A20). «Ver» del Toast «Enlace copiado» (17.2): descartado
> (no hay nada que abrir: el enlace es el del Hit que ya estás viendo). Los archivos que se comparten van a
> `files/shared/` (fuera de la caché, que el sistema vacía con el disco casi lleno al abrir la hoja).

- **SHR-15 · Compartir un Hit** (15.1–15.6): «Compartir» en Ver Hit abre una **hoja «Compartir Hit»** con dos
  pestañas. «Dos decisiones: qué compartir (pestaña y carrusel) y dónde (fila de destinos). El enlace siempre está
  visible.»
  - **Vídeo** (carrusel): **Épico** primero (el de ANI-SH: «tu levantamiento y, al cortar, tus datos»), **Limpio A**
    («solo el logo y el cierre de marca») y **Limpio B** («nombre, ejercicio y peso fijos en pantalla, más el logo y el
    cierre»).
  - **Imagen**: **Tarjeta** con tus datos, «se desliza entre fondo oscuro y claro», y **Minimal** («PNG transparente con
    tus datos, la marca y el usuario, para pegar sobre tu foto o vídeo»).
  - Fila de destinos: Stories · TikTok · WhatsApp · Más · Guardar, y «Copiar enlace» siempre visible.
- **SHR-16 · Instagram Stories** (16.1–16.7): con un vídeo, «Preparando tu vídeo» · «Estamos generando tu Hit en alta
  calidad. Solo tarda unos segundos.» con **barra de progreso real** y «Cancelar» (Diseño: «El texto no promete tiempo
  exacto. Si tarda más de 15 s, se mantiene la barra y se ofrece cancelar.»); se abre Instagram con el vídeo como
  Story; con Minimal, el PNG como **sticker** («Se puede mover y cambiar de tamaño.»). Error: «la hoja se mantiene y un
  aviso con icono indica que se reintente» («No se pudo preparar el vídeo. Inténtalo de nuevo.» + «Reintentar»).
  Guardar: «el archivo va a la galería del teléfono y se confirma con un aviso».
- **SHR-17 · Compartir enlace** (17.1–17.5): Toast «Enlace copiado» + «Ver»; «La hoja no se cierra por si quiere
  compartir también un formato.»; háptica de éxito. Vista previa Open Graph con fondo negro y el logo, sin datos. Con
  la app, App Link a Ver Hit; sin ella, la tienda y el Hit tras instalar (**enlace diferido**: fuera por D7).
- **SHR-18 · Enlace de Hit no disponible** (Compartir · Flujo 18, petición 10; **hecho en F15.7**): cabecera «Hit» ·
  «Hit no disponible» · «No podemos mostrar este Hit. Comprueba el enlace o descubre otros Hits en el ranking.» · «Ir
  al ranking» (emblema `videocam_off`); sin conexión, la variante de PRF-N04.7. No dice el motivo (borrado, archivado
  o no visible). Solo si el Hit se abre por enlace y antes de haberlo visto; sustituye a `hit_own_not_found` en ese
  caso.
- **Imágenes**: la página Imágenes trae las de Compartir (vídeos, tarjetas, sticker); el cierre de Compartir ya usa la
  foto del podio (F15.1). La música sigue en GA-DESIGN (B51).

---

## Gestionar Hits propios y Hits ocultos (no dibujado)

> **Superado** por el Figma del 2026-11-28: Perfil · Flujos 11–13 (PRF-N11–N13, abajo; F15.3 y F15.4) y Ajustes ·
> Flujo 09 (SET-N09). «Ocultar» pasa a llamarse **«Archivar»** en todos los textos. Lo de esta sección queda como
> histórico (los endpoints siguen valiendo).

El plan los mete en la 4.0.0 («gestionar Hits propios»; P18 «Ajustes … más Hits ocultos») y el contrato los cubre,
pero **el Figma no dibuja ninguna pantalla, menú ni confirmación** para ocultar, editar o borrar un Hit propio, ni la
pantalla «Hits ocultos» (sources §B: «Pantallas pendientes en el Figma»). No se inventa UI: Q4 y Q5. Lo que da el API:

| Acción | Endpoint v2 | Notas |
|---|---|---|
| Ocultar / mostrar | `PATCH /v2/hits/{hitId}/visibility` `{hidden}` → `{hitId, hidden}` | Sale/vuelve al ranking al momento (D27) |
| Editar datos | `PATCH /v2/hits/{hitId}` `{segments, unit?}` → `HitDetail` | Solo `segments` (pesaje e inicio del levantamiento). **El peso no se edita** (D12): se borra y se sube otro |
| Cambiar el vídeo | `POST /v2/hits/{hitId}/video` `{video, segments}` → `upload`; luego PUT + `complete` | Mismo ciclo que la subida (`upload.md`) |
| Borrar | `DELETE /v2/hits/{hitId}` (sin `onlyPending`) → 204 | Borra en cualquier estado (D24) |
| Lista de ocultos | `GET /v2/hits/hidden?offset&limit&unit` → `HitSummary[]` (`isHidden: true`, `status: beaten`, `position: null`) | Para Ajustes · Hits ocultos (`settings.md`) |
| Ajeno | — | `HIT_NOT_FOUND` en todas (no 403) |

Hoy (v1, Android): pulsación larga en una miniatura → hoja Ocultar / Editar / Eliminar → `HitPopup` de confirmación;
Ajustes → «HITs ocultos» con restaurar y borrar.

## PRF-N11 — Archivar un Hit (Perfil · Flujo 11; F15.3, F15.4)

- **11.1** Mis Hits · Superados: «En Mis Hits, mantener pulsada la miniatura de un Hit abre su menú.»
- **11.2** «Menú · Hit» (C10): «El menú ofrece Editar inicio, Archivar y Eliminar. Eliminar va en rojo, con icono
  rojo.»
- **11.3** Toast «Hit archivado» + «Deshacer»: «El Hit desaparece de tu perfil al momento. «Deshacer» lo devuelve a su
  sitio.» (el Deshacer es solo de Android).
- **Android**: igual desde Perfil y desde Ver Hit; «Deshacer» = `PATCH /v2/hits/{id}/visibility {hidden:false}`
  (`UndoArchive`), 8 s (B31). Producto del Figma: «Si es tu mejor marca, sigue en el ranking y sigue contando en tus
  métricas»; **D1**: el archivado **no** cuenta en el ranking (como el API), y los textos lo dicen así. Por un enlace,
  un Hit archivado da «Hit no disponible» (SHR-18). Fuera los textos «Ocultar» y «oculto(s)».

## PRF-N12 — Editar el inicio de un Hit (Perfil · Flujo 12; F15.3)

- **12.1** menú → «Editar inicio». **12.2** «Se abre Revisar Hit con el inicio actual marcado. El botón dice «Guardar
  cambios».» (Revisar Hit en modo edición: `upload.md` UPL-09.6, con −1s/+1s y los tiradores). **12.3** «El usuario
  mueve el inicio un segundo antes (0:13) y guarda.» **12.4** «Vuelve a tu perfil con un toast de confirmación. El Hit
  se reproduce desde el nuevo inicio.» Toast «Inicio del Hit guardado».
- **Datos**: solo el segundo de inicio, `PATCH /v2/hits/{id}` `{segments}` (el peso no se edita, D12).
- **Superado**: título «Editar inicio», botón «Guardar inicio» y Toast «Inicio guardado.» de F6.4.

## PRF-N13 — Eliminar un Hit (Perfil · Flujo 13; F15.3)

- **13.1** menú → «Eliminar». **13.2** Dialog Destructive «¿Eliminar este Hit?» · «Se borrará el vídeo de tu
  {ejercicio} de {peso} y dejará de contar en tus métricas. No se puede deshacer.»; si es el Hit que cuenta en el
  ranking, además «Saldrás del ranking de {ejercicio} o contará tu siguiente mejor Hit». Botones «Cancelar» /
  «Eliminar». **13.3** Toast «Hit eliminado» («El Hit desaparece de tu perfil.»).
- **Datos**: `DELETE /v2/hits/{id}` (D24). Desde Ver Hit, al borrar se vuelve atrás.
- **Superado**: el diálogo genérico de F6.4.

---

## Huecos frente al API

| # | Hueco | Propuesta |
|---|---|---|
| H1 | **StreetHIT** (Dominada, Muscle-up, Fondo) en reparto, tabla, filtro, cromo y progreso; v2 no tiene ese deporte | No pintar StreetHIT en la 4.0.0 (2 disciplinas) hasta que exista; ver Q1 |
| H2 | **Ranking global** «#7 de 18.492» (celda C3, PRF-05, cara a cara «#3/#4»): no hay endpoint ni campo | Backend: `globalPosition`/`globalTotal` (kg y hp) en `UserProfile` + `GET /v2/ranking/global` si entra; si no, ocultar la celda (Q2) |
| H3 | **RK de disciplina** (fila «POWERHIT … #3») y subtotales: `bests` solo trae ejercicios | **Resuelto (F15.45, API F6.20)**: `officialPositions` en `UserProfile`, propio y ajeno |
| H4 | **Fotograma de la miniatura**: `HitSummary` no trae `segments` y en v2 `performedAt` es una **fecha** (D5); el código de hoy usa `performedAt` como segundo del vídeo | Backend: añadir `segments` (o `liftStart`) a `HitSummary`. Si no, fotograma fijo (p. ej. 1 s) |
| H5 | **Ocultos dentro de `/users/{id}/hits`**: el dueño los recibe mezclados (`isHidden: true`, `status: beaten`), así que «SUPERADOS · N HITS» y los totales los cuentan | Backend: parámetro `includeHidden` (por defecto `false`) o excluirlos y dejarlos solo en `/hits/hidden`. Si no, filtrar en cliente y aceptar contadores desajustados |
| H6 | **Contadores por disciplina** de la hoja de filtro («8 Hits») | Dos peticiones `sport=…&limit=1` (leer `total`), o que backend devuelva contadores por deporte/estado |
| H7 | **Filtro multiselección** de disciplinas frente a `sport` de un solo valor | Con 2 deportes basta: una marcada → `sport=`; ninguna o las dos → sin `sport` |
| H8 | **Cara a cara**: totales HP calculables (suma de `hitPoints`), puestos no (H2) | Sin puestos hasta H2 |
| H9 | **Resuelto (F15.46)**: `/progress` trae `goal` por ejercicio (API F6.21). Histórico: **«Objetivo»** de la barra de progreso: `/progress` no lo trae | Si es el objetivo de Métricas: v1 `GET metrics/strength/{exercise}/goal` (solo del usuario de la sesión; del rival no hay). Si es solo la escala, nada (Q12) |
| H10 | Vídeo de compartir: «de N» participantes no está en `HitDetail` | `GET /v2/ranking/{sport}/summary` (sin filtros) o añadir `rankingTotal` a `HitDetail` |
| H11 | Vídeo de compartir: «NUEVO RÉCORD» frente a «SUPERAS TU RÉCORD · +5 KG» | Solo hay `improvement`/`previousPosition`; la regla de «NUEVO RÉCORD» no está definida (Q35) |
| H12 | Nombre del rival («JORGE», «Cuando Jorge suba…»): v2 no da nombre (P10, sin `fullname`) | Usar `username` (Q14) |
| H13 | Error de la ficha ajena «Se mantiene la cabecera» con peso/altura/edad: si falla `GET /v2/users/{id}` no hay esos datos | Cabecera con lo que trae el origen (`UserRef`: usuario, foto, país) y «—» en el resto, o caché (Q26) |
| H14 | Denuncia: el API admite `comment` (≤1000) y el Figma no dibuja campo | Q28 |
| H15 | Progreso propio incluye entrenamientos sin vídeo (D13, P14) pero el texto dice «desde tu primer Hit» | Aceptar o cambiar el texto (Q39) |
| H16 | `by-username` es sensible a mayúsculas | (Histórico, F15.18: el enlace va por id y `by-username` no se usa.) El enlace siempre con `username` exacto; nunca pasarlo a minúsculas |
| H17 | `GET /users/{id}/hits` y `/progress` con `{id}` inexistente: pendiente en el contrato (`USER_NOT_FOUND` o vacío) | Tratar ambos como «no encontrado» |
| H18 | «N Hits subidos» no está en el perfil (solo en el visor, `HitDetail.user.hitsCount`) | Nada: el perfil no lo pinta. Tampoco hay **nivel global** en la cabecera (no se pinta) |

## Preguntas y contradicciones del Figma

| # | Pregunta / contradicción | Referencia | Propuesta |
|---|---|---|---|
| Q1 | StreetHIT se dibuja en todo el perfil (y la ficha DS la llama **BODYHIT**), pero el plan lo deja para después y v2 no lo tiene. ¿Se pinta con 2 disciplinas en la 4.0.0? | Flujo 01 r0c0/r1c0; DS Ficha de estadísticas r1c0 («BODYHIT») | 2 disciplinas; tabla, leyenda y filtro sin StreetHIT |
| Q2 | **Ranking global** (celda y pantalla PRF-05) dibujado; plan «4.1»; sin API. ¿Se oculta la celda en la 4.0.0? Si entra: definición («los **once** ejercicios oficiales», pero el catálogo dibujado tiene 10), paginación, «Tu posición», vacío, qué Hit abre la fila | Flujo 01 r0c0; Flujo 05 r0c1–r1c2 | Ocultar la celda y PRF-05 hasta H2 |
| Q3 | **Cara a cara** dibujado; plan «4.1». ¿Entra? (Calculable salvo puestos) | Flujo 06 r1c1 | Si entra, sin «#3/#4» |
| Q4 | **Resuelta** por el Figma del 2026-11-28 (PRF-N11–N13, C10; F15.3/F15.4). Histórico: **Gestionar Hits propios** (ocultar, editar, borrar): no hay diseño. ¿Dónde vive (pulsación larga en la miniatura, menú en el visor de tu Hit)? ¿Confirmaciones y textos? El visor de tu propio Hit dibuja «Denunciar» (el API lo rechaza con `RANK_SELF_REPORT`) | Ninguna página; Ranking/Flujo 06 r0c2 | Pedir pantallas; mientras, el comportamiento de hoy |
| Q5 | **Resuelta** (SET-N09, F15.4; D1). Histórico: **Hits ocultos** (P18) no aparece en la lista de Ajustes dibujada. ¿Dónde está la entrada y cómo es la pantalla? ¿Los ocultos salen en la pestaña Hits del dueño (con qué marca) o no? | Flujo 04 r0c1–r1c1 | No salen en el perfil; solo en Ajustes (H5) |
| Q6 | Estados del perfil **propio** (cargando, sin conexión, error) y Resumen/Progreso **sin Hits**: no dibujados (el Índice anuncia «08 Invitado y estados», sin PDF) | Índice Área · Perfil | DS Skeleton para cargar; Empty State de error como PRF-06.4; C3 a cero o Empty State |
| Q7 | ¿La cabecera se colapsa al hacer scroll (Header Compact) o se va con el contenido? | DS Header; no dibujado en Perfil | Compact fijo |
| Q8 | Datos de cabecera a `null` (sin país, sin peso, sin altura, sin edad, género distinto) | No dibujado | «—» en datos; sin bandera si no hay país |
| Q9 | Altura y unidades en **imperial** (`in`/`lbs`): no dibujado | C1, C8 | «5'11"» / «LBS» |
| Q10 | **Total acumulado y subtotales**: el Figma suma PowerHIT = sentadilla + banca + peso muerto (excluye el sumo: 625) en kilos, pero suma los 4 en HP (6.790); el tutorial dice «la suma del peso de todos tus Hits que compiten en el ranking» (incluiría el sumo). ¿Regla? ¿Y si falta un ejercicio para el total oficial? | Flujo 01 r0c0/r1c0; Tutorial 02 r0c0 | Total = suma de todos los `bests` (kg y HP con la misma regla); subtotal de disciplina = suma de sus `bests`. Desde F15.58 el total en KG viene de `totalLifted` (todos los HITs publicados); HP y subtotales siguen desde `bests` |
| Q11 | Fecha de la miniatura: ¿`performedAt` (grabación) o `publishedAt`? | Flujo 01 r1c1 | `performedAt` |
| Q12 | **Resuelta (F15.46)**: es el objetivo de fuerza por ejercicio (marca en la barra y columna Objetivo); la escala es común (mayor marca × 1,1). Histórico: **«Objetivo»** en la barra de progreso: ¿es el objetivo de fuerza de Métricas o la escala? En el mock todas las barras usan la misma escala (≈300 kg). Para el rival no hay objetivos accesibles | Flujo 02 r0c1/r1c1; Flujo 07 r0c1 | Escala común = mayor `current` × 1,1 redondeado; quitar «Objetivo» de la leyenda si no es un dato |
| Q13 | Cara a cara con ejercicios que solo tiene uno de los dos: ¿se listan?, ¿cuentan como gana/pierde? | Flujo 06 r1c1 | Se listan con «—»; no cuentan |
| Q14 | Nombre corto del rival («JORGE»): el API no da nombre | Flujo 06 r1c1, r0c2 | `username` |
| Q15 | Toasts dibujados **arriba** en flujos marcados Android; la ficha DS dice Android = snackbar **abajo** con firma slash | Flujo 03 r0c2/r2c1; Flujo 09 r0c2; DS Toast r0c0 | Seguir la ficha DS (abajo) |
| Q16 | Decimales de HitPoints en el perfil (mock en enteros de miles) | Flujo 01 r1c0 | Como el vídeo: hasta 2 decimales sin ceros |
| Q17 | Texto de «Sin resultados» con dos disciplinas marcadas | Flujo 01 r1c5 | «No tienes Hits de CrossHIT ni de PowerHIT» o genérico |
| Q18 | Qué hacen **Stories** y **WhatsApp** en la hoja del cromo (¿imagen directa a una historia de Instagram, imagen + enlace a WhatsApp?, ¿qué pasa si la app no está instalada?). Nota: compartir a Stories de Instagram exige un Facebook App ID | Flujo 03 r1c1 («cuatro salidas») | Stories = cromo a Instagram Stories; WhatsApp = cromo + enlace; sin la app → hoja del sistema |
| Q19 | Permiso de galería denegado (Android 8–9): cómo se lleva a Ajustes del sistema (acción en el aviso o diálogo) | Flujo 03 r1c4 | Acción «Ajustes» en el Toast |
| Q20 | Al copiar: ¿se copia con `https://`? En Android 13+ el sistema ya avisa: ¿Toast también? | Flujo 03 r2c1 | Copiar con `https://`; Toast solo en Android ≤ 12 |
| Q21 | Pestaña **Hits** del perfil de otro: no dibujada; las descripciones están en 2.ª persona («Tu mejor marca…») | Flujo 06 | Misma rejilla con textos en 3.ª persona |
| Q22 | La etiqueta junto a la flecha dice «RANKING GLOBAL» aunque se venga del ranking de un ejercicio | Flujo 06 r0c1 | Etiqueta = pantalla de origen |
| Q23 | ¿Tocar una fila del Ranking abre la **ficha** (Perfil/Flujo 06) o el **Hit** (Ranking/Flujo 07, «Al pulsar una fila se abre el Hit del competidor»)? | Perfil/Flujo 06 r0c0; Ranking/Flujo 07 r0c0 | Lo decide `ranking.md`; la ficha siempre desde «Ver perfil» |
| Q24 | Cara a cara en HitPoints pinta kilos en la tabla | Flujo 06 r1c1 (2.ª pantalla) | En HP, `hitPoints` de cada best |
| Q25 | «Síguele para enterarte.»: no existe «seguir» en la app | Flujo 06 r1c2 | Quitar la frase |
| Q26 | Error de la ficha ajena mantiene peso/altura/edad, que vienen de la misma petición que falla | Flujo 06 r0c3 | H13 |
| Q27 | Tocar **tu** foto en tu perfil: ¿abre el visor? | DS Visor («desde el ranking o desde el perfil»); no dibujado | Sí, mismo visor |
| Q28 | Denuncia: ¿selección inicial?, ¿botón deshabilitado sin motivo?, ¿campo de comentario (sobre todo en «Otro motivo»)?, ¿enviando y error? | Flujo 09 r0c1–r1c2 | Sin selección + botón deshabilitado; campo opcional al elegir «Otro motivo»; error con Toast |
| Q29 | Mensaje al compartir el perfil de **otro**: el dibujado es «Mira mi perfil en HitBosss» | Flujo 03 r6c3 | «Mira el perfil de {username} en HitBosss» |
| Q30 | Abrir un enlace de perfil (`hitbosss://profile/<id>`, F15.18; antes `hitbosss.app/<usuario>`) sin sesión o con un usuario que ya no existe. **Resuelta** (PRF-N04, F15.7) | No dibujado (hasta el Figma del 2026-11-28) | Login y volver al perfil; Empty State «no encontrado» |
| Q31 | Valor inicial de los contadores del vídeo (HitPoints, puesto) | Storyboard r2c0 (07, 08) | HP desde 0; puesto desde N |
| Q32 | Fondo de la fase 2: ¿último fotograma congelado o el vídeo sigue? | Storyboard r1c1–r2c2 | Último fotograma congelado (la duración total no incluye más vídeo) |
| Q33 | Compartir un Hit que ya no cuenta (`position: null`): ¿fila Ranking global sin puesto? | Documentación r2c0 | Ocultar la fila |
| Q34 | Nivel del vídeo: ¿`levelWeight` o `levelHitPoints`? | Documentación r2c0 | `levelWeight` (orden por defecto kg, D4) |
| Q35 | Regla de «NUEVO RÉCORD» frente a «SUPERAS TU RÉCORD · +n KG» y sin etiqueta | Documentación r2c0; Storyboard r3c1 | Preguntar a producto |
| Q36 | Fase 1: ¿el vídeo entero (con el pesaje) o desde `segments.liftStart`? | Documentación r1c0 («duración del levantamiento») | Desde `liftStart` (antiguos sin `segments`: desde 0) |
| Q37 | ¿Se puede omitir el cierre de marca? ¿Licencia de la música? ¿Se genera en el dispositivo o en servidor? | Documentación r2c0 (punto 6 y 4) | Dispositivo; cierre siempre; música con licencia |
| Q38 | Estado mientras se genera el vídeo (progreso, cancelar, error) | No dibujado | Toast/hoja con progreso; error con Toast |
| Q39 | «Mejora total desde tu primer Hit» cuando el progreso propio también cuenta entrenamientos | Flujo 02 r0c1 | Mantener el texto |
| — | Errores menores del mock (no cambian la spec): icono de Ranking en el Tab Bar como trofeo en Flujos 02/07 y gráfico de barras en el resto; mock del Tab Bar con «Comunidad» (sale, P2); «Tap en En ranking» sobre el Tab Bar; miniaturas de otros ejercicios con filtro CrossHIT; #7 frente a #6; 4 Hits con 13 puntos; números del progreso que no cuadran; el Índice dice «8 flujos · 28 pantallas» con otra numeración (sin «Mi progreso» ni «Opciones», con «Invitado y estados») | Varios | — |

## Código Android actual

Rutas bajo `app/src/main/java/com/hitbosss/`.

| Fichero | Qué hace hoy | 4.0 |
|---|---|---|
| `presentation/feature/profile/ProfileScreen.kt` (1115 l.) | Perfil v1: cabecera, pestañas Marcas/HITS, segmento Ranking/Grupos/Eventos, tarjetas de grupo y evento, `SportMarksCard` con TOP %, rejilla de HITs con Subidos/En ranking y píldoras de deporte, `HitThumb`, menú ⋮ (Compartir/Denunciar/Cancelar), `ReportDialog` con comentario libre, `shareProfile` con `deeplink/profile/{userId}` | **Se rehace** con C1–C9. Se **borra**: todo lo de grupos y eventos (`RecordTab`, `ProfileGroupCard`, `ProfileEventCard`, `StatExerciseRow`/`StatTotalRow`), TOP %, `HitSubSegment`, píldoras `SportFilter`, `ProfileMenuSheet` y `ReportDialog` (pasan a PRF-09.1/09.2), `shareProfile` (pasa al enlace del API por id, F15.18). Se **aprovecha**: la idea de `HitThumb` (Coil `VideoFrameDecoder` + `videoFrameMillis`, cambiando el segundo, H4) y `rememberExerciseTitleResolver` |
| `presentation/feature/profile/ProfileViewModel.kt` | Carga `GET users/profile/:id` + dos `GET ranking/:sport` para TOP %; borrar/ocultar/editar HIT; denunciar usuario; `RefreshCoordinator` + refresco por antigüedad | **Se adapta**: v2 (`/users/{id}`, `/users/{id}/hits`, `/progress`, `/users/{id}/report`), sin rankings v1. Se conservan el patrón de recarga (RefreshCoordinator, pull-to-refresh, guarda de concurrencia) y, si Q4 lo confirma, las acciones de Hit sobre v2 |
| `presentation/feature/profile/HiddenHitsScreen.kt` / `HiddenHitsViewModel.kt` | Ajustes → HITs ocultos (v1 `GET ranking/hits/hidden`, restaurar, borrar) | **Se adapta** a `GET /v2/hits/hidden`, `PATCH …/visibility`, `DELETE`; la UI la define `settings.md` (Q5). **Hoy**: `feature/settings/ArchivedHits*` (F15.4) |
| (4.0) `presentation/feature/hit/OwnHitActions*`, `EditHitStartRoute/ViewModel` | — | «Menú · Hit», Archivar con Deshacer, Eliminar y Editar inicio (C10, PRF-N11–N13; F15.3/F15.4) |
| (4.0) `presentation/feature/link/LinkUnavailableScreen.kt` | — | «Pantalla / Enlace no disponible» de perfil y Hit (PRF-N04, SHR-18; F15.7) |
| `presentation/feature/profile/CompleteProfileScreen.kt` / `…ViewModel.kt` | Completar perfil tras el registro | Fuera de esta área (`login.md`) |
| `presentation/feature/hit/HitActions.kt` | `HitActionsViewModel`: denunciar HIT; exportar con Media3 (720×1280, `LAYOUT_SCALE_TO_FIT`, overlay de cabecera, outro 3 s con zoom y glitch, reintento sin efectos, compartir el crudo si falla) y compartir por `FileProvider` | **Se rehace el export** según ANI-SH (1080×1920, 30 fps, fases, overlays animados, audio del cierre). Se **aprovecha**: `runTransform` (Transformer → corrutina), descarga a caché, `shareFile`, la estrategia de reintento. Denunciar HIT pasa a `POST /v2/hits/{id}/report` con motivo (`ranking.md`) |
| `presentation/feature/hit/HitVideoBranding.kt` | Dibuja con Canvas la tarjeta blanca semitransparente (nivel, rank, ejercicio, peso, fecha, points) y el outro (manAndWoman + logo + «DEMUESTRA \| COMPITE \| MEJORA» + badges) | **Se rehace**: cabecera de fase 1, tarjeta de fase 2 y cierre de fase 3 del Figma. Se reutiliza el enfoque (Canvas → bitmap/overlay) y `decode`/`drawCover` |
| `presentation/feature/hit/HitVideoEffects.kt` | `slowZoom` (MatrixTransformation) y `GlitchEffect` (shader GLSL) para el outro | **Se borra** (el Figma no tiene zoom ni glitch); el patrón `GlEffect`/`BaseGlShaderProgram` sirve de base si hace falta un efecto propio (flash, desaturado) |
| `core/deeplink/DeepLinkBus.kt` + `AndroidManifest.xml` (`hitbosss://`) | Cola del deeplink `hitbosss://group\|event/{id}` | **Hecho (F15.18)**: sin grupo/evento; sin App Links (`hitbosss.app` no existe): se comparten los enlaces del API (`Environment.deeplinkBaseUrl`, `<api>/deeplink/hit\|profile/<id>`) que redirigen a `hitbosss://hit\|profile/<id>` (`hitbosss-api/src/routes/api/deeplink.js`); el perfil se abre por id |
| `data/remote/HitbosssApi.kt` | v1: `users/profile/{id}`, `users/{id}/report`, `ranking/{sport}`, `ranking/hit/{hitId}` (DELETE/PATCH), `…/visibility`, `ranking/hits/hidden` | Se sustituyen por v2 en esta área. Siguen en v1 lo que no es del perfil (Métricas, `personal-info`, `config`). Si Q12 = objetivo de Métricas: `metrics/strength/{exercise}/goal` (v1) |
| `designsystem/components/HitPopup.kt`, `ErrorConnectionView.kt` | Popups y error de conexión v1 | Se sustituyen por los componentes del DS 4.0 (Dialog, Toast, Empty State) |
| `res/drawable` `im_outro_bg`, `im_badge_*`, `im_logo_color_white`, `im_empty_group`, `im_empty_event` | Assets del outro y vacíos de comunidad | Outro: sustituir por los del Figma; vacíos de comunidad: borrar |
