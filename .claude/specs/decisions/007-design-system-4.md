# ADR 007: Design System 4.0 (`HbTheme` + componentes `Hb*`)

**Estado:** Aceptada (2026-11-17, rediseño 4.0; decisiones A1, A4, A5, A14 y B7 de `.claude/specs/4.0/00-decisions.md`)

## Contexto
La 3.x copiaba la estética de iOS con un tema solo claro (`theme/Color.kt`, `HitbosssType`, fuentes Inter) y
componentes `Hit*` (`HitPopup`, botones, cabeceras…). La 4.0 parte de un Figma propio con modo claro y oscuro, tokens
con nombre y un catálogo de componentes.

## Decisión
- **Fuente de verdad**: el Figma, resumido en `.claude/specs/4.0/design/` (`foundations.md` para los tokens,
  `ds-*.md` para los componentes). Si el rótulo de un token no cuadra con su muestra, vale la muestra (B7).
- **Tokens** en `presentation/designsystem/theme/`: `HbTheme(darkTheme = isSystemInDarkTheme())` da `HbColors`
  (claro/oscuro, desde `HbPalette`), `HbTypography` (Saira Condensed y Barlow) y `HbDimens` (espacio, radio, borde,
  elevación, motion) por `CompositionLocal`, y deriva de ellos el `MaterialTheme`. Acceso: `HbTheme.colors.*`,
  `HbTheme.type.*`. El texto se pinta siempre con `HbText` (caja de línea propia).
- **Componentes**: un fichero `Hb<Nombre>.kt` por componente del Figma en `designsystem/components/`, cada uno con
  capturas Roborazzi en claro y oscuro comparadas con el Figma (`/figma-check`). Las piezas siempre oscuras (Hero,
  Header Compact, visor de foto, notificación de subida) van con `HbTheme(darkTheme = true)` (B9).
- **Iconos**: Material Symbols Sharp como vector drawables generados (`HbIcons`, `.claude/tools/symbols.py`), banderas
  (`HbFlags`, `flags.py`) y marca (`HbBrand`); sin fuentes de iconos ni `material-icons-extended`.
- **Catálogo** de todos los `Hb*` solo con `DEV_HOOKS` (`--ez dev_ds_catalog true`); R8 lo quita de release.
- En las pantallas no hay `Color(0x…)`, `TextStyle(...)` ni `dp` mágicos: solo tokens y medidas de la ficha del
  componente.

## Consecuencias
- El DS 3.x se borró entero en F10.1 (`Color.kt`, `Type.kt`, `Theme.kt`, `Hit*` con `HitPopup`, `Common.kt`,
  `ErrorConnectionView`, fuentes Inter). La app ya no es «light-only».
- Un cambio de diseño se hace en el token o en el componente y se propaga; una pantalla nueva solo compone `Hb*`
  (`/new-screen`, `/hb-component`).
- Los estados que el Figma no dibuja se resuelven con los componentes de estado del DS (Skeleton, Empty State, Toast,
  Alert), imitando el dibujado más parecido (B6).
