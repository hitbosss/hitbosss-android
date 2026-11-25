# ADR 006: Subida de Hits con WorkManager y pendientes en disco

**Estado:** Aceptada (2026-11-17, rediseño 4.0; decisión A10 de `.claude/specs/4.0/00-decisions.md`)

## Contexto
En la 3.x la subida era un `POST` multipart dentro de un foreground service propio (`HitUploadManager` +
`HitUploadService`) y los «HITS guardados» vivían en un índice aparte (`SavedHitStore`). Si el proceso moría a mitad
o no había red, dependía de que el usuario volviera a pulsar «Subir». El API v2 cambia el contrato: el vídeo va
directo a S3 con una URL firmada y el servidor publica el Hit cuando lo recibe.

## Decisión
- **Antes de cualquier llamada**, el Hit se guarda como pendiente en `filesDir/pending/<clientHitId>/`
  (`video.mp4` + `meta.json`, escrito de forma atómica; `PendingHitStore`). Estados `Draft`, `Queued`, `Creating`, `Uploading`,
  `Completing`, `NeedsAction`, `Failed`, `Cancelled`, `Published`.
- **WorkManager** (`UploadWorker`, `CoroutineWorker` con `setForeground` tipo `dataSync`) hace la tubería
  (`UploadPipeline`): exportar → `POST /api/v2/hits` (da el `hitId`) → `PUT` a la URL firmada → `POST …/complete`.
  El vídeo local **solo** se borra cuando hay un `HitDetail` publicado.
- `UploadScheduler`: un trabajo único `upload-<clientHitId>` (`KEEP` al publicar, `REPLACE` al reintentar a mano),
  red como restricción, backoff exponencial desde 30 s y tope de 5 pasadas con red antes de `Failed`
  (`MAX_NETWORK_RETRIES`). Al arrancar, `resumeOrphans` reengancha los pendientes sin trabajo.
- Idempotencia por `clientHitId` (el mismo Hit nunca se crea dos veces en el servidor).
- Los HITS guardados de la 3.x se migran una vez a borradores (`LegacySavedHitMigration`).
- Con `DEV_HOOKS` (debug, lan, qaRelease), `FakeS3Interceptor` responde 200 al `PUT` sin salir del móvil (A25): ninguna
  prueba contra el API local escribe en el bucket real.

## Consecuencias
- La subida sobrevive a cerrar la app, a la muerte del proceso y a reinicios; los reintentos no necesitan código propio.
- Hay estado local que migrar si cambia `meta.json` (los campos nuevos, con valor por defecto).
- Contra el API local con el S3 falso, `complete` responde siempre `RANK_VIDEO_NOT_RECEIVED` (409): el camino feliz
  solo se prueba con `staging` contra PRE (puerta GA-PRE). Cancelar o borrar un pendiente con `hitId` llama a
  `DELETE` en el API (borra en el bucket real): en el emulador no se hace; lo cubren los tests.
- Detalle de estados, errores y reintentos: `.claude/specs/4.0/01-architecture.md` §5.
