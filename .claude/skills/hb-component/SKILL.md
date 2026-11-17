---
name: hb-component
description: Crea o cambia un componente del Design System 4.0 (Hb*) desde su ficha del Figma, con previews, capturas Roborazzi de todas las variantes en claro y oscuro y comparación con la ficha. Uso: /hb-component NombreDelFigma
---

Componente del Design System: $ARGUMENTS

1. **Spec**: su sección en `.claude/specs/4.0/design/ds-*.md` (anatomía, variantes, medidas, tokens por estado,
   API Compose propuesta). Tokens en `design/foundations.md`. Mira la ficha y la hoja de variantes en
   `Scope-ref/Design System/<grupo>/` (teselas): la spec resume, la ficha manda.
2. **Fichero**: `app/src/main/java/com/hitbosss/presentation/designsystem/components/Hb<Nombre>.kt`. Un componente
   por fichero (y sus enums de variante en el mismo fichero). Nombre en inglés sin espacios (`Tu posición` →
   `HbYourPosition`, `Ranking Card` → `HbRankingCard`).
3. **API**: la que propone la spec; parámetros con nombre, `modifier: Modifier = Modifier` el primero opcional,
   enums para variantes (no booleanos encadenados), estados como parámetros (`enabled`, `loading`, `selected`,
   `error`). Sin lógica de negocio ni acceso a datos; textos que recibe ya resueltos (`String`), salvo los fijos
   del propio componente, que van en `strings_ds.xml` (es + en).
4. **Estilo**: solo tokens de `HbTheme` (`HbTheme.colors/type/spacing/radius`). Medidas propias del componente
   (alto, padding interno) como constantes privadas con el valor de la ficha. Iconos de `HbIcons`.
   Base Material 3 cuando la ficha lo diga (y se re-estiliza con tokens); si no, propio.
5. **Accesibilidad**: área táctil ≥ 48 dp (`minimumInteractiveComponentSize()`), `contentDescription` en iconos que
   actúan, `Role` correcto, estados para TalkBack (`stateDescription`/`selected`).
6. **Previews**: `@Preview` en claro y oscuro (`uiMode = UI_MODE_NIGHT_YES`) con todas las variantes.
7. **Capturas**: `app/src/test/java/com/hitbosss/presentation/designsystem/Hb<Nombre>ScreenshotTest.kt`, una
   captura por grupo de variantes como en la ficha, en claro (`es-rES-w390dp-h844dp-xxhdpi`) y oscuro
   (`es-rES-w390dp-h844dp-night-xxhdpi`); `createComposeRule` + `onRoot().captureRoboImage()`, y para Dialog, hojas y
   popups `captureScreenRoboImage()` (`04-testing.md` §3).
   Grabar: `.claude/tools/gw :app:recordRoborazziDebug --tests '*Hb<Nombre>ScreenshotTest'`.
8. **Paridad**: `/figma-check` contra la hoja de variantes y la ficha. Corrige hasta OK.
9. **Catálogo**: añade el componente a la pantalla de catálogo debug (`designsystem/catalog/`).
10. Si sustituye a un componente viejo (`HitButton`, `HitPopup`…), **no** borres el viejo todavía (lo usan
    pantallas aún no migradas, A4); se borra en F10.
