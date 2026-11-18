# 4.0 Android — Pruebas y comprobaciones

> Qué se prueba, cómo y con qué herramienta. Todas las herramientas de `.claude/tools/` están verificadas en esta
> máquina (2026-11-17). Una tarea no está hecha hasta que pasa **todas** las comprobaciones que le tocan (§6).

## 1. Comandos

| Qué | Comando |
|---|---|
| Compilar | `.claude/tools/gw :app:compileDebugKotlin` |
| Tests unitarios (incluye contrato, ViewModels y Compose con Robolectric) | `.claude/tools/gw :app:testDebugUnitTest` |
| Grabar capturas (Roborazzi) | `.claude/tools/gw :app:recordRoborazziDebug --tests '<patrón>'` |
| Comparar capturas con las grabadas (regresiones) | `.claude/tools/gw :app:verifyRoborazziDebug` |
| Lint | `.claude/tools/gw :app:lintDebug` |
| Release con R8 | `.claude/tools/gw :app:assembleRelease` (+ `app/build/outputs/mapping/release/mapping.txt`) |
| Instalar en el emulador | `.claude/tools/gw :app:installDebug` |
| Compilar **todos** los buildTypes (cierre de fase: `DEV_HOOKS` y código común) | `.claude/tools/gw :app:assemble --max-workers=2 -Pkotlin.daemon.jvmargs=-Xmx3g` (sin los flags se queda sin memoria, ver abajo) |

`gw` = Gradle 8.13 de `~/.gradle` + JDK de Android Studio (el repo no trae `gradlew`). Redirigir la salida a un log
y mirar el código de salida; nunca `| tail` (oculta el fallo). Una sola compilación a la vez (comparten `build/`).
`:app:assemble` compila los 6 buildTypes en paralelo: sin `--max-workers=2` se queda sin memoria (D8 con el
`-Xmx2048m` de `gradle.properties` y, aun subiéndolo a 4 GB, el demonio de Kotlin con 3 GB y 6 compilaciones a la vez;
comprobado en F0.1). Con los flags pasa (~20 min desde cero).

## 2. Tests unitarios (`app/src/test/java/com/hitbosss/...`)

- **Mappers y DTOs**: cada DTO v2 lee **todos** los ejemplos del OpenAPI que le tocan
  (`app/src/test/resources/openapi-v2/<operationId>.<status>[.<ejemplo>].json`, generados con
  `.claude/tools/openapi_fixtures.py`; `SOURCE.md` dice de qué commit del API salen). Un test por operación: decodifica
  con el mismo `Json { ignoreUnknownKeys = true }` de la app y comprueba el modelo de dominio (nulos del pendiente,
  `hits[]` de Official, `load` y `segments` nulos en HITs antiguos, errores con `details`).
- **Repositorios**: contra `MockWebServer` con esos mismos ficheros: ruta y query exactas
  (`order=hitpoints&levels=elite,advanced&offset=50&limit=50&unit=metric`), cuerpo enviado (`load` en la unidad pedida,
  `clientHitId`), y que un error HTTP llega como `Result.failure` con su `ApiError`.
- **Subida**: `UploadWorker` con `TestListenableWorkerBuilder` (o la lógica del worker en una clase pura con sus
  dependencias inyectadas) contra `MockWebServer` haciendo de API y de S3: camino feliz, repetición idempotente
  (200 publicado), URL caducada (403 de S3 → `upload-url`), `RANK_HIT_EXPIRED`, `RANK_VIDEO_NOT_RECEIVED`,
  `USER_BODYWEIGHT_REQUIRED` (NeedsAction, sin reintento), cancelar (`DELETE ?onlyPending=true` y
  `RANK_HIT_NOT_PENDING`), proceso muerto a mitad (retoma por `state`), y que el vídeo local **no** se borra hasta
  publicar. Cabeceras del PUT exactas (`Content-Type` sin charset, `Content-Length` = tamaño del fichero, **sin**
  `Transfer-Encoding: chunked` ni `Authorization`). `setForeground` que lanza `ForegroundServiceStartNotAllowedException`
  (un doble que la lanza): la subida sigue sin servicio en primer plano. `work-testing` (`WorkManagerTestInitHelper`,
  `TestListenableWorkerBuilder`) para el worker y el scheduler.
- **ViewModels**: `runTest` + `StandardTestDispatcher` + Turbine; repositorios falsos (clases mínimas, sin mockk).
  Cada transición de estado de la spec (cargando → datos / vacío / error / sin conexión) y cada evento.
- **Lógica pura**: formatos de peso y HitPoints (A19), cálculo de página de «Tu puesto», validaciones de formularios,
  conversión de segmentos, `needsForcedUpdate`.
- Nombres: `` fun `hace X cuando Y`() ``. Sin red real, sin Firebase real.

## 3. Capturas y paridad con el Figma (Roborazzi)

- Tests de captura en JVM con Robolectric (todo verificado en una copia del proyecto):
  - `app/src/test/resources/robolectric.properties` con `sdk=35` (Robolectric 4.14.1 no tiene la 36).
  - Qualifiers **con idioma español** (el Figma está en español; sin idioma, Robolectric usa `en-US` y saldría
    inglés): claro `@Config(qualifiers = "es-rES-w390dp-h844dp-xxhdpi")`, oscuro
    `@Config(qualifiers = "es-rES-w390dp-h844dp-night-xxhdpi")` (en ese orden: `night` va antes de la densidad).
  - `@RunWith(AndroidJUnit4::class)` + `@GraphicsMode(GraphicsMode.Mode.NATIVE)`.
  - Pantallas y componentes: `createComposeRule()` + `setContent { … }` + `compose.onRoot().captureRoboImage()`.
    **Hojas, diálogos y popups** (viven en otra ventana): `captureScreenRoboImage()` tras avanzar `mainClock` hasta
    que terminen de abrirse. **No mezclar** `captureRoboImage { … }` (lanza su propia actividad) con
    `createComposeRule` en la misma clase: sale en blanco.
  - Sombras: `testOptions { unitTests { all { it.systemProperty("robolectric.pixelCopyRenderMode", "hardware") } } }`.
  - Se captura la **pantalla pasiva** (`XScreen(state, onAction)`) con estados inventados, uno por estado del Figma,
    en claro y en oscuro; los componentes del DS, con todas sus variantes.
- Imágenes de referencia en `app/src/test/screenshots/<paquete.Clase>.<método>.png` (`roborazzi { outputDir.set(
  file("src/test/screenshots")) }` en `app/build.gradle.kts`; `captureRoboImage()` sin ruta). **No se versionan**
  (`.gitignore`; A23): protegen de regresiones a las tareas siguientes en esta máquina (verificado:
  `verifyRoborazziDebug` falla si cambia un texto). Si un cambio es intencionado, se vuelve a grabar en la misma
  tarea y se dice en el informe.
- **Paridad con el Figma** (skill `/figma-check`): para cada captura,
  `python3 .claude/tools/figma_ref.py compare "<pdf original>" X Y W H <captura.png> --out <tmp>/cmp.png`
  (X Y W H = el marco de la pantalla en pt, que da la spec de diseño; tarda ~5 s porque solo renderiza esa zona) y
  **mirar la imagen**. Sin `--out`, la imagen va a `build/figma-check/` (ignorado por git). Se corrige hasta que
  las únicas diferencias son las aceptadas: barra de estado del sistema (iOS en el Figma), datos de ejemplo
  distintos, renderizado de fuentes. Lo que quede distinto a propósito se anota en el informe con el motivo.
- **Oscuro**: los componentes se comparan con su ficha (Light · Dark). Las pantallas solo están dibujadas en claro:
  su captura oscura se revisa contra los tokens oscuros de `foundations.md` (fondos, textos, bordes), sin
  comparación con el Figma (A23).
- Contenido de ejemplo de las capturas: el mismo del Figma cuando se pueda (nombres, pesos, posiciones), para que
  la comparación sea directa. Fotos: placeholders locales del DS, nunca URLs reales.

## 4. Interacción en JVM (Compose UI test + Robolectric)

`createComposeRule()` sobre la pantalla pasiva para comportamientos que una captura no prueba: filtros que se
combinan, validación en vivo de formularios, botones deshabilitados, diálogos de confirmación, `onAction` correcto
al tocar. Buscar por texto del recurso o `testTag` (nunca por posición).

## 5. De extremo a extremo en el emulador

Preparación (una vez por sesión):
1. API local con datos inventados: en `/Users/joselopez/Documents/Fitboss/repos/hitbosss-api`
   `docker compose -f docker-compose.localdb.yml up --build -d` (requiere Docker abierto; `:3001`). Comprobar con
   `curl -s localhost:3001/api/config`.
2. Emulador: `~/Library/Android/sdk/emulator/emulator -list-avds` (hay `Pixel_8_Pro_API_35`); si no hay ninguno
   arrancado (`adb devices`), arrancarlo en segundo plano.
3. `.claude/tools/gw :app:installDebug`, `.claude/tools/emu.py launch --clear` (deja la app en español) y
   `.claude/tools/dev-login.sh` (sesión del usuario de pruebas `tester`).

Recorridos con `.claude/tools/emu.py` (`ui`, `tap --text`, `wait`, `shot`, `crash`): al cerrar cada fase el
orquestador escribe el guion `.claude/specs/4.0/e2e/F<n>.md` (con lo que piden los «Cierre» de su `tasks/F<n>.md`)
y lo ejecuta. Tras cada recorrido, `emu.py crash` (últimos 900 s) debe salir limpio. Las capturas del emulador también
pueden pasar por `figma_ref.py compare` (el emulador no mide 390 dp: sirve para ver la composición, no para medir).

**Catálogo del Design System** (F1.10; solo builds con `DEV_HOOKS`: `debug`, `lan`, `qaRelease`): todos los `Hb*` con
sus variantes, selector Sistema/Claro/Oscuro y botones que abren el Dialog, la hoja y el visor. No pide sesión ni API.
```
adb shell cmd locale set-app-locales com.hitbosss --locales es-ES   # si no se ha hecho emu.py launch antes
adb shell am start --activity-clear-task -n com.hitbosss/.MainActivity --ez dev_ds_catalog true
```
`--activity-clear-task` hace falta si la app ya está abierta (si no, Android trae la tarea al frente y descarta el
intent). Ids para `emu.py --id`: `catalog_section_<Grupo>` (`Buttons`, `ChipsAndTabs`, `TagsAndBadges`, `FormControls`,
`Lists`, `Cards`, `Navigation`, `Feedback`, `Ranking`, `Brand`), `catalog_theme`, `catalog_open_dialog`
(`_destructive`, `_single`), `catalog_open_sheet` (`_plain`), `catalog_open_viewer_ranking` (`_profile`),
`catalog_sheet_content`. El visor no saca sus `testTag` como resource-id: buscarlo por texto o `--desc Cerrar`. Atrás
vuelve al índice y, en el índice, cierra el catálogo; para volver a la app, atrás o `am start --activity-clear-task`
sin el extra (el icono del launcher trae la tarea del catálogo si sigue abierta). Con `cmd uimode night yes` la
actividad se recrea y el catálogo sigue (el intent se conserva).

Lo que **no** se hace en el emulador contra el API local (reglas §3.2 y §3.3 de `00-decisions.md`): subir o cambiar
fotos, borrar HITs publicados, cancelar subidas pendientes, borrar la cuenta (el API local escribe en el bucket
real); tocar Google/Apple o enviar «Crear cuenta» (crearían usuarios en Firebase). El `PUT` de la subida nunca sale
del móvil con `DEV_HOOKS` (S3 falso, A25).

## 6. Qué comprobaciones pide cada tarea

| Tipo de tarea | Obligatorio |
|---|---|
| Cualquiera | compila; `testDebugUnitTest` verde; `git status --short` (incluye los ficheros nuevos sin seguimiento, que `git diff` no enseña) solo con ficheros de la tarea; sin textos de usuario fuera de `strings_*.xml`; cero `Color(0x…)`/`TextStyle(` sueltos fuera de `designsystem/theme` |
| Componente del DS | captura de **todas** las variantes en claro y oscuro + `/figma-check` contra su ficha (también la columna Dark); `@Preview` |
| Pantalla | capturas de **cada estado** dibujado en el Figma (claro y oscuro) + `/figma-check` de las claras (las oscuras, contra los tokens); test del ViewModel; test de interacción de lo que tenga lógica; navegación cableada en su grafo |
| Datos (DTO, repositorio) | test de contrato con los ejemplos del OpenAPI + MockWebServer |
| Subida | §2 «Subida» completo |
| Cierre de fase | todo lo anterior + `verifyRoborazziDebug` + `lintDebug` sin errores nuevos + `:app:assemble` con los flags de §1 (todos los buildTypes, incluido `release` con R8) + guion e2e de la fase en el emulador + revisión de fase |

## 7. Release (ADR-004)

Al cerrar cada fase: `:app:assemble` con los flags de §1 (incluye `release` con R8) debe pasar. En F10, además, instalar una build con R8
contra el API local para ver que deserializa: buildType `qaRelease` (`initWith(release)`, API
`http://10.0.2.2:3001/api/`, firma debug, `matchingFallbacks += "release"`, `DEV_HOOKS = true`: tiene dev login y
S3 falso), creado en F0.1. Comprobar que los ganchos no están en `release`: `mapping.txt` y
`$ANDROID_HOME/build-tools/36.0.0/dexdump` del APK (no hay `apkanalyzer`).
