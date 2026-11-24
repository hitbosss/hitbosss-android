# 4.0 Android — Estado

> Lo actualiza el orquestador **en el mismo commit** de cada tarea. Estados: `todo` · `done` · `blocked` (motivo) ·
> `gate` (espera a José). Una tarea está lista si sus dependencias están `done` **y** su fase es la actual (las fases
> van en orden: una empieza cuando la anterior tiene tag). Todo en secuencia. Las tareas con una puerta GA-G2 o
> GA-DESIGN se hacen con su criterio provisional y quedan `done` (A26).

**Rama**: `feature/4.0-android` · **Fase actual**: F7 · **Último tag**: `a4-f6-done` · **Siguiente**: F7.3 ·
**Puertas abiertas**: GA-ASSETS, GA-G2, GA-DESIGN, GA-LINKS, GA-ANALYTICS, GA-ADAPTIVE (ver abajo).

## Tareas

| Id | Tarea | Depende de | Estado | Notas |
|---|---|---|---|---|
| F0.1 | Herramientas de prueba, `DEV_HOOKS` y `qaRelease` | — | done | Robolectric 4.14.1 + Roborazzi 1.40.1; `ScreenshotInfraTest` (se borra en F10); `qaRelease` firmado con debug; 2 vueltas de revisión |
| F0.2 | Cliente del API v2 y tipos | F0.1 | done | `HitbosssApiV2` (solo availability), tipos comunes, `ApiErrorDetails`, cliente S3 `@Named("s3")`, `core/format`, 145 ejemplos OpenAPI (4542ecc); token oculto en el log; 2 vueltas |
| F0.3 | Sesión: refresco de token y salida limpia | F0.2 | done | `TokenAuthenticator` (1 repetición por llamada) + `SessionEvents.expired`; fallo pasajero de Firebase = no repite ni avisa; `FirebaseAuthException` = sin sesión |
| F0.4 | Dev login y raíz con testTags | F0.1 | done | `core/dev/DevLogin` (solo `onCreate`, reinicia en tarea limpia); R8 lo quita de release/internal; `dev-login.sh`: token por stdin + `--activity-clear-task`; 2 vueltas |
| F0.5 | Fuera Comunidad | F0.1 | done | 3 pestañas; HITs guardados de grupo/evento pasan a global (`ignoreUnknownKeys`); perfil sin segmento; 130 strings por idioma fuera |
| F1.1 | Tokens, fuentes y `HbTheme` | F0.1 | done | 55 tokens claro/oscuro (B7), 33 estilos, Saira/Barlow OFL; `HbText` con caja de línea propia (nodo de layout, también con letra del sistema escalada); 3 vueltas |
| F1.2 | Iconos y marca | F1.1 | done | 83 `ic_ms_*` (31 con opsz 48) + aplauso; `HbIcons` (`@DrawableRes Int`), `HbBrand`, `HbLogo`; launcher adaptive con monocromo (B43, provisional); lista GA-ASSETS |
| F1.3 | Button, FAB, Botón grabar, Botón social | F1.2 | done | Base propia (Box + clickable + ripple M3) en vez de `Surface`; `hbFocusRing`; cargando sin «desactivado»; solo Google (B12); «G» oficial del PDF; 2 vueltas |
| F1.4 | Chip, Segmented Control, Tag, Badge | F1.2 | done | Segmented propio (Segment/Underline, selección deslizante 200 ms); tags con semánticos; badge (punto/cifra/píldora/«99+») y `badge` de `HbIconButton`; 2 vueltas |
| F1.5 | Controles de formulario | F1.2 | done | Sin Stepper. `HbTextField`/`HbSearchField` sobre `BasicTextField` (modifier y semántica en el nodo editable), Checkbox/Radio dibujados, `HbSwitch` sobre M3, Option Row, Exercise Selector (B44) |
| F1.6a | Avatar, List Item, Section Header, Divider | F1.2 | done | + `HbImagePlaceholder`; avatar con Coil (sin parpadeo desde caché, fundido 150 ms), sin foto no es tocable (B8); filas con `zIndex` al enfocar (también Option Row); 2 vueltas |
| F1.6b | Stat, Ficha de estadísticas, Hero, Visor de foto | F1.6a | done | Sin Group/Event Card, Person/Comment Row. + `HbPageIndicator` (de F1.7). Ficha sin StreetHIT ni ranking global (B3/B4), con LBS; visor a sangre con cierre deslizando |
| F1.7 | Navegación | F1.2 | done | `HbHeader` (Large/Nav/Compact), `HbSheetHeader` + `HbModalSheet`, `HbNavigationBar` (3 pestañas, `Row` propio), `HbSystemBars` (pila por ventana); bloque de la Compact pulsable a 48; 2 vueltas |
| F1.8a | Dialog, Toast, Alert | F1.2 | done | Dialog con velo propio y ventana a sangre compartida (`HbEdgeToEdgeDialogWindow`), botones que se apilan si no caben; Toast + host con insets y B31; Alert; 2 vueltas |
| F1.8b | Empty State, Skeleton, Spinner, Progress Bar | F1.2 | done | `HbEmptyState` (+ `HbEmptyStateDefaults.Offline/Error`) y `HbEmptyGhost`; `HbSkeleton`/`HbSkeletonBlock`/`Modifier.hbShimmer` (brillo solo sobre lo pintado); `HbSpinner` público sobre `HbSpinnerIndicator`; `HbProgressBar` (200 ms, % para TalkBack); capturas con reloj congelado (`captureFrozenSheet`) |
| F1.9 | Componentes de ranking | F1.6a | done | `HbRankingCard` (Gold/Silver/Bronze/Default/Mine, 64 + separador = 65, medalla con sombra hacia abajo, una sola lectura de TalkBack con «ver foto» como acción y «tú» en la tuya), `HbCountryLabel`, `HbLevelLabel` + `HbLevel` (DS, sin dominio), `HbFlag` + `HbFlags` (201 vectores del Figma con `.claude/tools/flags.py`; BH/BS corregidas), `HbYourPosition` (Inicial/Fija); medidas del vector de las fichas (corregidas en `ranking.md`); 2 vueltas |
| F1.10 | Catálogo de depuración | F1.3–F1.9 | done | `designsystem/catalog/` (los 10 grupos del Figma, todos los `Hb*` con sus variantes, selector Sistema/Claro/Oscuro, botones que abren Dialog, hoja, visor y Toast); se abre con `am start --activity-clear-task … --ez dev_ds_catalog true` (solo `DEV_HOOKS`); R8 lo quita de `release`/`internal` (mapping + dexdump; en `qaRelease` sí está); recorrido en el emulador (API 35) en claro y oscuro, también con navegación de 3 botones |
| F2.1 | Rutas tipadas, barra y FAB | F1.* | done | `Routes` tipadas (anidadas en `object Routes`), un grafo por área, `AppShell` (NavHost + `MainScaffold`: barra, FAB solo en Ranking, Toast global), `HbWindow`/`HbWindowLayout` (≥ 600 dp: 480 centrado), `LegacyScreen` para la 3.x; pestañas = grafos anidados con pila guardada; ViewModels de las 3 pestañas 3.x en la entrada de Ranking; 2 vueltas |
| F2.2 | Splash, arranque y LOG-01.1 | F2.1 | done | `core-splashscreen` 1.0.1 (tema `Theme.Hitbosss.Starting`: fondo #040509, sin icono) + splash de Compose (`SplashScreen`/`SplashTimeline`: un reloj de 1,7 s, 12 fotogramas del storyboard medidos contra el Figma, háptico a 0,62 s), una vez por proceso (`SplashIntroGate`); «Quitar animaciones» = sin animación (B15); salida con fundido de 220 ms sobre el splash, barra y FAB después; topes de 4 s (`/config`) y 6 s (`/login`); `/login` sin `isUserInApi` = fallo (a la app, nunca a la ficha); Actualización obligatoria con Empty State + botón (B6); `HbWindowBackdrop` (lados oscuros en ≥ 600 dp). Foto del podio pendiente (GA-ASSETS 2): fondo liso. 2 vueltas. |
| F2.3 | Sesión caducada, sin conexión y errores comunes | F2.1, F0.3 | done | `SessionViewModel` (ViewModel del shell, escucha `SessionEvents.expired` mientras vive la actividad) + `SessionExpiryEffect`: en la app cierra sesión (Firebase) y `leaveMainTo(Welcome)` una vez con Toast Info «Tu sesión ha expirado…»; en Acceso y en Actualización obligatoria, nada; en el splash espera a su destino. `leaveMainTo` limpia toda la pila (también desde la ficha). `ConnectivityObserver` (`StateFlow<Boolean>`, red por defecto con `VALIDATED`). `UiError.offline` + `HbErrorState` / `HbErrorToasts` / `HbErrorAlert`. AUTH_* → genérico en pantalla (`toUiError`; la referencia compartida `apiErrorCopy` conserva el texto de sesión). Tope de 30 s también en `AuthInterceptor`. 2 vueltas. |
| F2.4 | Enlaces hitbosss.app | F2.1 | done | App Links https://hitbosss.app (autoVerify; sin assetlinks.json: GA-LINKS) → AppLink (perfil por nombre exacto, sin exigir D14; Hit /hit/<id> provisional; resto → Ranking; y los hitbosss:// de la 3.x) → DeepLinkBus (@Singleton, enlace tipado) → AppLinksViewModel + AppLinksEffect en el shell: se abre con el usuario en la app y el splash ya fuera de pantalla; sin sesión espera y se abre al entrar (P3); al salir de la sesión se descarta. MainActivity singleTop. Destino provisional de perfil y Hit: la pestaña Ranking (F6.3 / F4.4). 2 vueltas. |
| F3.1 | Acceso y primera apertura | F2.2 | done | AccessScreen/AccessViewModel (LOG-01.2 + LOG-01.A) sustituye a WelcomeScreen; ruta Routes.Access(offline) (antes Welcome); sin Google ni Apple (el Figma no los pone en Acceso; B12); nota legal con enlaces a la hoja legal de la 3.x; Acceso sin conexión solo desde el splash (sin sesión y sin respuesta de /config), «Reintentar» = versión mínima otra vez (CheckMinimumVersionUseCase); Toast del shell encima de «Crear cuenta» y con el tema de Acceso (hbToastAnchor); foto de marca: placeholder. |
| F3.fix-1 | Hoja legal con el cuerpo vacío (fallo de la 3.x) | F3.1 | done | Causa: en `parseMarkdownBold` el `length` suelto dentro de `buildAnnotatedString` era el del Builder (0): el bucle no entraba. Arreglado + parser de negritas como CommonMark de iOS (un `**` suelto queda literal). Está igual en `main`/`develop`: **la 3.x publicada enseña las hojas legales vacías** (avisado a José) |
| F3.2 | Iniciar sesión y errores | F3.1 | done | SignInRoute/SignInScreen/SignInViewModel 4.0 (LOG-02.2–02.5, 02.A, 02.B, LOG-03.A, LOG-04) sustituyen a la 3.x (sin LegacyScreen; HbSystemBars). Botón activo solo con correo y contraseña escritos (B45; sin validar formato, hueco 8). Errores de Firebase con la tabla de LOG-03.A (toSignInFailure en AuthCommon.kt). Google con Credential Manager desde la Route; cancelado = nada. /login falla -> Toast con «Reintentar» que repite solo /login (nunca a la ficha). Toast 30 dp sobre el botón (ancla 20 por encima). Arreglado fallo de la 3.x: Tasks.await envolvía los errores de Firebase en ExecutionException (todo salía con el genérico). Sin ojo de contraseña (sin dibujo). Apple fuera (B12). |
| F3.3 | Crear cuenta y términos | F3.2 | done | SignUpRoute/SignUpScreen/SignUpViewModel 4.0 (LOG-05.2–05.5, LOG-07.2–07.4) sustituyen a la 3.x (sin LegacyScreen; HbSystemBars). Validación en vivo (propuesta de login.md): cada campo enseña su error al salir de él con algo escrito y desde entonces sigue cada tecla; «Hecho» con el formulario a medias los enseña todos. Reglas de LOG-05.4 (AuthValidation.kt) con la lista de requisitos (PasswordRulesField), también en «Crea una nueva contraseña». Botón activo solo con el formulario válido (B45), en carga mientras se crea. Hueco 7 como el Figma: «No hemos podido usar este correo. Prueba con otro.» para correo ya usado y formato rechazado por Firebase. Doble capa: /login falla → Toast con «Reintentar» que repite solo /login; con la cuenta ya creada, «Crear cuenta» no la vuelve a crear. Google sin ficha (desde Crear cuenta y desde Iniciar sesión, propuesta de LOG-04) → hoja «Términos y condiciones» (TermsSheet) → ficha; «Cerrar» cierra la sesión de Google. Casillas con enlaces a los textos legales (HbCheckbox con AnnotatedString). Borrados LegalFooter, toAuthMessage, AuthNavEvent, LabelledDivider, im_icon_google y 9 strings por idioma. Apple fuera (B12). |
| F3.4a | Ficha: bienvenida y nombre | F3.3, F0.2 | done | (El puente con los pasos de la 3.x que se describe aquí lo sustituyó F3.4b, y el guardado, F3.4c.) ProfileSetupRoute/ProfileSetupScreen/ProfileSetupViewModel (feature/auth) en Routes.CompleteProfile: modal de bienvenida (LOG-06.1, ProfileSetupWelcome), paso del nombre (LOG-06.2–06.4) y esqueleto común de los pasos (ProfileSetupStepLayout: Header Nav, tarjeta, sobretítulo, título, subtítulo, control y botón anclado; sin indicador de pasos, como el Figma). Tarjeta «Ficha de competición» = CompetitorCard (siempre oscura; textura = placeholder GA-ASSETS 4). Nombre: filtro [A-Za-z0-9._] y 16 (usernameInput), 400 ms y luego D14 local (isValidUsername, movida a domain/model/Username.kt) o GET /v2/usernames/{u}/availability (UsernameRepository) cancelando la anterior; estados ayuda/comprobando/libre/cogido/formato/no se pudo comprobar. Convivencia con la 3.x: tras «Continuar» siguen los pasos de la 3.x (CompleteProfileScreen con 5 pasos y el nombre ya elegido) en la misma ruta; su atrás en el primer paso y USERNAME_TAKEN al guardar vuelven al nombre (06.3). Términos en frío: aceptación recordada por uid (TermsRepository, SharedPreferences) al crear cuenta con correo y al «Continuar» de la hoja de Crear cuenta/Iniciar sesión (la hoja se queda allí); si falta, LOG-07.3 sobre 06.2 sin el modal, «Continuar» la guarda y abre la bienvenida, «Cerrar»/atrás cierra sesión y sale a Acceso. B11 provisional (mayúsculas se distinguen, GA-G2). Nuevo icono HbIcons.CheckCircle (check_circle, opsz 24; HbIcons 87). |
| F3.4b | Ficha: foto, país, género, nacimiento, medidas | F3.4a | done | Pasos 4.0 de la ficha en ProfileSetupScreen/ProfileSetupSteps/ProfileSetupViewModel (ProfileSetupStep: Username, Photo, Country, Gender, BirthDate, Height, Weight; todo en SavedStateHandle). Foto: cámara del sistema (TakePicture al FileProvider, con permiso) o Photo Picker, lanzados con launchOrElse (sin app que los atienda, Toast en vez de cierre); ProfilePhotoRepository la prepara en cache/profile_setup (EXIF, cuadrado centrado, ≤ 1080 px, JPEG 85, fuera del hilo principal) y el paso avanza solo. País: CountryData.countries(idioma de la app, códigos en mayúsculas, orden del idioma) y search (sin mayúsculas ni tildes, primero los que empiezan); lista y región cargadas fuera del hilo principal (dispatcher inyectado, core/di/DispatchersModule); preselección SIM → red → región (deviceCountryCodes), si no ES; rueda propia (ProfileSetupWheel: filas de distinto alto como el Figma, inercia y enganche, tocar vecina, tic háptico, TalkBack ajustable) y lista del buscador; tarjeta compacta (06.8) tras elegir en el buscador. Género con fotos del PDF (im_gender_*), avanza a los 220 ms. Fecha con el DatePickerDialog de M3 (medianoche UTC). Altura/peso enteros en rueda + selector FT/CM y LB/KG; B14 en CompetitorProfile.toCreateUserData (el peso decide el sistema, la altura se convierte, valores en la unidad declarada). CompetitorCard con foto, bandera, país/género, Peso/Altura/Edad y el dato del paso en rojo. Guardado PUENTE hasta F3.4c: «Continuar» del peso hace POST /api/users/{id} (USERNAME_TAKEN → 06.3, USER_ALREADY_EXISTS = guardada, resto Toast; sin conexión con «Reintentar») y entra en el Ranking; sin PATCH ni foto ni «¡Ficha completa!». Borrados CompleteProfileScreen/ViewModel, WheelPicker, ic_gender_* y 9 strings + months de la 3.x. |
| F3.4c | Ficha: guardado y «¡Ficha completa!» | F3.4b | done | Guardado definitivo en ProfileSetupViewModel.save(): POST /api/users/{id} (createUser, B14) y después PATCH /api/users/{id}/personal-info (UserRepository.updateProfile, el de Editar perfil) con CompetitorProfile.personalInfoFields() (solo measurementSystem, que el alta no guarda; peso/altura crearían otro registro de composición corporal) y la foto preparada como profilePic si sigue en el móvil (ProfilePhotoRepository.exists; caché vaciada → sin foto). Con los dos sale «¡Ficha completa!» (LOG-06.13, HbDialog Default de un botón «Aceptar» encima del peso); «Aceptar», atrás o tocar fuera → Ranking sin la ficha en la pila (una vez) y se borra la foto local (ProfilePhotoRepository.clear, NonCancellable). Alta hecha (created) y diálogo (completed) en SavedStateHandle: la muerte del proceso entre las dos llamadas o un reintento solo repiten el PATCH; USER_ALREADY_EXISTS = alta hecha. «Reintentar» de los Toast = acción RetrySave (solo si sigue en el peso). Un PATCH fallido nunca deja sin entrar (login.md «Guardado», punto 2): sin foto, completa igual; con foto y fallo pasajero (sin conexión, 5xx, 429), Toast «No hemos podido subir tu foto…» con «Reintentar» (PATCH con la foto) y «Continuar» o atrás siguen sin ella (PATCH solo con measurementSystem y completa salga como salga); otro 4xx, el aviso sin «Reintentar» y lo mismo sin foto. Guardando o con el alta hecha, la rueda y la unidad del peso no responden. USERNAME_TAKEN → 06.3 y, con otro nombre libre, «Continuar» salta al peso. Salir de la ficha (atrás en el nombre, cerrar los términos) borra la foto preparada. UserRepositoryImplTest nuevo (MockWebServer: POST y PATCH multipart con foto). Sin analítica sign_up (A16) ni TUT-01 (fase de tutoriales). 3 vueltas. |
| F3.5 | Recuperar contraseña | F3.2 | done | RecoverPasswordRoute/Screen/ViewModel («Confirma tu correo», LOG-08.2/08.3) y NewPasswordRoute/Screen/ViewModel («Crea una nueva contraseña», LOG-08.8/08.9) sustituyen a la 3.x (sin LegacyScreen; HbSystemBars); «Contraseña cambiada» (LOG-08.10) = HbDialog sobre Iniciar sesión (Routes.SignIn(passwordChanged, email)) con el correo de la cuenta ya escrito. Correo de Iniciar sesión precargado en «Confirma tu correo» (Routes.RecoverPassword(email)). sendPasswordResetEmail -> aviso «Revisa tu correo» sin pistas (también si llegara USER_NOT_FOUND). Enlace de Firebase (?mode=resetPassword&oobCode=…) en cualquier ruta de hitbosss.app = AppLink.ResetPassword -> Routes.NewPassword(oobCode), también en Acceso y sin descartarse al salir de la sesión; al abrir, verifyPasswordResetCode (enlace caducado avisado al momento; correo de la cuenta en pantalla, decisión de José); confirmPasswordReset; signOut solo si la sesión del móvil es de esa cuenta (o no hay). «Mostrar contraseña» (decisión de José): HbTextField(password = true) en Iniciar sesión y en los dos campos de Nueva contraseña. Sin código de 5 dígitos (B13). Parte in-app: GA-LINKS (assetlinks.json + URL de acción de la plantilla en Firebase). |
| F3.6 | Novedades de la actualización | F2.2 | done | WhatsNewRoute/WhatsNewDialog/WhatsNewViewModel (feature/whatsnew) en el destino RankingHome (rankingGraph, junto a la pantalla): LOG-09.1 = HbDialog Default de un botón (common_accept) con «Descubre «Progreso»». Sale con el Ranking en primer plano (entrada RESUMED: después del splash y su fundido, sin otra pantalla encima y después del permiso de notificaciones) y sin enlace pendiente (DeepLinkBus: el enlace va antes). «Aceptar», atrás o tocar fuera = vista; si se sale del Ranking sin cerrarla (enlace, sesión caducada, app cerrada), vuelve a salir. Regla (B16): WhatsNew (enum por versión; 4.0.0 → Progress) + WhatsNewRepository (SharedPreferences nuevas hitbosss_whats_new, clave seen_version). En el primer arranque con este código (LaunchViewModel.init → recordInstall, vaya a donde vaya el splash) se fija: firstInstallTime == lastUpdateTime (PackageInfo) = instalación nueva → seen = versión instalada; distinto = viene de una versión que no guardaba nada (la 3.x) → "0". Sale la más nueva con seen < versión ≤ instalada; al cerrarla, seen = instalada. Crear la ficha (alta hecha, también USER_ALREADY_EXISTS) la deja vista (ProfileSetupViewModel). Actualización obligatoria: no llega al Ranking; sale al actualizar a una versión que pase. Con versionName 3.0.2 (build de desarrollo) no sale: la novedad es de la 4.0.0. |
| F4.1 | Datos del ranking | F0.2 | done | `getRanking`/`getRankingSummary` en HitbosssApiV2; `RankingQuery` (en RankingParams.kt), `RankingPage` (Page<RankingRow> + me), `RankingSummaryItem`; `RankingRepository.getRankingPage`/`getRankingSummary` (la v1 `getRanking(sport)` sigue para las pantallas 3.x). Paginación pura: `RankingPaging.pageOffsetOf` («Tu puesto») + `RankingWindow` (siguiente a 10 filas del final, anterior para la ventana de «Ver», páginas tardías o repetidas ignoradas, sin filas repetidas por usuario). Filtros en la query solo si restringen; `order` siempre; CSV en el orden del Figma; `unit` null = el del usuario (lo pone el servidor). |
| F4.1b | Tabla de niveles local | F0.2 | done | `LevelTable` (domain/model, puro): `thresholds(sport, exercise, gender, order)`, `levelFor(weight, …)` (lbs → kg como el servidor), `ranges(…, order, unit)` de Élite a Principiante (lbs en libras enteras); test de paridad con la copia literal de getLevels.js (sin cambios en el API desde 2026-09-01). La reutiliza F5.3 |
| F4.2a | Ranking: lista, Tu posición, estados | F4.1, F1.9, F2.1 | done | Revisor: APROBADO a la primera; 2 menores a F4.2b (Hallazgos) |
| F4.2b | Ranking: cabecera, barra compacta, franjas | F4.2a, F4.1b | done | Fotos del Hero: GA-ASSETS · Revisor: APROBADO a la primera; 4 menores (1 arreglado al integrar, Hallazgos) |
| F4.3a | Hojas de filtro | F4.2b | done |  Revisor: APROBADO a la primera; 4 menores (Hallazgos) |
| F4.3b | Localización («Cerca») y búsqueda | F4.3a | done |  Revisor: APROBADO a la primera; 3 menores (1 arreglado al integrar) |
| F4.4 | Ver Hit y Comprobar peso | F4.2a | done | Hits antiguos: G3 (B50)  · Revisor: APROBADO a la primera; 5 menores (1 arreglado al integrar); Q28 (comentario) resuelta por José → F4.fix-1 |
| F4.5 | Visor de la foto | F4.2a | done |  Revisor: APROBADO a la primera; 2 menores de estilo en un test |
| F4.fix-1..3 | Comentario en la denuncia (Q28), foco del carrusel al cerrar la búsqueda, espera de «Actual» (e2e F4) | F4.4, F4.3b | done | Revisor: APROBADO. Hallazgos del e2e F4 |
| F5.1 | Almacén local y migración 3.x | F0.2 | done | `core/upload/`: `PendingHit` (meta.json) + `PendingHitStore` (`filesDir/pending/<id>/`, meta con temporal + fsync + `ATOMIC_MOVE`, vídeo movido con respaldo copia→rename→borrar) + `LegacySavedHitMigration` (una vez en `HitbosssApp.onCreate`; `performedAt` 3.x → `liftStart` sugerido; marca solo sin fallos y con el índice viejo legible) |
| F5.2a | Llamadas de subida y `UploadPipeline` | F5.1, F0.3 | done | v2 `createHit` (oneOf por `status`), `renewUploadUrl`, `completeHit`, `deleteHit(onlyPending)`; `core/upload/UploadPipeline` (run/cancel → `UploadOutcome`), `S3PutBody`, `Media3VideoExporter` (sin test JVM: probar en emulador en F5.2b/F5.5). Fallos pasajeros = Retry en su paso; Failed solo lo no recuperable. 2 vueltas de revisión |
| F5.2b | Worker, programación, primer plano, S3 falso | F5.2a | done | WorkManager 2.10 + hilt-work: `UploadWorker` (DATA_SYNC, `setForeground` en try/catch, solo en estados de subida), `UploadScheduler` (KEEP/REPLACE, red, expedited con fallback, backoff 30 s; cancelar = `pipeline.cancel()` y luego `cancelUniqueWork`), `FakeS3Interceptor` solo con DEV_HOOKS (no está en release/internal). Fuera `HitUploadManager`/`HitUploadService`; `LegacyUploadBridge` temporal: las pantallas 3.x suben ya por la 4.0. 2 vueltas de revisión |
| F5.2c | Notificación de subida | F5.2b | done | `UploadNotifications` (plantilla del sistema, 5 estados, `uploadNoticeContent` pura; canales `hit_upload_v3` silencioso y `hit_upload_alerts` alto), `UploadCancelReceiver` (por `UploadScheduler.cancel`), tope `MAX_NETWORK_RETRIES = 5` con cuenta propia `PendingHit.networkRetries` (provisional, José). Probado en emulador: `Media3VideoExporter` OK en dispositivo y fin en «No se pudo subir tu Hit». Sin Live Update (B30). 2 vueltas de revisión |
| F5.3 | Subir Hit: ejercicio y peso | F4.1b, F5.2b | done | `feature/upload/`: Subir Hit (ejercicio, Discos + Barra, «Peso total» en vivo con nivel y tag C1–C6 contra `bests[]` de `getUser`, `last-load`, redondeo, ayuda, aviso de pendientes, B40). FAB → `Routes.UploadHit(exercise)`; fuera `LegacyUploadHitRequests`, `HitUploadSheet/ViewModel`; el permiso de notificaciones ya no se pide al arrancar. 22 capturas, Figma OK |
| F5.4 | Grabación en dos pasos | F5.3 | done | `feature/upload/`: `RecordHitScreen/ViewModel`, `HbRecordingHud`, `HitCamera` (CameraX, HD, 6 Mbps, 2:30, Recording persistente en `HitCameraHolder`: sobrevive a recrear la actividad; vertical bloqueado durante la ruta). Al terminar, `Draft` con `load` y segmentos `0 / liftStart / liftStart` antes de revisar. Fuera `RecordHit` 3.x y `UploadHitUseCase` v1. Probado en emulador (girar y cambiar tema grabando: un solo vídeo). 2 vueltas de revisión + arreglo de integración del orquestador (orientación tras recrear) |
| F5.5 | Revisar Hit y publicar | F5.4, F5.2c | done | `feature/upload/`: Revisar Hit (`ReviewHitScreen/ViewModel`, `ReviewTimeline` puro B42/B55, `HbTrimTimeline`, `ReviewPlayer`); publicar = guardar (Draft) → permiso B54 (`UploadNotificationPermission`, solo la primera vez) → Queued → `enqueue` → Ranking; si `enqueue` falla → Draft + aviso. `core/video/` (recorte, remux con `Mp4Muxer` de `media3-muxer` 1.5.1, inspector) compartido por el worker y la edición 3.x. Fuera `uploadNew`, `EditVideo.newHit/draft`, el borrador y el permiso de `EditVideo`. Probado en emulador. 6 capturas, Figma OK |
| F5.6 | Subida en curso, Hit publicado y errores | F5.5 | done | `feature/upload/`: `UploadStatusViewModel`/`UploadStatusHost` en la raíz (chip `HbUploadChip`, Toasts de pausa/error/cancelada, modal `HbHitPublishedModal` + `HitPublishedMotion` ANI-HP, una sola vez; la copia Published se borra al cerrarlo); `finalize` llama a `RefreshCoordinator.onHitUploaded()`; «Ver Hit» de la notificación → modal (`AppLink.PublishedHit`); «Ver mi Hit en el ranking» → `showRankingOf`. Fuera el banner 3.x (`UploadBannerViewModel`). 33 capturas, Figma/Storyboard OK. 2 vueltas de revisión |
| F5.7 | Hits pendientes | F5.5 | done | `feature/upload/PendingHits*`: lista local (Draft/NeedsAction/Failed/Cancelled, motivo por `errorCode`), reproducir, «Subir» (`UploadScheduler.retry`: a Queued con `networkRetries` 0; «signed size» cancela antes en el servidor; Draft migrado → Revisar Hit), borrar con Dialog (`discard`: local + `DELETE ?onlyPending=true`). Barrido `resumeOrphans` de activos sin trabajo al entrar en la app y en la lista. Accesos: Subir Hit, Ajustes 3.x, «Ver» de Toast y notificación. Fuera «HITS guardados» 3.x y `LegacyUploadBridge`. 10 capturas, Figma OK |
| F5.8 | Registros: guardar, editar, convertir | F5.3 | done | «Guardar como registro» → `POST` training con `load` (F6.7 del API local) → hoja «Registro guardado» (nuevo/igual/primero, desglose, «Ver en mi progreso» → `MetricDetail` 3.x hasta F7, «Convertir en Hit» con `trainingId`); «Editar registro» (total y fecha) manda `weight` + `load` (desglose original si el total no cambia; barra original + discos si cambia; solo `weight` si no quedan discos). G4/G5/G10 provisionales (B19, B20). Figma OK |
| F6.1 | Datos del perfil | F0.2 | done | `ProfileRepository` v2 (perfil por id/username, Hits del usuario con `status`, contador con `limit=1`, progreso, denunciar, editar/ocultar/borrar Hit, ocultos) + `ProfileStats` puro (total y reparto KG/HP con regla Official B34, estrella, RK propio del official sin filtros, ocultos B35). Disciplina incompleta suma lo que tenga (`isComplete`; pendiente José) |
| F6.2a | Mi ficha: cabecera y Resumen | F6.1 | done | `ProfileRoute`/`ProfileScreen` nuevos sobre `ProfileRepository` v2: `HbProfileHeader` (C1), pestañas C2, Ficha KG/HP (`HbStatsCard`, sin StreetHIT ni ranking global), `HbBestMarksTable` (C4), Ajustes. Fuera el perfil 3.x (grupos/eventos, TOP %). Compartir no-op hasta F6.5. 16 capturas, Figma OK |
| F6.2b | Mi ficha: Hits y Progreso | F6.2a | done | Pestaña Hits (chips Todos/En ranking/Superados, filtro por disciplina con `ProfileFilterSheet`, `HbHitThumbnail` con fotograma al 50 % por Coil, paginación de Superados, vacío y sin resultados, ocultos fuera B35) y Progreso (`HbImprovementCard`, `HbProgressRow`, C6). Tocar un Hit → Ver Hit. `HbIcons.FilterList`. 4 vueltas de revisión (la 4ª autorizada por José): bucle de paginación. Figma OK |
| F6.3 | Perfil de otro y opciones | F6.2b, F4.4 | done | Perfil ajeno por id o por nombre (desde Ranking, Ver Hit y enlace `hitbosss.app/<usuario>`; `AppLink.Profile` ya no va a Ranking), etiqueta de origen, visor de foto (también en la propia, Q27), opciones (Compartir enlace, Denunciar con `ReportReasonSheet` compartida vía `ReportFormState`), «Denuncia enviada», 06.3/06.4 (cabecera del origen, H13), `USER_NOT_FOUND` → «ya no existe». `USER_SELF_REPORT` imposible desde la UI. 24 capturas, Figma OK |
| F6.4 | Gestionar mis Hits (provisional) | F6.2b | done | Sin Figma: GA-DESIGN (B5). `OwnHitActionsViewModel` (menú ⋯ en Ver Hit y pulsación larga en la miniatura propia: Ocultar/Mostrar, Editar inicio, Eliminar con Dialog Destructive) sobre `ProfileRepository` v2; Editar inicio = `ReviewHitScreen` en modo `EditStart` sobre el vídeo publicado bajado a caché (`PublishedVideoDownloader`) → `PATCH segments`; `RefreshCoordinator.onHitChanged/onHitDeleted` (Ver Hit recarga en silencio). Fuera `EditVideo*`, `EditHitUseCase`, v1 delete/visibility/edit. 10 capturas (9 nuevas + `ownHitLight` regrabada) |
| F6.5 | Compartir perfil (cromo) | F6.2a | done | Hoja Compartir perfil con el cromo C8 (`HbProfileCard`, lienzo 360×640 → PNG 1080×1920 por `GraphicsLayer`), Guardar en galería (`ImageExporter`: MediaStore `IS_PENDING` en 10+, fichero + MediaScanner y permiso en 8–9, `Pictures/HitBosss/`), Copiar enlace, Stories/WhatsApp (`ACTION_SEND` a la app; si no está, hoja del sistema), Más. 17 capturas, Figma OK |
| F6.6 | Vídeo de Compartir Hit | F4.4 | done | «Compartir» en Ver Hit y en el modal «Hit publicado». `feature/hit/share/`: `ShareHitStoryboard` puro (capas/tiempos ANI-SH, «de N» de `/summary` H10, B51, Q32–Q36), `ShareHitFrameRenderer` (Canvas), `ShareHitVideoComposer` (Media3 1080×1920 30 fps, sin música X8), `ShareHitVideoGenerator` (`@Singleton` + Mutex, carpeta de trabajo por trabajo, fallback al vídeo crudo), hoja «Preparando el vídeo». Fuera `HitActions*`, `HitVideoBranding/Effects`. `PublishedVideoDownloader` con tope 210 MB, cancelable y con test (cierra el hallazgo de F6.4). Música: X8 |
| F7.1 | Gráfica de evolución | F1.1 | done | `HbLineChart` (DS): escala `HbChartScale` pura (pasos 1·2·5 × 10ⁿ desde 0,1, marcas exactas en BigDecimal, etiquetas con `formatWeightValue`), anillos con halo, área, rombo de Hit, objetivo discontinuo, leyenda, `tickCount` (5 por defecto; Fuerza 4), colores B52. `LineChart.kt` 3.x sigue (A4). 12 capturas, Figma OK |
| F7.2 | Físico: principal y medidas | F7.1, F2.1 | done | Progreso 4.0 (`ProgressRoute`/`ProgressViewModel`): cabecera, selector Físico|Fuerza, M1 Medidas + IMC (`BmiScalePosition`), M2 Composición (reparto), carrusel con Page Indicator, hojas de Medidas y Composición (H6, solo lo que cambia), cargando/vacío/error/sin conexión. Grasa solo en `domain/util/BodyFat` (B21). Fuera `LegacyMainTabs`, `MetricsScreen/ViewModel`, `MetricDetailScreen`. Fuerza = 3.x bajo el selector hasta F7.6. M3–M5 solo títulos hasta F7.3/F7.4a/F7.5. 33 capturas, Figma OK |
| F7.3 | Físico: objetivos | F7.2 | todo | |
| F7.4a | Físico: tarjeta y detalle de evolución | F7.2 | todo | |
| F7.4b | Físico: registros | F7.4a | todo | |
| F7.5 | Físico: fotos | F7.2 | todo | |
| F7.6 | Fuerza: principal, rival, datos | F7.1, F4.1 | todo | |
| F7.7 | Fuerza: objetivos, registros, evolución | F7.6, F5.8 | todo | |
| F8.1 | Ajustes, idioma, medida, sesión, cuenta | F2.1 | todo | |
| F8.2 | Editar perfil | F8.1, F0.2 | todo | G11 provisional (B25) |
| F8.3a | Privacidad y textos legales | F8.1 | todo | |
| F8.3b | Reglas y guía para grabar | F8.1 | todo | |
| F8.3c | Calculadora de HitPoints | F8.1 | todo | |
| F8.4 | Soporte, feedback, invitar, Hits ocultos | F8.1, F6.1 | todo | Hits ocultos sin Figma: GA-DESIGN (B5) |
| F9.1 | Tutoriales | F4.2b, F6.2b, F4.4 | todo | |
| F9.2 | Accesibilidad y textos | F4–F8 | todo | |
| F9.3 | Inglés por revisar | F9.2 | todo | `done` al entregar la lista (A26); GA-COPY |
| F9.4 | Analítica | GA-ANALYTICS | blocked | Decisión de José (A16) |
| F10.1 | Borrar lo viejo | tag `a4-f9-done` | todo | |
| F10.2 | Release con R8 y versión | F10.1 | todo | `versionCode`: José |
| F10.3 | Recorrido completo y documentación | F10.2 | todo | |
| F11.1–F11.3 | Plegables y tablets | GA-ADAPTIVE | gate | Solo si José lo activa (A15) |

## Puertas

| Puerta | Qué falta | Estado |
|---|---|---|
| GA-ASSETS | Exportaciones que no salen bien del PDF: lista completa en «Para José: GA-ASSETS» (F1) | abierta, **no bloquea** (José, 2026-11-18): placeholders hasta que lleguen; se vinculan entonces |
| GA-G2 | Decisiones de `05-api-gaps.md` (G1–G20) con backend y las «revisables» del API | abierta |
| GA-DESIGN | Lista «Para diseño» de abajo | abierta |
| GA-COPY | Inglés nuevo y textos que el Figma no trae | se abre en F9.3 |
| GA-LINKS | `assetlinks.json` en `hitbosss.app` | abierta |
| GA-ANALYTICS | ¿Firebase Analytics? (A16) | abierta |
| GA-ADAPTIVE | ¿Plegables y tablets en la 4.0.0? (A15) | abierta |
| GA-PRE | API 4.0 en PRE + subida real con permiso + release interna. Desde F5 (José): una subida real en PRE con `staging`; confirmar ahí atrás con teclado en Subir Hit, remux AAC reproducido en iOS, resplandor en API 26–27 y chip con recorte de cámara | cuando el API pase sus puertas |

## Para José: GA-ASSETS (lista de F1)

**Decisión de José (2026-11-18)**: se usan placeholders para todo lo de esta lista y se vinculan los definitivos
cuando José los consiga (una tarea `F<n>.fix` o la que toque). Cada tarea que ponga un placeholder lo anota aquí:
pantalla, fichero/recurso y medida que necesita el definitivo.

Placeholders puestos:
- F4.2b: fotos del Hero (RNK-01.1/02): las 4 del PDF (Flujo 02: Powerhit · Sumatorio, Sentadilla, Press banca, Peso muerto; 1685×864 → `res/drawable-nodpi/im_hero_{powerhit,squat,bench,deadlift}.jpg` a 1170×600, ≈60 KB) con permiso de José; marcas comerciales visibles (punto 11). **Faltan 5**: Peso muerto sumo, Crosshit · Sumatorio, Snatch, Clean, Clean & Jerk → sin foto (fondo oscuro del Hero) hasta tenerlas. Definitivo: ≥ 1170×600 (390×200 dp, xxhdpi), sujeto a la derecha (el texto va a la izquierda con degradado). Al llegar: `RankingExercise.heroPhoto()` en `RankingCarousel.kt`.
- F3.4b: foto en color de la tarjeta «Mujer» (LOG-06.9, estado elegido «foto en color con tono rojo»): el PDF solo la trae en blanco y negro → la elegida sale en blanco y negro (feature/auth/ProfileSetupSteps.kt, R.drawable.im_gender_female). Definitivo: la misma foto en color, 2:3 como la del hombre, ≥ 525 × 788 px (mejor 1024 × 1536). Al llegar: sustituir im_gender_female.jpg (la versión no elegida la pinta la app en blanco y negro).
- F3.4b: la tarjeta sigue con el placeholder de la textura de F3.4a (GA-ASSETS 4), también en la compacta (358 × 138, la misma imagen recortada).
- F3.4b: fotos de género: pedir las dos en color a ≥ 700×1000 px (la de mujer solo existe en B/N en el PDF: elegida no sale «en color con tono rojo»). José (2026-11-19): **sí se pueden usar**; se retocan más adelante junto con el resto de assets.
- F3.4a: textura de la tarjeta «Ficha de competición» (LOG-06; GA-ASSETS 4, la misma familia que la cabecera del Perfil) → bg/surface oscuro liso #1C1C1C con borde 1 border/strong oscuro #4D4D4D (feature/auth/CompetitorCard.kt). Definitivo: 358 × 226 dp con radio 16 → ≥ 1074 × 678 px (xxhdpi; mejor 1432 × 904), tajo rojo con brillo incluido. Al llegar: una Image (ContentScale.Crop) de fondo de la tarjeta, recortada a su forma; el contenido no cambia.
- F3.4a: imagen del modal de bienvenida (LOG-06.1; filas de ranking de muestra sobre un brazo con polvo rojo) → bloque liso bg/canvas oscuro #111111 (feature/auth/ProfileSetupWelcome.kt). Definitivo: 326 × 188 dp a sangre arriba del modal → ≥ 978 × 564 px (mejor 1304 × 752), sin personas reales de prueba; las esquinas de arriba (radio 24) las recorta la app. Al llegar: una Image (Crop) en lugar del bloque.
- F3.1: foto de marca de Acceso (LOG-01.2; GA-ASSETS 3) -> fondo liso bg/canvas oscuro #111111 (feature/auth/AccessScreen.kt, AccessContent). Definitivo: la composición aplanada (foto + máscara + brillo + «S»), >= 1170 px de ancho (390 dp a xxhdpi), alto para cubrir de y 120 al fondo de un marco de 844 (>= 2172 px; mejor 1170 x 2532 para pantallas altas), sin personas reales de prueba. Al llegar: una Image (ContentScale.Crop, Alignment.TopCenter) entre el logo (franja de 44 bajo la barra de estado) y el fondo, con un degradado a bg/canvas oscuro en su parte baja para que se lean los botones; el resto de la pantalla no cambia.
- F2.2: foto del podio del splash → fondo liso #040509, el negro de los bordes de la foto (`feature/launch/SplashScreen.kt`;
  definitivo ≥ 1170×2532).
    Al llegar: una `Image` (Crop) al fondo de `SplashScreen` y, si se quiere, la foto también como `windowBackground`
    del tema de la app (login.md «Cómo se hace en Android»; hoy no hace falta: el primer frame de Compose ya es el splash,
    comprobado sin destello en el emulador).

Inventario de las 496 imágenes raster de los 280 PDF de Scope. A sangre en xxhdpi hace falta ≥ 1170 px de ancho.
1. **Hero**: el PDF trae 4 fotos válidas (Powerhit, Sentadilla, Press de banca, Peso muerto, 1685×864) y la de la
   ficha (1672×941). **Faltan las de los otros 5 ejercicios.**
2. **Foto del podio** (Splash y cierre del vídeo de Compartir Hit): 864×1536. Insuficiente: ≥ 1170×2532.
3. **Foto del Acceso** (dos atletas ante la «S» roja con brillo): va en capas (foto 768×1376, máscara, brillo,
   «S»). Pedir la composición aplanada a ≥ 1170 px de ancho.
4. **Textura oscura con tajo rojo** (cabecera de perfil, ficha, editar perfil): 1024×1536, por debajo (≥ 1170).
5. **Ilustración del Tutorial 01** (monumento con la «S»): 941×1672 para 358 dp, por debajo (≥ 1074).
6. **Iconos de terceros**: YouTube y Strava (Editar perfil), WhatsApp y correo (Invitar; el Figma pone «WA», «@»),
   Instagram y TikTok en blanco (perfil; hoy solo los PNG de color de la 3.x) y el logo oficial de Apple (botón social,
   si entra B12). La «G» de Google sí sale vectorial del PDF con los trazos y colores oficiales (F1.3): solo confirmar.
7. **Insignias oficiales** de App Store y Google Play (cierre del vídeo de Compartir Hit).
8. **Música** del vídeo de compartir (licencia).
9. **Por confirmar en F5**: foto de cabecera de «Hit publicado» (la nota pide cuadrada ≥ 1024; en el PDF, 941×1835)
   y fondo de «Graba tu Hit» (depende de P19: ¿cámara o imagen?).
10. **Banderas que faltan** (F1.9): FLAGS trae 201; ≈50 códigos ISO del selector de país no tienen bandera (p. ej. XK,
    KN San Cristóbal y Nieves, PR, GI, MO, FO, GL, KY): hoy se pintan solo con el código. Y el Figma tiene BH y BS
    cambiadas (corregido en la app).
11. **Marcas de terceros en las fotos del Hero**: las del PDF llevan logos comerciales a la vista (discos, rodilleras).
    ¿Se pueden usar en la app? La foto de test `test/resources/designsystem/hero_squat.jpg` (de la ficha) es una de
    ellas: **José confirma si se versiona** o se cambia por una sintética.
12. Relacionado: icono de 512 px de Play Store (GA-DESIGN, B43) y Roboto Medium empaquetada para el botón de Google
    (Hallazgos F1.3; hoy usa la fuente del sistema).

Salen bien del PDF (no van a la puerta): la tarjeta de la calculadora (1536×864), las fotos de Subir Hit (1024–1376
px), toda la marca (vectorial) y las 201 banderas que hay (vectores de `Ranking Card/País.pdf`, F1.9; las que faltan,
punto 10).
- F5.3 (placeholders sacados del PDF del Flujo 10): `drawable-nodpi/im_upload_total_weight.jpg` (foto de la tarjeta «Peso total», 1376×768, vale), `im_upload_plates.webp` (discos, fondo blanco quitado a mano) e `im_upload_bar.webp` (barra). Para discos y barra hacen falta PNG con transparencia.
- F5.4 (placeholders del PDF del Flujo 09): `drawable-nodpi/im_record_step_plates.webp` e `im_record_step_lift.webp` (miniaturas de los pasos de la guía).
- F5.6 (punto 9): `drawable-nodpi/im_upload_published_lifts.webp`, foto de cabecera de «Hit publicado» recortada del PDF del Flujo 09 (1344×848; solo la zona de cabecera, sin la parte que va detrás de los textos). Falta la definitiva cuadrada ≥ 1024.
- F6.2a (puntos 4 y 6): cabecera del Perfil (C1) con el `bg/canvas` oscuro liso #111111 en lugar de la textura con tajo rojo (`feature/profile/HbProfileHeader.kt`; definitivo: 390 × 288 dp a sangre → ≥ 1170 × 864 px, mejor 1170 × 1000 para pantallas altas; al llegar, una Image Crop de fondo de la cabecera). Glifos blancos de Instagram y TikTok: `res/drawable/ic_social_instagram.xml` y `ic_social_tiktok.xml` son `photo_camera` y `music_note` de Material Symbols (vector de 24 dp, se pinta a 16; al llegar, se sustituye el fichero). Las demás redes usan `ic_social_link.xml` (el Figma no las dibuja).

## Para diseño (GA-DESIGN)

- F3.2 (sin dibujo): «Entrando…» (LOG-02.A) solo cambia el botón, como en el dibujo; los campos, enlaces y Google conservan su aspecto pero no responden hasta que acaba (la propuesta de login.md era deshabilitarlos, lo que los pintaría en gris). Google usa el mismo estado mientras el selector de cuentas está abierto (LOG-04, propuesta).
- F3.2 (sin dibujo): /login falla tras entrar en Firebase = Toast Error con «No se pudo verificar tu cuenta. Inténtalo de nuevo.» (o «Sin conexión…» si no hay respuesta) y «Reintentar», que repite solo /login. Demasiados intentos y el resto: Toast sin acción. Google cancelado: nada.
- F3.2 (sin dibujo, Pregunta 7): sin botón de mostrar la contraseña (ni LOG-02 ni la ficha del Text Field lo dibujan). OJO: la 3.x sí lo tenía en Iniciar sesión («Mostrar contraseña»): es una pérdida respecto a la versión publicada. Si José lo quiere, va en HbTextField (P16 de F1.5).
- F3.2: sin nota legal en Iniciar sesión (la 3.x llevaba «Al iniciar sesión aceptas la Política… y Términos…»; LOG-02 no la dibuja; la nota está en Acceso).
- F3.5: mientras se pide el correo, se comprueba el enlace al abrir «Crea una nueva contraseña» o se cambia la contraseña, el botón en carga (Button del DS con spinner); se puede ir escribiendo mientras se comprueba el enlace. (Iniciar sesión dibuja «Entrando…»; aquí no hay texto dibujado.)
- F3.5: enviado = Dialog «Revisa tu correo» · «Si hay una cuenta con {correo}, te hemos enviado un enlace para cambiar tu contraseña.» · «Aceptar» (vuelve a Iniciar sesión, como la 3.x). No dice si el correo tiene cuenta (LOG-03.A/05.3).
- F3.5: formato del correo mal (Firebase ERROR_INVALID_EMAIL) = error bajo el campo con err_invalid_email («El correo no es válido»). Sin conexión = Toast con «Reintentar» 30 dp sobre el botón; demasiados intentos y el resto = Toast sin acción.
- F3.5: nueva contraseña: «Las contraseñas no coinciden» bajo la confirmación (al enviar); contraseña débil de Firebase (ERROR_WEAK_PASSWORD) = «La contraseña es demasiado débil.» bajo el primer campo; enlace caducado o ya usado (ERROR_EXPIRED_ACTION_CODE / ERROR_INVALID_ACTION_CODE, ya al abrir) = Dialog «Enlace caducado» · «El enlace para cambiar la contraseña ha caducado o ya se ha usado. Pide uno nuevo.» · «Pedir otro enlace» (a «Confirma tu correo»); atrás o fuera lo cierran.
- F3.5 (decisión de José, aspecto provisional): «Cuenta: {correo}» bajo el texto de LOG-08.8, a 8, Body/M content/secondary con el correo en Body/M SemiBold content/primary; los campos a 24. Un correo largo baja de línea (se parte donde no cabe). Sale cuando el enlace se ha comprobado; mientras se comprueba (o si falló por la red) su hueco de una línea queda reservado, así que los campos no se mueven al aparecer (con enlace caducado no hay hueco).
- F3.5: si la sesión abierta en el móvil es de OTRA cuenta, no se cierra: Dialog «Contraseña cambiada» (título de 08.10) con texto propio «¡Listo! Ya has cambiado la contraseña de {correo}. La sesión abierta en este móvil no cambia.» sobre «Crea una nueva contraseña»; «Aceptar» vuelve a la app.
- F3.5 (decisión de José, aspecto provisional; ds-forms P16): ojo de los campos de contraseña = icono final de HbTextField (zona de 48, icono de 24 en content/primary): `visibility` (oculta: «Mostrar contraseña») y `visibility_off` (visible: «Ocultar contraseña»), Material Symbols Sharp de contorno, tamaño óptico 48 como los demás de contorno del campo (F1.2).
- F3.3 (sin dibujo, Pregunta 19): en las casillas de Crear cuenta y de la hoja de términos, «Política de privacidad» y «Términos y condiciones de uso» son enlaces subrayados (color de la etiqueta) que abren los textos legales de la 3.x (LegalSheetHost), como la nota de Acceso. Tocar el enlace no marca la casilla. OJO: el enlace ocupa más de media etiqueta, así que tocar «en medio» de la fila abre el texto en vez de marcar; se marca tocando la casilla o «Acepto la/los». TalkBack: la fila entera conmuta.
- F3.3 (sin dibujo, Pregunta 19): la hoja «Términos y condiciones» sale encima de la pantalla donde se tocó Google (Crear cuenta o Iniciar sesión), no sobre la ficha; «Continuar» (activo solo con las dos casillas, B45) lleva a la ficha (06.1). «Cerrar», atrás, tocar fuera y deslizar = no aceptar: se cierra la sesión de Firebase de esa cuenta de Google y se queda en la pantalla (sin aceptar no se sigue ni queda una sesión a medias). En Crear cuenta las casillas de la hoja son las del formulario (si ya estaban marcadas, la hoja sale marcada).
- F3.3 (sin dibujo, Pregunta 8): cuándo salen los errores: correo sin forma de correo («El correo no es válido», err_invalid_email, como F3.5) y la lista de requisitos, al salir del campo con algo escrito y desde entonces en vivo (la lista desaparece y vuelve la ayuda cuando cumple todo); «Las contraseñas no coinciden» al salir de la confirmación o en cuanto tiene tantos caracteres como la contraseña (es el último campo); «Hecho» del teclado con el formulario a medias los enseña todos. El correo ya usado solo se sabe al enviar.
- F3.3 (sin dibujo, Pregunta 6): creando la cuenta, el botón en carga (Button del DS con spinner, como F3.5; no hay texto dibujado); lo demás no responde. Sin conexión = Toast con «Reintentar» 30 dp sobre el botón (como LOG-02.B); demasiados intentos y el resto = Toast sin acción; /login falla tras crear = Toast «No se pudo verificar tu cuenta. Inténtalo de nuevo.» con «Reintentar» (solo /login).
- F3.3 (sin dibujo): Firebase rechaza la contraseña por débil (solo si se activa una política más estricta que la de la app) = «La contraseña no cumple los requisitos.» bajo el campo (con la lista si no cumple las reglas). Sustituye a «La contraseña es demasiado débil.» también en «Crea una nueva contraseña».
- F3.3 (sin dibujo): «Crea una nueva contraseña» lleva la ayuda «Mínimo 8 caracteres…» bajo «Nueva contraseña» y la lista de LOG-05.4 al salir sin cumplirla (propuesta de login.md para 08.8); la confirmación queda 24 dp más abajo que en el dibujo. «Restaurar contraseña» solo se activa con una contraseña válida y la confirmación igual (antes: las dos escritas).
- F3.3 (sin dibujo): cada requisito de la lista se lee en TalkBack con su estado («Cumplido» / «Pendiente»), no solo con el color.
- F4.1b: rangos en lbs y en HitPoints sin dibujar: se pintan con números enteros, igual que los de kg («Hasta 130 lbs», «131–218 lbs»… en Sentadilla hombre; HP «Hasta 55», «56–75»…). Hay que confirmarlo.
- F3.6 (login.md Pregunta 21, sin dibujo): cuándo sale «Novedades». Provisional: sobre el Ranking, una vez por versión y solo a quien actualiza; después del splash y del permiso de notificaciones; si hay un enlace entrante, el enlace primero y el aviso cuando vuelva al Ranking; sesión caducada con el aviso abierto → a Acceso sin contarla como vista (sale tras volver a entrar); no sale tras crear la ficha (cuenta nueva: como una instalación nueva); con varias versiones saltadas, solo la más nueva. Atrás y tocar fuera la cierran y cuentan como vista (propuesta de la spec + comportamiento Default del DS).
- F3.6 (Pregunta 21): la novedad de la 4.0 es el texto del Figma, «Descubre «Progreso»» (en la 3.x la pestaña se llamaba «Métricas»). ¿Lleva otra o más de una?
- F3.6 → F9.1 (Pregunta 21, orden con TUT-01): propuesta, Novedades primero y TUT-01 al cerrarla (quien viene de la 3.x verá las dos). F9.1 tiene que esperar a WhatsNewViewModel.state == null.
- F3.4c (Pregunta 17, sin dibujo): guardando, «Continuar» del peso gira, atrás no hace nada y la rueda y la unidad del peso no responden. Fallo del alta (POST): Toast con su texto; con «Reintentar» solo sin conexión; atrás vuelve a los pasos (y un «Reintentar» ya fuera del peso no hace nada). Fallo del PATCH (alta ya hecha; foto y sistema de medida): sin foto, la ficha queda completa sin aviso; con foto y fallo pasajero (sin conexión, 5xx, 429), Toast «No hemos podido subir tu foto. Puedes ponerla luego desde tu perfil.» con «Reintentar» (vuelve a subirla), y «Continuar» o atrás/flecha = seguir sin la foto (otro PATCH solo con el sistema de medida y «¡Ficha completa!» salga como salga); con foto y otro 4xx (UPLOAD_NOT_IMAGE, PAYLOAD_TOO_LARGE, USER_FORBIDDEN_OTHER…), el mismo aviso sin «Reintentar» y se sigue sin la foto. Con el alta hecha, la rueda y el selector del peso no responden (mismo aspecto, sin dibujo de deshabilitado). La foto se pone luego en Editar perfil (ya manda profilePic). Diseño: ¿texto propio, aviso en el diálogo o un «Seguir sin foto» explícito?
- F3.4c (sin dibujo): el aviso del caso «4xx con foto» sale bajo el velo de «¡Ficha completa!» (el Toast vive en la pantalla y el diálogo en su ventana) y se va al tocar «Aceptar». En la práctica no ocurre (la foto preparada es un JPEG de ≤ 1080 px).
- F3.4c (Pregunta 16): «¡Ficha completa!» con un solo botón, «Aceptar» (el dibujo); sin «Subir Hit» aunque la nota diga «invita a subir un primer Hit o a ver el ranking». Atrás y tocar fuera del diálogo también entran en el Ranking (la ficha ya está guardada; no hay otro camino).
- F3.4c (sin dibujo): tras USERNAME_TAKEN al guardar se vuelve al nombre en 06.3 y, con un nombre libre, «Continuar» lleva directo al peso con todo lo elegido (no se repasan los pasos); otro «Continuar» guarda con el nombre nuevo. Atrás en ese nombre sigue siendo «salir de la ficha» (a Acceso, como F3.4a): se pierden los pasos ya hechos. ¿Debería volver al peso? (No se cambia: el peso con el nombre cogido volvería a fallar al guardar.)
- F3.4b (sin dibujo, Pregunta 11): foto elegida (cámara o galería) → recorte cuadrado centrado automático, sin pantalla de recorte, y el paso avanza solo al país (como 06.6, que ya enseña la foto). Volviendo a la foto con foto puesta, abajo sale «Continuar» en vez de «Ahora no» (las filas sirven para cambiarla). La insignia «+» no se puede tocar. Mientras se prepara la foto, las filas no responden y «Ahora no» gira.
- F3.4b (sin dibujo): foto que no se puede leer = Toast «No hemos podido usar esa foto. Prueba con otra.»; cámara sin permiso = Toast «Para hacer una foto, permite el acceso a la cámara.» (se pide el permiso al tocar «Hacer una foto»; la cámara del sistema lo exige porque la app declara CAMERA); ninguna app del móvil atiende la cámara o el selector (la cámara no es obligatoria en el manifiesto) = Toast «No hay cámara disponible.» / «No hay galería disponible.».
- F3.4b (sin dibujo): al llegar al país, mientras se carga la lista (fuera del hilo principal, unos milisegundos) no hay rueda y «Continuar» está deshabilitado.
- F3.4b (Pregunta 12): la tarjeta compacta (06.8) sale al elegir un país en el buscador y se queda así mientras se esté en el paso (también al volver a él); mover la rueda no la compacta (para que el contenido no salte bajo el dedo). «Continuar» se mantiene en 06.8 (no dibujado; sin él no se podría seguir).
- F3.4b (sin dibujo, LOG-06.7): con algo escrito en el buscador se ocultan sobretítulo, título, subtítulo y «Continuar» (como 06.7) y la rueda deja sitio a la lista; vacío, vuelve la rueda. «Buscar» del teclado lo cierra; atrás (flecha o sistema) con algo escrito vacía el buscador. Sin coincidencias: Empty State Sin resultados «Sin resultados» / «No hay ningún país que coincida con «{texto}».» (B6). Orden de la lista: primero los que empiezan por lo escrito.
- F3.4b (Pregunta 12): país preseleccionado por SIM → red → configuración regional; si ninguno está en la lista, España (el de la 3.x). Los nombres van en el idioma de la app (no siempre en español, como la 3.x) y en el orden alfabético de ese idioma.
- F3.4b (sin dibujo): al llegar al género, ninguna tarjeta elegida (las dos en blanco y negro) y la tarjeta enseña «—» en rojo. El dato del paso en curso va en rojo también cuando aún falta («—»).
- F3.4b (Pregunta 14): fecha sin elegir = «—» en content/disabled en los tres campos y «Continuar» deshabilitado (B45). El selector (DatePickerDialog de M3, calendario o escribiéndola) se abre, sin fecha, en el mes de hace 25 años (el valor de la 3.x); deja días hasta hoy y años de hace 100 hasta este. Sin edad mínima (hueco 13: ni Figma ni API la fijan; la 3.x pedía 18–90, pero D18 tiene subjunior ≤ 18). Día y mes con dos cifras («05»).
- F3.4b (Pregunta 15): altura y peso enteros (como el dibujo; la 3.x tenía decimales en el peso). Rangos de la 3.x: 130–230 cm, 4'0"–7'11", 45–200 kg, 100–440 lb (OJO: un subjunior de menos de 45 kg no cabe). Valores iniciales de la 3.x: 170 cm y 70 kg (154 lb). En FT la rueda y la tarjeta dicen pies y pulgadas («5'11"», sin unidad). La tarjeta pinta el peso con el símbolo de la app («165 LBS», A19) aunque el selector diga «LB» (literal del Figma).
- F3.4b (B14 + hueco 5): un solo sistema, el del selector de peso; de entrada el peso sale en el sistema de la altura elegida (FT → LB, CM → KG), pero cambiar uno no cambia el otro.
- F3.4b (sin dibujo): la rueda da un tic háptico por fila, una vecina se centra al tocarla y TalkBack la trata como un control ajustable (deslizar arriba/abajo) con el valor dicho («183 centímetros», «España»). El selector de unidad mide 46 × 40 la elegida y 46 × 20 la otra (el Figma): por debajo de los 48 dp de zona táctil.
- F3.4b (SUSTITUIDO por F3.4c; provisional hasta F3.4c, Pregunta 17): guardando, «Continuar» del peso gira y atrás no hace nada; error = Toast (sin conexión, con «Reintentar» que vuelve a guardar); sin «¡Ficha completa!».
- F3.4b: en el paso del peso la tarjeta mezcla sistemas («165 LBS» con «1,83 M») aunque se guarde en imperial (B14). Propuesta: pintar la altura en el sistema del peso.
- F3.4b: CM→FT→CM pierde precisión (171 → 170) y los rangos no cuadran (4'0"–4'2" y > 230 cm solo caben en pies): Pregunta 15. Edad mínima: hueco 13.
- F3.4a (sin dibujo, Pregunta 9 / hueco 2): estados del nombre que el Figma no dibuja. Mientras se escribe y mientras se comprueba: la ayuda («Letras, números y guion bajo») y «Continuar» deshabilitado, sin spinner. Formato no válido (D14), 400 ms después de la última tecla: texto y subrayado en error y, con el icono, el copy del contrato de USERNAME_INVALID («Usa de 3 a 16 letras o números. Puedes poner . o _ en medio, sin repetirlos.», dos líneas a 390). Sin conexión / demasiadas peticiones / otro fallo: el mensaje con icono de error en la línea de ayuda (err_network, err_too_many_requests o «No hemos podido comprobar el nombre. Inténtalo de nuevo.»), el nombre sin color de error; se reintenta al volver a escribir.
- F3.4a (hueco 2): contador «{n}/16» (B11; el Figma dice «/25»). La ayuda se deja con el literal del Figma «Letras, números y guion bajo» aunque D14 admite también «.» (no cambiado sin texto de diseño).
- F3.4a (B11, GA-G2): el nombre se guarda y se comprueba tal cual se escribe; el campo y la tarjeta lo pintan en mayúsculas (Display/L y Display/M), así que «Marcos_82» y «marcos_82» se ven iguales y pueden ser dos usuarios. Pendiente de José/backend.
- F3.4a (sin dibujo, Pregunta 18): atrás (flecha, sistema o con el modal de bienvenida abierto) en el paso del nombre sale a Acceso SIN cerrar la sesión de Firebase, como la 3.x (la próxima apertura vuelve a la ficha). Con la hoja de términos abierta, atrás = «Cerrar» (cierra la sesión, como en F3.3).
- F3.4a (propuesta de login.md): el modal de bienvenida no se cierra tocando fuera; atrás sale de la ficha (no cierra el modal). Sin animación de entrada. Centrado en el área segura como el Dialog del DS (coincide al píxel con el Figma con los insets 40/16) y con la sombra Floating que dibuja el Figma.
- F3.4a (sin dibujo): sin overlays, el foco va al nombre (también al volver de los pasos de la 3.x); «Hecho» del teclado = «Continuar» si el nombre está libre. Nombre muy largo en la tarjeta: una línea con «…».
- F3.4a: la tarjeta es decorativa para TalkBack (todo lo que enseña está en el formulario); la línea bajo el nombre es una región viva (se anuncia sola).
- F3.4a (provisional, convivencia): tras el nombre siguen los pasos de la 3.x (aspecto 3.x, cabecera «Configurar Perfil», 5 pasos) hasta F3.4b/F3.4c.
- F3.3: enlaces en las casillas de consentimiento (P19): el enlace ocupa la mayor parte de «Acepto la Política de
  privacidad», así que tocar el centro abre el texto en vez de marcar (se marca en el cuadrado o en «Acepto la/los»;
  TalkBack bien). ¿Enlaces sí o no? Ayuda de la contraseña en 2 líneas: el texto del Figma no cabe en 358 dp (proponer
  una frase más corta). El botón «Crear cuenta» gira mientras el selector de Google está abierto (sin dibujo).
- **«Mostrar contraseña» (P7, ds-forms P16): DECIDIDO por José (2026-11-18): el ojo va en todos los campos de contraseña** (Iniciar sesión y Nueva contraseña en F3.5; Crear cuenta en F3.3). Antes: (Crear cuenta tiene reglas de 8+ y LOG-05.4
  dibuja la contraseña en claro). La 3.x lo tenía; la 4.0 no (ni LOG-02 ni la ficha lo dibujan). Si se aprueba: unas 10
  líneas con `HbTextField(trailingIcon, onTrailingIconClick)` y el icono `visibility_off` (`symbols.py`).
- F3.1 (sin dibujo): nota legal de Acceso con «condiciones de uso» y «política de privacidad» subrayados como enlaces (Body/S con subrayado, content/tertiary) que abren la hoja de la 3.x (LegalSheetHost) hasta F8.3a; el Figma la dibuja sin enlaces (Pregunta 26). Tarea: «Textos legales enlazados como hoy».
- F3.1 (sin dibujo): sesión caducada sobre Acceso = el Toast Info sale 10 dp por encima de «Crear cuenta» (LOG-02.B: «encima del botón principal») y con el tema de Acceso (oscuro): fondo #F4F4F4 y texto oscuro, aunque el sistema esté en claro (si no, #111111 sobre #111111). Flujo 10 no exportado.
- F3.1 (sin dibujo): LOG-01.A no tiene estado «reintentando»: el botón no cambia mientras se pregunta (como mucho 4 s; sin red falla al momento); un segundo toque mientras tanto no repite la llamada. No recarga sola al volver la red (la nota dice «se pide conexión con un único botón»).
- F3.1: LOG-01.A sigue el tema del sistema (el Figma solo la dibuja en claro; oscuro = tokens). Acceso es siempre oscuro.
- **Pregunta abierta (F2.4)**: ¿habrá enlace de un Hit? Hoy `https://hitbosss.app/hit/<id>` provisional (no lo define
  nadie; el Figma comparte un Hit como vídeo, ANI-SH). Si no lo habrá, se borran `AppLink.Hit` y sus tests.

- Barra: iconos de las 3 pestañas (B1); el Figma solo dibuja barras de 4 con Comunidad.
- Gestionar Hits propios y Hits ocultos: sin pantallas (B5; F6.4, F8.4).
- Estados no dibujados construidos con el DS (B6): se irán añadiendo aquí por pantalla.
- Icono del launcher Android (B43): hecho provisional en F1.2 (adaptive, fondo #E00038, isotipo blanco al 55 %, capa
  monocroma = el foreground). Falta el de 512 px de Play Store (§5.3).
- F1.3 (provisional, sin dibujo o por confirmar): P3 estado de carga del botón (contenido oculto + spinner 20/20/16,
  clic bloqueado); P4 `videocam` de «Grabar Hit →» a 20 dp (en el Figma ≈ 24); P6 FAB pulsado; P11 botón de grabar
  sin Pressed/Disabled/Focus; botón social deshabilitado al 38 %; ripple de M3 (10 %) encima del color Pressed.
- F1.4 (provisional): P5 posición del badge en `HbIconButton` (medida en S en PRF-01.7: centro a 6 dp del final y 10
  del borde superior; L y M extrapolados; las píldoras crecen hacia fuera); P9 chip Selected+Pressed (solo ripple) y
  Selected+Disabled (pinta Disabled); P14 icono del tag a 12 dp, 2 del texto; P16 píldora de alto 16, padding 4,
  «99+», `Count ≤ 0` no se pinta; deslizamiento de 200 ms del Segmented; padding de la etiqueta del Tab Item 12 → 4
  antes de cortar con «…»; ripple sobre Pressed en los chips.
- F1.5: **P3** el icono final del Text Field en Disabled va en `content/primary` (como la ficha; la spec proponía
  `content/disabled`): un icono de acción deshabilitado parece activo, ¿intencionado? **P4** foco azul en Search y negro
  en Text Field. **P16** sin ojo de mostrar contraseña (sin dibujo, no hecho). **P7** Disabled de Checkbox (borde
  `border/default`, marca `content/disabled`) y Switch (colores M3 del tema) sin dibujo. Error con foco: manda Error.
  Cursor en `content/brand`. El contenido no se mueve al enfocar (Text Field, Search). Selector en Subir Hit (B44): el
  fondo de pulsado y el anillo quedan pegados al texto (revisar en F5). Option Row a 56 (la tarjeta dibuja 64, P9).
- F1.6a: P7 icono del List Item Destructive en `content/primary` (como la ficha; Ajustes pinta en rojo el de
  «Eliminar cuenta»). Iconos de Ajustes: `edit`, `language`, `history` dibujados a ~20 dp y el resto a 24; se usa 24.
  Avatar clicable con ripple aunque el Figma no dibuja pulsado; estados de la foto (cargando, error, sin foto) sin
  dibujo (P2).
- F1.6b (sin dibujo, provisional): barra de la Ficha con todo a 0 % (sin pista, queda un hueco) y perfil sin Hits
  (Q6); leyenda con la tercera columna vacía y la Ficha sin la mitad «Ranking global» (B3/B4); sombra de «Ver todos»
  del Hero; carga (nada) y error (hueco del DS) de la foto del visor; gesto del visor: cierra al bajar > 25 % del alto
  o a > 1000 dp/s, el fondo llega a 0 a mitad del alto, sin velo, fundidos de 200/150 ms.
- F2.3 (sin dibujo; Login/Flujo 10 y Ranking/Flujo 13 no exportados): sesión caducada = vuelta a Acceso con un Toast
  Info (franja de marca, icono `info`, sin acción, 4 s) «Tu sesión ha expirado. Vuelve a iniciar sesión.» (texto de la
  3.x, `err_session_expired`). Sale sobre la Acceso de la 3.x, encima de sus botones, mientras dura.
- F2.3 (sin dibujo): un 401 que llega a una pantalla (la sesión no se pudo renovar) se pinta con el texto genérico
  («Error inesperado» / «Ha ocurrido un problema…»), no con «Sesión caducada» (ver Hallazgos).
- F2.3 (sin dibujo): Alert de error de un `UiError` (`HbErrorAlert`): tipo Error con el título y el texto del error; sin
  conexión, «Sin conexión» + «No hay conexión. Comprueba tu internet e inténtalo de nuevo.».
- F2.2 (sin dibujo): Actualización obligatoria con el DS (B6): Empty State de sistema con emblema neutro e icono `info`
  (no hay icono de «actualizar» en el set del Figma), textos de la 3.x («Actualiza HitBosss», «Necesitas la última
  versión para seguir compitiendo.», «Actualizar»; la 3.x decía «HitBoss», corregido), botón a Play (`market://`; sin
  tienda, la web de Play).
- F2.2 (sin dibujo): transición del splash al destino = fundido de 220 ms de la pantalla nueva sobre el splash (propuesta
  de login.md, Pregunta 22); la barra de pestañas y el FAB entran al acabar (la barra sube 300 ms y el FAB con ella).
  Los iconos de la barra de estado siguen claros hasta que el splash se desmonta: el último ~100 ms del fundido quedan
  blancos sobre la pantalla clara que entra (alternativa: soltarlos a mitad del fundido).
- F2.2 (sin dibujo): si el API no contesta, el splash espera como mucho 4 s (`/config`) + 6 s (`/login`) en su último
  fotograma, sin aviso ni spinner (login.md: «sin bucle ni spinner»).
- F2.2: el lema crece con la letra del sistema como mucho ×1,3 (a más se cortaría por los lados).
- F2.2: versión del splash = `versionName` tal cual («Versión 4.0.0»; Pregunta 22 «¿4.0 o 4.0.0?»).
- F2.2 (sin dibujo): splash en ventanas ≥ 600 dp (B32): columna de 480 con los lados del mismo negro; franjas y líneas
  en el marco del Figma escalado para cubrir la columna (la cuña queda abajo a la derecha de la columna). Móvil en
  horizontal: igual, la cuña casi no se ve.
- F2.2: lema con letra muy grande: una sola línea que se sale por los lados (no se parte).
- F2.1 (sin dibujo): transición entre pestañas (barrido de 280 ms de la 3.x, Q6) y la barra que baja/sube con las pantallas a pantalla completa (300 ms). FAB sin animación al cambiar de pestaña.
- F1.9: **fallo del Figma**: en `ranking/Ranking Card/País` y en `ranking/FLAGS` la bandera rotulada «BH» es la de
  Bahamas y la rotulada «BS» la de Bahréin (cambiadas en la app; que diseño lo corrija en la librería).
- F1.9 (provisional, sin dibujo o por confirmar): Q2 tu fila (Mine negra de la ficha frente a rosa de los flujos) y tu
  fila en el podio (número suelto + anillo de marca); P5 anillo gris del resto de puestos (ficha) frente al rojo de las
  pantallas; ripple de M3 en la fila y en «Ver» (no dibujados); tocar la tarjeta «Tu posición» (Q31: solo si la
  pantalla lo pide); la ficha de la Ranking Card dice «Mostrar foco» pero no lo dibuja (anillo por fuera, como List
  Item); medalla con borde opaco (vector) frente al 70 % de foundations; países sin bandera en FLAGS (≈50 del ISO).
- F1.8b (provisional, sin dibujo o por confirmar): brillo del Skeleton de 1,2 s (la ficha no da duración; propuesta de
  la spec), banda que entra y sale entera (de −120 al ancho) y recorre todo el alto del componente, iluminando solo lo
  pintado (bloques y fondo, no los huecos); relleno de la Progress Bar que sigue al valor en 200 ms lineales (propuesta
  de la spec); lupa de «Sin resultados» centrada en el fantasma también sobre Fotos y Tarjetas (sobre Tarjetas cae entre
  las dos); el fantasma no crece con la letra (es un dibujo); el Empty State no se desplaza solo (lo hace la pantalla);
  Error y Sin conexión exigen acción (`require` solo en debug; en release se pinta sin botón); Spinner Inverse sobre `bg/brand`
  (la ficha lo pinta blanco sobre blanco, Q25).
- F1.8a (provisional, sin dibujo o por confirmar): Toast de alto mínimo 48 como la hoja de variantes y las pantallas
  (la ficha lo dibuja a 56, Q11), dos líneas caben en 48 (4 arriba y abajo, como Ajustes/Flujo 13); sin acción el texto
  acaba a 20; Info sin icono propio = `info` relleno; el mensaje no tiene límite de líneas (crece); a 10 de lo que tenga
  debajo (medido sobre la barra de pestañas) y 16 a los lados, como mucho 448 de ancho (B32). Duración 4 s / 8 s (B31) o
  el tiempo de lectura de Accesibilidad si es mayor. Dialog: entra con fundido del velo y fundido + escala 0,9 → 1 de la
  tarjeta en 220 ms (`HbMotion.durationFastMs`; el Figma no da animación), sale sin animación; como mucho 360 de ancho
  (propuesta 326–360); centrado en el área segura con 32 de margen, el texto se desplaza si no cabe; si una etiqueta no
  cabe en su mitad (letra al 200 % ya con el ejemplo de la ficha), los botones se apilan a todo el ancho con la acción
  arriba y 12 entre ellos (sin dibujo); Destructive no se cierra tocando fuera (Q18); un solo botón a todo el ancho
  (`dismissText = null`, Q16, sin dibujo). Alert: siempre `liveRegion` educado; icono decorativo (el tipo tiene que
  decirlo el texto).
- F1.7 (provisional, sin dibujo o por confirmar): barra sin sombra en la barra ni en la píldora (el PDF pinta una
  sombra suave en la píldora y un halo en las inactivas, Q4); etiqueta inactiva Label/S/SemiBold (medida por tinta,
  Q5); animación de M3 (100 ms) al cambiar de pestaña. Header: acciones a 44 entre centros, las zonas de 48 se solapan
  4 dp (Q9); colapso Large → Compact sin umbral ni animación (Q7, lo decide cada pantalla); chevron de la Compact a 4
  del título (medido ≈ 4,7; la spec dice «~6»); bloque sección + ejercicio de la Compact pulsable entero (≥ 48 de
  alto, líneas base 19/44 sin mover) con ripple y anillo de foco de radio 4, TalkBack «ver todos los ejercicios»;
  un badge «99+» en la acción de la derecha sobresale ~4 dp de la pantalla (la píldora crece hacia fuera, P16 de F1.4;
  ninguna pantalla de la 4.0 lleva campana). Hoja: oscuro `bg/surface` #1C1C1C (Q27); el asa se anuncia «Asa».
- Iconos: el Figma mezcla tamaño óptico 48 (31 iconos de contorno: search, add, chevrons, flechas, close, check…) y 24
  (rellenos y el resto); foundations §4.1 dice 24. Se sigue lo dibujado (F1.2). ¿Es intencionado?
- Música del vídeo de compartir (B51, X8).
- Apple en Android (B12) y código de 5 dígitos (B13): decisión de producto.
- Formato de HitPoints: hoy 1 decimal fijo (`formatHitPoints`); `ranking.md` Q32 y `profile.md` Q16 (sin ceros, hasta 2; la calculadora pinta «101,65»). Cambiarlo es tocar solo `formatHitPoints`.
- F4.2a — estados sin dibujo (B6): spinner de página siguiente; Toast con «Reintentar» al fallar una página y paginación parada hasta que se toca (`ranking.md` Q28, «no dibujado»); «Ver» con búsqueda activa quita la búsqueda; «Ver» con tu fila sin cargar abre la ventana en `pageOffsetOf`; FAB visible en carga, error y sin conexión (Q20, el Figma lo oculta).
- F4.2b — Q24 (decidido): «{n} competidores» del hero, de la barra compacta y de «Todos los ejercicios» = competidores **sin filtros** (`/summary` de los dos deportes al entrar y en cada recarga; una página sin filtros ni búsqueda trae la misma cifra y la actualiza). Como el Figma, que mantiene 1.412 con filtros y en Sin resultados; además ahorra 2 peticiones por cambio de filtro (H19).
- F4.2b — rangos de nivel en lbs y en HitPoints (B18, no dibujados): misma forma que en kg con «lbs» o «HP» («Desde 373 lbs», «76–95 HP»); en lbs, los de `LevelTable.ranges` (máximos = floor(kg × 2,20462)).
- F4.2b — no dibujado (propuestas de ranking.md): barra compacta con fundido de 150 ms; la barra de estado pasa a iconos claros cuando el hero llega bajo ella; colapso tipo `exitUntilCollapsed` sin «snap» (puede quedar a medias); un ranking nuevo (ejercicio o filtros) vuelve la lista arriba y abre la cabecera; «Ver» la cierra y deja tu fila justo bajo la zona fija (bajo la franja, con género). Niveles libres entre dos niveles cargados y por debajo de la última página: el mismo bloque discontinuo que RNK-01.4 (solo dibujado arriba).
- F4.3a — Q26: chip con varias opciones de Nivel/Edad = la primera en el orden de la hoja + «+N» («Avanzado +1»). «Kilos en la barra» (nota de Ordenar por) es el literal del Figma también en imperial: confirmar. Con la lista vacía, los rangos de la hoja de Nivel salen en kg aunque el usuario sea imperial (la unidad sale de las filas o de `me`).
- F4.3b — no dibujados: Nacional sin país deshabilitado con la nota «Añade tu país en tu perfil»; búsqueda sin coincidencias = «Sin resultados» sin la tarjeta «Tu posición» (Q30; RNK-05.5 dice que `me` ignora `q`); lupa desde la cabecera grande la cierra y abre el campo (Q30); chip «Actual» con pin (`ranking.md` Q28, «no dibujado»); mientras se lee la ubicación, la lista en skeleton (F4.fix-3). `HbOptionRow(enabled = false)` y `HbChip(leadingContent)` no tienen captura en su test de componente.
- F4.4 — textos genéricos sin dibujo: Hit pendiente propio, error del vídeo (bloque compacto con «Reintentar») y «No encontrado» (`err_title_not_found`/`err_not_found`, Dialog y atrás). Sin autoplay (play como en el Figma). **Q28 de `profile.md` (comentario de la denuncia) — José (2026-11-23): sí**, al elegir «Otro motivo» aparece una caja de texto opcional para el comentario (Hit y perfil); el repositorio ya acepta `comment`. Se hace en el cierre de F4 (F4.fix-1) en `ReportReasonSheet`, que reutiliza F6.3.
- F4.fix-1 (Q28) — campo «Comentario (opcional)» de una línea (la ficha 2.01 no tiene multilínea) bajo «Otro motivo», con «n/1000». F4.fix-3 — «Actual» leyendo la ubicación: la lista en skeleton (RNK-01.2) hasta 10 s.
- F5.2c (provisional, a confirmar por José): tope de 5 reintentos con red (≈ 8 min con el backoff) antes de «No se pudo subir tu Hit»; sin red no cuenta. «Hit publicado» en el canal silencioso; 0 % en vez de barra indeterminada antes del PUT; nombres de canal «Subida de Hits» / «Avisos de la subida de Hits» (no están en el Figma).
- F5.3 (provisional): libras con redondeo a 5 lb y barra de 45 lb (P13/B39); ayuda en libras con ejemplo 2 × (45 + 35 + 25 + 10) + 45 = 275; «Guardar como registro» siempre activo (P15, lo decide F5.8); cabecera con × hecha en la pantalla (`HbHeader` no tiene esa variante); la tarjeta mide 190 sin tag (A1) y crece a 220 al llegar el tag; con Discos vacíos (también con foco) no hay nivel ni tag; C5 del Figma (190 frente a 172,5) no cambia de nivel con los umbrales reales (P6).
- F5.4 (provisional, sin decisión de José): P19 cámara en vivo detrás de la guía con velo `bg/overlay`; cambio de cámara también durante la grabación (el Figma solo dibuja el icono grabando); P16 atrás o salir de la app grabando = terminar y revisar (ningún Hit se pierde); corte a 2:30 sin haber pasado al levantamiento → Draft sin segmentos (pin en medio); Toast Info «La grabación ha llegado al máximo de 2:30.» (B41, sin dibujo); textos de las tarjetas de la guía en Body/S 13/16 (ningún token encaja con ≈14/16) y radio 20 como constante propia.
- F5.5 (a confirmar por José): «Inicio» se muestra en segundos de la grabación y la previsualización («0:00 / 0:34») en segundos del recorte (dos escalas); B42 con un mínimo de pesaje de 0,1 s (vídeo de ~1 s → segmentos 0/0/0); atrás en la revisión guarda como Draft sin diálogo (P16); compartir y denunciar atenuados y sin acción; recorte aplicado a la previsualización 250 ms después del último cambio; asas del recorte con zona táctil de 32 dp (a 48 se pisarían con el marcador) y acciones de TalkBack «1 s antes/después»; hueco tira–botón 48 en vez de 50.
- F5.6 (provisional): Toast de pausa sin «Ver» (un Hit en pausa no está en Hits pendientes); error y cancelada con los textos de la notificación unidos y «Ver»; avisos y modal solo con el usuario en la app, modal aplazado mientras graba; modal sin × (A20.2: manda Flujo 09), atrás cierra sin navegar; tarjeta 340×666 (Flujo 09) frente a ≈340×605 (Storyboard); sin «Compartir» el cuerpo queda ~50 dp más bajo y crece el hueco de la foto; valores a 22 sp (no Title/L 24: «AVANZADO» se cortaba); háptica CLOCK_TICK por cifra, LONG_PRESS en el impacto y CONFIRM al sellar (P28); nivel = `levelWeight` o, si no hay, `levelHitPoints` (P4); marca personal solo con `improvement > 0` (P26); «desde #» solo si el puesto anterior es peor; sello girando −8° → 0° según la tabla de movimiento (el dibujo del Storyboard lo gira al revés: cambiar el signo en `HitPublishedMotion` si manda el dibujo); foco automático a «Ver mi Hit en el ranking» solo con TalkBack (Switch Access y teclado no lo reciben).
- F5.7 (provisional): motivo de la fila en una tercera línea Body/S `content/error` (sin dibujo, B6); fondo de la lista `bg/subtle` solo en claro (oscuro: `bg/canvas`); fila «Hits pendientes» de la Ajustes 3.x sin badge (el badge es de SET-00.1); Empty State: las filas fantasma difieren entre claro y oscuro (viene del DS: revisar la ficha).
- F5.8 (provisional): P15 «Guardar como registro» siempre activo; P30 etiquetas nuevo/igual/primero; P32 «Ver en mi progreso» a la métrica 3.x hasta F7; error al guardar como Alert sin dibujo.
- F6.2a (provisional): Q7 la cabecera se desplaza con el contenido (no hay Header Compact dibujado; profile.md proponía «Compact fijo»), al salir la barra de estado toma `bg/canvas`; Q6 sin marcas → ficha a 0, estrella «—», tabla con guiones; Q8/Q9 dato que falta → «—» sin unidad, altura imperial 5'11", sin país sin bandera; RK de disciplina que falla → «—». Textura de la cabecera lisa y glifos de redes provisionales (GA-ASSETS).
- F6.2b (provisional): Q12 sin «Objetivo» en la leyenda de Progreso (el gris es la escala: mayor marca × 1,1 a la decena), pendiente de José (H9); Progreso sin marcas reutiliza el vacío de Hits; sección vacía dentro de un chip «· 0 Hits» con su descripción; tras fallar una página de Superados el pie queda vacío (56 dp) sin aviso ni forma visible de reintentar; tarjetas planas con borde frente a sombra suave.
- F6.4 (provisional, B5/Q4, sin dibujo): menú ⋯ de tu Hit = Bottom Sheet «Opciones del Hit» con tres List Item sin chevron (Ocultar/Mostrar Hit, Editar inicio, Eliminar Hit Destructive) y su nota; en Ver Hit el ⋯ (`more_vert`) va tras «Ver perfil»; en la miniatura del perfil se abre manteniendo pulsado (gesto de la 3.x, sin icono visible: poco descubrible). Eliminar = Dialog Destructive «¿Eliminar este Hit?». Avisos con Toast («Hit oculto…», «Hit visible de nuevo.», «Hit eliminado.», «Inicio guardado.», «Este Hit ya no existe.»). Editar inicio = Revisar Hit con título «Editar inicio» y botón «Guardar inicio»; las asas del recorte se ven en los extremos pero no se mueven (el vídeo publicado no cambia); Spinner en la previsualización mientras baja el vídeo. Hits antiguos sin segmentos: el «Inicio» empieza en medio. El vídeo de Ver Hit no se pausa al abrir el menú.
- F6.3 (provisional): «Este perfil ya no existe» / «Puede que haya cambiado su nombre de usuario o borrado su cuenta.» (Q30, sin dibujo, Empty State Fantasma con volver); tu propia ficha apilada (desde tu Hit, tu fila o un enlace) lleva flecha atrás y «Perfil» a 8 dp (F6.fix-1; sin dibujo); Toast «Enlace copiado» (≤ Android 12) queda bajo la hoja modal: bastan el botón «Enlace copiado» y la háptica.
- F6.5 (provisional): avisos de la hoja abajo dentro de la hoja (B31; el Figma los pinta arriba) y tapan «Copiar enlace» 4 s; error al preparar el cromo para enviar → «Algo salió mal» (sin dibujo); carpeta `Pictures/HitBosss/`; la marca en lbs se encoge si no cabe (sin dibujo, Q9).
- F6.6 (provisional): hoja «Preparando el vídeo» sin dibujo (B6/Q38, HbModalSheet + barra + Cancelar, sin «Cerrar»); fondo de podio con foco y destellos rojos dibujados en Canvas hasta el asset (GA-DESIGN); badges de las tiendas = PNG viejos blancos en inglés (faltan los oficiales «Disponible en»); sin música (X8); sin total en `/summary` el puesto sale sin «de N» ni cuenta atrás; filas sin dato no se pintan (las de debajo suben, los tiempos no cambian); al compartir desde el modal, el modal se queda abierto.
- F7.2 (provisional): **regresión temporal aceptada**: Objetivos, Estadísticas (detalle de peso/grasa/músculo) y Evolución visual del Físico solo con título hasta F7.3/F7.4a/F7.5 (no pueden salir de F7); Fuerza 3.x forzada en claro bajo la cabecera 4.0 hasta F7.6; vacío «Empieza a registrar» con botón «Añadir medidas» (A20.3, no dibujado; solo sin composición ni perfil); límites H6 → «Guardar» desactivado sin texto (B45); IMC ≥ 25 sin Alert (Pregunta 10, sin copy; no se reutilizan los textos 3.x de sobrepeso/obesidad); aviso de error de Composición «No se ha podido guardar la composición corporal» (no dibujado).

## Inglés por revisar (GA-COPY)

_(Cada tarea añade aquí sus claves nuevas: `clave` — es — en.)_

F1.7:
- `ds_tab_ranking` — Ranking — Ranking · `ds_tab_progress` — Progreso — Progress · `ds_tab_profile` — Perfil — Profile
- `ds_header_back` — Volver — Back (TalkBack de la flecha del Header Nav)
- `ds_sheet_handle` — Asa — Drag handle (TalkBack del asa de las hojas)
- `ds_header_title_action` — ver todos los ejercicios — see all exercises (acción de TalkBack del bloque de la Compact)

F1.4: `ds_badge_overflow` — %1$d+ — %1$d+ (igual en los dos).

F3.6:
whatsnew_progress_title «Discover “Progress”» · whatsnew_progress_message «Track how you improve in each exercise, week by week.» (el botón es common_accept «Accept»).

F3.4c:
auth_profile_complete_title «Profile complete!» · auth_profile_complete_message «You're ready to compete. Upload your first Hit and get into the ranking.» (el botón es common_accept «Accept») · auth_profile_photo_upload_failed «We couldn't upload your photo. You can add it later from your profile.» (y el español «No hemos podido subir tu foto. Puedes ponerla luego desde tu perfil.», texto nuevo sin Figma).
El Toast de la foto lleva el título «Error inesperado» también cuando es por falta de conexión (revisión): revisar el título.

F3.4b:
auth_profile_photo_overline «Your face» · auth_profile_photo_title «Put a face to your name» · auth_profile_photo_subtitle «Optional. You can do it later.» · auth_profile_photo_camera «Take a photo» · auth_profile_photo_gallery «Choose from gallery» · auth_profile_photo_skip «Not now» · auth_profile_photo_failed «We couldn't use that photo. Try another one.» (y el español «No hemos podido usar esa foto. Prueba con otra.», sin Figma) · auth_profile_photo_camera_denied «To take a photo, allow access to the camera.» (y el español «Para hacer una foto, permite el acceso a la cámara.», sin Figma) · auth_profile_photo_no_camera «No camera available.» (y «No hay cámara disponible.», sin Figma) · auth_profile_photo_no_gallery «No photo gallery available.» (y «No hay galería disponible.», sin Figma) · auth_profile_country_overline «Your flag» · auth_profile_country_title «Who do you represent?» · auth_profile_country_subtitle «Preselected based on your region.» · auth_profile_country_search «Search country» · auth_profile_country_no_results_title «No results» (y «Sin resultados», sin Figma) · auth_profile_country_no_results_message «No country matches “%1$s”.» (y «No hay ningún país que coincida con «%1$s».», sin Figma) · auth_profile_gender_overline «Your category» · auth_profile_gender_title «What is your gender?» · auth_profile_gender_subtitle «So you can filter the ranking.» · auth_profile_birth_overline «Your age» · auth_profile_birth_title «When were you born?» · auth_profile_birth_subtitle «To calculate your age.» · auth_profile_birth_day «Day» · auth_profile_birth_month «Month» · auth_profile_birth_year «Year» · auth_profile_body_overline «Your body» · auth_profile_height_title «How tall are you?» · auth_profile_height_subtitle «To calculate your HitPoints and metrics.» · auth_profile_weight_title «How much do you weigh?» · auth_profile_weight_subtitle «We need it for your HitPoints.» · auth_profile_unit_ft_spoken «feet and inches» (y «pies y pulgadas», TalkBack, sin Figma) · auth_profile_unit_cm_spoken «centimeters» (y «centímetros», TalkBack, sin Figma) · plurals auth_profile_card_years «year» / «years» (y «año» / «años»).
Sin traducir (translatable="false"): auth_profile_unit_ft «FT», auth_profile_unit_cm «CM», auth_profile_unit_lb «LB», auth_profile_unit_kg «KG», auth_profile_card_meters «m».
Borrados (3.x, ya sin uso), es y en: onboarding_title, onboarding_step, onboarding_gender, onboarding_country, onboarding_height, onboarding_weight, onboarding_birth, system_metric, system_imperial y el string-array months. onboarding_search_country y onboarding_username_taken se quedan (Editar perfil y apiErrorCopy).

F3.4a:
auth_profile_title «Competitor profile» · auth_profile_card_competition «Competition» · auth_profile_card_name_placeholder «Your name» · auth_profile_card_weight «Weight» · auth_profile_card_height «Height» · auth_profile_card_age «Age» · auth_profile_username_overline «Who you are» · auth_profile_username_title «How do you want to be known?» · auth_profile_username_subtitle «This is how you'll appear in the ranking.» · auth_profile_username_placeholder «your_username» · auth_profile_username_hint «Letters, numbers and underscores» (no menciona el «.» que D14 admite: literal del Figma, ver Para diseño) · auth_profile_username_taken «That username already exists» · auth_profile_username_available «Username available» · auth_profile_username_check_failed «We couldn't check the username. Try again.» (y el español «No hemos podido comprobar el nombre. Inténtalo de nuevo.», texto nuevo sin Figma) · auth_profile_welcome_overline «Welcome to HitBosss» · auth_profile_welcome_title_lead «Here, your strength» · auth_profile_welcome_title_accent «speaks for you.» (titular partido en dos líneas, la segunda en rojo) · auth_profile_welcome_action «Complete my profile».
Sin traducir (translatable="false"): auth_profile_card_empty «—», auth_profile_card_no_name_initials «?», auth_profile_username_counter «%1$d/%2$d».
Borrados (3.x, ya sin uso): onboarding_username_q, onboarding_username_ph, onboarding_username_invalid (es y en). onboarding_username_taken se queda (lo usa apiErrorCopy).

F3.3:
auth_sign_up_password_placeholder «Create a password» · auth_confirm_password «Confirm password» (movida de strings.xml; antes «Confirma tu contraseña» / «Confirm your password», ahora el literal del Figma «Confirmar contraseña») · auth_sign_up_confirm_placeholder «Repeat the password» · auth_sign_up_email_rejected «We couldn't use this email. Try another one.» · auth_sign_up_google «Sign up with Google» · auth_sign_up_have_account «Already have an account?» · auth_password_rules_hint «At least 8 characters, with an uppercase letter, a number and a special character» · auth_password_rules_error «The password doesn't meet the requirements.» · auth_password_rules_title «It must contain:» · auth_password_rule_length «At least 8 characters» · auth_password_rule_case «Uppercase and lowercase letters» · auth_password_rule_number «At least one number» · auth_password_rule_special «At least one special character» · auth_password_rule_met «Met» (y el español «Cumplido», texto nuevo sin Figma, para TalkBack) · auth_password_rule_unmet «Missing» (y el español «Pendiente», texto nuevo sin Figma, para TalkBack) · auth_accept_privacy «I accept the Privacy Policy» (enlace en «Privacy Policy») · auth_accept_terms «I accept the Terms and Conditions of Use» (enlace en «Terms and Conditions of Use») · auth_terms_sheet_message «To continue, accept our Privacy Policy and our Terms and Conditions of Use.»
Movidas a strings_auth.xml sin cambiar: auth_create_account, auth_email, auth_password, auth_passwords_no_match.

F3.5:
auth_recover_title «Recover password» · auth_recover_email_title «Confirm your email» · auth_recover_email_message «Enter your email and we'll send you a link to change your password.» · auth_recover_submit «Reset password» · auth_recover_sent_title «Check your email» · auth_recover_sent_message «If there's an account for %1$s, we've sent you a link to change your password.» · auth_new_password_title «Create a new password» · auth_new_password_message «For your security, make sure it's different from your previous ones.» · auth_new_password_account «Account: %1$s» (y el español «Cuenta: %1$s», texto nuevo sin Figma) · auth_new_password «New password» · auth_new_password_placeholder «Enter your new password» · auth_new_password_confirm «Confirm new password» · auth_new_password_confirm_placeholder «Repeat your new password» · auth_password_changed_other_account_message «Done! The password for %1$s has been changed. The session open on this phone stays as it is.» (y el español «¡Listo! Ya has cambiado la contraseña de %1$s. La sesión abierta en este móvil no cambia.», texto nuevo sin Figma) · auth_link_expired_title «Link expired» · auth_link_expired_message «The link to change your password has expired or has already been used. Request a new one.» · auth_link_expired_action «Request a new link» · auth_password_changed_title «Password changed» · auth_password_changed_message «All set! You've changed your password. Sign in and keep competing.» · ds_password_show «Show password» (es «Mostrar contraseña») · ds_password_hide «Hide password» (es «Ocultar contraseña»).

F3.2:
- auth_email_placeholder — tucorreo@email.com — youremail@email.com
- auth_sign_in_password_placeholder — Tu contraseña — Your password
- auth_sign_in_loading — Entrando… — Signing in…
- auth_sign_in_no_account — ¿No tienes cuenta? — Don't have an account?
- auth_sign_in_error_credentials — El correo o la contraseña no son correctos. — The email or password is incorrect.
- (movido sin cambiar) auth_forgot_password — ¿Has olvidado tu contraseña? — Have you forgotten your password? (inglés de la 3.x; propuesta: «Forgot your password?»)

F3.1:
- auth_access_legal: «By continuing you agree to the terms of use and the privacy policy.» (enlaces en «terms of use» y «privacy policy»)
- auth_access_offline_message: «We need an internet connection to load the ranking the first time. Check your connection.»

F2.4: ninguna clave nueva.

F2.3:
- `err_offline_toast` — Sin conexión. Revisa tu red e inténtalo de nuevo — No connection. Check your network and try again

F2.2:
- `launch_slogan_prove` — Demuestra — Prove · `launch_slogan_compete` — Compite — Compete · `launch_slogan_improve` —
  Mejora — Improve
- `launch_version` — Versión %1$s — Version %1$s
- `launch_update_title` — Actualiza HitBosss — Update HitBosss
- `launch_update_message` — Necesitas la última versión para seguir compitiendo. — You need the latest version to keep
  competing.
- `launch_update_action` — Actualizar — Update

F2.1: ninguna clave nueva. Se borraron `tab_ranking`, `tab_profile`, `tab_metrics` (es/en) y los PNG `im_tab_*` (solo los usaba el `MainScreen` de la 3.x).

F1.9:
- `ds_level_elite` — Élite — Elite · `ds_level_advanced` — Avanzado — Advanced · `ds_level_intermediate` — Intermedio —
  Intermediate · `ds_level_noob` — Novato — Noob · `ds_level_beginner` — Principiante — Beginner (los de la 3.x)
- `ds_level_*_short` — ELT/AVZ/INT/NOV/PRI (Figma) — ELT/ADV/INT/NOV/BEG (los badges de la 3.x)
- `ds_your_position_title` — Tu posición · #%1$d — Your position · #%1$d
- `ds_your_position_see` — Ver — View
- `ds_ranking_position_spoken` — Puesto %1$d — Rank %1$d (TalkBack, inicio de la lectura de la fila)
- `ds_ranking_mine_spoken` — tú — you (TalkBack, tras el puesto en tu fila)
- `ds_your_position_spoken` — Tu posición: puesto %1$d — Your position: rank %1$d (TalkBack)
- `ds_your_position_see_spoken` — Ver tu puesto en la lista — Show your rank in the list (TalkBack de «Ver»)
- Sin traducir: `ds_separator_dot` «·», `ds_ranking_values` «%1$s · %2$s».

F1.8b:
- `ds_empty_offline_title` — Sin conexión — No connection
- `ds_empty_offline_message` — Revisa tu conexión a internet. Te mostraremos los datos en cuanto vuelvas. — Check your internet connection. We'll show your data as soon as you're back online.
- `ds_empty_error_title` — Algo ha fallado — Something went wrong
- `ds_empty_retry` — Reintentar — Try again

F1.6b:
- `ds_stats_total_weight` — Peso total acumulado — Total weight lifted
- `ds_stats_total_hitpoints` — HitPoints totales acumulados — Total HitPoints
- plural `ds_stats_exercises` — En %d ejercicio(s) — Across %d exercise(s)
- `ds_stats_star_exercise` — Ejercicio estrella — Top exercise
- `ds_percent` — %d % (espacio de no separación) — %d%
- `ds_unit_kg_spoken` — kilos — kilograms · `ds_unit_lbs_spoken` — libras — pounds · `ds_unit_hp_spoken` — HitPoints — HitPoints
- `ds_hero_see_all` — Ver todos — See all
- `ds_page_position` — %1$d de %2$d — %1$d of %2$d
- `ds_photo_viewer_view_profile` — Ver perfil — View profile
- `ds_photo_viewer_photo_of` — Foto de %1$s — Photo of %1$s
- Sin traducir: `ds_discipline_powerhit` «PowerHIT», `ds_discipline_crosshit` «CrossHIT».

F1.6a: `ds_avatar_view_photo` — Ver foto de %1$s — View photo of %1$s

F1.5:
- `ds_search_clear` — Borrar — Clear
- `ds_exercise_selector_action` — elegir el ejercicio — choose the exercise (acción de TalkBack)

F1.3:
- `ds_loading` — Cargando — Loading
- `ds_fab_upload_hit` — Subir Hit — Upload Hit
- `ds_record_start` — Empezar grabación — Start recording
- `ds_record_to_lift` — Pasar al levantamiento — Start the lift
- `ds_record_stop` — Terminar grabación — Stop recording
- `ds_social_continue_google` — Continuar con Google — Continue with Google

F0.2 (inglés literal del contrato v2 §1):
- `err_title_load_invalid` — Revisa el peso — Check the weight
- `err_load_invalid` — El peso de la barra o de los discos no es válido para este ejercicio. — The bar or plate weight isn't valid for this exercise.
- `err_title_near_no_location` — Guarda tu ubicación — Save your location
- `err_near_no_location` — Para ver quién levanta cerca de ti, guarda tu ubicación. — To see who lifts near you, save your location.
- `err_title_bodyweight_required` — Añade tu peso — Add your weight
- `err_bodyweight_required` — Necesitamos tu peso corporal para calcular los HitPoints de tu HIT. — We need your body weight to work out your HIT's HitPoints.
- `err_title_username_invalid` — Nombre no válido — Invalid username
- `err_username_invalid` — Usa de 3 a 16 letras o números. Puedes poner . o _ en medio, sin repetirlos. — Use 3 to 16 letters or numbers. You can put . or _ in the middle, not twice in a row.
- «kg»/«lbs» son constantes en `core/format` (como en la 3.x); `ds-forms.md:508` escribe «kg/lb» y el API «lbs».
- F4.2a — `strings_ranking.xml`: `ranking_title`, `ranking_search_action`, `ranking_competitors` (plural), `ranking_total_overline` («Total»), `ranking_filter_order/gender/level/age/place`, `ranking_empty_title`, `ranking_empty_message`, `ranking_offline_message`, `ranking_error_message`.
- F4.2b — `strings_ranking.xml`: `ranking_dot_join` («%1$s · %2$s»), `ranking_official_lifts` (plural: «3 exercises»), `ranking_exercises_title` («All exercises»), `ranking_exercises_total` («%1$s · Total»), `ranking_level_from` («From %1$s %2$s»), `ranking_level_between`, `ranking_level_up_to` («Up to %1$s %2$s»).
- F4.3a — `strings_ranking.xml` (22): `ranking_filter_more`, `ranking_order_title`, `ranking_order_lift_note`, `ranking_order_hitpoints_note`, `ranking_gender_all(_note)`, `ranking_level_title`, `ranking_level_all(_note)`, `ranking_age_title`, `ranking_age_all(_note)`, `ranking_age_subjunior/junior/open/masters(_note)`, `ranking_no_results_title`, `ranking_no_results_message`.
- F4.3b — `ranking_place_title/world/national/national_no_country/near/near_note`, `ranking_search_placeholder`, `ranking_search_close`, `ranking_search_no_results_message` (los dos últimos textos y el de sin país son propios, sin fuente).
- F4.4 — `strings_hit.xml`: `hit_detail_hits_uploaded` (plural), `hit_detail_view_profile`, `hit_detail_action_weight/report`, `hit_detail_lifted`, `hit_detail_play/pause`, `hit_check_weight_title/plates/bar/total/note`; `strings_report.xml`: `report_hit_title`, `report_intro`, `report_reason_{inappropriate,spam,offensive,other}[_note]`, `report_send`, `report_sent`.
- F4.5 — `ranking_photo_rank` («#%1$d in %2$s»).
- F4.fix-1 — `report_comment_label` («Comment (optional)»), `report_comment_placeholder` («Write a comment…»).
- F5.2c — `strings_upload.xml`: `upload_notif_uploading` «Uploading your Hit · %s», `upload_notif_waiting_network`, `upload_notif_published_position` «Hit published · Rank #%s», `upload_notif_published`, `upload_notif_cancelled_title/text`, `upload_notif_failed_title/text`, `upload_notif_view_hit`, `upload_notif_view`, `upload_notif_channel_progress`, `upload_notif_channel_alerts`.
- F5.3 — `strings_upload.xml`: `upload_title`, `upload_how_to_record`, `upload_total_weight`, `upload_weight_breakdown`, `upload_plates`, `upload_bar`, `upload_plates_required`, `upload_tag_beats/equals/below/first/level_up/level_down`, `upload_pending_prefix` (plural), `upload_pending_link`, `upload_record_hit`, `upload_save_as_record`, `upload_record_help`, `upload_exercise_sheet_title`, `upload_help_*`, `upload_bodyweight_add`. «récord» = «best», «registro» = «record».
- F5.4 — `strings_upload.xml`: `upload_record_guide_title/note`, `upload_record_step`, `upload_record_step_plates_title/text`, `upload_record_step_lift_title/text`, `upload_record_hud_plates/lift`, `upload_record_switch_camera`, `upload_record_limit_reached`, `upload_camera_permission_title/text/grant/not_now`.
- F5.5 — `strings_upload.xml`: `upload_review_title` «Review Hit», `upload_review_start` «Start», `upload_review_minus_second` «−1s», `upload_review_plus_second` «+1s», `upload_review_publish` «Publish Hit», `upload_review_trim_start/end` «Trim start/end», `upload_review_trim_earlier/later` «1 s earlier/later».
- F5.6 — `strings_upload.xml`: `upload_toast_paused/failed/cancelled`, `upload_published_record` «New personal best», `upload_published_position` «Rank», `upload_published_previous` «from #%1$s», `upload_published_level`, `upload_published_view_ranking` «See my Hit in the ranking», `upload_published_a11y_*` (record, hit kg/lbs, improvement kg/lbs, position).
- F5.7 — `strings_upload.xml`: `upload_pending_title`, `upload_pending_count` (one/other), `upload_pending_context`, `upload_pending_upload`, `upload_pending_delete`, `upload_pending_delete_title/message`, `upload_pending_empty_title/message`.
- F6.2a — `strings_profile.xml`: `profile_title`, `profile_action_share/edit/settings`, `profile_gender_male/female`, `profile_weight/height/age`, `profile_age_years` (plural), `profile_social_open`, `profile_tab_summary/hits/progress`, `profile_stats_title` («Stats»), `profile_best_marks_title` («Best marks»), `profile_best_marks_exercise/rank`, `profile_best_marks_row_description`, `profile_best_marks_position_spoken`, `profile_best_marks_no_mark_spoken`.
- F6.2b — `strings_profile.xml`: `profile_hits_chip_ranked/beaten`, `profile_hits_section_ranked/beaten` (plural) y `_description`, `profile_hits_tag_ranked/beaten`, `profile_hits_exercise_sumo_short`, `profile_hits_thumbnail_description`, `profile_hits_filter`, `profile_hits_filter_active` (plural), `profile_hits_filter_title`, `profile_hits_filter_count` (plural), `profile_hits_filter_apply/clear`, `profile_hits_empty_title/message`, `profile_hits_no_results_title/message`, `profile_progress_total_title/unit`, `profile_progress_legend_start/improvement`, `profile_progress_start/today`, `profile_progress_row_description`.
- F6.3 — `strings_profile.xml`: `profile_origin_ranking/hit`, `profile_hits_section_ranked/beaten_description_other`, `profile_hits_no_results_title_other`, `profile_progress_total_title_other`, `profile_progress_legend_improvement_other`, `profile_other_empty_title/message`, `profile_other_error_title/message`, `profile_not_found_title/message`, `profile_options_title`, `profile_options_share_note`, `profile_options_report`, `profile_options_report_note`, `profile_share_other_message`, `profile_share_link_label`, `profile_share_link`, `profile_share_copy/copied`, `profile_share_text`, `profile_share_chooser_title`.
- F6.5 — `strings_profile.xml`: `profile_card_stories`, `profile_card_whatsapp`, `profile_card_more`, `profile_card_save`, `profile_card_saved`, `profile_card_saved_toast`, `profile_card_save_error`, `profile_card_first_hit`, `profile_card_description`, `profile_card_share_text`.
- F6.6 — `strings_hit.xml`/`strings_upload.xml`: `hit_detail_action_share`, `hit_share_preparing_title/message`, `hit_share_chooser`, `hit_share_video_ranking`, `hit_share_video_level`, `hit_share_video_of_total`, `hit_share_video_record_beaten`, `hit_share_video_new_record`, `upload_published_share`.
- F7.2 — `strings_metrics.xml`: `metrics_title`, `metrics_segment_physical/strength`, `metrics_physical_section_state/goals/stats/visual`, `metrics_measures_title/height/weight`, `metrics_bmi`, `metrics_bmi_low_title/message`, `metrics_bmi_healthy_title/message`, `metrics_composition_title/fat/muscle`, `metrics_split_title/fat/muscle/other`, `metrics_measures_sheet_description/height/weight`, `metrics_composition_sheet_description/fat/muscle`, `metrics_sheet_save`, `metrics_empty_title/message/action`, `metrics_save_weight_error`, `metrics_save_composition_error` (este último sin texto en el Figma).
- F6.4 — `strings_hit.xml`: `hit_own_menu_title`, `hit_own_hide/_note`, `hit_own_show/_note`, `hit_own_edit_start/_note`, `hit_own_delete/_note`, `hit_own_delete_title/message/confirm`, `hit_own_hidden`, `hit_own_shown`, `hit_own_deleted`, `hit_own_not_found`, `hit_edit_start_title`, `hit_edit_start_save`, `hit_edit_start_saved` (el español también es propio: no hay Figma).
- F5.8 — `strings_upload.xml`: `upload_record_saved_title/subtitle`, `upload_record_mark_new/equal/first` (P30), `upload_record_plates`, `upload_record_bar`, `upload_record_note_title/text`, `upload_record_view_progress`, `upload_record_convert`, `upload_record_edit_title/exercise/total/date`, `upload_record_edit_note_title/text`, `upload_record_updated`.

## Contradicciones del Figma resueltas

_(Cada tarea anota aquí lo que resolvió con A20 o B*, con la referencia.)_

- F3.2 — LOG-02.2/02.3 dibujan «Iniciar sesión» activo con el formulario vacío o a medias: B45 (deshabilitado hasta que es válido).
- F3.2 — LOG-02/03/04 dibujan «Continuar con Apple»: fuera en Android (B12).
- F3.2 — LOG-03.A: con el error, el resto baja 24 (no 28 = 12 + 16 del bloque de ayuda del Text Field): el hueco entre pantallas es de la pantalla (A20.2), así que el enlace va a 12 del mensaje de error (a 16 del campo sin error). Medido igual al píxel.
- F3.2 — LOG-02 pie: el centro del texto queda a 22 del botón, 2 por encima del centro de la zona táctil de 48 del enlace «Crear cuenta»: el pie sube 2 (offset) sin perder la zona táctil.
- F3.2 — login.md decía «probable Title/L 24» para la cabecera; medido (altura de mayúscula 14,3) es Title/M, el de HbHeader Nav: sin contradicción.
- F3.2 — Toast de LOG-02.B: el Figma lo deja 30 por encima de «Iniciar sesión» (Toast 654–702, botón 732); el ancla (hbToastAnchor) va 20 por encima del botón (padding top 20 tras el ancla). Decidido así para igualar el Figma; el corte de línea «red e / inténtalo» frente a «red / e inténtalo» es el ya anotado en F2.3.
- F3.5 — LOG-08.2/08.3: «te enviaremos un código para cambiar tu contraseña»; con B13 se envía un enlace (no hay código): «te enviaremos un enlace para cambiar tu contraseña» (A20.1).
- F3.5 — LOG-08 (Pregunta 20): el botón se dibuja «Cambiar contraseña» en las tres etapas; las notas «Qué ocurre» (08.3, 08.9) y la flecha de 08.9→08.10 dicen «Restaurar contraseña». Manda la nota (A20.3): «Restaurar contraseña» en las dos pantallas.
- F3.5 — LOG-08.2 y 08.8 dibujan el botón activo con el formulario vacío: B45 (deshabilitado hasta tener el correo / las dos contraseñas).
- F3.5 — LOG-08.10: el Dialog del DS se centra en el área segura; el Figma deja la tarjeta ~10 dp más arriba (326 frente a 336). Manda la ficha en el aspecto (A20.2), como el de «Cerrar sesión».
- F3.5 — LOG-08.8/08.9: con «Cuenta: {correo}» (decisión de José, sin dibujo) los campos bajan 28 dp respecto al Figma (línea de 20 + 8).
- F4.1 — `ranking.md` RNK-06 («Cálculo de «Ver»») propone Paging 3 con clave `offset` e `initialKey`; la tarea y `01-architecture.md` §8 dicen sin Paging 3. Manda la decisión (A20.1): ventana manual `RankingWindow` (se sustituye la lista por la página de tu puesto y se cargan las anteriores al subir y las siguientes al bajar), con funciones puras.
- F3.6 — LOG-09.1: la tarjeta del diálogo está 10 pt por encima del centro (Y 326 en el marco); en Ajustes/Flujo 12 «Cerrar sesión» y en la ficha del Dialog está centrada (Y 336). Manda la ficha (A20.2): HbDialog centrado. Tamaño, radio, tipografía, colores y botón coinciden al píxel.
- F3.6 — LOG-09.1: bajo el velo se dibuja la barra con «Comunidad» (4 pestañas) y el Ranking de la 4.0. Manda P2/B1 (3 pestañas); el Ranking de debajo es el que haya (hoy el de la 3.x; F4.2a).
- F3.6 — login.md propone DataStore para «Novedades»; se usan SharedPreferences nuevas (hitbosss_whats_new/seen_version, claves nuevas como pide B16; el patrón ya existe en TermsRepository, sin dependencia nueva).
- F3.4c — LOG-06.13: el botón dice «Aceptar» y la flecha «Ver ranking»; la nota dice «invita a subir un primer Hit o a ver el ranking» con un solo botón. Manda el dibujo del contenido (A20.2): un botón «Aceptar» que entra en el Ranking (Pregunta 16).
- F3.4c — LOG-06.13: el marco está dibujado sin barra de estado (cabecera y tarjeta 40 pt más arriba que en 06.12, «Continuar» en el mismo sitio) y bajo el velo el selector de unidad solo pinta «KG» sin cápsula ni «LB». Debajo del diálogo va el paso del peso tal cual (06.12). El diálogo coincide al píxel (326 de ancho, centrado; en el Figma centrado en el marco, aquí en el área segura: 1 dp de diferencia).
- F3.4b — LOG-06.5: login.md llama «DS List Item» a las filas de la foto, pero el dibujo no es la ficha del List Item (esta: bg/surface, Body/M SemiBold, icono 20, 12 al texto, sin radio; el dibujo: bg/subtle, radio 16, Title/S en Saira, icono 24, 16 al texto). No es la misma pieza (otra anatomía) y con la ficha saldrían filas blancas sobre el fondo blanco: se dibujan como la pantalla (fila propia del paso, como la tarjeta). Que diseño diga si es una variante del List Item.
- F3.4b — LOG-06.6/06.7: el buscador se dibuja de 48 de alto y con el foco en rojo; la ficha del Search Field (Android) es de 56 y el foco en border/focus azul. Manda la ficha en el aspecto (A20.2): todo lo de debajo baja 8 dp.
- F3.4b — LOG-06.6: login.md dice bandera central ≈ 40 × 28 y nombre ≈ 32, y vecinas «cada vez más pequeñas»; medido: 48 × 35 y Display/M (28); las cuatro vecinas son del mismo tamaño (Title/L, banderas de 30 × 22) y solo bajan de opacidad (65 % y 35 %, content/tertiary). En la rueda de altura y peso, las vecinas (Figure/M) van al 100 % y al 35 %. Se sigue el dibujo.
- F3.4b — LOG-06.8: la rueda dibuja «Chile, Colombia, Francia, Italia, España» (06.6 es alfabético) y la flecha dice «Elige España» pero se elige Francia (Pregunta 12): orden alfabético del idioma de la app; las capturas usan la lista real (las vecinas de España son Eslovaquia, Eslovenia, Estados Unidos y Estonia).
- F3.4b — LOG-06.9: login.md dice borde «gris oscuro» en la tarjeta no elegida; el dibujo mide border/default (#E6E6E6) de 1. Manda el dibujo.
- F3.4b — LOG-06.10: login.md dice «probable Figure/XL» para el día, mes y año; miden 48 ExtraBold = Display/XL (Figure/XL es Bold 40).
- F3.4b — LOG-06.8: la tarjeta compacta deja 9 arriba y 25 abajo del avatar (no centrado); se sigue el dibujo (358 × 138).
- F3.4b — LOG-06.5 → 06.6 (Pregunta 11): 06.6 enseña una foto aunque la flecha sale de «Ahora no»; se toma como el camino con foto (elegir foto avanza solo a 06.6).
- F3.4b — tasks/F3.md dice «fecha de nacimiento (ruedas, WheelPicker)»; login.md y la nota del Figma dicen selector de fecha del sistema: DatePicker de M3 (manda la pantalla, A20.2).
- F3.4b — ds-forms.md:802 decía que WheelPicker «se conserva y adapta»: borrado y sustituido por ProfileSetupWheel (filas de distinto alto del Figma).
- F3.4b — 06.7: buscador del DS (56 de alto, borde azul border/focus, X de borrar) frente al de la pantalla (48, rojo de 1): manda la ficha (A20.2). Busca por «contiene»: «Fra» da 4 países (el dibujo solo enseña Francia).
- F3.4a — tasks/F3.md pide «barra de progreso» en el esqueleto; login.md y el Figma (Flujo 06) dicen «No hay indicador de pasos: el progreso se ve en la tarjeta». Manda la pantalla en el contenido (A20.2): sin barra.
- F3.4a — LOG-06.1: el botón dibuja «Crear mi ficha» y la nota «Qué ocurre» y la flecha dicen «Completar mi ficha» (Pregunta 10). Manda la nota (A20.3, como F3.5): «Completar mi ficha».
- F3.4a — Iniciales de la tarjeta: login.md y el dibujo dicen «las 2 primeras letras del nombre» («MA» para marcos_82); B8 manda la regla de Perfil F03 para todo avatar sin foto (primera letra de cada parte: «M8»). Manda la decisión (A20.1): hbInitials, como el Avatar del DS. El color sí es el del dibujo (círculo bg/muted oscuro #4D4D4D con letras blancas, no bg/inverse), porque la tarjeta es siempre oscura. Que José/diseño confirmen.
- F3.4a — LOG-06.2/06.4: contador «/25» y ayuda «Letras, números y guion bajo» frente a D14 (3–16 con «.»): contador «/16» (B11); ayuda literal del Figma (ver Para diseño).
- F3.4a — LOG-06.2–06.4: a 390 dp el título «¿Cómo quieres que te conozcan?» (Display/M) salta a dos líneas: en el Figma ocupa 355,7 de 358 y en Android sale un poco más ancho (como la ayuda de F3.3); lo de debajo baja 32 dp. En pantallas de ≥ 392 dp cabe en una. Manda el estilo del DS; el resto, al píxel con ese desfase.
- F3.4a — LOG-06.2: el placeholder empieza detrás del cursor (cursor en 16–18, texto en 23): placeholder a 6 del inicio (2 del cursor + 4); queda a 22,3 (1 dp).
- F3.4a — LOG-07.3/07.4 (Flujo 07) dibuja la hoja de términos sobre 06.2 sin el modal: así sale cuando la cuenta no los aceptó en este móvil (arranque en frío); desde Crear cuenta/Iniciar sesión sigue saliendo sobre esa pantalla (F3.3) y no se repite en la ficha (aceptación recordada).
- F3.3 — LOG-07.3/07.4 dibujan la hoja de términos sobre la ficha (06.2, sin el modal de bienvenida) y la nota de 07.4 dice «“Continuar” sigue en Configurar perfil (06.1)». Manda la nota (A20.3): la hoja sale sobre la pantalla donde se tocó Google y «Continuar» abre la ficha desde su principio.
- F3.3 — LOG-05.2 y LOG-07.3 dibujan «Crear cuenta» y «Continuar» activos con el formulario vacío o las casillas sin marcar: B45 (deshabilitados hasta que es válido).
- F3.3 — LOG-05 dibuja los botones sociales a 40 de alto (Google 500–540, Apple 548–588): manda la ficha del Botón social (44, A20.2). Apple fuera (B12).
- F3.3 — LOG-05.2/05.3/05.5: la caja de la ayuda «Mínimo 8 caracteres, con mayúscula, número y carácter especial» mide 359 pt en un hueco de 358 (se sale 1,5 pt del margen); en Android con Barlow sale ~1,5 % más ancha y a 390 dp salta a dos líneas, y lo de debajo baja 16 dp. En el emulador (pantalla más ancha) cabe en una. Manda la ficha del Text Field (la ayuda se ajusta al ancho del campo).
- F3.3 — LOG-05.4 dibuja la contraseña en claro («Contraseña12»): es el ojo de «Mostrar contraseña» (decisión de José); en la captura se toca el ojo.
- F3.1 — tasks/F3.md dice «Acceso (iniciar sesión, crear cuenta, Google; Apple según B12)», pero LOG-01.2 (Flujo 01 x1030) solo tiene «Crear cuenta» e «Iniciar sesión» y login.md lo describe igual; Google está en LOG-02/LOG-05 (F3.2/F3.3). Manda la pantalla en el contenido (A20.2): sin botón de Google en Acceso. Apple fuera por B12 en cualquier caso.
- F3.1 — LOG-01.2 llama a «Iniciar sesión» «Button Secondary sobre oscuro» (negro, borde gris, texto blanco). En el DS, Secondary en oscuro es #F4F4F4 con texto oscuro; lo dibujado (fondo negro, borde #4D4D4D medido, texto blanco) es el Tertiary en oscuro. Manda la ficha en el aspecto (A20.2): HbButton Tertiary dentro de HbTheme oscuro (medido igual al píxel).
- F3.1 — Pregunta 23 (cuándo sale LOG-01.A): al arrancar sin sesión y sin respuesta del API (/config: IOException o 4 s sin contestar, el criterio de UiError.offline), en lugar de los botones. Con sesión, la falta de red la pinta la app (F2.2 ya entra en la app si /login falla; Ranking tiene RNK-01.5). Si el API no responde pero hay red (servidor caído), también sale «Sin conexión» (mismo criterio que el resto de la app).
- F2.3 — Toast «Sin conexión» (LOG-02.B): el marco parte el texto «…Revisa tu red / e inténtalo de nuevo»; el Toast del
  DS (F1.8a) parte «…tu red e / inténtalo de nuevo» porque usa todo el ancho hasta 16 dp de la acción (ficha: separación
  ≥ 16). Manda la ficha (A20.2, aspecto). Resto idéntico (48 de alto, franja, icono, colores, sombra).
- F2.3 — Empty State «Sin conexión» a pantalla completa: el DS (accesibilidad de la ficha) lo pide siempre con
  «Reintentar»; RNK-01.5 lo dibuja sin botón y con un emblema menor. `HbErrorState` siempre lleva «Reintentar» (A20.2/
  nota de accesibilidad); lo de RNK-01.5 lo decide F4.2a.
- F2.2 — LOG-01.1 (Flujo 01) dibuja la barra de estado abajo y por eso sube isotipo, nombre y lema 44 pt y la versión
  40 pt, y no dibuja la cuña roja; «Animaciones · Splash» y los 12 fotogramas del storyboard tienen la barra arriba y la
  cuña. Se sigue el storyboard (13 marcos coherentes; Pregunta 22): contenido centrado como en el storyboard (medido:
  ±0,5 dp), versión a 44 del borde inferior, cuña de la franja roja fina.
- F2.2 — «Quitar animaciones»: login.md (nota 6) pide un fundido de 220 ms; B15 y la tarea dicen «sin animación». Manda
  B15 (A20.1): composición quieta sin franjas ni cuña, sin háptico, y a la app en cuanto se decide el destino.
- F2.2 — Escala del isotipo: el código de referencia (Web Animations) pone las curvas desplazadas un tramo; manda la
  tabla (170 → 100 % con la curva de «golpe» entre 0,36 y 0,62 s; el storyboard 05 lo confirma: 166,8 % a 0,45 s).
  Destello: rampa lineal 0,60 → 0,62 s a 55 % (tabla) y ease-out a 0 en 0,76 s. Temblor: lineal (código de
  referencia; la tabla pone «lineal · cubic-bezier» sin decir el tramo).
- F2.2 — El storyboard no es exacto en algunos fotogramas (franja blanca ~15 dp por delante a 0,12 s, isotipo al 10 %
  a 0,34 s cuando la tabla dice 0 %, sin temblor en el 07): manda la tabla; las posiciones inicial y final de franjas
  y líneas se sacaron de sus vectores (cuadran exactas con 1100/1200 dp y los recorridos de la tabla).
- F2.1 — FAB sobre la barra: la ficha FAB dice 16 dp; RNK-01.1 lo dibuja ≈22 sobre una barra de 90 (80 + 10 de gestos). Manda la ficha (A20: aspecto): 16 sobre la barra del `Scaffold`. Con la zona de gestos de 16 del DS, el FAB queda a 112 del borde inferior, igual que en el marco (con la Ranking de la 3.x, 72 dp más arriba hasta F4.2a).
- F1.9 — Ranking Card (medido en el vector de `ranking/Ranking Card` y su ficha; manda la ficha en el aspecto, A20(2);
  corregido en `ranking.md` §6.01): puesto en Figure/S 16 (14 con 5 cifras, 12 con 6 o más; la spec decía 20/17/14);
  país, nivel, unidad y cifra secundaria en Label/M 13 (decía Body/M 15); fila de 64 + separador de 1 (paso de 65) con
  `[16] puesto 32 [8] avatar 48 [10] textos … cifras [9] chevron 20 [9]`; chevron o48 de 20 (el glifo de la ficha mide
  5,65 × 9,65; decía 16); bandera + 4 + código y « · » con 6 a cada lado. Borde de la medalla opaco en `metal/*-edge`
  (el vector lo pinta al 100 %; foundations §1.2 dice «al 70 %»: `HbMetal.medalBorder` queda sin uso). Sombra de la
  medalla (imagen raster en el PDF): halo radial propio hacia abajo (la `shadow` de Android rodea el círculo y se ladea
  con la luz).
- F1.9 — Anillo del resto de puestos (ds-content.md P5): `border/strong` (gris) como la ficha, no el rojo de marca de
  las pantallas de Ranking (Flujo 01/08): A20(2), el color es aspecto. El visor de foto (F1.6b) sigue con `forRank`
  (oro/plata/bronce/marca), que es su nota de Desarrollo.
- F1.9 — Fila «Mi» (Q2): fondo `bg/inverse` y textos invertidos como la ficha (los flujos la pintan rosa
  `bg/brand-subtle` dentro de la lista). Sin separador (la ficha no lo pinta). La ficha la dibuja a 390 con el contenido
  12 más adentro a cada lado; aquí lleva las mismas columnas que las demás filas para alinear con la lista (RNK-06.2 la
  pone dentro del contenedor). Con tu fila en el podio manda Mine: número suelto y anillo de marca (sin dibujo).
  TalkBack: «Puesto 16, tú, …».
- F1.9 — Iniciales: «PABLO_GIL» → «PG» (B8, F1.6a), no «PA» (anotado en `ranking.md` §6.01).
- F1.9 — Tu posición (vector de `ranking/Tu posición` y su ficha; corregido en `ranking.md` §6.05): título Label/M/Bold
  13 (decía Label/L/Bold), cifras Label/S 11 con la bandera (decía Label/M/Medium), «Ver» Label/M subrayado, chevron de
  16 con el glifo a 10,7 del borde (decía «a 16 del borde»); tarjeta de 66 (borde por dentro), zona con fondo
  `bg/canvas`, 16 a los lados y 12 arriba; abajo 4 en Inicial y 12 + divisor en Fija (82 y 91, como la hoja y
  Ranking/Flujo 05). Oscuro: tarjeta `bg/surface` #1C1C1C con borde `border/default` (no el `bg/subtle` de
  `hbElevation(Raised)`), «Ver» `content/brand` #FF7D7F.
- F1.9 — Banderas: rectangulares de 11 × 8 con esquinas de ≈1 y el filo negro al 10 % del Figma; Vaticano (9 × 8) y
  Nepal (7 × 8) con su forma, como el Figma. Croacia, Kiribati, Samoa y Nepal llevan máscaras anidadas (se respetan;
  Croacia sin filo, como el Figma). **BH/BS**: el Figma rotula «BH» la bandera de Bahamas y «BS» la de Bahréin (en
  `Ranking Card/País.pdf` y en `FLAGS.pdf`); `flags.py` las cambia (test de píxeles que lo fija).
- F1.9 — API respecto a la spec (anotada en `ranking.md`): unidades tipadas con `HbStatsUnit` (F1.6b) en vez de textos
  (`primaryUnit: String`, `secondaryText`, `valuesText`) para que TalkBack lea «190 kilos, 124,1 HitPoints»;
  `HbYourPosition(username)` para las iniciales sin foto (B8); `HbRankingCard(interactionSource)`;
  `HbFlag(countryCode: String?)` y `HbCountryLabel(color)`/`HbLevelLabel(color)` (fila Mine);
  `HbLevelLabel(level, modifier, full, color)`.
- F1.8b — Empty State (medido en la hoja y en la ficha, manda la ficha en el aspecto, A20(2)): la caja del título va a
  23 del emblema o del fantasma (línea base a 45,3; la spec dice 24); el mensaje parte las líneas a 310 (358 − 2 × 24;
  la spec dice «~300»: con 300 «…Inténtalo de» no cabría); bloque con 24 de margen a los lados y 40 arriba y abajo; la
  lupa de «Sin resultados» es el `search` o48 a 22 (glifo de 16,5; la spec dice 24); el trofeo de Filas · Primero acaba
  a 15 del borde (la spec dice 16).
- F1.8b — Skeleton: la ficha y la hoja recortan la banda del brillo a 34 de alto en la Tarjeta y a la primera línea en
  el Texto (capas del brillo sin redimensionar); la spec y la anatomía dicen que recorre los bloques: recorre todo el
  componente. La hoja `Skeleton` recorta también la Tarjeta y el Texto: la comparación se hace con la ficha (sección 04).
  La Tarjeta lleva el borde por dentro (358 × 198) con el contenido a 17 del borde exterior, en la misma posición que el
  Figma (que pinta el borde por fuera: caja visible de 360 × 200), como el Tertiary de F1.3.
- F1.8a — Alert: la hoja `Alert` dibuja los avisos de 60 con la segunda línea del mensaje saliéndose; la ficha (y el
  componente) mide 74 (alto según el texto). Iconos rellenos (`warning`, `info`) a 24 centrados en el hueco de 20, como
  la ficha y el «IMC bajo» de Metricas/Fisico/Flujo 01 (la spec dice 20 para todos; `check` y `error`, de contorno, sí
  van a 20): A20, la ficha manda en el aspecto. Aspa en `content/secondary` (ficha) con `HbIconButton(contentColor)`.
  Toast: franja recta y no «firma slash» (Q12); «content/interface/inverse» = `content/inverse` (Q14); duración B31
  (8 s con acción) y no los 10 s de `SnackbarDuration.Long` de la spec; la acción es `HbButton` Secondary M (su fondo es
  el `bg/inverse` del Toast: solo se ve al pulsar). Dialog: `Dialog` de Compose con velo propio (color exacto del token,
  tapa también las barras del sistema, Robolectric lo pinta) en lugar de `BasicAlertDialog` (velo del sistema negro
  #000 con `dimAmount`); «Cancelar» del mismo ancho que la acción (el Figma pinta el borde del Tertiary por fuera y le
  da 1 dp más, como en F1.3); ancho máximo 360 (spec 326–360, dentro de los 480 de B32). API respecto a la spec:
  `HbToastVisuals.icon: @DrawableRes Int?` (no `ImageVector`), `showHbToast(..., icon)`, `HbToastHost(windowInsets)`,
  sin sobrecarga `AnnotatedString` en `HbDialog` (HbText no la admite: hacerla cuando una pantalla la necesite).
- F1.7 — Badge del Header (+14, −10 del centro del icono): con `HbIconButton` M (círculo de 40) la regla de PRF-01.7
  (centro a 6 del final y a 10 del borde superior del círculo) da exactamente (+14, −10): no hay diferencia (0 px contra
  la hoja `Header`); el anillo toma `bg/canvas`, que en la Compact es #111111 por el tema oscuro forzado. Tab Bar:
  `Row` propio con `NavigationBarItem` de M3 y no `NavigationBar` (deja 8 dp entre pestañas; la ficha las pone de
  97,5/130 sin hueco: A20). Tab Bar Item: icono activo `content/brand` (la hoja lo pinta gris #808080, Q3). Overline de la
  Compact en Label/S/SemiBold (medido; `ranking.md` RNK-05 dice Label/M, el dibujo es Label/S: A20). API respecto a la
  spec: `HbHeaderAction.badge: HbBadgeValue?` (no `badgeCount`), `HbNavigationBar(windowInsets)`,
  `HbNavigationBarItem(interactionSource)`, `HbSystemBars(navigationBarStyle)`; el Header rechaza (`require`) Nav sin
  `onBack`, más de 2 acciones, y overline o título pulsable fuera de Compact.

- F1.6b — P8b indicador del Hero: se sigue la ficha (la barra de 20 es el paso activo y se mueve), no las pantallas de
  Ranking 01/02 (píldora siempre primero y activo como punto blanco; `ds-navigation-feedback.md` Q19 dice que «salen
  mal»). Si F4 quiere el de las pantallas, tocar `HbPageIndicator`. P3: anillo del visor = oro del tema oscuro #D6B558
  (la hoja pinta #C9A227; oscuro forzado, B9). Pesos medidos (A20): total de la Ficha en ExtraBold (tinta 322 px frente
  a 321 del Figma; Bold daría 314; la spec decía Figure/XL), etiquetas y overline en Label/S/SemiBold, Stat con
  etiqueta SemiBold y unidad Medium. Barra proporcional aunque los % no sumen 100. Foto del Hero con `Crop` (el Figma la
  estira). «Ver todos» sin desenfoque (B10) de 126 de ancho (la ficha 128, la pantalla ≈126).
- F1.6a — Iniciales: «IKER_SOLA» → «IS» por B8 y la nota de Perfil/Flujo 03 (primera letra de cada parte, también por
  `-`, `.` y espacio), no «IK» de Comment Row (sin uso); `ranking.md` §Ranking Card dice «PA» para PABLO_GIL: manda B8,
  «PG» (F1.9). P10b: la línea de Band mide 1 dp por dentro de la franja (la spec decía 2 centrada). `settings.md` dice
  «≈70 con nota»: el Figma y `ds-content.md` dan 56.
- F1.5 — P5: anillo de foco rectangular por fuera de la fila, sin desplazar el contenido (la sección 03 de la ficha lo
  desplaza). P6: la casilla mide 20 (conserva el paso de 32 de Crear cuenta) y Compose amplía el toque a 48 (test).
- F1.4 — Chip deshabilitado: borde por dentro y +1 de padding (115×36, como la ficha). Tab Item: sin
  `minimumInteractiveComponentSize` (rompería los altos de 40/44, P10c), la zona de 48 la da Compose (test).
  P10a y P15 los resuelven los tokens de muestra (B7); P10b (indicador del Underline encima del divisor) según la ficha.
  Tags sin tokens `tag/*`: apuntan a los semánticos.
- F1.3 — Botones sobre una base propia (`Box` + clip + fondo + borde + `clickable(role = Button)` + ripple de M3 con
  `createRippleModifierNode`), no sobre `Surface` como dicen `ds-actions.md` §1.01 y la tarea: `Surface(onClick)` mete
  siempre `minimumInteractiveComponentSize` (L pasaría a 48 en el layout) y el velo de foco del ripple de M3, que el
  Figma no pinta. Tertiary: borde por dentro y +1 de padding (el Figma pinta por fuera y su Focused cambia de ancho).
- F1.2 — Iconos (medido contra 8 variantes de Material Symbols por glifo): 31 de contorno son opsz 48 (sufijo
  `_o48`, `symbols.py :o48`) aunque foundations §4.1 diga 24; `account_circle` y `calendar_today` van rellenos
  (FILL 1) aunque la tabla §4.3 diga FILL 0; las filas «person/groups/trophy (FILL 1)» de Equivalencias son opsz 48,
  pero se usa el relleno opsz 24 de 06 · Icons (manda 06 · Icons). `foundations.md` §4.1–4.3 y el comando de §4.2
  quedan desfasados (el docstring de `symbols.py` lo explica); A14 (`ic_ms_<n>[_fill][_wNNN]`) gana `[_oNN]` (de José).
- F1.1 — Title/S: la ficha dice 16/20, pero su fila en `03 · Typography` mide como 16/16. Se queda 16/20 por A20(3);
  que lo confirme diseño.

- F0.2 — Peso: hasta 2 decimales sin ceros sobrantes («60,45», «152,5», «220»), por A19 → `ranking.md:832`,
  `profile.md:289`, `metrics-strength.md:181` y el Figma («60,45 KG», `settings.md:652`). La «caída» de A19 (máx. 1
  decimal) no aplica porque el diseño sí lo dice; convendría alinear el texto de A19 (de José).
- F4.2a — RNK-01.5 (Sin conexión de pantalla completa): el Figma no tiene botón; el DS exige «Reintentar» (F2.3). RNK-06.2: el borde superior del contenedor de la lista se desplaza con ella (el Figma lo fija sobre la fila 13). Fila «Mi» negra por la ficha (Q2/A20.2).
- F4.2b — Q14: «Press de banca» (hero, Flujo 02) frente a «Press banca» (hoja Flujo 03, Métricas, Perfil, Subir Hit, Ajustes y la 3.x) → **«Press banca»** en todas partes (`exercise_bench`); además cabe en una línea del hero (P8a). Q1: el indicador sigue el DS (barra en el paso activo), 9 pasos (B3). Hoja «Todos los ejercicios»: cabecera de sección medida Label/S (la spec decía Label/M); la hoja mide lo que su contenido (sin StreetHIT queda más baja que en el Figma). RNK-01.4: el bloque discontinuo de niveles libres se cierra antes del contenedor del nivel con filas (el Figma lo dibuja envolviéndolo). Franja de nivel = `HbSectionHeader` Band (ficha 5.02: Label/S, manda en el aspecto frente a «Label/M» de ranking.md). 06.2: tras «Ver» tu fila queda pegada a la zona fija, sin el hueco de 16 con borde que dibuja el Figma (resuelve el hallazgo de la fila que asomaba).
- F4.3a — Q11/B37: hoja de Nivel sin rangos con Ambos (el Figma dibuja los de hombre). Q12/B49: Orden y Género cierran al elegir; Nivel y Edad marcan un borrador que se aplica al cerrar (el dibujo de 04.7/04.9 sugiere cerrar al tocar). Q10: en 04.12 los chips salen activos. Q9: 04.7 con puestos desde 1 y podio. 04.8: la fila de chips no llega a dejar «Edad» al borde (faltan Círculo y Verificado, Q8).
- F4.3b — RNK-05.5: Search Field según la ficha 3.07 (cápsula 56 dp, lupa a la izquierda, foco azul) frente al dibujo (48 dp, radio 12, lupa a la derecha) por A20.2. Debounce 400 ms (A21) frente a los 300 de `ranking.md`. Textos Global/Nacional/Actual (Figma) frente a «Mundo/Cerca» del título de la tarea.
- F4.4 — RNK-07.1/07.2: manda lo medido en el dibujo frente a `ranking.md` (etiquetas, «4 Hits subidos», disciplina y pie en Label/S; desglose Label/M; nota Body/S; cifras Display/XL 48) — corregir `ranking.md`. Ver Hit sin fecha (la tarea la pide; el Figma y la tabla de datos no). Sin «Compartir» hasta F6.6; sin tarjetas vecinas (B4/H8); username (H7). Comprobar peso: «132,5» (A19).
- F5.1: `upload.md` («Modelo local») pide `filesDir/pending_hits/<id>.mp4` y estados `preparing`/`waiting_network`/`cancelled`; se sigue la tarea y `01-architecture.md` §5 (`filesDir/pending/<id>/{video.mp4, meta.json}` y Draft…Failed). Falta alinear `upload.md`.
- F5.2a: respecto a `01-architecture.md` §5 / `upload.md`: (a) los fallos pasajeros (red, 5xx, 408, 429) se quedan en su paso con `lastError` y Retry, `Failed` solo para lo no recuperable (el diagrama pinta Failed también para lo reintentable); (b) estado nuevo `Cancelled` (la copia cancelada sigue en Hits pendientes, UPL-09.A4) y campo `published: HitDetailDto?` en `PendingHit`; (c) un 400 de S3 también renueva la URL (el diseño decía 4xx ≠ 403 → failed); (d) fallo del export → Failed sin reintento automático. Falta alinear `01-architecture.md` §5.
- F5.2b: `onStopped` es `final` en `CoroutineWorker` 2.10; la parada llega como `CancellationException` y el worker anota `lastError = "stopped (<stopReason>)"`. `01-architecture.md` §5 dice «onStopped guarda el estado»: falta alinearlo.
- F5.2c (Notificación de subida · Android): en Android 12+ con Material You la barra y la acción salen con el color dinámico del sistema (`setColor` solo tiñe el icono; `setColorized` pintaría la tarjeta entera); la barra de «sin conexión» no sale gris (ds-forms Preguntas 12); el icono de error va relleno en su círculo; el título no va en negrita. Aceptado.
- F5.2c: ds-forms pide un mismo id con `STOP_FOREGROUND_DETACH`; WorkManager quita la del servicio (2001) al acabar cada trabajo, así que los estados finales y «Esperando conexión» van con id 2002 y tag = `clientHitId`. Se ve una sola a la vez.
- F5.3: UPL-09.2 sin las tres filas Streethit (B3): la hoja es más baja (−12 dp sobre la primera fila). `HbExerciseOptionRow` = `HbOptionRow` existente.
- F5.6 — **pendiente de José**: UPL-09.7/09.8 nota Android «Lo pinta el sistema, no la app. En Android 8–15 no hay chip» (B30) frente al Figma que dibuja el chip. Provisional: la app pinta el chip en la franja de la barra de estado a 64 dp del borde izquierdo físico (también en RTL), apartándose del recorte de cámara. Tapa la franja x 64–126 dp (los primeros 3–4 iconos de notificación tras la hora, incluido el de la subida); no tapa batería, cobertura, reloj ni la app. No se puede tocar; en oscuro, el «sin conexión» es `bg/subtle`. Alternativa si José no lo acepta: bajo la barra de estado.
- F5.6: 09.10 con «#9» del texto frente a «#16» del dibujo (P3); la fila «Tu posición» lleva HP (componente de F4). 09.9 sin «↑ +6,2» (H1) y con username (H2).
- F5.7 (Ajustes/Flujo 05): 14.2 sin pestañas Ranking/Grupos/Eventos (B2); «Press banca» (catálogo de la app) frente a «Press de banca»; tarjeta Flat con borde frente a sombra suave; 14.3 play (~40 dp) y × (~33 dp) con los tamaños del IconButton del DS frente a ~54–60 / 36–40 del dibujo (A20.2); 14.4 diálogo centrado (ficha del Dialog); 14.5 vacío arriba con 64 dp.
- F6.1 (Perfil, Q10): B34/API·D3 mandan sobre el Figma: el total en HP suma el mismo peso muerto (el de más kilos, empate → convencional) que el total en KG, no los cuatro de PowerHIT (12.000 HP del mock). Con sumo las cifras no coinciden con el mock.
- F6.2a (Perfil): nota del ejercicio estrella «262,5 kg» en minúsculas (ficha del DS, A20) frente a «KG» de la pantalla; tabla de Mejores marcas con borde Flat frente a sombra suave; títulos de sección en Label/M/Bold y tabla en Body/M (con Label/L/Body regular «Peso muerto sumo» se cortaba).
- F6.2b (Perfil): «En ranking» en orden de catálogo (fechas del mock desordenadas), Superados por `publishedAt` desc; «+315» frente a «+414» (el mock no cuadra, sin StreetHIT); Superados con 3 Hits (el mock dice 6 y dibuja 3); velo de la miniatura `alphaBlack` 0,56 (escala) frente a 0,6.
- F6.3 (Perfil): etiqueta de origen «Ranking» (no «Ranking global», Q22) y «Hit» desde Ver Hit (no está en el Figma); sin cara a cara (B4) ni «Síguele para enterarte.» (Q25); cabecera de 06.4 solo con usuario/foto/país del origen y «—» (H13); valor del campo de 09.4 en `content/primary` (ficha del Text Field, A20); texto al compartir «Mira el perfil de {usuario} en HitBosss: https://hitbosss.app/{usuario}» (Q29). Intro de las hojas de denuncia y compartir en Body/M (también la denuncia de Hit de F4).
- F6.5 (Perfil): check de «Enlace copiado» blanco frente a verde del Figma (`HbButton` tiñe el icono con el texto; añadir tinte si diseño lo pide); cursiva sintética de Saira Condensed en el cromo; el PNG sin esquinas ni sombra (solo de la vista previa); la hoja ~13 dp más abajo (Sheet Header del DS + inset); Spinner M (24) en Guardando frente a ~29.
- F6.6 (ANI-SH): los contadores van algo por detrás de los fotogramas del Storyboard (curva .5,0,.15,1 literal sobre todo el tramo; la spec dice tiempos aproximados); la medalla entra en 0,15 s; la cifra del peso se reduce si no cabe; mejora en la unidad de `improvement`.
- F7.1 (gráfica): ejes de peso 68–76 de 2 en 2 frente al 60–80 del Figma (M4 dice que es mock; con 1·5 la semana típica ocupaba el 22 % del alto); halo 28 dp medido (las specs dicen ≈20/≈24); rejilla `bg/subtle` frente a #F1F1F1 sin token; área 12 dp bajo la última línea frente a 9 en Fuerza; grasa/músculo con sus colores B52 (el mock pinta el halo azul y la leyenda «Peso»).
- F7.2 (Físico): tarjeta Flat con borde frente a sombra; IMC con 1 decimal («16,1» frente a «16»); lápiz 20 (Icon Button S); Page Indicator según la ficha del DS; hoja ~15 dp más baja en Robolectric (inset); «Otros» del reparto en `border/strong` frente a #D3D3D3 sin token.

## Hallazgos

- `app/build.gradle.kts` está en `.gitignore` (A24): toda dependencia nueva va también a `app/build.gradle.kts.example`.
- La app no bloquea la orientación; con `targetSdk 36`, Android 16 ignora los bloqueos en ≥ 600 dp: por eso B32.
- La grabación de la 3.x es 720p sin bitrate fijado: 2:30 puede rozar los 200 MB del API (B41).
- El bug de la 3.x en la ficha (cm/kg enviados como imperial) no se copia (B14).
- `material3-adaptive` 1.1.0 es compatible con el BOM actual (según `adaptive.md`); verificar en F11.1.
- **El API local escribe en el bucket real** (usa `.env.pre`): en el emulador no se suben/cambian fotos, no se borran
  HITs publicados, no se cancelan pendientes ni se borra la cuenta (regla §3.2). El `PUT` de la subida nunca sale del
  móvil en las builds con `DEV_HOOKS` (A25).
- `hitbosss-api/scripts/gen-error-reference.js` lee los textos de error de `values/strings.xml` de Android: por eso los
  `err_*` se quedan ahí (A13).
- Robolectric: idioma en los qualifiers (`es-rES-…`), `night` antes de la densidad, `captureScreenRoboImage()` para
  hojas y diálogos, no mezclar `captureRoboImage {}` con `createComposeRule` (sale en blanco). Verificado.
- `:app:assemble` (6 buildTypes) se queda sin memoria tal cual, y también con `-Xmx4g`/`kotlin.daemon -Xmx3g`. El
  comando es `.claude/tools/gw :app:assemble --max-workers=2 -Pkotlin.daemon.jvmargs=-Xmx3g` (~20 min, `04-testing.md`
  §1). `gradle.properties` sin tocar; alternativa (de José): `org.gradle.workers.max=2`, que frena Android Studio.
- `ui-test-manifest` va como `debugImplementation`: los tests de Compose solo corren en debug (`testDebugUnitTest`,
  `*RoborazziDebug`); `:app:test`/`:app:check` dan rojo en las otras variantes.
- Robolectric pinta los `AlertDialog` a todo el ancho (390 dp) y sin velo: en F1.8a y en las hojas, comparar con el
  Figma la tarjeta, no los márgenes de la ventana.
- `HitbosssTheme` (3.x) no tiene oscuro: en F1.1, comprobar que la captura `night` de `HbTheme` cambia de verdad.
- Capturas: métodos de test en camelCase (el nombre del método es el del PNG).
- `app/build.gradle.kts.example` no tiene los buildTypes `lan` ni `internal` (de antes; llevan hosts privados).
- `hitbosss-api/scripts/gen-error-reference.js` escribe dentro del repo del API (`COPYS_ERRORES.md`,
  `.claude/specs/error-codes-reference.md`): no ejecutarlo desde aquí; replicar su análisis en el scratchpad. Cuando
  se regenere de verdad, se commitean esos dos ficheros en el API (hoy: 51 códigos con copy propio).
- `PageDto` es tolerante solo al mapear: si una fila falla al decodificar cae la página entera. Los DTOs de fila (F4.1,
  F6.1) deben tener campos nullable con valor por defecto.
- `Locale` del formato: usar el idioma con el que se resolvieron los recursos, no `locales[0]` del sistema (con el
  sistema en fr saldría «1 412» con textos en español).
- `Exercise` (3.x) y `ExerciseId` (v2) conviven (A4); `Exercise` se borra en F10.
- F0.3 → F2.3: `SessionEvents.expired` no tiene replay (sin oyente, el aviso se pierde: el shell escucha mientras vive
  la Activity); varios 401 a la vez dan varios avisos (tratarlos como uno); un 401 sin usuario también avisa (ignorarlo
  si ya se está en Acceso). Si renovar falla por algo pasajero, el 401 llega como `AUTH_*` y hoy `ApiErrorMessages`
  pinta «sesión caducada» sin cerrar sesión: F2.3/F3 deciden si va un texto genérico.
- F0.3: N 401 simultáneos hacen N `getIdToken(true)`; si Firebase responde too-many-requests, esas llamadas quedan sin
  repetir. Opcional: refresco con `synchronized` y reusar el token si ya cambió.
- **API local**: levantado con `DISABLE_CRON=1` (override fuera del repo: `services.api.environment.DISABLE_CRON: "1"`
  con `-f docker-compose.localdb.yml -f <override>`), porque el barrido de 15 min borra en S3 (bucket real) las claves
  de los pendientes caducados. Propuesto a José que §6 de `02-api-client.md` lo diga.
- Emulador: `/data` al 95 %; para poder instalar se dejó `settings put global sys_storage_threshold_percentage 2`
  (deshacer: `settings delete global sys_storage_threshold_percentage`; alternativa de José: más espacio al AVD o wipe).
- `emu.py launch --clear` (`pm clear`) quita `POST_NOTIFICATIONS` y el diálogo del sistema tapa la app: los e2e hacen
  `adb shell pm grant com.hitbosss android.permission.POST_NOTIFICATIONS` o pulsan `permission_allow_button`.
- `testTagsAsResourceId` está en el `Box` raíz: `Dialog`/`ModalBottomSheet`/`Popup` son otra raíz y no lo heredan; en
  sus contenidos hay que volver a aplicar `devTestTagsAsResourceId()` para que `emu.py --id` los vea. La 3.x no tiene
  ningún `testTag`: la primera prueba real en el dispositivo será con F1/F2.
- `dev-login.sh` siempre dice «Abierta la app…» (manda `am start` a `/dev/null`), aunque no esté instalada.
- Docstring de `emu.py` dice «(la 4.0 lo hace en debug)»: cambiar a «con DEV_HOOKS» cuando se toque.
- F0.5: los `err_*` de Comunidad del mapeo del API se quedan en `ApiErrorMessages` (`EVT_*`, `GRP_*`, `RANK_*EVENT*`,
  `RANK_*GROUP*`: `err_not_member`, `err_event_not_active`, `err_event_finalized`, `err_title_event`, `err_last_admin`,
  `err_event_time_range`, `err_exercise_has_hits`, `err_official_sport_*`) porque `gen-error-reference.js` genera con
  ellos también los `Localizable` de iOS, que aún tiene Comunidad. Decidir en F10 (o cuando iOS la quite).
- F0.5, falsos positivos de `grep -rniE 'community|group|event' app/src/main/java` (88 líneas): códigos y comentarios de
  error (`EVT_*`, `GRP_*`, `RANK_EVENT_NOT_ACTIVE`, `RANK_FINALIZED_EVENT_IMMUTABLE`), `SessionEvents`, `AuthNavEvent`,
  `SignIn/SignUpViewModel.events`, `ProfileViewModel.editEvents`, `VideoRecordEvent`, `RecordHitScreen` (`event ->`),
  `groupingSeparator`/`groupBy`/`groupValues`, `AgeGroup`, `titleGroup`, `Icons.Filled.Groups`, métricas
  (`communityAvg`, `communityAdvantage`, `LegendKind.Community`), `CommunityRulesScreen` (normas, sigue en la 4.0),
  `TutorialDataEn`, «consistencia eventual» (`AuthUseCases`).
- Lint de partida (antes de la 4.0): 74 errores (45 UnsafeOptInUsageError, 26 MissingTranslation, 2 WrongConstant,
  1 NewApi) y 4 UnusedResources (`ic_launcher_background`, `ic_launcher_foreground`, `app_name`,
  `err_create_profile`). «Sin errores nuevos» se mide contra esto.
- Perfil 3.x: «132,5 kg» se corta en la tarjeta de marcas (de antes; lo rehace F6).
- Cierre F0 (revisión de fase): `S3ClientTest` comprueba `client.interceptors.isEmpty()`; el S3 falso de A25 (F5.2b)
  corre en debug, así que F5.2b cambia ese test o mete el S3 falso sin interceptor en ese cliente.
- Enums repetidos 3.x/v2 en paquetes distintos (ojo con los imports hasta F4/F8): `RankingOrder`
  (`presentation.feature.ranking` / `domain.model`) y `MeasureSystem` (`presentation.feature.settings` / `domain.model`).
- La subida multipart v1 (`CountingRequestBody`, no `isOneShot`) también pasa por `TokenAuthenticator`: ante un 401
  reenvía el vídeo entero una vez (idempotente por `clientRequestId`; desaparece con F5).
- `AuthInterceptor` espera a Firebase con `Tasks.await` sin tope (de antes); `TokenAuthenticator` tiene 30 s. Unificar
  en F2.3. Su comentario (`AuthInterceptor.kt:15`) habla de «endpoints públicos (config, ranking, deeplink)»: con
  API·P3 solo `config` es público.
- `CLAUDE.md:46` todavía dice «crear grupos» en el ejemplo de escritura (de José).
- **F1.1 → todos los componentes**: usar `HbText`, nunca `Text` de M3 con los estilos Saira. Compose 1.7 no baja una
  línea de la altura natural de la fuente (Saira = 1,574 em: Display/XL salía 75 dp en vez de 48); `HbText` lleva un
  `LayoutModifierNode` (`HbLineBoxNode`) que fija la caja en n × línea, conserva la línea base con alto acotado,
  sobrescribe los intrínsecos y copia la fórmula de línea de ui-text 1.7.6 con letra escalada (verificado al píxel en
  33 estilos × 9 escalas × 5 densidades). El alto del padre no recorta ni elide (para cortar, `maxLines`). Los M3 que
  pinten texto con la tipografía Saira mapeada salen más altos. Al subir el BOM de Compose: repasar `linePx()`
  (los tests de escala de `HbTextTest` lo detectan). `linesFromHeight` supone fuente < 2 líneas (línea ≥ 0,79 em).
- F1.1: el `testTag` para medir un `HbText` va en su `modifier` (los límites de semántica son del texto interior, más
  alto que la caja). `HbText` expone a la semántica el texto ya en mayúsculas («SUBIR HIT»): TalkBack y los tests lo
  ven así.
- F1.1: el idioma de mayúsculas y formatos es `hbResourceLocale()` (`R.string.ds_language_tag`: es/en), no
  `LocaleList.current`: `foundations.md` §2.3 queda superado en esto y en el interlineado (`Trim.None` no basta).
- F1.1: sombras aproximadas con `shadow()` (Raised 4 dp, Floating 16 dp); Floating sale asimétrica según la posición
  (luz de Android) y en API 26–27 se ignoran `ambientColor`/`spotColor`. `dropShadow` al subir el BOM (A3). El PDF del
  Figma recorta las sombras al ancho de la card (puede pasar en FAB y hojas). `hbElevation` usa `composed {}`.
- F1.1: `values-night/themes.xml` (ventana #111111, padre `android:Theme.Material.NoActionBar`); mientras la 3.x siga,
  `Gray100` tapa la ventana oscura (solo se ve antes del primer frame).
- Láminas de tokens: solo en test (`HbFoundationsScreenshotTest`), capturadas por `testTag` con qualifiers anchos
  (w720/w1440/w1020dp) para compararlas 1:1 con las páginas del Figma. Medir texto en Robolectric: `@GraphicsMode(NATIVE)`.
- **F1.2 → F1.3–F1.9**: `HbIcons.X` es `@DrawableRes Int`. Las API de componentes reciben `Painter` (quien llama hace
  `painterResource(HbIcons.X)`); en enums/datos (pestañas, `setSmallIcon`), `Int`. Donde las specs `ds-*` digan
  `ImageVector`, léase así. Nombres: símbolo en PascalCase, `Fill` para el relleno; ojo: `Leaderboard` es el contorno
  (el Figma solo dibuja `LeaderboardFill`) y no existe `AccountCircle` (es `AccountCircleFill`). Corregido el enum
  `HbMainTab` de `ds-navigation-feedback.md`.
- F1.2: `ic_stat_hitbosss` (silueta blanca) aún no se usa: lo cablea F5.2c. `HbLogo` no pasa solo al isotipo por
  debajo de 120 dp: la variante la elige quien lo usa. Lint: VectorRaster ×4 (logos 233/255 dp) y VectorPath ×6, solo
  warnings. UnusedResources baja a 2 (`app_name`, `err_create_profile`).
- **F1.3 → componentes**: `Modifier.hbFocusRing(focused, shape)` y `hbRipple(color)` en `components/HbInteraction.kt`
  (reutilizar). Los `ModifierNodeElement` van como `private class` con `equals`/`hashCode` a mano, **nunca `data class`**:
  el `copy()` generado tumba lint (NPE en `ModifierDeclarationDetector`). `HbLineBoxElement` (F1.1) aún es `data class`
  y hoy pasa; si vuelve el NPE, el mismo arreglo. `HbSpinnerIndicator` (interno) lo reutiliza F1.8b; sí respeta
  «Quitar animaciones» (F1.8b, con tests). Utilidades de capturas de estados en `test/.../designsystem/HbStateSheet.kt`.
- F1.3: zona táctil de 48 solo reservada en el layout en M, S y solo icono M/S; L (44) y el botón social (44) se tocan
  en 48 por la ampliación automática de Compose (test). El anillo de foco de L sale 2 dp fuera de su caja: un padre con
  `clip` lo corta. Botón social con `FontFamily.SansSerif` (Roboto solo en Android de stock; alternativa: empaquetar
  Roboto Medium, Apache 2.0). Colores de Google en `HbPalette` (no son tokens).
- F1.3: el ripple no se pinta en Robolectric y el foco de las capturas es una interacción emitida a mano: ripple y foco
  con teclado se comprueban en el catálogo (F1.10) en el emulador.
- **F1.4 → F9.2 (accesibilidad, letra grande)**: (1) el `Box` exterior de `HbIconButton` mide lo que su hijo mayor:
  con «99+» en S y letra ≥ 1,5 (M ≥ 1,8) la píldora ensancha el nodo táctil y semántico y descentra el círculo; también
  si el llamador agranda el nodo. Arreglo: que el badge no cuente para el tamaño (`size(iconOnlyDiameter)` +
  `wrapContentSize(TopStart, unbounded = true)` en el badge, o `layout {}` 0×0) y `wrapContentSize()` tras la
  semántica. (2) `HbBadge` tiene `height(16.dp)` fijo con texto en sp: con letra > 1 la cifra se recorta; mirar
  `heightIn(min = 16.dp)` sin deformar el círculo de una cifra, con captura a `fontScale = 1.5f`.
- F1.5 → F9.2: TalkBack en dispositivo (etiqueta y ayuda fundidas en el campo por `CoreTextField`
  `mergeDescendants`; posible doble lectura del error: `setError` + texto hijo; sin etiqueta visible la
  `contentDescription` puede tapar la ayuda); icono de error de 16 junto a un error de dos líneas al 200 %; casilla y
  Switch no escalan con la letra. Utilidad de capturas con letra grande: `HbFontScale(scale)` en `HbStateSheet.kt`.
- F1.5 → F3.3: `HbCheckbox` recibe la etiqueta como `String`; si «Política de privacidad» es un enlace, hará falta
  `AnnotatedString` o un slot. Robolectric: Tab sin nada enfocado falla en Compose 1.7 («Invalid rect») → poner antes un
  `focusable()` de partida; modo teclado con `LocalInputModeManager.requestInputMode(Keyboard)`. En el Switch de M3 el
  nodo del `testTag` mide la pista (32); la zona de 48 va aparte.
- **F1.6a**: las filas con anillo de foco exterior (`HbListItem`, `HbOptionRow`) llevan `zIndex(1f)` con foco para que
  la fila siguiente no lo tape. Latente: en un `LazyColumn` la fila enfocada se pinta encima de un `stickyHeader`; si se
  junta con una cabecera fija, darle `Modifier.zIndex(2f)` a la cabecera (hoy ninguna pantalla lo hace). Imágenes en
  tests: `HbTestImages` (`ImageLoader` sin red; `Coil.setImageLoader` en `@Before`, `Coil.reset()` en `@After`). Tests
  frame a frame: pintar `android.R.id.content` en un `Bitmap` con `createAndroidComposeRule` (`captureToImage` se agota
  con el reloj parado). Coil es 2.7.0.
- F1.6a → F8: una tarjeta de Ajustes que recorte en redondo corta el anillo de foco exterior de sus filas (lados, arriba
  de la primera, abajo de la última): no recortar las filas (redondear solo fondo y borde) o pintar el anillo por
  dentro. F9.2: el avatar con alto restringido por el padre sale ovalado (`size()`; mirar `requiredSize`); las
  iniciales no escalan con la letra (el círculo tampoco).
- **F1.6b**: `HbPageIndicator` ya está hecho (API de la spec, capturas y Figma); F1.7 solo lo revisa. Visor a sangre:
  desde API 31 el `Dialog` quedaba flotante y bajo la barra de estado → `fitInsetsTypes`/`fitInsetsSides` a 0 y cutout;
  probado en API 35 (también con navegación de 3 botones, F1.10); API 28/29 sin probar: ver «API 28/29» (si queda bajo
  la barra, `FLAG_LAYOUT_NO_LIMITS` por debajo de R). `HbHero` usa `Color.Black` (degradados #000000; `HbPalette.Black`
  es #111111): moverlo a una primitiva si se toca.
- F1.6b → F4: P8a «PRESS / DE BANCA» se parte a mano en el Figma (a todo el ancho cabe en una); F4 decide salto o ancho.
  Las fotos de cada ejercicio del Hero son de F4.2b (GA-ASSETS). La foto de test `test/resources/designsystem/hero_squat.jpg`
  (52 KB, del PDF; foto de stock con una marca visible en los discos) no entra en el APK: **José confirma si se versiona**.
- **F1.10 → e2e**: catálogo con `adb shell am start --activity-clear-task -n com.hitbosss/.MainActivity --ez
  dev_ds_catalog true` (antes, idioma de la app en es-ES si no se ha hecho `emu.py launch`). Ids y uso en
  `04-testing.md` §5. `MainActivity` llama a `HbCatalog.open` dentro de `if (BuildConfig.DEV_HOOKS && …)` justo tras
  `super.onCreate` (sin deeplink, dev login ni permiso de notificaciones). Atrás en el índice cierra la actividad; el
  icono del launcher trae la tarea del catálogo si sigue abierta. Con `cmd uimode night yes` la actividad se recrea y
  el catálogo sigue con su estado.
- F1.10: textos del catálogo como literales (`@file:Suppress("HardCodedStringLiteral")`): R8 los quita con el código
  (comprobado en el dex); en `strings_*.xml` quedarían en el APK de release (sin `shrinkResources`) y lint pediría su
  traducción.
- F1.10: «fotos» del catálogo = `android.resource://<paquete>/<id de ic_brand_app>` (Coil, sin red ni personas) y un
  degradado pintado con tokens para el Hero; `hero_squat.jpg` sigue solo en test.
- F1.10, emulador API 35 (único AVD; **API 28/29 sin probar**): ripple y anillo de foco con teclado real (TAB y DPAD;
  DPAD_CENTER activa) en botón, chip y fila; Dialog (atrás cierra; el velo cierra en Default y no en Destructive),
  hoja (atrás, velo y deslizar cierran) y visor (atrás, X y deslizar cierran): a sangre (velo o fondo detrás de las dos
  barras) e iconos de barra correctos, en claro, en oscuro y con navegación de 3 botones (puesta y devuelta a gestos).
  Toast abajo, sobre la barra de gestos; su acción lo cierra. `emu.py crash` limpio; `uimode` devuelto a `no`.
- F1.10 → F2+ (`HbModalSheet`, F1.7): la ventana de la hoja de M3 pone los iconos de las barras según
  `isSystemInDarkTheme()`, no según `HbTheme`: con el catálogo forzado a Oscuro en un sistema claro, los iconos de la
  barra de estado salen oscuros sobre el velo oscuro (casi no se ven). En la app no pasa mientras el tema siga al
  sistema (A5); si alguna hoja va con tema forzado, llamar a `HbSystemBars()` dentro de su contenido.
- F1.10 → F4+ (`HbModalSheet`, F1.7): sin título ni «Cerrar», el contenido empieza a 12 del borde y la primera opción
  toca el asa. Ninguna spec lo dibuja; si una pantalla usa la hoja así, darle aire arriba.
- F1.10: el visor (`HbProfilePhotoViewer`) sigue sin `devTestTagsAsResourceId()`; en el e2e se busca por texto,
  `--desc Cerrar` o «Foto de …».
- **Tests (F1.10)**: una composición que queda viva al acabar un test (p. ej. `setContent` en una actividad de
  `Robolectric.buildActivity` que no se destruye) deja su `Recomposer` con trabajo pendiente, y los tests de Compose que
  corren después en el mismo JVM fallan con `AppNotIdleException` tras 60 s (pasó con `HbThemeTest` y
  `SavedHitsScreenTest`). Destruir la actividad en `@After` (`controller.pause().stop().destroy()` + `idle()`).
- F2.4 → F4.4 / F6.3 (destino provisional): `NavController.openAppLink` (navigation/AppLinks.kt) lleva AppLink.Profile(username) y AppLink.Hit(hitId) a la pestaña Ranking como un cambio de pestaña (navigateToTab): las otras guardan su pila y Ranking restaura la suya, así que si el usuario ya está en la pestaña Ranking (la última raíz de pestaña de la pila, no el destino actual), no se toca nada: con una pantalla apilada (grabar un Hit, revisar el vídeo, un perfil) ni se pierde lo que hay a medias ni se recrean sus pantallas (cámara, reproductor; antes se restauraban entradas nuevas). Test con `assertSame` en AppNavGraphTest (corregido por el orquestador tras la revisión de la vuelta 2). F6.3 cambia Profile por el perfil ajeno cargado con GET /v2/users/by-username/{username} (exacto, sin minúsculas; USER_NOT_FOUND → «ya no existe») y F4.4 cambia Hit por Ver Hit (GET /v2/hits/{id}; HIT_NOT_FOUND). Solo hay que tocar esa función (y sus tests en AppNavGraphTest).
- F2.4 (provisional, PREGUNTA PARA JOSÉ): enlace de un Hit = https://hitbosss.app/hit/<hitId> (entero > 0). No lo define nadie (ni el Figma, ni el API, ni ranking.md/profile.md) y el Figma comparte un Hit como vídeo (ANI-SH), no como enlace. Pregunta: ¿habrá enlace de Hit? Si no, se borran AppLink.Hit, su rama en AppLink.web y en openAppLink, y sus casos de test (AppLinkTest, AppNavGraphTest), y /hit/<id> pasa a Ranking. Si sí, confirmar el formato con la web e iOS al publicar assetlinks.json (GA-LINKS). No choca con perfiles: un perfil es un solo segmento (un usuario llamado «hit» sigue siendo hitbosss.app/hit).
- F2.4 (revisión, vuelta 1): el perfil del enlace NO exige el formato D14. Hay nombres antiguos fuera de D14 (la 3.x al editar el perfil solo pedía no vacío y ≤ 16; la BBDD no tiene CHECK) y GET /v2/users/by-username los busca tal cual (hitbosss-api userService.js, test con «Old..Name»). Un único segmento ya descodificado es Profile(segmento) exacto si no está en blanco, no es «.» ni «..», no lleva «/» (de %2F), no tiene caracteres de control y mide ≤ 64; decide el API con USER_NOT_FOUND (F6.3). D14 es solo para crear o editar el nombre (F3). Lo demás de hitbosss.app (raíz, /hit/abc, /invita/…, varios segmentos) → Ranking. La primera versión exigía D14 y mandaba esos nombres a Ranking.
- F2.4 (decisión): MainActivity con launchMode singleTop (no singleTask). Con la app abierta en su tarea, un VIEW (adb, Chrome, la notificación de la subida) llega por onNewIntent a la misma instancia: arreglado el fallo de F2.1 (otra MainActivity encima y el enlace lo consumía la de debajo). singleTask se descartó: el icono del lanzador cerraría lo que hubiera encima de MainActivity en la tarea (inicio de sesión de Google, selectores del sistema). Si otra app abre el enlace sin FLAG_ACTIVITY_NEW_TASK, Android crea una instancia en la tarea de esa app (comportamiento estándar; «atrás» vuelve a esa app); la de la tarea propia está parada y no lo toma (recoge con collectAsStateWithLifecycle y el bus lo entrega una sola vez, compareAndSet).
- F2.4: el enlace del intent de arranque solo se publica en un arranque nuevo (savedInstanceState == null) y nunca si el intent viene de Recientes (FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY): antes, girar la pantalla o cambiar el tema volvía a abrir el enlace. onNewIntent ya no hace setIntent (intent sigue siendo el de arranque, que leen el catálogo y el dev login al recrear).
- F2.4: el enlace pendiente vive en memoria del proceso (DeepLinkBus, singleton): sobrevive a recrear la actividad y al reinicio de tarea del dev login (así se prueba P3 en el emulador: enlace en Acceso → dev-login.sh → se abre), pero no a la muerte del proceso (raro: sin sesión y la app en segundo plano mucho rato). Efecto de lado solo de desarrollo: un enlace que llega con el catálogo abierto queda pendiente y se abre al volver a la app.
- F2.4: dónde se abre un enlace = `NavDestination?.opensAppLinks()` (navigation/AppLinks.kt): área Session de `sessionArea()` menos la ficha de competición (CompleteProfile). F3.1/F3.5: una pantalla nueva de alta posterior al inicio de sesión (como la ficha) hay que excluirla ahí; las de Acceso van a `sessionArea()` (ya anotado en F2.3) y con eso basta.
- F2.4: descartar al salir de la sesión = paso de Session a Access visto por el shell (cerrar sesión, sesión caducada, borrar la cuenta y también cancelar la ficha de competición). Del splash a Acceso se conserva (P3). AppLinksEffect avisa al ViewModel con SideEffect (en cada composición), no con LaunchedEffect, para no perder un paso por la app de un frame.
- F2.4: los hitbosss://group|event que aún circulen (comunidad, P2) y cualquier hitbosss:// desconocido abren ahora Ranking (antes no hacían nada). hitbosss://profile/<id> (compartir perfil de la 3.x vía <api>/deeplink/profile/{id}) y hitbosss://savedhits (notificación «Error al subir HIT») siguen hasta F6/F5; la ruta abre UserProfile(id) y SavedHits (este con launchSingleTop).
- F2.4 → GA-LINKS: en el emulador `pm get-app-links com.hitbosss` da «hitbosss.app: 1024» (sin verificar, esperado sin assetlinks.json). Tras publicarlo: `adb shell pm verify-app-links --re-verify com.hitbosss` y comprobar que pasa a «verified». Solo se declara https y hitbosss.app (sin www ni http).
- F2.4 (emulador API 35, API local): con sesión y la app en Perfil, `am start … -d https://hitbosss.app/tester com.hitbosss` → «intent has been delivered to currently running top-most instance» y pasa a Ranking; `hitbosss://savedhits` con la app abierta → HITS guardados, al girar no se repite (atrás vuelve a Ranking); en frío con sesión, https → splash → Ranking, y savedhits → splash → Ranking → HITS guardados (screenrecord a 20 fps: ningún fotograma del splash después de que aparece Ranking); sin sesión (Cerrar sesión desde Ajustes), en caliente y en frío el enlace deja la app en Acceso y, tras dev-login.sh, se abre (savedhits → HITS guardados; https → Ranking). Catálogo con --activity-clear-task sigue abriendo y volviendo. Vuelta 1: https://hitbosss.app/Old..Name en frío y …/Jos%C3%A9 en caliente → Ranking (provisional) sin crash. `emu.py crash` limpio; uimode no; rotación devuelta (accelerometer 1, user_rotation 0).
- F2.4 (lint, --rerun-tasks con lintAnalyzeDebug, en las dos vueltas): 74 errores (= línea base), 104 avisos, 7 sugerencias; en los ficheros de la tarea solo el aviso UnusedAttribute de `localeConfig` (manifiesto, línea 26, de antes). El intent-filter con autoVerify no da avisos.
- F2.4 → F6.3 (revisión): `GET /v2/users/by-username/{username}` con `@Path` sin `encoded = true` (no descodificar dos
  veces; test `marcos%2541` → «marcos%41»). El nombre del enlace admite caracteres invisibles o bidi (U+202E, categoría
  Cf; `isISOControl` no los filtra): si alguna vez se pinta el del enlace y no el del API, limpiarlo. El tope de 64 es de
  la app (el API no tiene `maxLength`). El `intent-filter` coge cualquier ruta de `hitbosss.app`: si la web publica otras
  páginas (privacidad, ayuda), con `assetlinks.json` se abrirían en la app y llevarían a Ranking (revisar en GA-LINKS).
- F2.3 → F4/F6/F7/F8 (errores): `UiError` lleva `offline` (sin respuesta del API: `IOException` sin cuerpo, también un
  tiempo agotado). Pintarlo: a pantalla completa `HbErrorState(error, onRetry, message = …)` (centrado en la zona que le
  den con margen de 16, desplazamiento si no cabe; sin fondo ni insets: los pone la pantalla); `message` = el texto
  propio de la pantalla (RNK-01.5/01.6, LOG-01.A); sin él, el del DS (Sin conexión) o el del error (Algo ha fallado).
  Toast: `val errors = rememberHbErrorToasts()` en la Route y `scope.launch { errors.show(error, onRetry = …, message =
  …) }` (Error; sin conexión siempre «Sin conexión. Revisa tu red e inténtalo de nuevo»; «Reintentar» solo con
  `onRetry`). En línea: `HbErrorAlert(error)`. Están en `designsystem/components/HbUiError.kt` (no son componentes del
  Figma: no van al catálogo).
- F2.3 → todas: `ConnectivityObserver` (`core/network`, `@Singleton`): `isOnline: StateFlow<Boolean>` de la red por
  defecto, conectada solo con `INTERNET` + `VALIDATED` (portal cautivo = sin conexión). No decide qué se pinta (eso es
  `UiError.offline`); sirve para recargar sola una pantalla en «Sin conexión» cuando vuelve la red
  (`isOnline.first { it }` o filtrar el paso a `true`). En tests de ViewModel: `ConnectivityObserver(MutableStateFlow(…))`
  (constructor primario con el `StateFlow`, como `AuthInterceptor`; sin interfaz). Test con `ShadowConnectivityManager`.
  Hoy no lo usa nadie (lo usan F4+). Manifiesto: `ACCESS_NETWORK_STATE` declarado (antes llegaba solo por una librería).
- F2.3 → F3/F8: sesión caducada = `SessionViewModel` (ViewModel de la actividad, `hiltViewModel()` en `AppNavHost`) +
  `SessionExpiryEffect` (`navigation/SessionExpiry.kt`). Dónde está el usuario lo da `NavDestination?.sessionArea()`:
  Launch (espera), Access (Welcome, SignIn, SignUp, RecoverPassword: se ignora, también el 401 sin usuario), Blocking
  (ForceUpdate: no se sale) y Session (todo lo demás, también la ficha). Una ruta nueva de Acceso (F3.1/F3.5) hay que
  añadirla a `sessionArea()`; las de la app no. Varios avisos = uno (tras pedir la salida no se repite hasta salir de la
  app). Con la actividad parada, la sesión se cierra al momento y la salida + Toast esperan a STARTED.
- F2.3: «cachés en memoria» al cerrar sesión: hoy no hay ninguna de la sesión (los repositorios no guardan estado; las
  pantallas y sus ViewModels se van con `leaveMainTo`; Coil y la caché de vídeo no son de la sesión). La fase que añada
  una (F4+) la vacía en `SessionViewModel` y en el cierre de sesión de Ajustes (F8.1). La subida en curso
  (`HitUploadManager`) no se toca: su 401 la deja en Hits guardados.
- F2.3: `leaveMainTo(route)` ahora quita toda la pila (`popUpTo(graph.id) { inclusive = true }`), no solo desde
  `RankingTab`: desde la ficha (sin pestañas en la pila) dejaba la ficha debajo de Acceso. Test en `AppNavGraphTest`.
- F2.3 (error de texto, decisión): una pantalla de Android pinta AUTH_REQUIRED/AUTH_INVALID con el genérico. Un 401
  solo llega a una pantalla si no se pudo renovar el token: si caducó de verdad, el shell ya cierra y lo explica en
  Acceso; si renovar falló por algo pasajero, la sesión sigue y «vuelve a iniciar sesión» sería falso. Se decide en
  `toUiError` (`SESSION_CODES` → genérico, con el mismo `fallbackMessage`), **no** en `apiErrorCopy`: ese mapeo es la
  referencia de textos compartida con iOS y el API (`gen-error-reference.js` saca los pares por regex) y conserva
  «Sesión caducada · Tu sesión ha expirado…» (51 códigos, igual que antes; comprobado replicando la regex). Revisión
  vuelta 1: la primera versión los quitaba del mapeo y la referencia perdía 2 filas.
- F2.3: `AuthInterceptor` (KDoc: con API·P3 solo `config` es público) espera a Firebase como mucho 30 s (`FIREBASE_TOKEN_TIMEOUT_SECONDS`, el mismo de
  `TokenAuthenticator`); antes `Tasks.await` sin tope. Sin token a tiempo, la petición sale sin él y, si el API la
  rechaza, el authenticator renueva. Lo opcional de F0.3 (N 401 = N `getIdToken(true)`, `synchronized`) sigue sin hacer.
- F2.3 (caso raro): si al borrar la cuenta (Ajustes 3.x) otra llamada da 401 entre el `signOut` y la navegación, sale el
  Toast de sesión caducada además de la salida de Ajustes (la pila acaba igual: solo Acceso). F8.1 puede evitarlo.

- F2.3 (emulador API 35): arranque con sesión (el `SessionViewModel` de la actividad se inyecta bien), Perfil → Ajustes →
  Cerrar sesión → Acceso y atrás sale de la app (la pila solo tiene Acceso con el `leaveMainTo` nuevo); arranque en frío
  sin red (`svc wifi/data disable`): entra en la app sin cerrar sesión (el Ranking 3.x pinta su error); red devuelta,
  «Refrescar ranking» carga; `emu.py crash` limpio; `uimode` en `no`. La sesión caducada no se puede provocar sin tocar
  el API: la cubren `SessionViewModelTest` y `SessionExpiryTest`.
- F2.3 (lint, `--rerun-tasks` con `lintAnalyzeDebug`, en las dos vueltas): 74 errores (= línea base), ninguno en los
  ficheros de la tarea.
- F2.3: `HbEmptyStateDefaults.Offline(onRetry, modifier, message = null)`: texto propio de la pantalla (LOG-01.A,
  RNK-01.5); `HbErrorState` usa los dos atajos (capturas sin cambios, `verifyRoborazziDebug`).
- F2.3 (revisión): la referencia generada en el API (`hitbosss-api/.claude/specs/error-codes-reference.md`, «47 con
  copy propio») está desfasada desde antes: el mapeo de Android ya da 51. Regenerarla con `gen-error-reference.js` en el
  repo del API cuando toque (de José). Si iOS 4.0 adopta el mismo criterio de AUTH_*, su `Localizable` seguirá trayendo
  «Sesión caducada»: decidirlo en la pantalla, como Android. `ApiErrorMessagesTest` repite la aserción de AUTH_* en un
  test y en tres líneas sueltas (limpieza menor).
- F2.2 → F3.1: el splash decide igual que antes (config → sesión → `GET /login`; si `/login` falla, a la app, nunca a la
  ficha; test). LOG-01.A (sin conexión la primera vez) es de F3.1: hoy, sin red, `/config` falla (no bloquea) y sin sesión
  va a Acceso; con sesión y `/login` caído, a la app.
- F2.2 → todas: `SplashIntroGate` (singleton) = la animación se ve una vez por proceso: al recrear la actividad o
  volver a abrir la app con el proceso vivo (atrás desde Ranking y abrir) sale la composición final quieta y navega en
  cuanto hay destino (comprobado en el emulador). Tras el dev login (reinicia la tarea) tampoco se repite.
- F2.2 → F3.1/F11: `HbWindowBackdrop(color)` (en `HbWindowLayout.kt`) pinta los lados de la columna de 480 (y detrás de
  las barras laterales) mientras la pantalla que lo llama está compuesta; lo usa el splash. Acceso (LOG-01.2, foto
  oscura a sangre) debería pedir lo mismo al rehacerse.
- F2.2: transición desde Launch en `AppShell`: entra la pantalla nueva con `fadeIn(220)` y el splash se queda entero
  debajo (`ExitTransition.None`): no se ve el fondo del shell entre los dos. Mientras la entrada de Launch siga en
  `navController.visibleEntries` no hay barra ni FAB (entran al acabar el fundido; test en `AppShellTest`). Comprobado
  con `screenrecord` en frío y con el proceso vivo.
- F2.2 → todas: `HbSystemBars(keepOnTop = true)` manda mientras esté compuesta aunque entren otras después (lo usa el
  splash durante su fundido de salida; sin él, mandaba la pantalla de destino en cuanto se componía y los iconos se
  ponían oscuros sobre el splash negro).
- F2.2 (flujo crítico, venía de la 3.x): `LoginRepositoryImpl` trataba un `GET /login` sin `isUserInApi` como «no
  registrado» (`?: false`) y mandaba a la ficha. Ahora es un fallo de `/login`: el arranque entra en la app y el
  inicio de sesión (`ResolvePostLoginUseCase`) se queda en STAY. Test con MockWebServer.
- F2.2: topes de la decisión del arranque (`LaunchViewModel.CONFIG_TIMEOUT` 4 s, `LOGIN_TIMEOUT` 6 s; antes podían
  ser 15 s de conexión + 60 s de lectura por llamada): el tope es un fallo de esa llamada y la cancela.
- F2.2 → F5 (lo anota el orquestador): `MainActivity.requestNotificationsPermission()` pide el permiso al arrancar; B54
  dice pedirlo al publicar.
- F2.2: el reloj del splash usa `MotionDurationScale` 1 (va a 1,7 s aunque el sistema escale las animaciones, p. ej.
  0,5×); solo con escala 0 («Quitar animaciones») no hay animación. El háptico (`CONFIRM` API 30+, `CONTEXT_CLICK`
  antes) no pide permiso y sin vibrador no hace nada (test).
- F2.2: `Theme.Hitbosss` conserva el fondo de ventana `bg/canvas` de F1.1: el splash del sistema se suelta con el primer
  frame de Compose, que ya es el splash. Emulador API 35, arranque en frío grabado con `screenrecord` en claro, en
  oscuro y con «Quitar animaciones»: ningún fotograma blanco entre el lanzador, el splash del sistema y el de Compose.
- F2.2: palabra «HitBosss» sola como `HbBrand.Wordmark` (`ic_brand_wordmark.xml`, de `Brand/Marca/Logo.pdf`, recorte
  41 248 255 38: idéntica a la del splash), en negro para teñir. Se borraron `LaunchScreen.kt` e `im_launch.png` (foto
  3.x con personas, solo la usaba el splash viejo).
- F2.2 (lint): 74 errores (= línea base). Avisos nuevos: `VectorRaster` en `ic_brand_wordmark` (como los demás logos) y
  `GradleDependency` de core-splashscreen (1.2.0 disponible; la versión la fija A3/01-architecture §8).
- (Resuelto en F2.4) F2.2 → F2.4 (revisión): con un deeplink en frío, `LegacyDeepLinks` (`AppNavHost.kt`) navega en mitad del fundido del
  splash: ~200–300 ms el Ranking se desvanece y asoma el splash antes del destino. Arreglo: consumir el enlace cuando
  Launch ya no esté en `visibleEntries`. Los iconos blancos del final del fundido duran ~200–270 ms en el emulador.
- F2.2 → F3.2: `ResolvePostLoginUseCase` (fallo → STAY; `false` → reintento a 1 s → ficha) no tiene test propio.
  `keepOnTop` de `HbSystemBars` se asume constante. En debug el arranque en frío deja ~1,3 s de negro del splash del
  sistema antes del primer frame de Compose. **Medido en release al cerrar F2** (qaRelease, API 35): `TotalTime` 442–662 ms
  (837 el primero tras instalar), ~0,37 s de negro del sistema y ningún fotograma blanco: el negro largo era de debug.
- F2.1 → todas: rutas en `presentation/navigation/Routes.kt`, anidadas en `object Routes` (`Routes.Settings`, `Routes.UserProfile(id)`): sueltas chocaban con `domain.model.UserProfile`. Cada área declara sus destinos en `feature/<área>/<Área>Graph.kt` (`launchGraph`, `authGraph`, `rankingGraph`, `metricsGraph`, `profileGraph`, `hitGraph`, `settingsGraph`); `AppNavHost` solo los compone (`appGraph`, que también usa el test).
- F2.1 → todas: cada pestaña es un grafo anidado (`RankingTab`/`RankingHome`, `ProgressTab`/`ProgressHome`, `ProfileTab`/`ProfileHome`). `navigateToTab` = popUpTo(RankingHome, saveState) + launchSingleTop + restoreState: Ranking siempre en el fondo (atrás desde otra pestaña vuelve a Ranking; desde Ranking sale de la app). La barra solo sale en los destinos que devuelve `NavDestination.mainTab()` (hoy, las 3 raíces): una fase que apile pantallas con barra dentro de una pestaña las añade ahí. Entrar en la app = `navigate(Routes.RankingTab)`; salir (cerrar sesión, F2.3 sesión caducada, borrar cuenta) = `navController.leaveMainTo(ruta)`, que además olvida el estado guardado de las 3 pestañas (si no, la sesión siguiente restauraría pantallas y ViewModels de la anterior).
- F2.1 → F4/F6/F7: los ViewModels de las 3 pestañas de la 3.x viven en la entrada de `RankingHome` (`LegacyMainTab` da ese `LocalViewModelStoreOwner`), como antes en la de `MAIN`: se precargan los 3 y se borran al salir. Al rehacer cada pestaña, quitar su `LegacyMainTab` (y `feature/main/LegacyMainTabs.kt` cuando no quede ninguna; el banner de subida de la 3.x vive ahí hasta F5).
- F2.1 → F5.3: el FAB del shell abre la hoja «Subir hit» de la pantalla de Ranking de la 3.x por `LegacyUploadHitRequests` (pide el FAB, escucha la pantalla; el tutorial 3.x resalta el FAB con sus coordenadas). F5.3 cambia `onUploadHit` por la navegación a «Subir Hit» y borra el puente.
- F2.1 → todas las pantallas 3.x: van envueltas en `LegacyScreen` (siempre en claro con `HitbosssTheme`, fondo Gray100, reserva de la barra de estado que antes ponía la raíz e iconos oscuros; `edgeToEdge` para Launch y Welcome, con iconos claros arriba). Mientras haya una compuesta, el fondo del shell es Gray100 (si no, con el sistema en oscuro el `bg/canvas` se veía a través del fundido de las transiciones; comprobado grabando la pantalla del emulador). Al pasar una pantalla a la 4.0, quitarle `LegacyScreen` y llamar a `HbSystemBars`.
- F2.1: la barra de pestañas baja/sube (desliza + cambia de alto, 300 ms) al entrar/salir de una pantalla a pantalla completa, a la vez que la transición (sin esto aparecía de golpe sobre la pantalla que sale). Transiciones de la 3.x: entre pestañas barrido de 280 ms hacia la elegida; el resto, «push» de 300 ms (Q6 de ds-navigation-feedback sigue abierta).
- F2.1 → F4+: `LocalHbToastHostState` (en `HbToast.kt`) es la cola del `HbToastHost` global del shell: la `Route` de una pantalla hace `LocalHbToastHostState.current.showHbToast(…)`. Sin shell (capturas de una `XScreen`), error: los Toast se piden desde la `Route`, no desde la pantalla pasiva.
- F2.1 → F11: `HbWindow` (raíz, en `MainActivity`) calcula `HbWindowLayout` con `LocalConfiguration.screenWidthDp`/`screenHeightDp` (cortes 600/840/1200; alto compact < 480) y lo da en `LocalHbWindowLayout` (sin `HbWindow`, error). En ≥ 600 dp todo el shell (barra y FAB incluidos) va en una columna de 480 centrada. También aparta el contenido de lo lateral (`safeDrawing` horizontal: barra de 3 botones o recorte en apaisado) descontando lo que ya cae en el margen del centrado: resuelve lo de `HbHeader` (solo aplica `statusBars`). Comprobado en el emulador en apaisado con 3 botones (columna centrada, la barra lateral fuera).
- F2.1 (R8): las rutas `@Serializable` (y `hasRoute(KClass)`) funcionan en `qaRelease` con las keep-rules que ya había (las clases se ofuscan; el nombre serializado va fijo en el serializer generado): recorrido de las 3 pestañas, FAB y su hoja, Ajustes y atrás, y una ruta con argumento (`MetricDetail`), con `crash` limpio. Sin cambios en `proguard-rules.pro`.
- F2.1: `devTestTagsAsResourceId()` se movió a `core/dev/DevTestTags.kt` (el DS ya no importa de `MainActivity.kt`).
- F2.1 (tests): el `NavHost` de navigation-compose 2.8.5 activa su «atrás» un frame después de cambiar la pila (`PredictiveBackHandler` con `LaunchedEffect`): en un test, `waitForIdle()` antes de `onBackPressedDispatcher.onBackPressed()` o la actividad se cierra. Para tests de navegación sin Hilt: `TestNavHostController` + `ComposeNavigator` + `createGraph { appGraph(…) }` (el grafo real sin pintar pantallas) y `AppShell` con contenido de prueba.
- (Resuelto en F2.4: `singleTop`) F2.1 → F2.4 (de la 3.x): `MainActivity` tenía launchMode estándar: un VIEW `hitbosss://…` con la app abierta crea otra instancia encima y el deeplink lo consume la de debajo (aún STARTED cuando se publica en `DeepLinkBus`): la nueva se queda en Ranking y la de debajo navega. En frío funciona. F2.4 debería decidir launchMode/consumo.
- F2.1 → F4.2a (quitar): mientras Ranking sea la de la 3.x, `AppNavHost` sube el FAB 72 dp (`uploadHitModifier = Modifier.padding(bottom = 72.dp).onGloballyPositioned { … }`, comentario «3.x: deja libre la fila «Tú»; se quita en F4.2a») para que no tape la fila «Tú» (`CurrentUserRow`, ≈77 dp, pegada abajo): queda donde iba el FAB de la 3.x (88 sobre la barra). El padding va antes de `onGloballyPositioned`: el tutorial de la 3.x resalta el FAB, no el hueco (comprobado en el emulador). `MainScaffold` y su captura siguen el Figma (16 sobre la barra). En el tutorial de Ranking de la 3.x el FAB queda por encima del velo; sus toques se ignoran mientras dure (como en la 3.x). Los Toast globales salen ~72 dp más arriba en el Ranking 3.x (el padding cuenta en el alto del FAB del `Scaffold`).
- F2.1 (emulador API 35, claro y oscuro, gestos y 3 botones, vertical y apaisado): las 3 pestañas abren y conservan su estado; FAB solo en Ranking (en Powerlifting saca el aviso «no es un ejercicio», en Sentadilla la hoja «Registra tu HIT»); atrás desde Perfil vuelve a Ranking y desde Ranking sale; con el sistema en oscuro las pantallas 3.x se ven en claro con iconos oscuros arriba y la barra de pestañas en oscuro con los iconos de gestos claros; `emu.py crash` limpio; `uimode` en `no`, navegación por gestos y rotación devueltas.
- F3.1 → todas: Routes.Welcome pasa a Routes.Access(offline: Boolean = false) (data class: salir de la sesión = leaveMainTo(Routes.Access()), popUpTo<Routes.Access>, hasRoute(Routes.Access::class)). sessionArea() ya la cuenta como Access (también Access(offline = true)); opensAppLinks() = false por ser Access. LaunchTarget: WELCOME -> ACCESS y nuevo ACCESS_OFFLINE. Los helpers screens() de los tests de navegación cortan también en '?' (la ruta de una data class lleva «?offline={offline}»).
- F3.1 → F3.2/F3.3: AccessViewModel.OFFLINE_ARG = "offline" (nombre de la propiedad de la ruta; test en AppNavGraphTest). «Reintentar» guarda offline=false en el SavedStateHandle (si el proceso muere, no vuelve a «Sin conexión»).
- F3.1: CheckMinimumVersionUseCase (domain/usecase) + VersionCheck {OK, FORCE_UPDATE, OFFLINE}: la versión mínima con tope de 4 s, compartida por el splash (LaunchViewModel) y el «Reintentar» de LOG-01.A. needsForcedUpdate se movió ahí (y su test a CheckMinimumVersionUseCaseTest); LaunchViewModel.CONFIG_TIMEOUT pasa a CheckMinimumVersionUseCase.TIMEOUT. Un error con respuesta (5xx) sigue sin bloquear. Nuevo Throwable.isOffline() en core/network/ApiErrorMessages.kt (el criterio de UiError.offline; toUiError lo usa; apiErrorCopy sin tocar).
- F3.1 → F3.2 (LOG-02.B) y cualquier pantalla con acción principal abajo: Modifier.hbToastAnchor() (designsystem/components/HbToast.kt) = los Toast del shell salen 10 dp encima de ese elemento y con el tema de su pantalla mientras esté compuesto (HbToastAnchors + LocalHbToastAnchors, que da MainScaffold; el host lo suma como un inset más de abajo, así el teclado o la barra mandan si llegan más arriba). LOG-02.B en el Figma deja ~30 dp entre el Toast y «Iniciar sesión» (Toast 654–702, botón 732): F3.2 decide si el ancla va en el botón (10) o 20 dp más arriba. Fuera del shell (capturas sueltas) no hace nada. Tests en HbNoticesTest y AccessScreenTest.
- F3.1: HbText tiene una versión con AnnotatedString (enlaces LinkAnnotation, misma caja de línea y mayúsculas). La nota legal usa AnnotatedString.fromHtml con <a href="terms|privacy"> en el recurso (CDATA): el traductor mueve los enlaces sin tocar código. F3.3 (casillas de términos) puede reutilizarlo.
- F3.1: LegalSheetHost(sheet, onDismiss) (feature/auth/LegalScreens.kt) = la hoja legal de la 3.x sacada de LegalFooter, siempre en claro; la usan Acceso (desde su ViewModel: AccessUiState.legalSheet) y LegalFooter (SignIn/SignUp 3.x). F8.3a la rehace.
- F3.1 (A4): borrados WelcomeScreen.kt, im_onboarding_verify.png, im_onboarding_ranking.png, im_logo_white_horizontal.png (solo los usaba Welcome), welcome_* (5 por idioma) y el parámetro edgeToEdge de LegacyScreen (solo lo usaban Launch y Welcome). auth_create_account y auth_sign_in siguen en strings.xml (los usan también SignIn/SignUp 3.x y la vista previa de HbEmptyState).
- F3.1: medidas de LOG-01.2 contra el Figma (captura con insets 40/16): logo 30 de alto centrado en 44 bajo la barra de estado, botones 676–720 y 728–772, nota 784–812: todo a ±1 dp; la palabra «HitBosss» del vector de marca sale ~2 dp más ancha que en la pantalla (vector de Brand, ficha). LOG-01.A a ±1 dp.

- F3.1 → **F3.fix-1** (fallo de la 3.x, confirmado en `a4-f2-done` por la revisión): la hoja legal se abre con el título y el cuerpo VACÍO, tanto desde la nota de Acceso como desde el pie de Iniciar sesión de la 3.x (emulador API 35; LegalTexts.termsConditions sí tiene texto). Probablemente un único Text enorme dentro de la hoja; logcat no dice nada. Se arregla en F3.fix-1 (la app 3.x publicada tendría el mismo fallo: avisado a José).
- F3.1 (emulador API 35, API local): launch --clear (+ permiso de notificaciones) → splash → Acceso (iconos claros arriba y abajo); «Iniciar sesión» abre la 3.x y atrás vuelve; el enlace «condiciones de uso» abre la hoja; sin red (svc wifi/data disable) en frío → LOG-01.A; «Reintentar» sin red se queda; cmd uimode night yes → LOG-01.A en oscuro (el estado sobrevive a la recreación); red devuelta → «Reintentar» → Acceso en oscuro; emu.py crash limpio; uimode no, red devuelta y sesión de tester (dev-login.sh → Ranking). «Crear cuenta» no se tocó en el emulador (§3.3; la cubre AccessScreenTest). La sesión caducada sobre Acceso no se puede provocar sin tocar el API: AccessScreenTest y la captura sessionExpiredToast.
- F3.1 (lint, --rerun-tasks con lintAnalyzeDebug): 74 errores (= línea base), 104 avisos; ninguno en los ficheros de la tarea. (Una primera versión leía CompositionLocal en onAttach del ancla del Toast: SuspiciousCompositionLocalModifierRead, 76; corregido leyendo al colocarse.)
- F3.1 (revisión): P23 — la propuesta de login.md también hablaba de «sesión sin caché»; con sesión y sin red se entra
  en la app y el Ranking pinta RNK-01.5 (decisión, para José). Durante el fundido Acceso↔SignIn manda la última ancla
  de Toast que entró. Los botones de Acceso reutilizan `auth_create_account`/`auth_sign_in` de `strings.xml` (3.x):
  F3.2/F3.3 los mueven a `strings_auth.xml`.
- F3.2 (fallo de la 3.x publicada): AuthRepositoryImpl usaba Tasks.await, que lanza ExecutionException con la excepción de Firebase dentro: ningún errorCode llegaba a toAuthMessage/toRecoverMessage y TODOS los errores de Firebase (credenciales, correo ya usado, sin red, demasiados intentos, recuperar contraseña) se pintaban con el genérico «Ha ocurrido un problema…». Arreglado con awaitOrThrowCause() (data/repository/AuthRepositoryImpl.kt, test AuthRepositoryImplTest). Efecto en las pantallas 3.x que siguen (Crear cuenta, Recuperar): ahora sí salen sus textos propios (p. ej. «Este correo ya está registrado.», «No existe ninguna cuenta con este correo»); F3.3/F3.5 deciden los de la 4.0 (hueco 7). Mismo fallo en main/develop: si José quiere hotfix de la 3.x, es ese cambio.
- F3.2: PostLoginDestination pasa de enum a sealed (Main, CompleteProfile, Stay(error)) para pintar el error de /login con toUiError(context, fallback = err_verify_account): sin respuesta del API -> Toast «Sin conexión…»; código con texto propio (RATE_LIMITED) -> el suyo; resto (también AUTH_* y /login sin isUserInApi) -> «No se pudo verificar tu cuenta. Inténtalo de nuevo.». SignUpViewModel (3.x) adaptado sin cambiar su comportamiento. ResolvePostLoginUseCaseTest (7): manda la segunda respuesta; solo un false explícito lleva a la ficha.
- F3.2 → F3.3/F3.5: Iniciar sesión deja en SignInScreen.kt piezas privadas que LOG-05/LOG-08 repiten (divisor «o», pie «¿No tienes cuenta? Crear cuenta» con FlowRow y el ajuste de -2 dp): sacarlas a un fichero común al reutilizarlas. auth_email_placeholder ya es genérico. Strings movidos a strings_auth.xml: auth_sign_in y auth_forgot_password (ya no los usa ninguna pantalla 3.x); auth_create_account, auth_email y auth_password siguen en strings.xml (Crear cuenta/Recuperar 3.x).
- F3.2 → F3.3: Google con una cuenta sin ficha va directo a CompleteProfile (como la 3.x); la hoja de términos (LOG-07.3) antes de la ficha la decide F3.3 (Pregunta 19).
- F3.2: «Crear cuenta» del pie sustituye a Iniciar sesión en la pila (popUpTo SignIn inclusive): atrás desde Crear cuenta vuelve a Acceso. Comprobado en el emulador.
- F3.2 → F10.3 (API 26–29): la pantalla aparta el botón y el pie del teclado con WindowInsets.safeDrawing (incluye ime). En el emulador API 35 funciona sin tocar windowSoftInputMode (el botón queda sobre el teclado, sin doble desplazamiento). En API < 30 sin adjustResize puede que el inset del teclado llegue a 0 y la ventana se desplace (el botón quedaría bajo el teclado; no se rompe nada). Comprobar con el AVD de API 28/29.
- F3.2 → F9/F10 (DS): HbButton pinta la etiqueta en una línea (maxLines = 1): con la letra al 200 % el Link «¿Has olvidado tu contraseña?» se corta en «¿HAS OLVIDADO TU» (captura credentialsErrorLargeFont). Decidir si el Link admite varias líneas.
- F3.2: sin autofill (contentType emailAddress/password de la propuesta de login.md): Compose 1.7 (BOM 2024.12.01) no tiene la semántica contentType (llega en 1.8). La 3.x tampoco lo tenía.
- F3.2 (emulador API 35, API local): launch --clear → Acceso → Iniciar sesión: «laser» + contraseña + «Hecho» → Firebase ERROR_INVALID_EMAIL → «El correo o la contraseña no son correctos.» bajo la contraseña (comprueba el arreglo de ExecutionException); teclado: Siguiente pasa a la contraseña y el botón y el pie quedan sobre el teclado; sin red (svc wifi/data disable) → Toast «Sin conexión…» con «Reintentar» ~30 dp sobre el botón; red devuelta → «Reintentar» vuelve a enviar → error de credenciales; «¿Has olvidado…?» → Recuperar 3.x y atrás conserva lo escrito; «Crear cuenta» → Crear cuenta 3.x y atrás → Acceso; uimode night yes → oscuro y lo escrito se conserva; emu.py crash limpio; uimode no, red devuelta y sesión de tester (dev-login.sh → Ranking). No se tocó Google ni se envió nada con un correo con formato válido (§3.3).
- F3.2 (lint, --rerun-tasks con lintDebug): 74 errores (= línea base), 104 avisos; ninguno en los ficheros de la tarea.
- F3.5 → GA-LINKS (José): para que el enlace del correo abra la app hacen falta DOS cosas: (1) publicar https://hitbosss.app/.well-known/assetlinks.json (ya estaba) y (2) en la consola de Firebase (Authentication › Templates › Restablecer contraseña › «Personalizar URL de acción») poner una URL de hitbosss.app (p. ej. https://hitbosss.app/__/auth/action si hitbosss.app se conecta a Firebase Hosting, que sirve ahí la página de Firebase para quien no tenga la app: iOS, ordenador). La app acepta cualquier ruta de hitbosss.app con ?mode=resetPassword&oobCode=…; sin eso, el correo abre la página de Firebase (como en la 3.x) y la parte in-app no se usa. OJO: la URL de acción personalizada vale para todas las plantillas (verificar correo, etc.): esos enlaces (mode=verifyEmail…) abrirían la app en Ranking; la web tendría que atenderlos si se usan. Comprobar tras publicar: `am start -a android.intent.action.VIEW -d "https://hitbosss.app/__/auth/action?mode=resetPassword&oobCode=X"` sin paquete debe abrir la app (no el navegador).
- F3.5: AppLink.ResetPassword(oobCode) no pide sesión: AppLinksViewModel.onLocationChanged(area, inApp, inAccess) lo abre también en Acceso (inAccess = área Access y el splash ya no se ve) y NO se descarta en el paso Session → Access (no es de ninguna sesión: p. ej. llega en la ficha, se cancela la ficha y se abre en Acceso); los demás enlaces siguen esperando a la app y descartándose al salir. Con sesión (enlace pedido desde otro dispositivo) se abre encima de la app. Un enlace nuevo sustituye a la pantalla abierta. toString() de AppLink.ResetPassword y de Routes.NewPassword no llevan el código (no debe ir a logs).
- F3.5: «Crea una nueva contraseña» comprueba el enlace al abrir con AuthRepository.verifyPasswordResetCode (awaitOrThrowCause; devuelve el correo de la cuenta, como hace la página de Firebase de la 3.x): caducado o ya usado → aviso al momento; sin conexión → Toast con «Reintentar» que vuelve a comprobarlo (y si el Toast ya se fue, «Restaurar contraseña» lo comprueba antes de cambiarla). Tras confirmPasswordReset: signOut solo si no hay sesión o currentUser().email es el de la cuenta (sin distinguir mayúsculas); con la sesión de otra cuenta no se toca. Después, Acceso → Iniciar sesión con «Contraseña cambiada» y el correo de la cuenta escrito (openSignInAfterPasswordChange(email) en AuthGraph.kt).
- F3.5: Routes.SignIn pasa de data object a data class SignIn(passwordChanged = false, email = ""), Routes.RecoverPassword a data class RecoverPassword(email = "") y nueva Routes.NewPassword(oobCode) (sessionArea = Access). Nombres que leen los ViewModels: SignInViewModel.PASSWORD_CHANGED_ARG / EMAIL_ARG, RecoverPasswordViewModel.EMAIL_ARG, NewPasswordViewModel.OOB_CODE_ARG (tests en AppNavGraphTest). SignInViewModel recibe SavedStateHandle; «Aceptar» del aviso pone la marca a false (no vuelve a salir al recrear).
- F3.5 → F3.3 (DS): `HbTextField(password = true)` = puntos + ojo (HbIcons.Visibility / VisibilityOff, ic_ms_visibility_o48 y ic_ms_visibility_off_o48; HbIcons pasa a 86) con «Mostrar contraseña» / «Ocultar contraseña» (ds_password_show/hide). El estado es un `remember` del campo: no se guarda en SavedStateHandle ni en el estado de la pantalla (al recrearla vuelve a ocultarse); lo escrito y el cursor no cambian (test). No admite trailingIcon ni visualTransformation propios. Elegido un parámetro y no una variante nueva: las tres pantallas solo necesitan esto y la lógica es del campo. Crear cuenta: `password = true` en los dos campos. El catálogo del DS (CatalogForms) usa ya `password = true` en sus dos contraseñas (antes, un ojo hecho a mano con VisibilityFill y otra sin ojo) y CatalogBrand lista los dos iconos nuevos. HbTextFieldScreenshotTest: login (LOG-02.2) con el ojo y nuevas password (oculta y visible, claro y oscuro); la lámina de iconos (HbIconsScreenshotTest, «Contorno · sin dibujo (P9, P16)») enseña los dos nuevos.
- F3.5: AuthRepository.confirmPasswordReset(code, newPassword) y verifyPasswordResetCode(code) (con awaitOrThrowCause). AuthCommon: toRecoverMessage se borra; nuevos toAuthToastError(context) (sin conexión / demasiados intentos / genérico, a partir de toSignInFailure) y authGenericError(context), que usan Iniciar sesión, Confirma tu correo y Nueva contraseña.
- F3.5 → F3.3: la nueva contraseña solo pasa las reglas de Firebase (hoy mínimo 6, ERROR_WEAK_PASSWORD); login.md propone las de LOG-05.4 (8+, mayúscula y minúscula, número, especial) con su lista. Cuando F3.3 haga la lista de requisitos, aplicarla también aquí (NewPasswordScreen, FIELD_GAP y errores). «Diferente a las anteriores» no se puede comprobar (Firebase no guarda historial, hueco 1): el texto queda como consejo.
- F3.5 (A4): borrados el RecoverPasswordScreen/ViewModel de la 3.x (HitTopBar/HitTextField/HitButton/HitPopup), toRecoverMessage y los strings recover_title, recover_desc, recover_button, recover_sent_title, recover_sent_message, err_recover_no_account, err_recover_missing_email, err_recover_send_failed (es y en; gen-error-reference.js no los lee). err_invalid_email, err_weak_password y auth_passwords_no_match siguen (también los usa Crear cuenta 3.x).
- F3.5: medidas de LOG-08.2 y 08.8 contra el Figma (captura con insets 40/16, sin la línea de la cuenta): título 121–138.5 (Title/L, a 24 de la cabecera), texto a 8, etiqueta a 24 del texto, campo 244–292, segundo campo 348–396 (28 entre los dos, 8 más que en Iniciar sesión), botón 768–812: todo a ±1 dp. LOG-02.4 recapturado con el ojo: solo cambia el icono del campo.
- F3.5: el correo de Firebase sale en el idioma por defecto del proyecto (la app no llama a setLanguageCode/useAppLanguage, como la 3.x). Si José lo quiere en el idioma de la app, es una línea en AuthRepositoryImpl.
- F3.5 (emulador API 35, API local): launch --clear (+ permiso de notificaciones) → Acceso → Iniciar sesión: «laser» → «¿Has olvidado…?» → «Confirma tu correo» con «laser» precargado → «Restaurar contraseña» → Firebase ERROR_INVALID_EMAIL → «El correo no es válido» bajo el campo; sin red (svc wifi/data disable) → Toast «Sin conexión…» con «Reintentar» ~30 dp sobre el botón; red devuelta → «Reintentar» vuelve a enviar; un correo inventado f35-no-existe@example.com → aviso «Revisa tu correo» (Firebase contesta OK sin enviar nada: no hay cuenta) → «Aceptar» → Iniciar sesión con «laser» conservado. Ojo de Iniciar sesión: «•••••••••» → «Mostrar contraseña» → «Prueba123» y la descripción pasa a «Ocultar contraseña». Enlace simulado con `am start -a VIEW -d 'https://hitbosss.app/__/auth/action?mode=resetPassword&oobCode=<falso>' com.hitbosss` (con paquete: sin assetlinks.json no está verificado): con la app en Iniciar sesión → «Crea una nueva contraseña» con el aviso «Enlace caducado» nada más abrir (verifyPasswordResetCode → ERROR_INVALID_ACTION_CODE), sin «Cuenta:»; atrás cierra el aviso; el ojo de cada campo funciona por separado; «Pedir otro enlace» → «Confirma tu correo» (atrás → Iniciar sesión → Acceso); en frío y en oscuro → splash → Acceso → «Crea una nueva contraseña» (atrás → Acceso); con sesión de tester → se abre encima de Ranking y atrás vuelve a Ranking con la sesión. Con un enlace falso no se puede ver «Cuenta: {correo}» ni el camino feliz (cambiar de verdad la contraseña; §3.3): lo cubren NewPasswordViewModelTest, RecoverPasswordScreenTest, las capturas y AppNavGraphTest. logcat solo tiene el código en la línea de adbd (el comando); la app no lo escribe. emu.py crash limpio; uimode no, red activada y sesión de tester.
- F3.5 (lint, --rerun-tasks con lintDebug): 74 errores (= línea base), 104 avisos; ninguno en los ficheros de la tarea. verifyRoborazziDebug OK. 994/994. Capturas regrabadas a propósito en la tarea: SignInScreenshotTest (ojo), HbTextFieldScreenshotTest, HbIconsScreenshotTest y HbCatalogScreenshotTest (formControls y brand).
- «Mostrar contraseña» (el ojo) en todos los campos de contraseña: P7 (login.md) y P16 (ds-forms) CERRADAS. Hecho en Iniciar sesión (F3.2, cambiado en esta tarea) y Nueva contraseña; Crear cuenta (F3.3) lo pone con `password = true`.
- «Crea una nueva contraseña» enseña el correo de la cuenta del enlace (el que devuelve verifyPasswordResetCode): «Cuenta: {correo}» bajo el texto (provisional en el aspecto: GA-DESIGN).
- F3.5, tercera revisión (arreglada por el orquestador, cambios de una línea con test): el hueco reservado de la línea
  «Cuenta» era un texto vacío que TalkBack enfocaba en silencio → `clearAndSetSemantics {}` (test que falla sin él);
  cerrar el aviso de enlace caducado ya no vuelve a reservar la línea (`linkRejected`); el catálogo usa `password = true`
  también en la variante sin etiqueta; «¡Listo!» = «All set!» en los dos avisos. **Regla general (Compose 1.7.6)**: un
  `Text`/`HbText` vacío es un nodo enfocable por TalkBack: cualquier hueco reservado con texto vacío lleva
  `clearAndSetSemantics {}`. El correo de la cuenta viaja en `Routes.SignIn`/`RecoverPassword` (estado guardado; su
  `toString` lo incluye): si algún día se registran rutas, ocultarlo como el `oobCode`. Con un correo largo, la línea
  ocupa 2–3 líneas y los campos aún bajan (la reserva cubre una).
- F3.3: medidas de LOG-05.2/05.3/05.4/05.5 contra el Figma (captura con insets 40/16): campos a 16 de la cabecera; entre un campo y la siguiente etiqueta 16, o 12 si el campo lleva línea de ayuda o error (con el error del correo, el resto baja 24, como el dibujo); la lista de requisitos a 12 del error, líneas de 16 cada 24, a 12 de la confirmación; casillas a 16 de la confirmación y a 32 de paso; divisor a 12 de las casillas y Google a 12 del divisor; botón 732–776 y pie como Iniciar sesión. Todo a ±1 dp salvo la ayuda en dos líneas (ver Contradicciones). LOG-07.3/07.4: la hoja coincide por dentro (asa a 8, título a 38, texto a 68, casillas a 20 del texto, «Continuar» a 20 de las casillas, 24 debajo más la barra del sistema); en Robolectric sale 16 dp más abajo porque la ventana de la hoja no tiene barra de navegación (como HbModalSheetScreenshotTest).
- F3.3 (A4): SignUpScreen/SignUpViewModel de la 3.x sustituidos en el sitio (mismos ficheros y Routes.SignUp). Borrados: LegalFooter (LegalScreens.kt), toAuthMessage y AuthNavEvent (AuthCommon.kt), LabelledDivider (Common.kt), im_icon_google.png, y los strings auth_password_min, auth_continue_google, legal_accept_prefix, legal_and, err_user_not_found, err_wrong_password, err_invalid_credential, err_complete_signup, err_weak_password (es y en; gen-error-reference.js solo lee los de apiErrorCopy, el genérico y el de sin conexión). auth_create_account, auth_email, auth_password, auth_passwords_no_match y auth_confirm_password pasan a strings_auth.xml. legal_privacy_policy y legal_terms siguen en strings.xml (títulos de LegalScreens; legal_terms es también el título de la hoja de términos).
- F3.3 (fallo de la 3.x que no se copia): si /login fallaba tras crear la cuenta, «Crear cuenta» otra vez llamaba de nuevo a createUserWithEmailAndPassword → «Este correo ya está registrado.» con la cuenta propia. Ahora, con la cuenta de Firebase ya creada, «Crear cuenta» (y «Reintentar») solo repiten /login.
- F3.3 → F3.4a: la ficha (CompleteProfile) sigue siendo la 3.x. Google sin ficha pasa por la hoja antes de llegar a ella; el splash no la enseña: si el proceso muere con la hoja abierta y la app se vuelve a abrir en frío (no desde recientes, que sí la restaura: SavedStateHandle), la sesión de Google sigue en Firebase y el splash va a la ficha sin la hoja. Si José quiere cerrarlo del todo, la ficha tendría que pedir los términos cuando la sesión es de Google (no está en el Figma).
- F3.3: piezas comunes de los formularios de acceso sacadas a AuthFormParts.kt (AuthOrDivider, AuthSwitchFooter, AUTH_LINK_TOUCH_INSET, AUTH_TOAST_EXTRA_GAP; lo pedía F3.2); Iniciar sesión las usa sin cambiar un píxel. Validación en AuthValidation.kt (PasswordRequirement, passwordFeedback, showsMismatch, isPlausibleEmail, showsInvalidEmail; test JVM). PasswordRulesField.kt: el campo con la ayuda/error/lista y Modifier.onFocusLost (un Modifier.Node; OJO: con una `data class` como ModifierNodeElement, el detector de Compose de lint se cae con un NullPointerException por el copy() generado: clase normal con equals/hashCode). TermsSheet.kt: TermsConsent, ConsentCheckboxes (enlaces con AnnotatedString.fromHtml, como auth_access_legal) y TermsSheet (HbModalSheet).
- F3.3 (DS): HbCheckbox tiene una sobrecarga con la etiqueta como AnnotatedString (la de String la usa por dentro; el catálogo y las capturas viejas no cambian un píxel, verifyRoborazziDebug OK). Captura nueva HbCheckboxScreenshotTest.link (claro y oscuro).
- F3.3: navegación: Routes.SignUp ya no va en LegacyScreen. «Iniciar sesión» del pie de Crear cuenta sustituye a Crear cuenta en la pila (openSignInInsteadOfSignUp), simétrico al «Crear cuenta» de Iniciar sesión (openSignUpInsteadOfSignIn); atrás vuelve a Acceso (test en AppNavGraphTest).
- F3.3 → F9.2: con teclado físico (o `adb shell input keyevent`), «Siguiente» en un campo de contraseña lleva el foco al ojo (es enfocable en modo teclado) y el keyup del Enter lo pulsa: la contraseña se muestra. Con el teclado en pantalla (modo táctil) el ojo no es enfocable y «Siguiente» pasa al campo siguiente. Pasa igual en Iniciar sesión y Nueva contraseña (HbTextField de F3.5).
- F3.3 (emulador API 35, API local): launch --clear → Acceso → «Crear cuenta» → «laser» y salir → «El correo no es válido»; «Contrasena12» y salir → error y lista (cumple 3, falta el especial); confirmación «Contra» y salir → «Las contraseñas no coinciden»; el botón y el pie quedan sobre el teclado; tocar la casilla de la política la marca; tocar «Términos y condiciones de uso» abre la hoja legal con su texto y no marca la casilla; uimode night yes → oscuro y todo se conserva (el ojo vuelve a ocultar, como F3.5); «Iniciar sesión» → Iniciar sesión, «Crear cuenta» → Crear cuenta, atrás → Acceso; emu.py crash limpio; uimode no, red activa y sesión de tester (dev-login.sh → Ranking). No se marcaron las dos casillas ni se envió nada, ni se tocó Google (§3.3): el envío, Google, la hoja de términos y los errores de Firebase los cubren SignUpViewModelTest (24), SignUpScreenTest (14), AuthValidationTest (12), SignInViewModelTest y las capturas.
- F3.3 (lint, --rerun-tasks con lintAnalyzeDebug + lintDebug): 74 errores (= línea base), 104 avisos, 7 pistas; ninguno en los ficheros de la tarea. verifyRoborazziDebug OK. 1079/1079. Capturas regrabadas a propósito: SignUpScreenshotTest (nueva, 19), RecoverPasswordScreenshotTest (newPassword*: la ayuda y la lista de reglas), SignInScreenshotTest (nuevas googleTerms claro/oscuro) y HbCheckboxScreenshotTest (nuevas link claro/oscuro).
- F3.3 (revisión): **se puede saltar la aceptación de términos con un arranque en frío** (cerrar la app con la hoja
  abierta, o Google + `/login` fallido + salir): el splash ve sesión sin ficha y va a la ficha. Pasado a F3.4a («Hace»:
  guardar la aceptación por uid y enseñar LOG-07.3 sobre 06.2 si falta). Mientras, la nota legal de Acceso lo cubre.
  Con la cuenta de correo ya creada y `/login` fallido, «Crear cuenta»/«Hecho» repiten `/login` de esa cuenta aunque el
  usuario haya cambiado el correo o la contraseña (sin dibujo; caso raro): bloquear los campos mientras haya sesión de
  correo si molesta. Al cerrar la hoja se hace `signOut` sin `clearCredentialState` (de la 3.x: con `autoSelect` puede
  elegir sola la misma cuenta). Las notas de STATUS sobre `HbCheckbox` con `String`, piezas comunes de auth y la hoja de
  Google quedan resueltas por F3.3; Nueva contraseña (F3.5) ya lleva las reglas de LOG-05.4 en vivo.
- F3.6: qué guarda la 3.x en el móvil (main/develop): SharedPreferences hitbosss_tutorial (solo si vio sus tutoriales), las de Firebase Auth (solo con sesión) y files/saved_hits/ (solo con subidas fallidas); nada de versión ni DataStore. Ninguna dice de forma fiable «usó la 3.x». Por eso instalación nueva frente a actualización sale de PackageInfo (firstInstallTime solo se pone al instalar; lastUpdateTime cambia en cada actualización o reinstalación) y se mira una sola vez, en el primer arranque con este código, y se guarda: después cualquier actualización los separa para siempre, también a quien instaló de cero.
- F3.6 (casos límite aceptados): instalada de cero y actualizada por Play antes de abrirla nunca → cuenta como actualización (vería la novedad de la 4.0). «Borrar datos» de la app → vuelve a salir (también pierde la sesión). allowBackup=true sin reglas: en un móvil nuevo con copia restaurada vale lo guardado en la copia (si es de la 3.x, sin la clave, cuenta como instalación nueva).
- F3.6 → F4.2a: conservar WhatsNewRoute(entry) en el destino RankingHome al sustituir la pantalla de la 3.x. Mientras tanto, el tutorial de Ranking de la 3.x (RankingOnboarding) sale debajo del aviso a quien no lo había visto.
- F3.6 (emulador): -Pandroid.injected.version.name no cambia el versionName con AGP 8.13. Para probar como 4.0.0 sin tocar app/build.gradle.kts: un init script de Gradle (androidComponents.onVariants → outputs.versionName = "4.0.0") con `gw -I <script> :app:installDebug`.
- F3.6 (emulador): un atrás pulsado justo al aparecer el diálogo (antes de que su ventana tenga el foco) lo recibe la actividad y la app se va al fondo; el aviso no cuenta como visto y sale en la siguiente apertura. Es del Dialog de Compose en general, no de esta pantalla.
- F3.6 (emulador, API 35, debug como 4.0.0): actualización desde la 3.0.2 sin nada guardado → sale sobre el Ranking; «Aceptar» → seen_version 4.0.0 y la segunda apertura no lo enseña; con seen_version 3.0.2 puesto a mano → sale, cerrar la app sin cerrarlo → vuelve a salir, atrás → vista; instalación nueva (uninstall + install) → seen_version 4.0.0 desde el splash (sin sesión), dev-login → Ranking sin aviso, también tras `adb install -r`; con el permiso de notificaciones delante, el aviso espera y sale al contestarlo. emu.py crash limpio. Vuelto a dejar la build normal (3.0.2), modo claro, red y sesión de tester.
- F3.6 (entorno, orquestador): a las 23:06 (2026-11-18) se reconstruyó la imagen hitbosss-api:local, se levantó la pila localdb y a los ~20 s se bajó con `down -v` (contenedores, red y volumen de la DB local destruidos; `docker events`). No fue este orquestador ni sus agentes; coincide con otra sesión de trabajo en el repo del API. No se ha vuelto a levantar: pregunta a José antes del e2e de F3. La app sigue con sesión; el Ranking de la 3.x enseña su error de carga.
- **Cambios del API entre 2026-11-19 y 2026-11-23** (`feature/4.0-api` hasta `b941096`; ver su CHANGELOG). G2 del API
  cerrado: el contrato v2 es definitivo. Lo que toca a Android, por tarea:
  - Todas las que usen el OpenAPI: regenerar los ejemplos de `openapi-v2/` (SOURCE.md apunta a 4542ecc) antes de sus
    tests de contrato.
  - F4.4/F5 (`HitDetail`): `segments` nunca es `null` (F6.9, migración 0012); en `POST /api/v2/hits` es obligatorio.
  - F5 (subir HIT): `trainingId` opcional para convertir un registro en HIT (F6.7); uno inexistente o ajeno se ignora y
    el HIT se sube.
  - F6 (perfil): `GET /users/{id}/hits` y `/progress` con un id inexistente → `USER_NOT_FOUND` 404 (antes lista vacía).
  - F7 (Progreso): registros v1 con `load` (barra y discos), alta 201 con el registro, `PATCH` con `load` o `weight`
    (F6.7, migración 0011); fotos de progreso privadas con URL firmada (F6.11).
  - F8 (editar perfil): `socialNetworks: "[]"` borra todas las redes (fix v1).
  - Siguen en v1 en la 4.0.0: perfil, alta, `/config`, borrar cuenta y guardar sin vídeo; `/api/v2/me` aplazado.
- **iOS** (`../Hitbosss_iOS`, `develop`, «Feature/715 redesign design system»): tiene su DS 4.0. Solo referencia (en
  el Figma los flujos de iOS y Android están separados; no copiar): puede servir para sacar assets (GA-ASSETS).
- F4.1b → F4.2b/F4.4/F5.3 (cómo usar la tabla): `LevelTable.ranges(sport, exercise, gender, order, unit)` devuelve `LevelRange(level, min, max)` de Élite a Principiante (Principiante sin `min` = «Hasta {max}»; Élite sin `max` = «Desde {min}»). En HitPoints `unit` no cuenta. En lbs, cada máximo es floor(máximo en kg × 2,20462): el test comprueba en toda la tabla que cada peso entero en lbs cae en el rango de su nivel. Un peso con decimales entre dos rangos (59,5 kg, 130,5 lbs) es del nivel de arriba, como en el servidor; con kg pasa lo mismo («Hasta 59» / «60–99»).
- F4.1b → F5.3: `levelFor(Weight, sport, exercise, gender)` pasa a kg el total como el servidor pasa cada parte del desglose (lbs → kg con 4 decimales y luego 2). El servidor convierte barra y discos por separado y luego los suma: con un total en lbs a menos de 0,01 kg de un umbral, el nivel en vivo puede no coincidir con el que guarde el servidor (caso raro; el nivel del Hit publicado sale del servidor). Sin género, el servidor usa los umbrales de hombre (`getLevels`: todo lo que no es `female`): F5.3 tiene que pasar `Gender.Male` cuando el perfil no tenga género.
- F4.1b → F4.4: `HitDetail` no trae el género del dueño del Hit y «Desde {umbral} kg» depende del género (Sentadilla Élite: 170 kg en hombre y 120 kg en mujer). Opciones: `getUser` del dueño (trae `gender`), el género del filtro del ranking de origen, o pedir al API el umbral o el género en `HitDetail` (G9).
- F4.1b: `LevelThresholds.levelOf` compara en la unidad de los umbrales (kg o HP). Para un peso en lbs hay que usar `levelFor`, no los rangos en lbs.
- F4.1b (revisión) → F5.3: el servidor pasa cada segmento de la carga a kg (`round2(lbsToKg(w))`) y suma los ya redondeados (`load.js` `parseLoad`); `levelFor` con el total en lbs puede dar otro nivel justo en un umbral (~0,01 kg): para el nivel en vivo, sumar los segmentos ya convertidos o añadir una sobrecarga con el desglose. La paridad depende de una copia de `getLevels.js` en el test: si el API cambia los umbrales, volver a pegarla.
- F4.1 → F4.2a (cómo usar la paginación): estado = una `RankingWindow`. Al entrar, al cambiar ejercicio, orden, filtros o `q`: `RankingWindow.of(getRankingPage(query, offset = 0))`. Al hacer scroll: `shouldLoadNext(lastVisibleIndex)` → pedir `nextOffset` y `append`; `shouldLoadPrevious(firstVisibleIndex)` → pedir `previousOffset` y `prepend`. Una sola petición en camino (el ViewModel la guarda; la ventana además ignora una página que no sea la que toca, así que una respuesta tardía o repetida no la estropea). Si cambia la query con una página en camino, cancelarla o descartar su resultado (la ventana nueva tiene otro `end` y en el caso raro de coincidir lo aceptaría). «Ver»: `indexOfUser(me.user.id)` → si está, `animateScrollToItem`; si no, `RankingWindow.of(getRankingPage(query, RankingPaging.pageOffsetOf(me.position)))` y luego al índice de tu fila. `key = row.user.id` en la LazyColumn: la ventana no repite usuarios (si el ranking se mueve entre páginas) y con claves Compose mantiene la posición al añadir delante.
- F4.1 → F4.2a/F4.3b: con búsqueda (`q`) los offsets ya no son puestos (`total` cuenta las filas tras `q`; `me` ignora `q`): `pageOffsetOf(me.position)` solo vale sin `q`. Decidir qué hace «Ver» con una búsqueda activa (no está dibujado).
- F4.1: `unit` del ranking: `null` (no se manda) = el `measurement_system` del usuario, que el servidor lee fresco (`userDao.getViewer`, sin la caché de 20 min). La app no tiene hoy una fuente local del sistema de medida (Métricas lo lee de `personalInformation`): el ranking puede ir sin `unit`. Los pesos llegan con su unidad.
- F4.1 (query): `order` siempre; `gender`, `levels`, `ages`, `place` y `q` solo si restringen (Ambos, todos, Global y sin búsqueda no se mandan). `levels` en el orden del Figma (Élite → Principiante: `levels=elite,advanced`) y `ages` de Subjunior a Masters, con las comas sin codificar (`@Query(encoded = true)`, solo nombres del API); `q` recortado, en blanco no se manda, y codificado (`a&b=c d+e` → `q=a%26b%3Dc%20d%2Be`). `summary` no manda `exercise`, `q`, página ni `unit` aunque la `RankingQuery` los traiga.
- F4.1 (nota F0.2 de `PageDto`): `RankingRowDto` tiene todos los campos nullable con valor por defecto. Los anidados comunes (`UserRefDto.id/username`, `WeightDto.value/unit`) siguen obligatorios: en la BBDD son NOT NULL (`username`, `lift_kg`, `wilks_score`); si alguna vez falta uno, cae la página entera al decodificar (entonces, hacerlos tolerantes en `CommonV2Dto`). El mapper descarta (con aviso en el log) las filas sin puesto ≥ 1, sin usuario, con unidad desconocida o sin HitPoints; nivel desconocido → `null` (la fila se queda); en `official`, un HIT con ejercicio desconocido se quita de `hits`. Una fila descartada deja un hueco de puesto (la app no renumera) y no hace repetir la página siguiente: el final de una página sale de `offset + limit` acotado a `total`, no del número de filas leídas.
- F4.1 → F4.4 (H15): las filas de `official` tienen `hitId = null` y `hits` (ejercicio + HIT); abrir `hits.first().hitId`.
- F4.1: el OpenAPI del API ha cambiado desde los ejemplos de `openapi-v2/` (`SOURCE.md`: 4542ecc; ahora 095529d, F5.4 `replaceHitVideo`/`renewUploadUrl`). Los de `getRanking*`/`getRankingSummary*` son idénticos (regenerados en el scratchpad y comparados): no se han regenerado aquí. Que los regenere la tarea que use esas operaciones (F5/F6).
- F4.1: `RankingRepository` conserva la v1 `getRanking(sport, unit)`: la usan `RankingViewModel` (3.x, se va en F4.2a), `StrengthMetricsViewModel` y `ProfileViewModel` (3.x, F6/F7). Se borra con la última de ellas.
- F4.1 (revisión) → F4.2a: `runCatching` del repositorio también atrapa la cancelación: al cambiar de query, cancelar el trabajo de la página en camino y `ensureActive()` tras la llamada (como ProfileSetupViewModel); si no, una respuesta cancelada se pinta como error o una página de la query vieja con el mismo offset entra en la ventana (`RankingWindow` no sabe de la query). Una fila de ejercicio sin `hitId` o una de official que se queda sin `hits` tras el filtrado se mantiene pero no abre Ver Hit: decidir el toque (H15). «Ver» con tu puesto entre las 10 primeras filas de su página pide en seguida la anterior (2 peticiones; aceptable con 50/min). El API local solo tiene 25 competidores en powerlifting y crossfit vacío: varias páginas de 50 solo se prueban con `limit` pequeño. Comprobado contra el API local con sesión (17 GET de solo lectura): la forma cuadra con los DTO, `levels` con la coma codificada o sin codificar da lo mismo, `unit=imperial` llega en `lbs`, una página fuera de rango vuelve vacía con el `total` real.
- Cierre F3 (revisión de fase): sin problemas de código bloqueantes ni importantes. Menores anotados (sin tarea fix): lecturas pequeñas de disco/PackageManager en el hilo principal (`LaunchViewModel` init → `whatsNew.recordInstall()`, `WhatsNewViewModel` init → `pending()`, `ProfileSetupViewModel` init → `termsRepository.isAccepted` y `markSeen()` en el alta); `WhatsNew.kt` depende de `domain.usecase.needsForcedUpdate` (mover la comparación de versiones a domain/model). Queda una sesión de Firebase abierta en Acceso al volver atrás desde el nombre de la ficha (Pregunta 18) o desde Iniciar sesión/Crear cuenta tras un `/login` fallido: no atrapa a nadie (el siguiente arranque decide con esa sesión). El guion e2e/F3.md se corrigió (URL con `&` dentro de `adb shell`, permiso de notificaciones tras `pm clear`, testTags de los campos).
- F3.6 (revisión): `domain/model/WhatsNew.kt` importa `domain.usecase.needsForcedUpdate` (internal del use case de versión mínima): el modelo depende del paquete de use cases; si se toca, mover la comparación de versiones por segmentos a un util de dominio común. `recordInstall()`/`pending()` son síncronas en el hilo principal (SharedPreferences + getPackageInfo, solo la primera vez; pocos ms): anotarlo si se activa StrictMode. Un perfil de trabajo u otro usuario del móvil (firstInstallTime por usuario) podría contar como actualización (aceptado).
- F3.6 → e2e (todas las fases): con versionName ≥ 4.0.0, cada `emu.py launch --clear` en un emulador donde la app ya se actualizó (pm clear borra las preferencias, no los tiempos de instalación) enseñará «Novedades» sobre el Ranking: los guiones tendrán que pulsar «Aceptar» al entrar (o un gancho DEV_HOOKS). Hoy (3.0.2) no sale. El emulador quedó con seen_version=4.0.0 de la prueba.
- F3.6 → F9.1 (Pregunta 21): con las claves nuevas de B16, TUT-01 también saldrá a quien actualiza; hoy «Novedades» iría encima de cualquier overlay: el orden lo decide la tarea de tutoriales.
- F3.4c: contrato de PATCH /api/users/{id}/personal-info (openapi.yaml v1 + userController.updatePersonalInfo): multipart, todo opcional; measurementSystem se guarda tal cual (el controlador no lo valida contra metric/imperial); unit (por defecto metric) solo convierte weight/height; profilePic: image/* (si no, UPLOAD_NOT_IMAGE), ≤ 5 MB (multer → PAYLOAD_TOO_LARGE), se sube a S3 como users/{id}/photos/profilePic.jpg ANTES de tocar la base de datos (si S3 falla, falla todo el PATCH y tampoco se guarda measurementSystem: por eso, tras un fallo de la foto, se sigue con otro PATCH sin ella); respuesta 200 {message, updatedFields, updatedAt, photoUrls{profilePic, coverPic}}; usuario inexistente → Error('User not found') sin código → 500 INTERNAL (backend: debería ser USER_NOT_FOUND). Mandar weight/height en este PATCH llama a updateBodyComposition (otro registro de peso del día): por eso la ficha solo manda measurementSystem.
- F3.4c → backend (GA-G2) — **ARREGLADO en el API el 2026-11-19** (`feature/4.0-api`, commit 035bf1c, tarea F6.4 de su plan; llega a PRO con la 4.0): el DAO createUser (src/models/dao/postgres.js) no inserta measurement_system en app_user aunque userController.createUser lo pasa (measurement_system: unit): el alta deja a todos en metric (el valor por defecto). Es una línea en backend; hasta entonces, si el PATCH no llega (sin foto o siguiendo sin foto, el resultado de ese PATCH no se mira), un usuario imperial se queda en métrico (lo cambia en Ajustes). login.md hueco 4 y «Guardado» punto 2 son correctos (una revisión anterior creyó lo contrario).
- F3.4c: el PATCH reutiliza UserRepository.updateProfile (lo usan también Editar perfil y «Cerca» del ranking: partes de texto text/plain y la foto «{uid}-profile.jpg» image/jpeg); UserRepositoryImplTest es su primer test (MockWebServer con MultipartReader: método, ruta, token, partes, bytes de la foto y errores INTERNAL/PAYLOAD_TOO_LARGE/USERNAME_TAKEN/USER_ALREADY_EXISTS con sus códigos del catálogo del API). El PATCH con foto solo se prueba ahí (contra el API local subiría al bucket real, §3.2).
- F3.4c: muerte del proceso: «alta hecha», «¡Ficha completa!» abierta y «volver al peso tras USERNAME_TAKEN» van en el SavedStateHandle («foto fallida» no: tras recrear, «Continuar» vuelve a intentar con la foto). Si el proceso muere antes de apuntar el alta, la repetición da USER_ALREADY_EXISTS = alta hecha → PATCH. Si la app se CIERRA entre el POST y el PATCH, o con «¡Ficha completa!» abierta (sin estado guardado), la próxima apertura entra en el Ranking (/login ya encuentra al usuario) y la foto preparada se queda en cache/profile_setup hasta la próxima ficha o hasta que el sistema vacíe la caché (no se borra al crear la ficha: tras la muerte del proceso con la cámara abierta, camera.jpg es la foto que está llegando). Cerrada entre el POST y el PATCH, además, measurement_system queda en metric (hallazgo de backend).
- F3.4c: un fallo de la foto se clasifica como pasajero si no hay respuesta HTTP (sin conexión, tiempo agotado), 5xx o 429; todo lo demás se trata como 4xx sin arreglo. Un 401 porque renovar el token falló por la red (TokenRefresh.Unavailable) cuenta como sin arreglo y se sigue sin la foto (se pierde; se pone luego en Editar perfil).
- F3.4c (revisión): la foto local se borra al entrar en la app («Aceptar»), no justo tras el PATCH: la tarjeta bajo «¡Ficha completa!» la sigue enseñando, también al recrear. Sin foto (fallo de la foto, «Continuar» o atrás tras él), se borra al momento y la tarjeta pasa a iniciales con la insignia «+».
- F3.4c (revisión): ProfileSetupWheel tiene `enabled` (por defecto true): deshabilitada no se arrastra, no atiende toques ni el ajuste de TalkBack (queda como deshabilitada) y, si se estaba moviendo, vuelve a lo elegido sin avisar. El ViewModel ignora WeightChanged/WeightUnitChanged guardando y con el alta hecha (el PATCH repetido manda el sistema del alta).
- F3.4c (revisión): «Reintentar» de los Toast de la ficha es la acción RetrySave (antes «Continuar»): solo guarda si sigue en el peso, sin guardar y sin la ficha completa. Arregla lo de F3.4b: un «Reintentar» del alta pulsado tras volver a la altura avanzaba un paso.
- F3.4c → backend (de F3.4b, sigue afectando): weight_kg con toFixed(1) en createUser (165 lb → 164,91 lb al leer) y birthDate = 0 → MISSING_FIELDS. Android no los arregla.
- F3.4c (emulador): no se probó en el emulador (no hay cuenta de Firebase sin ficha, no se crean usuarios §3.3 y el PATCH con foto escribiría en el bucket real §3.2); lo cubren ProfileSetupViewModelTest (50, 17 de guardado), UserRepositoryImplTest (5), ProfilePhotoRepositoryImplTest (+2), CompetitorProfileTest (+1), ProfileSetupScreenTest (+3) y las capturas de 06.13 (claro, oscuro, letra al 200 %).
- F3.4c: sin analítica (sign_up_step / sign_up, A16 bloqueada) ni TUT-01 al entrar (tarea de tutoriales).
- F3.4c (revisiones): el API comprueba `existingUser` antes del insert y del nombre (userController.js:310): repetir un alta hecha da USER_ALREADY_EXISTS, nunca USERNAME_TAKEN por el propio nombre. Si USER_ALREADY_EXISTS viene de una cuenta que ya tenía ficha de verdad, el PATCH le sobrescribe sistema y foto (la spec lo acepta). 401 real (sesión caducada) en la ficha: SessionEvents.expired → SessionViewModel a Acceso; al volver, /login → Ranking. `isPassing()` trata un 408 como definitivo (aviso sin «Reintentar», foto descartada; raro). Con el alta hecha y sin fallo previo (tras la muerte del proceso), atrás descarta la foto sin intentar subirla (decidido).
- F3.4c (revisión 3) → backend (**ARREGLADO en el API, F6.4 de su plan, 2026-11-19**: el alta ya guarda `measurement_system`), **lo más importante de la ficha para GA-G2**: el sistema de medida de un imperial se pierde sin aviso si el último PATCH falla, si la app se cierra del todo entre el POST y el PATCH (la próxima apertura entra directa) o con un 401 real. Los valores guardados son correctos; solo se pierde cómo se muestran (queda en métrico). Arreglo: que el DAO `createUser` inserte `measurement_system` (una línea); entonces el PATCH solo haría falta para la foto.
- F3.4b → F3.4c: `userController.createUser` pasa `measurement_system: unit`, pero el DAO `createUser` (postgres.js:563) no lo inserta: el alta deja a todos en `metric` y el PATCH personal-info con measurementSystem hace falta (login.md hueco 4 es correcto). Ver F3.4c → backend.
- F3.4b → F3.4c: el guardado provisional vive en ProfileSetupViewModel.save() (POST con CompetitorProfile.toCreateUserData, ya con B14 y la fecha en medianoche UTC, mapeo de USERNAME_TAKEN/USER_ALREADY_EXISTS por errorCode y por el texto del API antiguo, como la 3.x). Falta: PATCH personal-info con measurementSystem y la foto (state.photo es la ruta del JPEG preparado), «¡Ficha completa!» (Registered hoy navega directo al Ranking), estado de error del PATCH y sus tests del orden de llamadas.
- F3.4b: el errorBody se lee una vez (toApiError) y el texto sale de toUiError(context, apiError) (sobrecarga de F3.4a): USER_WEIGHT_INVALID y demás ya no caen al genérico como en la 3.x.
- F3.4b: la foto preparada vive en cache/profile_setup/photo-<hora>.jpg (nombre nuevo cada vez para que Coil no pinte la anterior) y la cámara escribe en cache/profile_setup/camera.jpg (nueva ruta en file_paths.xml). Preparar una borra todo lo demás de la carpeta. Si el sistema vacía la caché antes de guardar, la ficha sigue sin foto.
- F3.4b: el FileProvider de androidx guarda en un caché estático la raíz del primer contexto: con Robolectric (una carpeta temporal por test) getUriForFile falla en el segundo test de la clase. No hay test de cameraTarget(); por eso prepare() no lo llama.
- F3.4b: las fotos de género salen del PDF (Flujo 06: hombre en color 1024 × 1536; mujer solo en blanco y negro), reducidas a 525 × 788 JPEG en drawable-nodpi (93 KB las dos); la no elegida se pasa a blanco y negro con un ColorMatrix. Sustituyen a ic_gender_* de la 3.x (borradas).
- F3.4b: la rueda nueva (ProfileSetupWheel, feature/auth) sustituye a WheelPicker (DS viejo, solo la usaba CompleteProfileScreen; borrada). Solo compone las filas visibles y lee el desplazamiento al colocar/pintar. Editar perfil (F8) puede reutilizar la rueda de países y el buscador (settings.md Pregunta 9).
- F3.4b: CountryData.countries usa los nombres del sistema (ICU de la versión de Android): pueden variar un poco entre versiones. CountryData.all (Editar perfil, 3.x) no se ha tocado.
- F3.4b (revisión): el comentario de MetricsViewModel que citaba CompleteProfileViewModel (borrada) apunta ahora a toApiError() de core/network.
- F3.4b (revisión): la cámara, el permiso y el selector se lanzan con launchOrElse (ProfileSetupScreen.kt): sin app que los atienda, ActivityNotFoundException ya no cierra la app (Toast); PhotoLaunchTest lo cubre con checkActivities de Robolectric.
- F3.4b (revisión): la lista de países (~250 nombres + Collator) y la región del móvil se leen en un dispatcher inyectado (@Named(DispatchersModule.DEFAULT_DISPATCHER) = Dispatchers.Default; nuevo core/di/DispatchersModule.kt, para que los tests usen el reloj virtual). El ViewModel sigue llamando a data.local.deviceCountryCodes y a CountryData (presentation) directamente: un repositorio de países pediría mover CountryData a dominio (lo usa también Editar perfil); queda para F8.
- F3.4b (capturas): 06.7 se graba con el estado puesto a mano: el cursor sale al principio de «Fra» (escribiendo va al final) y no hay teclado. El selector de fecha sale sin velo (Robolectric no pinta el dim de la ventana del diálogo).
- F3.4b (emulador): no se probó la ficha en el emulador (hace falta una cuenta de Firebase sin ficha y no se crean usuarios, §3.3); la cubren ProfileSetupViewModelTest (38), ProfileSetupScreenTest (19, 8 nuevos), PhotoLaunchTest (2), CompetitorProfileTest (11), CountryDataTest (4), ProfilePhotoRepositoryImplTest (5) y las capturas (28 nuevas).
- F3.4b (revisión): B14 comprobado contra el API (`userController.createUser`, `unitConversions.js`): métrico manda cm y kg; imperial, pulgadas y libras; mixtos: FT + KG → 180,34 cm con `metric`, CM + LB → 70,87 in con `imperial` (el servidor redondea con toFixed(1); los 2 decimales no pierden nada). Fecha a medianoche UTC en segundos, `countryCode` en mayúsculas. El bug de la 3.x no se repite.
- F3.4b → backend (GA-G2, Android no lo arregla): (a) `createUser` guarda `weight_kg` con toFixed(1): 165 lb → 74,8 kg → se lee 164,91 lb (rompe la ida y vuelta en libras que `unitConversions.js` dice resuelta con 4 decimales). (b) `birthDate = 0` (nacidos el 1970-01-01) da MISSING_FIELDS por `!userData[field]`. — 2026-11-19: (b) ARREGLADO en el API (F6.4 de su plan); (a) sigue como propuesta pendiente de José en el STATUS del API (quitar `toFixed(1)` del alta y `user_metric` a `NUMERIC(8,4)`). Además, la revisión de F6.4 vio que la 3.x Android manda cm/kg con `unit=imperial` en el alta (180 cm → 457,2 cm): fallo de cliente en producción, anotado en el STATUS del API.
- F3.4b → F3.4c: la foto preparada (cache/profile_setup) no se borra al registrarse ni al salir de la ficha: borrarla tras el PATCH y al salir. Tras USERNAME_TAKEN al guardar se vuelve al nombre y se repasan los pasos (Género no tiene «Continuar»: hay que tocar la tarjeta otra vez): propuesta, tras corregir el nombre saltar al peso.
- F3.4b (revisión): selector de unidad 46×20 / 46×40 dp a la vista; Compose 1.7.6 amplía el área táctil a 48 (minimumTouchTargetSize), funciona, pero Accessibility Scanner lo marcaría. Rueda propia: 7 filas compuestas, posición leída al colocar, TalkBack como un control ajustable con stateDescription.
- F3.4b: fotos de género im_gender_*.jpg (525×788, del PDF): a 175×250 dp 1:1 en xxhdpi, en xxxhdpi ×1,33 (algo menos nítidas). Sin marcas comerciales a la vista. La de mujer solo existe en B/N.
- F3.4b (revisión 2/orquestador): al acabar de cargar la lista de países no se recalculaba lo escrito en el buscador
  durante la carga («Sin resultados» hasta la siguiente tecla): arreglado al integrar; tests de eso y de la muerte del
  proceso en el paso del país (ProfileSetupViewModelTest). F3.4c: si la caché se vació, la ruta de `state.photo`
  apunta a un fichero que ya no existe: el PATCH lo comprueba y sigue sin foto. 2 vueltas de revisión.
- F3.4a: el errorBody de un HttpException solo se puede leer una vez: llamar a toApiError() y luego a toUiError() sobre el mismo fallo daba el genérico (la segunda lectura sale vacía). Nueva sobrecarga Throwable.toUiError(context, apiError, fallback) en core/network/ApiErrorMessages.kt (apiErrorCopy sin tocar) + test en UiErrorTest. La 3.x CompleteProfileViewModel tiene el mismo fallo (USERNAME_TAKEN se lee bien, pero cualquier otro error con código propio, p. ej. USER_WEIGHT_INVALID, sale con el genérico): F3.4c rehace ese guardado.
- F3.4a: un BasicTextField de Compose 1.7 mide siempre la altura natural de la fuente (Saira: 56,7 a 36 sp, con el cursor de ese alto) aunque el estilo pida lineHeight 40 y LineHeightStyle(Trim.Both) (probado: no cambia nada). El campo del nombre lo encaja en su línea con un layout propio (fieldLineBox: informa 40, sube la mitad del sobrante y recorta), así texto, cursor (40) y subrayado caen donde el Figma. Válido porque solo admite [A-Za-z0-9._] en mayúsculas (nada sale de la línea); un campo con tildes necesitaría otra solución (F3.4b: buscador de país usa HbSearchField).
- F3.4a → F3.4b: ProfileSetupStepLayout (esqueleto) y CompetitorCard listos para los demás pasos. La tarjeta solo recibe nombre e insignia: F3.4b añade foto (dentro del círculo de 96), bandera (hueco de 22 × 16), país/género (piezas a 8: «—», «·», «—»), valores de Peso/Altura/Edad (Figure/L; hoy «—» en content/disabled), el dato del paso en rojo y la versión compacta (06.8). Medidas de la tarjeta (Flujo 06): contenido a 17 (borde 1 + 16), logo 21 de alto a 12 arriba, avatar de 104 a 13 del borde y 10 bajo la fila superior, nombre a 12 del avatar, filas Peso/Altura/Edad 18 por debajo del avatar, 9 abajo.
- F3.4a → F3.4b/F3.4c: la fase (nombre o pasos 3.x) va en el estado del ViewModel (ProfileSetupPhase, guardada en SavedStateHandle). Al rehacer los pasos, se sustituye ProfileSetupPhase.Legacy por los pasos nuevos y se borran CompleteProfileScreen/ViewModel de la 3.x (y onUsernameTakenShown). USERNAME_TAKEN al guardar ya tiene acción (UsernameTakenOnSave → 06.3).
- F3.4a: con correo, Iniciar sesión de una cuenta sin ficha va directa a la ficha (como antes); si esa cuenta no aceptó los términos en este móvil (creada en la 3.x o en otro móvil), la ficha enseña la hoja una vez. Las aceptaciones viven en SharedPreferences «hitbosss_terms» (clave por uid; entran en la copia de seguridad del sistema como el resto de preferencias).
- F3.4a (emulador): no se probó la ficha en el emulador: llegar a ella exige una cuenta de Firebase sin ficha y no se crean usuarios (§3.3); la cubren ProfileSetupViewModelTest (17), ProfileSetupScreenTest (8) y las capturas.
- F3.4a (lint, --rerun-tasks con lintAnalyzeDebug + lintDebug): 74 errores (= línea base), 102 avisos (antes 104), 7 pistas; ninguno en los ficheros de la tarea. verifyRoborazziDebug OK. Capturas regrabadas a propósito: ProfileSetupScreenshotTest (nueva, 17) y HbIconsScreenshotTest.outlineVariants* (CheckCircle en la lámina; rótulo «… o solo en una pantalla (LOG-06.4)»).
- F3.4a (revisión/orquestador): resuelve el salto de términos en frío de F3.3 (un usuario 3.x sin ficha ni aceptación
  guardada ve la hoja una vez; «Cerrar» cierra sesión y sale a Acceso, sin bloqueo). `/v2/usernames/{u}/availability`
  solo pide token (no que el usuario exista en la DB): se puede comprobar antes de tener ficha. Un carácter rechazado en
  mitad del nombre movía el cursor una posición (la selección del valor rechazado): arreglado al integrar (se queda la
  selección anterior; test en ProfileSetupScreenTest). El error de formato también espera los 400 ms (espera → D14 local
  → API). `TermsRepositoryImpl.isAccepted` se lee en el `init` del ViewModel en el hilo principal (fichero diminuto;
  si pasa a DataStore, `suspend`). `UsernameAvailabilityDto(val available: Boolean)` (F0.2) no es nullable ni tiene
  valor por defecto: si falta el campo sale «no se pudo comprobar», no un cierre; hacerlo tolerante cuando se toque.
- F3.2 (revisión/orquestador): el ID token de Google solo se guarda en `lastAttempt` mientras un «Reintentar» pueda
  usarlo (se borra en `fail` si no hay reintento de inicio de sesión); nunca en `SavedStateHandle` ni en logs.
  `ResolvePostLoginUseCaseTest` cubre las 2×2 combinaciones (lo pendiente de F2.2). Recuperar 3.x podría enseñar «no hay
  cuenta» si Firebase devolviera `USER_NOT_FOUND` (con protección contra enumeración no lo hace): F3.5. Si se gira con el
  selector de Google abierto, cuenta como cancelado. F9.2: TalkBack no anuncia el error de credenciales (sin
  `liveRegion` ni foco). **`windowSoftInputMode="adjustResize"`** no está en `MainActivity`: en API 26–29 el botón
  quedaría bajo el teclado; tarea aparte para toda la app (F9.2/F10.3). `auth_sign_in`/`auth_forgot_password` ya están
  en `strings_auth.xml` (la nota de F3.1 queda superada).
- **F3.fix-1 (fallo de la 3.x publicada)**: `parseMarkdownBold` (`feature/auth/LegalScreens.kt`) usaba el `length` del
  `AnnotatedString.Builder` (0) y no el del texto: las dos hojas legales (condiciones de uso y política de privacidad)
  salían con el cuerpo vacío desde Acceso y desde el pie de Iniciar sesión/Crear cuenta. Idéntico en `main` y `develop`
  (42a0d64): si José quiere un hotfix de la 3.x, es ese cambio (`val source = this`) más el parser de negritas. El parser
  ahora sigue CommonMark como iOS (`**` abre si le sigue no-espacio y cierra si le precede no-espacio): el `**` suelto de
  la política («Datos personales tratados:** ID…», viene del xcstrings de iOS en español; en inglés está bien) queda
  literal y no invierte el resto. **José**: corregir ese `**` en el origen. `LegalSheetTest` (7). Para F8.3a: ni enlaces
  `[texto](url)` ni citas `> `; la hoja expandida queda bajo la barra de estado; `LegalTexts` solo en español; hay tres
  analizadores de negrita casi iguales (`parseMarkdownBold`, `privacyBold`, `boldMarkdown`) y `PrivacyPolicyData.kt`
  duplica la política: dejar uno. Raíz del repo: `fix1.png` de 0 bytes versionado (de agosto), sobra.
- **Cierre de F2 (revisión de fase)**: carrera «enlace en frío + 401 a la vez»: si la sesión caduca durante el splash y
  `/login` falla, el splash entra en Ranking (Session) y enseguida `leaveMainTo(Welcome)` (Access): `AppLinksViewModel`
  ve el paso Session → Access y descarta el enlace aunque el usuario no llegó a ver la app (P3 diría «tras entrar»).
  Impacto hoy pequeño (perfil, Hit y desconocido van a Ranking). Aceptado y anotado; si importa, descartar solo si
  `inApp` llegó a ser `true` desde el último Launch/Access, con test. Tras la muerte del proceso, `rememberNavController`
  restaura la pila sin pasar por el splash (de la 3.x): una sesión caducada se arregla con el primer 401. Lo provisional
  de F2 que hay que quitar está ahora en cada tarea («Quitar lo provisional de F2» en F4.2a, F4.4, F5.3, F6.3, F7.2,
  F10.1). Mapeo de errores compartido con iOS: los mismos 51 pares en `a4-f1-done` y en HEAD.
- **API 28/29 (pendiente con dueño: F10.3)**: solo hay un AVD (API 35). Las ventanas a sangre (`HbDialog`, visor,
  `HbModalSheet`) y `HbSystemBars` no se han probado por debajo de R. En F10.3, crear un AVD API 28 o 29 (lo decide
  José si hace falta instalar la imagen) y recorrer el catálogo (`e2e/F1.md`).
- **Nombres de ejemplo (§3.7, cierre de F1)**: «RAFABRUTO» (del Figma, con la foto de una persona que parece real),
  «andrew-jhonson1903» (alias con año) y «Energym Fit» (posible negocio) se cambiaron por los inventados «TOMAS_REY»,
  «nico-ferrer1990» y «Forja Fit» en código, tests y specs. **RAFABRUTO sigue en el historial local** (21738d0, 8bb03e3,
  31a97a1, 1419439): si José cree que es una persona real, decide antes de cualquier push si se reescribe (movería
  también `a4-f0-done`; el orquestador no reescribe commits). Quedan, de forma genérica y del Figma (mismo origen):
  OWEN_LIFTS (forma de alias, riesgo menor), IKER_SOLA, LUKA_BERG, KUBA_NOWAK, THEO_MARCHAND, NICO_FERRARI, LUCIA_MORA,
  WADE_CARTER; solo en specs PABLO_GIL, JORGE_RUIZ, MARCOS_82. **JOHNLIKKEN65** (Métricas/Fuerza, flujos 15–19): que
  F7.6/F7.7 no lo copie. Propuesta para §3.7 (de José): «todos los usuarios de ejemplo del Figma son inventados salvo
  los que tengan forma de alias real», o listarlos.
- Revisión de fase F1: `HbLineBoxElement` ya es `private class` (todos los `ModifierNodeElement` del DS cumplen la
  regla). `Color.Black` (#000) fuera de `theme/` en la sombra de la medalla (`HbRankingCard`) y en `HbHero`: una
  primitiva en `HbPalette` para los dos. `HbToast`: `hbToastMillis`, `TOAST_SHORT_MS`, `TOAST_LONG_MS` pueden ser
  `private`. **`require` con datos** antes de F4: `HbPageIndicator` (`pageCount in 1..13`) y `HbSegmentedControl`
  (`selectedIndex`) tumban la app en release (el de `HbEmptyState` ya es solo debug); decidir política (solo debug o
  recortar). Previews del DS con strings de la 3.x (`settings_logout*`, `auth_*`, `ranking_search`, `filter_sort_by`,
  `order_lift`, `calculator_lifted_weight`): cambiarlas cuando F3/F4/F8 borren esas claves. `ds-navigation-feedback.md`
  (`HbMainTab`) dice `R.string.tab_*`; el código usa `ds_tab_*`. `HbYourPosition` sin `@param modifier`.
- F1.10 (revisión): `HbEmptyState` toma el ancho de su contenido: la pantalla le pasa `fillMaxWidth()` (o lo centra)
  para que no quede pegado a la izquierda (corregido en el catálogo). `catalogIcons` (`CatalogBrand.kt`) es una copia a
  mano de `HbIcons`: al añadir un icono, añadirlo también (o hacer que `HbCatalogTest` lo compare por reflexión).
  `staging` lleva las clases del catálogo en el dex (sin R8) pero no se puede abrir (`DEV_HOOKS = false`). `MainActivity`
  es `exported`: en debug/lan/qaRelease cualquier app puede abrir el catálogo con el extra (aceptable en desarrollo).
- **e2e con `emu.py`**: tras un `swipe`, esperar ≥ 1 s a que pare el desplazamiento antes de `tap --id` (si no, el
  toque cae donde estaba el nodo); los nodos fuera de pantalla no salen en `ui`.
- F1.9 → F4: `HbLevel` es del DS (no depende de `domain.model.Level`): la pantalla traduce `Level → HbLevel` (mismos
  cinco valores) y `WeightUnit → HbStatsUnit` (KG/LBS); las cifras llegan formateadas (`formatWeightValue`,
  `formatHitPoints` con `hbResourceLocale()`). Mine lo elige la pantalla (`row.user.id == me.user.id`); los demás tipos
  salen de `HbRankingCardType.fromPosition`. Con orden HitPoints la pantalla intercambia cifra principal y secundaria.
- F1.9 → F4: la fila mide 65 (64 + separador) y la última de la lista también lleva separador: con el contenedor de
  borde 1 (RNK-01.1) se juntan dos líneas abajo (decidir en F4: recortar 1 o quitarle el separador). El anillo de foco
  va por fuera con `zIndex`: el contenedor redondeado lo recorta a los lados (igual que Ajustes, F1.6a), y con
  `stickyHeader` (franjas de nivel) hay que dar `zIndex(2f)` a la cabecera.
- F1.9 → F4: toda la fila es un nodo de TalkBack («Puesto 4, OWEN_LIFTS, Reino Unido, Principiante, 190 kilos, 124,1
  HitPoints»; la tuya, «Puesto 16, tú, …»); la foto se abre con el toque o con la acción personalizada «Ver foto de…»
  (sin foto no hay acción, B8). Las filas no aceptan `onClick = null` (siempre abren el Hit, B48).
- F1.9 → F4: `HbYourPosition` incluye su zona (fondo `bg/canvas`, 16 a los lados, 12 arriba; Fija con divisor): la
  pantalla no le pone márgenes. «Ver» lee «Ver tu puesto en la lista» y su nodo (y zona táctil) mide 49,5 × 48 sin
  mover el dibujo (relleno que sale del hueco de la tarjeta). La tarjeta solo es botón si se pasa `onClick` (Q31).
- F1.9: banderas = 201 vector drawables `ic_flag_<iso>` (≈490 KB de XML; ≈230 KB comprimidos en el APK, medido con
  aapt2 + zip) y `icons/HbFlags.kt` (mapa código → recurso). Se regeneran con `python3 -I .claude/tools/flags.py`
  (códigos y posiciones del texto de `Ranking Card/País.pdf`, cada bandera con `pdf2vec.py --precision 2`, corrección
  BH/BS); regenerar da los mismos XML byte a byte. El selector de país de la 3.x ofrece todos los ISO (≈249): ≈50
  códigos no tienen bandera en el Figma (p. ej. XK) y se pintan solo con el código. `HbFlags.normalize` acepta
  minúsculas y espacios (el API recorta `country_code`).
- F1.9: `pdf2vec.py` ampliado (necesario para las banderas): opacidad de relleno (`/ca` → `fillAlpha`), máscaras
  suaves de Figma (`/SMask` → `clip-path`, anidadas como los grupos de PDF), curvas `v`/`y` (con `h` volviendo al
  inicio del subtrayecto) y `--precision`. Una máscara que sobresale del recorte por todos los lados (el marco de la
  hoja) se ignora: regenerar la marca da los mismos XML byte a byte (8 recortes de F1.2/F1.3). `foundations.md`
  Anexo A actualizado (copia y opciones). Las cabeceras XML no llevan «--» literal (un comentario XML no puede
  contenerlo): dicen «pdf2vec.py, precisión 2» y el comando de `flags.py`.
- F1.9: lint VectorPath ×2 nuevos (avisos) en `ic_flag_sa` (caligrafía, path de 15,5 k caracteres) e `ic_flag_lk`
  (león, 9,4 k): con `--precision 1` siguen muy por encima del límite (12,4 k y 7,5 k frente a 800), así que se
  quedan a 2. A 11 × 8 el vector se rasteriza una vez y se cachea.
- F1.9: `HbFlag` con solo ancho no escala (el pintor del vector mantiene su alto): para agrandarla, `size(w, h)`.
- F1.9 → F9.2: el puesto (medalla y número) no crece con la letra del sistema (como las iniciales). Al 200 % el nivel
  de la fila se corta con «…» y el nombre largo también; «Tu posición» pasa título y cifras a dos líneas.
- F1.9: los cinco componentes están en el catálogo (F1.10).
- F1.9 (orquestador, tras la revisión): `flags.py` muestra el stderr de `pdf2vec.py` (un degradado sustituido por gris
  no pasa en silencio) y usa `sys.executable`. No borra `ic_flag_*` que sobren si un Figma futuro trae menos códigos:
  limpiarlos a mano. La abreviatura inglesa de Noob es «NOV»: confirmar con el Figma en inglés (GA-COPY).
- **F1.8b → F1.3 (corrige el hallazgo «HbSpinnerIndicator aún no respeta Quitar animaciones»)**: sí lo respetaba. La
  transición infinita de Compose 1.7.6 (`InfiniteTransition.run`) con `MotionDurationScale` = 0 salta al final
  (`skipToEnd`) y espera sin pedir frames a que la escala vuelva: el giro acaba en 360° = la postura de reposo. Ahora lo
  cubren tests (`HbStatesTest`): suelto, en 60 frames seguidos y dentro de `HbButton(loading)`. El brillo del Skeleton
  usa lo mismo: al final del barrido la banda ya está fuera. Cualquier animación infinita nueva que deba quedarse quieta
  con «Quitar animaciones» debe tener el valor final (y el inicial) en una postura de reposo razonable.
- F1.8b: `CompositingStrategy.Offscreen` (y `graphicsLayer` sin alfa) no crea capa cuando la vista se pinta en un
  `Canvas` sin aceleración (`RenderNodeLayer.drawLayer` solo hace `saveLayer` si alfa < 1): un `BlendMode` que dependa de
  la capa (SrcAtop, DstIn…) se aplica a toda la ventana en los tests que pintan la raíz en un `Bitmap`. `hbShimmer` usa
  un `saveLayer` explícito (vale en los dos caminos); hacer igual en cualquier efecto con `BlendMode`.
- F1.8b: tests con el reloj parado y un estado leído fuera de la composición (lambda de `HbProgressBar`, `snapshotFlow`):
  el cambio llega al flujo cuando se entregan las notificaciones del snapshot global (`compose.waitForIdle()`), no con
  `advanceTimeBy`. Secuencia: cambiar el estado → `waitForIdle()` → avanzar el reloj.
- F1.8b → todas las capturas de animaciones infinitas: `captureFrozenSheet(width, height, atMillis) { … }` en
  `HbStateSheet.kt` (con `createAndroidComposeRule(effectContext = MotionDurationScale)`): reloj parado, raíz pintada en
  un `Bitmap`, recorte al lienzo y `Bitmap.captureRoboImage()` con el nombre del test. Es pintado sin aceleración: no se
  ha probado con sombras (las de `hbElevation` pueden no salir como con `captureRoboImage`).
- F1.8b → F4/F6/F7 (pantallas con listas cargando): cada `HbSkeleton` anuncia «Cargando»; una lista de N filas se lee N
  veces salvo que la pantalla las meta en un contenedor con `Modifier.clearAndSetSemantics { contentDescription = … }`
  (borra la semántica de las filas). `HbSkeleton` ocupa todo el ancho del padre (el margen de 16 lo pone la pantalla; el
  Hero, a sangre). Varios Skeleton compuestos a la vez brillan sincronizados; si tienen anchos distintos la banda no va
  alineada entre ellos (cada uno recorre su ancho: el Hero va 3,7 dp por detrás de la fila en la captura).
- F1.8b → F2.1/F4 (sustituir `ErrorConnectionView`): `HbEmptyStateDefaults.Offline(onRetry)` y `.Error(message, onRetry)`
  traen los textos del DS; el resto de textos (Vacío, Primero, Sin resultados, Permiso, Invitado) los pasa cada pantalla.
  El bloque no se desplaza ni se centra solo: la pantalla lo centra y, si puede no caber (pantallas bajas, letra grande),
  lo mete en un desplazamiento (no lleva `verticalScroll` propio para poder ir dentro de una lista).
  `ErrorConnectionView` no se ha tocado (A4: se borra con su área o en F10).
- F1.8b → F5 (banner de subida): `HbProgressBar(progress = { … })` lee el valor en la fase de dibujo (no recompone en
  cada cambio de progreso) y anuncia el porcentaje del valor real con `ds_percent` («25 %»); en RTL rellena desde la
  derecha.
- F1.8b → F1.2 (icono): `videocam_off` relleno sale ~1 dp más abajo y a la izquierda que en el Figma dentro del emblema
  de 32 (el glifo opsz 24 no está centrado en su caja; el del Figma, sí). Revisar al tocar iconos (¿otra variante de
  `symbols.py`?).
- F1.8b → F9.2: el emblema, el fantasma y los botones del Empty State (262, una línea) no crecen con la letra; al 200 %
  el título y el mensaje se reparten en más líneas (captura `largeFontLight`) y una etiqueta de botón larga se cortaría
  (limitación de `HbButton`, F1.8a). El Spinner apretado por su padre encoge como círculo centrado (antes se volvía un
  óvalo; test).
- F1.8b: los cuatro componentes están en el catálogo (F1.10).
- F1.8b (orquestador, tras la revisión): `HbProgressBar` trata un progreso NaN como 0 (`ProgressBarRangeInfo` y
  `roundToInt` lanzan con NaN; p. ej. bytes/total con total = 0 en F5; test). El `require` de acción de `HbEmptyState`
  (Error/Sin conexión) solo corre en debug: en release una pantalla de error sin acción se pinta sin botón.
- F1.8b → F2+: el aro de la lupa del fantasma (`HbEmptyGhost`) es siempre `bg/canvas`: sobre una hoja o `bg/surface`
  se vería el aro (#111111 sobre #1C1C1C en oscuro). Añadir un parámetro de color si una pantalla lo pone ahí. Con
  muchos Skeletons en una lista, valorar un solo `hbShimmer` en el contenedor con `HbSkeletonBlock` sueltos (una capa,
  banda sincronizada).
- F1.8a → todos: `HbIconButton(contentColor)` (nuevo, por defecto el del tipo) para iconos de otro color que su tipo
  (aspa del Alert); deshabilitado sigue en `content/disabled`. `Modifier.hbShadow(level, shape)` (internal, HbDimens)
  da solo la sombra de Raised/Floating para superficies que no son `bg/surface` (Toast); `hbElevation` la usa.
- F1.8a → F2.1: `HbToastHost` va anclado abajo: en el hueco `snackbarHost` del `Scaffold` (este lo pone encima de la
  barra y del FAB) o alineado abajo en una caja a pantalla completa. De sus `windowInsets` (por defecto `safeDrawing`
  abajo y a los lados) aplica de cada lado solo la parte que llega más adentro que su borde: con la barra de pestañas
  debajo no vuelve a sumar la barra del sistema; con el teclado abierto sube por encima; en apaisado no se aparta dos
  veces de la barra lateral de 3 botones (tests con Scaffold + HbNavigationBar y en 480 × 320). Dentro del `Scaffold`,
  en apaisado, el margen del otro lado sale de 40 y no de 16: M3 centra el hueco del snackbar en todo el ancho y luego
  lo corre el inset izquierdo. Para capturas, `SnackbarDuration.Indefinite` (el host no lo quita). El `liveRegion`
  educado lo pone el `SnackbarHost` de M3 (test). Cola: uno a la vez y el plazo de cada uno cuenta desde que aparece;
  un doble toque en la acción da un solo `ActionPerformed` (tests).
- F1.8a: `DialogButtons` coloca con `placeRelative` (RTL).
- F1.8a: `HbEdgeToEdgeDialogWindow()` (internal, HbSystemBars.kt) pone a sangre y sin velo del sistema la ventana de un
  `Dialog`; la usan `HbDialog` y el visor de F1.6b (que sigue poniendo sus iconos claros; capturas sin cambios). Lo que
  salga de probar API 28/29 (`FLAG_LAYOUT_NO_LIMITS`) va solo ahí. Los iconos de barra del diálogo siguen el
  tema (`HbSystemBars` en su ventana) y sus testTags salen como resource-id (`devTestTagsAsResourceId`, test). Atrás y
  tocar el velo: comprobados en el emulador (F1.10).
- F1.8a → todas las capturas de letra grande: `HbFontScale` (HbStateSheet.kt) no llega a otra ventana (`Dialog`,
  `ModalBottomSheet`, `Popup`): su `AndroidComposeView` vuelve a fijar `LocalDensity` y sale a escala 1. Para ellas,
  `@Config(qualifiers = …, fontScale = 2f)` (ya lo usaba el visor de F1.6b, que sí sale al 200 % y se adapta). La
  captura de F1.8a que lo hacía mal está corregida; `HbModalSheetScreenshotTest` (F1.7) no tiene captura de letra
  grande.
- F1.8a: tests con «Quitar animaciones»: `createAndroidComposeRule(effectContext = MotionDurationScale)` con
  `scaleFactor` mutable, reloj parado y la ventana del diálogo pintada en un `Bitmap` (HbNoticesTest).
- F1.8a: un Alert de solo título mide 44 (hueco de icono de 20 + 12 + 12), no 40.
- F1.8a → F9.2: Toast con letra al 200 %: la acción (una línea, sin cortar) estrecha el mensaje a una columna; valorar
  pasar la acción debajo con letra grande. Iconos del Alert y del Toast no escalan; en el Alert con letra grande el
  icono y el aspa quedan arriba y ya no se alinean con la primera línea. Dialog: con letra grande título y mensaje se
  desplazan y los botones se apilan (hecho en F1.8a); revisar en dispositivo. `HbButton` es de una línea y corta sin
  «…» lo que no cabe: cualquier otro sitio con dos botones en fila al 50 % (formularios, hojas) tendrá el mismo problema.
- **F1.7**: `HbModalSheet` expone el `SheetState` de M3 (experimental en el BOM actual): quien la llama necesita
  `@OptIn(ExperimentalMaterial3Api::class)` (como la spec). La ventana de la hoja de M3 1.3.1 ya va a sangre (tema no
  flotante, recorte `always`, `decorFitsSystemWindows = false`, iconos según `isSystemInDarkTheme`): no hace falta lo
  del visor; comprobado en API 35 (F1.10); API 28/29, ver «API 28/29». Su contenido aplica `devTestTagsAsResourceId()`; el visor de
  F1.6b (`Dialog`) no lo aplica. Robolectric sí pinta el velo de la hoja.
- F1.7 → F2.1: `HbSystemBars` guarda una pila por ventana (manda la última que entra; al salir vuelve la anterior y,
  vacía, lo que había antes): cada pantalla 4.0 lo llama; las de la 3.x siguen con el `LaunchedEffect(fullBleed)` de
  `AppNavHost`. `HbNavigationBar` usa `NavigationBarDefaults.windowInsets` y no consume insets.
- F1.7 → F2.1: mientras convivan, el `LaunchedEffect(fullBleed)` de `AppNavHost` corre después del `DisposableEffect`
  de `HbSystemBars` y puede pisar su estilo y la «foto inicial» que restaura: al pasar una pantalla a la 4.0, quitarle
  los iconos forzados. Launch y Welcome (oscuras, a sangre) tendrán que llamar a `HbSystemBars(Light)`. `HbHeader` solo
  aplica `statusBars`: en horizontal con la barra de 3 botones al lado, las acciones quedarían debajo
  (`systemBars.only(Top + Horizontal)` o relleno de la pantalla; F2.1/F11). `devTestTagsAsResourceId()` vive en
  `MainActivity.kt` y lo importa el DS: valorar moverlo a `core/`. `HbModalSheet`: quien la usa la quita de la
  composición en el primer `onDismissRequest` (un segundo toque con la hoja oculta pero compuesta lo repetiría); atrás
  del sistema y tocar el velo (de M3): comprobados en el emulador (F1.10).
- F1.7 → F4: el bloque de la Compact es a la vez encabezado y botón («…, encabezado, botón» en TalkBack).
  `HbHeader(onTitleClickLabel)` trae por defecto «ver todos los ejercicios» (de Ranking): otra pantalla que use la
  Compact pulsable pasa su propia etiqueta.
- F1.7 → F4: RNK-05.5 dibuja bajo la Compact un campo enfocado rectangular (radio 12, borde blanco); `HbSearchField`
  (F1.5) es la píldora del DS. Decidir en F4.
- F1.7 → F9.2: la etiqueta de la pestaña crece con la letra y M3 centra el contenido en los 80: la píldora sube y el
  anillo de foco (caja fija de 64 arriba) deja de rodearla; títulos del Header en una línea con «…»; la Compact crece
  (alto mínimo 56); el título de la hoja admite 2 líneas.
- F1.6b → F9.2: el Hero mide siempre 200 y con letra al 200 % y título en 2 líneas choca con el pie; la Ficha parte
  palabras al 200 % y la leyenda corta nombres sin elipsis («POWER»; al 130 % caben); `HbStat` corta la cifra con poco
  ancho; «Ver todos» se toca en 48 pero su nodo de accesibilidad mide 36.
- **Build**: no lanzar nunca dos `gw` a la vez sobre el proyecto (compartir `build/` deja clases a medias: una vez faltó
  `HitbosssApp_GeneratedInjector` y 341 tests dieron `NoClassDefFoundError`). Preferir `--rerun` en la tarea concreta a
  `--rerun-tasks`; si vuelve a pasar, `:app:clean` antes de los tests.
- F1.4 → F6: `filter_list` no está en `HbIcons` (PRF-01.7; la captura usa `List`); PRF-01.3 dice «≈40» pero el Figma
  usa el botón S (32). F1.7: el badge del Header (`ds-navigation-feedback.md`, +14/−10 del centro del icono) difiere ~2
  dp de la regla de PRF-01.7; `HbIconButton(badgeRingColor = …)` ya existe para fondos que no sean `bg/canvas`.
- **Roborazzi y caché de Gradle**: `app/src/test/screenshots/` cuenta como salida de `testDebugUnitTest`; si la tarea
  sale de la caché, se restauran las capturas de esa ejecución. Un `verify` OK no prueba que no haya cambios visuales
  entre vueltas si se han vuelto a grabar: comparar contra las capturas guardadas aparte o con `--rerun`.
- **Navigation**: `NavController.currentBackStack` es API restringida (lint RestrictedApi). Para saber la pestaña
  actual, `getBackStackEntry<Routes.ProgressHome|ProfileHome>()` (Ranking siempre al fondo).
- **Lint**: mirar el resultado de `lintAnalyzeDebug` de esa ejecución (`--rerun-tasks`), no un `lint-results-debug.txt`
  viejo: un fallo interno del análisis no cambia el recuento.
- `figma_ref.py compare/zoom` renderiza solo la zona (~5 s / ~1 s; antes, minutos) y escribe en `build/figma-check/`.
- F4.2a → F4.2b: tras «Ver», en el padding superior de 16 dp de la `LazyColumn` asoma un trozo de la fila anterior (`RankingScreen.kt` ~331): compensar con `scrollOffset` = −`HbSpacing.md` o quitar el padding con la lista desplazada, junto con la zona fija. **Resuelto en F4.2b**: el aire de arriba es un elemento de la lista, no `contentPadding`.
- F4.2a → F4.2b/e2e F4: al sustituir la ventana por la página de tu puesto puede llegar un `ListScrolled(first = 0)` antes del `scrollRequest` y pedir la página anterior sin que nadie suba (una petición de más, H19). Arreglo: ignorar `ListScrolled` con un `scrollRequest` pendiente. Comprobar en el e2e. **Resuelto en F4.2b** (`onScrolled` ignora el scroll con `scrollRequest` pendiente; test del ViewModel); falta verlo en el e2e.
- F4.2b: en Robolectric el toque inyectado no llega a la ventana de la hoja «Todos los ejercicios» (sí la acción de TalkBack, que usa el test); en el e2e, comprobar el toque real. Las páginas vecinas del carrusel se componen (`beyondViewportPageCount = 1`) y sus fotos se decodifican con `painterResource` (≈1170×600): vigilar tirones al deslizar en el e2e.
- F4.2a: se pierde frente a la 3.x el `refreshIfStale` al volver a la pestaña (queda pull-to-refresh y `RefreshCoordinator`) y el banner «Subiendo HIT…» en Ranking hasta F5. `RankingOnboarding.kt` queda sin uso (lo borra F9.1, que lo toma de referencia); `RankingLocationService.kt` se conserva para F4.3b; `levelStyle`/`countryFlag` siguen en `RankingLevel.kt` (Perfil, Métricas, Hit); `VideoPlayer.kt` (antes UserDetailModal) lo sustituye F4.4. Lupa, chips, «Ver todos» y tocar fila son acciones sin efecto hasta F4.3b/F4.3a/F4.2b/F4.4; el texto del chip activo es de F4.3a (Q7).
- F4.2b (revisión) → e2e F4: comprobar en el emulador «Ver» con género (`scrollToItem(index, -40dp)` deja tu fila bajo la franja pegada; sin test), el toque real en la hoja «Todos los ejercicios» (en Robolectric el test usa la acción de TalkBack) y si hay tirones al deslizar el carrusel (`painterResource` de las fotos vecinas). Niveles libres no monótonos: arreglado al integrar (cada nivel libre una vez; test). Pendiente menor: `scrolledFurther` y `myRow` de `RankingScreenshotTest` dan la misma imagen (se puede mover a 05.4). Si `/summary` falla y hay filtros, `competitorCounts` queda vacío y el hero vuelve al skeleton a mitad del gesto (cosmético).
- F4.3a: «Sin resultados» solo con un filtro real (género, nivel, edad, lugar); con solo el orden sale «Todavía no hay Hits». Marcar todas las opciones no se normaliza a «Todos» (el servidor puede excluir usuarios sin edad). `HbOptionRow(multiple = true)` → rol Checkbox. F4.3b: añadir Nacional/Actual en `chipText` y `activeFiltersText`. Menores de la revisión: `levelRanges` (RankingFilterSheets.kt ~165) duplica la elección de unidad de `RankingListEntries` (sacar común si se toca); el chip activo no dice a TalkBack de qué filtro es (HbChip sin `contentDescription`: tarea de DS). e2e F4: tocar de verdad cada hoja; cerrar Nivel/Edad con «Cerrar», velo, deslizar y atrás aplica lo marcado; Orden/Género cierran una vez y no piden dos veces.
- F4.3b: país de Nacional desde v1 `getUserProfile` (pasar a v2 cuando entre `getUser`, F6). «Actual»: permiso aproximado; la ubicación se guarda cada vez (Q35) por v1 `PATCH personal-info` solo con latitud/longitud (no toca S3; el API redondea a 2 decimales); sin poder leerla pide `near` igual con la guardada; `RANK_NEAR_NO_LOCATION` → aviso y vuelta al lugar anterior. Arreglado al integrar: cambiar filtro o ejercicio mientras se lee/guarda la ubicación cancela el «Actual» a medias (test). e2e F4: diálogo real del permiso (concedido/denegado), atrás con la búsqueda abierta, teclado y foco, PATCH real contra el API local (solo `user_address` local), `RANK_NEAR_NO_LOCATION` real y ritmo de peticiones al escribir (H19).
- F4.4: género del dueño para «Desde {n} kg» con `GET /v2/users/{id}` tras el Hit (una petición más por Ver Hit; si falla, sin umbral; sin género, umbrales de hombre como el servidor) → pedir a backend el género o el umbral en `HitDetail` (G9). Hits antiguos: el OpenAPI (321e951) da `segments` `{0,s,s}` en los de la 3.x, así que Ver Hit ya empieza en el levantamiento; con `{0,0,0}`, desde 0 y sin etiqueta (B50/H9 casi resueltos por el API). `reportHit` v1 borrada; `ReportRequestDto`/`ReportDialog` siguen solo para `reportUser` del perfil 3.x (hasta F6.3). Pantallas 3.x (Perfil, Hits ocultos, Métricas, Fuerza) navegan a Ver Hit (se borró `HitVideoDialog`). `HitActionsViewModel`, `HitVideoData`, `ExportingOverlay`, `HitVideoBranding` quedan sin uso como referencia: F6.6 los reutiliza o los borra (no deben llegar a F10). `CheckWeightSheet` pinta el `apiName` crudo de un `LoadType.Other` desconocido. «Ver perfil» y el avatar no navegan hasta F6.3. Arreglado al integrar: zona táctil de las acciones a 48 dp de alto. e2e F4: reproducir un vídeo real, que no quede audio de fondo al salir, y el enlace de Hit.
- F4.5: tocar la foto de una fila abre `HbProfilePhotoViewer` (solo con foto, B8) con «ES · Élite · #1 en Sentadilla» (en official, la disciplina: confirmar para Crossfit; puesto sin separador de miles). «Ver perfil» del visor se ve y no hace nada hasta F6.3 (`RankingAction.ViewProfile`, la fila está en `state.photo`). La tarjeta «Tu posición» sigue sin toque (Q31 abierta; si abre `me.hitId` es una línea). El avatar de Ver Hit no cambia (B48 → F6.3). e2e F4: toque real en la foto de la primera y la última fila (recorte con esquinas), X y «Ver perfil» dentro del visor, cerrar deslizando y con atrás, y sin foto las iniciales abren Ver Hit.
- F4.fix (e2e F4): (1) Q28 hecha en `ReportReasonSheet` (`comment`/`onCommentChange`; solo se envía con «Otro motivo», recortado, ≤ 1000 como `report.js`): F6.3 debe pasarlos en «Denunciar perfil». (2) Bug: cerrar la búsqueda con atrás tras una tecla de navegación (fuera del modo táctil) dejaba el foco en «Ver todos» de la página vecina del `HorizontalPager` (`beyondViewportPageCount = 1`), el pager la traía a la vista y cambiaba de ejercicio. Arreglo: solo la página asentada puede tener foco (`RankingHeader.kt`); con teclado/DPAD el carrusel solo se cambia desde «Ver todos». Comprobado en el emulador. (3) «Actual»: `withTimeoutOrNull(10 s)`, `CurrentLocationRequest` (`maxUpdateAge` 5 min, `duration` 8 s) + `lastLocation`, petición cancelable; lista en skeleton (`locatingNear`).
- F5.1 → F5.5/F5.7/F10: desde esta build los `SavedHit` 3.x migrados salen de «HITS guardados» y no se ven hasta F5.7. El flujo 3.x (`EditVideoViewModel` + `HitUploadManager`) sigue guardando `SavedHit` hasta F5.5, y los guardados tras la marca `pending_migration_3x.done` no se migran: F5.5 debe cortar esa escritura o F10 hacer una última pasada antes de borrar `SavedHitStore`. No sacar build intermedia a testers con esto.
- F5.1 → F5.7: un `SavedHit` que llegó al servidor por v1 pero quedó «uploading» se migra y se volvería a subir por v2 con otro `clientHitId` (`clientRequestId` v1 no sirve en v2): posible duplicado (upload.md Preguntas 33).
- F5.1 → F9: `LegacySavedHitMigration.runOnce()` corre en el hilo principal; con rename es instantáneo, pero si entrara la copia de respaldo podría dar ANR. Moverlo a fondo si se ve.
- F5.1: `PendingHit` aún sin `HitDetail` publicado, fichero exportado ni `trainingId` (F5.2a, F5.8). P33/P34 de upload.md resueltas por B38: se migran como borrador y la fecha es la de guardado.
- F5.2a → F5.2b: al cancelar, llamar a `pipeline.cancel()` (marca Cancelled) ANTES de parar el trabajo de WorkManager; si se para primero, un `createHit` en vuelo acaba en `CancellationException`, el `hitId` no se guarda y el pendiente queda huérfano en el servidor hasta el barrido de 14 días.
- F5.2a → F5.7/F5.8: tras preparar, `video.mp4` ya es el fichero recortado (la grabación original se sustituye, `upload.md` paso 3) y `trim = null`: no se puede volver a recortar desde el original. Un Hit en Failed por «signed size X != file Y» vuelve a fallar al reintentarlo mientras el pendiente del servidor siga vivo: el reintento manual debería cancelar antes el pendiente.
- F5.2a → F5.5: el remux compatible con iOS está duplicado en `Media3VideoExporter` y en `EditVideoViewModel`/`RecordHitViewModel` (3.x); se borra el de la 3.x con F5.5. `PendingHit` (core) guarda un DTO de `data` (`HitDetailDto`).
- F5.2b → F5.7/F9: nada reencola al arrancar ni al volver a entrar. Quedan a salvo en `pending/` pero sin trabajo: Hits con `enqueue` fallido (Queued), Skipped por otra cuenta o sin sesión, NeedsAction/Failed; y una carpeta `pending/<id>/` con vídeo y sin meta (si fallara también el `moveVideo` de vuelta) nadie la lista. F5.7 (o el arranque) debe reencolar Queued y recoger carpetas sin meta.
- F5.2b → F5.6/F5.7: `Retry` no tiene tope de pasadas (backoff exponencial de WorkManager hasta 5 h). Decidir si pasa a Failed tras N intentos.
- F5.2b → F5.6: tras publicar por el worker nadie llama a `RefreshCoordinator.onHitUploaded()` (lo hacía `HitUploadManager`): el ranking y el perfil no se refrescan solos. Cubrirlo con el evento «publicado».
- F5.2b → F5.2c: sin notificaciones finales (publicado, error, cancelado) ni botón Cancelar en la de progreso (`UploadForegroundNotification` provisional, canal `hit_upload_v3`); el Cancelar debe ir por `UploadScheduler.cancel` (si para el trabajo antes de `pipeline.cancel` deja huérfano). `UploadNotification.kt` sin uso, la borra F5.2c. `Media3VideoExporter` sigue sin probar en dispositivo: probarlo en la subida del emulador de F5.2c.
- F5.2b → F5.4/F5.5: `RecordHitViewModel` sigue subiendo por v1 multipart (`UploadHitUseCase`); el puente 3.x: cancelar en el editor justo tras `uploadNew` puede dejar una entrada en «HITS guardados» sin vídeo (ventana que ya existía), y si `legacy.delete` lanza tras `create` el Hit queda Queued sin encolar. Se van con el puente.
- F5.2b: `staging` no pasa por R8: la clase `FakeS3Interceptor` va en el APK, pero con `DEV_HOOKS=false` nunca se usa (A25 lo da por bueno).
- F5.2c → F5.6/F5.7: destinos provisionales: «Ver Hit» → `https://hitbosss.app/hit/<id>` (hasta el modal de F5.6), «Ver» → `hitbosss://savedhits` de la 3.x (hasta F5.7; aún no lista PendingHit: sale vacía). Cambiarlos.
- F5.2c → F5.7: `Failed` no es ejecutable en `UploadPipeline`: `UploadScheduler.retry()` sobre un Failed da `Skipped(NotQueued)`. El «Reintentar» de Hits pendientes debe pasarlo antes a `Queued` (o al paso que toque por `hitId`/`video`) además de poner `networkRetries` a 0.
- F5.2c: el tope cuenta cualquier Retry con `isOnline` = true (también un `IOException` antes de que el observador vea el corte, o servidor caído): como mucho pasa antes a Failed, sin perder nada. Entre reintentos con red no se enseña notificación. Sin red al publicar (el trabajo no arranca) no hay notificación hasta que vuelve: lo cubre la app en F5.6.
- F5.2c: queda en el emulador un Hit en `failed` en `files/pending/` y el pendiente 168 en el API local (lo limpia el barrido de 14 días). UPL-NOT.3/4 (publicado, cancelada) sin captura de emulador por §3.2: GA-PRE.
- F5.2c: lint baja a **73 errores** (quita el de `stopReason`): nueva línea base.
- F5.3 → F5.4/F5.7/F5.8: destinos provisionales en `UploadGraph.kt`: «Grabar Hit» → `RecordHit` 3.x solo con el total (el desglose se pierde hasta F5.4); «Hits pendientes» → «HITS guardados» 3.x (lee el almacén 3.x ya migrado: puede salir vacía con el aviso «N», hasta F5.7); «Guardar como registro» no hace nada (F5.8); «Cómo grabar tu Hit» → guía del ejercicio de Ajustes (P22); el aviso de peso corporal cierra Subir Hit y abre Progreso.
- F5.3: unidad desde `personalInformation` v1 (el perfil v2 no la trae; respaldo: la de un peso del perfil v2, luego kg); `getLastLoad`/`getUser` van sin `unit`. B40: si `getUser` falla o no ha llegado, se deja grabar (el servidor dará `USER_BODYWEIGHT_REQUIRED` al publicar). El aviso de pendientes cuenta Draft/NeedsAction/Failed/Cancelled de la cuenta.
- F5.3: `HitGraph`: al subir un Hit por el flujo 3.x se quita también Subir Hit de la pila. El permiso de notificaciones lo sigue pidiendo `EditVideoScreen` (3.x) hasta F5.5 (B54). Paridad del nivel en lbs en el umbral (~0,01 kg, nota F4.1b) sigue pendiente.
- F5.4: vertical bloqueado mientras dura la grabación (orientación original guardada en `HitCameraHolder` para que una recreación no la pise; `@SuppressLint("SourceLockedOrientationActivity")`). Tema, multiventana, fuente o idioma recrean la actividad y la grabación sigue; solo salir de verdad la termina. En el emulador cada recreación deja un hueco sin fotogramas de 5–8 s (CameraX recrea el codificador, software en el emulador): mirarlo en un móvil real / GA-PRE.
- F5.4 → F5.5: la revisión provisional es «Divide el vídeo» 3.x en modo borrador (`EditVideo.draft`): publicar = recorte + segmentos + Queued + encolar (sin tests; si `enqueue` falla se traga y queda Queued sin trabajo); salir = Draft pero el diálogo dice «HITS guardados / La subida se ha cancelado». F5.5 lo sustituye, conserva «Inicio» = `segments.liftStart` (puede ser `null` tras un corte a 2:30) y lo prueba. Sin uso hasta F5.5/F10: `LegacyUploadBridge.uploadNew`, `EditVideo.newHit`, el camino «global» de `EditVideoViewModel`, `HitRepository.uploadHit` v1.
- F5.4 → F5.7: un vídeo cerrado que no llega a Draft (guardado fallido dos veces, o la cámara lo entrega con la entrada de navegación ya fuera) queda en `filesDir/recordings/` sin que nadie lo vea; el barrido solo borra lo ilegible. Hits pendientes debería recogerlo. En Finishing atrás no hace nada: si CameraX no mandara `Finalize` el usuario quedaría bloqueado (improbable).
- F5.4: si el usuario cierra el diálogo de permisos tocando fuera, `shouldShowRequestPermissionRationale` da false y «Dar permiso» abre Ajustes aunque el sistema aún podría preguntar (ambigüedad conocida de Android). Lint: **72 errores** (quita un `UnsafeOptInUsageError`): nueva línea base.
- F5.5 → GA-PRE: el remux de subida ya no usa `MediaMuxer` sino `Mp4Extractor` + `Mp4Muxer` (Media3; dependencia `media3-muxer` 1.5.1 declarada, antes solo en runtime). Test con mp4 real (rotación, AAC, sin AMR), pero sin comprobar que iOS lo reproduzca con AAC real de CameraX; ojo: `Mp4Extractor` aplica las listas de edición y el muxer no las escribe (posible desfase audio/vídeo de unos ms).
- F5.5 → F5.7/F9: si el proceso muere entre guardar Queued y `scheduler.enqueue`, el Hit queda Queued sin trabajo (a salvo en el almacén): barrido de Queued sin trabajo al arrancar o el «Reintentar» de F5.7. Quedan en el emulador dos Draft de prueba (`3bab23d6…`, `e8b03b15…`) y el pendiente 169 en el API local.
- F5.5: editar un HIT subido 3.x exporta ahora con el mismo `VideoExporter` (error si falla, en vez de subir sin recortar); su «Descarga» recorta sin remux, como antes. Comprobar peso en la revisión crea un segundo ExoPlayer (se libera al cerrar la hoja). Lint: **71 errores**: nueva línea base.
- F5.6 (cierra el hallazgo F5.2b del refresco): `UploadPipeline.finalize` llama a `RefreshCoordinator.onHitUploaded()` solo al pasar a Published la primera vez.
- F5.6 → F5.7: el «Ver» de los Toast y de la notificación sigue en «HITS guardados» 3.x (`hitbosss://savedhits` / `Routes.SavedHits`), que sale vacía. «Ver Hit» de la notificación de un Hit cuyo modal ya se cerró hace `getHit` y vuelve a abrir el modal (la notificación no se retira al verlo en la app). Los Toast de error/cancelada pueden lanzarse con la app en segundo plano (`inApp` sale del destino, no del ciclo de vida); lo cubre el heads-up.
- F5.6 → cierre F5/e2e: resplandor en API 26–27 (anillos con `setShadowLayer` no disponible) sin probar; con letra muy grande el cuerpo de la tarjeta (máx. 666) puede recortar el botón; chip en apaisado y con recorte sin probar en dispositivo. `lintDebug` falla por los 71 errores de base (no hay baseline): decidir antes del cierre de fase.
- F5.7 (cierra los hallazgos F5.2b/F5.2c/F5.5 de reencolar y de reintentar un Failed): `resumeOrphans(uid)` encola con KEEP los activos sin trabajo al entrar en la app con sesión (una vez por cuenta, `UploadStatusViewModel`) y al entrar en la lista; no en `Application.onCreate`.
- F5.7 → José/F9: huérfanos sin meta (carpetas `pending/<id>/` con vídeo y sin meta; vídeos cerrados en `filesDir/recordings/`) no se recogen: no hay ejercicio, peso ni dueño para crear un PendingHit, ni pantalla en el Figma. Quedan en disco sin borrar. P33 (posible duplicado de un SavedHit 3.x que llegó por v1) sin resolver.
- F5.7 → José: B38 dice «completar segmentos y peso» de los Draft migrados, pero Revisar Hit solo edita segmentos y recorte (no el peso). NeedsAction por `RANK_LOAD_INVALID`/`PAYLOAD_TOO_LARGE` se reintenta tal cual y volverá a fallar (no hay pantalla para cambiar el peso de un pendiente).
- F5.7 (menores): publicar un Draft 3.x desde Revisar Hit entrando por Ajustes › Hits pendientes deja Hits pendientes en la pila de Perfil (vuelve al tocar Perfil); `retry` con el trabajo RUNNING vuelve sin hacer nada ni avisar (carrera rara, no se pierde nada).
- F5.8 → docs: guardar/editar con desglose y convertir en Hit dependen de F6.7 del API (training POST devuelve `id`, PATCH acepta `load`, `POST /v2/hits` acepta `trainingId`; commit d46684c del API local). `02-api-client.md` y `05-api-gaps.md` no lo recogen todavía (G5/G10). Sin F6.7, el PATCH con solo `weight` sigue valiendo.
- F5.8 → F7: al editar con un total menor que la barra solo va `weight` y el API vuelve al desglose por defecto (barra hasta 20 kg).
- F5.8 (capturas): en Robolectric las hojas no reciben el inset de navegación: bajo el último botón quedan ~25 dp frente a ~49 en el dispositivo (≈ Figma). No es un fallo; no «arreglarlo» en revisiones de hojas.
- Cierre F5 (revisor de fase, menores, sin F5.fix): (1) e2e: atrás con el teclado abierto en Subir Hit cerró la pantalla (2/2, emulador con Gboard flotante): casi seguro del emulador; confirmar en GA-PRE y solo entonces `BackHandler(enabled = focused) { clearFocus() }`. (2) `UploadStatusViewModel.kt:151-158`: entre reintentos el chip sigue en «Subiendo tu Hit · 100 %» (guarda el último %); José: ¿poner 0 / chip sin % con red y sin trabajo activo? (3) Motivo genérico «No se pudo subir tu Hit» para `RANK_VIDEO_NOT_RECEIVED`/reintentos agotados (B6): pedir texto a diseño si se quiere. El Hit que se está subiendo no sale en Hits pendientes hasta fallar: es lo diseñado. `LegacySavedHitMigration.runOnce()` y `savedHitStore.reconcile()` en el hilo principal (F10 borra `SavedHitStore`). Lint: 71 errores sin baseline, los mismos que en F4; se deja así (sin `lint-baseline.xml`) hasta que José decida.
- Cierre F5: quedan en el API local `hit_upload` 3 (pending, hitId 170) y `strength_log` 3 del e2e; en el emulador el `failed` `0d53539a…` (hitId 170) además de los anteriores. No se borran (§3.2).
- F6.1 → José: disciplina incompleta (sin todos los levantamientos del Official) suma lo que tenga al total y al reparto (`DisciplineTotals.isComplete = false`); la alternativa estricta («sin todos, no compite», D3) es una línea en `ProfileStats.totals`.
- F6.1 → F6.2a/F6.2b: los dos % del reparto se redondean por separado (pueden sumar 99/101); `hiddenCount` necesita todas las páginas de `GET /v2/hits/hidden` (sin filtro `sport`; sobra si se resuelve H5 en GA-G2). `socialNetworks` con una entrada mal formada rompe todo el perfil (cumple el OpenAPI; hacerlo tolerante si pasa). Siguen en v1 `HitRepositoryImpl.deleteHit/getHiddenHits`, `ProfileViewModel`, `HiddenHitsViewModel` (A4: los sustituyen F6.2a/F6.4/Ajustes). Sin probar contra el API local: e2e de F6.
- F6.2a → F6.2b/F6.3/F6.4/F6.5 (regresión temporal aceptada): sin rejilla ni gestión de Hits en el perfil hasta F6.2b/F6.4; sin denunciar perfil, tres puntos, visor de foto ni `USER_NOT_FOUND` en `UserProfile` hasta F6.3; Compartir no hace nada hasta F6.5; `Routes.EditVideo.uploadedHit`/`HitDetail` sin uso desde el perfil. Q16: `formatHitPointsTrimmed` (hasta 2 decimales) convive con `formatHitPoints` (1 fijo) de Ranking/HitCard/modal: unificar con ranking.md Q32. Las redes abren `url` tal cual (sin esquema no abre ni avisa). Los % del reparto se pintan tal cual (pueden sumar 101 en un empate a ,5). Zonas táctiles de 48 dp de redes seguidas se solapan (sin efecto práctico). `im_icon_instagram/x/facebook/tik_tok` siguen en el repo: referencia para GA-ASSETS 6.
- F5.fix-1 (22815af): `UploadSchedulerTest` (ejecutores reales) se colgaba de vez en cuando en `tearDown`: `closeWorkDatabase()` y el `ForceStopRunnable` de arranque de WorkManager se bloqueaban en el lock de SQLite. Antes de cerrar se espera una consulta por el mismo ejecutor serie. Fue la causa de los cuelgues de la suite (5 h y 1 h).
- F6.2b: la paginación de Superados solo reintenta un offset fallido con acción del usuario (desplazar hasta el final → `RetryMoreHits`, tirar, recarga de la pestaña, cambio de chip/pestaña/filtro); `LoadMoreHits` automático nunca lo repite y el pie está siempre mientras `canLoadMore` (el número de elementos no depende de `loadingMore`). Menor: llegar al final con una página en camino o una recarga silenciosa activa no pide nada si después falla (no hay bucle). Los ocultos se descuentan en el cliente leyendo todo `/hits/hidden` en cada carga completa hasta H5 (GA-G2). Caché de Coil por URL firmada: si la firma cambia se vuelve a decodificar (clave por `hitId` dejaría vieja la miniatura tras `POST …/video`). Si dos ejercicios de Progreso llegan en unidades distintas, el total toma la del primero.
- F6.2b → F6.3: los textos de Hits y Progreso van en 2ª persona («Tu mejora», «desde tu primer Hit»); el perfil ajeno debe pasarlos a 3ª (Q21).
- F6.3: `RefreshCoordinator.profile` se escucha siempre; recarga en la pestaña Perfil o si la ficha es la propia (también apilada). Caso límite: propia abierta por nombre con un evento durante la primera carga → se ignora (`isOwn` aún false). `core/deeplink/AppLink.profileUrl` listo para F6.5. `HbTextField` gana `readOnly`.
- F5.fix-2: `UploadStatusViewModelTest` intermitente («Dispatchers.Main is used concurrently with setting it»): el `viewModelScope` seguía vivo y un bloque en IO volvía a Main durante `resetMain()`. Arreglado: el tearDown hace `cancelAndJoin` de los scopes antes de `resetMain()` (5/5 pasadas). Patrón para cualquier test de ViewModel con trabajo en IO.
- F6.4: `HiddenHitsScreen` 3.x (Ajustes) sigue hasta F8.4: su lista aún lee v1 (`HitRepository.getHiddenHits`); mostrar y borrar ya van por `ProfileRepository` v2. Borrados `HitRepository.deleteHit/toggleHitVisibility/editHit`, sus endpoints v1, `HitVisibilityRequestDto`, `EditHitUseCase`, `EditVideoScreen/ViewModel`, `Routes.EditVideo` y sus 23 textos y 3 drawables. Si se sale de Editar inicio mientras baja el vídeo, la descarga bloqueante puede terminar y dejar la copia en `cacheDir/edit-hit/` (la limpia el sistema). Sin probar contra el API local (regla §3.2: borrar/editar va con fakes; ocultar/mostrar del `tester` en el e2e de F6).
- F6.4 → F6.fix (**cerrado en F6.6**, salvo el `internal var io` de `EditHitStartViewModel`): `PublishedVideoDownloader` sin tope de tamaño (rechazar `Content-Length` > ~210 MB y cortar la copia, D10) y no cancelable (al salir de Editar inicio sigue bajando hasta 200 MB y deja la copia en `cacheDir/edit-hit/`); sin test con MockWebServer (200→rename, 404 sin `.part`, cuerpo cortado). `EditHitStartViewModel` con `internal var io` de test y `start()` lanzado por la Route: inyectar el dispatcher y arrancar en `init`. Para diseño además: el icono de papelera de «Eliminar Hit» sale en color normal (`HbListItem`); las asas de recorte se ven pero no se mueven en Editar inicio.
- F6.5 → e2e F6 / GA-PRE: el PNG real (GraphicsLayer → bitmap → MediaStore) solo probado en el emulador API 35; Android 8–9 (fichero, MediaScanner, permiso) sin probar (Robolectric no dibuja RenderNode en software). Stories → `ACTION_SEND` a `com.instagram.android` abre el selector de Instagram, no una story directa (`ADD_TO_STORY` pide Facebook App ID): confirmar con José en Q18. `cache/shared/` guarda un PNG por usuario (se sobrescribe); los de `HitActions.kt` con marca de tiempo sí pueden crecer.
- F6.6 → José: B51 con `improvement == null` → «NUEVO RÉCORD», pero el contrato da `improvement` null también en los Hits de la 3.x: todos los Hits viejos saldrían «NUEVO RÉCORD». Opciones: sin etiqueta en Hits anteriores a la 4.0, pedir al API que distinga, o dejarlo. Pendiente; hoy literal B51.
- F6.6: `clean()` borra el MP4 compartido anterior al empezar otro (si la app de destino aún lo leyera por el FileProvider, lo perdería; improbable). Una lectura de red parada retiene el turno del Mutex hasta `readTimeout` (30 s) tras cancelar (`connection.disconnect()` si molesta). `transformer.cancel()` bloquea el principal un momento (normal en Media3). Gancho `DevShareHitSample` (DEV_HOOKS, fuera de release/internal; en qaRelease): `adb push <mp4> /sdcard/Android/data/com.hitbosss/files/` + `am start -n com.hitbosss/.MainActivity --es dev_share_hit_sample <nombre>` → `files/share-sample.mp4` y `files/share-frames/`. UPL-09.9: el Figma pinta «↑ +6,2» bajo HitPoints y el modal no (F5.6, H1).
- F6.fix-1 (revisión de fase F6): (1) errores de vídeo: `core/video/VideoUnavailableException` (no es `IOException`) para no-2xx, tope, rename y «Hit sin vídeo»: Compartir Hit y Editar inicio ya no dicen «Sin conexión» con un 403/404 (sale el genérico; no hay copy propio de «vídeo no disponible»); con un 403 releen el Hit una vez y reintentan (URL firmada caducada). (2) `Routes.UserProfile` lleva la barra con la pestaña de origen y sin FAB (PRF-06.1/07.1): `NavController.tabOf` = Perfil > Progreso > Ranking según las raíces que haya en la pila (`getBackStackEntry`, sin `currentBackStack` restringido); vale porque `navigateToTab` deja como mucho una raíz encima de Ranking: si eso cambia, revisar `tabOf`. Tocar la pestaña de origen vuelve a su raíz. Caso en frío sin raíz debajo (casi inalcanzable: los enlaces apilan sobre Ranking): Ranking limpia la pila; Progreso/Perfil dejarían la ficha debajo (abierto). La ficha apilada pasa a otra pestaña con push, no con el barrido. (3) `@IoDispatcher` (`core/di/DispatchersModule`) en `EditHitStartViewModel`, carga en `init`.
- F7.1 → F7.2–F7.7: P8 (¿la línea de Fuerza une también los Hits? hoy sí, rombo sobre la línea; en el Figma flota), P6 (color/leyenda del detalle de Fuerza, parámetro), `tickCount = 4` en Fuerza si se mantiene. Pasar solo las etiquetas X del Figma (1, 5, 10…30): 30 se solapan. El halo de un punto en la marca de arriba sobresale ~6 dp del Canvas: dejar aire encima. Sin semántica de accesibilidad: añadir `contentDescription` resumen en F7.4a/F7.6. `HbChartScaleTest` sin test de negativos (funcionan: [-5,-2] → -6…-2).
- F7.2 → GA-G2/José: B21 provisional: el % de grasa se calcula con el **último** peso conocido (también el del perfil), no con el «del mismo día»; como se guarda masa, al cambiar el peso cambia el % mostrado; sin peso no se guarda la grasa. Datos mezclados de iOS 3.x (iOS guardó % en el campo de masa) se pintan como masa (G1). Imperial en «in»/«lbs» (P17). Límites H6 (los de la 3.x) sin confirmar.
- F7.2 → F7.3 (próxima que toque `ProgressViewModel`): `RetrySave` se ignora si hay *cualquier* envío en vuelo (no solo el mismo): con dos avisos en cola, reintentar B mientras A va en vuelo pierde B sin aviso. Ignorar solo si el `BodyUpdate` en vuelo es el mismo; test de «el envío en vuelo falla → SaveFailed». `ProgressPhoto.fatPercent` sin uso en main hasta F7.5. El `refreshIfStale` de Fuerza 3.x no lo llama nadie (resto previo).
- F5.fix-3: `PendingHitsViewModelTest` intermitente («Dispatchers.Main is used concurrently with setting it») arreglado con el patrón de F5.fix-2 (`cancelAndJoin` del viewModelScope antes de `resetMain()`; 5/5 pasadas).
- F6.6 → e2e: al reintentar tras un 403 la barra de «Preparando el vídeo» vuelve a empezar (cosmético).
- Revisión de fase: lanzar los tests con `--rerun-tasks`; si no, Gradle reutiliza resultados UP-TO-DATE.

## Registro

| Fecha | Qué |
|---|---|
| 2026-11-17 | Rama `feature/4.0-android` desde `develop` (42a0d64). Primer commit: los cambios de robustez de errores que había sin commitear. Segundo: el plan, las 13 specs de diseño del Figma, herramientas verificadas, skills y agentes, con la revisión independiente del plan aplicada (bucket real, S3 falso que falla cerrado, `DEV_HOOKS`, idioma de las capturas, dependencias de test, tareas partidas). |
| 2026-11-17 | F0.1 done: Robolectric/Roborazzi, dependencias de test, `DEV_HOOKS`, `qaRelease`. `:app:assemble` necesita flags de memoria (documentados). |
| 2026-11-17 | F0.2 done: cliente v2 + tipos + formato de cifras + cliente S3; peso a 2 decimales (A19 → ranking.md); `redactHeader(Authorization)`. 54/54. |
| 2026-11-17 | F0.3 done: refresco de token con `TokenAuthenticator` y `SessionEvents.expired`. 64/64. |
| 2026-11-17 | F0.4 done: dev login con `DEV_HOOKS` y testTags como resource-id; probado en el emulador contra el API local (sin cron). 71/71. |
| 2026-11-17 | F0.5 done: fuera Comunidad (UI, datos, rutas, deeplinks, strings); HITs guardados de grupo/evento se suben como global. 75/75. |
| 2026-11-17 | **Cierre F0**: 75/75, verifyRoborazzi OK, lint = línea base (74 errores), `:app:assemble` con flags OK, R8 sin dev login en release/internal, e2e `e2e/F0.md` OK (y repetido por la revisión de fase), revisión de fase APROBADA. Tag `a4-f0-done`. |
| 2026-11-17 | F1.1 done: tokens, fuentes y `HbTheme`; `HbText` con caja de línea propia (3 revisiones: intrínsecos/alto acotado y letra escalada). 117/117. |
| 2026-11-17 | F1.2 done: iconos Material Symbols (opsz 24/48 según el Figma), marca, launcher provisional; lista GA-ASSETS completa. 141/141. |
| 2026-11-18 | F1.3 done: `HbButton`/`HbIconButton`, `HbFab`, `HbRecordButton`, `HbSocialButton` (Google); arreglado un fallo de lint por `data class` de `ModifierNodeElement`. 176/176. |
| 2026-11-18 | F1.4 done: `HbChip`, `HbSegmentedControl`, `HbTag`, `HbBadge` y `badge` de `HbIconButton` (el `modifier` va al nodo clicable). 220/220. |
| 2026-11-18 | F1.5 done: Text Field, Search Field, Checkbox, Radio, Switch, Option Row y Exercise Selector; foco de `HbButton` estable con `loading`. 299/299. |
| 2026-11-18 | F1.6a done: Avatar, List Item, Section Header, Divider y placeholder de imagen; arreglados el parpadeo del avatar desde caché y el anillo de foco tapado entre filas. 363/363. |
| 2026-11-18 | F1.6b done: Stat, Ficha de estadísticas, Hero, Page Indicator y Visor de foto (a sangre, cierre deslizando; arreglado el cierre con golpe hacia arriba). 414/414. |
| 2026-11-18 | F1.7 done: Header, Sheet Header + Modal Sheet, barra de 3 pestañas y `HbSystemBars`; título de la Compact pulsable a 48 con etiqueta de TalkBack. 462/462. |
| 2026-11-18 | F1.8a done: Dialog, Toast + host y Alert; la letra al 200 % ya llega a las ventanas aparte (`@Config(fontScale)`). 525/525. |
| 2026-11-18 | F1.8b done: Empty State (+ atajos Sin conexión/Error) y fantasma, Skeleton con brillo sobre lo pintado, Spinner público (ya respetaba «Quitar animaciones»: ahora con tests, también en el botón) y Progress Bar; capturas con reloj congelado. 581/581. |
| 2026-11-18 | F1.9 done: Ranking Card, País, Nivel, banderas (201 vectores regenerables con `flags.py`; `pdf2vec.py` con opacidad y máscaras) y Tu posición; medidas del vector de las fichas llevadas a `ranking.md`; BH/BS cambiadas en el Figma. 623/623. |
| 2026-11-18 | F1.10 done: catálogo de depuración del DS con `DEV_HOOKS` (intent `dev_ds_catalog`), recorrido en el emulador en claro y oscuro (ripple, foco con teclado, atrás y velo, a sangre, 3 botones); fuera de release/internal (R8). 655/655. |
| 2026-11-18 | **Cierre F1**: 655/655, verifyRoborazzi OK, lint = línea base (74), `:app:assemble` con flags OK, R8 sin catálogo ni dev login en release/internal, e2e `e2e/F1.md` OK (catálogo en claro y oscuro, Dialog/hoja/visor, recreación), revisión de fase con arreglos (guion e2e, GA-ASSETS completa, `HbLineBoxElement` sin `data class`, nombres de ejemplo §3.7). Tag `a4-f1-done`. |
| 2026-11-18 | F2.1 done: rutas tipadas, un grafo por área, shell con barra de 3, FAB solo en Ranking y Toast global, `HbWindow` (480 centrado en ≥ 600), pantallas 3.x en `LegacyScreen`. 681/681. |
| 2026-11-18 | José: GA-ASSETS no bloquea; placeholders y se vinculan los definitivos cuando lleguen. |
| 2026-11-18 | F2.2 done: splash (core-splashscreen + animación de Compose de 1,7 s, una vez por proceso, sin animación con «Quitar animaciones»), barra y FAB tras el fundido, topes de 4 + 6 s, `/login` sin `isUserInApi` = fallo, Actualización obligatoria con el DS, lados oscuros en ≥ 600 dp. 741/741. |
| 2026-11-18 | F2.3 done: sesión caducada (cierra sesión y vuelve a Acceso una vez con Toast; Acceso, actualización obligatoria y splash aparte), `ConnectivityObserver`, `UiError.offline` + `HbErrorState`/`HbErrorToasts`/`HbErrorAlert`, AUTH_* genérico en pantalla (la referencia compartida no cambia), tope de 30 s en `AuthInterceptor`. 2 vueltas. 785/785. |
| 2026-11-18 | F2.4 done: App Links `hitbosss.app` (perfil por nombre exacto, también antiguos fuera de D14; Hit provisional), `DeepLinkBus` tipado, enlace con sesión o tras entrar, `singleTop` (sin segunda instancia), sin repetir al girar. 817/817. |
| 2026-11-18 | F2.fix-1 (cierre de F2): `openRanking` usaba `NavController.currentBackStack` (RestrictedApi: lint 75); ahora mira con `getBackStackEntry` si la raíz de Progreso o Perfil está apilada. Lint vuelve a 74. |
| 2026-11-18 | **Cierre F2**: 817/817, verifyRoborazzi OK, lint = línea base (74, tras F2.fix-1), `:app:assemble` con flags OK, R8 sin catálogo ni dev login, e2e `e2e/F2.md` OK (arranque en frío claro/oscuro, dev login, pestañas, FAB, enlaces a la instancia abierta); release: arranque en frío 0,4–0,7 s sin fotograma blanco; revisión de fase APROBADA (docs, lo provisional pasado a las tareas). Tag `a4-f2-done`. |
| 2026-11-18 | F3.1 done: Acceso (LOG-01.2, siempre oscura, placeholder de foto) y primera apertura sin conexión (LOG-01.A), `Routes.Access(offline)`, `CheckMinimumVersionUseCase`, Toast anclado sobre el botón principal. Hoja legal vacía (de la 3.x) → F3.fix-1. 851/851. |
| 2026-11-18 | F3.fix-1 done: hoja legal vacía (fallo de la 3.x publicada: `length` del Builder en `parseMarkdownBold`) y negritas como CommonMark. 858/858. |
| 2026-11-18 | F3.2 done: Iniciar sesión 4.0 (LOG-02/03.A/04) con correo y Google, errores de Firebase con la tabla de LOG-03.A, /login fallido sin ir a la ficha, Toast 30 dp sobre el botón; arreglado ExecutionException de Tasks.await (fallo de la 3.x: errores de Firebase siempre genéricos). 908/908. |
| 2026-11-18 | José: «Mostrar contraseña» en todos los campos de contraseña (P7/P16), y en «Crea una nueva contraseña» se enseña el correo de la cuenta del enlace. |
| 2026-11-18 | F3.5 done: Recuperar contraseña 4.0 («Confirma tu correo» LOG-08.2/08.3 con el correo precargado, aviso «Revisa tu correo» sin pistas; «Crea una nueva contraseña» LOG-08.8/08.9 por App Link de Firebase: enlace comprobado al abrir, correo de la cuenta en pantalla, confirmPasswordReset, enlace caducado; «Contraseña cambiada» LOG-08.10 sobre Iniciar sesión con el correo escrito). «Mostrar contraseña» en todos los campos de contraseña (HbTextField password; decisión de José, P7/P16 cerradas). Sin código de 5 dígitos (B13). Parte in-app pendiente de GA-LINKS. 994/994. |
| 2026-11-18 | F3.3 done: Crear cuenta (correo y Google), hoja de términos y reglas de contraseña (también en Nueva contraseña). 1079/1079, lint 74. El salto de términos en frío pasa a F3.4a. |
| 2026-11-18 | F3.4a done: ficha 4.0 — bienvenida, nombre con comprobación en vivo (400 ms, cancelación) y esqueleto de los pasos; tras el nombre siguen los pasos de la 3.x. Términos recordados por cuenta y pedidos en la ficha si faltan (arranque en frío). Cursor del nombre arreglado al integrar. 1133/1133, verifyRoborazzi OK, lint 74. |
| 2026-11-18 | F3.4b done: ficha 4.0 completa en pasos — foto (cámara/galería, preparada en local), país con rueda y buscador, género, fecha, altura y peso con un solo sistema (B14) y la tarjeta que se rellena; guardado provisional (POST /users) hasta F3.4c; fuera los pasos de la 3.x. 1215/1215, lint 74. |
| 2026-11-18 | F3.4c done: guardado definitivo de la ficha — POST /users y después PATCH personal-info con el sistema de medida (el alta no lo guarda: hallazgo de backend) y la foto, «¡Ficha completa!» y entrada al Ranking; alta recordada para que la muerte del proceso o un reintento solo repitan el PATCH; un PATCH fallido nunca deja sin entrar (sin foto completa igual; con foto, reintentar o seguir sin ella); USERNAME_TAKEN vuelve al nombre y salta al peso. 3 vueltas. 1241/1241, verifyRoborazzi OK, lint 74. |
| 2026-11-18 | F3.6 done: «Novedades» (LOG-09.1) sobre el Ranking, una vez por versión y solo a quien actualiza — instalación nueva o actualización por firstInstallTime/lastUpdateTime, fijada en el primer arranque y recordada en hitbosss_whats_new; no sale tras crear la ficha; un enlace entrante va antes; espera al permiso de notificaciones. Probado en el emulador como 4.0.0 (actualización, segunda apertura, instalación nueva). 1268/1268, lint 74. |
| 2026-11-18 | **Cierre F3 (sin e2e)**: 1268/1268, verifyRoborazzi OK, lint = línea base (74), `:app:assemble` (todos los buildTypes) OK; revisión de fase sin problemas de código (menores anotados en Hallazgos); guion `e2e/F3.md` escrito y corregido tras la revisión; docs (architecture-map, migration-status). Pendiente: ejecutar el e2e contra el API local y el tag. |
| 2026-11-19 | **Cierre F3**: e2e/F3.md OK en el emulador contra el API local (levantado de nuevo con `DISABLE_CRON=1` por orden de José; la base se sembró otra vez). Tag `a4-f3-done`. José: las fotos de género del Figma se pueden usar (se retocan con los assets); fixes del alta v1 en el API (measurement_system y nacidos el 1-1-1970) en `../hitbosss-api` (F6.4 de su plan). |
| 2026-11-19 | F4.1 done: datos del ranking v2 — `getRanking`/`getRankingSummary` (HitbosssApiV2), `RankingQuery`, `RankingPage` (Page<RankingRow> + me), `RankingRepository.getRankingPage`/`getRankingSummary` y paginación manual pura (`RankingPaging.pageOffsetOf`, `RankingWindow`); contrato con los ejemplos (official con `hits[]`), query exacta por filtro con MockWebServer, `RANK_NEAR_NO_LOCATION`/`RANK_FILTER_INVALID`. 1312/1312, lint 74. |
| 2026-11-23 | F4.1b done: tabla de niveles local (B18) — umbrales de getLevels.js por ejercicio, género y orden (official por deporte), `levelFor` con la conversión lbs → kg del servidor, y rangos de cada nivel en kg, lbs y HP; test de paridad con la copia literal del fichero del API. 1322/1322, lint 74. |
| 2026-11-23 | F4.2a done: Ranking 4.0 — `RankingViewModel`/`RankingScreen` sobre `RankingWindow` (carga, vacío, sin conexión, error, filas, «Tu posición» con «Ver», paginación, pull-to-refresh), fuera la Ranking de la 3.x, el FAB a 72 dp y `LegacyMainTab`; `WhatsNewRoute(entry)` conservado. 1352/1352 tests, 14 capturas, Figma OK salvo lo de F4.2b. |
| 2026-11-23 | F4.2b done: carrusel de 9 ejercicios con colapso a barra compacta, hoja «Todos los ejercicios», franjas de nivel `stickyHeader` con niveles libres (solo con género), cifras sin filtros desde `/summary` (Q24), «Press banca» (Q14), 4 fotos del Hero del Figma (permiso de José). Hallazgos de F4.2a resueltos. 1394 tests, 34 capturas, Figma OK. |
| 2026-11-23 | F4.3a done: hojas Ordenar por, Género, Nivel y Edad (B49: borrador en Nivel/Edad), texto del chip activo (Q7, Q26), «Sin resultados» con filtros, `HbOptionRow(multiple)`. 1431 tests, 22 capturas nuevas, Figma OK. |
| 2026-11-23 | F4.3b done: hoja Localización (Global/Nacional/Actual con contadores de `/summary`), flujo «Actual» con permiso aproximado y PATCH de la ubicación, búsqueda con debounce de 400 ms y cancelación, chip con bandera (`HbChip.leadingContent`), `HbOptionRow.enabled`. 1465 tests, 10 capturas nuevas, Figma OK. |
| 2026-11-23 | F4.4 done: Ver Hit (v2 `getHit`, tarjeta con reproductor Media3 que se libera al salir, nivel con umbral por género del dueño vía `getUser`), Comprobar peso, denuncia v2 con hoja genérica, enlace de Hit y filas del Ranking abren Ver Hit; fuera `HitVideoDialog`/`VideoPlayer` 3.x; `openapi-v2` regenerado (321e951). 1520 tests, 20 capturas, Figma OK. |
| 2026-11-23 | F4.5 done: visor de la foto de un competidor desde la fila del Ranking (RNK-08.2), anillo por puesto. 1533 tests, 4 capturas, Figma OK. |
| 2026-11-23 | F4.fix-1..3 (e2e F4): comentario opcional con «Otro motivo» (Q28, José), el carrusel ya no cambia de ejercicio al cerrar la búsqueda (foco en la página vecina), «Actual» con skeleton y tope de 10 s. Revisor: APROBADO. 1547 tests. |
| 2026-11-23 | Cierre F4: e2e completo (paso 22b enviado a mano, fila en `report`), docs de cierre, tag `a4-f4-done`. |
| 2026-11-23 | F5.1 done: almacén local de Hits pendientes y migración única de los guardados 3.x (vídeo movido, nunca copiado y borrado). 1566 tests, sin UI. |
| 2026-11-23 | F5.2a done: llamadas de subida v2 y `UploadPipeline` (export → create → PUT S3 → complete; cancelar; retoma por estado). 1603 tests, sin UI. |
| 2026-11-23 | F5.2b done: subida en segundo plano con WorkManager, servicio en primer plano y S3 falso con DEV_HOOKS; las pantallas 3.x suben ya por la 4.0. 1623 tests, `:app:assemble` verde, sin UI nueva. |
| 2026-11-23 | F5.2c done: notificación de subida (5 estados, Cancelar/Ver/Ver Hit, dos canales) y tope de reintentos con red. 1645 tests, lint 73 (base 74), probado en emulador. |
| 2026-11-23 | F5.3 done: pantalla Subir Hit (ejercicio y peso con total, nivel y comparación en vivo). 1705 tests, 22 capturas, Figma OK, lint 73. |
| 2026-11-23 | F5.4 done: grabación en dos pasos (guía, HUD, CameraX) que guarda el Draft antes de revisar; girar o recrear no corta el vídeo. 1729 tests, 9 capturas, Figma OK, lint 72. |
| 2026-11-24 | F5.5 done: Revisar Hit y publicar (recorte e «Inicio», publicar sin exportar y volver al Ranking; el worker exporta). 1774 tests, 6 capturas, Figma OK, lint 71. |
| 2026-11-24 | F5.6 done: indicador de subida, avisos de pausa/error/cancelada y modal «Hit publicado» con ANI-HP; refresco del ranking y perfil al publicar. 1843 tests, 33 capturas, Figma OK, lint 71. |
| 2026-11-24 | F5.7 done: Hits pendientes (lista, reproducir, reintentar, borrar) y barrido de subidas sin trabajo; fuera «HITS guardados» 3.x. 1872 tests, 10 capturas, Figma OK, lint 71. |
| 2026-11-24 | F5.8 done: guardar como registro, editar (total y fecha, con desglose) y convertir en Hit; 2 vueltas de revisión. 1900 tests, capturas RecordSheets, Figma OK. |
| 2026-11-24 | Cierre F5: e2e/F5.md OK en emulador contra API local (reintento con `RANK_VIDEO_NOT_RECEIVED` → Failed tras 5, en Hits pendientes con notificación, nada perdido); 1900 tests, Roborazzi OK, lint 71, assemble OK, FakeS3 fuera de release/internal; revisor de fase APROBADO. Tag `a4-f5-done`. |
| 2026-11-24 | F6.1 done: datos del perfil v2 (`ProfileRepository`, `ProfileStats`). 1936 tests, sin UI. |
| 2026-11-24 | F5.fix-1: cuelgue intermitente de `UploadSchedulerTest` arreglado (3/3 pasadas, suite 1m27s). |
| 2026-11-24 | F6.2a done: Mi ficha (cabecera, pestañas, Resumen KG/HP, Mejores marcas) sobre el v2; 2 vueltas de revisión (recorte de la tabla, 48 dp de redes). 1979 tests, 16 capturas, Figma OK. |
| 2026-11-24 | F6.2b done: pestañas Hits y Progreso de la ficha; bucle de paginación de Superados cerrado tras 4 vueltas (4ª autorizada por José). 2040 tests, 42 capturas del perfil, Figma OK. |
| 2026-11-24 | F6.3 done: perfil de otro competidor (por id/nombre/enlace), visor, compartir enlace, denunciar, no encontrado; 2 vueltas (Body/M en hojas). 2087 tests, 24 capturas, Figma OK. |
| 2026-11-24 | F5.fix-2: intermitente de `UploadStatusViewModelTest` arreglado (cancelAndJoin del viewModelScope antes de resetMain). |
| 2026-11-24 | F6.4 done: gestionar mis Hits (ocultar/mostrar, editar inicio sobre Revisar Hit, eliminar con Dialog; provisional B5); fuera EditVideo y las acciones v1. 2129 tests, 10 capturas. |
| 2026-11-24 | F6.5 done: compartir perfil con el cromo (guardar en galería, copiar enlace, Stories/WhatsApp/Más). 2158 tests, 17 capturas, Figma OK. |
| 2026-11-24 | F6.6 done: vídeo de Compartir Hit (Media3, ANI-SH) en Ver Hit y modal; fuera el export 3.x; descarga con tope y cancelable; 2 vueltas (carrera entre trabajos de compartir). 2212 tests, 18 capturas, Figma OK. |
| 2026-11-24 | F6.fix-1 done: errores de vídeo sin «Sin conexión» falso + reintento por 403; barra de pestañas de origen en la ficha apilada y flecha en la propia; `@IoDispatcher`. 2 vueltas (API restringida). 2226 tests, lint 28. |
| 2026-11-24 | Cierre F6: e2e/F6.md OK en el emulador contra el API local (a63891f y, tras F6.fix-1, ded6076: mi perfil, perfil ajeno, denuncia `report` 2, ocultar/mostrar hit 4 con estado final visible, cromo guardado y borrado, enlaces, Compartir Hit con error genérico); 2226 tests, Roborazzi OK, lint 28 (antes 71), assemble OK, FakeS3 y DevShareHitSample fuera de release/internal; revisor de fase → F6.fix-1 → APROBADO. Tag `a4-f6-done`. |
| 2026-11-24 | F7.1 done: `HbLineChart` del DS (escala 1·2·5, decimales, leyenda, colores B52); 2 vueltas (escala plana, tokens). 2254 tests, 12 capturas, Figma OK. |
| 2026-11-24 | F7.2 done: Progreso 4.0 › Físico (medidas + IMC, composición, hojas, estados); fuera la pestaña provisional y `MetricsScreen` 3.x; 2 vueltas (grasa en un solo sitio, reintento atado a su aviso). 2340 tests, 33 capturas, Figma OK. |
| 2026-11-24 | F5.fix-3: intermitente de `PendingHitsViewModelTest` arreglado (cancelAndJoin antes de resetMain). |
