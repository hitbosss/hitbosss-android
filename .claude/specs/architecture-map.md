# Mapa de arquitectura — hitbosss-android

> **Léelo primero.** Índice navegable del repo para orientarte sin re-explorar (eficiencia de contexto).
> Para el *porqué* de las decisiones ver `.claude/specs/decisions/`. Para features concretas ver
> `.claude/specs/features/`. Convenciones de código en `CLAUDE.md`.
>
> **4.0 en curso** (rama `feature/4.0-android`): la fuente de verdad pasa a ser el Figma y el API v2; plan y estado en
> `.claude/specs/4.0/` (`README.md`, `STATUS.md`). Este mapa refleja el código hasta el último tag `a4-f*-done`.

## Qué es
App Android (Kotlin + Jetpack Compose) **1:1 con la app iOS** (`../Hitbosss_iOS`). iOS es la **fuente de
verdad** de estética y comportamiento. Antes de comparar con iOS, **verifica que su rama esté actualizada**
(`git -C ../Hitbosss_iOS fetch && git status` — normalmente `develop`).

Núcleo del producto: **ranking de levantamientos (hits)** — grabar vídeo del lift, subirlo, competir en
ranking global. Más: métricas, perfil, ajustes. (Comunidad —grupos y eventos— se eliminó en la 4.0, F0.5.)

## Capas (flujo unidireccional)
```
Composable (Screen)  →  ViewModel (@HiltViewModel, StateFlow)  →  Repository (interfaz domain / impl data)  →  HitbosssApi (Retrofit)
        UI pasiva            lógica + UiState                        runCatching { api...toDomain() }: Result      @Serializable DTO + mapper
```
Nunca saltar capas: un Composable no llama a un repositorio; un ViewModel no toca Retrofit.
**Use case solo si tiene lógica propia** (se borraron 55 de reenvío puro; ver ADR-001). Si es
`= repository.metodo()`, el ViewModel llama al repositorio directo.

## Mapa de paquetes (`app/src/main/java/com/hitbosss/`)
| Paquete | Contenido clave |
|---|---|
| `core/di/` | `NetworkModule` (Retrofit v1 y v2 sobre el mismo OkHttp/Json; OkHttp `@Named("s3")` sin interceptores para el `PUT` a S3), `RepositoryModule` (`@Binds` interfaz→impl) |
| `core/network/` | `AuthInterceptor` (token Firebase en cada request), `TokenAuthenticator` (401 → token nuevo → 1 repetición; si no, `SessionEvents.expired`), `ApiError` (+ `details`), `ApiErrorMessages` (errorCode → texto) |
| `core/` | `RefreshCoordinator` (recarga por acción, ver más abajo), `SessionEvents` (sesión caducada) |
| `core/format/` | `NumberFormats`: peso (hasta 2 decimales), HitPoints, conteos, con `Locale` explícito |
| `core/dev/` | `DevLogin`: extra `dev_custom_token` solo con `BuildConfig.DEV_HOOKS` (R8 lo quita en release) |
| `core/upload/` | `HitUploadManager` + `HitUploadService` (foreground service de subida de hit) |
| `data/remote/` | `HitbosssApi.kt` (v1, 38 endpoints), `HitbosssApiV2.kt` (v2, `/api/v2/`), `dto/` y `dto/v2/` (`@Serializable`) |
| `data/mapper/` | `toDomain()` DTO→modelo |
| `data/repository/` | `XRepositoryImpl` — `runCatching { api...toDomain() }` → `Result` |
| `domain/model/` | modelos de dominio (sin framework) |
| `domain/repository/` | interfaces de repositorio (la frontera real entre capas) |
| `domain/usecase/` | los ~9 use cases **con lógica** (ej. `UploadHitUseCase`) |
| `presentation/navigation/` | 4.0 (F2): `Routes.kt` (rutas `@Serializable` en `object Routes`), `AppNavHost` (compone los grafos `feature/<área>/<Área>Graph.kt`), `AppShell` + `MainScaffold` (barra de 3 pestañas, FAB solo en Ranking, `HbToastHost` global), `MainTabNavigation` (`navigateToTab`, `leaveMainTo`), `SessionViewModel` + `SessionExpiry` (sesión caducada), `AppLinks` + `AppLinksViewModel` (enlaces) — TODA la navegación |
| `presentation/designsystem/theme/` | 3.x: `HitbosssType`, `Color.kt`. **4.0**: `HbTheme` (claro/oscuro), `HbColors`/`HbPalette`, `HbTypography` + `HbText` (caja de línea propia: usar siempre `HbText`), `HbDimens` (espacio, radio, borde, elevación, motion) — única fuente de tipografía/color |
| `presentation/designsystem/icons/` | 4.0: `HbIcons` (Material Symbols como `@DrawableRes`, `symbols.py`), `HbBrand`, `HbFlags` (201 banderas, `flags.py`) |
| `presentation/designsystem/components/` | 3.x: `Hit*` (incl. `HitPopup`). **4.0**: los `Hb*` del Figma (acciones, formularios, listas, tarjetas, navegación, avisos, estados, ranking); `HbInteraction` (`hbFocusRing`, `hbRipple`), `HbSystemBars` (+ `HbEdgeToEdgeDialogWindow`) |
| `presentation/designsystem/catalog/` | 4.0, solo `DEV_HOOKS`: catálogo de todos los `Hb*` (`adb shell am start --activity-clear-task -n com.hitbosss/.MainActivity --ez dev_ds_catalog true`); R8 lo quita de release |
| `presentation/feature/<x>/` | `XScreen` + `XViewModel` (+ `XUi`/`XState`) por feature |

Features (`presentation/feature/`): `auth`, `forceupdate`, `hit`, `launch`, `main`, `metrics`,
`profile`, `ranking`, `settings`, `whatsnew`.

4.0 (F3) en `feature/auth/`: `Access*` (Acceso y «Sin conexión» de la primera apertura), `SignIn*`, `SignUp*` +
`TermsSheet` (casillas por uid en `TermsRepository`), `RecoverPassword*` y `NewPassword*` (enlace de Firebase),
`ProfileSetup*` (la ficha: bienvenida, nombre con `UsernameRepository` v2, foto con `ProfilePhotoRepository`, país,
género, fecha, altura y peso con `ProfileSetupWheel`, `CompetitorCard`; guardado `POST /users` + `PATCH personal-info`,
«¡Ficha completa!»), piezas comunes `AuthFormParts`/`AuthValidation`/`PasswordRulesField`. `feature/whatsnew/`:
«Novedades» sobre el Ranking (una vez por versión, solo a quien actualiza; `WhatsNewRepository`).

4.0 (F4) en `feature/ranking/`: `RankingScreen`/`RankingViewModel` (ventana `RankingWindow`, paginado manual, `nearJob`
para «Actual» con `RankingLocationService`), `RankingHeader` + `RankingCarousel` (`HorizontalPager`), `RankingExercisesSheet`,
`RankingFilterSheets` (orden, género, nivel, lugar), `RankingListEntries` (franjas `stickyHeader` desde `LevelTable`, niveles
libres). `feature/hit/`: `HitDetailScreen`/`ViewModel`, `HitCard`, `HitPlayer` (Media3), `CheckWeightSheet`, `report/ReportReasonSheet`
(motivo + comentario ≤ 1000); datos `Hit` + `HitV2Mapper` sobre el v2.

4.0 (F5) subida: `core/upload/` (`PendingHit` + `PendingHitStore` en `filesDir/pending/<id>/{video.mp4,meta.json}`, meta
atómico; `LegacySavedHitMigration` 3.x → Draft; `UploadPipeline` export → `POST /v2/hits` → `PUT` S3 → `complete`, el vídeo solo
se borra tras Published; `UploadWorker` (WorkManager, FGS dataSync) + `UploadScheduler` (trabajo único por `clientHitId`, tope
`networkRetries` 5, `resumeOrphans`); `UploadNotifications`, `UploadCancelReceiver`). `core/video/` (`Media3VideoExporter`,
`IosCompatibleRemux` con `Mp4Muxer`, `VideoTrimmer`). `core/dev/FakeS3Interceptor` solo con `DEV_HOOKS`. `feature/upload/`:
`UploadHit*` (ejercicio y peso), `RecordHit*` + `HitCamera` (CameraX, grabación en dos pasos, vertical bloqueado), `ReviewHit*`
(recorte y segmentos), `UploadStatusHost` (chip + modal «Hit publicado»), `PendingHits*`, `RecordSheets`/`SavedRecord`
(guardar como registro, editar, convertir en Hit con `trainingId`).

4.0 (F6) perfil: `ProfileRepository` v2 + `domain/model/ProfileStats` (totales y reparto KG/HP con la regla Official B34,
estrella, RK, ocultos B35). `feature/profile/`: `ProfileRoute`/`ProfileScreen`/`ProfileViewModel` (propia y ajena, por id o
por nombre; pestañas Resumen/Hits/Progreso; paginación de Superados con `failedBeatenOffset`/`RetryMoreHits`), `HbProfileHeader`,
`HbBestMarksTable`, `ProfileHits` (`HbHitThumbnail`, filtro), `ProfileProgress`, `ProfileOtherSheets` (opciones, compartir enlace,
denunciar con `feature/report/ReportFormState`), `HbProfileCard` + `ProfileCardSheet`/`ViewModel` (cromo 1080×1920,
`core/media/ImageExporter`). `feature/hit/`: `OwnHitActions*` (ocultar/mostrar, eliminar), `EditHitStart*` (sobre `ReviewHitScreen`),
`share/` (vídeo de Compartir Hit: `ShareHitStoryboard` puro, `ShareHitFrameRenderer`, `ShareHitVideoComposer` Media3,
`ShareHitVideoGenerator` `@Singleton` + Mutex). `core/video/PublishedVideoDownloader` (tope 210 MB, cancelable,
`VideoUnavailableException`). Navegación: `Routes.UserProfile` se apila en la pestaña de origen (`NavController.tabOf`).

4.0 (F7) progreso, todo en `feature/metrics/` (sin nada de la 3.x: fuera `MetricsScreen`, `MetricDetail`, `StrengthMetrics*`,
`StrengthDetailScreen`, `MetricsUi`/`MetricsLegacyUi` y `designsystem/components/LineChart.kt`). `ProgressRoute`/`ProgressScreen`/
`ProgressViewModel` = cabecera + selector Físico | Fuerza. **Físico**: `PhysicalCards` (medidas + IMC, composición), `PhysicalGoals`/
`PhysicalGoalCards` (objetivos, historial), `ProgressStats` + `PhysicalEvolution*` (tarjeta y detalle Semana/Mes/6 meses/Año, registros
con ⋮ editar/borrar), `PhysicalRecords`, `PhysicalSheets` (`PhysicalSheetScaffold` compartido), `PhysicalPhotos`/`PhysicalPhotoCards`/
`ProgressPhotoSources` (fotos: cámara + Photo Picker; `ProgressPhotoRepository` comprime a JPEG ≤ 5 MB, `ImageOrientation` común con la foto
de perfil). Grasa solo en `domain/util/BodyFat` (B21). **Fuerza**: `StrengthRoute`/`StrengthViewModel`/`StrengthScreen`/`StrengthCards`/
`StrengthSheets` (objetivo, rejilla competitiva con «i», rival por ranking v2, nuevo registro → «Registro guardado»), cálculos puros en
`StrengthData`/`StrengthEvolution`, detalle `StrengthEvolution*`. Comunes: `PhysicalSection<T>` (Loading/Error/Ready por sección) +
`SectionRetry` (reintento cancelable), `reloadPending` (invalidación con carga en vuelo) en los dos ViewModels. DS: `HbLineChart` +
`HbChartScale` (F7.1). Registros compartidos con Subir Hit en `feature/upload/SavedRecord.kt`. Red: `core/network/NullBodyConverterFactory`
(solo v1) para endpoints que responden `200 null`: declararlos `Response<XxxDto>` y leer con `bodyOrNull()`.

4.0 (F8) ajustes, todo en `feature/settings/` (sin nada de la 3.x ni `LegacyScreen`): piezas comunes en `SettingsCard.kt`
(`SettingsRow`/`settingsRow` con valores ya resueltos —nunca lambdas composables que rellenen listas—, `SettingsGroup`,
`SettingsCardSurface`, `SettingsFrame` = barras + fondo + Header Nav, `SettingsSubpage`, `settingsBackground()`).
`SettingsScreen`/`SettingsViewModel` (idioma B24 vía `LanguageSettings.kt`, sistema de medida con `PATCH personal-info` +
`RefreshCoordinator`, Badge de pendientes, cerrar sesión con `AuthRepository.clearSavedCredentials`, eliminar cuenta →
`UploadScheduler.forgetAccount` + `TermsRepository.forget`), `SettingsHelpSheets` (Soporte, Feedback, Invitar),
`EditProfile*` (+ `EditProfileSheets`; foto vía `ProfilePhotoRepository`, nombre con `v2/usernames/{u}/availability`),
`PrivacyScreen`, `RulesScreen`, `RecordGuideScreen`, `ExerciseGuide*` (guía por ejercicio, `Routes.ExerciseTutorial`, también
desde Subir Hit), `Calculator*` (fórmula `WilksCalculator`, la misma del servidor), `HiddenHits*` (en Privacidad, v2).
`feature/legal/`: un solo documento legal (`LegalDocumentScreen`, `parseLegalMarkdown`) para Ajustes y Login
(`LegalSheetHost`); textos generados desde iOS con `.claude/tools/legal_texts.py` (`--check`).

4.0 (F9) tutoriales y accesibilidad: DS `HbCoachMark` (dianas con `Modifier.hbCoachMarkTarget` + `LocalHbCoachMarkTargets`
en la raíz, velo en ventana `Dialog` propia, tarjeta con `ActionRow`, `hbTouchHeight()` para toques de 48) y `feature/tutorial/`
(`TutorialSteps`, `TutorialViewModel` con paso en `SavedStateHandle`, `TutorialOverlay`, bienvenida); «visto» en
`TutorialRepository` (prefs `hitbosss_tutorials`, claves `_v4`). Recorridos en Ranking (tras «Novedades», oculto con «Hit
publicado»), Mi perfil y Ver Hit. Error de `HbTextField` como nodo propio; TalkBack lo anuncia por `error()` del campo (sin
región viva). Lista del inglés para revisar en `.claude/specs/4.0/copy-review.md`.

## Wiring / infraestructura
- **Networking** (`core/di/NetworkModule.kt`): Retrofit + `retrofit2-kotlinx-serialization-converter`.
  `Json { ignoreUnknownKeys = true }` → **la API puede añadir campos sin romper** el cliente (robustez).
  `AuthInterceptor` mete el token Firebase y `TokenAuthenticator` lo renueva ante un 401. Logging `HEADERS` en debug
  (con `Authorization` oculto) / `NONE` en release.
  Base URL = `BuildConfig.API_BASE_URL` (distinta por buildType, ver abajo).
- **DI**: Hilt. Repos por `@Binds` en `RepositoryModule`; infra por `@Provides` en `NetworkModule`.
  ViewModels `@HiltViewModel` reciben repos/use cases por constructor. Nada de singletons manuales.
- **Navegación** (4.0, F2): un solo `NavHost` dentro del `Scaffold` del shell; cada pestaña es un grafo anidado con su
  pila guardada (`navigateToTab`); salir de la sesión = `leaveMainTo(ruta)`. `MainActivity` es `singleTop` y los enlaces
  (`https://hitbosss.app/…`, `hitbosss://` de la 3.x) pasan por `AppLink` → `DeepLinkBus` → `AppLinksEffect`. Arranque:
  splash de Compose (`feature/launch/`) sobre `core-splashscreen`; `LaunchViewModel` decide (config → sesión → `/login`,
  topes 4 + 6 s; si `/login` falla → a la app). Flujo 3.x de antes (rutas en texto, hoy tipadas):
  LAUNCH → (force-update | auth: welcome/signin/signup/recover/complete-profile) → MAIN (tab bar:
  Ranking / Metrics / Profile). En la 4.0 (F3) auth es: Acceso → Iniciar sesión | Crear cuenta (→ hoja de términos
  con Google) | Recuperar contraseña → ficha (`Routes.CompleteProfile` = `ProfileSetupRoute`) → Ranking; el enlace de
  cambiar la contraseña (`?mode=resetPassword&oobCode=`) abre `Routes.NewPassword` también sin sesión. Saved-hits, settings,
  edit-profile, etc. cuelgan de ahí. **La navegación se cablea SOLO aquí**, no dentro de las pantallas.
- **Recarga de datos**: `RefreshCoordinator` (`core/`) — invalidación **por acción** (p.ej. tras subir un
  hit se recargan ranking/perfil) + pull-to-refresh. Guarda de concurrencia, sin polling.
- **Auth**: Firebase Auth + Google Sign-In. El token va en cada request vía `AuthInterceptor`. `req.user.uid`
  es la identidad; el mismo uid se usa en todos los entornos (por eso el media de S3 se comparte entre
  prod/pre — ver feature-hit-pipeline).

## Build variants (`app/build.gradle.kts`, gitignored; template en `.example`)
| BuildType | API_BASE_URL | Uso |
|---|---|---|
| `debug` | `http://10.0.2.2:3001/api/` | Docker local del Mac (emulador). Firma debug. |
| `lan` | `http://<IP-LAN>:3001/api/` | Docker local vía WiFi (móvil físico). |
| `staging` | `https://pre.api.hitbosss.com/api/` | Preproducción (PRE). Firma debug, debuggable. |
| `release` | `https://api.hitbosss.com/api/` | **Producción. `isMinifyEnabled = true` (R8/ofuscación).** Firma con keystore de prod (`keystore.properties`). |
| `internal` | Render | `initWith(release)` → hereda R8+firma. |
| `qaRelease` | `http://10.0.2.2:3001/api/` | `initWith(release)` con R8, firma debug y `DEV_HOOKS`: probar R8 contra el API local. |

`BuildConfig.DEV_HOOKS` (A25): `true` en debug, lan y qaRelease; `false` en staging, release e internal. Compilar
todos: `.claude/tools/gw :app:assemble --max-workers=2 -Pkotlin.daemon.jvmargs=-Xmx3g` (sin flags se queda sin memoria).

**minSdk 26 · targetSdk 36 · versionName/versionCode en `defaultConfig`.**

## Invariantes que NO se rompen (ver specs/decisions)
1. **R8 solo en release**: un DTO nuevo `@Serializable` debe seguir deserializando bajo ofuscación. Al añadir
   DTOs, **compila `assembleRelease`** y valida (ver ADR-004 + skill `release-build`). Un bug de keep-rules
   NO aparece en debug, solo en release/tienda.
2. **Localización**: nada de strings de usuario hardcodeados; siempre recurso en `values/` (es) **y**
   `values-en/` (en). Inglés desde el `.xcstrings` de iOS (ver ADR-005 + skill `add-string`).
3. **Paridad iOS**: comportamiento y estética 1:1 con `../Hitbosss_iOS` (rama actualizada).
4. **`ignoreUnknownKeys`**: los DTOs no petan si la API añade campos; campos opcionales = nullable con default.

## Tests (`app/src/test/`)
JUnit + Robolectric 4.14 (sdk 35) + Roborazzi (capturas en `src/test/screenshots/`, ignoradas) + MockWebServer +
Turbine. Ejemplos del OpenAPI v2 en `src/test/resources/openapi-v2/` (`testing/OpenApiFixtures`). Los tests de Compose
solo corren en debug: `testDebugUnitTest`, `recordRoborazziDebug`/`verifyRoborazziDebug`. Utilidades del DS en
`test/.../designsystem/HbStateSheet.kt` (estados simulados, `HbFontScale`, `captureFrozenSheet`) y `HbTestImages`
(Coil sin red). Letra grande en ventanas aparte (`Dialog`, hojas): `@Config(fontScale = 2f)`.

## Estado
Ver `.claude/specs/migration-status.md` (features + estado de ramas/deploy).
