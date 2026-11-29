# 4.0 Android — Arquitectura

> Cómo queda el código al acabar la 4.0 y las piezas nuevas. Las convenciones de siempre (Clean + MVVM, Hilt,
> repositorios con `Result`, use case solo con lógica propia, sin `withContext(IO)` alrededor de Retrofit) siguen
> en `CLAUDE.md` y en `../architecture-map.md`. Aquí solo lo que cambia o es nuevo. Ids de decisión en `00-decisions.md`.

## 1. Mapa de paquetes al final de la 4.0

```
com.hitbosss
├── core/
│   ├── di/            NetworkModule (+ HitbosssApiV2, cliente S3 sin auth), RepositoryModule, WorkModule
│   ├── network/       AuthInterceptor, TokenAuthenticator (A9), ApiError(+details), ApiErrorMessages, Environment
│   ├── upload/        PendingHitStore, UploadWorker, UploadScheduler, UploadNotifications, UploadEvents (A10)
│   ├── video/         recorte, remux compatible con iOS, export de compartir (se mueve desde feature/hit)
│   ├── format/        formato de pesos, HitPoints, fechas, números (A19)
│   └── deeplink/      Enlaces hitbosss:// (A17, F15.18)
├── data/
│   ├── remote/        HitbosssApi (v1, recortada), HitbosssApiV2, dto/ (v1) y dto/v2/ (v2; keep-rule de R8)
│   ├── mapper/        DTO → dominio (v1 y v2)
│   ├── repository/    XRepositoryImpl
│   └── local/         preferencias (tutoriales vistos, novedades vistas, sistema de medida)
├── domain/            model/, repository/ (interfaces), usecase/ (solo con lógica)
└── presentation/
    ├── designsystem/  theme/ (HbTheme, HbColors, HbTypography, HbSpacing, HbRadius, HbElevation),
    │                  components/ (Hb*), icons/ (accesos tipados a ic_ms_*), catalog/ (catálogo debug)
    ├── navigation/    AppNavHost, rutas tipadas, MainScaffold (barra/FAB), un grafo por área
    └── feature/       launch, auth, ranking, hit (ver Hit), upload, profile, metrics, settings, tutorial, whatsnew
```
Durante la transición conviven `designsystem/theme/{Color,Type,Theme}.kt` y los `Hit*` viejos con los `Hb*`
nuevos (A4). F10 borra los viejos.

## 2. Design System

- **Tokens** (`theme/`): lo que diga `design/foundations.md`. `HbTheme(darkTheme = isSystemInDarkTheme())` provee
  `LocalHbColors`, `LocalHbTypography`, `LocalHbSpacing`… y un `MaterialTheme` con `colorScheme`, `typography` y
  `shapes` derivados de los tokens. Acceso: `HbTheme.colors.textPrimary`, `HbTheme.type.titleL`… (nombres del Figma).
  Nunca `Color(0x…)` ni `TextStyle(...)` sueltos en pantallas.
- **Componentes** (`components/`): un fichero por componente del Figma, `HbButton`, `HbChip`, `HbRankingCard`…, con la
  API que propone su spec (`design/ds-*.md`). Cada uno con `@Preview` en claro y oscuro **y** un test de captura
  Roborazzi (`app/src/test/.../designsystem/<Componente>ScreenshotTest.kt`) con todas sus variantes.
- **Catálogo** (`catalog/`, solo debug): una pantalla con todos los componentes y variantes, accesible desde un
  acceso de depuración, para revisarlos en el emulador.
- **Iconos**: vector drawables `ic_ms_*` generados con `.claude/tools/symbols.py` (A14) y un objeto `HbIcons` con
  accesos tipados (`HbIcons.Search`). Marca y deporte: assets sacados de Brand.

## 3. Navegación y shell

- Rutas tipadas (`@Serializable data object Ranking`, `@Serializable data class HitDetail(val hitId: Int)`) en
  `navigation/Routes.kt`; un `NavGraphBuilder.xxxGraph(navController)` por área en su paquete.
- **Arranque** (`feature/launch`): splash (Splash Screen API + la animación del Figma) → `GET /api/config` (versión
  mínima; si falla, no bloquea) → ¿sesión Firebase? → `GET /api/login` (si falla, **no** asumir que no existe: flujo
  crítico) → onboarding/completar perfil o principal → «Novedades» una vez por versión si el Figma lo pide.
- **Principal** (`MainScaffold`): barra inferior del Figma (3 pestañas + Subir Hit; ver `design/ds-navigation-feedback.md`),
  edge-to-edge, `SnackbarHost`/toasts del DS, y la isla/indicador de subida en curso si el Figma la dibuja.
- **Enlaces**: se comparten los del API (`<api>/deeplink/hit|profile/<id>`, 302 a `hitbosss://hit|profile/<id>`) →
  `AppLink` → `DeepLinkBus` → la ruta del perfil o del HIT (F15.18; sin App Links: `hitbosss.app` no existe).
- `Modifier.semantics { testTagsAsResourceId = true }` en la raíz si `BuildConfig.DEV_HOOKS` (para `emu.py`; A25).
- **Clase de ventana** (`HbWindowLayout`): en la 4.0.0 sale de `LocalConfiguration.current.screenWidthDp` (compact <
  600 dp; si no, contenido centrado con ancho máximo de 480 dp, B32). Sin `material3-adaptive` hasta F11.

## 4. Patrón de pantalla

```kotlin
@HiltViewModel class RankingViewModel @Inject constructor(...) : ViewModel() {
    val state: StateFlow<RankingUiState>          // datos + carga/vacío/error, inmutable
    val events: Flow<RankingEvent>                // un solo uso (navegar, toast): Channel(BUFFERED).receiveAsFlow()
    fun onAction(action: RankingAction)           // todo lo que hace el usuario entra por aquí
}
@Composable fun RankingRoute(vm = hiltViewModel(), onNavigate...)   // conecta VM ↔ pantalla y eventos
@Composable fun RankingScreen(state, onAction)                       // pasiva: solo pinta el estado
```
- La pantalla pasiva (`XScreen(state, onAction)`) es la que se captura en Roborazzi con estados inventados: así cada
  estado del Figma (cargando, vacío, error, sin conexión, caso límite) tiene su captura sin red.
- Errores de red → `UiError` (título + cuerpo localizados con `ApiErrorMessages`), pintados con el componente del DS
  que diga la spec (Dialog, Toast o estado de pantalla).
- `RefreshCoordinator` (ya existe) sigue para invalidar tras acciones (publicar HIT → ranking y perfil).

## 5. Subida de HITs (A10)

### Almacén local — `core/upload/PendingHitStore`
`filesDir/pending/<clientHitId>/` con `video.mp4` y `meta.json`:
```
clientHitId (UUID creado al grabar), sport, exercise, unit, load[], performedAt (fecha de grabación, Unix s),
segments{weighInStart, weighInEnd, liftStart}, video{contentType, sizeBytes, durationSeconds},
hitId?, state, lastError{errorCode?, message?}, attempts, createdAt, updatedAt
```
Se escribe **antes** de cualquier llamada. El **vídeo** se borra solo cuando el servidor confirma el HIT publicado; el
`meta.json` (con el `HitDetail`) se borra cuando el usuario ya ha visto «Hit publicado».
Escritura atómica (fichero temporal + rename). Es lo que lista «Hits pendientes».

### Estados
```
Draft ─(Subir)→ Queued → Creating → Uploading(%) → Completing → Published → (se borra la copia)
                  │          │           │              │
                  │          └─ NeedsAction(bodyweight_required | load_invalid | too_large)  ← el usuario corrige
                  └──────────────── Failed (reintentable: red, 5xx) → WorkManager reintenta con espera
Cancelado por el usuario → DELETE ?onlyPending=true (el pendiente del servidor) → la copia local SE QUEDA en Hits
                                   pendientes (UPL-09.A4); RANK_HIT_NOT_PENDING → estaba publicado
```

### Trabajo — `UploadWorker` (WorkManager, `@HiltWorker`)
- Trabajo único por HIT (`upload-<clientHitId>`): al publicar, `ExistingWorkPolicy.KEEP`; el «Reintentar» manual de
  Hits pendientes usa `REPLACE` si el trabajo no está `RUNNING` (si no, un trabajo en espera de backoff no se movería).
  Restricción de red y backoff exponencial.
- **Servicio en primer plano** (Android 12+ prohíbe arrancarlo desde segundo plano): primera ejecución con
  `setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)`; `getForegroundInfo()` implementado (lo exige
  `expedited` antes de API 31); `ForegroundInfo(id, notificación, FOREGROUND_SERVICE_TYPE_DATA_SYNC)` (Android 14);
  `setForeground` dentro de `try/catch` (`ForegroundServiceStartNotAllowedException` en un reintento con la app
  cerrada → se sigue sin servicio en primer plano); `onStopped` guarda el estado (tope de 6 h de `dataSync` en Android
  15). Manifest: `androidx.work.impl.foreground.SystemForegroundService` con `foregroundServiceType="dataSync"`.
- Pasos (cada uno idempotente; si el proceso muere, el siguiente intento retoma por `state`):
  1. Exportar/remuxar (A11) con el recorte y los segmentos que guardó la revisión → fija `sizeBytes` y
     `durationSeconds` del **fichero final**, siempre antes del POST (si cambian, la firma del PUT no vale). Media3
     Transformer necesita un hilo con `Looper`: se lanza en `Dispatchers.Main` (o un `HandlerThread`) y se espera.
     La pantalla de revisión **no** exporta: solo guarda recorte y segmentos y deja el HIT en `Queued`.
  2. `POST /v2/hits` (mismo `clientHitId` siempre). 201/200 pendiente → guarda `hitId` y `upload`. 200 publicado →
     paso 5. `USER_BODYWEIGHT_REQUIRED`/`RANK_LOAD_INVALID`/`PAYLOAD_TOO_LARGE` → `NeedsAction`, sin reintento.
  3. `PUT` a `upload.url` (cliente sin auth; `02-api-client.md` §1: `contentLength()` exacto, `Content-Type` sin
     charset, sin `Content-Length` a mano, nunca *chunked*), progreso → `setProgress` + notificación. Con
     `DEV_HOOKS`, el S3 falso responde 200 sin red (A25).
     403/400 de S3 (URL caducada) → `POST upload-url` y repetir el PUT una vez. `RANK_HIT_EXPIRED` → paso 2.
  4. `POST /complete`. `RANK_VIDEO_NOT_RECEIVED` → reintentar (espera corta, 3 veces) y si no, `Result.retry()`.
     `RANK_HIT_NOT_PENDING` → `GET /hits/{id}`.
  5. Publicado: guarda el `HitDetail` (puesto, puesto anterior, mejora, HitPoints) para la pantalla «Hit publicado»,
     borra el vídeo local, `RefreshCoordinator.onHitUploaded()`, notificación de éxito.
- La UI observa el progreso con `WorkManager.getWorkInfosForUniqueWorkFlow(...)` + el `PendingHitStore`.
- **HITs guardados de la 3.x** (`SavedHitStore`, vídeo sin segmentos ni desglose): al arrancar la 4.0 se pasan al
  almacén nuevo como `Draft` para que el usuario los revise en el editor (segmentos + peso) antes de subir. Nunca
  se borran sin subir o sin que el usuario lo pida.

## 6. Vídeo (A11)
- Grabar: CameraX (`RecordHitScreen` actual como base), límites y guías del Figma (`design/upload.md`).
- Editor: mover «Inicio» (`liftStart`; `weighInStart = 0`, `weighInEnd = liftStart`, B55) sobre la tira de miniaturas
  (se reaprovecha el slider y las miniaturas de `EditVideoScreen`) y recortar (B42). Segundos sobre el vídeo **final**.
- Remux para iOS: siempre tras recortar (quitar AMR, conservar rotación). Lo hace hoy `EditVideoViewModel`.
- Compartir: export con Media3 (overlay + outro) de `HitActions`/`HitVideoBranding`/`HitVideoEffects`, rehecho con
  lo que diga `design/profile.md` (Compartir Hit).

## 7. Sesión y seguridad
- `AuthInterceptor` (ya existe) + `TokenAuthenticator` (A9). Cerrar sesión limpia: Firebase, cachés en memoria,
  WorkManager **no** (las subidas pendientes son del dispositivo: al entrar con otra cuenta no se suben con la
  nueva; el `meta.json` guarda el `uid` y el worker no sube si no coincide).
- **Dev login** (`dev_custom_token` → `signInWithCustomToken`) solo con `BuildConfig.DEV_HOOKS` (A25), en `main`.

## 8. Dependencias nuevas (versiones verificadas con Kotlin 2.1.0 / AGP 8.13.2)

| Dependencia | Versión | Para qué |
|---|---|---|
| `androidx.work:work-runtime-ktx` | 2.10.0 | Subida (A10) |
| `androidx.hilt:hilt-work` + `androidx.hilt:hilt-compiler` (ksp) | 1.2.0 | Workers con Hilt |
| `androidx.core:core-splashscreen` | 1.0.1 | Splash (Android 12+) |
| test: `org.robolectric:robolectric` | 4.14.1 | Capturas y tests de Compose en JVM (`@Config(sdk = [35])`) |
| test: `io.github.takahirom.roborazzi:roborazzi`, `-compose`, `-junit-rule` + plugin `io.github.takahirom.roborazzi` | 1.40.1 | Capturas |
| test: `androidx.compose.ui:ui-test-junit4` (BOM) + `ui-test-manifest` (debug) | BOM | Tests de interacción |
| test: `androidx.test.ext:junit` | 1.2.1 | Runner |
| test: `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.9.0 | Corutinas |
| test: `app.cash.turbine:turbine` | 1.2.0 | Flows |
| test: `androidx.navigation:navigation-testing` | 2.8.5 | `TestNavHostController` (F2.1) |
| test: `androidx.work:work-testing` | 2.10.0 | `WorkManagerTestInitHelper`, `TestListenableWorkerBuilder` (F5) |
| test: `com.squareup.okhttp3:mockwebserver` | 4.12.0 | Contrato y subida |

Todo se añade a `gradle/libs.versions.toml` y a `app/build.gradle.kts` **y** `app/build.gradle.kts.example` (A24).
`testOptions { unitTests { isIncludeAndroidResources = true; all { it.systemProperty("robolectric.pixelCopyRenderMode",
"hardware") } } }` (sombras en las capturas) y `app/src/test/resources/robolectric.properties` con `sdk=35`
(Robolectric 4.14.1 no tiene 36). Todo verificado en una copia del proyecto. **Sin Paging 3** (paginación manual
por `offset`) y **sin `material3-adaptive`** hasta F11. Nada más sin pasar por José.

## 9. Lo que se borra
- Comunidad entera (F0.5): `feature/community`, sus rutas, DTOs, mappers, repositorio, endpoints, strings, deeplinks
  `hitbosss://group|event`, filtros/contexto de grupo y evento en subida y ranking.
- Ranking v1 en cliente: `RankingSort`, filtros en cliente, `byCategory`, `UserDetailModal` (con su área).
- Subida v1: `HitUploadManager`, `HitUploadService`, `UploadNotification` (con F5), `uploadhit` multipart.
- Al final (F10): DS viejo, `HitbosssApi` recortada a lo de `02-api-client.md` §3, recursos sin uso
  (`./gw :app:lintDebug` con `UnusedResources`).
