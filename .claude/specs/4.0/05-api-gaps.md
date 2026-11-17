# 4.0 — Huecos entre el Figma y el API (para la revisión del contrato, G2 del API)

> Sale de leer el Figma entero para Android (las 13 specs de `design/`). Es la parte de «móvil revisa el OpenAPI
> contra el Figma» de la puerta G2 del API (`hitbosss-api/.claude/specs/4.0/STATUS.md`). Cada hueco dice qué pinta el
> Figma, dónde, qué se propone y **qué hace la app mientras** (criterio B* de `00-decisions.md` §4), para que el
> desarrollo de Android no se pare. Lo que José y backend decidan entra como tareas `F<n>.fix` en Android y `F2.x-fix`
> en el API.

## 1. Respuestas de Android a las decisiones «revisables» del API

| API | Qué es | Android |
|---|---|---|
| D4 | `position` de HIT, perfil y Hits = vista sin filtros | **Vale.** Ver Hit pinta ese puesto aunque se venga de un ranking filtrado (`ranking.md` H10) |
| D10 | `video/mp4` y `video/quicktime`, máximo 200 MB | **Vale**, con el bitrate fijado en la app (B41: 2:30 a ~6 Mbps ≈ 115 MB). Hoy Android graba 720p sin fijarlo |
| D11 | URL firmada de 1 h, se renueva con `upload-url` | **Vale** (WorkManager renueva ante 403 de S3) |
| D12 | Editar = solo `segments`; el peso no se edita | **Vale.** El Figma no dibuja editar un Hit (ni el peso ni el vídeo): **`POST /hits/{id}/video` (F5.4 del API) no hace falta en la 4.0.0** |
| D13 | Progreso: `first` = primera marca, `current` = mejor | **Vale** para Perfil › Progreso |
| D16 | `limit` 50 (máx. 100), `offset` | **Vale** |
| D24 | Cancelar = `DELETE ?onlyPending=true` | **Vale** |
| «A confirmar en G2» del contrato | Pendiente con claves a `null`; `RANK_EXERCISE_NOT_ALLOWED` en `last-load`; `HIT_NOT_FOUND` al repetir `clientHitId` borrado y en `DELETE` de cancelado/caducado; `VALIDATION_ERROR` para `onlyPending`/`hidden` malos; denuncia sin `reason` = error de motivo; `comment: null` = `RANK_COMMENT_INVALID` | **Vale todo** tal como está provisional. Para `/users/{id}/hits` y `/progress` con id inexistente, Android prefiere `USER_NOT_FOUND` (pinta «ya no existe») |
| Pendientes de José del STATUS del API | Redondeo de lbs | **Opción (a)**: la app redondea las lbs a 1 decimal al pintar (A19) |
| | `place=national` sin país | La app deshabilita «Nacional» si el perfil no tiene país (B49); da igual lista vacía o 409 |
| | `sizeBytes` mal → 413 o 400 | Indiferente (la app siempre manda un entero > 0) |

## 2. Huecos que piden un cambio en el API

Prioridad: **Alta** = toca datos o una pantalla principal sin buen sustituto; **Media** = la app tiene un sustituto
aceptable; **Baja** = cosmético o de la 4.1.

| # | Prioridad | Qué pinta el Figma (spec) | Qué da el API | Propuesta | Mientras (Android) |
|---|---|---|---|---|---|
| G1 | **Alta** | Grasa corporal en **%** en tarjeta, hoja, objetivo, registros y gráfica (`metrics-physical.md` H1) | v1 guarda **masa** (`fat_kg`) y convierte kg↔lbs. iOS 3.x guarda el **%** en ese mismo campo; Android 3.x, kg: los datos pueden estar mezclados | Decidir el significado de la columna y, si hace falta, `fat_pct` + migración que separe lo que guardó iOS | B21: % en la UI con conversión en un solo sitio; **bloqueante de producto** |
| G2 | **Alta** | Nombres siempre en mayúsculas (estilo) (`login.md` hueco 3) | Disponibilidad y unicidad **distinguen mayúsculas**: «Marcos_82» y «marcos_82» son dos usuarios que se ven iguales | Unicidad sin distinguir mayúsculas (índice `lower(username)`) en v2, o forzar minúsculas en altas nuevas | B11: como hoy |
| G3 | **Alta** | Ver Hit empieza en el levantamiento (`ranking.md` H9) | Los HITs antiguos llegan con `segments: null` y v2 ya no da el segundo de v1 (`hit.performed_at`): el vídeo empezaría en 0:00, peor que la 3.x | `segments = { weighInStart: null, weighInEnd: null, liftStart: performed_at }` para los antiguos, o un `liftStart` suelto | B50: empieza en 0 |
| G4 | **Alta** | «Registro guardado»: «Editar» y «Nueva marca personal · +7,5 KG» (`upload.md` H6, `metrics-strength.md` H8) | `POST /metrics/strength/{exercise}/trainings` responde `{success: true}` | Responder `201 { id, weight, load, performedAt, previousBest }` (cambio aditivo en v1) | B19: lee la evolución antes y después |
| G5 | **Alta** | «Convertir en Hit» no duplica el punto en Progreso (`upload.md` H8, `metrics-strength.md` H9) | `POST /v2/hits` no tiene campo para enlazar el registro | `trainingId?` en `POST /v2/hits`; al publicar, el servidor borra o enlaza el `strength_log` | B19: el registro se queda (punto duplicado) |
| G6 | **Alta** | «SUPERADOS · N HITS» y totales del perfil propio (`profile.md` H5) | `/users/{id}/hits` mezcla los ocultos del dueño como `beaten` | Parámetro `includeHidden` (por defecto `false`) o excluirlos (ya están en `/hits/hidden`) | B35: la app los filtra |
| G7 | Media | Miniatura de cada Hit en el momento del levantamiento (`profile.md` H4) | `HitSummary` no trae `segments` | Añadir `liftStart` (o `segments`) a `HitSummary` | B36: fotograma al 50 % |
| G8 | Media | Modal «Hit publicado»: «96,4 HP ↑ +6,2» (`upload.md` H1) | `HitDetail` da `hitPoints` y `improvement` en kg, no la mejora en HP | `hitPointsImprovement` (o `previousHitPoints`) guardado al publicar, como `improvement` (D25) | B17: sin esa línea |
| G9 | Media | Nivel en vivo al teclear el peso, rangos de nivel en franjas y en Ver Hit (`upload.md` H3, `ranking.md` H2) | Solo el nivel de cada HIT ya publicado | `GET /v2/levels?sport&gender&order&unit` (o dentro de `/summary`) con los umbrales | B18: tabla copiada de `getLevels.js` con test |
| G10 | Media | Ver y editar el desglose de un registro (barra + discos) y cambiar su ejercicio (`metrics-strength.md` H6–H7, `upload.md` H7) | D19: se guarda solo el total; `PATCH` solo `weight` | Revisar D19: `strength_log.load` jsonb, devolverlo en `evolution`/`trainings` y aceptarlo en `PATCH` (+ cambio de ejercicio o borrar+crear) | B20: solo total |
| G11 | Media | Editar perfil: «Eliminar foto», quitar la última red, YouTube y Strava (`settings.md` huecos 1–3) | `personal-info` no deja poner la foto a `null`; `socialNetworks: []` no borra nada; el catálogo `social_network` no tiene YouTube ni Strava (FK) | Aceptar `profilePic: null` (y borrar el objeto de S3); `[]` = borrar todas; migración con las dos redes | B25: no se ofrecen |
| G12 | Media | Fecha en «Añadir/Editar registro» de Físico; «Fecha límite» de objetivos (físico y fuerza) (`metrics-physical.md` H2–H3, `metrics-strength.md` H5) | El alta guarda siempre hoy; editar solo el valor; los objetivos no tienen fecha límite | `measuredAt` en POST/PATCH de composición; `deadline` en objetivos (o quitarlo del diseño) | B22: fecha de hoy, sin fecha límite |
| G13 | Media | Progreso del objetivo activo (`metrics-physical.md` H7) | `GET metrics/goals` no trae `id`, valor de partida ni actual | Añadir `id` y `baseline` (el servidor ya lo calcula) | La app calcula con la composición y borra con el `id` del historial |
| G14 | Media | Textos de las hojas «i» de Fuerza (`metrics-strength.md` H3–H4) | «Ventaja comunidad» resta la media de **todos**; «Ritmo de progreso» usa **todas** las marcas | Filtrar por nivel/género/peso y a 6 meses, o cambiar los textos | B53 |
| G15 | Media | Fechas coherentes entre Progreso v2 y Métricas v1 (`metrics-strength.md` H12–H13) | La evolución v1 usa `created_at` y excluye ocultos; v2 usa `recorded_at ?? created_at` e incluye ocultos del dueño | Usar `COALESCE(recorded_at, created_at)` en las consultas de evolución y alinear los ocultos | La app pinta lo que llega |
| G16 | Baja | RK de cada disciplina en el perfil **ajeno** (`profile.md` H3) | `bests` solo trae ejercicios | `officialBests` por deporte en `UserProfile` | B34: sin RK en el ajeno |
| G17 | Baja (4.1) | Ranking global «#7 de 18.492» y su pantalla; cara a cara (`profile.md` H2, H8) | Nada | Para la 4.1 | B4: no se construye |
| G18 | Baja | Contadores de «Localización» (Global/España) (`ranking.md` H3) | Nada directo | Nada: la app usa `/summary` por lugar (2 llamadas más) | B49 |
| G19 | Baja | «Próximo rival» en Fuerza (`metrics-strength.md` H1) | Nada en Métricas | Opcional `nextRival` en `/stats` | B33: dos llamadas al ranking v2 |
| G20 | Baja | «de N» participantes en el vídeo de compartir (`profile.md` H10) | No está en `HitDetail` | Opcional `rankingTotal` en `HitDetail` | `/summary` |

## 3. Fuera del API (José)

| # | Qué | Dónde | Quién |
|---|---|---|---|
| X1 | Apple Sign-In en Android: configurar el proveedor Apple en Firebase (Services ID, URL de retorno). Hoy quien se registró con Apple en iOS no puede entrar en Android | `login.md` hueco 9; B12 | José |
| X2 | `assetlinks.json` en `hitbosss.app` (enlaces de perfil/Hit y nueva contraseña dentro de la app) | P17, C10; B13 | José (GA-LINKS) |
| X3 | Política de contraseñas de Firebase (8+, mayúscula, minúscula, número, especial) si se quiere imponer también en servidor | `login.md` hueco 8 | José |
| X4 | Ruta de invitación `hitbosss.app/invita/…` (hoy no existe) | `settings.md` hueco 6; B26 | José |
| X5 | Correo de soporte (el Figma pone uno distinto del de hoy) y cuenta de Instagram del «Mensaje de Instagram» | `settings.md`; B27 | José |
| X6 | Consentimientos (política, términos, analítica UE): no se guardan en ningún sitio | `login.md` huecos 10 y 12 | José (si hace falta guardarlos) |
| X7 | Código de 5 dígitos para recuperar contraseña (sin endpoint: Firebase manda enlaces) | `login.md` hueco 1; B13, B4 | Después de la 4.0 |
| X8 | Licencia de la música del vídeo de compartir | `profile.md` ANI-SH; B51 | José / diseño |

## 4. Lo que el API tiene y el Figma no usa

- `POST /v2/hits/{id}/video` (editar vídeo): el Figma no lo dibuja → la 4.0.0 no lo usa (D12, F5.4 del API sigue bloqueada).
- `comment` de las denuncias (≤ 1000): el Figma no dibuja el campo en la denuncia de perfil; Android lo pone si la hoja
  de Perfil F09 lo trae (`profile.md` H14).
- Borrar foto de progreso (`DELETE metrics/progress-photos/{id}`): no está en el Figma → B23.
