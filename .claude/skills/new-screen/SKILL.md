---
name: new-screen
description: Crea una pantalla Compose de la 4.0 (Route + pantalla pasiva + ViewModel Hilt + capturas por estado) desde su spec de diseño. Uso: /new-screen <id de pantalla del Figma> [Feature]
disable-model-invocation: true
---

Pantalla: $ARGUMENTS (id de `design/*.md`, p. ej. `RNK-01.1`; feature = paquete, p. ej. `ranking`)

1. **Spec**: la sección del id en `.claude/specs/4.0/design/<área>.md` (estructura, textos, estados, interacción,
   datos) + las teselas del Figma que cita. Los componentes que nombra ya existen como `Hb*` (F1); si falta uno, para
   y dilo (no lo improvises en la pantalla).
2. **Ficheros** en `presentation/feature/<feature>/`:
   - `<Nombre>ViewModel.kt` — `@HiltViewModel`, repositorios por constructor, `StateFlow<<Nombre>UiState>`
     (`data class` inmutable con lo que pinta cada estado), `events: Flow<<Nombre>Event>` para lo de un solo uso,
     `fun onAction(action: <Nombre>Action)`. Toda la lógica aquí.
   - `<Nombre>Screen.kt` — `@Composable fun <Nombre>Screen(state, onAction, modifier)` **pasiva** (sin ViewModel,
     sin repositorios, sin `LaunchedEffect` de datos) + `@Composable fun <Nombre>Route(viewModel = hiltViewModel(),
     onNavigate…)` que conecta estado y eventos. Solo tokens `HbTheme` y componentes `Hb*`.
3. **Estados**: uno por cada estado que dibuja el Figma (cargando con Skeleton, vacío, error, sin conexión, casos
   límite). Nada de estados que el Figma no tenga sin decirlo en el informe.
4. **Textos**: `res/values/strings_<feature>.xml` (literal del Figma) y `values-en/strings_<feature>.xml`
   (`/add-string`). Formatos de número y peso con `core/format` (A19).
5. **Navegación**: la ruta tipada y su destino en el grafo del área (`<feature>/<Feature>Graph.kt`); la pantalla
   recibe callbacks, nunca el `NavController`.
6. **Tests**: ViewModel (`runTest` + Turbine, repositorios falsos) con cada transición; interacción (Compose UI test
   con Robolectric) de lo que tenga lógica en la UI.
7. **Capturas**: `app/src/test/.../feature/<feature>/<Nombre>ScreenshotTest.kt`, una por estado en claro
   (`es-rES-w390dp-h844dp-xxhdpi`) y oscuro (`es-rES-w390dp-h844dp-night-xxhdpi`) con el contenido de ejemplo del
   Figma, `createComposeRule` + `onRoot().captureRoboImage()` (hojas y diálogos: `captureScreenRoboImage()`) →
   `/figma-check` de las claras; las oscuras, contra los tokens (A23).
8. Si sustituye una pantalla de la 3.x, borra la vieja y lo que solo ella usaba (A4).
