# Diseño 4.0 — Design System · Controles de formulario y notificaciones

> Fuente: `Scope-ref/Design System/Form Controls` (25 PDFs) y `Scope-ref/Design System/Notificacions` (7 PDFs).
> Leído: Portada · Form Controls; Ficha · y hoja de variantes de Text Field, Search Field, Checkbox, Radio, Switch,
> Stepper, Option Row, Exercise Selector; las 8 «Etiqueta · componente principal»; Portada · Notifications;
> Ficha · Notificación de subida; Notificación de subida · Android; Ficha · Live Activity; Live Activity · iOS; las 2
> «Etiqueta». Contraste con pantallas: Login/Flujo 02, 03 y 05, Ranking/Flujo 09, Login/Flujo 06,
> Animaciones/Documentación · Live Activity y notificación de subida. Última revisión: 2026-11-17.
> **Puesta al día (F15.10, 2026-11-29)** con la LIBRARY del 2026-11-28: la Notificación de subida pasa a 4 × 8 (nota
> en su sección; manda `upload.md` UPL-NOT). En Switch solo cambia la descripción («On = bg/brand. Off = muted con
> borde (Android)…»), igual que lo que hace Android; el resto de fichas, sin cambios.

## Resumen

Diez componentes: ocho controles de formulario (Text Field, Search Field, Checkbox, Radio, Switch, Stepper, Option
Row, Exercise Selector) y dos de notificación de la subida en segundo plano (Notificación de subida · Android, que se
implementa; Live Activity · iOS, que solo sirve de comparación). Las «Etiqueta · componente principal» son rótulos de
la librería («COMPONENTE PRINCIPAL · CHECKBOX», «… · SWITCH», «… · STEPPER», «… · OPTION ROW», «… · RADIO»,
«… · SEARCH FIELD», «… · EXERCISE SELECTOR», «… · TEXT FIELD», «… · LIVE ACTIVITY», «… · NOTIFICACIÓN DE SUBIDA»):
no tienen contenido de diseño.

**Cómo se ha medido.** Además de mirar teselas y zooms, se han leído los vectores de los PDFs (rellenos, trazos,
radios, tamaños de texto). Las medidas en pt son dp (README). Los pesos de letra no vienen en los PDFs (las fuentes van
como glifos): se han deducido comparando el grosor del trazo con la hoja `Foundations/03 · Typography` y se marcan
«(deducido)».

**Categorías del Figma** (Portada · Form Controls):
- *Sistema puro*: «Nativo tal cual. De HitBosss solo el acento.» → Switch, Notificación de subida.
- *Sistema personalizado*: «Estructura y comportamiento nativos de cada plataforma con los colores, la tipografía y los
  iconos de HitBosss.» → Text Field, Search Field, Checkbox, Radio, Option Row, Exercise Selector, Live Activity.
- *Marca pura*: «Idéntico en Android e iOS.» → Stepper.

### Inventario

| Componente (n.º Figma) | Categoría · plataformas | PDFs · teselas | Variantes dibujadas | Compose |
|---|---|---|---|---|
| Text Field (2.01) | Sistema personalizado · Android·iOS | Ficha · Text Field r0c0–r3c1; Text Field r0c0 | State: Default, Focused, Error, Disabled (4) × Light/Dark × Android/iOS | `HbTextField` |
| Search Field (3.07) | Sistema personalizado · Android·iOS | Ficha · Search Field r0c0–r3c1; Search Field r0c0 | Plataforma (2) × State: Default, Focused, Filled, Disabled (4) × Light/Dark | `HbSearchField` |
| Checkbox (2.02) | Sistema personalizado · Android·iOS | Ficha · Checkbox r0c0–r2c1; Checkbox r0c0 | State: Unchecked, Checked (2) × Focus Off/On (2) × Light/Dark | `HbCheckbox` |
| Radio (3.06) | Sistema personalizado · Android e iOS idénticos | Ficha · Radio r0c0–r2c1; Radio r0c0 | Selected No/Yes (2) × State Default/Disabled (2) × Focus Off/On (2) × Light/Dark | `HbRadioButton` |
| Switch (2.03) | Sistema puro · Android·iOS | Ficha · Switch r0c0–r2c1; Switch r0c0 | Plataforma (2) × Estado Off/On (2) × Focus Off/On (2) × Light/Dark | `HbSwitch` |
| Stepper (2.04) | Marca pura · Android e iOS idénticos | Ficha · Stepper r0c0–r2c1; Stepper r0c0 | Una (propiedades Value, Unit) × Light/Dark | `HbStepper` |
| Option Row (2.05) | Sistema personalizado · Android e iOS idénticos | Ficha · Option Row r0c0–r2c1; Option Row r0c0 | State Default/Selected (2) × Focus Off/On (2) × Light/Dark | `HbOptionRow` |
| Exercise Selector (3.08) | Sistema personalizado · Android·iOS | Ficha · Exercise Selector r0c0–r3c1; Exercise Selector r0c0 | Plataforma (2) × State Default/Pressed (2) × Focus Off/On (2) × Light/Dark | `HbExerciseSelector` |
| Notificación de subida (10.02) | Sistema puro · Solo Android | Ficha · Notificación de subida r0c0–r3c1; Notificación de subida · Android r0c0 | Formato: Contraída, Expandida, Chip barra de estado (3) × Estado: Subiendo, Sin conexión, Hit publicado, Cancelada, Error (5) × Light/Dark | `HitUploadNotifications` (no Compose) |
| Live Activity (10.01) | Sistema personalizado · Solo iOS | Ficha · Live Activity r0c0–r3c1; Live Activity · iOS r0c0–r0c1 | Formato: Compacto, Mínimo, Expandido, Bloqueo (4) × los mismos 5 estados | — (solo iOS) |

Total: 10 componentes y 77 combinaciones de variante dibujadas sin contar tema: controles 45 (TF 4 · SF 8 · CB 4 ·
RD 8 · SW 8 · ST 1 · OR 4 · ES 8), Notificación 12 (Contraída y Expandida × 5 estados + chip en 2; el eje nominal daría
15) y Live Activity 20.

## Tokens que usan estos componentes

Resueltos con `Foundations/02 · Colour` y comprobados contra el color que pinta cada componente.

| Token | Claro | Oscuro |
|---|---|---|
| `bg/canvas` | #FFFFFF | #111111 |
| `bg/surface` | #FFFFFF | #1C1C1C |
| `bg/subtle` | #F4F4F4 | #2B2B2B |
| `bg/muted` | #E6E6E6 | #4D4D4D |
| `bg/inverse` | #111111 | #F4F4F4 |
| `bg/disabled` | #F4F4F4 | #2B2B2B |
| `bg/brand` | #E00038 | #E00038 |
| `bg/pressed` | #111111 al 8 % | #FFFFFF al 8 % |
| `content/primary` | #111111 | #FFFFFF |
| `content/secondary` | #4D4D4D | #CCCCCC |
| `content/tertiary` | #6B6B6B (ver Preguntas 1) | #949494 |
| `content/disabled` | #CCCCCC | #4D4D4D |
| `content/inverse` | #FFFFFF | #111111 |
| `content/inverse-secondary` | #CCCCCC | #4D4D4D |
| `content/on-brand` | #FFFFFF | #FFFFFF |
| `content/brand` | #E00038 | #FF7D7F |
| `content/error` | #AD2800 | #FF8063 |
| `border/default` | #E6E6E6 | #2B2B2B |
| `border/strong` | #CCCCCC | #4D4D4D |
| `border/inverse` | #111111 | #FFFFFF |
| `border/brand` | #E00038 | #E00038 |
| `border/error` | #D63A10 | #FF8063 |
| `border/focus` | #0E47C6 | #7EA9FF |

Radios: `radius/2xs` 4 · `radius/xs` 8 · `radius/sm` 12 · `radius/md` 16 · `radius/xl` 24 · `radius/full`. Bordes:
`border/thin` 1 dp («Contornos y divisores»), `border/thick` 2 dp («Foco y selección»). Espacios: `space/2xs` 4 ·
`xs` 8 · `sm` 12 · `md` 16 · `lg` 20 · `xl` 24.

Estilos de texto usados (de `Foundations/03 · Typography`):

| Estilo | Definición | Dónde |
|---|---|---|
| Label/S/SemiBold (deducido) | Barlow SemiBold 11/16, +6 %, MAYÚS | Etiqueta del Text Field |
| Label/S/Medium (deducido) | Barlow Medium 11/16, +6 %, MAYÚS | Nota («Detalle») del Option Row |
| Label/M/Medium (deducido) | Barlow Medium 13/16, +4 %, MAYÚS | Unidad del Stepper («KG») |
| Label/L/Bold (deducido) | Barlow Bold 15/20, +4 %, MAYÚS | Etiqueta del Option Row |
| Body/S/Regular | Barlow Regular 13/16 | Ayuda/error del Text Field, etiqueta del Checkbox |
| Body/M/Regular | Barlow Regular 15/20 | Valor y placeholder del Text Field, etiqueta del Radio |
| Body/L/Regular | Barlow Regular 17/24 | Texto del Search Field |
| Figure/M | Saira Condensed Bold 20/24 | Cifra del Stepper |
| Display/M | Saira Condensed ExtraBold 28/32, MAYÚS | Nombre del Exercise Selector |

Iconos: Material Symbols Sharp en Android, 24×24, color siempre con tokens `content/*` (Foundations/06 · Icons).
Equivalencias usadas aquí (Iconos · Equivalencias Android/iOS): `send`↔`paperplane.fill`, `search`↔`magnifyingglass`,
`close`↔`xmark`, `keyboard_arrow_down`↔`chevron.down`, `check`, `error`↔`exclamationmark.circle.fill`, `add`↔`plus`,
`remove`↔`minus`, `upload`, `wifi_off`↔`wifi.slash`.

## Patrones comunes

- **Foco de edición (campos de texto).** Text Field y Search Field en «Focused» cambian el borde a 2 dp *por dentro*
  del contenedor (no crece el tamaño). Es el estado de escribir (foco de entrada, también al tocar).
- **Anillo de foco (`Focus = On`).** Checkbox, Radio, Switch, Option Row y Exercise Selector tienen la variante
  «Focus On» que «muestra el anillo de foco (teclado, TalkBack, acceso total con teclado)»: trazo de 2 dp
  `border/focus` *por fuera* del componente, que sigue su forma (radio = radio del componente + 2). Excepción: el del
  Checkbox es rectangular sin redondeo y rodea casilla + etiqueta (Preguntas 5). En Android se pinta solo con foco de
  teclado/D-pad/acceso con interruptores (en modo táctil los clicables no reciben foco); TalkBack pinta su propio
  recuadro de accesibilidad y no se puede sustituir. Implementar una vez como `Modifier.hbFocusRing(shape)`.
- **Error = icono + mensaje, nunca solo color** (Text Field; Login/Flujo 03: «El error siempre va en rojo-anaranjado y
  con icono, nunca solo con color.»).
- **Mayúsculas** las pone el estilo (Label/*, Display/*), no el string.
- **Zonas táctiles**: Radio 48 dp de alto (dicho en la ficha); Switch 48 dp («Zona táctil de 48 / 44 en código»); el
  resto no lo dice (ver cada componente).
- Ningún componente dibuja animaciones ni duraciones; donde se cita una es la nativa del control base.

---

## Text Field (2.01)

- **Referencia**: Ficha · Text Field (r0c0 descripción y anatomía; r1c0–r1c1 variantes; r2c0–r3c1 plataformas,
  temas y notas); hoja Text Field r0c0: Default y 33–137, Focused y 149–249, Error y 261–361, Disabled y 373–473
  (x 33–391). En pantallas: Login/Flujo 02 y 03 (correo y contraseña), Login/Flujo 05 (crear cuenta).
- **Descripción (literal)**: «Campo de texto. Error siempre con icono + mensaje (no solo color). Focused con borde de
  2 px.»
- **Cuándo usarlo**: «Introducir texto: nombre, correo, peso.» · «Mostrar un error con icono y mensaje.»
- **Cuándo no**: «Elegir de una lista corta: usa Chip, Option Row o un selector.» · «Comunicar el error solo con el
  color.»

### Anatomía (literal)
1. **Etiqueta** — «Opcional (Show label).»
2. **Campo** — «Valor o texto de ayuda. Focused = borde de 2 px.» («texto de ayuda» aquí = placeholder.)
3. **Icono final** — «Opcional (Icon end), intercambiable.»
4. **Ayuda o error** — «Opcional (Show helper). En Error lleva icono y mensaje.»

Textos de ejemplo del Figma: etiqueta «Comentario», placeholder «Escribe un comentario…» (con el carácter «…»),
ayuda «Visible para todos», icono final `send`. Es el campo de comentar un Hit.

### Variantes y propiedades
Ejes: `State` (4): Default, Focused, Error, Disabled. Propiedades: `Label`, `Value`, `Helper`, `Show label`,
`Show helper`, `Icon end`, `Icon end swap`. No hay en el Figma: contador de caracteres, multilínea, campo de
contraseña con ojo, prefijo/sufijo de unidad ni variante de tamaño.

### Medidas (Android)
- Ancho: el del contenedor (358 en el marco de 390 con márgenes de 16).
- Bloque vertical: etiqueta (línea 16) · **12** · campo **48** · **12** · ayuda/error (línea 16). Medido igual en la
  hoja de variantes y en Login/Flujo 02, 03 y 05. Entre dos campos seguidos de un formulario hay 20 (Login/Flujo 02:
  de la caja del campo a la caja de la etiqueta siguiente).
- Campo: alto 48, radio 12 (`radius/sm`), borde por dentro: 1 dp en Default y Disabled, 2 dp en Focused y Error.
- Texto (valor/placeholder) Body/M/Regular 15/20, centrado en vertical, a 16 dp + grosor del borde del lado izquierdo
  (17 en Default; en Figma pasa a 18 en Focused/Error, se mueve 1 dp). Recomendación: dejarlo fijo en 17 para que no
  salte al enfocar.
- Icono final: 24×24 (glifo `send` 19×16), centrado en vertical, ≈12 dp del borde derecho. Si es una acción, zona
  táctil 48×48 centrada en el icono.
- Etiqueta: Label/S/SemiBold (deducido) 11/16 MAYÚS, alineada con el borde izquierdo del campo.
- Ayuda: Body/S/Regular 13/16. En Error: icono `error` de 16×16 (glifo 13,3) + 4 dp + mensaje, centrados en vertical.

### Colores por estado

| Parte | Default | Focused | Error | Disabled |
|---|---|---|---|---|
| Fondo del campo | `bg/surface` #FFFFFF / #1C1C1C | `bg/surface` | `bg/surface` | `bg/disabled` #F4F4F4 / #2B2B2B |
| Borde | 1 dp `border/strong` #CCCCCC / #4D4D4D | 2 dp `border/inverse` #111111 / #FFFFFF | 2 dp `border/error` #D63A10 / #FF8063 | 1 dp `border/default` #E6E6E6 / #2B2B2B |
| Placeholder | `content/tertiary` #6B6B6B / #949494 | — | — | `content/disabled` #CCCCCC / #4D4D4D |
| Valor escrito | `content/primary` #111111 / #FFFFFF (no dibujado en Default; ver nota) | `content/primary` | `content/primary` | `content/disabled` |
| Etiqueta | `content/secondary` #4D4D4D / #CCCCCC | igual | igual | `content/disabled` |
| Icono final | `content/primary` | igual | igual | `content/primary` en el Figma (Preguntas 3) |
| Ayuda | `content/tertiary` | igual | icono + texto `content/error` #AD2800 / #FF8063 | `content/tertiary` |

Nota: el Figma pinta el mismo texto «Escribe un comentario…» en gris en Default y en negro en Focused/Error; se lee
como placeholder (Default) y valor (Focused/Error). Regla: placeholder siempre `content/tertiary`; valor siempre
`content/primary` (salvo Disabled).

### Comportamiento
- Tocar cualquier punto del campo da el foco (no solo la línea de texto). Con foco → borde 2 dp `border/inverse`.
- Error: lo decide la pantalla (`errorText != null`); el mensaje de error sustituye a la ayuda en el mismo hueco.
  Error y foco a la vez no está dibujado; propuesta: manda Error (borde `border/error`).
- Validación: el componente no la define. Login/Flujo 05 muestra en la contraseña el error «La contraseña no cumple
  los requisitos.» y debajo una lista «Debe contener:» con cada requisito cumplido (check verde) o no (icono de
  error); esa lista es de la pantalla, no del campo (ver `login.md`).
- Teclado: no lo define el DS; lo pone cada pantalla. Usos dibujados: «Correo electrónico» (placeholder
  «tucorreo@email.com», teclado de correo, siguiente), «Contraseña» («Tu contraseña» / «Crea una contraseña» /
  «Repite la contraseña», con puntos), «Comentario» (texto, icono `send` como acción de enviar).
- Una línea por defecto. Si un texto no cabe, desplaza horizontalmente (no se dibuja multilínea).

### Accesibilidad (literal)
«Error siempre con icono y mensaje.» · «Etiqueta visible o accesible en todos los estados.» → si `label` es null,
exigir una etiqueta accesible. El error se expone con `semantics { error(msg) }`; el icono final de acción lleva
`contentDescription`.

### Android frente a iOS
- Android: «Campo con borde de 1 px.» (fondo `bg/surface`).
- iOS: «Campo relleno, sin borde (fondo background/interface/subtle).» — pero la tabla iOS del mismo Figma lo pinta
  relleno *y* con borde 1 dp #CCCCCC (Preguntas 2). Las pantallas (dibujadas en iPhone) usan la versión con borde y
  fondo blanco.
- No es el `OutlinedTextField` de Material 3 (la etiqueta va fuera y no flota): se construye con `BasicTextField`.

### API Compose propuesta
```kotlin
enum class HbFieldState { Default, Focused, Error, Disabled }   // derivado, para colores y previews

@Composable
fun HbTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,                     // Show label
    placeholder: String? = null,
    helperText: String? = null,                // Show helper
    errorText: String? = null,                 // != null → State=Error; sustituye a helperText
    enabled: Boolean = true,                   // false → State=Disabled
    trailingIcon: Painter? = null,             // Icon end (Material Symbols Sharp)
    trailingIconContentDescription: String? = null,
    onTrailingIconClick: (() -> Unit)? = null, // si no es null, el icono es un botón de 48 dp
    accessibilityLabel: String? = label,       // obligatorio si label == null
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    interactionSource: MutableInteractionSource? = null,
)
```

---

## Search Field (3.07)

- **Referencia**: Ficha · Search Field (r0c0 descripción; r1c0 anatomía y variantes; r2c0–r3c1 plataformas, temas y
  notas); hoja Search Field r0c0: Android Default (24,24), Android Focused (406,24), Android Filled (24,104), Android
  Disabled (406,104); iOS en y 184 y 264 con el mismo orden.
- **Descripción (literal)**: «Campo de búsqueda en forma de cápsula con lupa, texto y botón de borrar (solo cuando
  hay texto). Focused con borde de 2 px.»
- **Cuándo usarlo**: «Buscar ejercicios, usuarios o grupos en una lista larga.»
- **Cuándo no**: «Filtrar con pocas opciones: usa Chip.» · «Texto libre de un formulario: usa Text Field.»
- Placeholders usados en pantallas: «Buscar ejercicio», «Buscar país», «Buscar competidor o círculo». Texto escrito
  de ejemplo: «Press banca».

### Anatomía (literal)
1. **Lupa** — «Icono de búsqueda: Material Symbols en Android y SF Symbols en iOS.»
2. **Texto** — «Marcador de posición o texto escrito.»
3. **Borrar** — «Aparece solo en Filled.»

### Variantes
Ejes: `Plataforma` (2) · `State` (4): Default, Focused, Filled, Disabled. «Sin propiedades adicionales.» No se
dibuja Focused con texto (Focused + Filled).

### Medidas (Android)
- Alto **56** («Alto 56, como la barra de búsqueda de Material 3.»), ancho del contenedor (358), cápsula (radio 28,
  `radius/full`). iOS: alto 44, radio 22.
- Lupa `search` 24×24 (glifo 18×18) a 16 dp del borde izquierdo; texto a 12 dp de la lupa (x = 52 desde el borde).
  Con el borde de foco de 2 dp el contenido se desplaza 2 dp en Figma; recomendación: no desplazarlo.
- Texto Body/L/Regular 17/24, centrado en vertical.
- Borrar `close` 24×24 (glifo 14×14) a 16 dp del borde derecho; zona táctil 48.
- Focused: borde 2 dp por dentro.

### Colores por estado

| Parte | Default | Focused | Filled | Disabled |
|---|---|---|---|---|
| Fondo | `bg/subtle` #F4F4F4 / #2B2B2B | `bg/canvas` #FFFFFF / #111111 | `bg/subtle` | `bg/subtle` (= `bg/disabled`) |
| Borde | — | 2 dp `border/focus` #0E47C6 / #7EA9FF | — | — |
| Lupa | `content/secondary` #4D4D4D / #CCCCCC | igual | igual | `content/disabled` #CCCCCC / #4D4D4D |
| Placeholder | `content/tertiary` #6B6B6B / #949494 | igual | — | `content/disabled` |
| Texto escrito | — | — | `content/primary` #111111 / #FFFFFF | — |
| Borrar | — | — | `content/secondary` | — |

Ojo: el foco del Search Field es **azul** (`border/focus`) y el del Text Field **negro** (`border/inverse`)
(Preguntas 4).

### Comportamiento
- El botón Borrar aparece en cuanto hay texto (independiente del foco) y vacía el campo.
- Búsqueda en vivo o al pulsar buscar: no lo dice el DS; lo decide cada pantalla (ver `ranking.md`, etc.).
  Teclado: texto, acción `ImeAction.Search` (propuesta).

### Accesibilidad (literal)
«El botón de borrar necesita etiqueta accesible.» · «Focused con borde de 2 px.» El Figma no da el texto de la
etiqueta: se propone «Borrar» (nombre de la parte en la anatomía) → string a confirmar.

### Android
Componente propio con `BasicTextField` (no el `SearchBar` de Material 3, que se expande y lleva elevación); toma de
M3 el alto 56 y la forma de cápsula.

### API Compose propuesta
```kotlin
@Composable
fun HbSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,                       // «Buscar ejercicio»…
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSearch: ((String) -> Unit)? = null,      // ImeAction.Search
    clearContentDescription: String = stringResource(R.string.search_clear),
    interactionSource: MutableInteractionSource? = null,
)
```

---

## Checkbox (2.02)

- **Referencia**: Ficha · Checkbox (r0c0 descripción y anatomía; r1c0–r1c1 variantes y temas; r2c0–r2c1 notas);
  hoja Checkbox r0c0: Unchecked (24,24), Checked (24,60), Unchecked Focus On (24,96), Checked Focus On (24,132). En
  pantallas: Login/Flujo 05 («Acepto la Política de privacidad», «Acepto los Términos y condiciones de uso»).
- **Descripción (literal)**: «Casilla con etiqueta para marcar una opción de forma independiente. Dos estados:
  Unchecked y Checked.»
- **Cuándo usarlo**: «Marcar o desmarcar una opción independiente.» · «Confirmar condiciones o preferencias simples.»
- **Cuándo no**: «Ajustes que se aplican al instante: usa Switch.» · «Elegir una sola opción entre varias: usa Option
  Row.»

### Anatomía (literal)
1. **Casilla** — «Cuadro que muestra el check cuando está marcada.»
2. **Etiqueta** — «Texto de la opción (Label).»

### Variantes
Ejes: `State` (2) Unchecked/Checked · `Focus` (2) Off/On. Propiedad: `Label`. No hay Disabled, Error ni
indeterminado dibujados (aunque el catálogo de iconos tiene `check_indeterminate_small`).

### Medidas
- Casilla 20×20, radio 4 (`radius/2xs`), borde 1,5 dp por dentro (sin borde cuando está marcada).
- Check: trazo fino blanco/negro de 10,8×7,8 centrado.
- Etiqueta Body/S/Regular 13/16, a 12 dp de la casilla, centrada en vertical con ella. Alto del control: 20.
- En Login/Flujo 05 las casillas van a 32 de paso (20 + 12 entre filas).
- Anillo de foco: rectángulo de 2 dp `border/focus` sin redondeo, por fuera de casilla + etiqueta.

### Colores

| Parte | Unchecked | Checked |
|---|---|---|
| Fondo casilla | `bg/surface` #FFFFFF / #1C1C1C | `bg/inverse` #111111 / #F4F4F4 |
| Borde casilla | 1,5 dp `border/strong` #CCCCCC / #4D4D4D | — |
| Check | — | `content/inverse` #FFFFFF / #111111 |
| Etiqueta | `content/primary` #111111 / #FFFFFF | igual |

### Comportamiento y accesibilidad
- Toda la fila (casilla + etiqueta) conmuta: «La etiqueta debe ser tocable junto con la casilla.» →
  `Modifier.toggleable(role = Role.Checkbox)` sobre la fila; la casilla sin click propio.
- Zona táctil: no la fija el Figma. Con la fila de 20 de alto y 32 de paso, una zona de 48 cambiaría el espaciado
  (Preguntas 6).

### Android
«Casilla de Material 3 con identidad HitBosss.» (iOS: «Misma casilla, con tokens de HitBosss.») El `Checkbox` de M3
mide 18 dp, borde 2 dp y radio 2, no configurables: se dibuja propio (Canvas) con las medidas de arriba.

### API Compose propuesta
```kotlin
@Composable
fun HbCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,                  // sin diseño en Figma (Preguntas 7)
    interactionSource: MutableInteractionSource? = null,
)
```

---

## Radio (3.06)

- **Referencia**: Ficha · Radio (r0c0–r1c0 descripción y anatomía; r1c0 variantes; r2c0–r2c1 temas y notas); hoja
  Radio r0c0: fila y 36 = no seleccionado, fila y 108 = seleccionado; columnas: Default (x 32), Default Focus On
  (152–262), Disabled (292), Disabled Focus On (412–522).
- **Descripción (literal)**: «Selección única entre varias opciones visibles a la vez. Aro de 20 px con punto central
  cuando está seleccionado y zona táctil de 48 px de alto.»
- **Cuándo usarlo**: «Elegir una sola opción entre varias visibles a la vez.» · «Formularios largos con pocas
  opciones.»
- **Cuándo no**: «Marcar varias opciones: usa Checkbox.» · «Opciones en hojas o listas cortas: usa Option Row.»

### Anatomía (literal)
1. **Aro** — «Círculo de 20 px; seleccionado, en el rojo de marca.»
2. **Punto** — «Círculo central de 10 px, visible solo si está seleccionado.»
3. **Etiqueta** — «Texto de la opción (Label).»

### Variantes
Ejes: `Selected` (2) No/Yes · `State` (2) Default/Disabled · `Focus` (2) Off/On. Propiedad: `Label`.

### Medidas
- Fila de 48 de alto (zona táctil), padding izquierdo 8 (a la derecha de la etiqueta quedan ≈18).
- Aro: diámetro exterior 20, trazo 2, dentro de una caja de 24. Punto: 10, centrado.
- Etiqueta Body/M/Regular 15/20, a 12 dp de la caja de 24.
- Anillo de foco: 2 dp `border/focus` por fuera de la fila de 48, radio 16 por dentro (18 por fuera).

### Colores

| Parte | No sel. Default | Sel. Default | No sel. Disabled | Sel. Disabled |
|---|---|---|---|---|
| Aro | `border/strong` #CCCCCC / #4D4D4D | `border/brand` #E00038 | `border/default` #E6E6E6 / (oscuro sin dibujar) | `border/default` #E6E6E6 |
| Punto | — | `border/brand` #E00038 | — | `content/disabled` #CCCCCC |
| Etiqueta | `content/primary` #111111 / #FFFFFF | igual | `content/disabled` #CCCCCC | `content/disabled` |

El rojo de marca es igual en claro y oscuro. Disabled solo está dibujado en claro.

### Comportamiento y accesibilidad
- Toda la fila selecciona (`Modifier.selectable(role = Role.RadioButton)`), y el grupo con
  `Modifier.selectableGroup()`: «Agrupar las opciones y anunciar la seleccionada.» · «Focus = On muestra el anillo de
  foco.»

### Android frente a iOS
Android: «Radio de Material con zona táctil de 48 px de alto.» iOS: «No es un control nativo: usar con moderación.»
El `RadioButton` de M3 coincide en medidas (20/2/10) y colores configurables, pero usa un único color para aro y
punto, y en Disabled seleccionado el Figma usa dos (#E6E6E6 aro, #CCCCCC punto): para 1:1, dibujarlo propio o aceptar
un único color `content/disabled`.

### API Compose propuesta
```kotlin
@Composable
fun HbRadioButton(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
)
// Uso: Column(Modifier.selectableGroup()) { opciones.forEach { HbRadioButton(...) } }
```

---

## Switch (2.03)

- **Referencia**: Ficha · Switch (r0c0–r1c0 descripción y anatomía; r1c0 variantes; r2c0–r2c1 temas y notas); hoja
  Switch r0c0: Android Off (24,24) / On (24,80); iOS Off (100,24) / On (100,80); Android Focus On (231,24/80); iOS
  Focus On (307,24/80).
- **Descripción (literal)**: «Interruptor de sistema con el acento de HitBosss. Android = Material 3 (52×32), iOS =
  UISwitch (51×31). Zona táctil de 48 / 44 en código.»
- **Cuándo usarlo**: «Activar o desactivar un ajuste al instante (Ajustes, privacidad).»
- **Cuándo no**: «Elegir entre varias opciones: usa Segmented Control u Option Row.» · «Acciones que requieren
  confirmar: usa Button.»

### Anatomía (literal)
1. **Pista** — «On = background/brand/default. Off = muted con borde (Android) o content/interface/tertiary (iOS).»
2. **Pulgar** — «Círculo que se desplaza de un extremo a otro.»

### Variantes
Ejes: `Plataforma` (2) · `Estado` (2) Off/On · `Focus` (2). «Sin propiedades adicionales.» No hay Disabled ni etiqueta
dibujados (el switch va dentro de una fila de lista; ver `ds-content.md`).

### Medidas (Android = M3)
Pista 52×32 radio 16. Off: borde 2 dp por dentro, pulgar 16 (centro a 16 dp del borde izquierdo). On: sin borde,
pulgar 24 a 4 dp del borde derecho. Anillo de foco 2 dp por fuera siguiendo la cápsula. Zona táctil 48.

### Colores

| Parte | Off | On |
|---|---|---|
| Pista | `bg/muted` #E6E6E6 / #4D4D4D | `bg/brand` #E00038 |
| Borde pista | 2 dp `border/strong` #CCCCCC / #4D4D4D | — |
| Pulgar | `content/secondary` #4D4D4D / #CCCCCC | `content/on-brand` #FFFFFF |

(iOS, solo referencia: Off pista #6B6B6B / #949494 con pulgar blanco 27; On pista #E00038.)

### Comportamiento y accesibilidad
- Se aplica al instante (sin confirmar). Movimiento del pulgar: el nativo de M3.
- «Anunciar activado o desactivado, no solo cambiar de color.» → en filas, `Modifier.toggleable(role =
  Role.Switch)` en la fila y el `Switch` con `onCheckedChange = null`.

### API Compose propuesta
```kotlin
@Composable
fun HbSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,    // null cuando conmuta la fila entera
    modifier: Modifier = Modifier,
    enabled: Boolean = true,                  // sin diseño en Figma (Preguntas 7)
    interactionSource: MutableInteractionSource? = null,
)
// Implementación: M3 Switch + HbSwitchDefaults.colors() (checkedTrack=bg/brand, checkedThumb=#FFFFFF,
// uncheckedTrack=bg/muted, uncheckedBorder=border/strong, uncheckedThumb=content/secondary) + hbFocusRing.
```

---

## Stepper (2.04)

- **Referencia**: Ficha · Stepper (r0c0 descripción y anatomía; r1c0 variantes y temas; r2c0 notas); hoja Stepper
  r0c0 (176×40).
- **Descripción (literal)**: «Selector numérico (peso de discos y barra) con botones Outline M de 40 px.»
- **Cuándo usarlo**: «Ajustar el peso de los discos y de la barra.» **Cuándo no**: «Introducir texto libre: usa Text
  Field.»

### Anatomía (literal)
1. **Restar** — «Botón Outline M de 40 px.»
2. **Valor** — «Cifra y unidad (Value, Unit).»
3. **Sumar** — «Botón Outline M de 40 px.»

### Variantes
«Propiedades: Value, Unit.» Una sola variante. Sin estados de mínimo/máximo ni deshabilitado.

### Medidas
- Total 176×40: botón 40 · zona de valor 96 · botón 40. Valor y unidad centrados en la zona de 96 (fijarla evita que
  los botones salten al cambiar de cifra).
- Botones: círculo 40, borde 1 dp por dentro, iconos `remove` y `add` de 14 (trazo 1,5) en caja de 24. Son el Button
  Outline M icon-only de `ds-actions.md`.
- Cifra Figure/M (Saira Condensed Bold 20/24); unidad Label/M/Medium (deducido) 13/16 MAYÚS, misma línea base, ≈5 dp
  después de la cifra (un espacio). Ejemplo: «160 kg» (se pinta «160 KG»).

### Colores
Borde botón `border/strong` #CCCCCC / #4D4D4D · iconos `content/primary` #111111 / #FFFFFF · cifra
`content/primary` · unidad `content/tertiary` #6B6B6B / #949494. Fondo transparente.

### Comportamiento
- Cada toque suma/resta un paso. Paso, mínimo, máximo, pulsación larga y qué pasa en el límite: no los define el
  Figma (Preguntas 8).
- Formato: separador decimal del idioma («162,5» en es), sin «,0» final; unidad según el sistema del usuario (kg/lb).
- «Igual en Android e iOS.»

### Accesibilidad (literal)
«Los botones necesitan etiqueta («Restar», «Sumar»).» Propuesta añadida: exponer el valor como ajustable
(`progressBarRangeInfo` + `setProgress`) para que TalkBack lo cambie con gestos.

### API Compose propuesta
```kotlin
@Composable
fun HbStepper(
    value: Double,
    onValueChange: (Double) -> Unit,
    unit: String,                              // «kg» / «lb»; MAYÚS por estilo
    step: Double,
    range: ClosedFloatingPointRange<Double>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
)
```

---

## Option Row (2.05)

- **Referencia**: Ficha · Option Row (r0c0–r1c0 descripción y anatomía; r1c0 variantes; r2c0 temas y notas); hoja
  Option Row r0c0: Default (33,33), Selected (33,101), Default Focus On (33,169), Selected Focus On (33,237).
- **Descripción (literal)**: «Opción seleccionable dentro de un sheet (filtros, ejercicios). Selected = opción activa
  (negro, claro en Dark) con check.»
- **Cuándo usarlo**: «Opciones de un sheet: filtros y ejercicios.»
- **Cuándo no**: «Marcar varias opciones a la vez: usa Checkbox.» · «Ajustes que se aplican al instante: usa Switch.»
- Uso en pantallas: hoja «Elige el ejercicio» de Subir Hit (Ranking/Flujo 09: «SENTADILLA / POWERHIT»…).

### Anatomía (literal)
1. **Texto** — «Etiqueta y nota opcional (Show note).»
2. **Check** — «Aparece cuando la opción está activa (Selected).»

### Variantes
Ejes: `State` (2) Default/Selected · `Focus` (2). Propiedades: `Label`, `Note`, `Show note`. Ejemplo: «Opción» /
«Detalle». Sin nota: no dibujado.

### Medidas
- Alto **56** (hoja de variantes y pantalla de Flujo 09); en la tabla Light/Dark de la ficha mide 64 (Preguntas 9).
  Ancho del contenedor (358). Radio 12 (`radius/sm`). Entre filas en la hoja de Flujo 09: 8 (`space/xs`; filas a
  64 de paso).
- Padding izquierdo 16. Etiqueta Label/L/Bold (deducido) 15/20 MAYÚS; 4 dp; nota Label/S/Medium (deducido) 11/16
  MAYÚS. Bloque centrado en vertical.
- Check `check` (glifo 14×10) a la derecha, padding derecho 16, centrado en vertical.
- Anillo de foco 2 dp por fuera, radio 14 por fuera.

### Colores

| Parte | Default | Selected |
|---|---|---|
| Fondo | `bg/subtle` #F4F4F4 / #2B2B2B | `bg/inverse` #111111 / #F4F4F4 |
| Etiqueta | `content/primary` #111111 / #FFFFFF | `content/inverse` #FFFFFF / #111111 |
| Nota | `content/secondary` #4D4D4D / #CCCCCC | `content/inverse-secondary` #CCCCCC / #4D4D4D |
| Check | — | `content/inverse` |

### Comportamiento y accesibilidad
Selección única dentro del sheet (`selectable(role = Role.RadioButton)` + `selectableGroup()` en la lista). Si al
elegir se cierra la hoja lo decide cada pantalla. «Anunciar la opción como seleccionada, no solo con el check.»
«Igual en Android e iOS.»

### API Compose propuesta
```kotlin
@Composable
fun HbOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,                      // Show note
    interactionSource: MutableInteractionSource? = null,
)
```

---

## Exercise Selector (3.08)

- **Referencia**: Ficha · Exercise Selector (r0c0–r1c0 descripción y anatomía; r1c0 variantes; r2c0–r3c1 plataformas,
  temas y notas); hoja Exercise Selector r0c0: Android Default (24,24) y Default Focus On (406,24); Android Pressed
  (24,104) y Pressed Focus On (406,104); iOS en y 184 y 264. En pantalla: Subir Hit (Ranking/Flujo 09).
- **Descripción (literal)**: «Selector del ejercicio de la pantalla (por ejemplo, en Subir Hit): nombre en Display con
  una flecha que abre la hoja «Elige el ejercicio». Si el nombre no cabe, salta a dos líneas.»
- **Cuándo usarlo**: «Elegir el ejercicio de la pantalla en Subir Hit.»
- **Cuándo no**: «Filtros de una lista: usa Chip.» · «Cortar el nombre con puntos suspensivos: salta a dos líneas.»

### Anatomía (literal)
1. **Nombre** — «Ejercicio en Display (propiedad Exercise).»
2. **Flecha** — «Abre la hoja «Elige el ejercicio»; Material Symbols o SF Symbols según la plataforma.»

### Variantes
Ejes: `Plataforma` (2) · `State` (2) Default/Pressed · `Focus` (2). Propiedad: `Exercise` (ejemplo «PRESS BANCA»).

### Medidas (componente del DS)
- Marco 358×56, radio 16 (`radius/md`), padding izquierdo 16. Nombre Display/M (Saira Condensed ExtraBold 28/32
  MAYÚS), centrado en vertical, máximo 2 líneas (con 2 líneas el alto crece).
- Flecha `keyboard_arrow_down` 24×24 (glifo 12×7) **pegada al borde derecho**, padding derecho 16.
- En la pantalla de Subir Hit, en cambio, el nombre empieza en el margen de la pantalla sin padding y la flecha va
  justo detrás del nombre (≈10 dp) (Preguntas 10).
- Anillo de foco 2 dp por fuera, radio 18 por fuera.

### Colores
Nombre y flecha `content/primary` #111111 / #FFFFFF. Fondo: Default transparente; Pressed `bg/pressed` (#111111 al
8 % / #FFFFFF al 8 %). Android e iOS iguales salvo el glifo.

### Comportamiento y accesibilidad
- Tocar abre la hoja «Elige el ejercicio» (lista de Option Row). Pressed = fondo `bg/pressed` mientras se pulsa
  (en Android como `Indication` con ese color en vez del ripple por defecto, para ser 1:1).
- «Anunciar el ejercicio actual y que abre una hoja.» · «Focus = On muestra el anillo de foco.» → `Role.Button`,
  `contentDescription` con el ejercicio y `onClickLabel` que diga que abre la elección de ejercicio.

### API Compose propuesta
```kotlin
@Composable
fun HbExerciseSelector(
    exerciseName: String,                      // nombre localizado; MAYÚS por estilo
    onClick: () -> Unit,                       // abre la hoja «Elige el ejercicio»
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,                 // false = versión «abrazada» de Subir Hit (Preguntas 10)
    interactionSource: MutableInteractionSource? = null,
)
```

---

## Notificación de subida · Android (10.02)

> **Al día (F15.10)**: en la LIBRARY del 2026-11-28 la ficha pasa de Formato 3 × Estado 5 a **4 × 8** («Ejes de
> variante: Formato (4) · Estado (8). El chip solo existe con la subida en curso.»): formato nuevo **Alternativa a Live
> Activity** y estados nuevos **Preparando** («Preparando tu vídeo»), **Varios Hits** («Subiendo 2 Hits» · «1 de 2 ·
> 40 %», acción «Ver») y **Detenida** («Subida detenida» · «Abre HitBosss para continuar», acción «Abrir»). Sonido
> solo en Hit publicado y Error. Hecho en **F15.8**; la tabla completa de 8 estados, cuándo sale cada uno y los
> canales están en `upload.md` UPL-NOT, que manda. Lo de abajo es la ficha de 5 estados (2026-11-17); el chip de Live
> Update sigue pendiente (D6, F15.12).

- **Referencia**: Ficha · Notificación de subida (r0c0 descripción y anatomía; r1c0–r2c1 variantes; r2c0–r3c1
  temas y notas); hoja Notificación de subida · Android r0c0: filas Subiendo (y 24), Sin conexión (y 208), Hit
  publicado (y 392), Cancelada (y 558), Error (y 724); columnas Contraída (x 24), Expandida (x 424), Chip (x 824).
  También Animaciones/Documentación · Live Activity y notificación de subida (r1c0–r2c0) y Ranking/Flujo 09.
- **Descripción (literal)**: «Notificación de progreso de Android para la subida del Hit en segundo plano. La dibuja
  el sistema con Roboto y sus formas; de HitBosss solo van el icono y el color de acento.»
- **Cuándo usarla**: «Seguir la subida del Hit en segundo plano en Android.» **Cuándo no**: «En iOS: allí es la Live
  Activity.»
- Flujo 09: el Hit «se sube en segundo plano (Live Activity en iOS, notificación en Android) mientras sigues usando la
  app, y al terminar aparece «Hit publicado».» Nota «Qué ocurre» (Flujo 09, pantalla en x≈6661): «Si sales de la app,
  la notificación sigue en la pantalla de bloqueo.»

### Anatomía (literal)
1. **Marca** — «Icono de app (Notificación).» (círculo rojo con el logo blanco)
2. **Contenido** — «Texto y progreso del estado.»

### Formatos
- **Contraída**: cabecera + título + texto + barra (si hay progreso). Sin acciones.
- **Expandida**: lo mismo + la acción.
- **Chip barra de estado**: «En Android 16 es una Live Update: además aparece el chip en la barra de estado.» Solo
  dibujado en Subiendo y Sin conexión.
- **Alternativa a Live Activity** (nuevo, 2026-11-28): barra dentro de la app para sistemas sin actividad en directo;
  solo Subiendo y Hit publicado (`upload.md` UPL-NOT).

### Contenido por estado (textos literales del Figma)

| Estado | Icono | Título | Texto | Progreso | Acción (expandida) | Chip | Fija |
|---|---|---|---|---|---|---|---|
| Subiendo | logo de app en círculo `bg/brand` | «Sentadilla · 180 kg» | «Subiendo tu Hit · 65 %» | determinado, relleno `bg/brand` #E00038 | «Cancelar» | rojo #E00038, logo + «65 %» | sí |
| Sin conexión | logo de app | «Sentadilla · 180 kg» | «Esperando conexión · 65 %» | congelado en el último %, relleno gris #6B6B6B | «Cancelar» | negro #111111, logo en círculo rojo + «65 %» | sí |
| Hit publicado | logo de app | «Hit publicado · Puesto #9» | «Sentadilla · 180 kg» | ninguno | «Ver Hit» | — | no |
| Cancelada | logo de app | «Subida cancelada» | «Tu Hit está en Hits pendientes» | ninguno | «Ver» | — | no |
| Error | `error` (círculo con «!») en `content/error` #AD2800, sin círculo de marca | «No se pudo subir tu Hit» | «Lo tienes en Hits pendientes» | ninguno | «Ver» | — | no |

Plantillas de string: título en curso `{ejercicio} · {peso} {unidad}`; texto `Subiendo tu Hit · {pct}` /
`Esperando conexión · {pct}`; publicado `Hit publicado · Puesto #{n}`. Cabecera del sistema «HitBosss · ahora» (nombre
de la app + hora; la pone el sistema). `{pct}` con espacio antes de «%» en español («65 %»): usar
`NumberFormat.getPercentInstance(locale)`. Peso con decimal del idioma («162,5 kg»). Los textos en inglés no están en
el Figma.

### Medidas y colores (los dibuja el sistema; referencia)
Tarjeta 360 de ancho, radio 24, padding 16; icono 24; texto a 52 del borde. Altos: Contraída con progreso 110,
Expandida con progreso 152; sin progreso 92 y 134. Cabecera 12 sp, título 14 sp negrita, texto 14 sp, acción 14 sp en
el acento; barra 292×6 radio 3, pista #E6E6E6 (oscuro #2B2B2B). Claro: tarjeta #FFFFFF, título #111111, texto y
cabecera #4D4D4D, acción #E00038. Oscuro: tarjeta #1C1C1C, título #FFFFFF, texto #CCCCCC, acción #FF7D7F. Chip 62×24
cápsula, texto «65 %» blanco 12 sp negrita.

### Implementación Android
- **Plantillas estándar del sistema, sin `RemoteViews`**: título, texto, progreso, una acción, icono pequeño y color
  (`setColor(#E00038)` = `bg/brand`). En Android 12+ el sistema pinta el icono pequeño dentro de un círculo del color
  de acento, como en el Figma. Icono pequeño: el logo de HitBosss monocromo (vector blanco con alfa); en Error, el
  icono `error` y `setColor(content/error #AD2800)` (el sistema lo pinta en su círculo; no queda idéntico al aro sin
  relleno del Figma).
- **Android 16 (API 36, `targetSdk` actual)**, Live Update con chip: la notificación debe ser fija (`ongoing`), tener
  título, no usar vistas personalizadas ni estar coloreada, usar `ProgressStyle` (o ninguno/BigText), pedir la
  promoción (`setRequestPromotedOngoing(true)`) y declarar el permiso `POST_PROMOTED_NOTIFICATIONS`; el texto del chip
  va en `setShortCriticalText("65 %")`. Con `ProgressStyle` el color de la barra se fija por segmento: rojo en
  Subiendo, gris en Sin conexión. El usuario puede desactivar la promoción; entonces queda como notificación normal.
  (Requisitos de la plataforma: confirmarlos con la documentación oficial al implementar.)
- **Antes de Android 16**: `setProgress(100, pct, false)`; la barra toma el color de acento, así que en Sin conexión
  no puede ser gris sin teñir también el icono (Preguntas 12).
- **Canal**: el Figma no lo especifica (2026-11-17; el del 2026-11-28 pide «Sonar solo en Hit publicado y Error»: desde
  F15.8 Publicado va al canal de alertas y Cancelada al silencioso, `upload.md` UPL-NOT). El canal de progreso se mantiene como estaba: importancia `DEFAULT` sin sonido ni vibración,
  `setOnlyAlertOnce(true)`, visibilidad `PUBLIC` en bloqueo (requisito «sigue en la pantalla de bloqueo»; con `LOW`
  algunos fabricantes la ocultan, motivo ya documentado en `HitUploadService`). En curso: categoría `PROGRESS`,
  servicio en primer plano `dataSync`. Terminales: no fijas, se cierran al tocarlas (`autoCancel`).
- **Una sola notificación que cambia de estado** (el Figma la trata como un componente con 5 estados): mismo id; al
  terminar, `stopForeground(STOP_FOREGROUND_DETACH)` y actualizar al estado final, en vez de quitarla y publicar otra.
- **Acciones**: «Cancelar» cancela la subida y pasa a Cancelada. «Ver Hit» abre el Hit publicado (ver Hit). «Ver»
  abre Hits pendientes. El toque en el cuerpo no está definido (Preguntas 13).
- **Accesibilidad (literal)**: «El estado también va en texto, no solo en el progreso.» → el porcentaje y «Esperando
  conexión» van siempre en el texto.

API propuesta (Kotlin, no Compose):
```kotlin
sealed interface HitUploadNotice {
    val exercise: String                       // localizado: «Sentadilla»
    val weight: String                         // formateado: «180 kg»
    data class Uploading(override val exercise: String, override val weight: String, val progress: Int) : HitUploadNotice
    data class WaitingConnection(override val exercise: String, override val weight: String, val progress: Int) : HitUploadNotice
    data class Published(override val exercise: String, override val weight: String, val hitId: Long, val position: Int?) : HitUploadNotice
    data class Cancelled(override val exercise: String, override val weight: String) : HitUploadNotice
    data class Failed(override val exercise: String, override val weight: String) : HitUploadNotice
}

object HitUploadNotifications {
    const val NOTIFICATION_ID = 2001           // uno para todos los estados
    fun build(context: Context, notice: HitUploadNotice): Notification
}
```

### Comparación con la Live Activity de iOS (10.01)
«Live Activity de iOS para la subida del Hit en segundo plano. Estructura nativa (ActivityKit y Dynamic Island) con
colores, Barlow, Saira e iconos SF de HitBosss. Siempre oscura.»

| | Android (notificación) | iOS (Live Activity) |
|---|---|---|
| Quién la dibuja | el sistema (Roboto, formas del sistema), claro u oscuro según el tema | la app (SwiftUI), siempre oscura (#111111) |
| Formatos | Contraída, Expandida, Chip de barra de estado (Android 16) | Compacto, Mínimo (Dynamic Island), Expandido, Bloqueo |
| Equivalencias | Chip ≈ Compacto/Mínimo; Contraída/Expandida ≈ Expandido/Bloqueo | — |
| Cabecera | «HitBosss · ahora» | icono de app (cuadrado redondeado rojo) + «SENTADILLA» (Saira) y «180 KG» a la derecha |
| Estado en curso | título «Sentadilla · 180 kg», texto «Subiendo tu Hit · 65 %» | línea de estado «Subiendo tu Hit · 65 %» con icono `upload` |
| Sin conexión | texto «Esperando conexión · 65 %», barra gris #6B6B6B | icono `wifi.slash` ámbar #FDDDB6, barra #949494 |
| Hit publicado | título «Hit publicado · Puesto #9», texto «Sentadilla · 180 kg», sin barra | check verde #6EC088, barra completa verde, botón relleno rojo «VER HIT»; compacto «#9 ✓» |
| Cancelada | «Subida cancelada» / «Tu Hit está en Hits pendientes», «Ver» | igual + icono `xmark`, botón «VER» |
| Error | icono `error` naranja, «No se pudo subir tu Hit» / «Lo tienes en Hits pendientes», «Ver» | igual, icono «!» naranja #FF8063, botón «VER» |
| Botones | texto en el acento (expandida) | cápsulas «CANCELAR»/«VER» (#1C1C1C con borde #2B2B2B) |

---

## Huecos frente al API

- **«Puesto #9»**: sale de `HitDetail.position` (respuesta de `POST /api/v2/hits/{hitId}/complete` o del GET). El
  contrato dice que `position` es `null` si el Hit no es el que cuenta en el ranking; el Figma no dibuja ese caso
  (Preguntas 11).
- **«Sentadilla · 180 kg»**: ejercicio localizado desde `exercise` (catálogo local) y peso de `total` (`{ value,
  unit }`), formateado con el idioma.
- **Stepper**: sin paso, mínimo ni máximo en el Figma ni en el contrato (`load` solo exige pesos ≥ 0 y total > 0).

## Preguntas y contradicciones del Figma

1. **`content/tertiary` en claro**: Foundations/02 · Colour dice «→ grey/500» (#737373), pero su muestra y todos los
   componentes pintan #6B6B6B. Se usa #6B6B6B. (Colour r3c0; Text Field r0c0.)
2. **Text Field iOS**: la nota dice «Campo relleno, sin borde (fondo background/interface/subtle)» y la tabla iOS lo
   pinta relleno y con borde 1 dp #CCCCCC; las pantallas en iPhone usan la versión con borde y fondo blanco. No afecta
   a Android. (Ficha · Text Field r2c0–r3c1.) También usa nombres de token antiguos (`background/interface/subtle`,
   `background/brand/default`, `content/interface/tertiary` en Ficha · Switch r0c0).
3. **Icono final del Text Field en Disabled** sigue en `content/primary` (negro/blanco) mientras el resto pasa a
   `content/disabled`. ¿Error del Figma? Propuesta: `content/disabled`. (Text Field r0c0, y 413.)
4. **Foco del Search Field azul y del Text Field negro**: el Search Field usa `border/focus` (#0E47C6) para el estado
   de escribir, que en el Text Field es `border/inverse`. ¿Intencionado? (Ficha · Search Field r1c0 frente a Ficha ·
   Text Field r1c0.)
5. **Anillo de foco del Checkbox** rectangular sin radio y pegado a casilla + etiqueta; en Radio, Option Row, Switch y
   Exercise Selector sigue la forma con radio. (Ficha · Checkbox r1c0.)
6. **Zona táctil del Checkbox**: no se indica. Radio dice 48 de alto; las casillas de Crear cuenta van a 32 de paso
   (Login/Flujo 05 r0c1). ¿48 con más separación, o 32?
7. **Estados no dibujados**: Checkbox y Switch sin Disabled; Radio Disabled solo en claro; Checkbox sin error (¿cómo
   se marca «hay que aceptar la Política» en Crear cuenta?); Search Field sin Focused con texto.
   **App (F15.41)**: Checkbox Disabled como el Radio Disabled (casilla `bg/surface`, borde `border/default`, check y
   etiqueta `content/disabled`); Switch Disabled, el de M3 con los colores del tema.
8. **Stepper**: sin paso, mínimo, máximo, comportamiento en el límite ni pulsación larga. Y ninguna pantalla leída lo
   usa: Subir Hit (Ranking/Flujo 09) escribe discos y barra «con el teclado», y Configurar perfil (Login/Flujo 06) usa
   ruedas. ¿Dónde se usa?
9. **Alto del Option Row**: 56 en la hoja de variantes y en la hoja «Elige el ejercicio» de Flujo 09; 64 en la tabla
   Light/Dark de la ficha (Ficha · Option Row r2c0, y 1827). Se toma 56.
10. **Exercise Selector**: en el DS ocupa todo el ancho con la flecha al borde derecho y padding 16; en Subir Hit
    (Ranking/Flujo 09 r0c1) el nombre va sin padding y la flecha justo detrás. ¿Cuál vale? Tampoco se dibuja el caso
    de dos líneas ni qué pasa si no cabe en dos.
11. **Hit publicado sin puesto**: ¿qué título si `position` es `null`? (Propuesta: «Hit publicado».)
12. **Barra gris en Sin conexión antes de Android 16**: con la API clásica la barra toma el color de acento; para
    hacerla gris habría que teñir de gris también el icono y la acción. ¿Barra roja o todo gris en Android ≤ 15?
13. **Toque en el cuerpo de la notificación**: no definido. Propuesta: en curso → abrir la app; Publicado → como «Ver
    Hit»; Cancelada/Error → como «Ver».
14. **Unidad en la notificación**: la ficha escribe «Sentadilla · 180 kg» y Animaciones/Documentación · Live Activity
    y notificación de subida (r1c0) «Sentadilla · 180 KG». Se toma la ficha (minúscula).
15. **Chip de Sin conexión negro** con el logo en círculo rojo: el color del chip lo decide el sistema en Android 16;
    puede que no sea configurable. Verificar en dispositivo.
16. **Contraseña**: ningún campo dibuja el icono de ojo (`visibility` está en el catálogo); en Login/Flujo 05 r0c2 la
    contraseña con error se ve en claro («Contraseña12»). ¿Hay botón mostrar/ocultar?
17. Menor: la numeración del índice mezcla 2.0x y 3.0x (Radio 3.06, Search Field 3.07, Exercise Selector 3.08) y la
    portada de Notifications dice «GRUPO 11» con fichas 10.01/10.02.

## Código Android actual

| Hoy | Qué hace | 4.0 |
|---|---|---|
| `presentation/designsystem/components/HitTextField.kt` (`HitTextField`) | Campo gris (`Gray200`), radio 4, ojo para contraseña; usado en SignIn, SignUp y RecoverPassword | Se borra; lo sustituye `HbTextField` |
| `FormBits.kt` · `FieldLabel`, `FormField`, `Counter` | Etiqueta, campo gris radio 8 y contador «n/max» de los formularios de grupo, evento y perfil | `FieldLabel`/`FormField` → `HbTextField` (etiqueta y campo). `Counter` no existe en el Figma: se quita salvo que una spec de pantalla lo pida |
| `FormBits.kt` · `DateRow`, `EventDatePicker`, `formatEpochDate`, `formatMillisDate` | Fecha de eventos con `DatePickerDialog` de M3 | Fuera de este DS (no hay selector de fecha en Form Controls). Los formateadores pasan a utilidades |
| `WheelPicker.kt` | Rueda tipo iOS (altura, peso, fecha) en `CompleteProfileScreen` | No hay rueda en Form Controls, pero Configurar perfil (Login/Flujo 06) sigue usando ruedas («181 / 182 / 183 CM»): se conserva y adapta según `login.md`; el Stepper no la sustituye |
| `BasicTextField` sueltos en 12 pantallas (Ranking, Community, GroupRanking, EventRanking, CommunityMembers, EditProfile, CompleteProfile, Metrics, StrengthMetrics, Calculator, HitUploadSheet, HitActionsUi) | Búsquedas, comentario, pesos | Búsquedas → `HbSearchField`; comentario y formularios → `HbTextField`; pesos → lo que diga `upload.md` |
| `RankingFilterSheets.kt` · `CheckboxRow` privado | Casillas de filtros | `HbCheckbox` u `HbOptionRow` según `ranking.md` |
| `core/upload/UploadNotification.kt` + `res/layout/notification_upload.xml` + `res/drawable/np_*` (`np_ic_check`, `np_ic_close`, `np_ic_upload`, `np_ic_warning`, `np_ic_wifi`, `np_progress_green`, `np_progress_pink`) | Notificación `RemoteViews` con `DecoratedCustomViewStyle`, barra rosa/verde, estilo de la Live Activity | Se borran. Las vistas personalizadas impiden la Live Update de Android 16 y el Figma pide la plantilla del sistema |
| `HitUploadService.buildNotification` | Icono `stat_sys_upload`, título «Subiendo HIT…», «%» sin espacio, acción «Cancelar» | Icono del logo, textos y formato de la tabla de estados, `ProgressStyle` en API 36, promoción y chip |
| `HitUploadManager.notifySuccess/notifyCanceled/notifyError` (`RESULT_NOTIFICATION_ID` 2002, `BRAND_COLOR` #D41568, `SUCCESS_COLOR` #569628) | Notificaciones finales aparte, barra verde en éxito, «Ir a 'HITS guardados'» | Un solo id que cambia de estado; acento #E00038 (`bg/brand`); sin barra en Publicado; acciones «Ver Hit» / «Ver» |
| `HitUploadService.createChannel` (`hit_upload_v3`, `IMPORTANCE_DEFAULT` silencioso, `PUBLIC`) | Canal | Se mantiene (no lo contradice el Figma). Añadir `POST_PROMOTED_NOTIFICATIONS` al manifiesto |
| Strings `upload_notif_*` | «Subiendo HIT…», «¡HIT subido con éxito!», «Cancelaste la subida», «Tu HIT no se ha eliminado…», «Ir a 'HITS guardados'», «Esperando la conexión…» | Se sustituyen por los literales de la tabla de estados («Hit», «Hits pendientes»); el inglés hay que tomarlo del iOS 4.0 |
