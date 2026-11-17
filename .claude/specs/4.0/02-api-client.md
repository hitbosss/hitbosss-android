# 4.0 Android — Cliente del API

> Cómo habla la app con el servidor en la 4.0. La forma exacta de cada respuesta está en el OpenAPI del API:
> `/Users/joselopez/Documents/Fitboss/repos/hitbosss-api/src/docs/openapi-v2.yaml` (rama `feature/4.0-api`), y su
> explicación en `.../hitbosss-api/.claude/specs/4.0/02-contract-v2.md`. **Si esta página y el OpenAPI difieren, manda
> el OpenAPI**: se corrige esta página y se anota en STATUS. Las preguntas abiertas del contrato (puerta G2 del API)
> están en `05-api-gaps.md`.

## 1. Dos interfaces Retrofit

| | v1 (`HitbosssApi`, ya existe) | v2 (`HitbosssApiV2`, nueva) |
|---|---|---|
| Base | `BuildConfig.API_BASE_URL` (`…/api/`) | `BuildConfig.API_BASE_URL + "v2/"` (`…/api/v2/`) |
| Cliente | el OkHttp de hoy (`AuthInterceptor`: token, `X-App-Version: 2`, `X-Client-Version`) | el mismo OkHttp |
| Errores | contrato ADR-008 (`toApiError()`) | el mismo contrato + `details` |

**Subida a S3**: el `PUT` a la URL firmada va con **otro** `OkHttpClient` sin `AuthInterceptor` ni cabeceras
propias (S3 rechaza un `Authorization` además de la firma de la URL) y debe llevar exactamente el `Content-Type` y el
`Content-Length` firmados (`upload.headers`; `Content-Length` = `video.sizeBytes` = tamaño del fichero). Con OkHttp:
el `RequestBody` (el `CountingRequestBody` de hoy, que cuenta bytes para el progreso) devuelve en `contentLength()` el
tamaño exacto del fichero y en `contentType()` un `MediaType` **sin charset** (`"video/mp4".toMediaType()`); **no** se
pone `Content-Length` a mano (OkHttp lo calcula y pisa el manual) y nunca va *chunked* (S3 lo rechaza). Hay test de
las cabeceras que llegan. Timeouts de escritura largos.
**Nunca se loguea la URL firmada** (lleva la firma): el `HttpLoggingInterceptor` no va en ese cliente.

`User-Agent`: el de OkHttp por defecto (`okhttp/4.12.0`). El API decide la versión mínima por él (`API·C1`):
**no se sobrescribe** (test en F0.2, `HitbosssApiV2Test`).

## 2. Endpoints v2 (todos con sesión)

| Operación (operationId) | Método y ruta | Pantallas | Notas |
|---|---|---|---|
| getRanking | `GET ranking/{sport}/{exercise}` `?order&gender&levels&ages&place&q&offset&limit&unit` | Ranking | `levels`/`ages` en CSV. `me` alimenta «Tu posición». `exercise=official` → filas con `hits[]` en vez de `hitId` |
| getRankingSummary | `GET ranking/{sport}/summary` `?order&gender&levels&ages&place` | Cabecera del ranking, Ver todos | `items[{exercise,total}]`, `official` al final |
| getHit | `GET hits/{hitId}?unit` | Ver Hit, Comprobar peso, resultado de la subida | Pendiente propio: `status:"pending"` con nulos. Oculto ajeno / comunidad / borrado → `HIT_NOT_FOUND` |
| createHit | `POST hits` | Subir | 201 `CreateHitResponse`; 200 = repetición: `CreateHitResponse` (sigue pendiente) **o** `HitDetail` (ya publicado). Se distingue por `status` (`pending`/`published`): decodificar como `JsonObject` y ramificar |
| renewUploadUrl | `POST hits/{hitId}/upload-url` | Subir (reintento) | `RANK_HIT_NOT_PENDING` → tratar como publicado; `RANK_HIT_EXPIRED` → volver a `createHit` con el mismo `clientHitId` |
| completeHit | `POST hits/{hitId}/complete` `{unit?}` | Subir | `RANK_VIDEO_NOT_RECEIVED` → reintentar con espera (el PUT puede no haberse asentado) |
| deleteHit | `DELETE hits/{hitId}?onlyPending=true` | Cancelar subida | Sin `onlyPending` = borrar un HIT publicado (perfil). 204 sin cuerpo |
| editHit | `PATCH hits/{hitId}` `{segments, unit?}` | Editar HIT propio | Solo segmentos (`API·D12`): el peso no se edita |
| setHitVisibility | `PATCH hits/{hitId}/visibility` `{hidden}` | Ocultar / mostrar HIT propio | |
| listHiddenHits | `GET hits/hidden?offset&limit&unit` | Hits ocultos (Ajustes) | |
| replaceHitVideo | `POST hits/{hitId}/video` | Editar vídeo | **Solo si el Figma lo trae** (en el API está bloqueado hasta G2 y responde el mock) |
| reportHit | `POST hits/{hitId}/report` `{reason, comment?}` | Denunciar HIT | Propio → `RANK_SELF_REPORT` (la app oculta la opción) |
| getUser / getUserByUsername | `GET users/{id}`, `GET users/by-username/{username}` `?unit` | Perfil propio y ajeno, enlace por nombre | `bests[]`; sin `hitsCount` ni nivel global (ver `05-api-gaps.md`) |
| listUserHits | `GET users/{id}/hits?sport&status=all|ranked|beaten&offset&limit&unit` | Pestaña Hits del perfil | Miniatura = fotograma de `videoUrl` (`API·C5`) |
| getUserProgress | `GET users/{id}/progress?unit` | Pestaña Progreso | Propio incluye entrenamientos y ocultos |
| reportUser | `POST users/{id}/report` `{reason, comment?}` | Opciones del perfil ajeno | |
| getLastLoad | `GET me/last-load/{exercise}?unit` | Ajustar el peso | `{load: null}` si no hay HIT |
| checkUsernameAvailability | `GET usernames/{username}/availability` | Crear cuenta, editar perfil | Formato malo → `USERNAME_INVALID`. **No** comprobar el nombre propio sin cambios |

Valores: deportes `powerlifting`, `crossfit`; ejercicios `squat`, `benchpress`, `deadlift`, `sumoDeadlift`, `snatch`,
`clean`, `cleanAndJerk` (+ `official` en el ranking); niveles `beginner`, `noob`, `intermediate`, `advanced`,
`elite`; edades `subjunior`, `junior`, `open`, `masters`; lugar `world`, `national`, `near`; orden `kg`,
`hitpoints`; motivos de denuncia `inappropriate_content`, `spam`, `offensive_language`, `other`. Fechas en
segundos Unix. Paginación `offset` (≥ 0) + `limit` (1–100, 50 por defecto) → `{items, total, offset, limit}`.

## 3. Lo que sigue en v1

| Uso | Endpoint v1 | Cambio en la 4.0 |
|---|---|---|
| Arranque | `GET config` | `minimumVersion` por plataforma (servidor) |
| Login (doble capa) | `GET login` | — |
| Crear usuario / completar perfil | `POST users/{id}`, `PATCH users/{userId}/personal-info` (multipart) | La ubicación se guarda redondeada (servidor) |
| Datos propios para editar | `GET users/personalInformation/{id}` | — |
| Borrar cuenta | `DELETE users/delete/{id}` | — |
| Métricas (físico, fuerza, objetivos, fotos) | `metrics/*` | `POST metrics/strength/{exercise}/trainings` acepta `load` (`API·P14`); puede dar `RANK_LOAD_INVALID` |

**Se borran del cliente** (con la tarea que sustituye su pantalla): `ranking/{sport}`, `users/profile/{id}`,
`ranking/uploadhit`, `ranking/hit/{id}` (report, delete, visibility, patch), `ranking/hits/hidden`,
`users/{id}/report`, todo `group/*` y `event/*`. Al final de F10 `HitbosssApi` solo tiene lo de la tabla de arriba.

## 4. Tipos (dominio)

```kotlin
enum class MeasureSystem { Metric, Imperial }        // parámetro `unit` (no llamarlo `Unit`: choca con kotlin.Unit)
data class Weight(val value: Double, val unit: WeightUnit)   // WeightUnit { Kg, Lbs }
data class LoadPart(val type: LoadType, val weight: Weight)  // sealed LoadType: Bar, Plates, Other(apiName) (lo nuevo, en crudo)
data class Segments(val weighInStart: Double, val weighInEnd: Double, val liftStart: Double)
data class Page<T>(val items: List<T>, val total: Int, val offset: Int, val limit: Int)
```
- DTOs `@Serializable` en `data/remote/dto/v2/`, todos los campos que el OpenAPI marca `nullable` (o que pueden no
  venir) nullable **con valor por defecto**; enums del servidor como `String` en el DTO y mapeo tolerante en el mapper
  (un valor nuevo del servidor no debe romper: cae a un `Unknown` o se descarta la fila con log).
- `LoadType` desconocido (p. ej. `bodyweight` en el futuro) → se pinta con su nombre en crudo, no se descarta.
- La entrada del desglose (`LoadInput`) va en la unidad de la petición: `[{type, weight: number}]`.

## 5. Errores v2 que la app trata aparte

| errorCode | HTTP | Qué hace la app |
|---|---|---|
| `AUTH_REQUIRED` / `AUTH_INVALID` | 401 | Refresco de token y un reintento; si no, cerrar sesión (A9) |
| `RATE_LIMITED` | 429 | Genérico; no reintentar en bucle |
| `RANK_LOAD_INVALID` | 400 | Volver a «Ajustar el peso» con su texto (`details.reason`) |
| `RANK_FILTER_INVALID` | 400 | Genérico (es un fallo de la app: log) |
| `RANK_NEAR_NO_LOCATION` | 409 | Pedir ubicación (P9) |
| `RANK_HIT_EXPIRED` | 410 | Subida: volver a `createHit` con el mismo `clientHitId`, sin avisar |
| `RANK_VIDEO_NOT_RECEIVED` | 409 | Subida: reintentar `complete` / el PUT |
| `RANK_HIT_NOT_PENDING` | 409 | Subida: tratar como publicado (`GET hits/{id}`) |
| `RANK_SELF_REPORT` | 400 | No debería pasar (la opción no se ofrece en lo propio) |
| `RANK_REPORT_REASON_INVALID` / `USER_REPORT_REASON_INVALID` | 400 | Genérico |
| `USER_BODYWEIGHT_REQUIRED` | 409 | Pedir el peso corporal y reintentar la subida |
| `USERNAME_INVALID` | 400 | Mostrar el formato admitido |
| `USERNAME_TAKEN` | 409 | «Nombre cogido» |
| `HIT_NOT_FOUND` / `USER_NOT_FOUND` | 404 | Estado «ya no existe» del Figma |
| `PAYLOAD_TOO_LARGE` | 413 | Vídeo demasiado grande (antes de subir: la app ya conoce el tamaño máximo, 200 MB, `API·D10`) |

Textos: `design/*.md` (los del Figma) y, si el Figma no los trae, el contrato v2 §1. En `values/strings.xml` y
`values-en/strings.xml` con prefijo `err_` (A13: el script `gen-error-reference.js` del API los lee de ahí).

## 6. Entorno local para desarrollar y probar

- **API local con datos inventados** (sin tocar PRE): en el repo del API, rama `feature/4.0-api`,
  `docker compose -f docker-compose.localdb.yml up --build -d` → API en `:3001` con `/api/v2` y `MOCK_V2=1` (lo no
  implementado responde el ejemplo del OpenAPI). La build `debug` del emulador ya apunta a `http://10.0.2.2:3001/api/`.
  Datos: 31 usuarios inventados y ~170 HITs; el usuario de pruebas `tester` es el uid de `dev-login.sh`. Resetear:
  `docker compose -f docker-compose.localdb.yml run --rm seed node scripts/local-db.js`.
  Ojo: `docker-compose.yml` del API también usa `:3001` (no levantar los dos).
- **Sesión en el emulador**: `.claude/tools/dev-login.sh` (necesita el hook de F0.4 en la build debug).
- **El API local usa las credenciales reales de S3 de `.env.pre`** (bucket `hitbosss-media`, compartido con PRO).
  Contra él, en el emulador **no** se sube ni cambia ninguna foto (perfil o progreso), **no** se borra un HIT
  publicado, **no** se cancela una subida pendiente ni se borra la cuenta (regla §3.2 de `00-decisions.md`): esos
  caminos se prueban con MockWebServer. `POST /v2/hits` solo firma URLs (local, sin red) y el `PUT` nunca sale del
  móvil con `DEV_HOOKS` (S3 falso, A25); el camino feliz de punta a punta va en la puerta GA-PRE. Si José quiere
  probarlo todo en local, puede levantar el API con un bucket de pruebas (o MinIO) y `DISABLE_CRON=1`.
- **Swagger**: `http://localhost:3001/docs/v2`.
