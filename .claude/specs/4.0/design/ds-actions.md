# Diseño 4.0 — Design System · Acciones (botones, chips, pestañas, tags y badges)

> Fuente: `Scope-ref/Design System/Buttons` (16 PDFs), `Scope-ref/Design System/Chips and tabs` (10),
> `Scope-ref/Design System/Tags and badges` (7). Leídos: las 3 portadas, las 10 fichas («Ficha · …»), las 10 hojas de
> variantes (componente principal) y los 10 rótulos «Etiqueta · componente principal» (solo dicen «Componente
> principal · <Nombre>»). Para tokens se cruzó con `Foundations/02 · Colour`, `03 · Typography`, `04 · Space & Radius`
> y `05 · Elevation`. Medidas tomadas sobre el PDF con zoom (escala 4–16) y muestreo de píxeles. Última revisión:
> 2026-11-17.
> **Puesta al día (F15.10, 2026-11-29)** con la LIBRARY del 2026-11-28: componente nuevo **2.06 Botón red social**
> (hecho en F15.2). El resto de fichas de esta spec no cambia (`figma-2026-11-28.md` §2); en Tag solo cambia la
> descripción.

## Resumen

10 componentes (11 desde la LIBRARY del 2026-11-28, con Botón red social). En Android se construyen 8 (9) (`Tab Bar · Subir hit` es solo iOS y su equivalente Android es el FAB;
`Tab Item` es pieza interna del `Segmented Control`).

| # Figma | Componente | Categoría (Figma) | Plataforma | Compose |
|---|---|---|---|---|
| 1.01 | Button (con texto y solo icono) | Sistema personalizado | Android · iOS | `HbButton`, `HbIconButton` |
| 1.02 | FAB | Sistema personalizado | **Solo Android** | `HbFab` |
| 1.03 | Tab Bar · Subir hit | Sistema personalizado | **Solo iOS** | — (en Android es `HbFab`) |
| 1.04 | Botón grabar | Marca pura | Android e iOS idénticos | `HbRecordButton` |
| 2.05 | Botón social | Sistema puro | Android e iOS idénticos | `HbSocialButton` |
| 2.06 | Botón red social (nuevo, 2026-11-28) | Marca pura | Android e iOS idénticos | `HbSocialNetworkButton` |
| 3.01 | Chip | Sistema personalizado | Android · iOS | `HbChip` |
| 3.02 | Segmented Control | Sistema personalizado | Android · iOS | `HbSegmentedControl` |
| 3.03 | Tab Item | Sistema personalizado | Android · iOS | `HbTabItem` (internal) |
| 8.01 | Tag | Sistema personalizado | Android e iOS idénticos | `HbTag` |
| 8.02 | Badge | Sistema personalizado | Android e iOS idénticos | `HbBadge` |

Categorías (de las portadas, literal): **Sistema puro** «Nativo tal cual. De HitBosss solo el acento.» · **Sistema
personalizado** «Estructura y comportamiento nativos de cada plataforma con los colores, la tipografía y los iconos
de HitBosss.» · **Marca pura** «Idéntico en Android e iOS.»

### Reglas comunes a todos los componentes de esta spec

- **Unidades**: pt del Figma = dp en Android (README). Los textos de las fichas que dicen «px» son pt/dp.
- **Mayúsculas**: todos los estilos `Label/*` son MAYÚS. El string va en minúsculas/frase en `strings.xml`
  («Subir Hit», «Orden», «Empezar grabación») y el componente lo pasa a mayúsculas con el locale actual
  (`text.uppercase(locale)`). Excepción: **Botón social** (tipografía de cada marca, sin mayúsculas).
- **Foco** (todos los interactivos): anillo de **2 dp** (`border/thick`) en `border/focus`, **por fuera** del
  contenedor y pegado a él (sin hueco), con el radio del contenedor + 2. El Figma lo describe: «Focus = On muestra el
  anillo de foco (teclado, TalkBack, acceso total con teclado)». En Compose: `interactionSource.collectIsFocusedAsState()`
  y dibujar el anillo con `Modifier.border` sobre un `padding(-2)`/`drawBehind`, **sin cambiar el tamaño de layout**.
  Medido: Button L 44 → anillo 48; Chip 36 → 40; FAB 56 → 60; Tab Item 32/44 → 36/48.
- **Zona táctil mínima**: 48 dp. «La zona táctil mínima es 48 dp y se amplía en código.» → `Modifier.minimumInteractiveComponentSize()`
  en todo lo que mida menos de 48 de alto o ancho (Button M/S, icon only M/S, Chip, Tab Item, FAB S/M, Badge no aplica).
- **Pulsado en Android**: «Ripple al pulsar.» Además el Figma dibuja un color de **Pressed** por tipo. Propuesta: el
  contenedor cambia al color Pressed mientras `collectIsPressedAsState()` es `true` y encima se pinta el ripple acotado
  a la forma (`ripple(bounded = true, color = <color de contenido>)`). Sin animaciones definidas en el Figma.
- **Deshabilitado**: «Disabled se comunica también con el estado de accesibilidad, no solo con el color.» → usar
  `enabled = false` del `clickable`/`Surface` (TalkBack anuncia «desactivado»).
- **Tokens**: se citan con su nombre del Figma (`bg/brand`). En código: `HbTheme.colors.<nombre en camelCase>`
  según `foundations.md` (p. ej. `bg/brand-pressed` → `bgBrandPressed`). Nunca hex sueltos.

### Tokens usados en esta spec (de `Foundations/02 · Colour`, claro → oscuro)

| Token | Claro | Oscuro |
|---|---|---|
| `bg/canvas` | base/white `#FFFFFF` | base/black `#111111` |
| `bg/subtle` | grey/100 `#F4F4F4` | grey/700 `#2B2B2B` |
| `bg/muted` | grey/200 `#E6E6E6` | grey/600 `#4D4D4D` |
| `bg/inverse` | base/black `#111111` | grey/100 `#F4F4F4` |
| `bg/inverse-pressed` | grey/700 `#2B2B2B` | grey/300 `#CCCCCC` |
| `bg/pressed` | alpha-black/200 (`#111111` 8 % → `#ECECEC` sobre blanco) | alpha-white/200 (`#FFFFFF` 8 %) |
| `bg/brand` | red/500 `#E00038` | red/500 `#E00038` |
| `bg/brand-pressed` | red/600 `#B2032B` | red/600 `#B2032B` |
| `bg/brand-subtle` | red/100 `#FEF0EF` | red/800 `#55000F` |
| `bg/disabled` | grey/100 `#F4F4F4` | grey/700 `#2B2B2B` |
| `bg/error` | orange/500 `#D63A10` | orange/500 `#D63A10` |
| `bg/error-pressed` | orange/600 `#AD2800` | orange/600 `#AD2800` |
| `bg/error-subtle` | orange/100 `#FEF0EC` | orange/800 `#530E00` |
| `bg/success-subtle` | green/100 `#E8F8EC` | green/800 `#012811` |
| `bg/warning-subtle` | amber/100 `#FEF1E1` | amber/800 `#805300` |
| `bg/info-subtle` | blue/100 `#EEF4FE` | blue/800 `#00195F` |
| `content/primary` | `#111111` | `#FFFFFF` |
| `content/secondary` | grey/600 `#4D4D4D` | grey/300 `#CCCCCC` |
| `content/tertiary` | grey/500 `#737373` | grey/400 `#949494` |
| `content/disabled` | grey/300 `#CCCCCC` | grey/600 `#4D4D4D` |
| `content/inverse` | `#FFFFFF` | `#111111` |
| `content/on-brand` | `#FFFFFF` | `#FFFFFF` |
| `content/brand` | red/500 `#E00038` | red/400 `#FF7D7F` |
| `content/error` | orange/600 `#AD2800` | orange/400 `#FF8063` |
| `content/success` | green/600 `#016533` | green/400 `#6EC088` |
| `content/warning` | amber/800 `#805300` | amber/400 `#F6B04A` |
| `content/info` | blue/600 `#0E47C6` | blue/400 `#7EA9FF` |
| `border/default` | grey/200 `#E6E6E6` | grey/700 `#2B2B2B` |
| `border/strong` | grey/300 `#CCCCCC` | grey/600 `#4D4D4D` |
| `border/inverse` | `#111111` | `#FFFFFF` |
| `border/focus` | blue/600 `#0E47C6` | blue/400 `#7EA9FF` |

Tipografía (de `03 · Typography`; Barlow, todas MAYÚS): `Label/L/Bold` 15/20 +4 % · `Label/L/Underline` SemiBold
15/20 +4 % subrayado · `Label/M/Medium` 13/16 +4 % · `Label/M/SemiBold` 13/16 +4 % · `Label/M/Bold` 13/16 +4 % ·
`Label/M/Underline` SemiBold 13/16 +4 % subrayado · `Label/S/SemiBold` 11/16 +6 %. Regla del Figma: «Los botones usan
Label Bold; los enlaces, Label Underline.» Los pesos de abajo están **medidos** (grosor de trazo comparado con la hoja
de tipografía), no solo deducidos.

Espacio (`04 · Space & Radius`): `space/3xs` 2 (excepción: badge, separación icono‑texto en tags) · `2xs` 4 · `xs` 8
· `sm` 12 · `md` 16 · `lg` 20 · `xl` 24. Radios: `radius/2xs` «Tags, badges» · `radius/xs` «Chips, inputs, botones S» ·
`radius/sm` «Botones, cards» · `radius/full` «Avatar, pills». Bordes: `border/thin` 1 («Contornos y divisores»),
`border/thick` 2 («Foco y selección»). Elevación (`05 · Elevation`): `Shadow/Raised`, `Shadow/Floating` («FAB, bottom
sheet, tab bar flotante»).

---

## 1.01 Button — `HbButton` / `HbIconButton`

- **Referencia**: `Buttons/Ficha · Button` (descripción r0c0–r0c1; anatomía r1c0; variantes con texto r1c0–r2c1,
  y 1440–2110; solo icono r2c0–r3c1, y 2149–2780; Android/iOS claro/oscuro r3c0–r3c1, y 2901–3360; notas r4c0–r4c1)
  y `Buttons/Button` (hoja 1842×2152, 9 teselas).
- **Descripción (literal)**: «Acción tocable. Cada pantalla tiene una acción principal (Primary) y el resto de
  jerarquías la acompañan sin competir con ella. En Android sigue Material 3 y en iOS adopta cápsulas de 44 pt, siempre
  con la identidad HitBosss.»

### Cuándo usarlo / cuándo no (literal)
| Cuándo usarlo | Cuándo no usarlo |
|---|---|
| Primary para la acción principal de la pantalla: una sola y a ancho completo. | Dos botones Primary en la misma pantalla. |
| Secondary y Tertiary para acciones alternativas de menor peso. | Destructive sin confirmar antes con un Dialog. |
| Link para acciones en línea, como «Ver todos». | Icon only sin etiqueta accesible. |
| Destructive para acciones que borran o no se pueden deshacer. | Glass fuera de controles flotantes o barras de iOS. |
| Icon only para acciones conocidas en barras, tarjetas y cabeceras. | Como etiqueta de estado: para eso están Tag y Badge. |

### Anatomía (literal)
1. **Contenedor** — «Fondo, borde y radio según Type y State. El radio y la altura cambian por plataforma.»
2. **Icono inicial** — «Opcional (Icon start). Se cambia por swap: Material Symbols en Android, SF Symbols en iOS.»
3. **Etiqueta** — «Texto en mayúsculas con estilo Label. Propiedad Label.»
4. **Icono final** — «Opcional (Icon end), por ejemplo la flecha de «Grabar Hit →».»
5. **Badge** — «Solo con Icon only=Yes, para avisos numéricos.»

### Variantes (Figma)
«Ejes de variante: Type (7) · Size (3) · State (4) · Icon only (2). Propiedades: Label, Icon start, Icon end, Icon
start swap, Icon end swap, Badge.»
- **Type**: Primary, Secondary, Tertiary, Link, Destructive, Ghost, Glass («Solo iOS»).
- **Size**: L, M, S. **State**: Default, Pressed, Disabled, Focused. **Icon only**: No / Yes.
- Solo icono existe para Primary, Secondary, Tertiary, Destructive, Ghost y Glass (**Link no tiene solo icono**).
- **Android: 6 tipos** (sin Glass). Ver P1 para qué usar donde iOS pone Glass.

### Medidas Android (con texto)
| Size | Alto | Radio | Padding horizontal | Etiqueta | Icono (start/end) | Hueco icono‑texto |
|---|---|---|---|---|---|---|
| L | **44** | **12** (`radius/sm`) | **20** (`space/lg`) | `Label/L/Bold` (15) | 20 (ver P4) | 8 (`space/xs`) |
| M | **36** | **8** (`radius/xs`) | **16** (`space/md`) | `Label/M/Bold` (13) | 20 propuesto (no dibujado) | 8 |
| S | **28** | **8** (`radius/xs`) | **12** (`space/sm`) | `Label/M/Bold` (13, medido: S usa el mismo texto que M) | 16 propuesto (no dibujado) | 8 |

- Fuente de las medidas: hoja `Button` (L 99×44, M 83×36, S 75×28 con «BUTTON»; texto de 56,3 en L y 48,8 en M y S) y
  notas Android literales: «Material 3 con identidad HitBosss. Radios 12 / 8 / 8 (L / M / S).» · «Alturas: M 36 dp y
  S 28 dp. La zona táctil mínima es 48 dp y se amplía en código.» · «Ripple al pulsar. Estados: Default, Pressed y
  Disabled.»
- **Ancho**: abraza el contenido (padding + texto). Primary de acción principal: «una sola y a ancho completo» →
  `Modifier.fillMaxWidth()` desde la pantalla (ejemplo real: «Grabar Hit →» en Ranking/Flujo 09, r1c1 [1181,984]:
  358 × 44, radio 12, `videocam` + «GRABAR HIT» + `arrow_forward`, contenido centrado).
- Con icono el contenido es `[icono] 8 [etiqueta] 8 [icono]`, centrado; el padding horizontal no cambia.
- **Tertiary**: borde de 1 (`border/thin`) por dentro; el ancho total mide 2 más que los otros tipos en la hoja
  (101/85/77) porque el borde va por fuera en Figma. En Compose: borde dentro, mismo padding → diferencia de 2 dp
  aceptable (o padding horizontal +1).
- **Link**: mismo alto que el tamaño (44/36/28, medido por el anillo de foco 48/40/32), **padding horizontal 0**,
  sin fondo. Etiqueta `Label/L/Underline` en L y `Label/M/Underline` en M y S (SemiBold subrayado, medido).
- **Ghost**: mismas medidas que Primary, sin fondo en Default (el fondo solo aparece en Pressed).

### Medidas Android (solo icono, Icon only = Yes)
| Size | Contenedor | Forma | Icono |
|---|---|---|---|
| L | **48 × 48** | círculo (`radius/full`) | **24** |
| M | **40 × 40** | círculo | **24** |
| S | **32 × 32** | círculo | **20** |
Icono de ejemplo en la hoja: `add` («+»). Tertiary lleva el mismo borde de 1. Ghost sin fondo.

### Color por tipo y estado (claro → oscuro)
Contenedor / contenido / borde. Medido en `Button` (claro) y en la sección 04 de la ficha (oscuro, r3c1).

| Type | Default | Pressed | Disabled | Focused |
|---|---|---|---|---|
| **Primary** | `bg/brand` / `content/on-brand` | `bg/brand-pressed` / `content/on-brand` | `bg/disabled` / `content/disabled` | Default + anillo |
| **Secondary** | `bg/inverse` / `content/inverse` (claro: negro con texto blanco; oscuro: `#F4F4F4` con texto `#111111`) | `bg/inverse-pressed` / `content/inverse` | `bg/disabled` / `content/disabled` | Default + anillo |
| **Tertiary** | transparente / `content/primary` / borde 1 `border/strong` (claro `#CCCCCC`, oscuro `#4D4D4D`) | `bg/pressed` / `content/primary` / borde `border/strong` | transparente / `content/disabled` / borde 1 `border/default` | Default + anillo (el anillo tapa el borde gris) |
| **Link** | sin fondo / `content/primary` subrayado | sin fondo / `content/secondary` subrayado | sin fondo / `content/disabled` subrayado | anillo con radio (L ≈ 12, M/S ≈ 8) alrededor del texto |
| **Destructive** | `bg/error` / `#FFFFFF` (`content/on-brand`) | `bg/error-pressed` / `#FFFFFF` | `bg/disabled` / `content/disabled` | Default + anillo |
| **Ghost** | transparente / `content/primary` | `bg/pressed` / `content/primary` | transparente / `content/disabled` | anillo (con el radio del tamaño) |
| Glass (solo iOS) | blanco con sombra (claro) · `#1C1C1C` con borde `#2B2B2B` (oscuro) | — | — | — |

Valores medidos en claro: Primary `#E00038`→`#B2032B`; Secondary `#111111`→`#2B2B2B`; Tertiary pressed `#ECECEC`;
Destructive `#D63A10`→`#AD2800`; Disabled fondo `#F4F4F4` texto `#CCCCCC`; Link pressed `#4D4D4D`; anillo `#0E47C6`.
En oscuro: Disabled `#2B2B2B` texto `#4D4D4D`; Secondary `#F4F4F4` texto `#111111`; Tertiary borde `#4D4D4D` sobre
`#111111`; anillo `#7EA9FF`. Oscuro **no dibujado** para Pressed de Secondary/Tertiary/Ghost/Link: sale de los
tokens de la tabla (`bg/inverse-pressed` `#CCCCCC`, `bg/pressed` blanco 8 %, `content/secondary` `#CCCCCC`).

### Comportamiento
- Pulsado: color Pressed + ripple (ver reglas comunes). Deshabilitado: colores Disabled, no clicable, semántica
  disabled. Foco: anillo `border/focus`.
- **Cargando**: el Figma **no lo dibuja** (P3). Propuesta para el API: `loading = true` mantiene el tamaño, oculta
  etiqueta e iconos (alpha 0, para no cambiar el ancho), muestra el Spinner del DS (`ds-navigation-feedback.md`) del
  tamaño del icono (20/20/16) en el color de contenido, y bloquea el clic sin pintar Disabled.
- Destructive siempre tras confirmar con Dialog (regla del Figma, la aplica la pantalla).
- Etiqueta: «Etiqueta corta, de una o dos palabras, para que no salte de línea.» → `maxLines = 1`, sin elipsis
  forzada (si no cabe, es un error de copy).

### Accesibilidad (literal)
- «Icon only necesita contentDescription (Android) o accessibilityLabel (iOS).» → `contentDescription` obligatorio
  (no nullable) en `HbIconButton`.
- «Disabled se comunica también con el estado de accesibilidad, no solo con el color.»
- «Etiqueta corta, de una o dos palabras, para que no salte de línea.»
- `Role.Button` en ambos. Con Badge, el número se anuncia en la etiqueta del botón (regla del Badge): p. ej.
  `contentDescription = "Notificaciones, 3 nuevas"`.

### iOS (para entender el Figma, no se implementa)
«Forma de cápsula. Zona táctil de 44 pt: M 44, S plano 44 y S con fondo 34.» · «Type Glass equivale a
.buttonStyle(.glass); solo para botones flotantes y de barras.» · «Semibold dentro de botones con texto. Iconos SF
Symbols.» Por eso las pantallas (dibujadas en iPhone) muestran botones en cápsula: **en Android van con radio 12/8/8**.

### Android
- **Base**: propio sobre `Surface(onClick, shape, color, border, interactionSource)` de Material 3 (no `Button` de
  M3: impone `minHeight 40` y `minWidth 58`, y sus colores de estado no son los del Figma). `Surface` da ripple,
  semántica de botón y `enabled`.
- `Modifier.minimumInteractiveComponentSize()` para M, S y solo icono M/S.

### API Compose propuesta
```kotlin
enum class HbButtonType { Primary, Secondary, Tertiary, Link, Destructive, Ghost } // Glass: solo iOS
enum class HbButtonSize { L, M, S }

@Composable
fun HbButton(
    text: String,                       // en frase; el componente lo pasa a MAYÚS
    onClick: () -> Unit,
    modifier: Modifier = Modifier,      // fillMaxWidth() lo pone la pantalla para la Primary principal
    type: HbButtonType = HbButtonType.Primary,
    size: HbButtonSize = HbButtonSize.L,
    leadingIcon: Painter? = null,       // HbIcons.* (Material Symbols Sharp, A14)
    trailingIcon: Painter? = null,      // p. ej. arrow_forward en «Grabar Hit →»
    enabled: Boolean = true,
    loading: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
)

@Composable
fun HbIconButton(
    icon: Painter,
    contentDescription: String,         // obligatorio
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: HbButtonType = HbButtonType.Ghost, // Link no permitido (require)
    size: HbButtonSize = HbButtonSize.M,
    enabled: Boolean = true,
    badge: HbBadgeValue? = null,        // ver Badge; posición no dibujada (P5)
)
```

---

## 1.02 FAB — `HbFab`

- **Referencia**: `Buttons/Ficha · FAB` (r0c0 descripción y anatomía; r1c0 variantes y 1156–1720; r2c0–r2c1 claro/
  oscuro y notas) y `Buttons/FAB` (hoja 1400×122).
- **Descripción (literal)**: «Botón de acción principal «Subir Hit» en Android. Forma de Material 3: cuadrado de
  esquinas redondeadas (radio 16 en tamaño L). Flota 16 px por encima de la Navigation bar, a la derecha.»
  Etiquetas: Sistema personalizado · **Solo Android** · Light · Dark.
- **Cuándo usarlo**: «Acción principal «Subir Hit» en Android.» **Cuándo no**: «En iOS: allí es la pestaña prominente
  del Tab Bar.» · «Más de una acción flotante por pantalla.»
- **Anatomía**: 1 Contenedor «Cuadrado de esquinas redondeadas.» · 2 Icono «Intercambiable (Icon).» · 3 Etiqueta
  «Solo en Extended (Label).»
- **Variantes**: «Ejes de variante: Type (2) · Size (3) · Focus (2). Propiedades: Label, Icon. Focus = On muestra el
  anillo de foco (teclado, TalkBack, acceso total con teclado).» Type = **Extended** (icono + «Subir Hit») e **Icon**.
  **No hay Pressed ni Disabled dibujados** (P6).

### Medidas (medidas en la hoja `FAB`)
| Size | Icon (cuadrado) | Extended (alto × ancho con «Subir Hit») | Radio | Icono | Padding Extended (inicio / fin) | Hueco icono‑texto | Etiqueta |
|---|---|---|---|---|---|---|---|
| L | **56 × 56** | **48** × 139 | **16** | **24** | 16 / 20 | 8 | `Label/L/Bold` (15) |
| M | **40 × 40** | **40** × 118 | **12** | **20** | 12 / 16 | 8 | `Label/M/Bold` (13) |
| S | **32 × 32** | **32** × 106 | **8** | **16** | 8 / 12 | 8 | `Label/M/Bold` (13) |

Ojo: en L el Extended mide 48 de alto y el Icon 56 (P7).

### Color y elevación
- Contenedor `bg/brand` (`#E00038`) en claro y oscuro; icono y etiqueta `content/on-brand` (blanco). Icono `add`.
- Sombra: `Shadow/Floating` (Elevation: «FAB, bottom sheet, tab bar flotante»). Se ve en claro y, apenas, en oscuro.
- Foco: anillo 2 `border/focus` por fuera (medido 60 × 60 sobre el de 56).
- Pulsado (no dibujado): ripple de M3 + `bg/brand-pressed` como el Button Primary (propuesta).

### Colocación
- «Material 3. Flota 16 px sobre la Navigation bar, a la derecha.» → `Scaffold(floatingActionButton = …,
  floatingActionButtonPosition = FabPosition.End)`, 16 dp sobre la barra y 16 dp del borde derecho
  (`ds-navigation-feedback.md`: solo en Ranking, variante Icon L 56×56). En medium/expanded va como cabecera del
  Navigation rail (`adaptive.md`).

### Accesibilidad (literal)
«Icon necesita contentDescription.» → «Subir Hit» (string `hit_upload`). En Extended la etiqueta visible
ya sirve.

### Android
- **Base**: el Icon L coincide con `FloatingActionButton` de M3 (56, radio 16) y el Icon M con `SmallFloatingActionButton`
  (40, radio 12); S (32, radio 8) y el Extended de 48 no existen en M3 (`ExtendedFloatingActionButton` mide 56).
  Propuesta: propio sobre `Surface(onClick, shape = RoundedCornerShape(r), color = bg/brand, shadowElevation)` para
  las 6 combinaciones, con ripple y `Role.Button`.

### API Compose propuesta
```kotlin
enum class HbFabType { Icon, Extended }
enum class HbFabSize { L, M, S }

@Composable
fun HbFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: HbFabType = HbFabType.Icon,
    size: HbFabSize = HbFabSize.L,
    icon: Painter = HbIcons.Add,
    text: String = stringResource(R.string.hit_upload),   // «Subir Hit»; visible solo en Extended
    contentDescription: String = text,                    // Icon: obligatorio
)
```

---

## 1.03 Tab Bar · Subir hit — solo iOS (no se implementa)

- **Referencia**: `Buttons/Ficha · Tab Bar · Subir hit` (r0c0–r2c1) y `Buttons/Tab Bar · Subir hit` (104×104).
- Literal: «Pestaña prominente «Subir Hit» de iOS (TabView + Tab con TabRole.prominent, iOS 27), separada a la derecha
  del Tab Bar y en el rojo de marca. Sustituye al FAB de Android.» · Cuándo no: «En Android: allí es el FAB.» ·
  Anatomía: «Icono · «+» blanco sobre el rojo de marca, en círculo de 72 px.» · «Sin propiedades adicionales.» ·
  Accesibilidad: «Etiqueta accesible «Subir Hit».»
- En Android, **toda pantalla iOS que muestre este círculo rojo de 72 junto al tab bar se implementa con `HbFab`**
  (Icon L, 56) en la posición del FAB.

---

## 1.04 Botón grabar — `HbRecordButton`

- **Referencia**: `Buttons/Ficha · Botón grabar` (r0c0 descripción; r0c0–r1c0 anatomía y 648–1060; r1c0–r1c1
  variantes y 1185–1500; r1c0–r2c1 claro/oscuro y 1645–2130; r2c0–r2c1 notas) y `Buttons/Botón grabar` (390×100).
  Uso real: `Ranking/Flujo 09 · Subir un Hit` (r1c2–r1c3, y ≈ 960–1100).
- **Descripción (literal)**: «Botón de grabar el vídeo: anillo central y etiqueta. Tres estados: empezar, pasar al
  levantamiento y terminar.» Etiquetas: Marca pura · Android e iOS idénticos · Light · Dark.
- **Cuándo usarlo**: «Controlar la grabación del Hit.» **Cuándo no**: «Acciones normales: usa Button.»
- **Anatomía**: 1 Anillo «Anillo central del botón.» · 2 Etiqueta «Texto del paso (por ejemplo, Empezar grabación).»
- **Variantes**: «Ejes de variante: Estado (3). Sin propiedades adicionales.»

| Estado (Figma) | Contenido del anillo | Etiqueta (string) |
|---|---|---|
| Antes de empezar | círculo relleno **60** `bg/brand` | «Empezar grabación» |
| Discos y barra | pictograma de halterófilo con la barra sobre la cabeza, `bg/brand`, glifo ≈ 36 × 37 (caja 40) | «Pasar al levantamiento» |
| Levantamiento | cuadrado «stop» **28 × 28**, radio **8**, `bg/brand` | «Terminar grabación» |

### Medidas (medidas en la ficha)
- Componente: **76** de ancho de anillo; el máster ocupa 390 × 100 (ancho de pantalla) con el anillo centrado arriba
  y la etiqueta debajo.
- Anillo: círculo exterior **76 × 76**, trazo **2** (`border/thick`); hueco de **6** entre el trazo y el círculo rojo
  (76 − 2·2 − 2·6 = 60).
- Etiqueta: `Label/M/Bold` (13, MAYÚS; peso medido), centrada, a **8** (`space/xs`) bajo el anillo.
- Colores (Figma): anillo `border/inverse` (claro `#111111`, oscuro `#FFFFFF`); relleno/icono `bg/brand`; etiqueta
  `content/primary` (claro `#111111`, oscuro `#FFFFFF`). **En la pantalla de grabación (cámara, fondo oscuro) el
  anillo y la etiqueta son blancos** (Flujo 09 y el máster `Botón grabar`, dibujado en blanco) → en la cámara se pinta
  siempre con los valores de oscuro, sea cual sea el tema.
- Sin sombra. Sin estados Pressed/Disabled/Focus dibujados (P11).

### Comportamiento (de la ficha y de Flujo 09)
- Un toque avanza de estado: «Empezar grabación» → (empieza a grabar; fase «Discos y barra») → «Pasar al
  levantamiento» (marca el inicio del levantamiento; flecha del Flujo 09 «Tap · empieza el levantamiento») →
  «Terminar grabación». La lógica (qué se graba, `performedAt`) está en `upload.md`.
- Cambio de contenido sin animación definida (P11).

### Accesibilidad (literal)
«La etiqueta cambia con el estado: empezar, pasar o terminar.» → la etiqueta visible es el nombre accesible;
`Role.Button`. Zona táctil: el anillo de 76 ya supera 48.

### Android
- Propio (Marca pura): `Box` 76 con `border(2, CircleShape)` + contenido, `Modifier.clickable(role = Role.Button)`
  sobre anillo+etiqueta o solo anillo (propuesta: todo el bloque).
- El pictograma del halterófilo **no** está en Material Symbols: hay que exportarlo del Figma como vector (P12).

### API Compose propuesta
```kotlin
enum class HbRecordState { Start, Lift, Stop } // Antes de empezar · Discos y barra · Levantamiento

@Composable
fun HbRecordButton(
    state: HbRecordState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCamera: Boolean = true,   // true: anillo y etiqueta blancos (valores de oscuro)
)
```
Strings: `record_start` «Empezar grabación», `record_to_lift` «Pasar al levantamiento», `record_stop` «Terminar
grabación» (inglés en `values-en`, desde iOS).

---

## 2.05 Botón social — `HbSocialButton`

- **Referencia**: `Buttons/Ficha · Botón social` (r0c0 descripción; r0c0–r1c0 anatomía; r1c0 variantes y
  1185–1520; r2c0–r2c1 claro/oscuro y 1674–2030; notas r2c0) y `Buttons/Botón social` (358×44). Uso real:
  `Login/Flujo 02 · Iniciar sesión` (r0c1, y ≈ 640–740), Flujos 03, 04 y 08.
- **Descripción (literal)**: «Botón de acceso con Google o Apple. Colores, logotipo y tipografía siguen las guías de
  cada marca: no modificar. Claro = sobre fondo claro; Oscuro = sobre fondo oscuro.» Etiquetas: Sistema puro ·
  Android e iOS idénticos · Light · Dark.
- **Cuándo usarlo**: «Acceso o registro con Google o Apple.» · «Claro sobre fondo claro y Oscuro sobre fondo oscuro.»
  **Cuándo no**: «Cambiar colores, logotipo o tipografía: siguen las guías de cada marca.» · «Otras acciones: usa
  Button.»
- **Anatomía**: 1 Logo «Logotipo oficial del proveedor (Google o Apple).» · 2 Texto «Etiqueta, por ejemplo «Continuar
  con Apple» (propiedad Texto).»
- **Variantes**: «Ejes de variante: Proveedor (2) · Estilo (2). Propiedades: Texto.» → Google/Apple × Claro/Oscuro.
  La sección «Light y Dark» pinta las 4 en ambos temas: **el estilo no lo decide el tema sino el fondo** (en la app,
  tema claro → Claro, tema oscuro → Oscuro).

### Medidas y colores (medidos)
- **358 × 44** (ancho completo en pantalla de 390 con márgenes de 16), forma de píldora (`radius/full`, 22).
- Contenido centrado: logo **20 × 20** + hueco **12** + texto. Texto sin mayúsculas, ≈ 14–15 pt (cap 10,3–10,5).

| Variante | Fondo | Borde | Texto | Logo |
|---|---|---|---|---|
| Google · Claro | `#FFFFFF` | 1 `#747775` | `#1F1F1F` | «G» de 4 colores |
| Google · Oscuro | `#131314` | 1 `#8E918F` | `#E3E3E3` | «G» de 4 colores |
| Apple · Claro | `#000000` | — | `#FFFFFF` | manzana blanca |
| Apple · Oscuro | `#FFFFFF` | — | `#000000` | manzana negra |

Son los colores de las guías de marca (no tokens del DS): se guardan como constantes del componente, no en
`HbColors`.
- Textos reales (Login/Flujo 02): «Continuar con Google» y «Continuar con Apple». La ficha pone «Continuar con Apple»
  también en la variante Google: es un marcador.
- Tipografía: la de cada marca («no modificar»). Google: Roboto Medium (guía de Google). Apple: SF Pro en el Figma (P13).
- Sin estados Pressed/Disabled/Focus dibujados: ripple del sistema; foco con el anillo común (propuesta).

### Accesibilidad (literal)
«La etiqueta debe nombrar al proveedor.» (el texto visible ya lo hace). Notas: «Igual en Android e iOS.» · «Seguir
las guías de marca de Google y de Apple.»

### Android
- Propio sobre `Surface(onClick, shape = CircleShape/pill, border)`. Logos como vector drawables oficiales.
- Hoy Android solo tiene Google; si se muestra Apple en Android, ver P13.

### API Compose propuesta
```kotlin
enum class HbSocialProvider { Google, Apple }
enum class HbSocialStyle { Light, Dark } // Claro / Oscuro

@Composable
fun HbSocialButton(
    provider: HbSocialProvider,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,            // fillMaxWidth() desde la pantalla
    style: HbSocialStyle = if (HbTheme.isDark) HbSocialStyle.Dark else HbSocialStyle.Light,
    text: String = stringResource(
        if (provider == HbSocialProvider.Google) R.string.auth_continue_google else R.string.auth_continue_apple
    ),
    enabled: Boolean = true,
)
```

---

## 2.06 Botón red social — `HbSocialNetworkButton` (LIBRARY 2026-11-28; F15.2)

- **Referencia**: LIBRARY del 2026-11-28, `02 · Buttons / Ficha · Botón red social` (sin PDF en `Scope-ref`; textos del
  `.fig`) y los logos de «Iconos · Redes sociales (logos de marca)» (`assets-4.0/figma-iconos`). Etiquetas: Marca pura ·
  Android e iOS idénticos · Light · Dark. No confundir con 2.05 Botón social (Google/Apple): por eso el nombre de
  Compose es `HbSocialNetworkButton`.
- **Descripción (literal)**: «Botón circular con el logo de una red social, sin etiqueta. La red se elige en la
  propiedad Red. Color Blanco (fijo) para la cabecera de Perfil, que es siempre oscura; Según tema para las hojas,
  donde cambia con Light y Dark. Tamaño S en Perfil, M en la hoja Compartir app y L en la hoja Compartir perfil.»
- **Cuándo usarlo**: «Perfiles sociales de un competidor (cabecera de Perfil, Color Blanco).» · «Destinos de la hoja
  de compartir que son una red social (Color Según tema).» **Cuándo no**: «Acceso con Google o Apple: usa Botón
  social.» · «Acciones que no son una red (Más, Guardar): usa Button.»
- **Anatomía**: 1 Logo «Logo de la red elegida (propiedad Red): 14 px en S, 20 px en M y 24 px en L.» · 2 Círculo
  «Blanco: círculo blanco translúcido y logo blanco. Según tema: círculo bg/muted y logo content/primary. Radio
  completo.»
- **Variantes**: «Ejes de variante: Red (10) · Tamaño (3) · Color (2). Sin propiedades de texto.» Red: Instagram,
  WhatsApp, Telegram, TikTok, X, Facebook, YouTube, Threads, Snapchat, Strava. Tamaño: **S 28** (logo 14), **M 48**
  (logo 20), **L 56** (logo 24). Color: **Blanco** (`alpha-white/300` = blanco 16 % + logo `content/on-media`) y
  **Según tema** (`bg/muted` + logo `content/primary`).
- **Light y Dark**: «Igual en Android e iOS. «Según tema» cambia con el modo de la colección «Semantic» (Light /
  Dark); «Blanco» es fijo.»
- **Desarrollo (literal)**: «En S (28 px) la zona táctil se amplía a 44 × 44 en código; M y L ya la cumplen.» · «Logos
  de marca: no cambiar sus formas. Blanco en Perfil; en hojas, Según tema.» Android amplía la de S a **48** (mínimo
  de Material, `minimumInteractiveComponentSize`) sin mover lo de alrededor.
- **Accesibilidad (literal)**: «Etiqueta de accesibilidad con el nombre de la red, por ejemplo «Instagram de
  marcos_vidal».»
- **Comportamiento**: ripple del color del logo recortado al círculo; anillo de foco del DS. Con `onClick = null` va
  dentro de un clicable mayor (destino de Compartir app con su etiqueta debajo) y pinta el ripple de ese clicable.
- **Dónde se usa (F15.2)**: cabecera de Perfil (S Blanco, `profile.md` C1) y hoja Compartir app (M Según tema,
  `settings.md` SET-11.1; el correo sigue siendo un «@» de texto, como el Figma). **No** en Editar perfil ni en
  Compartir perfil: el Figma nuevo no lo usa ahí, así que la talla L solo está en la ficha. WhatsApp solo sale en
  Compartir app (D3: no es red social del perfil).
- **Logos**: 10 VectorDrawables `res/drawable/ic_social_*` de un color (los tiñe el componente).

### API Compose (hecha)
```kotlin
enum class HbSocialNetwork(@DrawableRes val logo: Int) {
    Instagram, WhatsApp, Telegram, TikTok, X, Facebook, YouTube, Threads, Snapchat, Strava
}
enum class HbSocialNetworkSize(val container: Dp, val logo: Dp) { S(28.dp, 14.dp), M(48.dp, 20.dp), L(56.dp, 24.dp) }
enum class HbSocialNetworkColor { White, Theme }

@Composable
fun HbSocialNetworkButton(
    network: HbSocialNetwork,
    contentDescription: String?,            // «Instagram de marcos_vidal»
    onClick: (() -> Unit)?,                 // null = el clic lo pone el contenedor
    modifier: Modifier = Modifier,
    size: HbSocialNetworkSize = HbSocialNetworkSize.M,
    color: HbSocialNetworkColor = HbSocialNetworkColor.Theme,
    interactionSource: MutableInteractionSource? = null,
)
```

---

## 3.01 Chip — `HbChip`

- **Referencia**: `Chips and tabs/Ficha · Chip` (r0c0 descripción y anatomía; r1c0 variantes y 1153–1470; r1c0–r2c1
  Android/iOS claro/oscuro y 1626–2000; r2c0–r2c1 notas) y `Chips and tabs/Chip` (hoja 1140×102; los colores de esa
  hoja salen mal en el export, manda la ficha).
- **Descripción (literal)**: «Chip de filtro (Orden, Género, Nivel, Edad…). Selected marca el filtro activo. Dropdown
  muestra la flecha cuando abre un selector.»

| Cuándo usarlo | Cuándo no usarlo |
|---|---|
| Filtros de una lista o de un ranking. | Acciones: usa Button. |
| Abrir un selector con la flecha (Orden, Género, Nivel, Edad). | Estados no interactivos: usa Tag. |
| Varias opciones cortas visibles a la vez. | Textos largos que no caben en una línea. |

- **Anatomía (literal)**: 1 Contenedor «Fondo y borde según State. Selected = negro (claro en Dark).» · 2 Icono
  inicial «Opcional (Icon start), intercambiable.» · 3 Etiqueta «Texto del filtro (Label).» · 4 Flecha «Opcional
  (Dropdown): indica que abre un selector.»
- **Variantes**: «Ejes de variante: State (4) · Focus (2). Propiedades: Label, Icon start, Dropdown, Icon start swap.»
  State = Default, Pressed, Selected, Disabled. No hay «Selected + Pressed» (P9).

### Medidas Android (medidas a escala 12 en la hoja)
- Alto **36**; radio **8** (`radius/xs`). Notas literales: Android «Radio 8, altura 36.» · iOS «Forma de cápsula
  (token chip/radius).»
- Padding: `[12] icono 14 [8] etiqueta [8] flecha 16 [12]`. Sin icono/sin flecha se quita la pieza y su hueco.
  Ancho con «Orden» + icono + flecha: 113.
- Icono inicial **14** (ejemplo `swap_vert`; glifo medido 9,3 × 11,7 = Material Symbols a 14). Flecha
  `keyboard_arrow_down` a **16** (glifo 8 × 4,75).
- Etiqueta `Label/M/SemiBold` (13, MAYÚS; peso medido).

### Color por estado (medido; claro → oscuro)
| State | Fondo | Borde | Icono inicial | Etiqueta y flecha |
|---|---|---|---|---|
| Default | `bg/subtle` (`#F4F4F4` → `#2B2B2B`) | — | `content/secondary` (`#4D4D4D` → `#CCCCCC`) | `content/primary` (`#111111` → `#FFFFFF`) |
| Pressed | `bg/muted` (`#E6E6E6` → `#4D4D4D`) | — | `content/secondary` | `content/primary` |
| Selected | `bg/inverse` (`#111111` → `#F4F4F4`) | — | `content/inverse` (`#FFFFFF` → `#111111`) | `content/inverse` |
| Disabled | transparente | 1 `border/default` (`#E6E6E6` → `#2B2B2B`) | `content/disabled` (`#CCCCCC` → `#4D4D4D`) | `content/disabled` |
| Focus On | el del estado | anillo 2 `border/focus` por fuera (40 de alto) | | |

### Comportamiento
- Toque: Pressed (+ ripple) y llama a `onClick`; con Dropdown, la pantalla abre el selector (hoja/menú, definido en
  `ranking.md`). Selected lo decide la pantalla (filtro activo ≠ valor por defecto).
- Fila de chips con scroll horizontal y separación definida por la pantalla.

### Accesibilidad (literal)
«Selected debe anunciarse como seleccionado, no solo cambiar de color.» → `Modifier.semantics { selected = … }` y
`Role.Button` (o `Role.DropdownList` con Dropdown). `minimumInteractiveComponentSize()` (36 < 48).

### Android
- Base propia sobre `Surface(onClick)`; `FilterChip` de M3 no encaja (alto 32, check al seleccionar, iconos 18).

### API Compose propuesta
```kotlin
@Composable
fun HbChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    leadingIcon: Painter? = null,   // 14 dp
    dropdown: Boolean = false,      // flecha keyboard_arrow_down 16 dp
)
```

---

## 3.02 Segmented Control — `HbSegmentedControl`

- **Referencia**: `Chips and tabs/Ficha · Segmented Control` (r0c0 descripción; r0c0–r1c0 anatomía; r1c0 variantes
  y 1181–1600; r2c0–r2c1 Android/iOS claro/oscuro y 1785–2200; notas r2c0–r2c1) y `Chips and tabs/Segmented Control`
  (hoja 424×426).
- **Descripción (literal)**: «Cambio de vista dentro de la misma pantalla. Segment alterna datos (Global, España,
  Amigos; KG, HP). Underline separa secciones de una pantalla (Fuerza, Físico, Ritmo; pestañas de perfil).»
- **Cuándo usarlo**: «Segment para alternar datos de una misma vista.» · «Underline para secciones de una pantalla.»
  **Cuándo no**: «Navegación principal: usa el Tab Bar.» · «Más de 4 opciones: Items admite 2, 3 o 4.»
- **Anatomía**: 1 Contenedor «Fondo y forma del control (tokens segmented/*).» · 2 Items «Un Tab Item por opción.
  Para cambiar el seleccionado: en cada Item, State=Selected.»
- **Variantes**: «Ejes de variante: Type (2) · Items (3). Sin propiedades adicionales.» Type = Segment, Underline;
  Items = 2, 3, 4. Ejemplos de la hoja: «KG» «HP» · «Global» «España» «Amigos» · «Resumen» «Hits» «Progreso» «Logros».

### Segment (medido; ancho de ejemplo 358)
- Contenedor: ancho completo (358), alto **40**, padding **4** (`space/2xs`), fondo `bg/subtle` (`#F4F4F4` →
  `#2B2B2B`), radio **8** en Android. Nota literal Android: «Segment: contenedor con radio 8 y elementos con radio 4.»
  iOS: «Segment: forma de cápsula.»
- Items: **mismo ancho** (`weight(1f)`), alto **32**, separados **4** (2 items: 173 c/u; 3: 114; 4: 84,5).
- Item seleccionado: fondo `bg/inverse` (`#111111` → `#F4F4F4`), radio **4**, texto `content/inverse`.
- Item no seleccionado: sin fondo, texto `content/secondary` (`#4D4D4D` → `#CCCCCC`).
- Texto: `Label/M/Medium` (13, MAYÚS; peso medido igual en seleccionado y no), centrado.

### Underline (medido)
- Ancho completo; items de **mismo ancho** sin hueco (358/2 = 179; /3 = 119,3; /4 = 89,5), alto **44**.
- Seleccionado: texto `content/primary` (`#111111` → `#FFFFFF`) + indicador de **2** de alto a todo el ancho del
  item, color `bg/inverse` (`#111111` → `#F4F4F4`), pegado al borde inferior del item.
- No seleccionado: texto `content/tertiary` (medido `#6B6B6B` en claro, `#949494` en oscuro; P10).
- Divisor: línea de **1** `border/default` (`#E6E6E6` → `#2B2B2B`) a todo el ancho, **justo debajo** de los items
  (en la ficha el indicador queda encima del divisor, sin hueco; la hoja máster lo pinta 2 por debajo: P10).
- Texto `Label/M/Medium` (13, MAYÚS).

### Comportamiento
- Un toque selecciona; solo uno seleccionado. Sin animación definida en el Figma (propuesta: el fondo/indicador se
  desliza al nuevo item con `animateDpAsState`, 200 ms; marcar como propuesta en la tarea).
- Sin estados Pressed ni Disabled dibujados (ripple del sistema al tocar).

### Accesibilidad (literal)
«Anunciar la opción seleccionada y el total de opciones.» → contenedor `Modifier.selectableGroup()` y cada item
`Modifier.selectable(selected, role = Role.Tab)`; TalkBack anuncia «x de n» con `CollectionInfo`/`CollectionItemInfo`
(semantics).

### Android
- Segment: propio (`SingleChoiceSegmentedButtonRow` de M3 es contorneado y con check; no encaja).
- Underline: `PrimaryTabRow` de M3 con `indicator` propio (2 dp, `bg/inverse`, ancho completo del tab) y `divider`
  1 dp `border/default`; usar el `Tab(selected, onClick, …) { contenido }` (la sobrecarga con contenido no fija 48 de
  alto) con alto 44. Si se hace propio, mismo resultado.

### API Compose propuesta
```kotlin
enum class HbSegmentedType { Segment, Underline }

@Composable
fun HbSegmentedControl(
    items: List<String>,           // 2..4 (require)
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier, // fillMaxWidth por defecto dentro del componente
    type: HbSegmentedType = HbSegmentedType.Segment,
)
```

---

## 3.03 Tab Item — `HbTabItem` (internal)

- **Referencia**: `Chips and tabs/Ficha · Tab Item` (r0c0–r2c1) y `Chips and tabs/Tab Item` (hoja 826×110).
- Literal: «Elemento base de Segmented Control. No usar suelto.» · Cuándo: «Solo como pieza de Segmented Control.» ·
  Cuándo no: «Suelto en una pantalla.» · Anatomía: «Etiqueta · Texto de la pestaña (Label). Type = Segment o
  Underline; State = Default o Selected.»
- **Variantes**: «Ejes de variante: Type (2) · State (2) · Focus (2). Propiedades: Label.»
- **Medidas** (hoja, con «Global»): Segment 74 × **32** (padding horizontal **12**), Underline 74 × **44**; dentro del
  Segmented Control se estiran a partes iguales. Colores y texto: los del Segmented Control.
- **Foco**: Segment → anillo 2 `border/focus` con radio (36 de alto); Underline → anillo **rectangular** (radio 0),
  78 × 48.
- Notas literales: Android «Segment: radio 4.» · iOS «Segment: cápsula.» · Accesibilidad «La pestaña activa se anuncia
  como seleccionada.»
- La sección 04 de la ficha solo pinta los Default (Segment `#4D4D4D`, Underline gris claro); no aporta más.
- Compose: `internal fun HbTabItem(text: String, selected: Boolean, type: HbSegmentedType, onClick: () -> Unit,
  modifier: Modifier)`; no se exporta.

---

## 8.01 Tag — `HbTag`

- **Referencia**: `Tags and badges/Ficha · Tag` (r0c0 descripción; r0c0–r1c0 anatomía; r1c0 variantes y 1099–1330;
  r1c0–r1c1 claro/oscuro y 1479–1650; r2c0–r2c1 notas) y `Tags and badges/Tag` (hoja 474×86).
- **Descripción (literal)**: «Etiqueta de estado o categoría (no es interactiva). Altura 20, Label/S. Success,
  Warning, Error e Info siempre en versión sutil: el color nunca va solo, siempre con texto.»

| Cuándo usarlo | Cuándo no usarlo |
|---|---|
| Estado o categoría de un elemento (nivel, ejercicio, rol). | Acciones o filtros: usa Button o Chip. |
| Success, Warning, Error e Info siempre con texto. | Comunicar un estado solo con el color. |
| Brand para resaltar un dato clave. | Mensajes largos: usa Alert. |

- **Anatomía (literal)**: 1 Contenedor «Fondo y texto según Type. Altura 20.» · 2 Icono «Opcional (Icon),
  intercambiable.» · 3 Etiqueta «Texto en Label/S (Label).»
- **Variantes**: «Ejes de variante: Type (8). Propiedades: Label, Icon, Icon swap.» Neutral, Inverse, Brand, Brand
  Subtle, Success, Warning, Error, Info.

### Medidas (medidas)
- Alto **20**; radio **4** (`radius/2xs`); padding horizontal **8** (`space/xs`); «TAG» mide 37 de ancho.
- Etiqueta `Label/S/SemiBold` (11/16, +6 %, MAYÚS; peso medido), centrada en vertical.
- Icono opcional: tamaño **no dibujado** (P14); hueco icono‑texto `space/3xs` = 2 (Foundations: «separación
  icono-texto en tags»).

### Color por tipo (medido; claro → oscuro)
| Type | Fondo | Texto (e icono) |
|---|---|---|
| Neutral | `bg/subtle` `#F4F4F4` → `#2B2B2B` | `content/secondary` `#4D4D4D` → `#CCCCCC` |
| Inverse | `bg/inverse` `#111111` → `#F4F4F4` | `content/inverse` `#FFFFFF` → `#111111` |
| Brand | `bg/brand` `#E00038` → `#E00038` | `content/on-brand` `#FFFFFF` |
| Brand Subtle | `bg/brand-subtle` `#FEF0EF` → `#55000F` | `content/brand` `#E00038` → `#FF7D7F` |
| Success | `bg/success-subtle` `#E8F8EC` → `#012811` | `content/success` `#016533` → `#6EC088` |
| Warning | `bg/warning-subtle` `#FEF1E1` → `#805300` | `content/warning` `#805300` → **`#FDDDB6` medido** (P15) |
| Error | `bg/error-subtle` `#FEF0EC` → `#530E00`* | `content/error` `#AD2800` → `#FF8063`* |
| Info | `bg/info-subtle` `#EEF4FE` → `#00195F`* | `content/info` `#0E47C6` → `#7EA9FF`* |
\* Oscuro de Error e Info **no dibujado** (la sección «Light y Dark» solo pinta 6 tipos): sale de los tokens.

Notas (literal): «Igual en Android e iOS.» · «Colores desde los tokens tag/*.» → crear un mapa `tag/<type>/bg|fg` en el
tema apuntando a los semánticos de arriba.

### Accesibilidad (literal)
«El estado se entiende por el texto, no por el color.» No interactivo: sin `clickable`, sin rol; se lee como texto.

### Android
Propio (`Row` con fondo y forma). Nada de M3.

### API Compose propuesta
```kotlin
enum class HbTagType { Neutral, Inverse, Brand, BrandSubtle, Success, Warning, Error, Info }

@Composable
fun HbTag(
    text: String,
    modifier: Modifier = Modifier,
    type: HbTagType = HbTagType.Neutral,
    icon: Painter? = null,
)
```

---

## 8.02 Badge — `HbBadge`

- **Referencia**: `Tags and badges/Ficha · Badge` (r0c0 descripción y anatomía; r1c0 variantes y 1065–1340;
  claro/oscuro 1498–1660; notas r2c0) y `Tags and badges/Badge` (hoja 210×82).
- **Descripción (literal)**: «Indicador de notificaciones o novedades. Count = número (máx. 99+), Dot = punto sin
  número. Lleva un anillo del color del fondo para separarse del icono.»

| Cuándo usarlo | Cuándo no usarlo |
|---|---|
| Avisar de notificaciones o novedades sobre un icono o pestaña. | Como etiqueta de texto: usa Tag. |
| Count para cifras hasta 99+. | Quitar el anillo: lo separa del icono. |
| Dot cuando basta con señalar que hay novedades. | Cifras sin límite: se muestra 99+. |

- **Anatomía (literal)**: 1 Contenedor «Círculo en Brand o Inverse, con anillo del color del fondo
  (badge/ring/border).» · 2 Número «Solo en Count (Count).»
- **Variantes**: «Ejes de variante: Type (2) · Color (2). Propiedades: Count.» Type = Count, Dot; Color = Brand,
  Inverse.

### Medidas y color (medidos)
- **Count**: círculo **16 × 16** + anillo de **2** por fuera (20 × 20 en total). Número `Label/S/SemiBold` (11/16,
  peso medido), centrado.
- **Dot**: círculo **8 × 8**; anillo 2 por fuera (12 en total; no se ve en ninguna muestra porque siempre coincide con
  el fondo: P16).
- Brand: fondo `bg/brand`, número `content/on-brand`. Inverse: fondo `bg/inverse`, número `content/inverse` (oscuro
  no dibujado → `#F4F4F4` con `#111111` por tokens).
- Anillo `badge/ring/border`: blanco en claro y `#111111` en oscuro = `bg/canvas` (en la anatomía, sobre panel gris,
  se ve blanco).
- Más de 99 → «99+». La forma con 2–3 caracteres (píldora) **no está dibujada** (P16): propuesta alto 16, ancho mínimo
  16, padding horizontal 4 (`space/2xs`), radio completo.

### Accesibilidad (literal)
«Anunciar la cifra o «hay novedades» en la etiqueta del elemento que lo lleva.» → el badge en sí es
`clearAndSetSemantics {}`; el elemento padre incluye la cifra en su `contentDescription`/`stateDescription`.

### Android
- `BadgedBox` de M3 para colocarlo sobre un icono (arriba‑derecha); el badge en sí, propio (el `Badge` de M3 no
  tiene anillo). Notas literales: «Igual en Android e iOS.» · «Tokens badge/*.»

### API Compose propuesta
```kotlin
enum class HbBadgeColor { Brand, Inverse }
sealed interface HbBadgeValue { data object Dot : HbBadgeValue; data class Count(val n: Int) : HbBadgeValue }

@Composable
fun HbBadge(
    value: HbBadgeValue,                   // Count(n): n > 99 → «99+»; n <= 0 → no se pinta
    modifier: Modifier = Modifier,
    color: HbBadgeColor = HbBadgeColor.Brand,
    ringColor: Color = HbTheme.colors.bgCanvas, // el color del fondo sobre el que va
)
```

---

## Componente → dónde se usa

| Componente | Dónde (fichas y flujos del Figma) |
|---|---|
| Button Primary | Acción principal de cada pantalla, a ancho completo; p. ej. «Grabar Hit →» con `videocam` + `arrow_forward` (Ranking/Flujo 09 y 13). |
| Button Link | Acciones en línea: «Ver todos» (Ranking Flujos 01, 02, 03, 04, 06, 08, 09; Perfil/Flujo 06; también aparece en Login 02/04/06/09 — confirmar en cada spec si es Link), «¿Has olvidado tu contraseña?» (Login Flujos 02, 03, 04, 08). |
| Button Secondary / Tertiary / Ghost / Destructive | Acciones alternativas; Destructive para borrar tras Dialog. Icon only en barras, tarjetas y cabeceras. |
| FAB | «Subir Hit» en Android: Ranking (Icon L, sobre la Navigation bar), Navigation rail en medium/expanded (Pantallas Especiales/00). |
| Tab Bar · Subir hit | Solo iOS (su sitio en Android lo ocupa el FAB). |
| Botón grabar | Grabación del Hit (Ranking/Flujo 09 · Subir un Hit, 3 estados). |
| Botón social | Login: Iniciar sesión, errores, Google/Apple, recuperar contraseña (Flujos 02, 03, 04, 08). |
| Botón red social | Cabecera de Perfil (S Blanco) y hoja Compartir app (M Según tema); la ficha pide L en Compartir perfil, pero el Figma del 2026-11-28 no lo usa ahí. |
| Chip | Filtros del ranking: «Orden», «Género», «Nivel», «Edad» (Ranking Flujos 01–06, 08, 09; Tutorial 01). |
| Segmented · Segment | Alternar datos: «Global» «España» «Amigos» (filtro de localización, Ranking/Flujo 04), «KG» «HP». |
| Segmented · Underline | Secciones: «Fuerza» «Físico» «Ritmo» (Métricas), pestañas de perfil («Resumen»…, Perfil). |
| Tag | Nivel («Élite»…, Ranking Flujos 04, 05, 08, 09, 13), ejercicio, rol; el resto lo fijan las specs de área. |
| Badge | Notificaciones/novedades sobre icono o pestaña; Hits pendientes (`ds-content.md`). |

---

## Preguntas y contradicciones del Figma

- **P1 · Glass en Android.** Button Type Glass es «Solo iOS» (Ficha · Button r2c0, y 2050; r3c0 y 2696). Las pantallas
  iOS que usen Glass (controles flotantes sobre vídeo/foto, barras) necesitan un equivalente Android y el Figma no lo
  da. Propuesta: Tertiary con fondo `bg/canvas` y `Shadow/Raised`. Además la hoja `Button` (r1c0–r1c1, x≈780,
  y 996–1130) pinta Glass Pressed gris oscuro `#414141` con texto oscuro, distinto de la ficha (gris claro): error de la
  hoja, no afecta a Android.
- **P2 · Link sin solo icono.** La hoja no tiene Link con Icon only: `HbIconButton` no lo admite. Confirmar.
- **P3 · Estado Cargando.** No hay «loading» en Button (ni en ningún componente de esta spec). La propuesta del API
  (spinner del tamaño del icono, mismo ancho) es nuestra.
- **P4 · Tamaño de icono en botones con texto.** No está en la ficha. En «Grabar Hit →» (Ranking/Flujo 09 r1c1,
  [1181,984]) la flecha mide 20 y la cámara 21 × 17 de glifo (cuadra con 24). Se propone 20 en L (M 20, S 16) y
  confirmar si `videocam` va a 24.
- **P5 · Badge en Icon only.** La anatomía del Button lo nombra («Solo con Icon only=Yes, para avisos numéricos.») pero
  ninguna variante lo dibuja: falta posición y desplazamiento. Propuesta: arriba‑derecha con `BadgedBox`.
- **P6 · FAB sin Pressed/Disabled.** Solo Focus Off/On. Propuesta: ripple + `bg/brand-pressed`.
- **P7 · FAB Extended L de 48 frente a Icon L de 56** (hoja `FAB`, r0c0). M3 usa 56 para ambos. Confirmar 48.
  Tampoco dice si el Extended se contrae a Icon al hacer scroll (patrón M3) ni qué pantallas usan Extended.
- **P8 · FAB redondo.** `Ranking/Exploración · Tu posición fija` (r0c0 [160,328]) dice «Subir Hit vuelve a ser un FAB
  redondo junto al tab bar.», contra la ficha («cuadrado de esquinas redondeadas»). Es «Solo wireframe»; manda la
  ficha salvo que se diga lo contrario.
- **P9 · Chip Selected + Pressed** no existe; tampoco Selected + Disabled. Propuesta: ripple sobre Selected; Disabled
  ignora Selected.
- **P10 · Underline.** (a) Texto no seleccionado en claro mide `#6B6B6B` (Tab Item y Segmented Control, sin token
  exacto); en oscuro `#949494` = `content/tertiary`. Se usa `content/tertiary` (`#737373` en claro). (b) La hoja
  `Segmented Control` (y 264–269) pone el indicador 2 por debajo del divisor con 2 de hueco; la ficha (r1c0 y 1405–1408;
  r2c0 y 1985–1988) lo pone justo encima. Se sigue la ficha. (c) Alto 44 < 48 de zona táctil mínima.
- **P11 · Botón grabar**: sin Pressed/Disabled/Focus ni animación entre estados; el Figma lo pinta con anillo negro en
  claro y blanco en oscuro, pero en la cámara siempre va blanco. Confirmar que no hay variante «grabando» con
  contador (el HUD está en `upload.md`).
- **P12 · Pictograma «Pasar al levantamiento»** (halterófilo con barra): no está en Material Symbols ni en el catálogo
  de iconos de Foundations; hay que exportarlo como vector.
- **P13 · Botón social en Android.** (a) ¿Se muestra «Continuar con Apple» en Android? Login no tiene pantallas Android
  propias y la app actual solo ofrece Google. (b) El texto de Apple va en SF Pro según el Figma; SF Pro no se puede usar
  en Android: ¿Barlow/Roboto o asset de Apple? (c) La ficha usa «Continuar con Apple» como texto de la variante Google
  (marcador).
- **P14 · Tag con icono**: no se dibuja ningún Tag con icono; falta el tamaño (propuesta 12).
- **P15 · Tag Warning en oscuro**: texto medido `#FDDDB6` (amber/200), no `content/warning` oscuro (amber/400
  `#F6B04A`). ¿Los tokens `tag/*` difieren de `content/*`? Error e Info en oscuro no se dibujan.
- **P16 · Badge**: forma con «99+» o 2 cifras no dibujada; anillo del Dot invisible en todas las muestras; Inverse en
  oscuro no dibujado.
- **P17 · Button S** usa el mismo texto que M (13, medido). La ficha solo dice «estilo Label». Confirmar.
- **P18 · Numeración**: la portada de Buttons numera 1.01–1.04 y «2.05» para Botón social. Sin efecto.

---

## Código Android actual (rama `feature/4.0-android`) y qué se sustituye

| Hoy | Dónde | Destino 4.0 |
|---|---|---|
| `HitButton` + `HitButtonType {Primary, Secondary, Tertiary, Destructive}` + `HitButtonSize {Medium, Large}` (`designsystem/components/HitButton.kt`): siempre `fillMaxWidth`, radio 8, Inter, paleta 3.x (`Primary500 #D41568`), Tertiary transparente con borde `Gray600`, loading con `CircularProgressIndicator` | 19 llamadas en 13 ficheros (auth: Welcome, SignIn, SignUp, RecoverPassword; hit: RecordHit, EditVideo, SavedHits, HitUploadSheet; profile/CompleteProfile; settings/Calculator; `HitPopup`, `ErrorConnectionView`) | `HbButton` (se borra al migrar la última pantalla, A4) |
| `IconButton` de M3 (4) y `TextButton` de M3 (4: diálogos, `EventDatePicker` en `FormBits.kt`) | `Common.kt` (`HitTopBar`), diálogos | `HbIconButton` (Ghost) / `HbButton` Link o Ghost; los diálogos del sistema (DatePicker) los decide `ds-forms.md` |
| `FloatingActionButton` de M3 (`containerColor = Primary500`, `Icons.Filled.Add`) | `feature/hit/HitUploadSheet.kt` | `HbFab` (Icon L) en el `Scaffold` del shell; el sheet se borra (`upload.md`) |
| Botón de grabar: círculo rojo 56 con borde blanco 5 / círculo blanco con `Pause` | `feature/hit/RecordHitScreen.kt` (l. 225–231) | `HbRecordButton` (3 estados, anillo 76) |
| Fila «Continuar con Google» (texto `Gray600`, `bodyDefaultRegular`) | `feature/auth/SignInScreen.kt`, `SignUpScreen.kt` | `HbSocialButton(Google)` |
| Iniciales de red en círculos («IG», «WA»…) y `im_icon_instagram/tik_tok/facebook/x.png` | cabecera de Perfil, hoja Compartir app | `HbSocialNetworkButton` + `ic_social_*` (F15.2; fuera `ic_social_link`) |
| Segmentados propios: `MetricsSegmented` (`MetricsUi.kt`), `Segmented` (`RankingFilterSheets.kt`), `GenderSegmented` (`CalculatorScreen.kt`, `EditProfileScreen.kt`), `SavedHitsFilterSegment` (`SavedHitsScreen.kt`) | métricas, ranking, ajustes, hits guardados | `HbSegmentedControl` (Segment o Underline según la pantalla) |
| Chips de rango con contorno azul | `StrengthDetailScreen.kt`, `MetricDetailScreen.kt` | lo que digan `metrics-*.md` (`HbChip` o `HbSegmentedControl`) |
| `LevelBadge` (nivel, `bodySmallRegular` h8/v2 radio 4), `NoDataBadge`, badge de umbral en `TutorialComponents.kt`, chip de deporte en `HitUploadSheet.kt`, `SystemBadge` en `CompleteProfileScreen.kt` | ranking, métricas, tutoriales, perfil | `HbTag` (tipo según el caso) |
| Contador redondo de 24 `Primary500` (Hits sin subir) | `HitUploadSheet.kt` (l. 328–336) | `HbBadge` Count (16 + anillo 2) |
| `PositionBadge` (TOP 1–3 con metales) | `RankingScreen.kt`, `UserDetailModal.kt` | **No** es Tag ni Badge: es de la Ranking Card (`ranking.md`) |
| `LabelledDivider`, `HitTopBar` (`Common.kt`) | auth, varias | Fuera de esta spec: `ds-content.md` (Divider) y `ds-navigation-feedback.md` (Header) |
