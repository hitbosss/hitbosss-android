# Diseño 4.0 — Ajustes

> Fuente: `Scope-ref/Ajustes` (13 PDFs), `Scope-ref/Indice/Área · Ajustes`, `Scope-ref/Perfil/Flujo 04 · Ir a Ajustes`
> (la pantalla principal de Ajustes completa). De apoyo: `Ranking/Flujo 14 · Hits pendientes`, `Login/Flujo 06 ·
> Configurar perfil` (estados del nombre de usuario), `Perfil/Flujo 03 · Compartir perfil` (enlace `hitbosss.app`),
> fichas del DS (List Item, Dialog, Toast, Sheet Header, Option Row, Empty State, Iconos · Equivalencias Android).
> Leído: Flujo 01 · Editar tu perfil, 02 · Privacidad y seguridad, 03 · Cambiar idioma, 04 · Cambiar el sistema de
> medida, 05 · Hits pendientes, 06 · Ver las reglas de HitBosss, 07 · Guía para grabar un Hit, 08 · Usar la
> calculadora de HitPoints, 09 · Soporte y ayuda, 10 · Feedback y comunidad, 11 · Invitar amigos, 12 · Cerrar sesión,
> 13 · Eliminar cuenta; Indice/Área · Ajustes; Perfil/Flujo 04. Última revisión: 2026-11-17.
> **Puesta al día (F15.10, 2026-11-29)** con el Figma del 2026-11-28 (`figma-2026-11-28.md`) y con F13.1, F15.2,
> F15.4 y F15.9: numeración nueva (abajo), flujos nuevos SET-N01 (Añadir tu foto), SET-N02 (Eliminar tu foto),
> SET-N04 (Redes sociales) y SET-N09 (Hits archivados), y SET-14.1 superada.
>
> Rutas abreviadas en esta spec: `Ajustes/F01` = `Scope-ref/Ajustes/Flujo 01 · Editar tu perfil/`, etc. Coordenadas
> en pt del lienzo (como `text.md`). Todos los marcos miden 390 pt de ancho y empiezan en y = 264; en cada PDF de
> Ajustes el primer marco (la pantalla Ajustes de partida) está en x = 520 y los siguientes cada 510 pt
> (1030, 1540, 2050…).

## Resumen

Ajustes es una pantalla interna (sin tab bar) a la que se entra desde el icono de engranaje de la cabecera de **Mi
perfil** (`Perfil/F04`, ver `profile.md`). Agrupa la cuenta (editar perfil, idioma, sistema de medida, privacidad),
lo de competir (Hits pendientes, reglas, guía para grabar, calculadora), la ayuda (feedback, soporte, invitar) y la
sesión (cerrar sesión, eliminar cuenta), más la versión de la app al pie.

Alcance de producto: «Ajustes igual que hoy, **más Hits ocultos**» (P18). ~~El Figma no dibuja Hits ocultos en
ningún sitio~~ → **superado**: el Figma del 2026-11-28 los dibuja como **Hits archivados** (Ajustes · Flujo 09,
SET-N09; hecho en F15.4). SET-14.1 queda como histórico.

El Figma no dibuja opción de **tema** (la app seguía el del sistema; todos los componentes del DS tienen variante
Light/Dark). **Ampliado** (A5, José 2026-11-30, F15.25): fila «Apariencia» en Cuenta, bajo Sistema de medida, con la
hoja «Elige la apariencia» (Sistema por defecto · Claro · Oscuro), guardada en el móvil. Diseño **provisional** (A26)
con la fila y la hoja de Option Row de SET-04.1, pendiente de diseño (STATUS «Para diseño»). No aparece nada de **notificaciones** en Ajustes (fuera de la
4.0, C22). El índice del área anuncia un flujo «13 · Invitado y sin conexión» que **no existe** en Scope (y no hay
modo invitado, P3): ver Preguntas.

```mermaid
flowchart LR
  P[Mi perfil] -->|engranaje| S[SET-00.1 Ajustes]
  P -->|lápiz| E[SET-01.1 Editar perfil]
  S --> E
  E --> E2[SET-01.2 Hoja Foto principal] --> E3[SET-01.3 Galería / cámara]
  E --> E4[SET-01.4 Hoja Añadir red social]
  E -->|atrás con cambios| E5[SET-01.5 ¿Salir sin guardar?]
  E -->|Guardar cambios OK| P
  S -->|Idioma| L[SET-03.1 Diálogo Cambia el idioma] -->|Continuar| SYS[Idioma de la app del sistema]
  S -->|Sistema de medida| M1[SET-04.1 Hoja] --> M2[SET-04.2 Diálogo]
  S --> PR[SET-02.1 Privacidad] --> PP[SET-02.2 Política] & TC[SET-02.3 Términos]
  S --> HP[SET-05.1 Hits pendientes] --> V[SET-05.2 Vídeo] & D[SET-05.3 ¿Borrar?]
  UP[Subir Hit: aviso Tienes N Hits sin subir] --> HP
  S --> R[SET-06.1 Reglas] --> R2[06.2 Normas] & R3[06.3 Errores] & R4[06.4 Consejos]
  S --> G[SET-07.1 Guía] --> G2[SET-07.2 Ejercicio]
  S --> C[SET-08.1 Calculadora]
  S --> F[SET-10.1 Hoja Feedback]
  S --> SU[SET-09.1 Hoja Soporte] -->|Consultar las reglas| R
  S --> I[SET-11.1 Hoja Compartir app]
  S --> LO[SET-12.1 ¿Cerrar sesión?] -->|Cerrar sesión| A[Pantalla de acceso]
  S --> DE[SET-13.1 ¿Eliminar cuenta?] -->|Eliminar OK| A
  S --> AR[SET-N09 Hits archivados] --> ARM[Menú · Hit: Mostrar en el perfil / Eliminar]
  E -->|Hacer una foto, cámara denegada| CP[SET-N01.7 Permiso de cámara]
```

## Numeración del Figma del 2026-11-28

El Figma nuevo renumera los flujos de Ajustes. **Los ids de esta spec no cambian** (los citan tareas, STATUS, tests y
comentarios del código); los flujos que no existían llevan el prefijo `SET-N` y el número nuevo del Figma.

| Figma 2026-11-28 | Id en esta spec | Hecho en |
|---|---|---|
| 01 · Añadir tu foto (01.1–01.8) | SET-01.2, SET-01.3 + SET-N01 (01.7 permiso, 01.8 error) | F8.2, F15.9 |
| 02 · Eliminar tu foto (02.1–02.6) | SET-N02 | F15.15 |
| 03 · Editar tu perfil | SET-01.1, SET-01.5 | F8.2, F13.1, F15.9 |
| 04 · Redes sociales (04.1–04.8) | SET-01.4 + SET-N04 | F8.2, F13.1, F15.9 |
| 05 · Privacidad y seguridad | SET-02.x | — |
| 06 · Cambiar idioma | SET-03.1 | — |
| 07 · Cambiar el sistema de medida | SET-04.x | — |
| 08 · Hits pendientes | SET-05.x | — |
| 09 · Hits archivados (09.1–09.5) | SET-N09 (sustituye a SET-14.1) | F15.4 |
| 10 · Ver las reglas de HitBosss | SET-06.x | — |
| 11 · Guía para grabar un Hit | SET-07.x | — |
| 12 · Usar la calculadora de HitPoints | SET-08.1 | F8.3c, F15.11 (D5) |
| 13 · Soporte y ayuda | SET-09.1 | — |
| 14 · Feedback y comunidad | SET-10.1 | — |
| 15 · Invitar amigos | SET-11.1 | F15.2 (logos) |
| 16 · Cerrar sesión | SET-12.1 | — |
| 17 · Eliminar cuenta | SET-13.1 | — |

## Inventario

Los ids usan la numeración de las **carpetas** (Flujo 01–13). El índice del área numera distinto (01 Editar perfil,
02 Reglas, 03 Guía, 04 Calculadora, 05 Feedback, 06 Privacidad, 07 Soporte, 08 Idioma, 09 Invitar, 10 Cerrar sesión,
11 Eliminar cuenta, 12 Sistema de medida, 13 Invitado y sin conexión) y no lista Hits pendientes.

| Id | Pantalla | PDF · teselas | Estados dibujados |
|---|---|---|---|
| SET-00.1 | Ajustes (pantalla principal) | Perfil/F04 r0c1, r1c1 (marco x 1030, y 264–1335); repetida como inicio en todos los flujos de Ajustes (r0c0, r1c0) | Happy path; con scroll (F12/F13 r0c0); con diálogo encima; con toast de error (F13) |
| SET-01.1 | Editar perfil (formulario) | Ajustes/F01 r0c1–r1c7 (marcos x 1030, 2560, 3580, 4600, 5620, 6130) | Happy path; foto nueva elegida; red añadida (campo vacío con foco); scroll al guardar; Validación; Error |
| SET-01.2 | Hoja «Foto principal» | F01 r0c1, r1c1 (x 1540) | Happy path |
| SET-01.3 | Galería (elegir foto) | F01 r0c2, r1c2 (x 2050) | Happy path |
| SET-01.4 | Hoja «Añadir red social» | F01 r0c3, r1c3 (x 3070) | Happy path (redes ya añadidas marcadas) |
| SET-01.5 | Diálogo «¿Salir sin guardar?» | F01 r0c4, r1c4 (x 4090) | Happy path |
| SET-02.1 | Privacidad y seguridad (índice) | Ajustes/F02 r0c1, r1c1 (x 1030) | Happy path |
| SET-02.2 | Política de privacidad | F02 r0c1, r1c1 (x 1540) | Happy path |
| SET-02.3 | Términos y condiciones de uso | F02 r0c2, r1c2 (x 2050) | Happy path |
| SET-03.1 | Diálogo «Cambia el idioma» | Ajustes/F03 r0c1, r1c1 (x 1030) | Happy path |
| SET-04.1 | Hoja «Elige sistema de medida» | Ajustes/F04 r0c1–r1c2 (x 1030 métrico marcado, x 1540 imperial marcado) | Happy path |
| SET-04.2 | Diálogo «¿Cambiar el sistema de medida?» | F04 r0c2, r1c2 (x 2050); resultado x 2560 (r0c3, r1c3) | Happy path |
| SET-05.1 | Hits pendientes (lista) | Ajustes/F05 r0c1, r1c1 (x 1030); vacío x 2560 (r0c2, r0c3) | Happy path; Sin Hits (vacío) |
| SET-05.2 | Vídeo de un Hit pendiente | F05 r0c1–r1c2 (x 1540) | Happy path |
| SET-05.3 | Diálogo «¿Borrar este Hit?» | F05 r0c2, r1c2 (x 2050) | Confirmación |
| SET-06.1 | Reglas de HitBosss (índice) | Ajustes/F06 r0c1, r1c1 (x 1030) | Happy path |
| SET-06.2 | Las 7 normas de la comunidad | F06 r0c1, r1c1 (x 1540) | Happy path |
| SET-06.3 | Los 7 errores que no debes cometer | F06 r0c2, r1c2 (x 2050) | Etiqueta «Error» (es la variante roja, no un estado de error) |
| SET-06.4 | Los 7 consejos para crecer | F06 r0c2, r0c3, r1c2 (x 2560) | Happy path |
| SET-07.1 | Guía para grabar un Hit (lista) | Ajustes/F07 r0c1, r1c1 (x 1030) | Happy path |
| SET-07.2 | Guía de un ejercicio | F07 r0c1–r2c2 (x 1540 Sentadilla, x 2050 Snatch) | Happy path |
| SET-08.1 | Calculadora de HitPoints | Ajustes/F08 r0c1–r1c3 (x 1030, 1540, 2050, 2560) | Inicial; escribiendo; resultado; Validación |
| SET-09.1 | Hoja «Soporte y ayuda» | Ajustes/F09 r0c1, r1c1 (x 1030) | Happy path |
| SET-10.1 | Hoja «Feedback y comunidad» | Ajustes/F10 r0c1, r1c1 (x 1030) | Happy path |
| SET-11.1 | Hoja «Compartir app» | Ajustes/F11 r0c1, r1c1 (x 1030) | Happy path |
| SET-12.1 | Diálogo «¿Quieres cerrar sesión?» | Ajustes/F12 r0c1, r1c1 (x 1030); destino x 1540 | Happy path |
| SET-13.1 | Diálogo «¿De verdad quieres eliminar tu cuenta?» + toast de error | Ajustes/F13 r0c1, r1c1 (x 1030); destino x 1540; error x 2050 (r0c2, r1c2) | Happy path; Error |
| SET-14.1 | Hits ocultos (**propuesta, sin Figma**) — **superada por SET-N09 (F15.4)** | — | — |
| SET-N01.7 | Permiso de cámara («Necesitamos tu cámara») | Figma 2026-11-28 · Ajustes · F01 · 01.7 (Novedades) | Error |
| SET-N01.8 | Error al guardar la foto | Ajustes · F01 · 01.8 | Error |
| SET-N02.1–02.6 | Eliminar tu foto (perfil con foto, Editar perfil con «Eliminar foto», foto eliminada, perfil sin foto, salir sin guardar, error) | Ajustes · F02 (Novedades) | Happy path; Confirmación; Error |
| SET-N04.1–04.8 | Redes sociales (sin redes, hoja, primera red, tres redes, máximo alcanzado, quitar una, perfil sin redes, perfil con 4) | Ajustes · Flujo 04 · Redes sociales | Happy path; Límite |
| SET-N09.1–09.5 | Hits archivados (fila en Ajustes, cuadrícula, menú, Toast, vacío) | Ajustes · F09 (Novedades) | Happy path; Vacío |

Total: 27 pantallas/estados del Figma de 2026-11-17 + 1 propuesta (superada) + los flujos nuevos del 2026-11-28
(SET-N01.7–01.8, N02, N04, N09: 21 marcos).

---

## Patrones comunes del área

- **Header**: DS `Header` tipo **Nav** (flecha atrás + título en mayúsculas, fuente display condensada), fondo
  `surface` blanco en claro; fijo arriba, el contenido hace scroll por debajo (F12/F13 r0c0 lo dibujan con scroll).
- **Fondo de pantalla**: `bg/subtle` (gris claro; #2B2B2B en oscuro) con tarjetas `bg/surface` (blancas; #1C1C1C en
  oscuro), en los dos temas (F15.39: lo que resuelven las variables del .fig; el oscuro no pasa al lienzo). La tarjeta
  de lista y sus filas (`List Item`) son del mismo `bg/surface`.
- **Tarjeta de lista** (Ajustes, Privacidad, Reglas, Guía, hojas de Soporte/Feedback): esquinas ≈16 pt, borde 1 pt
  sutil + sombra suave (elevación baja), margen lateral 16 pt. Dentro, DS `List Item`: alto 56 pt (≈70 pt con nota),
  icono 24 pt a 16 pt del borde, texto a 48 pt del borde, valor a la derecha (gris) y `chevron_forward` 20 pt con
  16 pt de margen derecho. Divisor 1 pt con 16 pt de margen **a ambos lados** (no alineado con el texto).
- **Cabecera de sección** («CUENTA», «COMPETIR»…): DS `Section Header` tipo Plain, texto pequeño en mayúsculas gris,
  12 pt por encima de su tarjeta y ≈24 pt por debajo de la tarjeta anterior.
- **Hojas** (bottom sheets): DS `Sheet Header` Android = asa + título en mayúsculas a la izquierda + «Cerrar»
  subrayado a la derecha. Fondo blanco, esquinas superiores redondeadas, scrim gris sobre la pantalla.
- **Diálogos**: DS `Dialog` Android. **Default** = sin icono, botones «Cancelar» (contorno) + confirmar (rojo de
  marca). **Destructive** = icono de alerta (círculo con «!», rojo-naranja) arriba a la izquierda + «Cancelar»
  (contorno) + botón destructivo rojo-naranja. Título en mayúsculas (display), mensaje gris.
- **Toast de error**: DS `Toast` Android = snackbar inferior, fondo invertido (negro), «firma slash» rojo-naranja a la
  izquierda, icono de alerta, texto blanco en dos líneas y acción en mayúsculas a la derecha («Reintentar»).
- **Iconos**: Material Symbols Sharp (relleno), según `Iconos · Equivalencias Android`.
- **Textos**: los literales de esta spec van sin las mayúsculas de estilo; el estilo las pone (p. ej. el string es
  «Cuenta» y se pinta «CUENTA»). Inglés: el Figma solo trae español (ver «Código Android actual» para fuentes de inglés).

---

## SET-00.1 — Ajustes

- **Referencia**: `Perfil/F04` tesela r0c1 (cabecera, CUENTA, COMPETIR) y r1c1 (COMUNIDAD Y AYUDA, SESIÓN, versión);
  marco x 1030–1420, y 264–≈1335 (marco largo: muestra todo el scroll). Repetida en `Ajustes/F01–F13` r0c0/r1c0
  (x 520). Zoom de medidas: `Perfil/F04` 1030,290 390×650 a escala 3.
- **Estructura** (de arriba abajo):
  1. `Header` Nav: atrás + «Ajustes». Sin acciones a la derecha. Sin tab bar en toda el área.
  2. `Section Header` «Cuenta» + tarjeta con 4 `List Item`:
     - `edit` · «Editar perfil» · nota «Foto, usuario, redes y datos personales» · chevron.
     - `language` · «Idioma» · valor «Español» · chevron.
     - `weight` · «Sistema de medida» · valor «Métrico» · chevron.
     - `lock` · «Privacidad y seguridad» · chevron.
  3. `Section Header` «Competir» + tarjeta con 4 `List Item` (**5 desde el Figma del 2026-11-28**, +56 px):
     - `history` · «Hits pendientes» · DS `Badge` Count rojo (16 pt, número blanco: «3») a la izquierda del chevron.
     - **Nuevo (F15.4)**: `archive` · «Hits archivados» · chevron, justo debajo de Hits pendientes y **siempre
       visible** (también sin archivados) → SET-N09.2.
     - `gavel` · «Reglas de HitBosss» · chevron.
     - `videocam` · «Guía para grabar un Hit» · chevron.
     - `calculate` · «Calculadora de HitPoints» · chevron.
  4. `Section Header` «Comunidad y ayuda» + tarjeta con 3 `List Item`:
     - `forum` · «Feedback y comunidad» · chevron.
     - `help` · «Soporte y ayuda» · chevron.
     - `person_add` · «Invita a tus amigos» · chevron.
  5. `Section Header` «Sesión» + tarjeta con 2 `List Item` **sin chevron**:
     - `logout` · «Cerrar sesión» (Default).
     - `delete` · «Eliminar cuenta» — `List Item` **Destructive** (icono y texto rojo-naranja).
  6. Pie centrado, texto pequeño gris en mayúsculas: «HitBosss · versión 2.4».
- **Textos**: los de arriba. Dinámicos: `HitBosss · versión {versionName}`; valor de Idioma = nombre del idioma
  actual de la app en su propio idioma («Español» / «English»); valor de Sistema de medida = «Métrico» / «Imperial»;
  badge = `{n}` Hits pendientes (DS Badge: máximo «99+»).
- **Estados**: solo happy path. El badge **desaparece** cuando no hay Hits pendientes (F05, nota). No hay carga,
  vacío ni sin conexión dibujados (el índice anunciaba «Invitado y sin conexión», no existe).
- **Interacción y navegación**: toda la fila es zona táctil. Editar perfil → SET-01.1; Idioma → SET-03.1;
  Sistema de medida → SET-04.1; Privacidad → SET-02.1; Hits pendientes → SET-05.1; Hits archivados → SET-N09.2; Reglas → SET-06.1; Guía →
  SET-07.1; Calculadora → SET-08.1; Feedback → SET-10.1; Soporte → SET-09.1; Invita → SET-11.1; Cerrar sesión →
  SET-12.1; Eliminar cuenta → SET-13.1. Atrás → Mi perfil. Al volver a la pantalla (onResume) se relee el número de
  Hits pendientes y el valor de Idioma (puede haber cambiado en el sistema).
- **Datos**: Idioma = local (idioma por app). Sistema de medida = `measurementSystem` del usuario
  (`GET /api/users/personalInformation/{uid}`), cacheado en local para no esperar a la red (iOS lo guarda en
  `UserPreferencesManager`). Badge = nº de Hits pendientes locales del usuario de la sesión (almacén local de
  `upload.md`). Versión = `BuildConfig.VERSION_NAME`.
- **Notas del Figma**: Perfil/F04 «Qué ocurre»: «Punto de partida: en Mi perfil, el usuario toca el icono de
  ajustes.» / «Se abre Ajustes; el recorrido continúa en las pantallas de la página Ajustes.» F04 (Ajustes) «Qué
  ocurre»: «Sistema de medida está en Cuenta, junto a Idioma.» F05: «Punto de partida: en Ajustes, el usuario toca
  «Hits pendientes», que muestra cuántos Hits hay sin subir.»
- **Android**: el Figma dibuja iPhone; Android usa los mismos `List Item` (la ficha dice «Android e iOS idénticos»).
  Atrás del sistema = flecha atrás.

---

## SET-01.1 — Editar perfil

- **Referencia**: `Ajustes/F01`. Entrada: r0c0 (perfil x 520, toque en el lápiz) → r0c1/r1c1 (formulario x 1030,
  marco largo y 264–≈1476). Foto nueva: r0c2/r1c2 (x 2560). Red añadida: r0c4/r1c4 (x 3580). Guardar: r0c5/r1c5
  (x 4600, formulario con scroll). Vuelta al perfil: r0c5/r1c5/r2c5 (x 5110). Validación: r0c6/r1c6 (x 5620).
  Error: r0c7/r1c7 (x 6130). Zoom: F01 3580,320 390×830 a escala 2,5.
- **Estructura** (todo en un único scroll; el botón Guardar va al final del contenido, **no** fijo abajo):
  1. `Header` Nav: atrás + «Editar perfil».
  2. `Section Header` Plain «Foto de perfil». Fila: `Avatar` circular 64 pt (foto actual; sin foto → placeholder
     «S» del DS) + bloque de texto «Tu foto» (cuerpo, negrita) / «Se muestra en tu perfil y en el ranking» (gris,
     2 líneas) + `Button` Secondary pequeño (contorno, ≈28 pt de alto) «Añadir foto» o «Cambiar foto» a la derecha.
     Con una foto **recién elegida** (sin guardar), el avatar lleva un anillo de 2 pt rojo de marca y el botón dice
     «Cambiar foto» (r0c3, r0c4).
  3. `Section Header` «Perfil». Etiqueta de campo «Nombre de usuario» (mayúsculas, gris oscuro) + `Text Field`
     (≈48 pt, esquinas ≈16 pt) con el nombre + helper «Es lo que verán los demás en tu perfil y en el ranking».
  4. `Section Header` «Redes sociales». Por cada red añadida: etiqueta con el nombre de la red («Instagram»,
     «TikTok», «Facebook», «X», «YouTube», «Strava») + `Text Field` con el usuario («@marcos_vidal») y icono final
     `close` (X). Debajo, `Button` Secondary a ancho completo (≈36 pt) con icono `add`: «Añadir red social», y el
     helper «Instagram, TikTok, Facebook, X, YouTube o Strava. Añade solo las que quieras mostrar.»
     Red recién añadida (r0c4): campo vacío **con foco** (borde 2 pt negro, DS Text Field Focused), placeholder
     «Tu usuario de Facebook» y X.
     > **Superado (F13.1, F15.9; Figma 2026-11-28 · Ajustes · Flujo 04)**: 9 redes (las 6 de arriba + Threads,
     > Snapchat y Telegram; sin WhatsApp, D3), **máximo 4**, contador «n de 4» en la cabecera de la sección, ayuda
     > «Puedes mostrar hasta 4 redes en tu perfil.» y, con 4, sin «Añadir red social» y con el aviso en línea. Ver
     > SET-N04.
  5. `Section Header` «Datos personales».
     - Etiqueta «Género» + DS `Segmented Control` (Segment, 2 ítems) «Hombre» / «Mujer»; seleccionado = relleno
       negro y texto blanco.
     - Etiqueta «Fecha de nacimiento» + `Text Field` de solo lectura con la fecha «14/03/1999».
     - Etiqueta «País» + campo desplegable (Text Field con icono final `keyboard_arrow_down`) «ES (España)».
  6. DS `Alert` Info (fondo azul claro, icono `info` negro): título «¿Buscas tu peso o tu altura?» y mensaje «Se
     actualizan desde Progreso › Físico, junto al resto de tus medidas.»
  7. `Button` Primary a ancho completo «Guardar cambios».
  - **No hay** nombre real, descripción, portada, peso, altura, sistema de medida ni ubicación (todo eso estaba en el
    editar perfil de hoy).
- **Textos**: «Editar perfil», «Foto de perfil», «Tu foto», «Se muestra en tu perfil y en el ranking», «Añadir
  foto», «Cambiar foto», «Perfil», «Nombre de usuario», «Es lo que verán los demás en tu perfil y en el ranking»,
  «Redes sociales», «Instagram», «TikTok», «Facebook», «X», «YouTube», «Strava», `Tu usuario de {red}`, «Añadir red
  social», «Instagram, TikTok, Facebook, X, YouTube o Strava. Añade solo las que quieras mostrar.», «Datos
  personales», «Género», «Hombre», «Mujer», «Fecha de nacimiento», «País», «¿Buscas tu peso o tu altura?», «Se
  actualizan desde Progreso › Físico, junto al resto de tus medidas.», «Guardar cambios».
  Validación (r0c6): la etiqueta aparece como «Usuario» y el error «Solo letras, números y guion bajo (3–20
  caracteres).» (ver Preguntas: la regla real es D14). El Figma del 2026-11-28 ya no dibuja esa regla. Error de guardado (r1c7): toast «No se han podido guardar
  los cambios» + acción «Reintentar».
  Dinámicos: fecha `dd/MM/yyyy` (en es); país `{CÓDIGO} ({nombre del país})` con el código en mayúsculas.
- **Estados**:
  - **Validación** (r0c6, «Validación»): `Text Field` en estado Error = borde rojo-naranja + texto de error con
    icono de alerta debajo, en lugar del helper.
  - **Error al guardar** (r0c7/r1c7, «Error»): los datos siguen en el formulario y aparece el Toast de error con
    «Reintentar» (reintenta el mismo guardado).
  - **Éxito** (r0c5, «Confirmación del guardado»): no se dibuja toast; se vuelve al perfil con la foto y las redes
    nuevas (x 5110).
  - No se dibuja carga inicial ni estado «guardando» (ver Android).
- **Interacción y navegación**:
  - Entrada desde el lápiz de la cabecera de Mi perfil (F01) y desde la fila «Editar perfil» de Ajustes.
  - «Añadir foto»/«Cambiar foto» → SET-01.2.
  - Tocar el campo de nombre de usuario → teclado. Validar formato al escribir y comprobar disponibilidad (ver Datos;
    el Figma no dibuja el estado «disponible», ver Preguntas).
  - X de una red → **quita la red entera** (campo y etiqueta), no solo vacía el texto. «Añadir red social» →
    SET-01.4.
  - Género: toque en el segmento. Fecha de nacimiento: abre el selector de fecha del sistema (como en Login F06:
    «La fecha de nacimiento se elige con el selector de fecha del sistema»). País: abre el selector de país (no
    dibujado aquí; ver Preguntas).
  - «Guardar cambios» → guarda; si va bien, vuelve al perfil. Si falla → Toast de error, se queda.
  - Atrás (flecha o gesto del sistema) **con cambios sin guardar** → SET-01.5. Sin cambios → vuelve directamente.
- **Datos**:
  - Carga: `GET /api/users/personalInformation/{uid}` (v1, sigue en la 4.0 por P18): `profilePic`, `username`,
    `gender` (`male`/`female`), `birthDate` (Unix s), `countryCode`, `socialNetworks[] {name, url, username}`.
  - Disponibilidad del nombre: `GET /api/v2/usernames/{username}/availability` → `{ available }`; formato no válido →
    `USERNAME_INVALID`. Tu nombre actual cuenta como disponible. Llamar solo si el formato local es válido y el
    nombre cambió, con debounce (≈400 ms).
  - Formato (D14, igual que la BBDD y las dos apps): `^[a-zA-Z0-9](?!.*[_.]{2})[a-zA-Z0-9._]{1,14}[a-zA-Z0-9]$`
    (3–16; letras, números, `.` y `_` en medio, sin dos seguidos). v1 **no** valida el formato al guardar: lo
    valida la app.
  - Guardar: `PATCH /api/users/{uid}/personal-info` multipart, solo lo que cambió: `username`, `gender`,
    `birthDate` (Unix s), `countryCode`, `socialNetworks` (JSON con la **lista completa** de redes
    `[{name, url, username}]`; el servidor borra las que no vengan) y la parte de fichero `profilePic`
    (`image/*`, **≤ 5 MB**: comprimir/redimensionar en el dispositivo). Nombre ocupado → 409 `USERNAME_TAKEN`
    («Username already exists»).
  - Nombres de red en el API: `instagram`, `tiktok`, `facebook`, `x` (existen hoy) y `youtube`, `strava` (**no
    existen** en el catálogo `social_network`: ver Huecos).
  - Al guardar bien: invalidar el perfil (`RefreshCoordinator.invalidateProfile()`) y la caché de imagen de la foto
    anterior (la clave S3 de la foto es siempre `users/{uid}/photos/profilePic.jpg`; v2 añade `?v=` a la URL).
- **Notas del Figma** (literales):
  - Descripción del flujo: «Desde el botón Editar perfil: foto de perfil, nombre de usuario, redes sociales
    (Instagram, TikTok, Facebook…) y datos personales. Peso y altura se editan desde Progreso. Si sales sin guardar,
    la app avisa.»
  - r2c0: «Arriba: compartir, editar perfil y ajustes.»
  - r1c1 «Qué ocurre»: «Foto, usuario, redes sociales y datos personales.» **Producto**: «El nombre de usuario es lo
    único que ven los demás: no hay nombre real. Peso y altura se editan desde Progreso.»
  - r1c2: «La foto elegida ya aparece en el formulario de edición.»
  - r1c4: «Aparece un campo nuevo para escribir la cuenta. La X la quita.»
  - r1c5: «Confirmación del guardado.» r2c5: «Vuelve al perfil con la nueva foto y tus redes.»
  - r1c6: «Borde y texto de error con icono, y la regla explicada debajo.»
  - r1c6 (Error): «Los cambios siguen en pantalla para no perderlos y se puede reintentar.»
- **Android**:
  - Atrás del sistema y gesto predictivo: interceptar con `BackHandler` cuando hay cambios → SET-01.5.
  - Teclado del nombre de usuario: texto sin autocorrección ni mayúscula inicial; redes igual.
  - Mientras guarda: botón en estado de carga (DS Button loading) y formulario bloqueado (no dibujado; evita doble
    envío).

## SET-01.2 — Hoja «Foto principal»

- **Referencia**: `Ajustes/F01` r0c1 (abajo), r1c1; marco x 1540. Zoom: F01 1540,820 400×320 escala 3.
- **Estructura**: scrim gris sobre SET-01.1; hoja con `Sheet Header` «Foto principal» + «Cerrar». Tarjeta con 3
  `List Item`: icono `image` · «Elegir de la galería» · chevron; icono `image` (en el Figma es el mismo icono; se
  propone `photo_camera`, que no está en la tabla de equivalencias del DS) · «Hacer una foto» · chevron; `delete` · «Eliminar foto» (Destructive, sin chevron).
- **Textos**: «Foto principal», «Cerrar», «Elegir de la galería», «Hacer una foto», «Eliminar foto».
- **Superado (Figma 2026-11-28, Petición 07)**: la hoja **ya no lleva «Eliminar foto»** (solo galería y cámara). Quitar la foto pasa a ser el enlace rojo «Eliminar foto» de Editar perfil
  (SET-N02, F15.15). Si se niega la cámara: SET-N01.7.
- **Interacción**: Elegir de la galería → SET-01.3. Hacer una foto → cámara del sistema. Eliminar foto → quita la
  foto en el formulario (avatar al placeholder «S»; se aplica al guardar). Cerrar / tocar el scrim / arrastrar →
  cierra.
- **Datos**: ver SET-01.1. Eliminar foto **no tiene endpoint hoy** (Huecos).
- **Notas del Figma**: «Galería o cámara.»
- **Android**: «Hacer una foto» = `ActivityResultContracts.TakePicture` con `FileProvider` (`res/xml/file_paths.xml`
  ya existe); si el manifest declara `CAMERA` (lo declara para grabar Hits), hay que pedir el permiso antes. Mostrar
  «Eliminar foto» solo si hay foto (propuesta).

## SET-01.3 — Galería

- **Referencia**: `Ajustes/F01` r0c2, r1c2; marco x 2050.
- **Estructura** (Figma): hoja alta con `Sheet Header` «Galería» + «Cerrar», rejilla de 3 columnas de miniaturas
  cuadradas (placeholders grises con icono `image`) y `Button` Primary a ancho completo «Subir foto».
- **Textos**: «Galería», «Cerrar», «Subir foto».
- **Interacción**: elegir una foto → «Subir foto» → vuelve a SET-01.1 con la foto en el avatar (anillo rojo,
  «Cambiar foto»). No sube nada hasta «Guardar cambios».
- **Notas del Figma**: r1c2 «En la galería el usuario elige la foto que quiere usar.»
- **Android**: usar el **Photo Picker del sistema** (`PickVisualMedia`, `ImageOnly`; sin permisos), no una rejilla
  propia (ver Preguntas). El Figma no dibuja recorte: hoy iOS tiene `CropImageView` y Android no.

## SET-01.4 — Hoja «Añadir red social»

- **Referencia**: `Ajustes/F01` r0c3, r1c3; marco x 3070.
- **Estructura**: scrim sobre SET-01.1; `Sheet Header` «Añadir red social» + «Cerrar»; lista de DS `Option Row`
  (una por red, en este orden: Instagram, TikTok, Facebook, X, YouTube, Strava). Las ya añadidas en estado
  **Selected** (fondo negro, texto blanco, check a la derecha) con nota «Ya añadida»; las demás en Default (fondo
  gris claro) con nota «Añadir tu cuenta». Nombre de la red en mayúsculas (estilo), nota debajo.
- **Textos**: «Añadir red social», «Cerrar», «Instagram», «TikTok», «Facebook», «X», «YouTube», «Strava», «Ya
  añadida», «Añadir tu cuenta».
- **Interacción**: tocar una red no añadida → cierra la hoja y añade su campo vacío con foco y teclado
  (r0c4: «Elige Facebook»). Tocar una ya añadida: no dibujado (propuesta: no hace nada).
- **Notas del Figma**: «Las redes ya añadidas aparecen marcadas.» **Desarrollo**: «Cada red es un campo
  independiente. Se pueden añadir varias (Instagram, TikTok, Facebook, X, YouTube, Strava) y quitar con la X.»
- **Al día (F13.1)**: la hoja lista las 9 redes del API (con scroll) y no se abre con 4 redes (SET-N04).

## SET-01.5 — Diálogo «¿Salir sin guardar?»

- **Referencia**: `Ajustes/F01` r0c4, r1c4; marco x 4090.
- **Estructura**: DS `Dialog` **Destructive** (icono de alerta) sobre SET-01.1 con scrim.
- **Textos**: título «¿Salir sin guardar?»; mensaje «Tienes cambios sin guardar. Si sales ahora, los perderás.»;
  botones «Cancelar» (contorno) y «No guardar» (destructivo).
- **Interacción**: Cancelar → cierra el diálogo y sigue editando. No guardar → descarta y vuelve atrás.
- **Notas del Figma**: «Si vuelves atrás sin guardar, la app avisa.»

---

## SET-02.1 — Privacidad y seguridad

- **Referencia**: `Ajustes/F02` r0c1, r1c1; marco x 1030.
- **Estructura**: `Header` Nav «Privacidad y seguridad»; texto de introducción gris; tarjeta con 2 `List Item` sin
  icono: «Política de privacidad» · chevron; «Términos y condiciones de uso» · chevron.
- **Textos**: «Privacidad y seguridad», «Consulta cómo tratamos tus datos y las condiciones de uso de HitBosss.»,
  «Política de privacidad», «Términos y condiciones de uso».
- **Interacción**: cada fila abre su documento (SET-02.2 / SET-02.3). **No contiene Hits ocultos** ni otras opciones.
- **Notas del Figma**: descripción del flujo «Política de privacidad y términos y condiciones de uso.» r1c1:
  «Documentos legales.»

## SET-02.2 — Política de privacidad

- **Referencia**: `Ajustes/F02` r0c1, r1c1; marco x 1540 (marco largo, y 264–≈1150).
- **Estructura**: `Header` Nav «Política de privacidad»; fondo blanco; título grande en display («Política de
  privacidad»); línea de fecha gris pequeña; párrafo de introducción; secciones numeradas con encabezado en display
  pequeño (mayúsculas) y párrafo gris. Solo lectura, scroll.
- **Textos** (literales del Figma, que es un **resumen**; ver Preguntas sobre el texto legal real):
  - «Política de privacidad» · «Fecha de entrada en vigor: pendiente de completar.»
  - «HitBosss («la App») recopila ciertos datos personales para ofrecer sus servicios, mejorar la experiencia de uso
    y cumplir sus obligaciones legales.»
  - «1. Responsable del tratamiento» — «Titular: Hitbosss Innovations, S.L. Dirección: Alfonso XIII n.º 7, 1.º A.
    Contacto: administracion@hitbosss.com»
  - «2. Finalidades del tratamiento» — «Crear y gestionar tu cuenta, mostrar tu perfil público, posicionarte en
    rankings y retos, mejorar la App mediante análisis de uso y enviarte comunicaciones del servicio.»
  - «3. Contenido público» — «El contenido que subes es público por defecto: nombre de usuario, foto de perfil,
    rendimiento y logros.»
  - «4. Base legal» — «Tu consentimiento, la ejecución del contrato de uso, el interés legítimo para mejorar el
    servicio y las obligaciones legales.»
  - «5. Servicios de terceros» — «Usamos Firebase para alojamiento, almacenamiento de imágenes y vídeos,
    autenticación y base de datos.»
  - «6. Conservación de los datos» — «Mientras tengas cuenta activa, hasta que solicites su eliminación o durante el
    tiempo que exija la ley.»
  - «7. Tus derechos» — «Acceso, rectificación, supresión, limitación, oposición, portabilidad y retirada del
    consentimiento. Puedes reclamar ante la AEPD.»
- **Interacción**: atrás → SET-02.1 (flecha «Atrás · Términos» del Figma: desde aquí se vuelve y se abren los
  términos).
- **Datos**: estático, localizado es/en.
- **Notas del Figma**: «Se muestra la política de privacidad; desde aquí se puede volver y abrir los términos y
  condiciones.»

## SET-02.3 — Términos y condiciones de uso

- **Referencia**: `Ajustes/F02` r0c2, r1c2; marco x 2050.
- **Estructura**: igual que SET-02.2 con `Header` Nav «Términos y condiciones de uso».
- **Textos** (resumen del Figma):
  - «Términos y condiciones de uso» · «Fecha de entrada en vigor: se completará en el lanzamiento oficial de la app.»
  - «Titular: HitBosss Innovations. Contacto: administracion@hitbosss.com»
  - «1. Aceptación de los términos» — «Al descargar, acceder o utilizar HitBosss aceptas quedar vinculado por estos
    Términos y Condiciones. Si no estás de acuerdo, no uses la App.»
  - «2. Objeto de la App» — «Seguimiento, competición y mejora del rendimiento en ejercicios de fuerza: registrar
    marcas, subir vídeos de tus levantamientos y competir con otros.»
  - «3. Registro y cuenta de usuario» — «Para usar la App necesitas una cuenta personal. Eres responsable de la
    veracidad de tus datos y de la confidencialidad de tu cuenta. El uso es personal e intransferible.»
  - «4. Uso aceptable» — «Debes respetar las Reglas de HitBosss. Las trampas, la manipulación de vídeos o el
    contenido ajeno pueden suponer la expulsión.»
- **Notas del Figma**: «Condiciones de uso de la app.»
- **Android**: estas dos pantallas son las mismas que abre el pie legal de Login («Al continuar aceptas las
  condiciones de uso y la política de privacidad», `login.md`): un solo componente de documento legal.

---

## SET-03.1 — Diálogo «Cambia el idioma»

- **Referencia**: `Ajustes/F03` r0c1, r1c1; marco x 1030.
- **Estructura**: DS `Dialog` **Default** (sin icono) sobre Ajustes con scrim.
- **Textos**: título «Cambia el idioma»; mensaje «Elige el idioma de HitBosss en la siguiente pantalla y vuelve a
  competir.»; botones «Cancelar» y «Continuar» (rojo de marca).
- **Interacción**: Cancelar → cierra. Continuar → abre los ajustes de idioma **de la app** en el sistema. El idioma
  no se elige dentro de la app. Al volver, la fila Idioma muestra el nuevo valor (la actividad se recrea al cambiar
  el idioma).
- **Datos**: local; idiomas soportados es y en (`res/xml/locales_config.xml`).
- **Notas del Figma**: «Aviso previo: “Continuar” abre el idioma del sistema.» **Desarrollo**: «El idioma se cambia
  en los ajustes del sistema, no dentro de la app.» Índice: «Aviso previo antes de abrir los ajustes de idioma del
  sistema.»
- **Android**: `Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", packageName, null))`, que
  **solo existe en Android 13+ (API 33)**. La app tiene `minSdk 26`: en Android 8–12 no hay pantalla de idioma por app
  en el sistema (hoy el código cae en la ficha de la app, que no permite cambiarlo). Ver Preguntas (propuesta: en
  < 33, hoja con `Option Row` «Español» / «English» y `AppCompatDelegate.setApplicationLocales`).

---

## SET-04.1 — Hoja «Elige sistema de medida»

- **Referencia**: `Ajustes/F04` r0c1/r1c1 (x 1030, métrico marcado) y r0c2/r1c2 (x 1540, imperial recién elegido).
- **Estructura**: scrim sobre Ajustes; `Sheet Header` «Elige sistema de medida» + «Cerrar»; 2 `Option Row`:
  «Sistema métrico» / nota «Kilos y centímetros»; «Sistema imperial» / nota «Libras, pies y pulgadas». El actual en
  Selected (negro, check).
- **Textos**: «Elige sistema de medida», «Cerrar», «Sistema métrico», «Kilos y centímetros», «Sistema imperial»,
  «Libras, pies y pulgadas».
- **Interacción**: tocar el otro sistema → queda marcado, se cierra la hoja y aparece SET-04.2. Tocar el ya activo →
  cierra sin diálogo (como iOS hoy).
- **Notas del Figma**: «Métrico (kg y cm) o imperial (lb, ft e in).» / «Con Imperial elegido, antes de aplicarlo la
  app pide confirmación.»

## SET-04.2 — Diálogo «¿Cambiar el sistema de medida?»

- **Referencia**: `Ajustes/F04` r0c2, r1c2 (x 2050); resultado r0c3, r1c3 (x 2560: la fila muestra «Imperial»).
- **Estructura**: DS `Dialog` **Default** (sin icono).
- **Textos**: título «¿Cambiar el sistema de medida?»; mensaje «Todas las unidades se actualizarán automáticamente.
  Puedes volver a cambiarlo cuando quieras.»; botones «Cancelar» y «Cambiar».
- **Interacción**: Cancelar → no cambia nada. Cambiar → aplica; la fila pasa a «Imperial» y toda la app muestra lb,
  ft e in.
- **Datos**: `PATCH /api/users/{uid}/personal-info` con `measurementSystem=imperial|metric` (y `unit` con el mismo
  valor, como iOS). Aplicar en local al momento y **revertir** si falla (como iOS). Tras el cambio, las lecturas v2
  sin `unit` ya vienen en el sistema nuevo (D15): invalidar ranking, perfil y métricas (`RefreshCoordinator`).
- **Estados**: el error al guardar **no está dibujado** (iOS hoy: «There was a problem saving the measurement
  system…»). Propuesta: Toast de error con «Reintentar».
- **Notas del Figma**: «Diálogo de confirmación.» / «El valor pasa a Imperial y toda la app muestra lb, ft e in.»
  **Desarrollo**: «Todas las unidades de la app (peso corporal, altura y kilos levantados) se convierten
  automáticamente.» Descripción del flujo: «Desde Ajustes › Cuenta: pasar de sistema métrico a imperial. Todas las
  unidades de la app se convierten automáticamente.»

---

## SET-05.1 — Hits pendientes

Relación con la subida: son los Hits **locales** que no llegaron a publicarse (fallo de subida o de conexión, o
subida cancelada: «Subida cancelada · Tu Hit está en Hits pendientes», `Ranking/F09`). Producto: «Ningún Hit se
pierde: si algo falla queda guardado en Hits pendientes». El modelo local y el ciclo de subida están en
`upload.md`; aquí, la pantalla.

- **Referencia**: `Ajustes/F05` r0c1, r1c1 (x 1030); vacío r0c2/r0c3 (x 2560). Misma pantalla en `Ranking/F14`
  r0c1. Zoom: F05 1030,370 390×300 escala 3.
- **Estructura**:
  1. `Header` Nav «Hits pendientes».
  2. DS `Segmented Control` (Segment) con 3 ítems «Ranking» (seleccionado: píldora negra ≈114×32 pt, texto blanco),
     «Grupos», «Eventos» (texto gris). **Comunidad sale en la 4.0 (P2)**: ver Preguntas.
  3. Contador gris «3 Hits sin subir».
  4. Tarjeta blanca con una fila por Hit (≈65 pt): línea 1 «185 KG» en negrita + «Peso muerto»; línea 2 gris
     «Ranking · 22/10/2026»; a la derecha `Button` Primary pequeño «Subir» (≈62×26 pt, rojo) y icono `delete` negro
     24 pt (papelera). Divisor entre filas.
- **Textos**: «Hits pendientes», «Ranking», «Grupos», «Eventos», `{n} Hits sin subir`, `{peso} {UNIDAD}` + nombre
  del ejercicio, `{contexto} · {dd/MM/yyyy}`, «Subir».
- **Estados**:
  - **Sin Hits** (x 2560): DS `Empty State` con «fantasma» de Filas (3 filas discontinuas numeradas 1, 2, 3),
    título «No tienes Hits pendientes» y texto «Cuando un Hit no se pueda subir, aparecerá aquí para que lo subas más
    tarde.» El contador del badge de Ajustes desaparece.
  - Subiendo / error al subir desde aquí: no dibujado (ver Preguntas).
- **Interacción y navegación**:
  - Entrada: fila «Hits pendientes» de Ajustes, y el aviso «Tienes N Hits sin subir en Hits pendientes» de Subir Hit
    (acceso directo, mismo destino; al volver se regresa a Subir Hit). También el deeplink interno
    `hitbosss://savedhits`, que hoy abre la notificación «Error al subir HIT» (en la 4.0: «No se pudo subir tu Hit ·
    Lo tienes en Hits pendientes», `upload.md`).
  - Tocar la fila (fuera de los botones) → SET-05.2.
  - «Subir» → reintenta la subida de ese Hit con el mismo ciclo que Subir Hit (`upload.md`); al publicarse sale de la
    lista.
  - Papelera → SET-05.3.
- **Datos**: almacén local de Hits pendientes del usuario de la sesión (hoy `SavedHitStore`). Peso en la unidad con
  que se guardó; fecha = fecha guardada del Hit. «Subir» = `POST /api/v2/hits` con el **mismo `clientHitId`** (si el
  servidor lo caducó o canceló, lo reactiva: misma respuesta 200 con URL nueva) → `PUT` del vídeo → `POST
  /api/v2/hits/{hitId}/complete`.
- **Notas del Figma**: descripción: «Hits que no se pudieron subir. Se entra desde Ajustes («Hits pendientes») o desde
  el aviso de Subir Hit, que es un acceso directo a esta pantalla. Por cada Hit: subirlo, ver el vídeo o borrarlo.»
  r1c1 «Qué ocurre»: «Hits sin subir por contexto (Ranking, Grupos, Eventos). Cada Hit solo se puede subir o borrar
  con la papelera.» **Desarrollo**: «Esta pantalla también se abre desde el aviso «Tienes N Hits sin subir» de Subir
  Hit: es un acceso directo (deep link) a la misma pantalla.» r1c2: «Sin Hits pendientes aparece el estado vacío y el
  contador de Ajustes desaparece.» Ranking/F14 **Desarrollo**: «Mismo destino (deep link) que la fila «Hits
  pendientes» de Ajustes. Al volver, se regresa a Subir Hit.»

## SET-05.2 — Vídeo de un Hit pendiente

- **Referencia**: `Ajustes/F05` r0c1–r1c2; marco x 1540.
- **Estructura**: pantalla completa negra; arriba a la izquierda un botón circular blanco ≈36 pt (en el Figma vacío:
  es el botón de cerrar, usar `close`); en el centro botón de play circular blanco ≈54 pt con `play_arrow`; abajo a la
  izquierda «185 KG · Peso muerto» (blanco, negrita) y «Ranking · 22/10/2026» (blanco, pequeño).
- **Textos**: `{peso} {UNIDAD} · {ejercicio}`, `{contexto} · {dd/MM/yyyy}`.
- **Interacción**: play/pausa; cerrar o atrás → SET-05.1.
- **Datos**: el fichero de vídeo local del Hit pendiente.
- **Notas del Figma**: «Al tocar un Hit se reproduce su vídeo.»

## SET-05.3 — Diálogo «¿Borrar este Hit?»

- **Referencia**: `Ajustes/F05` r0c2, r1c2; marco x 2050.
- **Estructura**: DS `Dialog` **Destructive**.
- **Textos**: «¿Borrar este Hit?»; «Se eliminará de tu dispositivo y no podrás recuperarlo.»; «Cancelar» / «Borrar».
- **Interacción**: Borrar → elimina el Hit y su vídeo del dispositivo; la lista se actualiza (y el badge).
- **Datos**: local. Si ese Hit ya tenía `hitId` de un `POST /v2/hits` anterior, cancelar también en servidor con
  `DELETE /api/v2/hits/{hitId}?onlyPending=true` (ignorar `HIT_NOT_FOUND` / `RANK_HIT_NOT_PENDING`) — propuesta.
- **Notas del Figma**: «Borrar pide confirmación para no perder un Hit sin querer.»

---

## SET-06.1 — Reglas de HitBosss

- **Referencia**: `Ajustes/F06` r0c1, r1c1; marco x 1030.
- **Estructura**: `Header` Nav «Reglas de HitBosss»; texto de introducción gris; tarjeta con 3 `List Item` sin icono,
  con nota y chevron.
- **Textos**: «Reglas de HitBosss»; «Compite con honestidad, respeta a la comunidad y alcanza tu mejor versión.»;
  filas: «Las 7 normas de la comunidad» / «Cómo competir de forma justa»; «Los 7 errores que no debes cometer» /
  «Lo que tiene consecuencias»; «Los 7 consejos para crecer» / «Mejorar no es solo levantar más peso».
- **Interacción**: cada fila abre su bloque (SET-06.2, 06.3, 06.4). Las flechas «Siguiente bloque» del Figma
  encadenan los tres bloques en el flujo; no se dibuja ningún control para pasar de uno a otro (ver Preguntas).
- **Notas del Figma**: descripción: «Normas de la comunidad, errores que tienen consecuencias y consejos para
  crecer.» r1c1: «Tres bloques: normas, errores y consejos.»

## SET-06.2 / 06.3 / 06.4 — Bloques de reglas

- **Referencia**: `Ajustes/F06` x 1540 (normas, r0c1/r1c1), x 2050 (errores, r0c2/r1c2), x 2560 (consejos,
  r0c2/r0c3/r1c2).
- **Estructura** (igual en los tres): `Header` Nav «Reglas de HitBosss»; título grande display (puede ocupar 2
  líneas); subtítulo gris; tarjeta blanca con 7 filas separadas por divisor: a la izquierda un cuadrado ≈28 pt con
  esquinas ≈6 pt y el número (display); a la derecha título en negrita (hasta 2 líneas) y texto gris.
  - Normas y consejos: cuadrado gris claro con número negro.
  - **Errores**: cuadrado rojo-naranja claro con número rojo-naranja (variante de error del DS).
- **Textos**:
  - **SET-06.2** título «Las 7 normas de la comunidad»; subtítulo «Compite con honestidad, respeta a la comunidad y
    alcanza tu mejor versión.»
    1. «No mientas con los pesos» — «La transparencia es clave. Sé honesto con los kilos que levantas.»
    2. «Técnica correcta siempre» — «Sigue los estándares de los tutoriales para validar tu levantamiento.»
    3. «Sube los Hits en el ejercicio correspondiente» — «Registra cada levantamiento en su categoría correcta.»
    4. «No edites ni manipules los vídeos» — «Los vídeos deben grabarse y subirse desde la app, sin modificaciones.»
    5. «No hagas trampas» — «Si intentas engañar, te penalizamos.»
    6. «Evita contenido inapropiado o engañoso» — «Nada ofensivo, manipulado o ajeno a la app. Usa el sistema de
       reportes con responsabilidad.»
    7. «Participa con responsabilidad» — «Asegúrate de estar en condiciones óptimas para levantar.»
  - **SET-06.3** título «Los 7 errores que no debes cometer»; subtítulo «Queremos una comunidad que sea justa y
    respetuosa.»
    1. «No reportes sin motivo» — «Un reporte falso puede traerte sanciones o restricciones.»
    2. «Si mientes con los pesos o la técnica, hay consecuencias» — «Puedes salir del ranking o quedar vetado.»
    3. «Si manipulas vídeos o datos, te expulsamos» — «Tolerancia cero con las alteraciones.»
    4. «Nada de burlas ni faltas de respeto» — «Esto es una comunidad de apoyo, no de juicio.»
    5. «No subas contenido ajeno o robado» — «Cada Hit tiene que ser tuyo. Si no lo es, te sancionamos.»
    6. «No manipules el sistema de clasificación» — «Si registras Hits en categorías erróneas, perderás tu puesto.»
    7. «Si abusas, te vetamos para siempre» — «Respetar las normas es lo que te mantiene compitiendo.»
  - **SET-06.4** título «Los 7 consejos para crecer»; subtítulo «Mejorar no es solo levantar más peso.»
    1. «Acude a un entrenador profesional» — «Te ayudará a evitar lesiones y mejorar tu progreso.»
    2. «Domina la técnica antes de subir peso» — «Un levantamiento limpio vale más que uno mal hecho.»
    3. «Calienta antes de tu intento máximo» — «Haz series progresivas para preparar cuerpo y mente.»
    4. «Escucha a tu cuerpo» — «Si hay dolor o molestias, descansa.»
    5. «La constancia es clave» — «Sé paciente, sigue un plan y descansa bien.»
    6. «Usa equipamiento adecuado» — «Rodilleras, cinturón, muñequeras… Seguridad ante todo.»
    7. «Disfruta el proceso y la comunidad» — «Aprende, comparte y crece con otros atletas.»
- **Datos**: estático es/en. El texto es **nuevo** (sin emojis, otra redacción) respecto al de hoy.
- **Notas del Figma**: «Las 7 normas de la comunidad.» / «Los 7 errores que tienen consecuencias.» / «Los 7 consejos
  para crecer.»

---

## SET-07.1 — Guía para grabar un Hit

- **Referencia**: `Ajustes/F07` r0c1, r1c1; marco x 1030.
- **Estructura**: `Header` Nav «Guía para grabar un Hit»; introducción gris; por modalidad, `Section Header` y
  tarjeta de `List Item` sin icono con chevron:
  - «PowerHit»: «Sentadilla», «Press banca», «Peso muerto», «Peso muerto sumo».
  - «CrossHit»: «Snatch», «Clean», «Clean & Jerk».
  - «StreetHit»: «Dominada», «Muscle-up», «Fondo» (**StreetHit queda fuera de la 4.0** según el plan: ver Preguntas).
- **Textos**: «Guía para grabar un Hit»; «Elige un ejercicio para ver la técnica válida, cómo grabarlo y los umbrales
  de cada nivel.»; los nombres de modalidad y ejercicio de arriba (en `text.md` las modalidades ya vienen en
  mayúsculas: «POWERHIT», «CROSSHIT», «STREETHIT»).
- **Interacción**: tocar un ejercicio → SET-07.2 de ese ejercicio. No hay entradas «Official» (hoy sí existen con
  los umbrales del total).
- **Notas del Figma**: descripción: «Por ejercicio: técnica válida para el 1RM, cómo grabarlo y umbrales de cada
  nivel.» r1c1: «Ejercicios por modalidad.»

## SET-07.2 — Guía de un ejercicio

- **Referencia**: `Ajustes/F07` x 1540 (Sentadilla: r0c1, r1c1, r2c1) y x 2050 (Snatch: r0c2, r1c2, r2c2); marcos
  largos (y 264–≈1560). Zoom: F07 1540,360 390×520 y 1540,1380 390×420 a escala 2.
- **Estructura** (fondo blanco, márgenes 16 pt):
  1. `Header` Nav con el nombre del ejercicio («Sentadilla»).
  2. Overline rojo de marca con la modalidad («PowerHit» / «CrossHit»), título display grande con el ejercicio y
     descripción gris (3–4 líneas).
  3. Tarjeta de vídeo 16:9 (358×≈200 pt, esquinas ≈12 pt, fondo negro) con botón circular rojo de 48 pt con
     `play_arrow` blanco y debajo «Vídeo tutorial» (blanco, mayúsculas).
  4. DS `Alert` Info: «Criterios obligatorios» / «Son necesarios para validar tu repetición como 1RM oficial en
     HitBosss.»
  5. `Section Header` con línea «Técnica del ejercicio (1RM)» + lista de viñetas (punto rojo de marca).
  6. `Section Header` con línea «Cómo grabar el ejercicio» + viñetas.
  7. `Section Header` con línea «Umbrales» + `Segmented Control` «Masculino» / «Femenino» + nota gris «Peso
     corporal de referencia: 80 KG · Actualizado el 03/12/25» + tabla (tarjeta con borde, esquinas ≈12 pt): cabecera
     gris «Nivel» · «KG» · «HitPoints»; 5 filas de ≈45 pt: «Principiante», «Novato», «Intermedio», «Avanzado», «Élite»
     (nivel en gris, mayúsculas) y rangos en negrita display alineados a la derecha («0 – 59», «170+»).
- **Textos** del Figma (solo se dibujan dos ejercicios):
  - Sentadilla — descripción: «La base de la fuerza del tren inferior. Trabaja sobre todo cuádriceps y glúteos, y
    también activa isquios y core. Mide tu potencia, tu movilidad y tu control.» Técnica: «Profundidad obligatoria:
    la cadera debe romper el paralelo.» · «Extensión completa al subir: rodillas y caderas bloqueadas en la posición
    final.» · «Pies totalmente apoyados durante todo el movimiento.» · «Barra sobre los trapecios o deltoides
    posteriores. Nunca en el cuello.» · «Rodillas ligeramente abiertas, siguiendo la línea de los pies.» · «Agarre
    firme y cerrado. Sin ayuda externa: una única repetición máxima (1RM).»
  - Snatch — descripción: «Levantamiento olímpico en el que la barra se eleva del suelo hasta el bloqueo de brazos
    por encima de la cabeza en un solo movimiento. Evalúa potencia explosiva, movilidad y coordinación.» Técnica:
    «Posición inicial: la barra parte del suelo, pies a la anchura de las caderas y agarre amplio.» · «Levantamiento
    continuo, con la barra siempre cerca del cuerpo.» · «Triple extensión de caderas, rodillas y tobillos para
    impulsar la barra.» · «Recepción por encima de la cabeza con los brazos completamente extendidos.» · «Controla la
    barra y mantén el equilibrio en posición overhead.» · «Finaliza de pie con caderas y rodillas bloqueadas.»
  - Cómo grabar (igual en los dos): «Muestra los discos uno a uno (mismo lado, separados y con sonido).» · «Enseña el
    peso grabado en el extremo de la barra.» · «Graba desde un ángulo diagonal donde se vea la profundidad, la
    colocación de la barra y el rango completo.»
  - Umbrales dibujados, masculino: Sentadilla KG 0 – 59 / 60 – 99 / 100 – 139 / 140 – 169 / 170+ y HitPoints
    0 – 34 / 35 – 59 / 60 – 89 / 90 – 119 / 120+; Snatch KG 0 – 39 / 40 – 59 / 60 – 79 / 80 – 99 / 100+ y HitPoints
    0 – 30 / 31 – 45 / 46 – 60 / 61 – 71 / 72+. **Los HitPoints de Sentadilla del Figma son erróneos** (son la columna
    KG femenina): manda `TutorialThresholds.kt` (ver Preguntas).
  - Resto de ejercicios: el Figma no trae su texto; reutilizar el contenido de hoy (`TutorialData.kt` /
    `TutorialDataEn.kt`) repartido en descripción, técnica y cómo grabar (ver Preguntas).
- **Interacción**: tocar la tarjeta de vídeo → reproductor a pantalla completa con cerrar (como hoy). Segmented
  cambia la tabla entre masculino y femenino; por defecto, el género del usuario (propuesta; el Figma muestra
  Masculino).
- **Datos**: estático. Vídeo: `videoUrl` de `TutorialData` (S3 `…/video_tutoriales/*.mp4`; pasará por la CDN cuando
  exista, P20). Columna de peso según sistema de medida: «KG» con `weightKg` o «LB» con `weightLbs` de
  `TutorialThresholds`.
- **Notas del Figma**: r2c1 «Técnica válida para el 1RM, cómo grabarlo y umbrales de cada nivel.» **Producto**:
  «Explica qué cuenta como Hit válido antes de grabarlo.» r2c2: «Mismo formato para CrossHit.»
- **Android**: el aviso «Cómo grabar tu Hit» de Subir Hit (`upload.md`) es el candidato natural para abrir esta
  pantalla con el ejercicio elegido.

---

## SET-08.1 — Calculadora de HitPoints

- **Referencia**: `Ajustes/F08` r0c1–r1c3. Inicial x 1030; escribiendo x 1540 (teclado numérico); resultado x 2050;
  Validación x 2560. Zoom: F08 2050,360 390×470 a escala 2,5.
- **Estructura** (fondo blanco, márgenes 16 pt, sin botón de calcular):
  1. `Header` Nav «Calculadora de HitPoints».
  2. Tarjeta de resultado 358×≈178 pt, esquinas ≈24 pt, fondo negro con imagen a la derecha (brazo en tensión con luz
     roja, degradado a negro hacia la izquierda): arriba a la izquierda «Tus HitPoints» (pequeño, mayúsculas, gris
     claro); debajo el número en display blanco muy grande (≈96 pt); arriba a la derecha, solo con resultado, DS
     `Tag` oscuro con el nivel («Avanzado»). **D5 → F15.11** (hecho, deja B29): encima de la tarjeta, el selector de
     ejercicio de Subir Hit (`HbExerciseSelector` + hoja «Elige el ejercicio»), Sentadilla al entrar; el Tag sale de los
     umbrales de HitPoints de `LevelTable` (ejercicio + género del Segmented), como iOS. El Figma del 2026-11-28 sigue
     sin ejercicio (sin dibujo: «Para diseño» de STATUS).
  3. Etiqueta «Género» + `Segmented Control` «Hombre» / «Mujer».
  4. Dos bloques de entrada lado a lado (175×84 pt, esquinas ≈20 pt, fondo gris, 8 pt entre ellos): etiqueta
     «Peso corporal» / «Peso levantado» (mayúsculas, gris) y valor en display grande (≈34 pt) + unidad «KG» pequeña.
     - Con el interruptor encendido el bloque de peso corporal está **desactivado** (valor en gris, no editable).
     - Bloque con foco: borde 2 pt rojo de marca + cursor.
     - Bloque con error: borde rojo-naranja.
  5. Fila «Usar mi peso del perfil» + DS `Switch` (encendido por defecto, rojo de marca).
  6. Nota con icono `info` negro: «Puntuación justa: tiene en cuenta tu peso corporal y el peso que levantas. No hace
     falta elegir ejercicio.»
- **Textos**: «Calculadora de HitPoints», «Tus HitPoints», «Género», «Hombre», «Mujer», «Peso corporal», «Peso
  levantado», «KG», «Usar mi peso del perfil», «Puntuación justa: tiene en cuenta tu peso corporal y el peso que
  levantas. No hace falta elegir ejercicio.» (F15.11: sin la última frase, como iOS: «Puntuación justa: tiene en cuenta tu peso corporal y el peso que levantas.»), error «Introduce un peso entre 20 y 500 KG.» (F15.11: también para el peso levantado, como iOS); nivel con los nombres de
  nivel («Principiante», «Novato», «Intermedio», «Avanzado», «Élite»).
- **Estados**:
  - Inicial (x 1030): resultado «0» («0,00» desde F15.35: 2 decimales fijos, «76,00»), peso del perfil («60,45 KG») cargado y bloqueado, peso levantado «0» en gris.
  - Escribiendo (x 1540): teclado numérico; el resultado ya se actualiza («412», «Avanzado»).
  - Resultado (x 2050): teclado cerrado.
  - **Validación** (x 2560): interruptor apagado, peso corporal a mano fuera de rango («1200») → bloque con borde de
    error y, debajo, icono de alerta + «Introduce un peso entre 20 y 500 KG.» (rojo-naranja); el resultado vuelve a
    «0» («0,00» desde F15.35) sin etiqueta de nivel.
- **Interacción**: el marcador se recalcula a cada pulsación (sin botón). Apagar el interruptor desbloquea el peso
  corporal para escribirlo a mano; encenderlo vuelve a poner el del perfil. Tocar un bloque abre el teclado numérico.
- **Datos**:
  - Peso del perfil: `GET /api/users/personalInformation/{uid}` → `weight.value` (en la unidad del usuario; es el
    último peso, el mismo que usa el servidor para los HitPoints, P13). Sin peso guardado → interruptor apagado
    (propuesta).
  - Cálculo **local** con `WilksCalculator.calculate(bodyWeightKg, liftKg, gender)` (HitPoints = Wilks de hoy, P4);
    en imperial convertir lb → kg antes (÷ 2,20462), como hoy. Resultado con 2 decimales en el modelo.
  - Unidad mostrada: «KG» o «LB» según el sistema de medida.
- **Notas del Figma**: descripción: «Calcula tus HitPoints con tu peso del perfil (o a mano) y el peso levantado. El
  resultado se actualiza en directo.» r1c1: «Peso del perfil (60,45 KG); falta el peso levantado.» / «El marcador se
  actualiza al escribir; no hay botón de calcular.» r1c2: «412 HitPoints · nivel Avanzado.» r1c3: «Peso a mano
  (interruptor apagado) fuera de rango: se marca el bloque.»
- **Android**: el teclado dibujado (1 2 3 −, 4 5 6 espacio, 7 8 9 borrar, «,» 0 «.» y la tecla de acción roja) ya es
  el teclado numérico de Android: `KeyboardType.Decimal`, aceptar «,» y «.». El «412» del Figma es un valor de
  ejemplo: con 60,45 kg y 120 kg, hombre, el Wilks da 101,65.

---

## SET-09.1 — Hoja «Soporte y ayuda»

- **Referencia**: `Ajustes/F09` r0c1, r1c1; marco x 1030. Zoom: F09 1030,820 390×320 escala 2.
- **Estructura**: hoja sobre Ajustes; `Sheet Header` «Soporte y ayuda» + «Cerrar»; texto gris; tarjeta con 2
  `List Item`: `mail` · «Escribir al equipo de soporte» · nota «soporte@hitbosss.com» · chevron; `menu_book` ·
  «Consultar las reglas» · chevron.
- **Textos**: «Soporte y ayuda», «Cerrar», «¿Tienes algún problema con la app o con un Hit? Escríbenos y te
  responderemos lo antes posible.», «Escribir al equipo de soporte», «soporte@hitbosss.com», «Consultar las reglas».
- **Interacción**: escribir → app de correo (`ACTION_SENDTO` `mailto:`) a la dirección de soporte; consultar las
  reglas → cierra la hoja y abre SET-06.1.
- **Notas del Figma**: descripción e índice: «Contactar con soporte o consultar las reglas.»
- **Android**: si no hay app de correo, copiar la dirección y avisarlo (hoy iOS muestra «To contact support, add an
  account in the Mail app or write to us at …»; no dibujado).

## SET-10.1 — Hoja «Feedback y comunidad»

- **Referencia**: `Ajustes/F10` r0c1, r1c1; marco x 1030.
- **Estructura**: `Sheet Header` «Feedback y comunidad» + «Cerrar»; texto gris; tarjeta con 2 `List Item`: `mail` ·
  «Correo electrónico» · chevron; `send` · «Mensaje de Instagram» · chevron.
- **Textos**: «Feedback y comunidad», «Cerrar», «¿Cómo prefieres escribirnos? Cuéntanos lo que quieras, estamos
  deseando leerte.», «Correo electrónico», «Mensaje de Instagram».
- **Interacción**: correo → `mailto:` a la dirección de feedback (hoy `feedback@hitbosss.com`; el Figma no la
  muestra); Instagram → abrir un mensaje directo a la cuenta de HitBosss (`https://ig.me/m/{cuenta}`, abre la app de
  Instagram o el navegador). La cuenta no está en el Figma (Preguntas).
- **Notas del Figma**: «Escribir al equipo por correo o por Instagram.»

## SET-11.1 — Hoja «Compartir app»

- **Referencia**: `Ajustes/F11` r0c1, r1c1; marco x 1030. Zoom: F11 1030,820 390×320 escala 3.
- **Estructura**: `Sheet Header` «Compartir app» + «Cerrar»; texto gris; fila de 6 accesos (círculo gris claro
  ≈48 pt con las iniciales «WA», «IG», «FB», «TT», «X», «@» como marcador de icono — **F15.2**: DS «Botón red
  social» M Según tema con el logo de cada red; correo = «@» de texto, como el Figma —, y debajo la etiqueta en
  mayúsculas gris): «WhatsApp», «Instagram», «Facebook», «TikTok», «X», «Correo»; debajo, campo con borde y esquinas
  ≈12 pt con el enlace «hitbosss.app/invita/thereal-jg» y botón negro pequeño «Copiar» a la derecha.
- **Textos**: «Compartir app», «Cerrar», «Comparte la app y compite con tus amigos en el ranking.», «WhatsApp»,
  «Instagram», «Facebook», «TikTok», «X», «Correo», `hitbosss.app/invita/{…}`, «Copiar». El mensaje que acompaña
  al enlace no está en el Figma (hoy: «Únete a nuestra comunidad en HitBoss y compite en el ranking. Descarga la app
  aquí: …»).
- **Interacción**: cada acceso comparte el mensaje + enlace por esa app; «Copiar» copia el enlace al portapapeles
  (en Compartir perfil, el botón pasa a «Enlace copiado» con check y háptica de éxito: misma conducta propuesta).
- **Datos**: enlace no definido en el API (Huecos).
- **Notas del Figma**: «Redes, mensajería o copiar el enlace.» Índice: «Compartir la app por redes, mensajería o
  enlace.»
- **Android**: `Intent.ACTION_SEND` (`text/plain`) dirigido al paquete de cada app (`com.whatsapp`,
  `com.instagram.android`, `com.facebook.katana`, `com.zhiliaoapp.musically`, `com.twitter.android`) y
  `ACTION_SENDTO mailto:` para Correo; si la app no está instalada, abrir el selector del sistema
  (`Intent.createChooser`). Facebook, Instagram y TikTok no admiten texto precargado (solo enlace o nada). Los
  iconos de marca (badges autocontenidos) faltan para WhatsApp y correo.

---

## SET-12.1 — Diálogo «¿Quieres cerrar sesión?»

- **Referencia**: `Ajustes/F12` r0c1, r1c1 (x 1030); destino r0c1/r1c1 (x 1540: pantalla de acceso con «Crear
  cuenta» / «Iniciar sesión» y el pie legal).
- **Estructura**: DS `Dialog` **Default** (sin icono) sobre Ajustes (con scroll hasta Sesión).
- **Textos**: «¿Quieres cerrar sesión?»; «Si mantienes tu sesión iniciada, podrás consultar el ranking más rápido.»;
  «Cancelar» / «Cerrar sesión» (rojo de marca).
- **Interacción**: Cerrar sesión → cierra la sesión y va a la pantalla de acceso (`login.md`) **vaciando la pila**
  (no se puede volver atrás).
- **Datos**: Firebase `signOut()` (y limpiar la credencial de Google con Credential Manager). En local: vaciar
  cachés en memoria y de usuario (perfil, ranking, sistema de medida). Los Hits pendientes se guardan por usuario y
  **se conservan** (iOS hace lo mismo). No hay endpoint.
- **Estados**: error al cerrar sesión no dibujado (iOS hoy: «We couldn't sign you out. Please try again.»).
- **Notas del Figma**: «Punto de partida: en Ajustes, el usuario toca «Cerrar sesión».» / «Aviso de confirmación
  antes de cerrar la sesión.» / «Vuelve a la pantalla de acceso.» Índice: «Confirmación y vuelta a la pantalla de
  acceso.»

## SET-13.1 — Diálogo «¿De verdad quieres eliminar tu cuenta?»

- **Referencia**: `Ajustes/F13` r0c1, r1c1 (x 1030); destino x 1540 (pantalla de acceso); Error r0c2, r1c2 (x 2050).
  Zoom del toast: F13 2050,1030 410×70 escala 3.
- **Estructura**: DS `Dialog` **Destructive** (icono de alerta).
- **Textos**: «¿De verdad quieres eliminar tu cuenta?»; «Una vez eliminada no podrás recuperarla. Quizás prefieras
  darte un tiempo de descanso y cerrar sesión.»; «Cancelar» / «Eliminar». Error: Toast «No se ha podido eliminar la
  cuenta. Inténtalo más tarde» + «Reintentar».
- **Estados**:
  - Éxito → pantalla de acceso («Cuenta eliminada.»), vaciando la pila.
  - **Error** (x 2050): se queda en Ajustes, la cuenta sigue activa, Toast de error abajo sin bloquear la pantalla;
    «Reintentar» repite la eliminación sin volver a preguntar.
  - Cargando (mientras se borra): no dibujado (hoy la fila dice «Eliminando cuenta…»); propuesta: botón «Eliminar» en
    carga y pantalla bloqueada hasta la respuesta.
- **Datos**: `DELETE /api/users/delete/{uid}` (v1) → `{ success: true }`. El servidor borra las filas del usuario en
  la BBDD (grupos/eventos que creó se reasignan o borran), todo `users/{uid}/` en S3 y el usuario de Firebase Auth.
  La app, al acabar bien: borra **los Hits pendientes locales y sus vídeos** de ese usuario (iOS:
  `LocalHitsManager.deleteHits(for:)`; hoy Android no lo hace), hace `signOut()`, limpia cachés y preferencias del
  usuario y va al acceso.
- **Notas del Figma**: «Diálogo destructivo con aviso.» **Producto**: «Acción irreversible: siempre con confirmación
  y botón destructivo.» «Cuenta eliminada.» Error: «La cuenta sigue activa y se avisa sin bloquear la pantalla.»
  Índice: «Acción destructiva: diálogo con aviso y vuelta al acceso.»

---

## SET-14.1 — Hits ocultos (propuesta: no está en el Figma)

> **Sustituida (F15.4)** por **Ajustes · Flujo 09 «Hits archivados»** del Figma del 2026-11-28 (`figma-2026-11-28.md`
> §3d): fila «Hits archivados» en Competir bajo «Hits pendientes» (icono `archive`), cuadrícula de `HbHitThumbnail` con
> «N Hits archivados» y la explicación, «Menú · Hit» Mostrar en el perfil / Eliminar (los de Perfil · Flujos 11–13) y
> vacío «No tienes Hits archivados». D1: un archivado no cuenta en el ranking, así que la explicación es copy propio
> («Solo tú los ves. Mientras estén archivados, no cuentan en el ranking.») y la etiqueta siempre sale «Superado» (el
> API los da `beaten`). Código: `feature/settings/ArchivedHits*`. Lo de abajo queda como histórico.

P18 manda conservar «Hits ocultos» en Ajustes, pero el Figma no lo dibuja. Hasta que diseño lo resuelva, propuesta
mínima con componentes del DS (para no bloquear; **confirmar antes de programar**):

- Fila en «Competir», debajo de «Hits pendientes»: icono `visibility_off` (no está en la tabla de equivalencias del
  DS; la tabla solo trae `visibility`) · «Hits ocultos» · chevron (string de hoy
  `settings_hidden_hits`, que dice «HITs ocultos»).
- Pantalla con `Header` Nav «Hits ocultos» y una tarjeta de filas con el mismo patrón que SET-05.1: miniatura generada
  en el dispositivo desde `videoUrl` (C5), `{total} {UNIDAD}` + ejercicio, fecha de publicación; acciones «Mostrar»
  (`Button` Secondary pequeño) y papelera. Tocar la fila → Ver Hit (`upload.md`/HIT). Vacío: DS `Empty State`.
- Confirmaciones (textos de hoy): restaurar `hit_restore_confirm_title`/`_msg` (Dialog Default) y borrar
  `hit_delete_hidden_confirm_title`/`_msg` (Dialog Destructive).
- Datos: `GET /api/v2/hits/hidden?offset&limit&unit` → `{ items: HitSummary[], total, offset, limit }` (más reciente
  primero; paginar de 50 en 50). Mostrar → `PATCH /api/v2/hits/{hitId}/visibility` `{ "hidden": false }`. Borrar →
  `DELETE /api/v2/hits/{hitId}`. Después, invalidar perfil y ranking.

---

## Flujos nuevos del Figma del 2026-11-28

> Fuente: «Novedades para desarrollo» (Ajustes · F01, F02, F09; peticiones 05, 07 y 08) y la página Ajustes
> (Flujo 04 · Redes sociales, Android) del `.fig` del 2026-11-28. Sin PDF en `Scope-ref`: los textos salen del `.fig`
> (`figma-2026-11-28.md` §0). Las notas «Qué ocurre» van literales.

## SET-N01 — Añadir tu foto (Ajustes · Flujo 01)

Es el recorrido de SET-01.1 → SET-01.2 → SET-01.3 visto desde un perfil **sin foto**, con dos estados nuevos.
- **01.1–01.6** (ya en SET-01.x): «Sin foto, el perfil muestra tus iniciales.» · «Sin foto solo aparece «Añadir
  foto».» · «La hoja ofrece galería o cámara. No incluye eliminar.» · «El usuario elige la foto que quiere usar.» ·
  «La foto ya se ve en el formulario y aparecen «Cambiar foto» y «Eliminar foto».» · «Vuelve al perfil con la nueva
  foto.» «Eliminar foto»: SET-N02 (hecho en F15.15).
- **SET-N01.7 — Permiso de cámara** («Aparece si se niega la cámara al elegir «Hacer una foto».»). Textos: «Necesitamos
  tu cámara» · «Para hacerte la foto, HitBosss necesita acceso a la cámara. Puedes cambiarlo en Ajustes.» · «Dar
  permiso» / «Ahora no». **Hecho en F15.9** a pantalla completa con el Empty State «Permiso» (como el marco, no como
  diálogo aunque la petición 07 diga «diálogo»), con `paneTitle`; «Dar permiso» vuelve a pedir el permiso o, si el
  sistema ya no lo enseña, abre los ajustes de la app; al volver con permiso, la cámara se abre una sola vez. Sustituye
  al Toast `auth_profile_photo_camera_denied` de F8.2.
- **SET-N01.8 — Error al guardar** («La foto sigue en pantalla para no perderla y se puede reintentar.»): el Toast de
  error de SET-01.1 con «Reintentar» (ya estaba).

## SET-N02 — Eliminar tu foto (Ajustes · Flujo 02) — hecho (F15.15)

- **Qué dibuja**: 02.1 perfil con foto · 02.2 Editar perfil con foto: «Cambiar foto» y, debajo, el **enlace rojo
  «Eliminar foto»** (componente nuevo «Perfil / Fila de foto») · 02.3 foto eliminada: avatar con las iniciales y botón
  «Añadir foto» · 02.4 perfil sin foto · 02.5 «¿Salir sin guardar?» (SET-01.5) · 02.6 error al guardar con
  «Reintentar».
- **Notas**: «Con foto aparecen «Cambiar foto» y el enlace «Eliminar foto».» · «El avatar pasa a las iniciales y el
  botón a «Añadir foto».» · «El perfil vuelve a mostrar tus iniciales.» · «Si sales sin guardar, la app avisa. Con «No
  guardar» la foto se conserva.» · «El cambio sigue en pantalla y se puede reintentar.» Sin diálogo propio: se aplica
  con «Guardar cambios»; después las iniciales salen también en el ranking y en el cromo (petición 08).
- **Android (F15.15)**: Link S en `content/error` centrado bajo «Cambiar foto» a 4 (fila de 60, avatar y texto bajan 2
  para quedar centrados). Sale con foto guardada o recién elegida; al tocarlo, iniciales y «Añadir foto», y la foto
  nueva sin guardar se descarta. Al guardar, `removeProfilePic="true"` en el `PATCH personal-info` sin fichero (API
  F6.15) solo si había foto guardada; elegir otra foto después lo anula (las dos cosas a la vez son un 400).

## SET-N04 — Redes sociales (Ajustes · Flujo 04)

- **Pantallas**: 04.1 sin redes · 04.2 hoja «Añadir red social» (SET-01.4) · 04.3 primera red · 04.4 tres redes ·
  04.5 máximo alcanzado · 04.6 quitar una red · 04.7 perfil sin redes · 04.8 perfil con 4 redes.
- **Reglas del Figma**: 10 redes (Instagram, WhatsApp, Telegram, TikTok, X, Facebook, YouTube, Threads, Snapchat,
  Strava); contador «n de 4»; con 4 de 4 desaparece «Añadir red social» y sale un `Alert` en línea «Has llegado al
  máximo de 4 redes» · «Quita una para poder añadir otra.»; perfil sin redes: sin fila; con 4, caben en una fila.
- **Hecho (F13.1 + F15.9)**:
  - Las **9 redes del API** (D3: WhatsApp **no** es red social; solo sale en Compartir app). Nombres en el API:
    `instagram`, `tiktok`, `facebook`, `x`, `youtube`, `strava`, `threads`, `snapchat`, `telegram` (migración 0013).
  - Máximo 4 (`USER_SOCIALS_LIMIT` / `USER_SOCIALS_INVALID` → Toast sin «Reintentar»). Un campo vacío **cuenta** para
    el contador y el máximo.
  - Contador `{n} de 4`; ayuda sin redes «Añade hasta 4 redes para mostrarlas en tu perfil.», con alguna «Puedes
    mostrar hasta 4 redes en tu perfil.»; con 4, sin botón y con `HbAlert` (04.1/04.4/04.5).
  - Perfil (PRF-01 C1): `HbSocialNetworkButton` S Blanco por red (F15.2); sin redes, sin fila.
- **Superado**: el helper «Instagram, TikTok, Facebook, X, YouTube o Strava…» de SET-01.1 y la Pregunta 10 (límite).

## SET-N09 — Hits archivados (Ajustes · Flujo 09)

Sustituye a SET-14.1 (**F15.4**). Archivar un Hit se hace desde el perfil (`profile.md` PRF-N11).
- **SET-N09.1 Ajustes**: fila «Hits archivados» (`archive`) en Competir, «justo debajo de «Hits pendientes»»,
  siempre visible.
- **SET-N09.2 Hits archivados**: `Header` Nav «Hits archivados»; sobre el gris de Ajustes, el recuento «{n} Hits
  archivados» (plural) y la explicación; cuadrícula de 3 `HbHitThumbnail` del perfil (8 entre columnas, 16 entre filas)
  con su Tag de estado. Tocar → Ver Hit; mantener pulsada → «Menú · Hit». Paginación de 50 en 50 (A21) con Spinner al
  pie; cargando = Spinner; error = Empty State con «Reintentar».
  - Figma: «Solo tú los ves. Si alguno es tu mejor marca, sigue en el ranking.» y etiqueta En ranking/Superado.
  - **D1** (un archivado **no** cuenta en el ranking, como el API): copy propio «Solo tú los ves. Mientras estén
    archivados, no cuentan en el ranking.» y la etiqueta siempre «Superado» (el API los da `beaten`).
- **SET-N09.3 Menú del Hit**: «Mostrar en el perfil» (`unarchive`) · «Eliminar» (rojo); Eliminar con el Dialog de
  PRF-N13.
- **SET-N09.4**: «El Hit sale de la lista y vuelve a su sitio en tu perfil.» Toast «Hit visible en tu perfil».
- **SET-N09.5 Vacío**: Empty State Vacío «No tienes Hits archivados» · «Cuando archives un Hit desde tu perfil,
  aparecerá aquí. Solo tú los verás.»
- **Datos**: `GET /v2/hits/hidden?offset&limit&unit`; mostrar = `PATCH /v2/hits/{id}/visibility {hidden:false}`;
  eliminar = `DELETE /v2/hits/{id}`. Código: `feature/settings/ArchivedHits*` y `feature/hit/OwnHitActions*`.
- Sale de Privacidad (SET-02.1 vuelve a tener solo los dos documentos).

---

## Huecos frente al API

| # | Qué pinta el diseño | Qué falta | Propuesta |
|---|---|---|---|
| 1 | «Eliminar foto» (SET-01.2; en el Figma nuevo, SET-N02) | `PATCH personal-info` no permite quitar la foto (`profile_pic_url` solo se escribe al subir fichero). | Backend: aceptar `profilePic=null` (o `DELETE /api/users/{id}/profile-pic`) que ponga la columna a NULL y borre el objeto S3. Hasta entonces, ocultar «Eliminar foto». **D2 → API F6.15 (`removeProfilePic`) y F15.15.** |
| 2 | Quitar redes con la X (SET-01.1) | `upsertUserSocialNetworks` solo se ejecuta si el array tiene elementos: **enviar `[]` no borra nada**, así que no se puede quitar la última red. | Backend: tratar `socialNetworks: []` como «borrar todas». |
| 3 | YouTube y Strava | El catálogo `social_network` solo tiene `instagram`, `x`, `facebook`, `tiktok`, con FK desde `user_social_network`: guardar `youtube`/`strava` falla. | Migración con las dos filas (`base_url` incluida). Añadirlas también al enum de iOS y a los iconos de marca. **Resuelto** (migración 0013, F13.1: 9 redes). |
| 4 | Regla del nombre «3–20, letras, números y guion bajo» | D14 y la BBDD: 3–16, letras, números, `.` y `_`. El `PATCH` v1 no valida formato. | La app valida con D14 y usa `GET /v2/usernames/{u}/availability`; el texto del error, el de `USERNAME_INVALID` (§1 del contrato) o el que decida diseño. |
| 5 | Hits ocultos (P18) | El API v2 sí lo tiene (`GET /v2/hits/hidden`, `PATCH …/visibility`); lo que falta es el diseño. | ~~SET-14.1~~ → SET-N09 (F15.4). El Figma quiere que sigan en el ranking: D1 dice que no. |
| 6 | Enlace de invitación `hitbosss.app/invita/{…}` | No existe ninguna ruta de invitación ni código de referido; `hitbosss.app` solo está previsto para deeplinks (P17, `assetlinks.json`). | Decidir: enlace genérico a la web/tiendas (p. ej. `https://hitbosss.app`) o ruta `/invita/{username}` que redirija a la tienda. Sin backend, compartir el enlace de la tienda como hoy. |
| 7 | Nivel en la calculadora («Avanzado») sin elegir ejercicio | Los umbrales de nivel son por ejercicio (`TutorialThresholds`, `getLevels` por deporte); no hay tabla «sin ejercicio». | Producto define la tabla; mientras, no mostrar el `Tag` (B29). **D5 → F15.11**: selector de ejercicio, como iOS. |
| 8 | Hits pendientes por contexto (Grupos, Eventos) | v2 no tiene contextos (P2). | Solo «Ranking» (ver Preguntas). |
| 9 | Lista de Hits pendientes | Es local: si se reinstala la app o se cambia de móvil, se pierden (el servidor no lista pendientes y los caduca a los 14 días, P16). | Aceptado por diseño («Se eliminará de tu dispositivo…»). |
| 10 | Foto de perfil | Límite de 5 MB por imagen y solo `image/*`; hoy Android sube el fichero tal cual. | Redimensionar (p. ej. lado mayor 1080 px) y comprimir JPEG antes de subir. |
| 11 | Ubicación guardada | No se dibuja en Ajustes ni hay forma de borrarla (se guarda al usar «Cerca», P9, redondeada C18). | Nada en la 4.0; anotado por privacidad. |

## Preguntas y contradicciones del Figma

1. **Hits ocultos** (P18) no aparece en el Figma (ni fila, ni pantalla, ni acción de ocultar un Hit en Perfil/Ver
   Hit). ¿Se diseña o vale la propuesta SET-14.1? Si en la 4.0 no se puede ocultar un Hit, la lista solo tendría
   los ocultados desde las 3.x. → **Resuelta** por el Figma del 2026-11-28: Hits archivados (SET-N09, F15.4).
2. **Índice vs. carpetas**: el índice numera los flujos de otra forma, no incluye «Hits pendientes» y anuncia «13 ·
   Invitado y sin conexión» (2 pantallas) que no existe. Sin modo invitado (P3). ¿Cómo es Ajustes sin conexión
   (filas que necesitan red: guardar perfil, sistema de medida, eliminar cuenta)? Propuesta: Toast de error del DS.
3. **Hits pendientes con pestañas Ranking / Grupos / Eventos** (`Ajustes/F05` r0c1, `Ranking/F14` r0c1) contra P2
   (Comunidad sale). Propuesta: quitar el Segmented y el «Ranking ·» del subtítulo, o dejar solo «Ranking».
   Tampoco se dibuja el estado «subiendo» ni el error al subir desde la lista, ni el singular («1 Hit sin subir»).
4. **Nombre de usuario**: Editar perfil dice «Solo letras, números y guion bajo (3–20 caracteres).», Login F06 dice
   «Letras, números y guion bajo» con contador «0/25», y D14 permite 3–16 con `.` y `_`. ¿Qué texto y qué límite?
   En el marco de Validación la etiqueta cambia a «Usuario» (en el resto, «Nombre de usuario»): ¿errata?
5. **Disponibilidad del nombre** no está dibujada en Editar perfil. ¿Se reutilizan los estados de Login F06 («Nombre
   disponible» / «Ese nombre de usuario ya existe»)? ¿Y con 409 `USERNAME_TAKEN` al guardar?
6. **Botón de foto**: con foto ya puesta el primer marco dice «Añadir foto»; tras elegir otra, «Cambiar foto».
   Propuesta: «Añadir foto» sin foto, «Cambiar foto» con foto. «Hacer una foto» usa el mismo icono que la galería.
7. **Galería propia vs. Photo Picker**: el Figma dibuja una rejilla con «Subir foto». En Android se propone el Photo
   Picker del sistema. ¿Hay recorte (iOS lo tiene hoy)?
8. **«Guardar cambios»** se pinta siempre activo, también sin cambios. ¿Desactivado sin cambios o con errores (como
   hoy)? ¿Tras guardar desde la fila de Ajustes se vuelve a Ajustes o al perfil (el Figma solo dibuja la entrada
   desde el perfil)?
9. **Selector de país** y **de fecha** no están dibujados en Editar perfil. ¿Se usa el de Login F06 (rueda + buscador
   de países; selector de fecha del sistema)? ¿Límites de edad? (hoy Android solo deja 18–90 años, pero D18 tiene
   tramo subjunior ≤ 18).
10. **Redes**: ¿el «@» es un prefijo visual (se guarda sin él) o parte del valor? ¿Qué pasa al tocar una red «Ya
    añadida» en la hoja? Con las 6 añadidas, ¿se oculta «Añadir red social»? ¿Hay límite de longitud (hoy 30)? → **En parte resuelta**: máximo 4 redes y sin «Añadir red social» con 4
    (SET-N04, F13.1/F15.9).
11. **Textos legales**: el Figma trae un **resumen** con fechas «pendiente de completar» / «se completará en el
    lanzamiento» y dice que todo está en Firebase. El texto legal real (es/en) está en iOS
    `Legal+Localizable.xcstrings` (`privacyPolicyFullText`, `termsAndConditionFullText`, 12–14 secciones, «1 de
    septiembre de 2025»). Propuesta: maqueta del Figma con el texto legal completo. Confirmar.
12. **Reglas**: «Siguiente bloque» ¿es solo una anotación del flujo o debe haber un control para pasar al bloque
    siguiente (botón al final o deslizar)?
13. **Guía · StreetHit**: el plan deja StreetHit para después de la 4.0 y no hay contenido, umbrales ni vídeos de
    Dominada/Muscle-up/Fondo. ¿Se oculta la sección?
14. **Guía · umbrales**: los HitPoints masculinos de Sentadilla del Figma (0–34 … 120+) no coinciden con los de hoy
    (0–55, 56–75, 76–95, 96–110, 111+): son la columna KG femenina copiada. Se usa `TutorialThresholds.kt`. ¿Y el
    «Peso corporal de referencia: 80 KG · Actualizado el 03/12/25»: es igual para todos los ejercicios y para
    femenino? Los niveles se llaman «Intermedio» (hoy «Medio» en el texto del tutorial).
15. **Guía · textos**: el Figma reescribe Sentadilla y Snatch (descripción y técnica más cortas) y no da el resto.
    ¿Diseño/producto entrega los otros 5 o se adaptan los de hoy? Faltan también entradas «Official» (umbrales del
    total por deporte) que hoy existen: ¿se quitan? La tarjeta de vídeo es negra sin miniatura (hoy hay
    `tutorial_thumb_*.webp`).
16. **Calculadora**: el «412» es un valor de ejemplo (el Wilks real da 101,65). ¿Se muestra entero, con 1 decimal
    (como el ranking: «142,3 HP») o 2? → **2 decimales fijos (José, 2026-11-30, F15.35)**. ¿De qué tabla sale el nivel sin ejercicio? ¿Rango en imperial (20–500 kg ≈
    44–1102 lb)? ¿Validación del peso levantado? ¿El género por defecto es el del perfil? Falta el asset de la
    imagen del brazo.
17. **Soporte y feedback**: el Figma usa `soporte@hitbosss.com`; hoy se usan `help@hitbosss.com` (soporte) y
    `feedback@hitbosss.com`. ¿Direcciones finales? ¿Cuál es la cuenta de Instagram para «Mensaje de Instagram»?
18. **Invitar**: la fila dice «Invita a tus amigos», el índice «Invitar amigos» y la hoja «Compartir app». ¿Mensaje
    que acompaña al enlace? ¿Formato del enlace (`thereal-jg` lleva guion, que no vale como nombre de usuario)?
    Faltan iconos (los círculos llevan iniciales). → Iconos **resueltos** (F15.2, «Botón red social»).
19. **Idioma en Android 8–12** (`minSdk 26`): no existe la pantalla del sistema de idioma por app. ¿Se acepta un
    selector propio solo en esas versiones?
20. **Errores no dibujados**: cambio de sistema de medida, cerrar sesión, carga inicial de Editar perfil, estado
    «eliminando cuenta». Se propone el Toast de error del DS y estados de carga del DS.

## Código Android actual

Hoy, en `app/src/main/java/com/hitbosss/`:

| Fichero | Qué hay | En la 4.0 |
|---|---|---|
| `presentation/feature/settings/SettingsScreen.kt` / `SettingsViewModel.kt` | 6 tarjetas con iconos de colores y `HitPopup`s; logout, borrar cuenta, `sendMail`, `openAppLanguageSettings`, compartir con texto + Play Store. | **UI se rehace** (SET-00.1 y hojas/diálogos del DS). Se reutiliza la lógica de logout/borrado (añadir: borrar Hits pendientes locales tras eliminar cuenta, Toast con «Reintentar»), `openAppLanguageSettings` (añadir el caso < API 33) y los intents de correo. Nuevo: fila y hoja de sistema de medida (Android no la tiene hoy; iOS sí: `MeasurementSystemSheet`), badge de pendientes, versión. |
| `settings/EditProfileScreen.kt` / `EditProfileViewModel.kt` | Nombre real, usuario, descripción, 4 redes, género, fecha, país, sistema de medida, peso, altura, foto y portada. | **UI se rehace.** Se quitan nombre real, descripción, portada, sistema de medida, peso y altura. Se reutiliza: carga con `getPersonalInfo`, `buildSocialsJson` con `JsonPrimitive` (ampliar a 6 redes y lista completa), `uriToFile` (añadir compresión), invalidación de Coil + `refreshCoordinator.invalidateProfile()`, `BirthDatePicker` (revisar límites). Nuevo: validación D14 + disponibilidad v2, diálogo de salir sin guardar, cámara, campos de red dinámicos. |
| `settings/CountryData.kt` | Países ISO con nombre en español. | Se reutiliza. Cambiar `label` a «ES (España)» (código en mayúsculas) y el nombre según el idioma de la app, no fijo en español. |
| `settings/CalculatorScreen.kt` / `CalculatorViewModel.kt` | Calcula al pulsar un botón; unidad del usuario. | **UI se rehace** (cálculo en vivo, interruptor de peso del perfil, validación 20–500). La conversión lb→kg del VM se reutiliza. |
| `domain/util/WilksCalculator.kt` | Wilks portado 1:1 de iOS. | **Se reutiliza tal cual** (= HitPoints, P4). |
| `settings/CommunityRulesScreen.kt` | 3 secciones desplegables con emojis, es + en propio. | **Se rehace** en índice + 3 pantallas con los textos nuevos del Figma. El inglés hay que redactarlo de nuevo (se puede partir de `rulesSectionsEn`). |
| `settings/PrivacyPolicyScreen.kt` / `PrivacyPolicyData.kt` | Solo política, solo en español, sin términos. | **Se rehace** con SET-02.1–02.3. Texto legal: generar un `.kt` con script Python desde iOS `Legal+Localizable.xcstrings` (es/en, política y términos), no a mano. Compartir el componente con el pie legal de Login (`LegalScreens`). |
| `settings/TutorialScreen.kt`, `ExerciseTutorialScreen.kt`, `TutorialComponents.kt`, `TutorialViewModel.kt` | Lista por deporte con tarjetas de imagen, umbrales oficiales en un popup, detalle con secciones coloreadas, reproductor. | **UI se rehace** (SET-07.1/07.2). Se reutiliza `VideoPlayer`, la lógica de tabla kg/lbs de `TutorialThresholdTable` y el `isMetric` del VM (mejor, del sistema de medida cacheado). |
| `settings/TutorialData.kt`, `TutorialDataEn.kt`, `TutorialThresholds.kt` | Contenido es/en de 7 ejercicios + 2 «official», `videoUrl`, umbrales M/F en kg, lbs y Points. | **Se reutiliza el contenido**: umbrales (fuente de verdad frente al Figma), URLs de vídeo, textos (adaptar a descripción / técnica / cómo grabar en viñetas). Sentadilla y Snatch con el texto nuevo del Figma. |
| `presentation/feature/profile/HiddenHitsScreen.kt` / `HiddenHitsViewModel.kt` | Rejilla de miniaturas, menú largo (restaurar/eliminar), confirmaciones, API v1. | Lógica reutilizable (restaurar, borrar, invalidar). Migrar a `GET /v2/hits/hidden`, `PATCH /v2/hits/{id}/visibility`, `DELETE /v2/hits/{id}`. UI según SET-14.1 cuando se confirme. **Hoy (F15.4)**: `feature/settings/ArchivedHitsScreen.kt` / `ArchivedHitsViewModel.kt` (SET-N09). |
| `presentation/feature/hit/SavedHitsScreen.kt` (+ `SavedHitsViewModel`, `data/local/SavedHitStore.kt`, `domain/model/SavedHit.kt`) | «HITS guardados»: filtro por contexto, selección + botón Subir, ver vídeo, borrar. | **UI se rehace** como SET-05.1–05.3 (botón «Subir» por fila, Empty State). El modelo local cambia con la subida v2 (`clientHitId`, desglose, segmentos; sin `contextType`/grupo/evento): ver `upload.md`. |
| `presentation/navigation/AppNavHost.kt` | Rutas `SETTINGS`, `EDIT_PROFILE`, `CALCULATOR`, `COMMUNITY_RULES`, `TUTORIALS`, `tutorialsExercise(apiKey)`, `HIDDEN_HITS`, `PRIVACY_POLICY`, `SAVED_HITS` (+ deeplink `savedhits`). | Se mantienen las rutas que encajan; añadir términos, bloques de reglas y sistema de medida (hoja, sin ruta). |
| `res/values*/strings.xml` | Claves `settings_*`, `calculator_*`, `saved_hits_*`, `hit_restore_*`… en es/en. | Reutilizar claves cuyo texto coincida; el resto, claves nuevas con el literal del Figma. Inglés: de iOS (búsqueda inversa en `Localizable.xcstrings`) cuando exista; si no, redactarlo. |
| `res/drawable/im_icon_instagram/tik_tok/facebook/x.png`, `tutorial_thumb_*.webp` | Iconos de marca de redes y miniaturas de tutoriales. | Se reutilizan. Faltan YouTube, Strava, WhatsApp y correo, y la imagen de la tarjeta de la calculadora. |
