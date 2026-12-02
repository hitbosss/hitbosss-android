# Diseño 4.0 — Design System · Navegación y feedback

> Fuente: `Scope-ref/Design System/Navigation` (19 PDFs) y `Scope-ref/Design System/Feedback` (25 PDFs).
> Leído: Portada · Navigation, Ficha · Header, Header, Ficha · Sheet Header, Sheet Header, Ficha · Tab Bar, Tab Bar,
> Ficha · Tab Bar Item, Tab Bar Item, Ficha · Status Bar, Status Bar, Ficha · Page Indicator, Page Indicator,
> Etiqueta · componente principal (×6); Portada · Feedback, Ficha · Alert, Alert, Ficha · Toast, Toast, Ficha · Dialog,
> Dialog, Ficha · Empty State, Empty State, Ficha · Empty State · Fantasma, Empty State · Fantasma, Ficha · Skeleton,
> Skeleton, Ficha · Spinner, Spinner, Ficha · Progress Bar, Progress Bar, Etiqueta · componente principal (×8).
> Contraste en pantallas reales: Ranking/Flujo 01, 04, 05; Metricas/Fisico/Flujo 01; Login/Flujo 02; Ajustes/Flujo 12;
> Pantallas Especiales/00 · Fundamentos; Design System/Buttons/Ficha · FAB y Ficha · Tab Bar · Subir hit;
> Design System/Foundations (Colour, Typography, Space & Radius, Elevation, Icons, Equivalencias).
> Última revisión: 2026-11-17.
> **Puesta al día (F15.10, 2026-11-29)** con la LIBRARY y las «Novedades» del 2026-11-28: ver «Figma del 2026-11-28»
> tras los Hallazgos clave (componentes de pantalla nuevos que usan estas piezas).
>
> Las medidas y colores salen del vector del PDF (no a ojo): rectángulos, radios, grosores, opacidades y hex exactos.
> 1 pt del Figma = 1 dp en Android. Las «Etiqueta · componente principal» son solo rótulos
> («COMPONENTE PRINCIPAL · HEADER», «… · TAB BAR», etc.): no aportan nada más.

## Resumen

14 componentes: 6 de navegación y 8 de feedback. El Figma clasifica cada uno en:

- **Sistema puro**: nativo tal cual, de HitBosss solo el acento (Status Bar).
- **Sistema personalizado**: estructura y comportamiento nativos de cada plataforma con colores, tipografía e iconos de
  HitBosss (Header, Tab Bar, Tab Bar Item, Sheet Header, Alert, Toast, Dialog).
- **Marca pura**: idéntico en Android e iOS (Page Indicator, Empty State, Empty State · Fantasma, Skeleton, Spinner,
  Progress Bar). Alert se marca «Sistema personalizado» pero «Android e iOS idénticos».

| Figma | Compose | Base Material 3 | Variantes Figma (total · Android) | Sustituye a (código actual) |
|---|---|---|---|---|
| Header | `HbHeader` | propio (Row + insets); no `TopAppBar` | Plataforma 2 × Type 3 = 6 · 3 | `HitTopBar` (Common.kt), cabeceras sueltas |
| Sheet Header | `HbSheetHeader` (+ `HbModalSheet`) | `ModalBottomSheet` con `dragHandle` propio | Plataforma 2 · 1 | `ModalBottomSheet(containerColor = Gray100)` sueltos |
| Tab Bar | `HbNavigationBar` | `NavigationBar` | Plataforma 2 × Active 4 = 8 · 4 | `NavigationBar` de `MainScreen.kt` |
| Tab Bar Item | `HbNavigationBarItem` | `NavigationBarItem` | Plataforma 2 × State 2 × Focus 2 = 8 · 4 | `NavigationBarItem` de `MainScreen.kt` |
| Status Bar | — (política `HbSystemBars`) | `enableEdgeToEdge` + `WindowInsetsControllerCompat` | Plataforma 2 × Type 2 = 4 · 2 | `isAppearanceLightStatusBars` en `AppNavHost.kt` |
| Page Indicator | `HbPageIndicator` | propio | Items 4 (3, 5, 9, 13) | indicadores sueltos |
| Alert | `HbAlert` | propio | Type 4 | — (no existe) |
| Toast | `HbToast` + `HbToastHost` | `SnackbarHost` / `Snackbar` con contenido propio | Plataforma 2 × Type 3 = 6 · 3 | `HitPopup` informativos (parte) |
| Dialog | `HbDialog` | `BasicAlertDialog` con superficie propia | Plataforma 2 × Type 2 = 4 · 2 | **`HitPopup`** (79 usos en 27 ficheros) |
| Empty State | `HbEmptyState` | propio | Type 7 | `ErrorConnectionView` (10 usos) |
| Empty State · Fantasma | `HbEmptyGhost` | propio | Contenido 4 | — |
| Skeleton | `HbSkeleton` (+ `Modifier.hbShimmer`) | propio | Type 4 | `CircularProgressIndicator` en cargas de listas |
| Spinner | `HbSpinner` | propio (Canvas) | Tone 3 × Size 3 = 9 | `CircularProgressIndicator` (49 usos en 25 ficheros) |
| Progress Bar | `HbProgressBar` | propio (o `LinearProgressIndicator` reestilado) | Valor 5 | `LinearProgressIndicator` (banner de subida) |

**Total: 14 componentes, 75 variantes en el Figma, 56 aplicables a Android.**

## Hallazgos clave

1. **La barra inferior del Figma tiene 4 pestañas, con Comunidad**: Ranking · Comunidad · Progreso · Perfil, en ese orden,
   tanto en el Design System como en las 91 barras dibujadas en pantallas. No hay ni una barra de 3 pestañas en el
   Figma. La 4.0 de producto quita Comunidad → **3 pestañas: Ranking · Progreso · Perfil** (propuesta, ver Preguntas).
2. **En Android «Subir Hit» no va en la barra**: es un **FAB** (Design System/Buttons/Ficha · FAB, ver `ds-actions.md`)
   que «flota 16 px por encima de la Navigation bar, a la derecha». La pestaña prominente «+» junto a la cápsula es
   solo iOS. Y en las pantallas el FAB **solo aparece en Ranking** (Ranking/Flujo 01 y 05), no en Progreso ni Perfil.
3. La pestaña «Métricas» actual pasa a llamarse **«Progreso»**; los iconos son Material Symbols Sharp (`leaderboard`,
   `groups`, `monitoring`, `account_circle`), no los PNG de iOS; el indicador activo es una píldora rosa
   (`bg/brand-subtle`) con icono rojo; etiquetas en mayúsculas, siempre visibles.
4. **`HitPopup` desaparece**: lo sustituye **Dialog** (`HbDialog`) para confirmaciones y decisiones; los avisos
   temporales pasan a **Toast** y los mensajes en línea a **Alert**. Dialog es de estilo Material (alineado a la
   izquierda, título Saira, 2 botones iguales en fila, sin icono salvo en Destructive).
5. **`ErrorConnectionView` desaparece**: lo sustituye **Empty State** tipo «Sin conexión» / «Algo ha fallado» (emblema
   de sistema de 106 dp, no la ilustración de 170 dp).
6. Toast en Android = **snackbar inferior con fondo invertido** (`bg/inverse`), franja de color de 4 dp a la
   izquierda por tipo y acción opcional en mayúsculas. Duración: el Figma no la da.
7. **Header tiene 3 tipos en Android**: Large (pestañas), Nav (pantallas internas, flecha atrás) y Compact (colapsado al
   hacer scroll, **fondo #111111 fijo en claro y en oscuro**). No hay variante transparente sobre imagen ni con campo
   de búsqueda integrado: la búsqueda es una acción-icono; el campo va debajo (Search Field de `ds-forms.md`).
8. **Todo tiene modo oscuro** con tokens del Figma; hoy la app solo tiene tema claro y fuerza iconos oscuros en la barra
   de estado. Hay que pasar a una política de barra de estado por pantalla (claro, oscuro, Compact y «on media»).
9. Movimiento: el único dato es el **Spinner: 1 vuelta cada 800 ms, lineal** (`motion/duration/spinner`). Shimmer del
   Skeleton: barrido lineal en bucle de izquierda a derecha, sin duración. Colapso del Header, Toast y Page Indicator:
   sin animación definida.

## Figma del 2026-11-28

- **Fichas de esta spec**: solo cambia la descripción de Tab Bar, Tab Bar Item y Skeleton (`figma-2026-11-28.md` §2:
  «Navigation bar de Material 3. Barra: bg/subtle · activa: píldora bg/brand-subtle…», «Formas en bg/muted que imitan
  el contenido.»), y lo que dicen coincide con lo que ya hace Android. Dialog, Toast, Alert y Empty State, sin cambios.
- **Componentes de pantalla nuevos** («Novedades para desarrollo», tarjeta «Componentes»; según el Figma viven en
  «HITBOSSS DESIGN», no en la LIBRARY). No son piezas del DS de Android: se montan con las de esta spec.

  | Figma | Qué es | Piezas | Spec · tarea |
  |---|---|---|---|
  | Pantalla / Bloqueo | Actualización obligatoria y mantenimiento: pantalla completa sin X ni atrás, con isotipo | Isotipo + bloque de texto + Button Primary | `login.md` LOG-10.1 (F15.49: `ForceUpdateScreen`), LOG-10.2 (F15.16: `MaintenanceScreen`); las dos sobre `feature/blocking/BlockingScreen` (Empty State con `showEmblem = false`) |
  | Pantalla / Iniciar sesión · capa «Aviso · Sesión caducada» | Aviso en línea en Iniciar sesión | **Alert** Info | `login.md` LOG-10.4 (F15.5) |
  | Sesión caducada en mitad del uso | Diálogo sobre la pantalla en uso | **Dialog** Default | `login.md` LOG-10.3 (F15.5) |
  | Pantalla / Enlace no disponible | Perfil o Hit por enlace no disponible y sin conexión | Header Nav + **Empty State** (Invitado / Sin conexión) | `profile.md` PRF-N04, SHR-18 (F15.7) |
  | Pantalla / Hits archivados | Cuadrícula de archivados | Header Nav + miniaturas + **Empty State** Vacío + Spinner | `settings.md` SET-N09 (F15.4) |
  | Menú · Hit | Menú flotante de un Hit propio | List Item sin chevron sobre superficie flotante | `profile.md` C10 (F15.3); componente `HbFloatingMenu` (F15.fix-1), también en las fotos de progreso (F15.14) |
  | Perfil / Fila de foto | «Cambiar foto» + enlace rojo «Eliminar foto» | Avatar + Button (Link S con `contentColor` = `content/error`) | `settings.md` SET-N02 (F15.15, `PhotoRow` de `EditProfileScreen`) |
  | Toast con «Deshacer» | «Hit archivado» | **Toast** con acción (8 s, B31) | `profile.md` PRF-N11 (F15.4) |

## Tokens que usan estos componentes

Nombres del Figma (Foundations/02 · Colour). En Compose se acceden por el tema de `foundations.md`
(p. ej. `HbTheme.colors.bgSubtle`). Aquí van los valores para comprobar.

| Token | Claro | Oscuro |
|---|---|---|
| `bg/canvas` | #FFFFFF | #111111 |
| `bg/surface` | #FFFFFF | #1C1C1C |
| `bg/subtle` | #F4F4F4 | #2B2B2B |
| `bg/muted` | #E6E6E6 | #4D4D4D |
| `bg/inverse` | #111111 | #F4F4F4 |
| `bg/brand` | #E00038 | #E00038 |
| `bg/brand-subtle` | #FEF0EF | #55000F |
| `bg/error` | #D63A10 | #D63A10 |
| `bg/error-subtle` | #FEF0EC | #530E00 |
| `bg/success-subtle` | #E8F8EC | #012811 |
| `bg/warning-subtle` | #FEF1E1 | #805300 |
| `bg/info-subtle` | #EEF4FE | #00195F |
| `bg/overlay` | #111111 · 56 % | #111111 · 72 % |
| `content/primary` | #111111 | #FFFFFF |
| `content/secondary` | #4D4D4D | #CCCCCC |
| `content/tertiary` | #737373 | #949494 |
| `content/inverse` | #FFFFFF | #111111 |
| `content/inverse-secondary` | #CCCCCC | #4D4D4D |
| `content/on-brand` | #FFFFFF | #FFFFFF |
| `content/brand` | #E00038 | #FF7D7F |
| `content/error` | #AD2800 | #FF8063 |
| `content/success` | #016533 | #6EC088 |
| `content/info` | #0E47C6 | #7EA9FF |
| `border/default` | #E6E6E6 | #2B2B2B |
| `border/strong` | #CCCCCC | #4D4D4D |
| `border/brand` | #E00038 | #E00038 |
| `border/focus` | #0E47C6 | #7EA9FF |

Radios: `radius/2xs` 4 · `radius/xs` 8 · `radius/sm` 12 · `radius/md` 16 · `radius/xl` 24 · `radius/full`.
Espacios: escala de 4 (`space/2xs` 4 · `xs` 8 · `sm` 12 · `md` 16 · `lg` 20 · `xl` 24 · `2xl` 32).
Sombras: `Shadow/Raised` (sticky bars, cards destacadas) y `Shadow/Floating` (FAB, bottom sheet, tab bar flotante);
«en Dark la elevación se expresa con superficies más claras (Grey 800 → 700), la sombra apenas se percibe». Resuelto en F15.39: la superficie elevada es `bg/surface` también en Dark (lo que resuelven
las variables; `foundations.md` §1.4 y §3.4).

Tipografía (Foundations/03): **Title/L** Saira Condensed Bold 24/28 MAYÚS · **Title/M** Saira Condensed Bold 20/24
MAYÚS · **Body/M/Regular** Barlow 15/20 · **Body/M/SemiBold** Barlow SemiBold 15/20 · **Body/S/Regular** Barlow 13/16 ·
**Body/S/Bold** Barlow Bold 13/16 · **Label/L/Bold** Barlow Bold 15/20 4 % MAYÚS · **Label/M/Bold** Barlow Bold 13/16 4 %
MAYÚS · **Label/M/Underline** Barlow SemiBold 13/16 4 % MAYÚS subrayado · **Label/S/{Medium,SemiBold,Bold}** Barlow 11/16
6 % MAYÚS. Las mayúsculas las pone el estilo: los strings van en minúscula normal.

Iconos: Material Symbols Sharp, 24×24 salvo que se diga, color siempre con `content/*`. Nombres de
`Iconos · Equivalencias Android/iOS`.

---

# NAVEGACIÓN

## Header — `HbHeader`

- **Referencia**: `Navigation/Ficha · Header` (variantes r1c0–r1c1, y 1428–1720; claro/oscuro r2c0–r2c1, y 2002–2510;
  notas r3c0–r3c1) y `Navigation/Header` (hoja de variantes, 456×474). Uso real: Ranking/Flujo 01 (Large),
  Ranking/Flujo 05 (Compact), Login/Flujo 02 y Ajustes/Flujo 12 (Nav).
- **Qué es (literal)**: «Cabecera de pantalla. Large = pantallas principales del tab bar. Nav = pantallas internas con
  botón volver. Compact = versión colapsada al hacer scroll, con fondo oscuro fijo.»
- **Cuándo usarlo**: «Large en las pantallas del tab bar.» · «Nav en pantallas internas con botón volver.» · «Compact al
  hacer scroll.»
- **Cuándo no**: «Como cabecera de una hoja: usa Sheet Header.»

### Anatomía
1. **Overline** — «Texto superior opcional (Overline).» Solo se dibuja en Compact.
2. **Título** — «Título de la pantalla (Title).»
3. **Acciones** — «Hasta dos acciones (Action 1 y Action 2).» Solo icono.
(+ en Nav, botón volver a la izquierda.)

Ejes de variante: Plataforma (2) · Type (3). Propiedades: Title, Action 1, Action 2, Overline.

### Variantes Android (medidas sobre ancho 390; alto sin contar la barra de estado)

| | Large | Nav | Compact |
|---|---|---|---|
| Alto | 56 | 52 | 56 |
| Fondo | `bg/canvas` | `bg/canvas` | **#111111 fijo** (no cambia con el tema) |
| Volver | — | `arrow_back` 24, x = 16 (centro a 28), `content/primary` | — |
| Overline | — | — | Label/S, #CCCCCC fijo, x = 16, línea base a 19 |
| Título | Title/L 24/28, `content/primary`, x = 16, línea base a 36 (centrado vertical) | Title/M 20/24, `content/primary`, x = 52, línea base a 33 (centrado) | Title/M 20/24, #FFFFFF fijo, x = 16, línea base a 44 |
| Tras el título | — | — | `keyboard_arrow_down` 20, #FFFFFF, ~6 dp después del texto, centrado con las mayúsculas del título |
| Acciones | iconos 24, `content/primary` | igual | iconos 24, #FFFFFF |

- **Posición de las acciones** (las tres variantes): icono derecho con el centro a 28 del borde derecho; el izquierdo a
  44 del anterior (centros a 72 y 28 del borde). En el ejemplo: `search` y `notifications` (relleno) con Badge.
- **Badge** sobre la campana (componente Badge de `ds-actions.md`): círculo 16, `bg/brand`, número Label 11 blanco,
  con aro de 2 dp del color del fondo del Header (blanco en claro, #111111 en oscuro y en Compact). Centro desplazado
  (+14, −10) respecto al centro del icono.
- **iOS (solo referencia)**: botones Glass circulares de 48 (blanco · 10 % + borde #E6E6E6 en claro; #1C1C1C + borde
  #2B2B2B en oscuro) y, en Nav, título centrado con botón volver Glass `chevron.left`. **No aplica a Android.**

### Claro / oscuro
- Large y Nav: oscuro = fondo #111111 (`bg/canvas`), título e iconos #FFFFFF.
- Compact: idéntico en los dos temas (#111111 / #FFFFFF / overline #CCCCCC). En oscuro no se distingue del fondo de la
  página; es así en el Figma.
- El aro del Badge toma el color del fondo del Header.

### Comportamiento
- **Scroll (Ranking/Flujo 05, literal)**: «Al hacer scroll la cabecera se colapsa: el carrusel desaparece y queda una
  barra oscura fija con la sección y el ejercicio (tap → "Todos los ejercicios") y búsqueda.» En Ranking la Compact
  lleva overline «Ranking · {n} competidores», título = ejercicio («Sentadilla») con chevron, y una sola acción
  (`search`). La zona de la barra de estado sobre la Compact también es #111111.
- **Compact con búsqueda** (Ranking/Flujo 05, última pantalla): el Search Field oscuro «Buscar competidor o círculo»
  aparece **debajo** de la Compact, dentro del mismo fondo #111111. Es una ranura inferior, no otra variante.
- Umbral y animación del colapso: **no definidos** en el Figma (ver Preguntas). Propuesta: pasar a Compact cuando el
  bloque Large + hero sale de pantalla, con fundido de 200 ms.
- Pulsado de acciones: ripple estándar (no dibujado).

### Accesibilidad
- Figma: «Las acciones solo icono necesitan etiqueta accesible.» → `contentDescription` obligatoria en cada acción
  (p. ej. «Buscar», «Notificaciones, 2 sin leer»), y «Volver» en la flecha.
- Título con `semantics { heading() }`.
- Zona táctil 48 dp: con centros a 44 dp las dos zonas se solapan 4 dp; usar `IconButton` de 48 y aceptar el solape o
  separar los centros a 48 (4 dp de diferencia con el Figma). Elegir lo segundo si hay dudas de pulsación.

### Android
- Figma Android: «Cabecera con estructura Material e identidad HitBosss.» Se construye propia (Row) porque las alturas
  (56/52) y la Compact de dos líneas no encajan en `TopAppBar`/`LargeTopAppBar`.
- Edge-to-edge: el fondo del Header se extiende por debajo de la barra de estado (`windowInsetsPadding(statusBars)` dentro
  del fondo). Iconos de la barra de estado: oscuros sobre Large/Nav en claro, claros sobre Large/Nav en oscuro y
  **siempre claros con Compact** (ver Status Bar).

### API Compose propuesta
```kotlin
enum class HbHeaderType { Large, Nav, Compact }

data class HbHeaderAction(
    val icon: ImageVector,              // Material Symbols Sharp
    val contentDescription: String,
    val onClick: () -> Unit,
    val badgeCount: Int? = null,        // Badge de ds-actions
)

@Composable
fun HbHeader(
    title: String,
    type: HbHeaderType,
    modifier: Modifier = Modifier,
    overline: String? = null,                    // el Figma solo lo pinta en Compact
    onBack: (() -> Unit)? = null,                // obligatorio si type == Nav
    onTitleClick: (() -> Unit)? = null,          // Compact: muestra el chevron y hace el título pulsable
    actions: List<HbHeaderAction> = emptyList(), // máximo 2 (require)
    windowInsets: WindowInsets = WindowInsets.statusBars,
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null, // p. ej. Search Field bajo la Compact
)
```

## Sheet Header — `HbSheetHeader` (+ contenedor `HbModalSheet`)

- **Referencia**: `Navigation/Ficha · Sheet Header` (variantes r1c0, y 1290–1400; claro/oscuro r1c0–r2c1, y 1691–1950;
  notas r2c0–r2c1) y `Navigation/Sheet Header` (422×189). Uso real: Ranking/Flujo 04 (hoja «Ordenar por»).
- **Qué es (literal)**: «Cabecera de las hojas. Android: asa, título y «Cerrar». iOS: asa, botón Glass con xmark a la
  izquierda y título centrado.»
- **Cuándo usarlo**: «Parte superior de todas las hojas modales.» **Cuándo no**: «Como cabecera de pantalla: usa Header.»

### Anatomía
1. **Asa** — «Indicador para arrastrar la hoja (Handle).»
2. **Fila** — «Título y botón de cerrar (Show close).»

Ejes: Plataforma (2). Propiedades: Title, Show close.

### Medidas Android (relativas al borde superior de la hoja, ancho 390)
- **Asa**: 36 × 4, radio 2, centrada, a 8 del borde superior. Color `border/strong` (#CCCCCC claro / #4D4D4D oscuro).
- **Título**: Label/L/Bold (Barlow Bold 15/20, MAYÚS), `content/primary`, x = 16, línea base a 44.
- **«Cerrar»**: Label/M/Underline (Barlow SemiBold 13/16, MAYÚS, subrayado), `content/primary`, alineado a la derecha
  con 16 de margen, línea base a 43. Es texto, no icono. Oculto si Show close = false.
- El contenido de la hoja empieza a 68 del borde superior (en «Ordenar por», la primera opción).

### Contenedor de hoja (no es componente del DS; medido en Ranking/Flujo 04)
- Hoja a ancho completo, esquinas superiores radio 24 (`radius/xl`, «Bottom sheet»), fondo #FFFFFF en claro. En oscuro
  no está dibujada: propuesta `bg/surface` (#1C1C1C), coherente con «Elevation». Velo detrás: `bg/overlay`.
- iOS: «Esquinas de la hoja de 34» (solo iOS).

### Claro / oscuro
Claro: título y «Cerrar» #111111, asa #CCCCCC. Oscuro: título y «Cerrar» #FFFFFF, asa #4D4D4D.

### Accesibilidad
- Figma: «El botón de cerrar necesita etiqueta accesible.» → «Cerrar» con `Role.Button`; zona táctil mínima 48 dp
  (el texto mide ~51×11: ampliar el área con `minimumInteractiveComponentSize`).
- El asa mantiene las acciones de semántica de Material (expandir/contraer/cerrar).
- Título como `heading()`.

### Android
- `ModalBottomSheet(dragHandle = { HbSheetHandle() }, containerColor = bg/surface, scrimColor = bg/overlay,
  shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))`. No usar `BottomSheetDefaults.DragHandle()` tal cual:
  su relleno vertical (22 dp) y tamaño (32×4) no cuadran con el Figma (8 dp arriba, 36×4).
- iOS: botón Glass 48 con `xmark` a la izquierda y título centrado. No aplica.

### API Compose propuesta
```kotlin
@Composable
fun HbSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    showClose: Boolean = true,
    onClose: () -> Unit = {},
    closeLabel: String = stringResource(R.string.common_close), // «Cerrar»
)

@Composable fun HbSheetHandle(modifier: Modifier = Modifier) // 36×4, top 8, border/strong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HbModalSheet(
    onDismissRequest: () -> Unit,
    title: String?,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    showClose: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
)
```

## Tab Bar — `HbNavigationBar`

- **Referencia**: `Navigation/Ficha · Tab Bar` (anatomía r0c0–r1c0, y 860–1100; variantes r1c0–r2c0, y 1382–1960;
  claro/oscuro r2c0–r3c1, y 2225–3200; notas r3c0–r3c1, y 3454–3510) y `Navigation/Tab Bar` (456×954). Uso real:
  Ranking/Flujo 01 y 05, Metricas/Fisico/Flujo 01, Perfil/Flujo 01.
- **Qué es (literal)**: «Navegación principal de la app. Android: Navigation bar de Material 3, 390×96 (80 de barra + 16
  de inset), con etiquetas siempre visibles. iOS: cápsula flotante de vidrio.»
- **Cuándo usarlo**: «Navegar entre las secciones principales: Ranking, Perfil, Comunidad y Progreso.»
- **Cuándo no**: «Más de cuatro secciones.» · «Dentro de hojas o diálogos.»

### Anatomía
1. **Items** — «Un Tab Bar Item por sección.»
2. **Home indicator** — «Zona inferior reservada por el sistema.»

Ejes: Plataforma (2) · Active (4). Sin propiedades adicionales.

### Pestañas: lo que dibuja el Figma y lo que se construye

**Figma (DS y todas las pantallas)**, de izquierda a derecha:

| # | Etiqueta (texto) | Icono Android | Equivalente iOS |
|---|---|---|---|
| 1 | Ranking | `leaderboard` (relleno) | `chart.bar.fill` |
| 2 | Comunidad | `groups` | `person.3.fill` |
| 3 | Progreso | `monitoring` | `chart.line.uptrend.xyaxis` |
| 4 | Perfil | `account_circle` | `person.crop.circle.fill` |

Variantes Active = Ranking, Comunidad, Progreso, Perfil. Las 91 barras dibujadas en pantallas llevan las cuatro.

**4.0 de producto (Comunidad sale de la app)** — propuesta, pendiente de que el Figma la refleje:

| # | Etiqueta | Icono | Destino |
|---|---|---|---|
| 1 | Ranking | `leaderboard` | Ranking (pantalla inicial) |
| 2 | Progreso | `monitoring` | Métricas (Físico / Fuerza) — hoy «Métricas» |
| 3 | Perfil | `account_circle` | Mi ficha |

- **«Subir Hit» en Android no es una pestaña**: es el **FAB** (`HbFab`, `ds-actions.md`): «Flota 16 px por encima de la
  Navigation bar, a la derecha.» En las pantallas solo aparece en **Ranking** (Ranking/Flujo 01 y 05: FAB 56×56, radio
  16, `bg/brand`, icono `add` blanco, 16 sobre la barra y 16 del borde derecho). No aparece en Progreso ni en Perfil.
- **iOS**: cápsula flotante de vidrio con los iconos y, separada a su derecha, la pestaña prominente «Subir Hit» (círculo
  rojo de 72 con «+»): «Cápsula flotante de vidrio. «Subir Hit» va como pestaña prominente a su derecha.» No aplica.
- **Tablet / plegable** (Pantallas Especiales/00): «Compact: barra de navegación abajo y FAB, como hoy.» · «Medium,
  expanded y large: navigation rail a la izquierda con el FAB «Subir Hit» arriba (NavigationSuiteScaffold).» Detalle en
  `adaptive.md`.

### Medidas Android (Tab Bar.pdf)
- Barra: 390 × 96 en el diseño = **80 de barra + 16 de inset** (zona de gestos con el home indicator 108×4 a 6 del
  borde inferior, que dibuja el sistema). En código: 80 dp + `WindowInsets.navigationBars` real (no 16 fijos).
- Fondo `bg/subtle` (#F4F4F4 claro / #2B2B2B oscuro). En el PDF hay una sombra suave que asoma ~4 dp por encima de la
  barra.
- Items de igual ancho (390 / 4 = 97,5; con 3 pestañas, 130). Por item, medido desde el borde superior de la barra:
  - Indicador (píldora) 64 × 32, radio 16, a 12 del borde superior, centrado.
  - Icono 24 centrado en la píldora.
  - Etiqueta Label/S (11/16, 6 %, MAYÚS) centrada, caja de línea 48–64 (4 dp bajo la píldora), línea base a 60.
- Coincide con los valores por defecto de M3 `NavigationBar` (80 dp, indicador 64×32, icono 24, top 12, gap 4): solo
  cambian colores y tipografía.

### Estados y colores

| Parte | Activa · claro | Activa · oscuro | Inactiva · claro | Inactiva · oscuro |
|---|---|---|---|---|
| Píldora | `bg/brand-subtle` #FEF0EF | `bg/brand-subtle` #55000F | — | — |
| Icono | `content/brand` #E00038 | `content/brand` #FF7D7F | `content/secondary` #4D4D4D | `content/secondary` #CCCCCC |
| Etiqueta | `content/primary` #111111, **Label/S/Bold** | `content/primary` #FFFFFF, Label/S/Bold | `content/secondary` #4D4D4D, Label/S más fino (Medium o SemiBold, no se distingue en el PDF) | `content/secondary` #CCCCCC |

- La píldora activa lleva en el PDF una sombra suave alrededor (ver Preguntas).
- Animación al cambiar de pestaña: el Figma no dice nada. Se mantiene la de M3 (la píldora crece desde el centro).
- Transición entre pantallas de pestaña: no definida (hoy hay deslizamiento horizontal de 280 ms; ver Preguntas).

### Accesibilidad
- Figma: «Anunciar la pestaña activa y su posición.» → `NavigationBarItem` ya da `Role.Tab` y `selected`; añadir
  posición («pestaña 1 de 3») con `semantics { collectionItemInfo … }` o en el `contentDescription` del contenedor.
- Etiquetas siempre visibles en Android.

### Android
- Figma: «Navigation bar de Material 3. Tokens tab-bar/android/*.» (los tokens `tab-bar/android/*` no aparecen en
  Foundations; los valores son los de la tabla de arriba).
- `NavigationBar(containerColor = bg/subtle, tonalElevation = 0.dp, windowInsets = NavigationBarDefaults.windowInsets)`.

### API Compose propuesta
```kotlin
// F1.2: HbIcons son @DrawableRes Int (A14, foundations §4.2). En enums/datos, Int; en las API de componentes, Painter
// (`painterResource(HbIcons.X)`). Donde esta spec dice `ImageVector`, léase así.
enum class HbMainTab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    Ranking(R.string.tab_ranking, HbIcons.LeaderboardFill),   // relleno: el contorno `Leaderboard` no lo dibuja el Figma
    Progress(R.string.tab_progress, HbIcons.Monitoring),   // «Progreso» (hoy tab_metrics = «Métricas»)
    Profile(R.string.tab_profile, HbIcons.AccountCircleFill),
}

@Composable
fun HbNavigationBar(
    selected: HbMainTab,
    onSelect: (HbMainTab) -> Unit,
    modifier: Modifier = Modifier,
    tabs: List<HbMainTab> = HbMainTab.entries,
)
```
Con `Scaffold(bottomBar = { HbNavigationBar(…) }, floatingActionButton = { if (selected == Ranking) HbFab(…) },
floatingActionButtonPosition = FabPosition.End)`.

## Tab Bar Item — `HbNavigationBarItem`

- **Referencia**: `Navigation/Ficha · Tab Bar Item` (variantes r1c0, y 1202–1600; claro/oscuro r2c0–r2c1, y
  1877–2140; notas r2c0–r2c1) y `Navigation/Tab Bar Item` (820×130).
- **Qué es (literal)**: «Pestaña del tab bar. Active: píldora con icono y etiqueta. Inactive: solo icono, de 48×48
  (área táctil mínima).» (La parte «solo icono» es de iOS: en Android la inactiva lleva icono y etiqueta.)
- **Cuándo usarlo**: «Pieza del Tab Bar: una por sección principal.» **Cuándo no**: «Suelto en una pantalla.» · «Más
  pestañas de las que caben en el Tab Bar.»

### Anatomía
1. **Indicador** — «Píldora de la pestaña activa.»
2. **Icono** — «Intercambiable (Icon).»
3. **Etiqueta** — «Visible en Active. En Inactive se mantiene como capa oculta (Show label).»

Ejes: Plataforma (2) · State (2) · Focus (2). Propiedades: Label, Icon, Show label. «Focus = On muestra el anillo de
foco (teclado, TalkBack, acceso total con teclado).»

### Medidas y estados Android
- Caja del item 64 × 64: píldora 64×32 arriba a 12, icono 24 centrado en ella, etiqueta Label/S debajo (línea base a 60
  del borde superior de la barra). Colores: los de Tab Bar.
- **Focus On**: anillo cuadrado de 2 dp `border/focus` (#0E47C6 claro), por fuera de la caja de 64×64 (68×68), sin
  radio. En iOS el anillo sigue la forma de la píldora o del círculo de 52.
- Pulsado: ripple de M3 limitado a la píldora (no dibujado).

### Accesibilidad
«La etiqueta oculta de Inactive es la que anuncia el lector de pantalla.» En Android la etiqueta es visible: es la que
se anuncia.

### Notas del Figma
Android: «Activa: píldora clara sobre cápsula oscura. Tokens tab-bar/android/*.» iOS: «Activa: píldora oscura sobre
cápsula liquid glass. Tokens tab-bar/ios/*.» (La nota de Android no cuadra con el dibujo; ver Preguntas.)

### API Compose propuesta
```kotlin
@Composable
fun RowScope.HbNavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
)
```
(Envuelve `NavigationBarItem` con `NavigationBarItemDefaults.colors(...)` de la tabla y etiqueta con el estilo
Label/S/Bold o Label/S según `selected`.)

## Status Bar — política `HbSystemBars` (no es un componente)

- **Referencia**: `Navigation/Ficha · Status Bar` (variantes r1c0, y 1326–1500; claro/oscuro r2c0, y 1791–2120; notas
  r2c0–r2c1) y `Navigation/Status Bar` (456×290).
- **Qué es (literal)**: «Barra de estado del sistema: referencia visual, no se implementa. Default sigue el modo; On media
  = blanco sobre foto o vídeo.»
- **Cuándo usarlo**: «Mostrarla en los diseños para respetar el espacio superior.» · «On media sobre fotos y vídeo.»
  **Cuándo no**: «Implementarla: la dibuja el sistema.»
- Anatomía: «Hora — Reloj del sistema (Time).» · «Indicadores — Cobertura, conexión y batería (Indicators).»
- Ejes: Plataforma (2) · Type (2: Default, On media).
- Medidas: Android dibujada a **40** de alto (hora Barlow 13, cámara perforada centrada); iOS a 48. Notas: «Altura 48 en
  el diseño.» (las dos). En código siempre `WindowInsets.statusBars`.
- Accesibilidad: «No es interactiva.»

### Comportamiento Android (edge-to-edge)
- Barra de estado transparente; el contenido dibuja detrás y cada Header aplica el inset dentro de su fondo.
- Color de los iconos del sistema:
  - **Default**: sigue el tema → oscuros en claro, claros en oscuro.
  - **Compact** visible (fondo #111111) → claros, en los dos temas.
  - **On media** (foto o vídeo a sangre: Ver Hit, foto de perfil, hero de Ranking si queda bajo la barra) → claros.
- La zona de gestos inferior también es transparente; la pinta la `NavigationBar` (Tab Bar) o el fondo de la pantalla.

### API propuesta
```kotlin
enum class HbStatusBarStyle { Default, Light /* iconos claros: Compact u On media */ }

@Composable fun HbSystemBars(style: HbStatusBarStyle = HbStatusBarStyle.Default)
// Efecto por pantalla que fija WindowInsetsControllerCompat.isAppearanceLightStatusBars
// según style y el tema (Default: = !darkTheme; Light: false).
```

## Page Indicator — `HbPageIndicator`

- **Referencia**: `Navigation/Ficha · Page Indicator` (variantes r1c0, y 1142–1185; claro/oscuro r1c0, y 1474–1500;
  notas r1c0–r2c0) y `Navigation/Page Indicator` (450×70). Uso real: hero de Ranking/Flujo 01 y carrusel de
  Metricas/Fisico/Flujo 01.
- **Qué es (literal)**: «Indicador de carrusel. El paso activo es la barra de 20 px.» Marca pura, Android e iOS idénticos.
- **Cuándo usarlo**: «Carruseles y onboarding con 3, 5, 9 o 13 pasos.» **Cuándo no**: «Más de 13 pasos.» · «Como
  navegación: es solo un indicador.»
- Anatomía: «Activo — Barra de 20 px.» · «Puntos — Resto de pasos.»
- Ejes: Items (4: 3, 5, 9, 13). Notas: «Igual en Android e iOS.» · «La variante Items indica el número de pasos.»

### Medidas y colores
- Activo: 20 × 4, radio 2. Puntos: 4 × 4, radio 2. Separación 4. Alto 4. Ancho total = 20 + (n − 1) × 8.
- El activo va en la posición del paso actual (en el DS siempre el primero).
- Claro: activo `content/primary` #111111; puntos **#6B6B6B** (no es un token; el más cercano es `content/tertiary`
  #737373). Oscuro: activo #FFFFFF; puntos #949494 (`content/tertiary`).
- Sobre foto/vídeo (hero de Ranking) se usan los colores del oscuro.
- Animación entre pasos: no definida. Propuesta: animar ancho (4 ↔ 20) y color en 200 ms.

### Accesibilidad
«Anunciar «paso X de N» en el contenedor del carrusel.» El indicador en sí es decorativo (`clearAndSetSemantics {}`)
y el `contentDescription`/`stateDescription` va en el `HorizontalPager`.

### API Compose propuesta
```kotlin
@Composable
fun HbPageIndicator(
    pageCount: Int,          // 1..13 (require); el DS dibuja 3, 5, 9 y 13
    currentPage: Int,
    modifier: Modifier = Modifier,
    onMedia: Boolean = false, // colores del oscuro sobre foto/vídeo
)
```

---

# FEEDBACK

## Alert — `HbAlert`

- **Referencia**: `Feedback/Ficha · Alert` (anatomía r0c0, y 804–878; variantes r1c0–r1c1, y 1411–1610; claro/oscuro
  r2c0–r2c1, y 1885–2240; notas r2c0) y `Feedback/Alert` (424×354). Uso real: «IMC bajo» (tipo Info, sin cerrar) en
  Metricas/Fisico/Flujo 01.
- **Qué es (literal)**: «Mensaje en línea de estado. Icono, color y texto siempre juntos. Error usa el rojo-naranja, no el
  rojo de marca.» Android e iOS idénticos.
- **Cuándo usarlo**: «Mensajes de estado dentro de una pantalla.» **Cuándo no**: «Avisos temporales: usa Toast.» ·
  «Confirmaciones que bloquean: usa Dialog.»
- Anatomía: «Icono — Siempre presente: el color nunca va solo.» · «Texto — Título y mensaje opcional (Show message).» ·
  «Cerrar — Opcional (Close).»
- Ejes: Type (4: Success, Warning, Error, Info). Propiedades: Title, Message, Close, Show message.
- Notas: «Igual en Android e iOS.» · «Sin botón de acción.» Accesibilidad: «Error siempre con icono y texto.»

### Medidas
- Ancho del contenedor (358 en el DS = pantalla − 2 × 16). Alto según contenido (74 con título + mensaje de 2 líneas).
  Radio 12 (`radius/sm`). Sin borde ni sombra.
- Padding: 12 arriba y abajo, 16 a izquierda y derecha.
- Icono de tipo 20 × 20 a x = 16, y = 12. Texto empieza en x = 48 (icono + 12).
- Título: Body/S/Bold (13/16), `content/primary`. Mensaje: Body/S/Regular (13/16), `content/secondary`, 2 dp bajo el
  título. Texto alineado a la izquierda.
- Cerrar (opcional): `close` 20, `content/secondary`, a 16 del borde derecho y 12 del superior.

### Tipos

| Type | Fondo claro / oscuro | Icono | Color icono claro / oscuro |
|---|---|---|---|
| Success | `bg/success-subtle` #E8F8EC / #012811 | `check` | `content/success` #016533 / #6EC088 |
| Warning | `bg/warning-subtle` #FEF1E1 / #805300 | `warning` (relleno) | `content/primary` #111111 / #FFFFFF |
| Error | `bg/error-subtle` #FEF0EC / #530E00 | `error` (contorno) | `content/error` #AD2800 / #FF8063 |
| Info | `bg/info-subtle` #EEF4FE / #00195F | `info` (relleno) | `content/primary` #111111 / #FFFFFF |

Título claro #111111 / oscuro #FFFFFF; mensaje y cerrar claro #4D4D4D / oscuro #CCCCCC.

### Textos del ejemplo
Título «Hit verificado» · mensaje «Tu levantamiento ya cuenta en el ranking global.»

### Accesibilidad / Android
- Contenedor con `liveRegion = Polite` si aparece dinámicamente; el tipo se anuncia en el texto (no solo color).
- Cerrar con `contentDescription` «Cerrar». Zona táctil 48.
- Componente propio (no hay equivalente M3).

### API Compose propuesta
```kotlin
enum class HbAlertType { Success, Warning, Error, Info }

@Composable
fun HbAlert(
    type: HbAlertType,
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,          // Show message
    onClose: (() -> Unit)? = null,    // Close; null = sin aspa
)
```

## Toast — `HbToast` + `HbToastHost`

- **Referencia**: `Feedback/Ficha · Toast` (anatomía r0c0–r0c1, y 828–884; variantes r1c0, y 1450–1740; claro/oscuro
  r2c0–r2c1, y 2028–2460; notas r3c0–r3c1) y `Feedback/Toast` (408×464). Uso real: Metricas/Fisico/Flujo 01 (error sobre
  la barra inferior), Login/Flujo 02 (sin conexión sobre el botón principal), Ranking/Flujo 12 («Registro
  actualizado»).
- **Qué es (literal)**: «Android: snackbar inferior, fondo invertido, firma slash a la izquierda y acción opcional. iOS:
  cápsula glass superior, bajo la Dynamic Island, sin acción. Error siempre con icono.»
- **Cuándo usarlo**: «Avisar de que algo ha pasado: subida, error, conexión.» **Cuándo no**: «Decisiones que requieren
  respuesta: usa Dialog.» · «Mensajes que deben permanecer: usa Alert.»
- Anatomía: «Firma — Android: franja recta de 4 px a la izquierda.» · «Icono — Siempre presente en Error.» · «Mensaje —
  Texto corto.» · «Acción — Opcional en Android; en iOS no hay acción.»
- Ejes: Plataforma (2) · Type (3: Éxito, Error, Info).
- Notas Android: «Snackbar inferior, fondo invertido. La acción va en blanco (content/interface/inverse).» iOS: «Cápsula
  glass en la parte superior, bajo la Dynamic Island.» Accesibilidad: «Anunciar el mensaje sin robar el foco.»

### Medidas Android
- Ancho = pantalla − 32 (358 en 390), centrado. Alto mínimo **48** (hoja de variantes y pantallas) — la ficha lo dibuja a
  56 (ver Preguntas); crece con 2 líneas. Radio 8 (`radius/xs`). Fondo `bg/inverse` (#111111 claro / #F4F4F4 oscuro).
  Sombra suave (en el PDF, imagen que sobresale ~16 a los lados y ~22 por debajo: `Shadow/Floating`).
- **Franja**: 4 dp de ancho, alto completo, a la izquierda, recta (la recortan las esquinas del contenedor).
- **Icono** 20 × 20 a 20 del borde izquierdo (4 franja + 16), centrado vertical, color `content/inverse`.
- **Mensaje**: Body/M/SemiBold (15/20), `content/inverse`, empieza a 52 (icono + 12), hasta 2 líneas.
- **Acción**: Label/M/Bold (13/16, MAYÚS), `content/inverse`, alineada a la derecha con el texto acabando a 20 del
  borde, centrada vertical. Separación mínima con el mensaje: ≥ 16.
- **Posición**: abajo, 16 de margen lateral. Sobre la Tab Bar con ~10 de separación (Metricas/Fisico/Flujo 01); sin
  barra, por encima del botón principal fijo (~30 en Login/Flujo 02). Por encima del FAB si lo hay (propuesta).

### Tipos

| Type | Franja claro / oscuro | Icono (ejemplo) | Mensaje y acción del ejemplo |
|---|---|---|---|
| Éxito | `content/success` #016533 / #6EC088 | `check` | «Hit publicado en el ranking» · «VER» |
| Error | `bg/error` #D63A10 / #D63A10 | `error` (contorno) | «No se ha podido subir el vídeo» · «REINTENTAR» |
| Info | `bg/brand` #E00038 / #E00038 | `wifi_off` (según mensaje) | «Sin conexión. Guardaremos tus cambios» · «OK» |

Otros textos de pantallas: «Registro actualizado» (éxito sin acción); «No se ha podido guardar el peso» ·
«REINTENTAR»; «Sin conexión. Revisa tu red e inténtalo de nuevo» · «REINTENTAR».

### Comportamiento
- Entra y sale con la animación de `Snackbar` de M3. Uno a la vez (cola de `SnackbarHostState`).
- **Duración: no la da el Figma** («Se muestra unos segundos», Ranking/Flujo 12). Propuesta: sin acción
  `SnackbarDuration.Short` (4 s); con acción `Long` (10 s). Ver Preguntas.
- Tocar la acción la ejecuta y cierra el toast.

### iOS (referencia, no aplica)
Cápsula de 50 de alto, radio 25, fondo `bg/surface` con borde 1 (#CCCCCC / #4D4D4D), icono en círculo de 32 con el
fondo `*-subtle` del tipo, texto Body/M/SemiBold `content/primary`, arriba bajo la Dynamic Island, sin acción.

### Accesibilidad / Android
- `Snackbar` ya usa `liveRegion = Polite`: anuncia sin mover el foco.
- La acción es un botón de texto con zona táctil 48.
- `SnackbarHost` del `Scaffold` principal con `snackbar = { data -> HbToast(data) }` y tipo pasado en un
  `SnackbarVisuals` propio.

### API Compose propuesta
```kotlin
enum class HbToastType { Success, Error, Info }

data class HbToastVisuals(
    val type: HbToastType,
    override val message: String,
    override val actionLabel: String? = null,
    val icon: ImageVector? = null,           // por defecto: check / error / info
    override val duration: SnackbarDuration =
        if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Long,
    override val withDismissAction: Boolean = false,
) : SnackbarVisuals

@Composable fun HbToastHost(hostState: SnackbarHostState, modifier: Modifier = Modifier)
@Composable fun HbToast(data: SnackbarData, modifier: Modifier = Modifier)

suspend fun SnackbarHostState.showHbToast(
    type: HbToastType, message: String, actionLabel: String? = null,
): SnackbarResult
```

## Dialog — `HbDialog` (sustituye a `HitPopup`)

- **Referencia**: `Feedback/Ficha · Dialog` (anatomía r0c0–r1c0, y 800–1000; variantes r1c0–r2c0, y 1458–2030;
  claro/oscuro r2c0–r3c1, y 2347–3110; notas r3c0–r3c1) y `Feedback/Dialog` (374×1004). Uso real: Ajustes/Flujo 12
  («Cerrar sesión», con velo).
- **Qué es (literal)**: «Diálogo de confirmación o aviso. Android: diálogo de Material con identidad HitBosss. iOS: alerta
  nativa de iOS 27 con SF Pro. Destructive para acciones que no se pueden deshacer.»
- **Cuándo usarlo**: «Confirmar acciones que borran o no se pueden deshacer.» · «Avisos que requieren una decisión.»
  **Cuándo no**: «Avisos temporales: usa Toast.» · «Mensajes en línea: usa Alert.»
- Anatomía: «Texto — Título y mensaje (Title, Message).» · «Acciones — Botones del diálogo.»
- Ejes: Plataforma (2) · Type (2: Default, Destructive). Propiedades: Title, Message.
- Notas Android: «Dialog de Material con identidad HitBosss.» iOS: «Alerta nativa de iOS 27: ancho 300, radio 34, SF Pro,
  botones cápsula de 48 px apilados. El icono del destructivo está oculto.» Accesibilidad: «El foco entra en el diálogo
  al abrirse y vuelve al cerrar.»

### Medidas Android
- **Velo**: `bg/overlay` (#111111 al 56 % en claro, medido en Ajustes/Flujo 12; 72 % en oscuro).
- **Contenedor**: ancho 326 en pantalla de 390 (32 de margen a cada lado; en pantallas mayores, máx. 326–360,
  propuesta), centrado. Radio 16 (`radius/md`). Fondo `bg/surface` (#FFFFFF / #1C1C1C). Sin borde. Padding 24.
- **Icono (solo Destructive)**: `error` (contorno) 28 × 28 arriba a la izquierda, `content/error` (#AD2800 / #FF8063);
  16 de separación con el título.
- **Título**: Title/M (Saira Condensed Bold 20/24, MAYÚS), `content/primary`, a la izquierda.
- **Mensaje**: Body/M/Regular (15/20), `content/secondary` (#4D4D4D / #CCCCCC), 8 bajo el título, a la izquierda.
- **Botones**: 16 bajo el mensaje, en fila, **dos de igual ancho** con 8 de separación; alto 36, radio 8 (Button S de
  `ds-actions.md`), etiqueta Label/M/Bold (13/16, MAYÚS).
  - Izquierda «Cancelar»: secundario con contorno 1 dp `border/strong` (#CCCCCC / #4D4D4D), fondo transparente,
    texto `content/primary`.
  - Derecha, Default «Confirmar»: `bg/brand` #E00038, texto `content/on-brand`.
  - Derecha, Destructive «Eliminar»: `bg/error` #D63A10 (igual en los dos temas), texto `content/on-brand`.
- Alto resultante: Default 172, Destructive 216 (con 2 líneas de mensaje).

### Textos
- Ejemplo DS: título «¿Quieres cerrar sesión?» · mensaje «Si mantienes tu sesión iniciada, podrás consultar el ranking
  más rápido.» · «Cancelar» · «Confirmar» (Default) · «Eliminar» (Destructive, con el mismo título de ejemplo).
- En Ajustes/Flujo 12 el botón de confirmar dice «Cerrar sesión» (la etiqueta es siempre la acción concreta).

### Comportamiento
- Tocar fuera o «atrás» = cancelar (como hoy `HitPopup` con `allowDismissOnBackground`); en Destructive, propuesta: no
  cerrar tocando fuera.
- Animación: la de `Dialog` de Compose (fundido + escala). No hay especificación.

### iOS (referencia, no aplica)
Ancho 300, radio 34, título y mensaje SF Pro, botones cápsula de 48 apilados (Confirmar `bg/brand` arriba, Cancelar gris
abajo; Destructive: «Eliminar» en rojo-naranja sobre gris, sin icono).

### Accesibilidad
- Foco al primer elemento al abrir y vuelta al origen al cerrar (lo hace `Dialog`).
- `paneTitle` = título; el icono destructivo es decorativo (el título y el botón lo explican).

### API Compose propuesta
```kotlin
enum class HbDialogType { Default, Destructive }

@Composable
fun HbDialog(
    type: HbDialogType,
    title: String,
    message: String,                       // admite AnnotatedString en una sobrecarga (como HitPopup)
    confirmText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String? = stringResource(R.string.common_cancel), // «Cancelar»; null = un solo botón (ver Preguntas)
    onDismiss: () -> Unit = onDismissRequest,
    dismissOnClickOutside: Boolean = type == HbDialogType.Default,
)
```

## Empty State — `HbEmptyState` (sustituye a `ErrorConnectionView`)

- **Referencia**: `Feedback/Ficha · Empty State` (anatomía r0c0–r1c0; variantes r1c0–r3c0, y 1600–2930; claro/oscuro
  r3c0–r6c1, y 3211–5340; notas r6c0–r6c1) y `Feedback/Empty State` (812×1642).
- **Qué es (literal)**: «Pantalla sin contenido. Si falta contenido (Vacío, Primero, Sin resultados) se usa el «fantasma»
  del contenido que aparecerá. Los casos de sistema (Error, Sin conexión, Permiso) tienen su propio emblema.» Marca pura,
  Android e iOS idénticos.
- **Cuándo usarlo**: «Listas o pantallas sin contenido.» · «Errores, falta de conexión o permisos.» **Cuándo no**:
  «Mientras carga: usa Skeleton.»
- Anatomía: «Emblema — Fantasma del contenido o emblema de sistema según Type.» · «Texto — Título y mensaje.» ·
  «Acciones — Botones para salir de la situación.»
- Ejes: Type (7). Notas: «Igual en Android e iOS.» · «Elegir la variante de Empty State · Fantasma que se parezca al
  contenido.» Accesibilidad: «Error y Sin conexión siempre con texto y una acción.»

### Tipos, textos y acciones (literales del DS)

| Type | Emblema | Título | Mensaje | Acciones |
|---|---|---|---|---|
| Vacío | Fantasma Filas | «TODAVÍA NO HAY HITS» | «Nadie ha subido un Hit en este ejercicio. Graba el tuyo y abre el ranking.» | — |
| Primero | Fantasma Filas · Primero | «SÉ EL PRIMERO» | «El primer Hit marca el récord a batir. Todos los que vengan detrás irán a por ti.» | — |
| Sin resultados | Fantasma Filas + lupa | «SIN RESULTADOS» | «Ningún Hit coincide con estos filtros. Prueba a quitar alguno.» | — |
| Error | Sistema: `error` sobre `bg/error-subtle` | «ALGO HA FALLADO» | «No hemos podido cargar el ranking. Inténtalo de nuevo en unos segundos.» | «Reintentar» (primario) |
| Sin conexión | Sistema: `wifi_off` sobre `bg/subtle` | «SIN CONEXIÓN» | «Revisa tu conexión a internet. Te mostraremos los datos en cuanto vuelvas.» | «Reintentar» (primario) |
| Permiso | Sistema: `videocam_off` sobre `bg/subtle` | «NECESITAMOS TU CÁMARA» | «Para grabar un Hit, HitBosss necesita acceso a la cámara. Puedes cambiarlo en Ajustes.» | «Dar permiso» (primario) · «Ahora no» (secundario) |
| Invitado | Sistema: `person` sobre `bg/subtle` | «Crea tu cuenta» | «Con una cuenta subes Hits, entras en el ranking y sigues tu progreso. Sin ella puedes ver el ranking y los Hits de otros.» | «Crear cuenta» (primario) · «Iniciar sesión» (secundario) |

Los títulos los pone en mayúsculas el estilo; en `strings.xml` van en minúscula normal («Todavía no hay Hits»). Los
textos son del ranking: cada pantalla pasa los suyos (ver `ranking.md`, `metrics-*.md`…).

### Medidas (ancho del bloque 358, todo centrado)
- **Emblema de sistema**: círculo exterior 106 con borde 1 dp `border/default` (#E6E6E6 / #2B2B2B) y fondo transparente;
  disco interior 80 (13 de margen) en `bg/subtle` (#F4F4F4 / #2B2B2B) o, en Error, `bg/error-subtle` (#FEF0EC /
  #530E00); icono 32 centrado: `content/primary` (#111111 / #FFFFFF) o, en Error, `content/error` (#AD2800 / #FF8063).
- **Fantasma**: ver Empty State · Fantasma (254 de ancho).
- **Título**: Title/L (Saira Condensed Bold 24/28, MAYÚS), `content/primary`, 24 bajo el emblema.
- **Mensaje**: Body/M/Regular (15/20), `content/secondary` (#4D4D4D / #CCCCCC), 8 bajo el título, centrado, ancho máx.
  ~300.
- **Botones**: 32 bajo el mensaje; ancho 262, alto 44, radio 12, etiqueta Label/L/Bold (15/20, MAYÚS). Primario
  `bg/brand` + `content/on-brand`; secundario con contorno 1 dp `border/strong` (#CCCCCC / #4D4D4D), texto
  `content/primary`; 8 entre ambos (primario arriba). Son el Button de `ds-actions.md` (tamaño de 44).
- Posición en pantalla: centrado en el área de contenido (no lo fija el DS).

### Accesibilidad
- Emblema y fantasma decorativos; título `heading()`; el mensaje se lee después.
- Error y Sin conexión: siempre con acción «Reintentar».

### API Compose propuesta
```kotlin
enum class HbEmptyStateType { Empty, First, NoResults, Error, Offline, Permission, Guest }

data class HbEmptyAction(val label: String, val onClick: () -> Unit)

@Composable
fun HbEmptyState(
    type: HbEmptyStateType,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    ghost: HbGhostContent = HbGhostContent.Rows, // solo Empty / First / NoResults
    systemIcon: ImageVector? = null,             // por defecto: error / wifi_off / videocam_off / person
    primaryAction: HbEmptyAction? = null,
    secondaryAction: HbEmptyAction? = null,
)

object HbEmptyStateDefaults {        // atajos con los textos del DS
    @Composable fun Offline(onRetry: () -> Unit, modifier: Modifier = Modifier)
    @Composable fun Error(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier)
}
```

## Empty State · Fantasma — `HbEmptyGhost`

- **Referencia**: `Feedback/Ficha · Empty State · Fantasma` (variantes r1c0–r1c1, y 1330–1500; claro/oscuro r2c0–r2c1,
  y 1794–2000) y `Feedback/Empty State · Fantasma` (1152×184).
- **Qué es (literal)**: «Ilustración de «contenido que falta» para los empty states de Vacío, Primero y Sin resultados.
  Elige la variante que se parezca a lo que aparecerá: Filas, Fotos o Tarjetas.»
- **Cuándo usarlo**: «Filas para rankings y listas.» · «Fotos para fotos o Hits en cuadrícula.» · «Tarjetas para
  métricas y objetivos.» **Cuándo no**: «Errores de sistema: usa el emblema de Empty State.»
- Anatomía: «Filas — Bloques que imitan el contenido que aparecerá.» Ejes: Contenido (4: Filas, Filas · Primero, Fotos,
  Tarjetas). Accesibilidad: «Decorativo: el texto del Empty State lo explica.»

### Medidas y colores
Borde discontinuo 1 dp `border/strong` (#CCCCCC / #4D4D4D), trazos de ~4 con huecos de ~4; bloques `bg/subtle`
(#F4F4F4 / #2B2B2B); números Saira Condensed Bold 14 en **#6B6B6B** (claro) / #949494 (oscuro).

- **Filas**: 3 filas de 254 × 42, radio 12, 6 entre filas. Dentro: número («1», «2», «3») a x = 15; círculo 24 a
  x = 41; barra 96 × 8 radio 4 a x = 75; centrados en vertical. Opacidad de las filas: 100 %, 70 %, 40 %.
- **Filas · Primero**: como Filas, pero la fila 1 con borde **continuo** 1 dp `border/brand` #E00038, número
  `content/brand` (#E00038 / #FF7D7F), círculo y barra `bg/brand-subtle` (#FEF0EF / #55000F) y trofeo (`trophy` relleno,
  20) a 16 del borde derecho en `content/primary`. Filas 2 y 3 al 50 % y 30 %.
- **Sin resultados** (dentro de Empty State): Filas + círculo de 44 `bg/subtle` con aro de 2 dp del color del fondo y
  `search` 24 `content/primary`, centrado sobre la fila 2.
- **Fotos** (el .fig, F15.31): marco de 252 × 136 con 3 huecos de 72 × 96 (borde por dentro), radio 16, 12 entre
  ellos, a 12 de la izquierda y 20 de arriba; opacidad 100 %, 70 %, 40 %; icono `image` 24 `content/primary` centrado
  en el primero.
- **Tarjetas** (el .fig, F15.31): marco de 252 × 136 con 2 tarjetas de 252 × 60 (borde por dentro), radio 16, la
  primera a 8 de arriba y 8 entre ellas; opacidad 100 %, 60 %. Dentro: barra 64 × 8 en (16,16), bloque 40 × 12 en
  (16,32) y barra 120 × 8 en (116,36), todo radio 4.

### API Compose propuesta
```kotlin
enum class HbGhostContent { Rows, RowsFirst, Photos, Cards }

@Composable
fun HbEmptyGhost(content: HbGhostContent, modifier: Modifier = Modifier, showSearchBadge: Boolean = false)
```

## Skeleton — `HbSkeleton`

- **Referencia**: `Feedback/Ficha · Skeleton` (variantes r1c0–r1c1, y 1270–1660; claro/oscuro r2c0–r2c1, y 1933–2520;
  notas r3c0) y `Feedback/Skeleton` (440×430).
- **Qué es (literal)**: «Estado de carga. Bloques en background/interface/muted; el Shimmer se anima de izquierda a
  derecha en bucle.» Marca pura, Android e iOS idénticos.
- **Cuándo usarlo**: «Mientras carga una lista, una tarjeta o un Hero.» **Cuándo no**: «Errores o contenido vacío: usa
  Empty State.» · «Cargas muy cortas: puede parpadear.»
- Anatomía: «Bloques — Formas en background/interface/muted que imitan el contenido.» · «Shimmer — Brillo que recorre los
  bloques de izquierda a derecha.»
- Ejes: Type (4: Fila ranking, Hero, Tarjeta, Texto). Notas: «Igual en Android e iOS.» · «Animación en bucle lineal.»
  Accesibilidad: «Reducir movimiento: mostrar los bloques sin brillo.»

### Colores
Bloques `bg/muted` (#E6E6E6 / #4D4D4D) — «background/interface/muted» es el nombre antiguo de `bg/muted`.
Fondos: `bg/surface` (#FFFFFF / #1C1C1C).
**Shimmer**: banda de 120 dp de ancho con degradado horizontal blanco #FFFFFF de 0 % → **35 %** (centro) → 0 %, igual en
claro y oscuro; recorre el componente de izquierda a derecha, en bucle, lineal. Duración: no definida (propuesta
1200 ms).
**App (F15.41)**: en oscuro el centro baja al 10 % (al 35 % sobre `bg/muted` #4D4D4D deslumbra); en «Para diseño».

### Tipos (medidas)
- **Fila ranking** (358 × 64, fondo `bg/surface`, divisor inferior `border/default`): bloque de posición 16 × 14 (radio 4)
  a x = 16 centrado; avatar círculo 40 a x = 44; línea 112 × 12 a (96, 16,5) y línea 80 × 10 a (96, 36,5); a la
  derecha, 56 × 16 a (y 14,5) y 40 × 10 a (y 38,5), alineados a 16 del borde. Todo radio 4 salvo el avatar.
- **Hero** (390 × 200, a sangre, fondo `bg/muted`, bloques en `bg/canvas` claro / `bg/surface` #1C1C1C oscuro): 64 × 10 a
  (16,16); bloque inclinado (paralelogramo) 199 × 36 a (16,38); 120 × 12 a (16,86). Radio 4.
- **Tarjeta** (358 × 198, `bg/surface`, borde 1 dp `border/default`, radio 12, padding 16): 80 × 10; a 12, rectángulo
  326 × 96 radio 8; a 12, 200 × 12; a 12, 140 × 10.
- **Texto**: 3 líneas de 12 de alto (radio 4), anchos 358, 320 y 220 (100 %, ~90 %, ~60 %), 12 entre líneas.

### Accesibilidad / Android
- Un solo `contentDescription` «Cargando» en el contenedor; bloques ocultos a TalkBack.
- Reducir movimiento (`Settings.Global.ANIMATOR_DURATION_SCALE == 0` o «Quitar animaciones»): bloques sin brillo.
- Shimmer con `rememberInfiniteTransition` + `Brush.linearGradient` desplazado (`LinearEasing`, `RepeatMode.Restart`).

### API Compose propuesta
```kotlin
enum class HbSkeletonType { RankingRow, Hero, Card, Text }

@Composable fun HbSkeleton(type: HbSkeletonType, modifier: Modifier = Modifier)
@Composable fun HbSkeletonBlock(width: Dp, height: Dp, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(4.dp))
fun Modifier.hbShimmer(enabled: Boolean = true): Modifier
```

## Spinner — `HbSpinner`

- **Referencia**: `Feedback/Ficha · Spinner` (variantes r1c0, y 1178–1380; claro/oscuro r1c0, y 1668–1710; notas
  r2c0) y `Feedback/Spinner` (264×264).
- **Qué es (literal)**: «Indicador de carga indeterminado: un arco de 270° sobre una pista tenue, que gira de forma
  continua y lineal. Brand, Neutral dentro de botones o campos e Inverse sobre fondos de color.» Marca pura.
- **Cuándo usarlo**: «Carga de duración desconocida: pantallas, botones y campos.» · «Neutral dentro de botones y Inverse
  sobre fondos de color.» **Cuándo no**: «Carga con porcentaje conocido: usa Progress Bar.» · «Cargas de listas o
  tarjetas: usa Skeleton.»
- Anatomía: «Pista — Anillo tenue del mismo color (20 %).» · «Arco — Arco de 270° que gira de forma continua.»
- Ejes: Tone (3) · Size (3).
- Notas: «Igual en Android e iOS.» · «Una vuelta cada 800 ms, lineal (token motion/duration/spinner).» Accesibilidad:
  «Anunciar «cargando».» · «Con reducir movimiento, mostrar el arco sin girar.»

### Medidas y colores
| Size | Diámetro | Grosor (medido) |
|---|---|---|
| S | 16 | 2 |
| M | 24 | 2,5 |
| L | 40 | 3 |

- Arco de 270°, extremos rectos (sin redondear); en reposo va de las 12 en punto, en sentido horario, hasta las 9.
- Pista: círculo completo del mismo color al 20 %.

| Tone | Claro | Oscuro |
|---|---|---|
| Brand | `content/brand` #E00038 | #FF7D7F |
| Neutral | `content/secondary` #4D4D4D | #CCCCCC |
| Inverse | `content/inverse` #FFFFFF | #111111 |

### Android
- Propio con `Canvas` (`drawArc` 270°, `StrokeCap.Butt`) y rotación `infiniteRepeatable(tween(800, easing = LinearEasing))`.
  No usar `CircularProgressIndicator` (su arco cambia de longitud).
- `semantics { contentDescription = "Cargando"; progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }`.

### API Compose propuesta
```kotlin
enum class HbSpinnerTone { Brand, Neutral, Inverse }
enum class HbSpinnerSize(val diameter: Dp, val stroke: Dp) { S(16.dp, 2.dp), M(24.dp, 2.5.dp), L(40.dp, 3.dp) }

@Composable
fun HbSpinner(
    modifier: Modifier = Modifier,
    tone: HbSpinnerTone = HbSpinnerTone.Brand,
    size: HbSpinnerSize = HbSpinnerSize.M,
)
```

## Progress Bar — `HbProgressBar`

- **Referencia**: `Feedback/Ficha · Progress Bar` (variantes r1c0, y 1311–1370; claro/oscuro r1c0, y 1645–1740; notas
  r2c0) y `Feedback/Progress Bar` (406×164).
- **Qué es (literal)**: «Barra de progreso determinado de 4 px: pista en background/interface/muted y relleno en el rojo
  de marca. El diseño muestra pasos del 25 %; en código el valor es continuo.» Marca pura.
- **Cuándo usarlo**: «Subida del Hit y otras cargas con porcentaje conocido.» **Cuándo no**: «Sin porcentaje conocido:
  usa Spinner.» · «Como separador: usa Divider.»
- Anatomía: «Pista — Barra de 4 px en background/interface/muted.» · «Progreso — Relleno en el rojo de marca.»
- Ejes: Valor (5: 0, 25, 50, 75, 100). Notas: «Igual en Android e iOS.» · «Valor continuo en código.» Accesibilidad:
  «Anunciar el porcentaje, no solo el color.»

### Medidas y colores
- Alto 4, radio 2 (pista y relleno con extremos redondeados), ancho del contenedor (358 en el DS).
- Pista `bg/muted` (#E6E6E6 / #4D4D4D). Relleno `bg/brand` #E00038 en los dos temas. Relleno desde la izquierda.
- Animación del valor: no definida; propuesta `animateFloatAsState` de 200 ms.

### API Compose propuesta
```kotlin
@Composable
fun HbProgressBar(progress: () -> Float, modifier: Modifier = Modifier) // 0f..1f, con progressBarRangeInfo
```

---

## Código Android actual: qué se sustituye

| Hoy | Dónde | 4.0 |
|---|---|---|
| `HitPopup` (equivalente al Popup de iOS 3.x: velo `Secondary800` 0,8, tarjeta `Gray100` radio 12, icono 70×70 opcional, texto centrado, botones en fila) | `designsystem/components/HitPopup.kt`; 79 usos en 27 ficheros | **`HbDialog`** para confirmaciones y decisiones (Default / Destructive). Los que solo informan de algo pasajero → **`HbToast`**; los que deben quedarse en pantalla → **`HbAlert`**. El icono de 70×70 no existe en Dialog (solo el `error` de 28 en Destructive). La norma de memoria «usar HitPopup en vez de AlertDialog» deja de valer en la 4.0. |
| `ErrorConnectionView` (ilustración `im_error_connection` 170, texto `error_conn_ranking`, botón «Refresh ranking») | `designsystem/components/ErrorConnectionView.kt`; 10 usos | **`HbEmptyState`** Offline / Error con emblema de sistema y «Reintentar». La ilustración se borra. |
| `HitTopBar` (flecha `ArrowBack` de Material Icons + título `titleSubsection`, padding 16) | `designsystem/components/Common.kt`; 19 usos | **`HbHeader(type = Nav)`** (alto 52, `arrow_back` Sharp, Title/M). `LabelledDivider` (mismo fichero) no es de esta área (ver `ds-content.md`). |
| `NavigationBar` de `MainScreen`: fondo `Gray100`, sin píldora (`indicatorColor = Gray100`), tinte `Primary500`/`Gray500`, PNG de iOS `im_tab_*`, etiquetas `bodySmallRegular`, 4 pestañas Ranking · Comunidad · Métricas · Perfil | `feature/main/MainScreen.kt` | **`HbNavigationBar`** con 3 pestañas Ranking · Progreso · Perfil (`tab_metrics` «Métricas» → «Progreso»), píldora `bg/brand-subtle`, Material Symbols, Label/S en mayúsculas. Se quita `CommunityScreen` y la precarga de `CommunityViewModel`. FAB «Subir Hit» en el `Scaffold` solo con Ranking (hoy el FAB vive dentro de `RankingScreen`). |
| Barrido horizontal entre pestañas (`AnimatedContent`, 280 ms) | `MainScreen.kt` | No está en el Figma (ver Preguntas). |
| Banner de subida con `LinearProgressIndicator` (`Primary500`) | `MainScreen.kt` | **`HbProgressBar`**; el banner en sí es de `upload.md`. |
| `CircularProgressIndicator` (49 usos en 25 ficheros) | varias pantallas | **`HbSpinner`** (Brand en pantalla, Neutral en botones/campos, Inverse sobre color). Cargas de listas y tarjetas → **`HbSkeleton`**. |
| `ModalBottomSheet(containerColor = Gray100)` con o sin `BottomSheetDefaults.DragHandle()` (35 referencias en 10 ficheros) | Métricas, Ranking (filtros, `UserDetailModal`), `HitUploadSheet` | **`HbModalSheet` + `HbSheetHeader`** (asa 36×4 a 8, título Label/L/Bold, «Cerrar»). |
| `PullToRefreshBox` (7 usos) | Métricas | No está en el DS; se mantiene M3 (ver Preguntas). |
| `enableEdgeToEdge()` + padding `statusBarsIgnoringVisibility` en la raíz y `isAppearanceLightStatusBars = !fullBleed` | `MainActivity.kt`, `navigation/AppNavHost.kt` | El inset lo aplica cada Header dentro de su fondo; iconos según `HbSystemBars` (tema, Compact, On media). |
| Tema solo claro (`HitbosssColorScheme`, paleta 3.x `Primary500` #D41568…) | `designsystem/theme/` | Tokens claro/oscuro de `foundations.md`; todos los componentes de esta spec los necesitan. |

## Preguntas y contradicciones del Figma

1. **Pestañas de la 4.0.** El DS (Navigation/Ficha · Tab Bar y Tab Bar) y las 91 barras de pantallas dibujan 4 pestañas:
   Ranking · Comunidad · Progreso · Perfil. Producto dice que Comunidad sale. ¿Se confirma **Ranking · Progreso ·
   Perfil**, en ese orden y con esos textos e iconos? ¿Se actualizará el Figma? (La ficha además las enumera en otro
   orden: «Ranking, Perfil, Comunidad y Progreso», r0c0 y 527.)
2. **FAB «Subir Hit» solo en Ranking.** En Android solo se dibuja en Ranking (Ranking/Flujo 01 y 05); en Progreso y Perfil
   no (Metricas/Fisico/Flujo 01, Metricas/Fuerza/Flujo 15, Perfil/Flujo 01). En iOS el «+» va en la barra, siempre
   visible. ¿El FAB va en las 3 pestañas para igualar a iOS o solo en Ranking?
3. **Tab Bar Item (máster) no cuadra con Tab Bar.** En `Tab Bar Item.pdf` el icono activo Android es gris #808080 (en la
   Tab Bar es rojo de marca); el icono de la píldora activa iOS es negro sobre negro (invisible). La nota Android dice
   «Activa: píldora clara sobre cápsula oscura», pero lo dibujado es píldora rosa sobre barra clara. Se sigue la Tab Bar.
4. **Sombras en la Tab Bar.** La píldora activa lleva una sombra suave y los items inactivos un halo casi invisible
   (Tab Bar.pdf y pantallas). M3 no lleva sombra en el indicador. ¿Se quita? (propuesta: sin sombra en items; la barra,
   sin sombra o la de `Shadow/Raised` hacia arriba).
5. **Peso de la etiqueta inactiva** (Label/S Medium o SemiBold): no se distingue en el PDF.
6. **Transición entre pestañas**: no definida. Hoy hay barrido horizontal de 280 ms; M3 recomienda fundido. ¿Cuál?
7. **Header: colapso Large → Compact.** No hay umbral ni animación. Propuesta: cuando el hero sale de pantalla, fundido de
   200 ms. ¿Las pantallas de Progreso y Perfil también colapsan a Compact?
8. **Header: variantes que no existen.** No hay Header transparente sobre imagen ni con campo de búsqueda integrado
   (la búsqueda va debajo de la Compact en Ranking/Flujo 05). Si alguna pantalla lo necesita, falta en el DS.
9. **Header: separación de acciones.** Centros a 44 dp (zonas de 48 se solapan 4). ¿Se permite separar a 48?
10. **Status Bar Android**: dibujada a 40 de alto; la nota dice «Altura 48 en el diseño» para Android e iOS. En código se
    usa el inset real.
11. **Toast: alto.** 48 en la hoja de variantes y en las pantallas (incluso con 2 líneas); 56 en la ficha. Se propone
    mínimo 48 y crecer con el texto.
12. **Toast: «firma slash».** La descripción habla de «firma slash a la izquierda»; la anatomía dice «franja recta de
    4 px» y es lo dibujado. Se sigue la franja recta.
13. **Toast Info en rojo de marca**: la franja Info es #E00038 (no azul `content/info`, que sí usa el icono en iOS).
    ¿Intencionado?
14. **Toast: token «content/interface/inverse»** no existe en Foundations; es `content/inverse`.
15. **Toast: duración** no definida («Se muestra unos segundos»). Propuesta: 4 s sin acción, 10 s con acción.
16. **Dialog de un solo botón.** Solo hay Default y Destructive, siempre con «Cancelar». Muchos `HitPopup` actuales son
    avisos con un botón («Entendido»). ¿Se permite Dialog con un solo botón (ancho completo) o todos pasan a Toast /
    Alert?
17. **Dialog Destructive de ejemplo** reutiliza el título «¿Quieres cerrar sesión?» con «Eliminar»: texto de relleno.
18. **Dialog: tocar fuera.** No especificado; propuesta: cierra en Default, no en Destructive.
19. **Page Indicator: color de puntos en claro** #6B6B6B no es token (¿`content/tertiary` #737373?). En el hero de
    Ranking/Flujo 01 el indicador sale mal: barra de 20 gris en la posición 1 y punto blanco en la 2.
20. **Page Indicator, Skeleton y Progress Bar: animaciones** sin duración (solo el Spinner tiene 800 ms).
21. **Skeleton y Progress Bar** citan «background/interface/muted»: nombre antiguo de `bg/muted`.
22. **Empty State: textos del ranking.** Error dice «No hemos podido cargar el ranking…». Cada pantalla necesita su
    texto; ¿hay una lista o se deja a cada flujo?
23. **Empty State Vacío/Primero/Sin resultados sin botones** en el DS (la anatomía sí habla de «Acciones»). ¿Llevan
    acción en alguna pantalla (p. ej. «Subir Hit», «Quitar filtros»)?
24. **Empty State · Fantasma**: números a 14 pt, que no es un estilo de Foundations; color #6B6B6B (como 19).
25. **Spinner Inverse** se dibuja blanco sobre blanco en la ficha (sin fondo de color de ejemplo).
26. **Alert Warning e Info**: el icono va en `content/primary`, no en el color semántico (Success y Error sí). ¿Correcto?
27. **Hoja (contenedor)**: no hay componente; en oscuro no está dibujada. Se propone `bg/surface` #1C1C1C.
28. **Pull-to-refresh**: el indicador no está en el DS. ¿M3 por defecto con color `content/brand`, o `HbSpinner`?
29. Numeración del índice de Feedback: 9.01–9.06 y luego 10.07–10.08 (Spinner, Progress Bar). Sin efecto en código.
