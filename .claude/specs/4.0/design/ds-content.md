# Diseño 4.0 — Design System · Contenido (Cards y Lists)

> Fuente: `Scope-ref/Design System/Cards` (19 PDFs) y `Scope-ref/Design System/Lists` (19 PDFs).
> Leído: Portada · Cards, Hero, Ficha · Hero, Stat, Ficha · Stat, Ficha de estadísticas, Ficha · Ficha de estadísticas,
> Visor · Foto de perfil, Ficha · Visor · Foto de perfil, Group Card, Ficha · Group Card, Event Card, Ficha · Event Card,
> Etiqueta · componente principal (×6); Portada · Lists, Avatar, Ficha · Avatar, List Item, Ficha · List Item, Person Row,
> Ficha · Person Row, Comment Row, Ficha · Comment Row, Section Header, Ficha · Section Header, Divider, Ficha · Divider,
> Etiqueta · componente principal (×6). Contraste con pantallas: Ranking/Flujo 02, 08 y Exploración · Tu posición fija;
> Perfil/Flujo 01, 03 y 08; Ajustes/Flujo 04; Design System/ranking (Ranking Card, Tu posición); Foundations (Colour,
> Typography, Space & Radius, Elevation). Última revisión: 2026-11-17.
> **Revisado contra la LIBRARY del 2026-11-28 (F15.10)**: sin cambios de texto en estas fichas salvo que la Ficha de
> estadísticas vuelve a pintar STREETHIT (sigue fuera, B3) y Stat pierde dos rótulos repetidos. Imágenes nuevas de la
> página Imágenes (F15.1): una foto por ejercicio en el Hero (`ranking.md` RNK-HERO) y la textura de la cabecera de
> Perfil y de la Ficha. Pendiente: el borde degradado de la tarjeta «Ficha · carnet» (STATUS, F15.1).
>
> Las «Etiqueta · componente principal» son solo rótulos («COMPONENTE PRINCIPAL · GROUP CARD», etc.): no aportan nada.

## Cómo se ha medido (léelo antes de usar los números)

- Las medidas no son a ojo: salen de la geometría vectorial de los PDFs (rectángulos, trazados, tamaño de fuente de
  cada texto y color de relleno). 1 pt del Figma = 1 dp en Android.
- Posiciones `x, y` en pt **relativas a la esquina superior izquierda del componente**, salvo que se diga otra cosa.
  De los textos se da la **línea base** (`base y`) y el tamaño; el alto de la caja lo pone el estilo tipográfico.
- Los anillos y bordes «por fuera» que el Figma exporta como trazo recortado se han medido píxel a píxel sobre el render
  (zoom ×10), no por la caja del trazado (que sale 4 pt más grande y engaña).
- Los colores salen como hex; el nombre del token se deduce cruzando con `Foundations/02 · Colour` (tabla de abajo).
  Donde el hex no casa con ningún token se dice.
- «Sistema puro / Sistema personalizado / Marca pura» es la categoría que pone cada ficha (Portada: *Sistema puro* =
  nativo con el acento HitBosss; *Sistema personalizado* = estructura y comportamiento nativos con colores, tipografía e
  iconos HitBosss; *Marca pura* = idéntico en Android e iOS).

## Resumen

Doce componentes (6 de Cards, grupo 08; 6 de Lists, grupo 06). Todos «Android e iOS idénticos» y con Light · Dark.

| Ficha | Componente | Categoría | Variantes (ejes de la librería) | ¿Se usa en 4.0.0? | Compose |
|---|---|---|---|---|---|
| 5.05 | Avatar | Marca pura | Size ×4 (XL, L, M, S) · Ring sí/no · foto/iniciales | **Sí** (ranking, Tu posición, perfil, visor) | `HbAvatar` |
| 5.01 | List Item | Sistema personalizado | Type ×2 (Default, Destructive) · Focus ×2 | **Sí** (Ajustes) | `HbListItem` |
| 5.02 | Section Header | Sistema personalizado | Type ×3 (Subtle, Plain, Band) · Show meta | Dudoso: solo en una *Exploración* de Ranking (ver P10) | `HbSectionHeader` |
| 6.06 | Divider | Sistema personalizado | Orientation ×2 | **Sí** | `HbDivider` |
| 7.04 | Stat | Marca pura | Size ×3 (L, M, S) · Show label · Show delta | **Sí** (Ver Hit, etc.) | `HbStat` |
| 7.03 | Ficha de estadísticas | Marca pura | Unidad ×2 (KG, HP) | **Sí** (Perfil) | `HbStatsCard` |
| 7.05 | Hero | Marca pura | Foto sí/no | **Sí** (cabecera de Ranking) | `HbHero` |
| 7.06 | Visor · Foto de perfil | Marca pura | Origen ×2 (Ranking, Perfil) | **Sí** (Ranking flujo 08, Perfil flujo 08) | `HbProfilePhotoViewer` |
| 5.03 | Person Row | Sistema personalizado | Mostrar rol · acción ⋮/chevron | **No** (miembros/participantes de Comunidad) | `HbPersonRow` (no implementar en 4.0.0) |
| 5.04 | Comment Row | Marca pura | — | **No** (ninguna pantalla tiene comentarios) | `HbCommentRow` (no implementar en 4.0.0) |
| 7.01 | Group Card | Marca pura | — | **No** (Comunidad sale, API·P2) | `HbGroupCard` (no implementar) |
| 7.02 | Event Card | Marca pura | — | **No** (Comunidad sale, API·P2) | `HbEventCard` (no implementar) |

Se ha buscado en todos los `text.md` del Figma: Group Card, Event Card, Person Row y Comment Row **no aparecen en
ninguna pantalla** fuera del Design System. Se documentan para no perder el diseño, pero no hay que programarlos en
4.0.0 (decisión 00-decisions API·P2 para los de Comunidad; Comment Row no tiene pantalla).

## Tokens que usan estos componentes

Valores del swatch de `Foundations/02 · Colour` (lo que pinta el Figma), claro → oscuro. Los nombres son los del Figma;
el nombre Kotlin lo fija `foundations.md`.

| Token | Claro | Oscuro | Dónde aparece aquí |
|---|---|---|---|
| `bg/canvas` | `#FFFFFF` | `#111111` | fondo de Hero sin foto (modo Dark fijo), fondo del Visor |
| `bg/surface` | `#FFFFFF` | `#1C1C1C` | List Item, Ficha de estadísticas, Group/Event Card, hueco del anillo del Avatar |
| `bg/subtle` | `#F4F4F4` | `#2B2B2B` | Section Header Subtle/Band, Tag neutro |
| `bg/muted` | `#E6E6E6` | `#4D4D4D` | hueco de imagen sin cargar (Event Card) |
| `bg/inverse` | `#111111` | `#F4F4F4` | círculo del Avatar con iniciales, segmento CrossHit |
| `bg/brand` | `#E00038` | `#E00038` | segmento PowerHit, botón «Ver perfil», Tag de rol |
| `bg/brand-subtle` | `#FEF0EF` | `#55000F` | Tag «5 ejercicios» (Group Card) |
| `bg/success-subtle` | `#E8F8EC` | `#012811` | Tag «Activo» (Event Card) |
| `bg/pressed` | `#111111` 8 % | `#FFFFFF` 8 % | (propuesta para pulsado, no dibujado) |
| `content/primary` | `#111111` | `#FFFFFF` | títulos, cifras, etiquetas de fila |
| `content/secondary` | `#4D4D4D` | `#CCCCCC` | notas, valores, etiquetas pequeñas de la Ficha |
| `content/tertiary` | **`#6B6B6B`** | `#949494` | etiqueta y unidad de Stat, chevrons, meta de Section Header, tiempo y aplausos |
| `content/inverse` | `#FFFFFF` | `#111111` | iniciales del Avatar |
| `content/on-brand` | `#FFFFFF` | `#FFFFFF` | texto sobre `bg/brand` |
| `content/brand` | `#E00038` | `#FF7D7F` | texto del Tag brand-subtle |
| `content/error` | `#AD2800` | `#FF8063` | List Item Destructive |
| `content/success` | `#016533` | `#6EC088` | texto del Tag «Activo» |
| `content/inverse-secondary` | `#CCCCCC` | `#4D4D4D` | (lo usa el Visor por error en oscuro, ver P3) |
| `border/default` | `#E6E6E6` | `#2B2B2B` | borde de tarjetas, Divider, divisor de List Item |
| `border/strong` | `#CCCCCC` | `#4D4D4D` | segmento StreetHit (antes BodyHit) |
| `border/focus` | `#0E47C6` | `#7EA9FF` | anillo de foco del List Item |
| `border/gold` · `silver` · `bronze` | `#C9A227` · `#9AA3AE` · `#B5764A` | `#D6B558` · `#AFB7C1` · `#D59D77` | anillo del Avatar / Visor por puesto |
| `border/brand` | `#E00038` | `#E00038` | anillo del Avatar (resto de puestos y «Tú») |

- `content/tertiary` claro: el texto de Foundations dice «→ grey/500» (`#737373`) pero el swatch y **todos** los
  componentes pintan `#6B6B6B`. Se usa `#6B6B6B` (lo que se ve). Ver P1.
- Las fichas usan a veces nombres viejos de token: «border/interface/default» (Divider) = `border/default`;
  «content/feedback/error» (Stat) = `content/error`; «background/interface/muted» (Skeleton) = `bg/muted`.

Tipografía usada (de `Foundations/03 · Typography`): Saira Condensed para display, títulos y cifras; Barlow para el resto.

| Estilo | Fuente | Tamaño/interlínea · tracking | Mayúsculas |
|---|---|---|---|
| Display/L | Saira Condensed ExtraBold | 36/40 · −0,5 % | sí |
| Display/M | Saira Condensed ExtraBold | 28/32 · 0 % | sí |
| Title/L | Saira Condensed Bold | 24/28 · 0 % | sí |
| Title/S | Saira Condensed Bold | 16/20 · 0,5 % | sí |
| Figure/XL · L · M · S | Saira Condensed Bold | 40/40 · 28/32 · 20/24 · 16/20 · 0 % | no (cifras) |
| Body/M Regular · SemiBold | Barlow | 15/20 · 0 % | no |
| Body/S Regular | Barlow | 13/16 · 0 % | no |
| Label/L Medium · SemiBold · Bold | Barlow | 15/20 · 4 % | sí |
| Label/M Medium · SemiBold · Bold | Barlow | 13/16 · 4 % | sí |
| Label/S Medium · SemiBold · Bold | Barlow | 11/16 · 6 % | sí |

Radios medidos: 4 = `radius/2xs` (tags), 8 = `radius/xs` (Section Header Subtle), 12 = `radius/sm` (Ficha de
estadísticas, botón L, foto del Event Card), 16 = `radius/md` (Group/Event Card), círculo = `radius/full`.
Espacios: múltiplos de 4 de `space/*` (2xs 4, xs 8, sm 12, md 16, xl 24).

---

## Avatar (5.05)

**Para qué**: identificar a una persona en listas, tarjetas y comentarios, con foto o, si no hay foto, con sus iniciales.
Anillo (Ring) opcional para destacarla (puesto en el ranking, «Tú»).
**Cuándo no**: tamaños distintos de XL, L, M y S; **no** sustituirlo por un icono genérico si hay iniciales (lo dice la
ficha: el placeholder con la «S» de la 3.x desaparece).

**Anatomía** (ficha): 1 Iniciales («Dos letras (Initials) cuando no hay foto»), 2 Separación («Hueco entre el avatar y
el anillo»), 3 Anillo («Opcional (Ring)»).

**Variantes**: Size (XL, L, M, S) × Ring (sí/no) × contenido (foto / iniciales). Propiedades de librería: Initials, Ring.

| Size | Diámetro | Iniciales (tamaño) | Total con anillo (medido en M; resto, misma regla +8) |
|---|---|---|---|
| XL | 96 | 28 | 104 |
| L | 56 | 20 | 64 |
| M | 40 | 16 | 48 |
| S | 32 | 14 | 40 |

- **Círculo con iniciales**: fondo `bg/inverse` (`#111111` claro / `#F4F4F4` oscuro), iniciales `content/inverse`
  (`#FFFFFF` / `#111111`), centradas. Fuente: Saira Condensed, peso ExtraBold a la vista, mayúsculas. XL coincide con
  Display/M (28/32); L con el tamaño de Title/M (20) y M con Title/S (16) pero más gruesos que Bold; **S = 14 no existe
  en la escala** (ver P2). Propuesta: Saira Condensed ExtraBold a 28/20/16/14, interlínea = tamaño, sin tracking.
- **Foto**: recorte circular, `ContentScale.Crop` centrado (así lo pinta la Ranking Card y el Visor).
- **Anillo** (no está dibujado en la hoja del Avatar; medido en `ranking/Tu posición` y `ranking/Ranking Card`, avatar M):
  foto Ø40 · separación **2** · anillo **2** → Ø48. Es decir, el anillo va **por fuera** del diámetro del avatar
  (+4 por lado). La separación es del color de la superficie que hay detrás: `bg/surface` (`#FFFFFF` claro, `#1C1C1C`
  oscuro; en las filas de metal del ranking también es `#FFFFFF`, no el color de la fila).
- **Color del anillo** (lo decide quien lo usa; regla de `Ranking/Flujo 08`, nota Desarrollo): «puesto 1 = dorado,
  puesto 2 = plateado, puesto 3 = bronce, resto de puestos = rojo de marca (tokens de metal oro, plata y bronce;
  rojo = marca)» → `border/gold`, `border/silver`, `border/bronze`, `border/brand`. «Tu posición» usa `border/brand`.
  La hoja `ranking/Ranking Card` pinta en cambio el resto de puestos con `#CCCCCC` (`border/strong`): ver P5.

**Iniciales** (regla de `Perfil/Flujo 03`, nota Desarrollo, literal): «Iniciales = primera letra de cada parte del
username (separadas por «_»); si solo hay una, sus dos primeras letras.» Ejemplos del Figma: `IKER_SOLA` → «IK»,
`nico-ferrer1990` → «NF»? (ojo: ahí el separador es «-», no «_»; ver P2), «MV», «FF» (grupo «Forja Fit»,
separado por espacio). Propuesta: partir por `_`, `-`, `.` y espacio; tomar la primera letra de las dos primeras
partes; si hay una sola, sus dos primeras letras; siempre en mayúsculas. Nombre vacío: círculo sin texto (a confirmar).

**Estados de la imagen** (el Figma **no** los dibuja; propuesta a confirmar, ver P2):
- Sin foto (`photoUrl == null` o vacío): círculo con iniciales.
- Cargando: el círculo con iniciales (no hay salto cuando llega la foto; la foto se funde encima, 150 ms).
- Error al cargar: se queda el círculo con iniciales.
- Usuario borrado: fuera de este componente (lo define `ranking.md`).

**Comportamiento**: sin estado de pulsado propio. Si es tocable (foto del ranking → Visor), toda la caja (incluido el
anillo) es zona táctil; mínimo 48 dp con `minimumInteractiveComponentSize()` cuando sea S/M. **Si no tiene foto, tocar
las iniciales no abre nada** (Perfil/Flujo 08, nota Diseño).

**Accesibilidad** (ficha): «Describir a la persona en la etiqueta cuando el avatar es la única identificación.» Si el
nombre está escrito al lado, el avatar es decorativo (`contentDescription = null`). Si abre el visor: rol botón y
etiqueta de acción (propuesta: «Ver foto de {usuario}»).

**Android**: propio (no hay Avatar en Material 3). Coil 2.7 `SubcomposeAsyncImage`/`AsyncImage` con `CircleShape`;
el anillo con `Modifier.border` en dos capas (separación + anillo) o `drawBehind`.

```kotlin
enum class HbAvatarSize(val diameter: Dp, val initialsSize: TextUnit) {
    XL(96.dp, 28.sp), L(56.dp, 20.sp), M(40.dp, 16.sp), S(32.dp, 14.sp)
}
enum class HbAvatarRing { None, Gold, Silver, Bronze, Brand, Neutral /* border/strong, ver P5 */ ;
    companion object { fun forRank(rank: Int?): HbAvatarRing = when (rank) { 1 -> Gold; 2 -> Silver; 3 -> Bronze; null -> None; else -> Brand } }
}

/** Mide diameter (+8 dp si ring != None). */
@Composable
fun HbAvatar(
    username: String,                 // para las iniciales
    photoUrl: String?,
    size: HbAvatarSize,
    modifier: Modifier = Modifier,
    ring: HbAvatarRing = HbAvatarRing.None,
    ringGapColor: Color = HbTheme.colors.bgSurface,
    contentDescription: String? = null, // null = decorativo
    onClick: (() -> Unit)? = null,      // ignorado si no hay foto cuando abre el visor (lo decide el llamante)
)

fun hbInitials(username: String): String
```

---

## List Item (5.01)

**Para qué** (ficha): «Filas de Ajustes y listas de opciones.» «Destructive para acciones que no se pueden deshacer.»
Descripción: «Fila de lista con icono, texto, nota, valor y chevron opcionales. Destructive para acciones que borran o
cierran sesión.»
**Cuándo no**: «Elegir una opción dentro de un sheet: usa Option Row.» «Datos de ranking: usa Ranking Card.»

**Anatomía** (ficha): 1 Icono («Opcional (Show icon), intercambiable»), 2 Texto («Etiqueta y nota opcional (Show
note)»), 3 Valor («Opcional (Show value)»), 4 Chevron («Opcional (Show chevron)»), 5 Divisor («Línea inferior opcional
(Divider)»).

**Variantes**: Type (Default, Destructive) × Focus (Off, On). Propiedades: Label, Note, Show note, Value, Show value,
Show icon, Show chevron, Divider, Icon swap. «Focus = On muestra el anillo de foco (teclado, TalkBack, acceso total con
teclado).» La hoja solo dibuja icono + etiqueta + chevron + divisor; nota, valor y badge se han medido en
`Ajustes/Flujo 04`.

**Medidas** (fila de 358 de ancho en la hoja; 356 dentro del contenedor de Ajustes):
- Alto **56**, con o sin nota (en Ajustes «Editar perfil» con nota también mide 56).
- Icono: caja **20×20** en `x 16`, centrada en vertical (glifo de 16 dentro). Color `content/primary`.
- Texto: empieza en `x 48` (16 + 20 + 12). Sin icono, propuesta: `x 16` (no dibujado).
  - Etiqueta: Body/M SemiBold (15/20), `content/primary`. Sin nota: centrada (base y 34). Con nota: base y 25.
  - Nota: Body/S Regular (13/16), `content/secondary`, base y 44 (ej. «Foto, usuario, redes y datos personales»).
  - El bloque etiqueta + nota (20 + 16 = 36) va centrado en los 56.
- Valor: Body/M Regular (15/20), `content/secondary`, alineado a la derecha, **12** antes del chevron (ej. «Español»,
  «Métrico»). En «Hits pendientes» el valor es un Badge (rojo, Ø16 con «3»; ver `ds-actions.md`) a ~8 del chevron.
- Chevron: caja **20×20** pegada a `16` del borde derecho, glifo 6×10, color `content/tertiary`
  (`#6B6B6B` / `#949494`).
- Divisor: 1 en `border/default`, abajo del todo, con **16 de margen a cada lado** (x 16 → ancho − 16). La última fila de
  un grupo no lo lleva.
- Fondo: `bg/surface` (`#FFFFFF` / `#1C1C1C`). Sin radio propio (lo pone el contenedor).
- Foco (Focus On): anillo de **2** en `border/focus` (`#0E47C6` / `#7EA9FF`) **por fuera** del rectángulo de la fila
  (−2 por lado), esquinas rectas.

**Colores por tipo**

| Parte | Default claro | Default oscuro | Destructive claro | Destructive oscuro |
|---|---|---|---|---|
| Fondo | `#FFFFFF` | `#1C1C1C` | igual | igual |
| Icono | `#111111` | `#FFFFFF` | `#111111` en la hoja, **`#AD2800` en Ajustes** (P7) | `#FFFFFF` (hoja) |
| Etiqueta | `#111111` | `#FFFFFF` | `#AD2800` (`content/error`) | `#FF8063` |
| Chevron | `#6B6B6B` | `#949494` | igual | igual |
| Divisor | `#E6E6E6` | `#2B2B2B` | igual | igual |

**Contenedor de Ajustes** (no es componente del DS, se dibuja en `Ajustes`; lo concreta `settings.md`): grupo de filas en
tarjeta de 358, `bg/surface`, radio 12, borde 1 `border/default` y sombra suave (imagen de sombra; `Shadow/Raised` de
Elevation). Título del grupo encima («CUENTA», «COMPETIR», «COMUNIDAD Y AYUDA», «SESIÓN») en Label/S
`content/tertiary` a `x 16` de la pantalla, sin caja: **no** es un Section Header Plain (ver P10). Filas sin chevron en
el grupo «SESIÓN» («Cerrar sesión», «Eliminar cuenta»).

**Comportamiento**: zona táctil = la fila entera (ficha). Pulsado: no dibujado; «Sistema personalizado» = comportamiento
nativo → ripple de Material sobre la fila (color `content/primary` con la opacidad de M3). Sin estado deshabilitado
dibujado.

**Accesibilidad** (ficha): «Destructive no debe depender solo del color: la etiqueta debe decir la acción.» Una sola
zona con `Role.Button`; la etiqueta, la nota y el valor se leen juntos (`mergeDescendants`). El icono y el chevron son
decorativos.

**Android**: sistema personalizado → `Row` propia (no `ListItem` de M3: sus alturas y márgenes no casan), con
`clickable` + ripple M3 y `focusable`; el anillo de foco se pinta con `onFocusChanged` + borde exterior de 2 dp.

```kotlin
enum class HbListItemType { Default, Destructive }

@Composable
fun HbListItem(
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    type: HbListItemType = HbListItemType.Default,
    icon: Painter? = null,
    note: String? = null,
    value: String? = null,
    trailing: (@Composable () -> Unit)? = null, // p. ej. HbBadge (Hits pendientes); va donde el valor
    showChevron: Boolean = true,
    showDivider: Boolean = true,
)
```

---

## Section Header (5.02)

**Para qué** (ficha): «Encabezado de grupo. Subtle (caja con fondo), Plain (solo texto) y Band (franja a todo el ancho
con línea divisoria, fija arriba al hacer scroll).» Uso: «Subtle o Plain para agrupar elementos de una lista.» «Band
para niveles dentro de una lista continua.»
**Cuándo no**: «Como título de pantalla: usa Header.»

**Anatomía**: 1 Título («Texto del grupo (Title)»), 2 Meta («Dato opcional a la derecha (Show meta)»).
**Variantes**: Type (Subtle, Plain, Band). Propiedades: Title, Meta, Show meta. Ejemplo: «Élite» · «105–109 kg» (guion
largo «–»).

**Medidas** (hoja: 366 de ancho, ver P10; en pantalla ocupa el ancho del contenedor):
- Alto **40**. Padding horizontal **16**. Textos centrados en vertical.
- Título: Label/S/SemiBold (11/16, 6 %, MAYÚS; el .fig, F15.28: el PDF parecía Bold), `content/primary` (`#111111` /
  `#FFFFFF`).
- Meta: Label/S, peso SemiBold a la vista, `content/tertiary` (`#6B6B6B` / `#949494`), alineada a la derecha.
- **Subtle**: fondo `bg/subtle` (`#F4F4F4` / `#2B2B2B`), radio **8** (`radius/xs`).
- **Plain**: sin fondo.
- **Band**: fondo `bg/subtle` sin radio, a todo el ancho, con línea inferior `border/default` (`#E6E6E6` / `#2B2B2B`)
  medida de **2** centrada en el borde inferior (1 dentro de la franja, 1 por debajo); ver P10. En oscuro la línea es del
  mismo color que la franja: solo se ve la mitad de abajo.

**Comportamiento**: Band «queda fija arriba al hacer scroll» → `LazyColumn` con `stickyHeader { HbSectionHeader(Band) }`.
No es tocable.

**Accesibilidad**: «Marcarlo como encabezado para el lector de pantalla» → `Modifier.semantics { heading() }`.

**Android**: propio.

```kotlin
enum class HbSectionHeaderType { Subtle, Plain, Band }

@Composable
fun HbSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    type: HbSectionHeaderType = HbSectionHeaderType.Plain,
    meta: String? = null,
)
```

---

## Divider (6.06)

**Para qué** (ficha): «Línea de separación de 1 px. Horizontal separa filas o secciones; Vertical separa elementos en
línea.» «Separar filas dentro de una lista.» «Separar elementos en línea con Vertical.»
**Cuándo no**: «Crear espacio: usa la escala de espacio.» «Donde ya hay divisor propio: List Item ya trae su Divider.»

**Anatomía**: 1 Línea: «1 px en border/interface/default. Horizontal ocupa el ancho disponible y Vertical el alto.»
**Variantes**: Orientation (Horizontal, Vertical). En la hoja: horizontal 358×1, vertical 1×40.
**Color**: `border/default` (`#E6E6E6` / `#2B2B2B`). Grosor **1 dp** (el «1 px» del Figma es 1 pt = 1 dp; no usar
hairline de 1 píxel físico).
**Accesibilidad**: «Es decorativo: no se anuncia.» Notas: «Usar solo donde no haya un divisor integrado.»
**Android**: `HorizontalDivider` / `VerticalDivider` de M3 con `thickness = 1.dp` y el color del token.

```kotlin
enum class HbDividerOrientation { Horizontal, Vertical }

@Composable
fun HbDivider(modifier: Modifier = Modifier, orientation: HbDividerOrientation = HbDividerOrientation.Horizontal)
```

---

## Stat (7.04)

**Para qué** (ficha): «Dato numérico con etiqueta: peso levantado, HitPoints, puesto, IMC… Delta opcional, con color
success o error según el signo.» Uso: «Mostrar una cifra con su etiqueta y unidad.» «Delta para indicar la variación.»
**Cuándo no**: «Textos largos.» «Delta negativo sin cambiar el color a content/feedback/error» (= `content/error`).

**Anatomía**: 1 Etiqueta («Opcional (Show label)»), 2 Cifra («Valor y unidad (Figure)»), 3 Delta («Opcional (Show
delta)»).
**Variantes**: Size (L, M, S). Propiedades: Label, Value, Unit, Delta, Show delta, Show label. Ejemplo: «Peso
levantado» · «180» · «kg» (se pinta «KG»).

**Medidas**: sin fondo, sin padding (es solo texto; el contenedor lo pone quien lo usa). Columna alineada a la izquierda:

| Size | Etiqueta | Gap | Cifra | Unidad | Alto total |
|---|---|---|---|---|---|
| L | Label/S (11/16) | 4 | Figure/XL (40/40) | Label/M (13/16), base alineada con la cifra, 4 a su derecha | 60 |
| M | Label/S | 4 | Figure/L (28/32) | igual | 52 |
| S | Label/S | 4 | Figure/M (20/24) | igual | 44 |

- Colores: etiqueta y unidad `content/tertiary` (`#6B6B6B` / `#949494`); cifra `content/primary` (`#111111` /
  `#FFFFFF`).
- Peso de la etiqueta y la unidad: Medium/SemiBold a la vista (Label/S y Label/M; ver P2).
- **Delta**: no está dibujado en ninguna parte (ni posición, ni formato, ni tamaño). Solo se sabe el color:
  positivo `content/success` (`#016533` / `#6EC088`), negativo `content/error` (`#AD2800` / `#FF8063`). Ver P6.
- En las hojas el valor y la unidad son textos separados («180» + «kg»); en `Ranking/Flujo 07 · Ver un Hit` se ve
  «152,5KG» y «90,2HP» con el mismo patrón.

**Accesibilidad** (ficha): «Leer cifra, unidad y etiqueta juntas.» → un único nodo (`mergeDescendants`) con
`contentDescription` = «{etiqueta}: {valor} {unidad}» (la unidad escrita para lectura: «kilos», «HitPoints»; propuesta).

**Android**: propio.

```kotlin
enum class HbStatSize { L, M, S }
data class HbStatDelta(val text: String, val positive: Boolean)

@Composable
fun HbStat(
    value: String,
    modifier: Modifier = Modifier,
    size: HbStatSize = HbStatSize.M,
    label: String? = null,     // Show label
    unit: String? = null,
    delta: HbStatDelta? = null, // Show delta (diseño pendiente, P6)
)
```

---

## Ficha de estadísticas (7.03)

**Para qué** (ficha): «Ficha de competidor, igual en Android e iOS. Total acumulado, reparto por disciplina, ranking
global y ejercicio estrella. Unidad = KG o HP. Ancho 358 (FILL en pantalla).» Uso: «Mostrar el resumen de un
competidor.» **Cuándo no**: «Listas de ranking: usa Ranking Card.»
Dónde: Perfil (mi ficha y la de otro competidor), sección «ESTADÍSTICAS», con un segmentado «KG | HP» encima que cambia
la Unidad (Perfil/Flujo 01: «Las mismas estadísticas en HitPoints»).

**Anatomía**: 1 Resumen («Total acumulado»), 2 Reparto («Reparto por disciplina»), 3 Divisor («Separa resumen y
lecturas»), 4 Lecturas («Ranking global y ejercicio estrella»).
**Variantes**: Unidad (KG, HP). Sin propiedades adicionales.

**Textos** (literal del `text.md`; el estilo pone las mayúsculas):

| Parte | KG | HP |
|---|---|---|
| Etiqueta del total | «PESO TOTAL ACUMULADO» | «HITPOINTS TOTALES ACUMULADOS» |
| Tag | «En 9 ejercicios» → `En {n} ejercicios` | igual |
| Total | «1.269,8» + unidad «kg» (se pinta «KG») | «12.000» + «HP» |
| Disciplinas | «POWERHIT», «CROSSHIT», «BODYHIT» → **«STREETHIT»** (P4) | igual |
| Porcentajes | «49 %», «26 %», «25 %» → `{n} %` (espacio antes de %) | «56 %», «22 %», «22 %» |
| Lectura izquierda | «EJERCICIO ESTRELLA» · «Peso muerto» · «262,5 kg» | igual · «Peso muerto» · «1.980 HP» |
| Lectura derecha | «RANKING GLOBAL» · «#7» · «de 18.492» → `#{puesto}` · `de {total}` | «#4» · «de 18.492» |

Formato de números en español: punto de miles y coma decimal («1.269,8», «18.492»).

**Medidas** (358×270; coordenadas dentro de la tarjeta):
- Tarjeta: `bg/surface`, borde **1** `border/default`, radio **12**. Contenido a 17 del borde (borde 1 + padding 16).
- **Resumen** (y 17–168):
  - Fila de cabecera (y 17–37, alto 20): etiqueta del total a la izquierda, Label/S, `content/secondary`, centrada en
    vertical; a la derecha el Tag «En 9 ejercicios» (108×20 en el ejemplo; Tag neutro: `bg/subtle`, texto Label/S
    `content/secondary`, radio 4, padding horizontal 8; ver `ds-actions.md` → Tag).
  - Total (12 debajo; caja y 49–89): cifra Figure/XL (40/40) `content/primary`, base y 83; unidad Title/S (16/20,
    MAYÚS) `content/secondary` con la misma base, 8 a la derecha.
  - Barra de reparto (12 debajo; y 101–109): alto **8**, ancho completo (324), extremos redondeados (radio 4) y
    segmentos pegados sin hueco, proporcionales: PowerHit `bg/brand` (`#E00038` / `#E00038`), CrossHit `bg/inverse`
    (`#111111` / `#F4F4F4`), StreetHit `border/strong` (`#CCCCCC` / `#4D4D4D`).
  - Leyenda (12 debajo; y 121–157): 3 columnas iguales con 8 de hueco (ancho (324 − 16)/3 ≈ 102,7). Cada una: punto Ø8
    del color del segmento + 4 + nombre (Label/S, `content/secondary`), y debajo el porcentaje (Figure/S 16/20,
    `content/primary`).
  - Padding inferior del resumen: medido 11 (12 con redondeo).
- **Divisor** horizontal (y 168): 1, `border/default`, de borde a borde por dentro del borde de la tarjeta.
- **Lecturas** (y 169–269, alto 100): dos mitades iguales separadas por un divisor vertical de 1 `border/default` a todo
  el alto. Cada mitad con padding 16: overline Label/S `content/secondary`; 4; valor Title/L (24/28) `content/primary`
  («PESO MUERTO», «#7»); 4; subtexto Body/S Regular `content/secondary`. La mitad derecha lleva un chevron (caja 16,
  glifo 5×8, `content/tertiary` `#6B6B6B` / `#949494`) a 16 del borde derecho, centrado en vertical.

**Colores en oscuro** (medidos): fondo `#1C1C1C`, borde y divisores `#2B2B2B`, etiquetas `#CCCCCC`, cifras `#FFFFFF`,
Tag `#2B2B2B` con texto `#CCCCCC`, segmentos `#E00038` · `#F4F4F4` · `#4D4D4D`, chevron `#949494`.

**Comportamiento**: el chevron indica que «Ranking global» es tocable → abre el Ranking global (Perfil/Flujo 05). Zona
táctil: la mitad derecha entera (propuesta; el Figma no lo dice). El resto no es tocable. Pulsado: ripple en esa mitad.

**Accesibilidad** (ficha): «Leer cada cifra con su unidad y su etiqueta.» Nodos: total («Peso total acumulado: 1.269,8
kilos, en 9 ejercicios»), reparto (los tres porcentajes en un nodo; la barra es decorativa), ejercicio estrella, ranking
global (botón: «Ranking global: puesto 7 de 18.492»).

**Android**: propio (`Surface` con borde).

```kotlin
enum class HbStatsUnit { KG, HP }
data class HbDisciplineShare(val name: String, val percent: Int)          // PowerHit, CrossHit, StreetHit (en ese orden y color)

@Composable
fun HbStatsCard(
    unit: HbStatsUnit,
    total: String,                 // ya formateado: "1.269,8" / "12.000"
    exercisesCount: Int,
    shares: List<HbDisciplineShare>, // 3 elementos
    starExerciseName: String,
    starExerciseValue: String,     // "262,5 kg" / "1.980 HP"
    globalRank: Int,
    totalCompetitors: Int,
    onGlobalRankingClick: () -> Unit,
    modifier: Modifier = Modifier,
)
```

---

## Hero (7.05)

**Para qué** (ficha): «Cabecera de ejercicio. Por ahora con fondo negro sólido. Fija el modo Dark para que el texto y el
botón sean siempre claros. Foto (booleano): imagen del ejercicio con degradado oscuro.» Uso: «Cabecera de la pantalla de
un ejercicio.» **Cuándo no**: «Como cabecera de pantalla genérica: usa Header.»
Dónde: cabecera de Ranking, en carrusel (Ranking/Flujo 02: «Deslizando la cabecera se recorren todos los ejercicios y
sumatorios (POWERHIT, CROSSHIT, STREETHIT). El indicador marca la posición y el ranking se recalcula con las marcas y
niveles de cada ejercicio.»). «Ver todos» abre Ranking/Flujo 03 (todos los ejercicios).

**Anatomía**: 1 Foto («Opcional (Foto): imagen del ejercicio»), 2 Degradado («Oscurece la foto para que el texto se
lea»), 3 Texto («Overline, título y subtítulo»), 4 Pie («Pie de la cabecera»: indicador de página + botón «Ver todos»).
**Variantes**: Foto sí/no. Propiedades: Overline, Title, Subtitle, Foto. Igual en claro y oscuro (modo Dark fijo).

**Textos**: overline «PowerHit» (ejercicio) o «Sumatorio» (sumatorio); título «Sentadilla» / «Powerhit»; subtítulo
«1.412 competidores» → `{n} competidores`; en sumatorio «874 competidores · 3 ejercicios» →
`{n} competidores · {m} ejercicios`; botón «Ver todos».

**Medidas** (390×200, a sangre, sin radio):
- Fondo `#111111` (`bg/canvas` en Dark). Sin foto: solo este fondo, sin degradados (propuesta; la hoja solo dibuja Foto
  = sí).
- **Foto** (Foto = sí): cubre los 390×200, `ContentScale.Crop`.
- **Degradados** (encima de la foto, ambos negro `#000000` sobre todo el Hero):
  - Horizontal, de izquierda a derecha: opacidad **78 %** en x 0 → **35 %** al 55 % del ancho → **5 %** a la derecha.
  - Vertical, de arriba abajo: **0 %** hasta el 60 % del alto → **60 %** abajo del todo.
- **Texto** (columna a `x 16`, padding superior 16, sin huecos entre líneas):
  - Overline: Label/S (11/16) SemiBold a la vista, `#CCCCCC` (`content/secondary` en Dark). Caja y 16–32.
  - Título: Display/L (36/40) `#FFFFFF` (`content/primary` Dark). Caja y 32–72. Puede ir en **2 líneas** («PRESS / DE
    BANCA» en Ranking/Flujo 02): el subtítulo baja 40. Máximo 2 líneas (propuesta, ver P8).
  - Subtítulo: Label/L (15/20) SemiBold a la vista, `#FFFFFF`. Caja y 72–92 (112–132 con título de 2 líneas).
- **Pie** (fila centrada en y 166; padding 16 a izquierda, derecha y abajo):
  - Indicador de página (componente Page Indicator, `ds-navigation-feedback.md`): puntos Ø4 con paso 8 (hueco 4);
    el primero es una píldora de 20×4. Activo `#FFFFFF`, inactivo `#949494` (`content/tertiary` Dark). En las pantallas
    la píldora es **siempre el primero** (el sumatorio) y el activo es un punto blanco (ver P8). 13 elementos en el ejemplo.
  - Botón «Ver todos»: 128×36 en x 246–374, y 148–184 (alineado a la derecha). Píldora (radio 18). Relleno `#1C1C1C`
    al **20 %** sobre un desenfoque del fondo, borde **1** `#2B2B2B` (`border/default` Dark) por dentro, sombra suave
    (imagen de sombra 160×64 alrededor). Texto «VER TODOS» Label/M Bold (13/16) `#FFFFFF`, padding izquierdo 16; icono
    chevron 16 (glifo 5×8) `#FFFFFF` a 8 del texto y 16 del borde derecho. Es el aspecto del Button **Glass** de iOS
    (`ds-actions.md`), que en Android no existe: ver P9.

**Comportamiento**:
- El Hero no gestiona el carrusel: va dentro de un `HorizontalPager` de la pantalla (lo detalla `ranking.md`); al
  deslizar cambia de ejercicio y se recalcula el ranking.
- «Ver todos»: botón con ripple y zona táctil mínima 48 dp (crece en vertical sin cambiar el dibujo).
- Carga: Skeleton `Type=Hero` (`ds-navigation-feedback.md`; Ranking/Flujo 01: «Skeleton del hero y de la lista…»).

**Accesibilidad** (ficha): «El texto debe leerse siempre sobre la foto gracias al degradado.» La foto es decorativa.
Overline + título + subtítulo en un nodo de encabezado («PowerHit, Sentadilla, 1.412 competidores»). El indicador de
página se anuncia como «{i} de {n}» (propuesta).

**Android**: propio. Envolver en el tema oscuro forzado (`HbTheme(darkTheme = true) { … }`) para que los tokens den los
valores Dark. Degradados con `Brush.horizontalGradient(colorStops)` y `Brush.verticalGradient(colorStops)`.

```kotlin
@Composable
fun HbHero(
    overline: String,
    title: String,
    subtitle: String,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier,
    photo: Painter? = null,        // o model: Any? con Coil; null = Foto no
    pageCount: Int = 0,            // 0 = sin indicador
    currentPage: Int = 0,
)
```

---

## Visor · Foto de perfil (7.06)

**Para qué** (ficha): «Foto de perfil a pantalla completa. Ranking: foto en círculo con el anillo de su puesto, usuario,
detalle y «Ver perfil». Perfil: la foto tal cual, cuadrada y a todo el ancho, sin anillo ni texto. Fondo siempre
oscuro.» Uso: «Ampliar la foto de perfil desde el ranking o desde el perfil.» **Cuándo no**: «Galerías de fotos de
Hits.»

**Anatomía**: 1 Foto («Foto del usuario»), 2 Anillo («Solo Origen = Ranking: anillo de su puesto»), 3 Datos («Usuario y
detalle»), 4 Ver perfil («Solo Origen = Ranking»).
**Variantes**: Origen (Ranking, Perfil).

**Textos**: usuario «TOMAS_REY» (el Figma pone otro nombre; inventado por §3.7); detalle «ES · Principiante · #1 en Sentadilla» →
`{país} · {nivel} · #{puesto} en {ejercicio}` (en Ranking/Flujo 08: «ES · Élite · #1 en Sentadilla»); botón «Ver
perfil». Etiqueta del botón cerrar: no está en el Figma; propuesta «Cerrar».

**Medidas** (pantalla 390×844; y desde arriba de la pantalla):
- Fondo `#111111` a pantalla completa, también detrás de la barra de estado (iconos de sistema claros).
- Cerrar: icono X de 24 (glifo 14) `#FFFFFF`, centrado en (354, 72): 24 del borde derecho a la caja del icono. Zona
  táctil 48 dp.
- **Origen = Ranking**:
  - Foto circular **Ø296**, centro (195, 348) → x 47–343, y 200–496. Recorte `Crop` centrado.
  - Separación **10** del color del fondo y anillo de **2** → Ø320 exterior (x 35–355, y 188–508). Color del anillo por
    puesto como el Avatar: `border/gold` (`#C9A227`), `border/silver`, `border/bronze`, resto `border/brand` (Ranking
    Flujo 08). En la hoja el anillo es `#C9A227` (valor de claro) aunque el fondo es oscuro: ver P3.
  - Usuario: Display/M (28/32) `#FFFFFF`, centrado, base y 562.
  - Detalle: Body/M Regular (15/20) `#CCCCCC`, centrado, base y 592.
  - Botón «Ver perfil»: Button Primary L (ver `ds-actions.md`): 358×44 en x 16, y 750–794, radio 12, `bg/brand`
    `#E00038`, texto Label/L Bold `#FFFFFF`. Queda a 16 por encima del área segura inferior (en iPhone 50 del borde).
- **Origen = Perfil**: foto **cuadrada 390×390 a todo el ancho, centrada en vertical** (y 227–617), `Crop`; sin anillo,
  sin textos, sin botón. Solo la X.

**Comportamiento** (Ranking/Flujo 08 y Perfil/Flujo 08):
- Se abre al tocar la foto de un competidor en el ranking («Tocar la foto abre el visor; tocar el resto de la fila abre el
  Hit (flujo 07)») o la foto de la ficha de otro competidor en su perfil.
- «Si no tiene foto, tocar las iniciales no abre nada.»
- «Se cierra con la X o deslizando hacia abajo.» Gesto (propuesta, no dibujado): arrastrar en vertical mueve la foto y
  baja la opacidad del fondo; se cierra si pasa ~25 % del alto o con velocidad, si no vuelve a su sitio con muelle.
  Atrás del sistema también cierra.
- «Ver perfil» abre la ficha del competidor (la nota dice «Perfil · flujo 05», que es Ranking global; ver P11).
- Animación de apertura: no dibujada (propuesta: fundido 200 ms).

**Accesibilidad** (ficha): «El botón de cerrar necesita etiqueta accesible.» La foto: `contentDescription` «Foto de
{usuario}».

**Android**: propio. Pantalla completa como `Dialog(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)` o
destino de navegación a pantalla completa; forzar tema oscuro (`HbTheme(darkTheme = true)`), barras del sistema con
iconos claros mientras está abierto.

```kotlin
enum class HbPhotoViewerOrigin { Ranking, Profile }

@Composable
fun HbProfilePhotoViewer(
    photoUrl: String,
    origin: HbPhotoViewerOrigin,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    username: String? = null,        // solo Ranking
    detail: String? = null,          // solo Ranking: "ES · Élite · #1 en Sentadilla"
    ring: HbAvatarRing = HbAvatarRing.None, // solo Ranking
    onViewProfile: (() -> Unit)? = null,    // solo Ranking
)
```

---

## Person Row (5.03) — no se usa en 4.0.0

**Para qué** (ficha): «Fila de persona (miembro o participante): avatar, nombre, rol opcional y acción (⋮ o chevron, se
cambia en el icono).» Uso: «Miembros de un grupo y participantes de un evento.» **Cuándo no**: «Filas de ranking: usa
Ranking Card.» Solo tiene sentido con Comunidad, que sale de la app.

**Anatomía**: 1 Avatar («Instancia de Avatar»), 2 Nombre («Texto (Nombre)»), 3 Rol («Opcional (Tag, Mostrar rol)»),
4 Acción («⋮ o chevron; se cambia en el icono»). Propiedades: Nombre, Mostrar rol. Ejemplo: «nico-ferrer1990»,
«Creador».

**Medidas** (326×56, sin padding horizontal: va dentro de un contenedor con 16):
Avatar S (Ø32) en x 0 centrado; nombre Body/M SemiBold `content/primary` en x 44 (12 del avatar), ocupa el resto con
elipsis; rol = Tag de marca (`bg/brand` + texto Label/S `content/on-brand`, 20 de alto, radio 4, padding 8) alineado a la
derecha, 12 antes de la acción; acción = icono de 20 (⋮ `more_vert` o chevron) `content/secondary` (`#4D4D4D` /
`#CCCCCC`) pegado al borde derecho.
**Accesibilidad**: «La acción necesita etiqueta accesible.»

```kotlin
enum class HbPersonRowAction { More, Chevron }
@Composable
fun HbPersonRow(name: String, photoUrl: String?, action: HbPersonRowAction, onAction: () -> Unit,
                modifier: Modifier = Modifier, role: String? = null)
```

---

## Comment Row (5.04) — no se usa en 4.0.0

**Para qué** (ficha): «Comentario en un Hit: iniciales, usuario, tiempo, texto y aplausos.» Uso: «Lista de comentarios
de un Hit.» **Cuándo no**: «Mensajes de sistema: usa Alert o Toast.» Ninguna pantalla 4.0 tiene comentarios.

**Anatomía**: 1 Avatar («Iniciales del usuario (Initials)»), 2 Contenido («Usuario, tiempo y texto»), 3 Aplausos
(«Contador de apoyos (Claps)»). Propiedades: Initials, Name, Time, Text, Claps. Ejemplo: «IK», «IKER_SOLA», «2 h»,
«Qué bloqueo arriba, brutal.», «128».

**Medidas** (358×60): círculo Ø32 en (0, 12) `bg/inverse` con iniciales en **Barlow Bold 11** `content/inverse` (no es
la instancia de Avatar S, que usa Saira 14: ver P2); contenido en x 44: usuario Title/S `content/primary` (base y 25,5)
+ 8 + tiempo Label/S `content/tertiary`; texto Body/M Regular `content/primary` (base y 48). Aplausos a la derecha:
icono **corazón** de contorno 16 `content/tertiary` (centro x 349, y 20) y debajo el número Label/S `content/tertiary`
centrado (base y 42). El icono es un corazón aunque la ficha hable de «aplausos».
**Accesibilidad**: «Leer usuario, tiempo y texto en ese orden.»

```kotlin
@Composable
fun HbCommentRow(username: String, time: String, text: String, claps: Int, modifier: Modifier = Modifier)
```

---

## Group Card (7.01) — no se usa en 4.0.0 (Comunidad sale)

**Para qué** (ficha): «Tarjeta de grupo de Comunidad. Cambia Nombre y Lema; las iniciales y las etiquetas de miembros y
ejercicios son instancias anidadas (Avatar y Tag).» Uso: «Listados de grupos de Comunidad.» **Cuándo no**: «Eventos: usa
Event Card.» No aparece en ninguna otra pantalla del Figma.

**Anatomía**: 1 Cabecera («Avatar, nombre y lema»), 2 Meta («Etiquetas de miembros y ejercicios»). Propiedades: Nombre,
Lema. Ejemplo: «Forja Fit», «Fuerza, pasión y cero límites.», «85 miembros», «5 ejercicios».

**Medidas** (358×106): `bg/surface`, borde 1 `border/default`, radio **16**, contenido a 17 (borde + 16). Fila: Avatar M
(Ø40, iniciales «EF») + 12 + columna (nombre Title/S `content/primary`; lema Body/S Regular `content/secondary`). 12
debajo, fila de Tags de 20 con 8 de hueco: «85 MIEMBROS» Tag neutro (`bg/subtle` + `content/secondary`) y
«5 EJERCICIOS» Tag brand-subtle (`bg/brand-subtle` `#FEF0EF`/`#55000F` + `content/brand` `#E00038`/`#FF7D7F`).
Oscuro medido: fondo `#1C1C1C`, borde `#2B2B2B`, avatar `#F4F4F4` con «EF» `#111111`.
**Accesibilidad**: «Toda la tarjeta es una sola zona táctil con etiqueta.»

```kotlin
@Composable
fun HbGroupCard(name: String, motto: String, members: Int, exercises: Int, onClick: () -> Unit, modifier: Modifier = Modifier)
```

---

## Event Card (7.02) — no se usa en 4.0.0 (Comunidad sale)

**Para qué** (ficha): «Tarjeta de evento de Comunidad. Los textos son propiedades; estado, ejercicio y disciplina son
instancias de Tag.» Uso: «Listados de eventos de Comunidad.» **Cuándo no**: «Grupos: usa Group Card.»

**Anatomía**: 1 Foto («Imagen del evento»), 2 Etiquetas («Estado, ejercicio y disciplina (Tag)»), 3 Textos («Nombre y
descripción»), 4 Pie («Participantes y tiempo»). Propiedades: Nombre, Descripción, Participantes, Tiempo. Ejemplo:
«Activo», «Gladiadores del Asfalto», «PESO MUERTO SUMO», «POWERHIT», «Fuerza, garra y orgullo.», «32 participantes»,
«15 días restantes».

**Medidas** (358×265): `bg/surface`, borde 1 `border/default`, radio **16**, contenido a 17.
- Foto 324×120 (y 17–137), radio **12**. **Sin imagen**: fondo `bg/muted` (`#E6E6E6` / `#4D4D4D`) con icono de imagen
  18×18 `content/tertiary` (`#6B6B6B` / `#949494`) centrado. Encima, a 8 de la esquina, Tag de estado «Activo»
  (`bg/success-subtle` + `content/success`).
- Nombre Title/S `content/primary` (base y 160); 8; fila de Tags (y 172–192, hueco 8): ejercicio en Tag de marca
  relleno (`bg/brand` + `content/on-brand`), disciplina en Tag neutro; 12; descripción Body/S `content/secondary`
  (base y 217); 12; pie (y 232–248): icono persona 16 `content/secondary` + 4 + «32 PARTICIPANTES» Label/S
  `content/secondary` a la izquierda, «15 DÍAS RESTANTES» Label/S (Bold a la vista) `content/primary` a la derecha.
**Accesibilidad**: «Toda la tarjeta es una sola zona táctil con etiqueta.»

```kotlin
@Composable
fun HbEventCard(name: String, description: String, status: String, exercise: String, discipline: String,
                participants: Int, timeLeft: String, photoUrl: String?, onClick: () -> Unit, modifier: Modifier = Modifier)
```

---

## Placeholders de imagen (resumen para todo el área)

| Caso | 4.0 (Figma) | 3.x (hoy, memoria del proyecto) |
|---|---|---|
| Avatar / foto de perfil sin foto | **Iniciales** sobre `bg/inverse` (Avatar). Prohibido el icono genérico | `placeholderPainter()` = cuadrado gris con la «S» |
| Avatar mientras carga / si falla | No dibujado. Propuesta: iniciales (P2) | la «S» |
| Foto en el Visor sin foto | El visor **no se abre** | overlay con la «S» |
| Hero sin foto | Fondo negro sólido `#111111` («Por ahora con fondo negro sólido») | — |
| Imagen de contenido (foto de evento) | `bg/muted` + icono de imagen `content/tertiary` | banner gris sin icono (`Gray400`) |
| Carga de bloques (lista, tarjeta, Hero) | Skeleton (`ds-navigation-feedback.md`) | — |

## Preguntas y contradicciones del Figma

- **P1 · `content/tertiary` claro**: Foundations dice «→ grey/500» (`#737373`) pero el swatch y todos los componentes de
  esta área pintan `#6B6B6B`. Propuesta: `#6B6B6B`. (Foundations/02 · Colour r3c0; Stat r0c0; List Item r0c0.)
  Lo cierra `foundations.md`.
- **P2 · Iniciales del Avatar**: (a) S usa 14 pt, fuera de la escala tipográfica; (b) el peso es ExtraBold a la vista
  pero los estilos de 20 y 16 son Bold; (c) Comment Row pinta su círculo con Barlow Bold 11, no con la instancia de
  Avatar; (d) la regla de iniciales habla de «_» pero el ejemplo «nico-ferrer1990» → «NF» parte por «-»; (e) no hay
  estados de carga/error de la foto. (Lists/Avatar r0c0; Lists/Comment Row r0c0; Lists/Person Row r0c0; Perfil/Flujo 03
  r6c1 [1167,5526].)
- **P3 · Visor en modo oscuro**: la ficha dice «Fondo siempre oscuro» pero en «Light y Dark» la columna Dark pinta el
  visor con fondo `#F4F4F4`, texto `#111111`, detalle `#4D4D4D`, X `#111111` y anillo `#D6B558` (usa tokens *inverse* que
  se invierten). Propuesta: fondo siempre oscuro forzando el tema Dark, como el Hero; entonces el anillo sería el
  `border/gold` de Dark (`#D6B558`) y no `#C9A227`. Confirmar color del anillo. (Ficha · Visor · Foto de perfil r3c1,
  r4c1.)
- **P4 · BodyHit vs StreetHit**: la Ficha de estadísticas (hoja y ficha) dice «BODYHIT»; todas las pantallas (Perfil
  flujos 01–09, Ranking 02/03) y las notas de producto dicen «STREETHIT». Propuesta: StreetHit. (Cards/Ficha de
  estadísticas r0c0 frente a Perfil/Flujo 01 r0c0 [786,810].)
- **P5 · Anillo del resto de puestos**: Ranking/Flujo 08 r1c1 (nota Desarrollo) y las pantallas (OWEN_LIFTS #4, LUKA_BERG
  #5) usan rojo de marca; la hoja `ranking/Ranking Card` pinta los puestos 4–6 con `#CCCCCC`. Lo decide `ranking.md`;
  el enum lleva `Brand` y `Neutral` por si acaso.
- **P6 · Delta del Stat**: anunciado (Show delta, colores success/error) pero sin dibujo: ni posición (¿a la derecha de
  la unidad, debajo?), ni tamaño, ni formato («+2,5 kg», flecha…). No implementar hasta que exista o una pantalla lo use.
  (Cards/Ficha · Stat r0c0–r1c0.)
- **P7 · List Item Destructive**: la hoja deja el icono en `content/primary`; en Ajustes «Eliminar cuenta» pinta icono y
  texto en `#AD2800`. Además la descripción dice «Destructive para acciones que borran **o cierran sesión**», pero en
  Ajustes «Cerrar sesión» es Default (negro). (Lists/List Item r0c0; Ajustes/Flujo 04 r1c0 [585,1197], [585,1253].)
- **P8 · Hero**: (a) ancho máximo y líneas del título: «SENTADILLA» (153 pt) cabe en una línea pero «PRESS DE BANCA» se
  parte tras «PRESS» (¿salto manual?); propuesta: ancho completo − 32 y máximo 2 líneas con elipsis; (b) indicador:
  en la hoja la píldora blanca es la activa, en las pantallas la píldora es siempre el primer elemento (sumatorio) y el
  activo es un punto blanco; (c) de dónde salen las fotos de cada ejercicio (¿recursos locales?). (Cards/Hero r0c0;
  Ranking/Flujo 02 r0c1–r0c2.)
- **P9 · Botón «Ver todos» del Hero en Android**: es el Glass de iOS (relleno 20 % + desenfoque del fondo), que en
  Android no existe (Button: «Glass … Solo iOS»). Compose no desenfoca lo que hay detrás con minSdk 26. Propuesta:
  `#1C1C1C` al 20 % + borde `#2B2B2B` sin desenfoque (se lee bien sobre el degradado); o subir a 60 % si no se lee.
- **P10 · Section Header**: (a) la hoja mide 366 de ancho (no 358 ni pantalla completa); (b) la línea de Band mide 2 y no
  1 como el Divider; (c) solo aparece en `Ranking/Exploración · Tu posición fija` («AVANZADO 140–169 kg»), que no es un
  flujo; (d) los títulos de grupo de Ajustes («CUENTA»…) no son Section Header Plain (van en `content/tertiary`, sin caja
  ni padding). ¿Se usa en 4.0.0?
- **P11 · «Ver perfil» del Visor**: la nota de Ranking/Flujo 08 dice que abre «Perfil · flujo 05», que es «Ranking
  global»; el perfil de otro competidor es el flujo 06. Propuesta: flujo 06. (Ranking/Flujo 08 r1c1 [1051,1213].)
- **P12 · Unidad del ejercicio estrella**: la hoja escribe «262,5 kg» (Body/S, minúsculas); el perfil pinta «262,5 KG».
  Decide `profile.md` (formato de unidades de `foundations.md`).

## Código Android actual (qué se sustituye)

Rutas bajo `app/src/main/java/com/hitbosss/presentation/`.

| Hoy | Qué hace | 4.0 |
|---|---|---|
| `designsystem/components/PlaceholderImage.kt` · `placeholderPainter()` + `res/drawable/ic_placeholder_square.png` | Cuadrado gris con la «S» como placeholder/error/fallback de toda foto (15 usos en ranking, perfil, ajustes, métricas y comunidad) | **Se elimina**. Avatares y fotos de perfil → `HbAvatar` con iniciales; imágenes de contenido → `bg/muted` + icono. Borrar el PNG en la limpieza (F10) cuando no quede uso. La regla de la memoria (avatar = «S», banner gris) deja de valer en 4.0 |
| `designsystem/components/Common.kt` · `LabelledDivider` | «─── o ───» en SignIn/SignUp | Fuera de esta área (lo decide `login.md`); si se mantiene, por dentro usa `HbDivider` |
| `designsystem/components/Common.kt` · `HitTopBar` | Flecha atrás + título | Fuera de esta área (Header, `ds-navigation-feedback.md`) |
| `feature/settings/SettingsScreen.kt` · `SettingsCard`, `SettingsRow`, `RowDivider` | Fila con icono en caja de color 36×36, texto 17, chevron; divisor con margen 64 | `HbListItem` (icono 20 sin caja, alto 56, divisor con 16 de margen) dentro del contenedor de Ajustes |
| `feature/ranking/RankingScreen.kt` · `SportHeader` | Cabecera «Powerlifting/CrossHIT» con desplegable | `HbHero` en `HorizontalPager` (`ranking.md`) |
| `feature/ranking/RankingScreen.kt` · `RankingRow`, `CurrentUserRow` (foto 45×45 con radio 10) | Avatar cuadrado redondeado | `HbAvatar` M circular con anillo por puesto, dentro de Ranking Card / Tu posición (`ranking.md`) |
| `feature/profile/ProfileScreen.kt` · `EnlargedPhotoOverlay` | Dialog negro 92 %, foto `Fit` con radio 16 y escala 0,85→1, se cierra tocando en cualquier sitio | `HbProfilePhotoViewer(origin = Profile)`: cuadrada a todo el ancho, X, deslizar abajo |
| `feature/ranking/UserDetailModal.kt` (avatar del modal) | Modal con hits del usuario | La foto del ranking abre `HbProfilePhotoViewer(origin = Ranking)`; el Hit lo cubre `upload.md`/`ranking.md` |
| `feature/profile/ProfileScreen.kt` · `SportMarksCard`, `StatExerciseRow`, `StatTotalRow`, `StatRowLayout` | Marcas por deporte | Resumen nuevo con `HbStatsCard` (`profile.md` decide el resto) |
| `feature/metrics/MetricsScreen.kt` · `OverlayStatRow`, `PhotoStat`, `DiffStat` | Cifras con etiqueta | Candidatos a `HbStat` (lo deciden `metrics-*.md`) |
| `feature/community/*` · `GroupCard`, `CommunityCard`, `CardStats`, `EventCardBig`, `EventCoverBanner`, `AdminRow`, `CommunityMembersScreen` | Comunidad | **Se borran** con Comunidad (F0.5). No se construyen `HbGroupCard`, `HbEventCard` ni `HbPersonRow` |

Nuevo, en `presentation/designsystem/components/`: `HbAvatar`, `HbListItem`, `HbSectionHeader` (si P10 lo confirma),
`HbDivider`, `HbStat`, `HbStatsCard`, `HbHero`, `HbProfilePhotoViewer`. Conviven con lo viejo hasta que cada área lo
sustituya (decisión A4).
