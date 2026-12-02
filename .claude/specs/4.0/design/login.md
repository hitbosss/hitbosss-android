# Diseño 4.0 — Login, splash y tutoriales

> Fuente: `Scope-ref/Login`, `Scope-ref/Animaciones` (Splash), `Scope-ref/Tutoriales`, `Scope-ref/Indice`.
> Leído: Login/Flujo 01–09 y «9 flujos · 48 pantallas · Android»; Animaciones · Splash, Documentación · Splash,
> Storyboard · Splash; Tutorial 01 · Ranking, 02 · Perfil, 03 · Comprobar hit; Indice/Área · Login y Área ·
> Tutoriales (y Portada). Contrastado con: Design System (Text Field, Button, Botón social, Toast, Dialog,
> Sheet Header, Checkbox, Search Field, Empty State, Page Indicator, Foundations), contrato v2 y decisiones del
> API (`hitbosss-api/.claude/specs/4.0/`), `sources.md` del API y el código Android actual.
> Última revisión: 2026-11-17.
> **Puesta al día (F15.10, 2026-11-29)** con el Figma del 2026-11-28 (`figma-2026-11-28.md`, peticiones 01–03): el
> **Flujo 10 · Sesión caducada y bloqueos** (LOG-10.1–10.4) ya existe y sustituye a «Actualización obligatoria (sin
> diseño exportado)». Sesión caducada hecha en F15.5; actualización obligatoria en F15.6 (descartada) y mantenimiento
> en F15.16. Los Flujos 01–09 no cambian.

## Resumen

El área cubre todo lo que pasa antes de entrar en la app y los recorridos guiados de las pantallas principales:

- **Splash** animado de marca en cada arranque en frío (ANI-SPL / LOG-01.1).
- **Acceso** (LOG-01.2): foto de marca y dos botones, «Crear cuenta» e «Iniciar sesión». **No hay carrusel de
  onboarding ni modo invitado** (P3). El carrusel actual de `WelcomeScreen` desaparece.
- **Iniciar sesión** con correo y contraseña, Google o Apple (LOG-02, 03, 04).
- **Crear cuenta** con correo y contraseña (LOG-05) o con Google/Apple + hoja de términos (LOG-07).
- **Ficha de competición** (LOG-06): 7 datos paso a paso (nombre de usuario, foto, país, género, fecha de
  nacimiento, altura, peso) con una tarjeta que se va rellenando en vivo. Empieza con un modal de bienvenida y
  acaba con «¡Ficha completa!».
- **Recuperar contraseña** (LOG-08): correo → código de 5 dígitos → nueva contraseña → aviso.
- **Novedades de la actualización** (LOG-09): un Dialog sobre el Ranking.
- **Sesión caducada y bloqueos** (LOG-10, Figma 2026-11-28): actualización obligatoria, mantenimiento, sesión caducada
  en mitad del uso y volver a entrar.
- **Tutoriales** (TUT-01 Ranking, TUT-02 Perfil, TUT-03 Comprobar hit): coach-marks con recorte.

**Los flujos exportados son la versión Android.** El lienzo «9 flujos · 48 pantallas · Android» es solo la
etiqueta de la sección (un PDF de 192 × 14 pt sin pantallas), pero los 9 flujos exportados suman exactamente 48
pantallas (3+7+1+3+5+14+4+10+1) y todos llevan marco Android: cámara perforada centrada en la barra de estado,
batería vertical, cabecera con flecha «←» y título a la izquierda, campos con borde de 1 px (el DS dice: Android
= borde de 1 px; iOS = relleno sin borde) y Toast tipo snackbar inferior. El índice cuenta «10 flujos · 53
pantallas»: falta el **Flujo 10 · Invitado y sesión** (4 pantallas) y una de las 2 pantallas del Flujo 03; no
están en el export. → El Figma del 2026-11-28 trae el Flujo 10 como **«Sesión caducada y bloqueos»** (sin invitado,
P3): LOG-10. **No hay pantallas iOS exportadas** para comparar: todo lo de este documento es Android.
Los tres tutoriales también dicen «Android.» en su descripción.

Medidas en pt del Figma = dp en Android (marco 390 × 844). Las mayúsculas las pone el estilo de texto: los
textos de esta spec van como en `text.md` (p. ej. «Iniciar sesión» se pinta INICIAR SESIÓN).

```mermaid
flowchart TD
  S[ANI-SPL Splash] -->|minimumVersion > versión| FU[LOG-10.1 Actualización obligatoria]
  S -->|sesión caducada| L
  APP[Cualquier pantalla] -->|401 definitivo| SX[LOG-10.3 Diálogo Tu sesión ha caducado] -->|Iniciar sesión| L
  L -->|misma cuenta| APP
  S -->|sin conexión y sin datos| NC[LOG-01.A Sin conexión]
  S -->|sin sesión Firebase| A[LOG-01.2 Acceso]
  S -->|sesión, sin usuario en la API| F1[LOG-06.1 Ficha · bienvenida]
  S -->|sesión + usuario| R[Ranking]
  A -->|Iniciar sesión| L[LOG-02.2 Iniciar sesión]
  A -->|Crear cuenta| C[LOG-05.2 Crear cuenta]
  L -->|correo+contraseña OK| R
  L -->|Google/Apple, usuario existe| R
  L -->|¿Has olvidado…?| RP[LOG-08 Recuperar contraseña]
  RP -->|Aceptar| L
  L <-->|Crear cuenta / Iniciar sesión| C
  C -->|cuenta creada| F1
  C -->|Registrarse con Google/Apple| T[LOG-07.3 Hoja Términos]
  T -->|Continuar| F1
  F1 --> F[LOG-06.2…06.12 pasos] --> FC[LOG-06.13 ¡Ficha completa!] -->|Aceptar| R
  R -.primera vez.-> TUT1[TUT-01]
  R -.tras actualizar.-> N[LOG-09 Novedades]
```

## Inventario

Marco de cada pantalla: x indicado, y = 264, 390 × 844 pt (salvo nota). Teselas: fila r0 (arriba) y r1 (abajo
y «Qué ocurre») de la columna indicada.

| Id | Pantalla | PDF · teselas | Estados dibujados |
|---|---|---|---|
| ANI-SPL | Splash · animación de entrada | Animaciones · Splash (marco x160 y240) r0c0–r1c0; Documentación · Splash r0c0–r3c0; Storyboard · Splash r0c0–r2c2 | Línea de tiempo, tabla, 12 fotogramas |
| LOG-01.1 | Bienvenida (splash estático) | Flujo 01 · x520 · r0c0/r1c0 | Happy path |
| LOG-01.2 | Acceso | Flujo 01 · x1030 · r0c1/r1c1 | Happy path |
| LOG-01.A | Sin conexión (primera vez) | Flujo 01 · x1540 · r0c1–c2/r1c1–c2 | Sin conexión |
| LOG-02.1 | Acceso (punto de partida) | Flujo 02 · x520 · r0c0/r1c0 | Happy path |
| LOG-02.2 | Iniciar sesión · vacío | Flujo 02 · x1030 · r0c1/r1c1 | Happy path |
| LOG-02.3 | Iniciar sesión · foco en correo | Flujo 02 · x1540 · r0c1–c2 | Happy path |
| LOG-02.4 | Iniciar sesión · relleno | Flujo 02 · x2050 · r0c2/r1c2 | Happy path |
| LOG-02.5 | Dentro: Ranking | Flujo 02 · x2560 · r0c2–c3/r1c2–c3 | Happy path |
| LOG-02.A | Iniciar sesión · entrando | Flujo 02 · x3070 · r0c3/r1c3 | Cargando |
| LOG-02.B | Iniciar sesión · sin conexión | Flujo 02 · x3580 · r0c4/r1c4 | Sin conexión |
| LOG-03.A | Error de credenciales | Flujo 03 · x520 · r0c0/r1c0 | Validación |
| LOG-04.1 | Acceso (punto de partida) | Flujo 04 · x520 · r0c0/r1c0 | Happy path |
| LOG-04.2 | Iniciar sesión · tap Google/Apple | Flujo 04 · x1030 · r0c1/r1c1 | Happy path |
| LOG-04.3 | Dentro: Ranking | Flujo 04 · x1540 · r0c1–c2/r1c1–c2 | Happy path |
| LOG-05.1 | Acceso (punto de partida) | Flujo 05 · x520 · r0c0/r1c0 | Happy path |
| LOG-05.2 | Crear cuenta · vacío | Flujo 05 · x1030 · r0c1/r1c1 | Happy path |
| LOG-05.3 | Crear cuenta · error de correo | Flujo 05 · x1540 · r0c1–c2/r1c1–c2 | Validación |
| LOG-05.4 | Crear cuenta · error de contraseña | Flujo 05 · x2050 · r0c2/r1c2 | Validación |
| LOG-05.5 | Crear cuenta · todo correcto | Flujo 05 · x2560 · r0c2–c3/r1c3 | Happy path |
| LOG-06.1 | Ficha · modal de bienvenida | Flujo 06 · x520 · r0c0/r1c0 | Happy path |
| LOG-06.2 | Ficha · nombre vacío | Flujo 06 · x1030 · r0c1/r1c1 | Happy path |
| LOG-06.3 | Ficha · nombre ya existe | Flujo 06 · x1540 · r0c1–c2/r1c1 | Error |
| LOG-06.4 | Ficha · nombre disponible | Flujo 06 · x2050 · r0c2/r1c2 | Happy path |
| LOG-06.5 | Ficha · foto | Flujo 06 · x2560 · r0c2–c3/r1c2–c3 | Happy path |
| LOG-06.6 | Ficha · país (preseleccionado) | Flujo 06 · x3070 · r0c3/r1c3 | Happy path |
| LOG-06.7 | Ficha · buscador de país | Flujo 06 · x3580 · r0c4/r1c4 | Happy path (teclado) |
| LOG-06.8 | Ficha · país elegido | Flujo 06 · x4090 · r0c4/r1c4 | Happy path |
| LOG-06.9 | Ficha · género | Flujo 06 · x4600 · r0c5/r1c5 | Happy path |
| LOG-06.10 | Ficha · fecha de nacimiento | Flujo 06 · x5110 · r0c5–c6/r1c5–c6 | Happy path |
| LOG-06.11 | Ficha · altura | Flujo 06 · x5620 · r0c6/r1c6 | Happy path |
| LOG-06.12 | Ficha · peso | Flujo 06 · x6130 · r0c6–c7/r1c7 | Happy path |
| LOG-06.13 | Ficha · «¡Ficha completa!» | Flujo 06 · x6640 (marco ~40 pt más alto) · r0c7/r1c7 | Happy path |
| LOG-06.14 | Dentro: Ranking | Flujo 06 · x7150 · r0c8/r1c8 | Happy path |
| LOG-07.1 | Acceso (punto de partida) | Flujo 07 · x520 · r0c0/r1c0 | Happy path |
| LOG-07.2 | Crear cuenta · tap Google/Apple | Flujo 07 · x1030 · r0c1/r1c1 | Happy path |
| LOG-07.3 | Hoja «Términos y condiciones» · sin marcar | Flujo 07 · x1540 · r0c1–c2/r1c1–c2 | Happy path |
| LOG-07.4 | Hoja «Términos y condiciones» · aceptada | Flujo 07 · x2050 · r0c2/r1c2 | Happy path |
| LOG-08.1 | Iniciar sesión (punto de partida) | Flujo 08 · x520 · r0c0/r1c0 | Happy path |
| LOG-08.2 | Confirma tu correo · vacío | Flujo 08 · x1030 · r0c1/r1c1 | Happy path |
| LOG-08.3 | Confirma tu correo · escrito | Flujo 08 · x1540 · r0c1–c2/r1c1–c2 | Happy path |
| LOG-08.4 | Escribe el código · vacío | Flujo 08 · x2050 · r0c2/r1c2 | Happy path |
| LOG-08.5 | Escribe el código · incompleto | Flujo 08 · x2560 · r0c2–c3/r1c3 | Happy path |
| LOG-08.6 | Escribe el código · incorrecto | Flujo 08 · x3070 · r0c3/r1c3 | Validación |
| LOG-08.7 | Escribe el código · correcto | Flujo 08 · x3580 · r0c4/r1c4 | Happy path |
| LOG-08.8 | Nueva contraseña · vacía (no se hace, F15.18) | Flujo 08 · x4090 · r0c4/r1c4 | Happy path |
| LOG-08.9 | Nueva contraseña · escrita (no se hace, F15.18) | Flujo 08 · x4600 · r0c5/r1c5 | Happy path |
| LOG-08.10 | «Contraseña cambiada» sobre Iniciar sesión (no se hace, F15.18) | Flujo 08 · x5110 · r0c5–c6/r1c5 | Happy path |
| LOG-09.1 | Novedades «Descubre «Progreso»» | Flujo 09 · x520 · r0c0/r1c0 | Happy path |
| LOG-10.1 | Actualización obligatoria | Figma 2026-11-28 · Login · Flujo 10 (Novedades, sin PDF) | Bloqueo |
| LOG-10.2 | Mantenimiento | Flujo 10 | Bloqueo |
| LOG-10.3 | Sesión caducada en mitad del uso (Dialog sobre el Ranking) | Flujo 10 | Sesión caducada |
| LOG-10.4 | Volver a entrar (Iniciar sesión con aviso) | Flujo 10 | Sesión caducada |
| TUT-01.1…5 | Tutorial Ranking (5 pasos) | Tutorial 01 · x520/1030/1540/2050/2560 · r0c0–c3/r1c0–c3 | Paso 1–5 |
| TUT-02.1…4 | Tutorial Perfil (4 pasos) | Tutorial 02 · x520/1030/1540/2050 · r0c0–c2/r1c0–c2 | Paso 1–4 |
| TUT-03.1…4 | Tutorial Comprobar hit (4 pasos) | Tutorial 03 · x520/1030/1540/2050 · r0c0–c2/r1c0–c2 | Paso 1–4 |

Total: 48 pantallas de Login + 1 animación de splash + 13 pantallas de tutoriales = **62**, más las 4 del Flujo 10
del Figma del 2026-11-28.

---

## Reglas comunes del área

Valen para todas las pantallas de formulario (LOG-02, 03, 04, 05, 08). Medido en LOG-02.2 (zoom 2×).

- **Fondo**: blanco (`bg` claro). Solo el Figma claro está dibujado; en modo oscuro se usan los mismos tokens en
  su modo Dark (la 4.0 lleva modo oscuro). El splash, el acceso y la bienvenida del tutorial son siempre oscuros
  (foto).
- **Márgenes laterales**: 16 pt. Ancho útil 358 pt.
- **Cabecera**: DS `Header` tipo **Nav** Android: flecha «←» a la izquierda (y ≈ 66 pt del borde superior del
  marco) + título a su derecha, alineado a la izquierda, Saira Condensed en mayúsculas (probable `Title/L` 24).
  La flecha vuelve a la pantalla anterior; el botón atrás del sistema hace lo mismo.
- **Etiqueta de campo**: encima del campo, mayúsculas, gris oscuro (probable `Label/S/SemiBold`), y ≈ 116 pt
  (primer campo).
- **Text Field (Android)**: alto 48 pt, borde 1 px `border/default` (#CCCCCC medido), radio ≈ 10, placeholder
  gris. **Foco**: borde de 2 px negro (`content/primary`). **Error**: borde `border/error` (rojo-anaranjado,
  orange/500 #D63A10) + **icono de error + mensaje** debajo en `content/error`. Nota de Diseño (LOG-03.A,
  literal): «El error siempre va en rojo-anaranjado y con icono, nunca solo con color.»
- **Separación**: campo 1 136–183, etiqueta 2 ≈ 212, campo 2 232–279, enlace 314, divisor «o» 353, botón Google
  377–419, botón Apple 436–480 (pt desde el borde superior del marco).
- **Enlace de texto** («¿Has olvidado tu contraseña?», «Crear cuenta», «Iniciar sesión», «Reenviar correo»,
  «Ahora no», «Cerrar»): mayúsculas, negrita, subrayado (DS `Button` Link).
- **Divisor «o»**: línea fina `border/default` a cada lado y «o» centrada en gris.
- **Botones sociales**: DS `Botón social` (cápsula, alto 44 pt, ancho completo). Google = variante Claro (blanco,
  borde gris, logo de 4 colores); Apple = variante Oscuro (negro, logo blanco). Guías de marca de Google y Apple:
  no se cambian colores, logotipos ni tipografía. Separación 16 pt entre ellos.
- **Botón principal**: DS `Button` Primary, ancho completo, alto 44 pt, radio ≈ 10, rojo `bg/brand` (#E00038)
  con texto blanco en mayúsculas. Va **anclado abajo** (y 732–776 en LOG-02, 768–812 en Ficha y Recuperar).
  Deshabilitado = `bg/disabled` (gris claro) con texto `content/disabled`.
- **Pie bajo el botón** (LOG-02/03/05): texto gris + enlace subrayado en la misma línea, centrado, y ≈ 798.
- **Teclado**: no está dibujado salvo «Teclado del sistema» (LOG-06.7). Propuesta: contenido con scroll y la zona
  de botón + pie anclada encima del teclado (`imePadding`). IME: correo = Next, contraseña = Done → envía.
  Autofill de Android: `emailAddress`, `password` / `newPassword` (Credential Manager puede ofrecer guardarla).
- **Sin conexión durante un envío**: DS `Toast` Android = snackbar inferior, fondo invertido (oscuro), franja
  recta de 4 px a la izquierda (rojo-anaranjado en error), icono de error, mensaje y acción opcional en
  mayúsculas. Va justo encima del botón principal (LOG-02.B). Lo escrito se conserva.
- **Diálogos** (LOG-06.13, 08.10, 09.1): DS `Dialog` Android («diálogo de Material con identidad HitBosss»):
  tarjeta blanca, radio ≈ 20, título en Saira Condensed mayúsculas, mensaje en Barlow, un solo botón Primary a
  ancho completo dentro del diálogo; scrim `bg/overlay` sobre la pantalla de debajo.
- **Analítica** (`sources.md` del API, sin endpoint): eventos Firebase Analytics `sign_up_step` (cada paso de la
  Ficha) y `sign_up` (registro completado). Sin datos personales ni ids.

---

## ANI-SPL — Splash · animación de entrada (y LOG-01.1 Bienvenida)

- **Referencia**: «Animaciones · Splash» (marco x160 y240, r0c0–r1c0); «Documentación · Splash» (línea de
  tiempo r0c0–r1c0, tabla r1c0–r2c2, notas de desarrollo r2c0–r3c0); «Storyboard · Splash» (12 fotogramas: fila
  1 en x = 160 + 450·i, y 260; fila 2 en y 1434). Flujo 01 · LOG-01.1 (x520): splash estático final.

### Composición final (LOG-01.1 / fotograma 11)

De fondo a frente, marco 390 × 844:

1. **Foto del podio** a sangre completa: negro casi puro en los bordes (#040509 medido), haz de luz desde
   arriba, tres bloques de podio abajo (y ≈ 615–720), reflejos rojos tenues a media altura. «Se cambiará en el
   futuro y la animación no depende de ella» → recurso intercambiable.
2. **Cuña roja** (`bg/brand` #E00038) abajo a la derecha: resto de la franja que ha cruzado la pantalla. Sube por
   el borde derecho desde y ≈ 580 hasta abajo; en el borde inferior mide ≈ 48 pt de ancho (x ≈ 296–344). Solo
   está en el storyboard (fotogramas 04–12); **LOG-01.1 no la dibuja** (ver Preguntas).
3. **Isotipo** (la «S» roja, vector SVG, `bg/brand`): centrado, ≈ 80 × 84 pt, y ≈ 274–358.
4. **Nombre «HitBosss»** (vector SVG, no texto; blanco `content/on-color`): centrado, ≈ 255 pt de ancho,
   y ≈ 392–430.
5. **Lema**: «DEMUESTRA ■ COMPITE ■ MEJORA», blanco, mayúsculas con mucho espaciado (tracking amplio),
   separadores = cuadrados rojos pequeños; centrado, y ≈ 465. Es texto («estilo de texto del frame A»), no
   vector → 3 strings localizables.
6. **Versión** abajo, centrada (y ≈ 756), gris, mayúsculas: «Versión 2.4» → dinámico `Versión {versionName}`.
7. Barra de estado del sistema con iconos claros (edge-to-edge).

### Qué es (literal, Documentación)

«Qué es: la animación de entrada de la app en frío (primera apertura y cada arranque). Una franja roja barre la
pantalla, el isotipo cae con golpe, destello blanco seco, temblor corto y aparece el lema. Sin degradados, sin
neón, sin resplandores ni difuminados rojos: solo formas planas, blanco y rojo de marca. Duración total 3,1 s en
Figma (la acción real dura ≈ 1,7 s; el resto es pausa para verla en bucle). Fondo: foto del podio con foco desde
arriba; se cambiará en el futuro y la animación no depende de ella. Estilo de movimiento: Cinematográfico ágil,
sin rebote elástico.»

### Capas

«Capas: franja diagonal roja (−20°, medidas de «Animación · Splash»), franja blanca y franja roja fina (mismo
ángulo, desfasadas 60 ms y 120 ms), 7 líneas de velocidad blancas (pico de opacidad 35 %), isotipo + nombre
«HitBosss» (vectores SVG, no texto), lema (estilo de texto del frame A), destello blanco a pantalla completa».

Medidas sacadas de los fotogramas (aproximadas; las exactas, de la capa del Figma):

- Inclinación de las franjas: 20° respecto a la vertical, en forma de «/» (la parte de arriba más a la derecha;
  medido tan = 0,368). En Compose: `rotationZ = +20f` (Figma usa el signo contrario: −20°).
- **Franja diagonal roja** (ancha): ≈ 213 pt de ancho horizontal (≈ 200 pt perpendicular), `bg/brand`.
- **Franja blanca**: ≈ 22 pt de ancho horizontal (≈ 21 pt perpendicular), blanca. En 0,12 s su borde asoma por
  la esquina superior izquierda.
- **Franja roja fina**: roja, más estrecha que la ancha (≈ 45–48 pt horizontal, la que deja la cuña final).
- Las franjas **esperan fuera de pantalla a la izquierda** y se mueven en X **en coordenadas de pantalla**
  («translate se aplica antes que rotate → el desplazamiento es en la pantalla (como en Figma)»).
- **Líneas de velocidad**: 7 líneas horizontales blancas finas (1–2 pt), de 100–160 pt de largo; en el
  fotograma 03 se ven a y ≈ 142, 250, 325 y 434 pt. Posiciones exactas: capa del Figma.
- **Destello**: rectángulo blanco a pantalla completa.

### Línea de tiempo y tabla de movimiento (literal)

Un único reloj de 1,7 s. «Valores (en orden)» en px del Figma (= dp).

| Capa | Propiedad | Tiempo | Valores (en orden) | Curva por tramo |
|---|---|---|---|---|
| Franja · diagonal | Mover X | 0 → 0,55 s | 0 px → 1100 px | cubic-bezier(0.7, 0, 0.3, 1) |
| Franja · blanca | Mover X | 0,06 → 0,61 s | 0 px → 1200 px | cubic-bezier(0.2, 0.8, 0.2, 1) |
| Línea velocidad · 1 | Opacidad | 0,08 → 0,58 s | 0 % → 35 % → 35 % → 0 % | lineal |
| Línea velocidad · 1 | Mover X | 0,08 → 0,58 s | 0 px → 640 px | lineal |
| Franja · roja fina | Mover X | 0,12 → 0,67 s | 0 px → 1200 px | cubic-bezier(0.2, 0.8, 0.2, 1) |
| Línea velocidad · 2 | Opacidad | 0,13 → 0,63 s | 0 % → 35 % → 35 % → 0 % | lineal |
| Línea velocidad · 2 | Mover X | 0,13 → 0,63 s | 0 px → 693 px | lineal |
| Línea velocidad · 3 | Opacidad | 0,17 → 0,67 s | 0 % → 35 % → 35 % → 0 % | lineal |
| Línea velocidad · 3 | Mover X | 0,17 → 0,67 s | 0 px → 746 px | lineal |
| Línea velocidad · 4 | Opacidad | 0,22 → 0,72 s | 0 % → 35 % → 35 % → 0 % | lineal |
| Línea velocidad · 4 | Mover X | 0,22 → 0,72 s | 0 px → 799 px | lineal |
| Línea velocidad · 5 | Opacidad | 0,26 → 0,76 s | 0 % → 35 % → 35 % → 0 % | lineal |
| Línea velocidad · 5 | Mover X | 0,26 → 0,76 s | 0 px → 692 px | lineal |
| Línea velocidad · 6 | Opacidad | 0,31 → 0,81 s | 0 % → 35 % → 35 % → 0 % | lineal |
| Línea velocidad · 6 | Mover X | 0,31 → 0,81 s | 0 px → 745 px | lineal |
| Marca | Opacidad | 0,34 → 0,36 s | 0 % → 100 % | lineal |
| Marca | Escala | 0,34 → 0,88 s | 170 % → 100 % → 96 % → 100 % | cubic-bezier(0.7, 0, 0.9, 0.3) · cubic-bezier(0, 0, 0.58, 1) · cubic-bezier(0.42, 0, 0.58, 1) |
| Línea velocidad · 7 | Opacidad | 0,35 → 0,85 s | 0 % → 35 % → 35 % → 0 % | lineal |
| Línea velocidad · 7 | Mover X | 0,35 → 0,85 s | 0 px → 798 px | lineal |
| Destello | Opacidad | 0,6 → 0,76 s | 0 % → 55 % → 0 % | lineal · cubic-bezier(0, 0, 0.58, 1) |
| Letra ×8 (letras) | Opacidad | 0,61 → 0,72 s | 0 % → 100 % | cubic-bezier(0, 0, 0.58, 1) |
| Contenido | Mover X | 0,62 → 0,86 s | 0 px → 9 px → -7,2 px → 4,5 px → -2,7 px → 0 px | lineal · cubic-bezier(0, 0, 0.58, 1) |
| Contenido | Mover Y | 0,62 → 0,86 s | 0 px → -6 px → 4,8 px → -3 px → 1,8 px → 0 px | lineal · cubic-bezier(0, 0, 0.58, 1) |
| Lema | Opacidad | 1,25 → 1,65 s | 0 % → 100 % | cubic-bezier(0, 0, 0.58, 1) |

Tramos que la tabla no detalla, tomados del código de referencia (Web Animations API) del mismo lienzo:

- **Marca · Escala**: 1,7 hasta 0,36 s; **cae** a 1,0 en 0,62 s (curva de aceleración (0.7, 0, 0.9, 0.3) =
  «golpe»); 1,0 → 0,96 de 0,62 a 0,70 s (ease-out); 0,96 → 1,0 de 0,70 a 0,88 s (ease-in-out). «Marca» =
  isotipo (el nombre aparece con «Letra ×8»).
- **Letras** (las 8 de «HitBosss»): las 8 a la vez, opacidad 0 → 1 entre 0,61 y 0,72 s.
- **Contenido** (todo lo que tiembla: isotipo, nombre y lema): fotogramas en 0,62 / 0,66 / 0,70 / 0,74 / 0,79 /
  0,86 s con X = 0 / 9 / −7,2 / 4,5 / −2,7 / 0 e Y = 0 / −6 / 4,8 / −3 / 1,8 / 0.
- **Destello**: 0 hasta 0,62 s, salta a 0,55 en 0,62 s y baja a 0 en 0,76 s con ease-out (≈ 140 ms).
- **Líneas de velocidad**: la línea i (0…6) empieza en 80 + i·45 ms, dura 500 ms; opacidad 0 → 0,35 a mitad →
  0; X 0 → [640, 693, 746, 799, 692, 745, 798][i].
- **Franjas**: diagonal 550 ms sin retraso (0.7, 0, 0.3, 1); blanca 550 ms con 60 ms (0.2, 0.8, 0.2, 1); roja
  fina 550 ms con 120 ms (0.2, 0.8, 0.2, 1).

### Storyboard (para pruebas de captura en esos instantes)

| t | Fotograma | Descripción (literal) |
|---|---|---|
| 0,00 s | 01 · Fondo del podio | Pantalla vacía: solo la foto del podio con foco desde arriba, la barra de estado y la versión abajo. Las franjas esperan fuera de pantalla, a la izquierda. |
| 0,12 s | 02 · Asoma la franja | El borde blanco de la franja entra por la esquina superior izquierda, inclinado −20°. La franja roja ancha le sigue pegada. |
| 0,25 s | 03 · Barrido de la franja roja | La franja roja ancha cruza la pantalla en diagonal (curva de aceleración fuerte). La blanca fina sale por la esquina inferior derecha. Líneas de velocidad blancas. |
| 0,34 s | 04 · La franja sale | La franja roja casi ha salido: queda una cuña en la esquina inferior derecha. Las líneas de velocidad se desvanecen. El logo aún no se ve. |
| 0,45 s | 05 · Aparece el isotipo | El isotipo (la S) aparece de golpe, más grande (parte del 170 %), y se contrae hacia su tamaño real. Aún no hay nombre. |
| 0,62 s | 06 · Impacto | Destello blanco al 55 % durante ≈ 140 ms. Isotipo y nombre «HitBosss» aparecen. Empieza el temblor de pantalla. |
| 0,70 s | 07 · Temblor y rebote | Todo el contenido vibra unos píxeles (±7 px en x, ±5 px en y) y el logo baja un instante al 96 %. |
| 0,79 s | 08 · Se asienta | El temblor se amortigua (±3 px). El logo recupera el 100 %. |
| 0,88 s | 09 · Reposo del logo | Logo y nombre quietos en el centro. Fin del impacto. El lema aún no se ve. |
| 1,25 s | 10 · Entra el lema | Empieza el fundido del lema bajo el nombre (opacidad 0 → 100 % entre 1,25 s y 1,65 s). |
| 1,65 s | 11 · Composición final | Lema «DEMUESTRA · COMPITE · MEJORA» al 100 %. Isotipo, nombre y lema sobre la foto del podio; la cuña roja permanece abajo a la derecha. |
| 3,10 s | 12 · Mantener y bucle | Se mantiene la composición final hasta 3,1 s. En la app, desde aquí se pasa a Login o Ranking; en Figma el bucle vuelve a 0 s. |

### Notas de Desarrollo (literal, Documentación · Splash)

1. «Pantalla nativa de arranque (iOS: Launch Screen con la foto del podio como imagen de fondo (el mismo recurso
   que la animación); Android: Splash Screen API con ese mismo fondo, sin icono animado del sistema). Después,
   una vista de animación propia con la composición de abajo»
2. (Capas, arriba.)
3. «Todo se mueve con propiedades baratas: translate, scale y opacity. Nada de blur, sombras animadas, degradados
   animados ni partículas. Rinde a 60 fps en cualquier móvil»
4. «Orquestación: un único reloj de 1,7 s. Las franjas arrancan a 0 s, el logo a 0,34 s, el impacto (destello +
   temblor + nombre) a 0,62 s, el lema a 1,25 s. Si la app tarda más en cargar, se mantiene el último fotograma
   (no se repite en bucle; el bucle solo existe en Figma)»
5. «Háptico en el impacto (0,62 s): impact-light (iOS UIImpactFeedbackGenerator .light · Android
   HapticFeedbackConstants.CONFIRM / Compose HapticFeedbackType.ContextClick). Ver token motion/haptic/impact-light»
6. «Accesibilidad: con «Reducir movimiento» activado, sin franjas ni temblor: fundido de 220 ms
   (motion/duration/fast) del logo con el lema y paso a la app. Etiqueta de accesibilidad de la vista: «HitBosss»»
7. «Duración mínima visible: 1,7 s. Si el arranque tarda menos, no se corta; si tarda más, se espera en el último
   fotograma. No se muestra en reanudaciones desde segundo plano»
8. «Entregables de diseño: SVG del isotipo y del nombre (capa Marca), colores = tokens background/brand/default y
   content/interface/on-color. Alternativa multiplataforma: exportar a Lottie (JSON) desde el vídeo de referencia
   y comparar.» (En Foundations esos tokens se llaman `bg/brand` y `content/on-color`.)

Qué ocurre (LOG-01.1, literal): «Al abrir la app aparece unos instantes el splash de marca mientras se prepara
todo; después pasa solo a la pantalla de acceso.»

### Cómo se hace en Android

**Parte del sistema (Splash Screen API).** `minSdk` 26: hace falta `androidx.core:core-splashscreen` (hoy no
está). En Android 12+ el sistema **siempre** pinta su splash en arranque en frío y **solo admite un color de fondo
+ un icono**: no puede mostrar la foto. Por eso:

- Tema `Theme.Hitbosss.Starting` (padre `Theme.SplashScreen`): `windowSplashScreenBackground` = negro de la foto
  (#040509 medido; o el token de fondo oscuro de marca que fije `foundations.md`);
  `windowSplashScreenAnimatedIcon` = drawable transparente («sin icono animado del sistema»);
  `postSplashScreenTheme` = tema de la app con `android:windowBackground` = la foto del podio (layer-list con
  bitmap centrado sobre el negro), para que al soltar el splash del sistema la ventana ya muestre la foto antes de
  que Compose pinte.
- `installSplashScreen()` antes de `super.onCreate`; **no** retener con `setKeepOnScreenCondition` (o solo hasta
  el primer frame): la espera la hace la animación propia.

**Parte propia (Compose)**: `SplashRoute` a pantalla completa, edge-to-edge:

- Foto (`ContentScale.Crop`, centrada) + capas de arriba. Un solo `Animatable(0f)` de tiempo 0 → 1700 ms lineal
  y funciones puras que devuelven cada valor de la tabla en el instante t (más fácil de cuadrar con la tabla y de
  probar con capturas en los 12 instantes). Alternativa: un `LaunchedEffect` que lance cada pista con
  `keyframes`/`tween` + `delay` (como el ejemplo del Figma).
- Solo `graphicsLayer { translationX/Y, scaleX/Y, alpha, rotationZ }`. `translationX` de `graphicsLayer` va en
  coordenadas del padre (pantalla), como pide el Figma.
- Háptico a 620 ms: `view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)` (API 30+); en API 26–29
  `CONTEXT_CLICK`.
- «Reducir movimiento» en Android = Ajustes › Accesibilidad › «Quitar animaciones» →
  `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`. Entonces: sin franjas, líneas, destello ni temblor; isotipo +
  nombre + lema hacen fundido 0 → 1 en 220 ms. Propuesta: sin háptico.
- `contentDescription = "HitBosss"` en el contenedor (mergeDescendants).
- Solo en **arranque en frío del proceso** (bandera a nivel de proceso; no al recrear la Activity ni al volver de
  segundo plano). Si la app se abre por enlace (`hitbosss://`, App Link) en frío, también se ve.
- Mínimo 1,7 s visibles; la decisión de destino corre **en paralelo** y se navega cuando acaban las dos cosas.
  Si la decisión tarda más, se queda en el último fotograma (sin bucle ni spinner: el spinner actual de
  `LaunchScreen` desaparece).
- Transición al destino: **no está especificada** (ver Preguntas). Propuesta: fundido de 220 ms
  (motion/duration/fast).

### Datos (qué decide el splash, igual que hoy en `LaunchViewModel`)

1. `GET /api/config` (v1, sin sesión) → `minimumVersion`. El servidor elige la versión mínima por User-Agent
   (C1: `okhttp` → Android). **No sobrescribir el User-Agent de OkHttp** (o mantener «okhttp» dentro) o el
   servidor no reconocerá Android. Si `versionName < minimumVersion` → actualización obligatoria. Si la llamada
   falla, no bloquea (como hoy).
2. `FirebaseAuth.currentUser` == null → LOG-01.2 Acceso.
3. `GET /api/login` (v1, Bearer) → `isUserInApi`, `measurementSystem`. `true` → Ranking; `false` → LOG-06.1
   Ficha. Si la API falla **no** se asume que no está registrado (ADR 002): hoy deja pasar a la app.
4. Sin conexión y sin datos guardados → LOG-01.A (ver abajo).

---

## LOG-01.2 — Acceso

- **Referencia**: Flujo 01 · x1030 y264 (r0c1/r1c1). También como punto de partida en 02.1, 04.1, 05.1, 07.1.
- **Estructura** (de arriba abajo), fondo negro:
  - Barra de estado clara.
  - Logotipo horizontal (isotipo rojo + «HitBosss» blanco) centrado, ≈ 135 × 30 pt, centro en y ≈ 62.
  - Foto de marca a sangre (dos atletas de brazos cruzados ante una «S» roja con brillo), de y ≈ 120 al fondo; se
    funde a negro por abajo para que se lean los botones. Es una imagen (recurso), no capas.
  - Button Primary «Crear cuenta» (y 676–720), ancho 358.
  - Button Secondary sobre oscuro «Iniciar sesión» (y 728–772): fondo negro, borde gris 1 px, texto blanco.
  - Nota legal centrada, gris, 2 líneas (y ≈ 789–805).
- **Textos**: «Crear cuenta» · «Iniciar sesión» · «Al continuar aceptas las condiciones de uso y la política de
  privacidad.»
- **Estados**: solo happy path. Sin conexión → LOG-01.A (si aplica).
- **Interacción y navegación**: «Crear cuenta» → LOG-05.2; «Iniciar sesión» → LOG-02.2. Atrás del sistema = sale
  de la app. La nota legal no está dibujada como enlace (ver Preguntas).
- **Datos**: ninguno.
- **Notas del Figma**: Qué ocurre: «Crear cuenta o iniciar sesión.»
- **Android**: es la pantalla Android; sustituye al carrusel de `WelcomeScreen`.

## LOG-01.A — Sin conexión (primera vez)

- **Referencia**: Flujo 01 · x1540 y264 (r0c1–c2/r1c1–c2). Estado «Sin conexión».
- **Estructura**: fondo blanco, barra de estado oscura. DS `Empty State` Type=Sin conexión centrado
  verticalmente: emblema circular (círculo gris claro dentro de un aro, ≈ 92 pt) con icono wifi tachado; título;
  texto; Button Primary «Reintentar» (≈ 234 pt de ancho, centrado).
- **Textos**: «Sin conexión» (título, mayúsculas) · «Necesitamos internet para cargar el ranking la primera vez.
  Revisa tu conexión.» · «Reintentar».
- **Interacción**: «Reintentar» repite la decisión del splash (sin volver a animar).
- **Notas del Figma**: Qué ocurre: «Aún no hay datos guardados: se pide conexión con un único botón.»
- **Cuándo sale**: no lo dice el Figma con precisión (ver Preguntas). Propuesta: al arrancar sin red y sin nada
  guardado para enseñar (instalación nueva o sesión sin caché), en lugar de Acceso/Ranking.

---

## LOG-02 — Iniciar sesión (02.2 vacío, 02.3 foco, 02.4 relleno, 02.A entrando, 02.B sin conexión)

- **Referencia**: Flujo 02 · x1030 (02.2), x1540 (02.3), x2050 (02.4), x3070 (02.A), x3580 (02.B); y264.
  02.1 = Acceso (x520); 02.5 = Ranking (x2560).
- **Estructura** (ver «Reglas comunes» para medidas):
  1. Header Nav «← Iniciar sesión».
  2. Etiqueta «Correo electrónico» + Text Field (placeholder «tucorreo@email.com»).
  3. Etiqueta «Contraseña» + Text Field contraseña (placeholder «Tu contraseña»; puntos al escribir).
  4. Enlace «¿Has olvidado tu contraseña?».
  5. Divisor «o».
  6. Botón social Google «Continuar con Google».
  7. Botón social Apple «Continuar con Apple».
  8. (espacio)
  9. Button Primary «Iniciar sesión», anclado abajo.
  10. Pie: «¿No tienes cuenta?» + enlace «Crear cuenta».
- **Textos**: «Iniciar sesión» (cabecera y botón) · «Correo electrónico» · «tucorreo@email.com» · «Contraseña» ·
  «Tu contraseña» · «¿Has olvidado tu contraseña?» · «o» · «Continuar con Google» · «Continuar con Apple» ·
  «¿No tienes cuenta?» · «Crear cuenta» · «Entrando…» · «Sin conexión. Revisa tu red e inténtalo de nuevo» ·
  «Reintentar».
- **Estados**:
  - 02.2 Vacío: campos vacíos; **el botón «Iniciar sesión» se dibuja activo (rojo)** aunque estén vacíos.
  - 02.3 Foco: el campo con foco lleva borde de 2 px negro; cursor; teclado no dibujado.
  - 02.4 Relleno: correo en claro, contraseña en puntos.
  - 02.A **Cargando**: el botón pasa a deshabilitado gris con el texto «Entrando…»; los campos conservan lo
    escrito. Propuesta: deshabilitar también campos, enlaces y botones sociales mientras dura.
  - 02.B **Sin conexión**: snackbar Android (franja izquierda rojo-anaranjada, icono de error, «Sin conexión.
    Revisa tu red e inténtalo de nuevo», acción «Reintentar») encima del botón, que vuelve a estar activo.
  - Error de credenciales: LOG-03.A.
  - **Sesión caducada** (LOG-10.4): con el correo ya escrito y el `Alert` Info en línea «Tu sesión ha caducado».
- **Interacción y navegación**: «Iniciar sesión» → Firebase → `/login` → Ranking (02.5). «¿Has olvidado tu
  contraseña?» → LOG-08.2. «Crear cuenta» → LOG-05.2 (reemplaza esta pantalla en la pila). Google/Apple → LOG-04.
  «Reintentar» del snackbar = vuelve a enviar.
- **Datos**: `FirebaseAuth.signInWithEmailAndPassword(email.trim(), password)` → `GET /api/login` (v1) con
  `ResolvePostLoginUseCase` (reintenta 1 vez a 1 s si no sale MAIN). `isUserInApi=true` → Ranking;
  `false` → LOG-06.1 (cuenta Firebase sin ficha); fallo de API → se queda con un error (hoy
  `err_verify_account`; no dibujado).
- **Notas del Figma** (Qué ocurre, literales):
  - 02.1: «Punto de partida: el usuario está en la pantalla de acceso y toca «Iniciar sesión».»
  - 02.2: «Aparece el formulario de inicio de sesión, con los campos de correo y contraseña todavía vacíos.»
  - 02.3: «Al tocar el campo del correo, se marca con el borde de foco para que se vea dónde se está escribiendo.»
  - 02.4: «Con el correo y la contraseña escritos, el usuario toca «Iniciar sesión» para entrar.»
  - 02.5: «Si los datos son correctos, la sesión se inicia y la app abre directamente el ranking.»
  - 02.A: «Botón desactivado con “Entrando…” para evitar dobles envíos.»
  - 02.B: «Lo escrito se conserva y el snackbar permite reintentar.»
- **Android**: Header Nav con título a la izquierda, campos con borde, snackbar inferior (en iOS serían campo
  relleno y cápsula superior sin acción, según DS).

## LOG-03.A — Error al iniciar sesión (credenciales)

- **Referencia**: Flujo 03 · x520 y264 (r0c0/r1c0). Estado «Validación».
- **Estructura**: LOG-02.4 con el **campo contraseña en error** (borde rojo-anaranjado) y debajo icono de error +
  mensaje; el resto baja 24 pt (enlace en y ≈ 343). **El campo correo no se marca.**
- **Textos**: «El correo o la contraseña no son correctos.»
- **Interacción**: el error se quita al editar cualquiera de los dos campos (propuesta; no dibujado).
- **Notas del Figma** (literales): descripción del flujo: «Mensaje de error genérico en el formulario: el mismo si
  el correo no existe o la contraseña es incorrecta, para no dar pistas. El error siempre va con icono.» · Qué
  ocurre: «El correo o la contraseña no coinciden con ninguna cuenta. El mensaje es el mismo en ambos casos para
  no dar pistas.» · Diseño: «El error siempre va en rojo-anaranjado y con icono, nunca solo con color.»

### Tabla de errores al iniciar sesión

| Causa (Firebase `errorCode` / excepción) | Qué se ve | ¿Dibujado? |
|---|---|---|
| `ERROR_INVALID_CREDENTIAL`, `ERROR_USER_NOT_FOUND`, `ERROR_WRONG_PASSWORD` | LOG-03.A: «El correo o la contraseña no son correctos.» bajo la contraseña | Sí |
| `ERROR_INVALID_EMAIL` (formato) | Propuesta: el mismo mensaje genérico de LOG-03.A | No |
| `FirebaseNetworkException` | LOG-02.B: snackbar «Sin conexión. Revisa tu red e inténtalo de nuevo» + «Reintentar» | Sí |
| `ERROR_TOO_MANY_REQUESTS` / `FirebaseTooManyRequestsException` | Propuesta: snackbar con `err_too_many_requests` actual («Demasiados intentos. Espera unos minutos e inténtalo de nuevo.») | No |
| `ERROR_USER_DISABLED` y resto | Propuesta: snackbar genérico (`common_unexpected_error_msg`) | No |
| `/login` falla tras entrar en Firebase | Propuesta: snackbar con «Reintentar» que repite solo `/login` (hoy `err_verify_account`). Nunca mandar a la Ficha por un fallo de red (ADR 002) | No |
| Google/Apple cancelado por el usuario | Nada (vuelve al formulario sin error) | No |

## LOG-04 — Iniciar sesión con Google o Apple (04.1, 04.2, 04.3)

- **Referencia**: Flujo 04 · x520 (Acceso), x1030 (formulario con tap en «Continuar con Apple»), x1540
  (Ranking).
- **Estructura**: la de LOG-02.2. No se dibuja la hoja de cuentas del sistema ni ningún estado intermedio.
- **Textos**: los de LOG-02.
- **Interacción y navegación**: tap en «Continuar con Google» o «Continuar con Apple» → selector del sistema →
  `/login` → Ranking. Propuesta: mientras tanto, mismo estado de carga que 02.A (botones deshabilitados).
  Cuenta Google/Apple **sin ficha** (`isUserInApi=false`): no dibujado; propuesta: hoja de términos (LOG-07.3) y
  Ficha, como en LOG-07 (ver Preguntas).
- **Datos**:
  - Google: Credential Manager `GetGoogleIdOption(serverClientId = WEB_CLIENT_ID, filterByAuthorizedAccounts =
    false, autoSelect = true)` → `GoogleIdTokenCredential.idToken` → `GoogleAuthProvider.getCredential` →
    `signInWithCredential` → `GET /api/login`. Ya existe (`GoogleAuthClient`, `AuthRepositoryImpl`).
  - Apple (nuevo en Android): Firebase `OAuthProvider.newBuilder("apple.com")` con scopes `email` y `name` →
    `FirebaseAuth.startActivityForSignInWithProvider(activity, provider)` (abre la web de Apple en Custom Tab) →
    `GET /api/login`. Requiere configurar el proveedor Apple en Firebase (Services ID y URL de retorno del
    proyecto). Sin cambios de API.
- **Notas del Figma** (Qué ocurre, literales): 04.1 «Punto de partida: en la pantalla de acceso, el usuario toca
  «Iniciar sesión».» · 04.2 «En lugar de rellenar el formulario, el usuario elige entrar con su cuenta de Google o
  de Apple.» · 04.3 «La cuenta se reconoce, la sesión se inicia y se abre el ranking.»
- **Android**: **el Figma Android dibuja «Continuar con Apple»** y el DS `Botón social` dice «Android e iOS
  idénticos». Hoy Android no tiene Apple (ADR 002: «Apple no aplica»). Decisión pendiente (Preguntas).

---

## LOG-05 — Crear cuenta (05.2 vacío, 05.3 error de correo, 05.4 error de contraseña, 05.5 correcto)

- **Referencia**: Flujo 05 · x1030, x1540, x2050, x2560; y264. 05.1 = Acceso.
- **Estructura**:
  1. Header Nav «← Crear cuenta».
  2. «Correo electrónico» + Text Field («tucorreo@email.com»).
  3. «Contraseña» + Text Field contraseña («Crea una contraseña») + ayuda gris debajo («Mínimo 8 caracteres, con
     mayúscula, número y carácter especial»).
  4. «Confirmar contraseña» + Text Field contraseña («Repite la contraseña»).
  5. Dos DS `Checkbox` (Material 3 con identidad HitBosss; casilla 20 pt, negra al marcar):
     «Acepto la Política de privacidad» y «Acepto los Términos y condiciones de uso».
  6. Divisor «o».
  7. Botón social Google «Registrarse con Google» y Apple «Registrarse con Apple» (alto ≈ 40 pt aquí).
  8. Button Primary «Crear cuenta», anclado abajo.
  9. Pie: «¿Ya tienes cuenta?» + enlace «Iniciar sesión».
- **Textos**: «Crear cuenta» · «Correo electrónico» · «tucorreo@email.com» · «Contraseña» · «Crea una
  contraseña» · «Mínimo 8 caracteres, con mayúscula, número y carácter especial» · «Confirmar contraseña» ·
  «Repite la contraseña» · «Acepto la Política de privacidad» · «Acepto los Términos y condiciones de uso» · «o» ·
  «Registrarse con Google» · «Registrarse con Apple» · «¿Ya tienes cuenta?» · «Iniciar sesión» · errores: «No
  hemos podido usar este correo. Prueba con otro.» · «La contraseña no cumple los requisitos.» · «Debe contener:»
  · «Al menos 8 caracteres» · «Una letra mayúscula y minúsculas» · «Al menos un número» · «Al menos un carácter
  especial».
- **Estados**:
  - 05.2 Vacío: todo vacío, casillas sin marcar, **botón «Crear cuenta» dibujado activo**.
  - 05.3 Error de correo: campo correo con borde de error + icono + «No hemos podido usar este correo. Prueba con
    otro.» (el resto baja 24 pt). En el dibujo la contraseña aún está vacía.
  - 05.4 Error de contraseña: correo corregido (sin error); campo contraseña con borde de error y el texto
    **visible** («Contraseña12»); debajo, en lugar de la ayuda: icono + «La contraseña no cumple los requisitos.»,
    «Debe contener:» (negrita) y la lista de 4 requisitos; cada uno con **check verde** (`content/success`) si
    se cumple o **icono de error rojo-anaranjado** si no. En el dibujo se cumplen los 3 primeros y falla «Al menos
    un carácter especial».
  - 05.5 Correcto: contraseñas en puntos, vuelve la ayuda gris, casillas marcadas, sin errores.
  - Contraseñas que no coinciden, casillas sin marcar, cargando y sin conexión: **no dibujados** (Preguntas).
- **Validaciones** (reglas; cuándo se enseñan, ver Preguntas):
  - Contraseña: ≥ 8 caracteres; al menos una mayúscula **y** una minúscula; al menos un dígito; al menos un
    carácter especial (propuesta: cualquier carácter que no sea letra ni dígito ni espacio). Propuesta de
    momento: la lista aparece al salir del campo con un valor que no cumple o al tocar «Crear cuenta», y desde
    entonces se actualiza en vivo con cada tecla; desaparece (vuelve la ayuda) cuando cumple todo.
  - Confirmación = contraseña.
  - Las dos casillas marcadas.
  - El correo solo se puede rechazar **al enviar**: Firebase no deja comprobar antes si existe sin dar pistas.
- **Interacción y navegación**: «Crear cuenta» → `createUserWithEmailAndPassword` → `GET /api/login` (será
  `false`) → LOG-06.1. «Registrarse con Google/Apple» → LOG-07. «Iniciar sesión» → LOG-02.2. Los nombres
  «Política de privacidad» / «Términos y condiciones de uso» no se dibujan como enlace (Preguntas); existen las
  pantallas `LegalScreens`.
- **Datos**: Firebase Auth. Errores: `ERROR_EMAIL_ALREADY_IN_USE` e `ERROR_INVALID_EMAIL` → «No hemos podido usar
  este correo. Prueba con otro.» (propuesta para el segundo); `ERROR_WEAK_PASSWORD` /
  `ERROR_PASSWORD_DOES_NOT_MEET_REQUIREMENTS` → estado 05.4; red → snackbar de LOG-02.B (propuesta).
- **Notas del Figma** (literales):
  - 05.1 Qué ocurre: «Punto de partida: en la pantalla de acceso, el usuario toca «Crear cuenta».»
  - 05.2: «Aparece el formulario de registro vacío: correo, contraseña, confirmación de la contraseña y
    consentimientos.»
  - 05.3: «Aviso en el campo del correo: no se confirma si ese correo ya tiene cuenta, para no dar pistas. Hay que
    corregirlo o probar con otro para continuar.» · Desarrollo: «Sigue habiendo una pista mínima: el mensaje
    podría insinuar que el correo ya está registrado. Solución completa: que el servidor responda igual exista o
    no el correo y que se envíe un email de confirmación. Decisión de backend.»
  - 05.4: «La contraseña no cumple los requisitos (aquí falta un carácter especial) y la lista de requisitos lo
    indica.»
  - 05.5: «Todo correcto y consentimientos aceptados.» · Desarrollo: «Al crear la cuenta se pasa a Configurar
    perfil (flujo 06).»

## LOG-07 — Crear cuenta con Google o Apple (07.2, hoja 07.3 y 07.4)

- **Referencia**: Flujo 07 · x1030 (Crear cuenta, tap en «Registrarse con Google»), x1540 (hoja sin marcar),
  x2050 (hoja marcada); y264. 07.1 = Acceso.
- **Estructura de la hoja**: sobre LOG-06.2 oscurecida (scrim `bg/overlay`), **sin** el modal de bienvenida.
  Hoja inferior blanca, radio superior ≈ 24, ≈ 285 pt de alto:
  - DS `Sheet Header` Android: asa gris centrada; título «Términos y condiciones» a la izquierda (mayúsculas,
    negrita); enlace «Cerrar» a la derecha (subrayado).
  - Texto: «Para continuar, acepta nuestra Política de privacidad y nuestros Términos y condiciones de uso.»
  - Checkbox «Acepto la Política de privacidad».
  - Checkbox «Acepto los Términos y condiciones de uso».
  - Button Primary «Continuar».
- **Textos**: «Términos y condiciones» · «Cerrar» · «Para continuar, acepta nuestra Política de privacidad y
  nuestros Términos y condiciones de uso.» · «Acepto la Política de privacidad» · «Acepto los Términos y
  condiciones de uso» · «Continuar».
- **Estados**: 07.3 casillas sin marcar (botón **dibujado activo**); 07.4 las dos marcadas.
- **Interacción y navegación**: Google/Apple (como LOG-04) → si `/login` dice `isUserInApi=false` → hoja →
  «Continuar» → Ficha (06.1 según la nota). Si la cuenta ya tenía ficha → Ranking directamente (propuesta; no
  dibujado). «Cerrar» y arrastrar la hoja: no especificado (Preguntas).
- **Datos**: igual que LOG-04. La aceptación no se guarda en ningún endpoint (no existe; P18 «Login sin cambios
  de API»).
- **Notas del Figma** (literales): 07.1 «Punto de partida: en la pantalla de acceso, el usuario toca «Crear
  cuenta».» · 07.2 «En el formulario de registro, el usuario elige crear la cuenta con Google o con Apple en lugar
  de escribir sus datos.» · 07.3 «Hoja para aceptar la política y los términos.» · 07.4 «“Continuar” sigue en
  Configurar perfil (06.1).»

---

## LOG-06 — Ficha de competición (Configurar perfil)

- **Referencia**: Flujo 06 · 14 marcos (inventario). Etapas: «01 Bienvenida», «02 Usuario y foto», «03 País y
  categoría», «04 Datos físicos», «05 Cierre».
- **Descripción del flujo (literal)**: «Siete datos tras crear la cuenta, con la ficha de competidor que se
  rellena paso a paso: nombre, foto, país, género, edad, altura y peso. Empieza con una bienvenida en modal y
  termina con un modal que invita a competir.»
- **Cuándo se entra**: tras crear cuenta (LOG-05/07) o al entrar con una sesión Firebase cuyo usuario no existe en
  la API (`/login` → `isUserInApi=false`, desde el splash o tras iniciar sesión).

### Esqueleto común de los pasos

1. Header Nav «← Ficha de competición».
2. **Tarjeta «Ficha de competición»** (componente nuevo; propuesta `HbCompetitorCard`, probablemente la misma
   cabecera que la ficha del Perfil): 358 × ≈ 226 pt, radio ≈ 16, fondo negro texturizado con una franja
   diagonal roja con brillo a la derecha.
   - Fila superior: logotipo «HitBosss» (isotipo + nombre) a la izquierda; «Competición» a la derecha (gris,
     mayúsculas, espaciado).
   - Avatar circular ≈ 104 pt con aro rojo `border/brand` (2 pt): «?» sobre gris antes de tener nombre; después
     las **2 primeras letras del nombre** en mayúsculas («MA»); con foto, la foto. Desde 06.4 (nombre válido) y
     mientras no hay foto lleva una **insignia «+» roja** abajo a la derecha (≈ 24 pt).
   - A la derecha del avatar: nombre en Saira Condensed grande blanco (placeholder «Tu nombre» gris oscuro) y
     debajo: bandera + código ISO + « · » + género (placeholders: rectángulo gris + «— · —»).
   - Fila inferior: tres columnas «Peso», «Altura», «Edad» (etiqueta gris mayúsculas) con valor debajo (guion
     gris «—» si falta). Formato: «75 KG», «1,83 M», «30 AÑOS» (número grande + unidad pequeña).
   - **El dato del paso en curso se pinta en rojo** (género en 06.9, edad en 06.10, altura en 06.11, peso en
     06.12); los ya confirmados, en blanco.
   - **Versión compacta** (06.8): ≈ 358 × 138 pt, sin fila superior ni fila Peso/Altura/Edad (avatar + nombre +
     bandera). Ver Preguntas sobre cuándo se usa.
3. Bloque de pregunta: **sobretítulo rojo** (mayúsculas, `content/brand`), **título** (Saira Condensed
   ExtraBold, probable `Display/M` 28), **subtítulo** gris (Body).
4. Control del paso.
5. Abajo, anclado: Button Primary «Continuar» (y 768–812) o el enlace del paso.

No hay indicador de pasos: el progreso se ve en la tarjeta.

### LOG-06.1 — Modal de bienvenida

- **Referencia**: x520 y264.
- **Estructura**: LOG-06.2 de fondo oscurecido (scrim); modal centrado ≈ 326 × 390 pt, radio ≈ 24, blanco:
  - Arriba, imagen a sangre (≈ 188 pt): filas de ranking de muestra (posiciones 1–4 con medallas oro/plata/
    bronce, avatares, nombres, «ES · ÉLITE»/«ES · AVANZADO», kilos y HP) sobre un brazo musculado con polvo rojo.
    Es **una imagen** (recurso), no datos.
  - Sobretítulo rojo «BIENVENIDO/A A HITBOSSS».
  - Titular en 2 líneas: «AQUÍ TU FUERZA» (negro) / «HABLA POR TI.» (rojo), Saira Condensed ExtraBold
    (probable `Display/L` 36).
  - Button Primary «Crear mi ficha».
- **Textos**: «BIENVENIDO/A A HITBOSSS» · «AQUÍ TU FUERZA» · «HABLA POR TI.» · «Crear mi ficha».
- **Interacción**: el botón cierra el modal y deja 06.2 con el foco en el nombre. Propuesta: no se cierra tocando
  fuera ni con atrás (es la entrada del flujo).
- **Notas del Figma**: Qué ocurre: «Modal sobre el primer paso. «Completar mi ficha» lo cierra.» (el botón dice
  «Crear mi ficha»; ver Preguntas).

### LOG-06.2 / 06.3 / 06.4 — Nombre de usuario

- **Referencia**: x1030 (vacío), x1540 (ya existe, estado Error), x2050 (disponible).
- **Estructura**: tarjeta; sobretítulo; título; subtítulo; **campo grande sin caja**: texto en Saira Condensed
  ExtraBold ≈ 40 pt, mayúsculas por estilo, con subrayado de 2 pt (rojo `border/brand`); debajo, a la izquierda
  ayuda/estado y a la derecha contador.
- **Textos**: sobretítulo «Quién eres» · título «¿Cómo quieres que te conozcan?» · subtítulo «Así aparecerás en el
  ranking.» · placeholder «tu_usuario» · ayuda «Letras, números y guion bajo» · contador «{n}/25» (dibujado
  «0/25» y «9/25») · error «Ese nombre de usuario ya existe» · éxito «Nombre disponible» · botón «Continuar».
- **Estados**:
  - 06.2 Vacío: placeholder gris claro con cursor rojo delante; ayuda gris; «0/25»; «Continuar» deshabilitado;
    tarjeta con «?» y «Tu nombre».
  - 06.3 Ya existe: texto y subrayado en rojo-anaranjado (`content/error`/`border/error`); debajo icono de error
    + «Ese nombre de usuario ya existe» (sustituye a la ayuda) y «9/25»; «Continuar» deshabilitado; la tarjeta ya
    muestra «MA» y «MARCOS_82» (sin insignia «+»).
  - 06.4 Disponible: texto negro, subrayado rojo de marca, cursor; debajo icono check verde + «Nombre disponible»
    (`content/success`) y «9/25»; «Continuar» activo; la tarjeta muestra la insignia «+».
  - Formato no válido, comprobando, sin conexión: **no dibujados** (Preguntas). El contrato propone para
    `USERNAME_INVALID`: «Nombre no válido» / «Usa de 3 a 16 letras o números. Puedes poner . o _ en medio, sin
    repetirlos.»
- **Comprobación de disponibilidad** (el Figma no lo detalla; propuesta conforme al contrato):
  1. Filtro de entrada: solo `[A-Za-z0-9._]`, sin espacios, tope de longitud (16 según D14; el Figma dice 25).
     **Se envía tal cual se escribió** (el estilo lo pinta en mayúsculas, pero el valor no se transforma; ver
     Preguntas sobre mayúsculas).
  2. Validación local con la expresión de D14 (`^[a-zA-Z0-9](?!.*[_.]{2})[a-zA-Z0-9._]{1,14}[a-zA-Z0-9]$`, ya
     implementada como `isValidUsername`). Si no cumple: sin llamada; estado «formato» (texto pendiente);
     «Continuar» deshabilitado.
  3. Si cumple: **debounce de 400 ms** desde la última tecla → `GET /api/v2/usernames/{username}/availability`
     (Bearer Firebase; el usuario ya tiene cuenta Firebase aunque no exista en la API: la ruta solo pide token).
     Cancelar la petición anterior al escribir; ignorar respuestas que no correspondan al texto actual.
  4. Mientras comprueba: «Continuar» deshabilitado; propuesta: mantener la ayuda (no hay estado dibujado).
  5. `{"available": true}` → 06.4. `{"available": false}` → 06.3. `400 USERNAME_INVALID` → estado formato.
     `429 RATE_LIMITED` (50/min por uid) o red → propuesta: mensaje genérico en la línea de ayuda y reintento al
     volver a escribir; «Continuar» deshabilitado.
  6. «Continuar» solo pasa al paso siguiente (el nombre se guarda al final). Si al guardar llega
     `USERNAME_TAKEN` (409; alguien lo cogió entre medias), se vuelve a este paso en estado 06.3.
- **Notas del Figma** (Qué ocurre, literales): 06.2 «El primer dato es el nombre de usuario: el campo empieza
  vacío y «Continuar» está desactivado.» · 06.3 «El nombre de usuario escrito ya existe: se muestra un error con
  icono y «Continuar» sigue desactivado.» · 06.4 «Con un nombre de usuario válido, «Continuar» ya se puede pulsar
  para pasar al siguiente paso.»

### LOG-06.5 — Foto

- **Referencia**: x2560.
- **Estructura**: tarjeta (avatar «MA» + insignia «+»); bloque de pregunta; dos filas DS `List Item` sobre gris
  claro (`bg` subtle), radio ≈ 16, alto ≈ 56, icono a la izquierda, texto Saira Condensed mayúsculas y chevron
  «›» a la derecha; abajo, centrado, enlace «Ahora no» (no hay «Continuar»).
- **Textos**: «Tu cara» · «Ponle cara a tu nombre» · «Opcional. Puedes hacerlo luego.» · «Hacer una foto» (icono
  de cámara con flechas de girar) · «Elegir de la galería» (icono de imagen) · «Ahora no».
- **Interacción**: «Hacer una foto» → cámara del sistema (`ActivityResultContracts.TakePicture` a un fichero
  propio); «Elegir de la galería» → Photo Picker (`PickVisualMedia.ImageOnly`). Recorte, vuelta y avance tras
  elegir: no dibujados (Preguntas). «Ahora no» → 06.6 sin foto.
- **Datos**: la foto se queda en local hasta el final (se sube tras crear el usuario; ver «Guardado»).
- **Notas del Figma**: Qué ocurre: «La foto es opcional: se puede añadir una ahora o saltar este paso con «Ahora
  no».»

### LOG-06.6 / 06.7 / 06.8 — País

- **Referencia**: x3070 (preseleccionado), x3580 (buscador con teclado), x4090 (elegido); etapa «03 País y
  categoría».
- **Estructura**:
  - 06.6: tarjeta completa (con foto en el dibujo, bandera y «ES · —»); bloque de pregunta; DS `Search Field`
    (cápsula gris, lupa, «Buscar país»); **rueda de países**: el seleccionado en una fila destacada (fondo gris
    claro, borde rojo 1 pt, radio ≈ 16, alto ≈ 60; bandera ≈ 40 × 28, nombre en Saira Condensed ExtraBold ≈ 32,
    código ISO gris a la derecha) y 2 filas arriba y 2 abajo cada vez más pequeñas y transparentes (bandera
    pequeña + nombre gris, sin código); «Continuar» activo.
  - 06.7: tarjeta completa; el buscador pasa a foco (borde rojo, cursor rojo a la derecha) con el texto
    «Fra»; debajo la **lista filtrada** (filas con bandera, nombre en mayúsculas, código a la derecha y divisor);
    el resto es el teclado («Teclado del sistema»).
  - 06.8: **tarjeta compacta**; bloque de pregunta; buscador vacío; rueda centrada en el país elegido
    («Francia · FR»); la tarjeta muestra la bandera y «FR · —». No se dibuja «Continuar» (Preguntas).
- **Textos**: «Tu bandera» · «¿A quién representas?» · «Preseleccionado según tu región.» · «Buscar país» ·
  nombres de país (ej. «Chile», «Colombia», «España», «Francia», «Italia») · código ISO («ES», «FR») ·
  «Continuar».
- **Interacción**: preselección por la región del móvil (propuesta: `TelephonyManager.simCountryIso` →
  `networkCountryIso` → `Locale.getDefault().country`); la rueda se desplaza con scroll y engancha al centro
  (snap); escribir en el buscador filtra **al instante** (sin distinguir mayúsculas ni tildes, propuesta); tocar
  un resultado cierra el teclado, vacía el buscador y centra la rueda en él. «Continuar» → 06.9.
- **Datos**: lista local de países ISO 3166-1 alfa-2 con nombre en el idioma de la app (hoy `CountryData` usa
  siempre español) y banderas del DS (`FLAGS`). Se guarda `countryCode` en mayúsculas («FR»).
- **Notas del Figma** (literales): 06.6 Qué ocurre: «El país viene ya elegido según la región del móvil; el
  usuario puede cambiarlo con la rueda o con el buscador.» · 06.7 Qué ocurre: «Al tocar el buscador se abre el
  teclado y la lista de países se filtra con cada letra que se escribe.» · Producto: «El país se preselecciona
  según la región del móvil. Escribir en el buscador filtra la lista al instante; también se puede desplazar la
  rueda.» · 06.8 Qué ocurre: «Al elegir un país, la rueda se centra en él y queda seleccionado.»

### LOG-06.9 — Género

- **Referencia**: x4600.
- **Estructura**: tarjeta (muestra «FR · HOMBRE», con «HOMBRE» en rojo); bloque de pregunta; dos **tarjetas de
  género** lado a lado (≈ 174 × 250 pt cada una, separación 8, radio ≈ 16), foto a sangre y la palabra abajo a
  la izquierda en Saira Condensed ExtraBold blanca. **Seleccionada**: foto en color con tono rojo, borde rojo
  2 pt e insignia redonda roja con check blanco arriba a la derecha. **No seleccionada**: foto en blanco y negro,
  borde gris oscuro. No hay «Continuar».
- **Textos**: «Tu categoría» · «¿Cuál es tu género?» · «Así podrás filtrar el ranking.» · «Hombre» · «Mujer».
- **Interacción**: tocar una tarjeta la selecciona y **avanza sola** a 06.10 (propuesta: tras ≈ 220 ms para que se
  vea la selección). Al volver atrás desde 06.10 se ve la elegida.
- **Datos**: `gender` = `"male"` | `"female"`.
- **Notas del Figma** (literales): Qué ocurre: «El género se elige tocando una opción, y la app avanza sola al
  siguiente paso.» · Producto: «El género y la edad permiten filtrar los rankings y se muestran en la ficha del
  Perfil.»

### LOG-06.10 — Fecha de nacimiento

- **Referencia**: x5110; etapa «04 Datos físicos».
- **Estructura**: tarjeta (Edad «30 AÑOS» en rojo); bloque de pregunta; tres campos en fila (≈ 110 pt cada uno):
  número en Saira Condensed ExtraBold ≈ 48 (probable `Figure/XL`) con subrayado rojo 2 pt y etiqueta gris debajo;
  «Continuar».
- **Textos**: «Tu edad» · «¿Cuándo naciste?» · «Para calcular tu edad.» · «Día» · «Mes» · «Año» · «Continuar»
  (dibujado «22», «12», «1995»).
- **Interacción**: tocar cualquiera de los tres abre el **selector de fecha del sistema** (Material 3
  `DatePickerDialog`, modo calendario o entrada); al aceptar se rellenan los tres y la edad de la tarjeta.
  Valor inicial, edad mínima y fecha máxima: no especificados (Preguntas). «Continuar» → 06.11.
- **Datos**: `birthDate` = Unix **segundos** de la medianoche **UTC** del día elegido (el servidor calcula la edad
  en UTC, D18; hoy Android usa la medianoche local y puede desfasar un día). Edad de la tarjeta = años cumplidos.
- **Notas del Figma**: Qué ocurre: «La fecha de nacimiento se elige con el selector de fecha del sistema; de ahí
  sale la edad.»

### LOG-06.11 — Altura

- **Referencia**: x5620.
- **Estructura**: tarjeta (Altura «1,83 M» en rojo, Edad «30 AÑOS»); bloque de pregunta; **rueda numérica**
  (5 valores visibles: el central «183» en Saira Condensed ExtraBold ≈ 40 dentro de un rectángulo gris claro
  ≈ 300 × 56 pt radio ≈ 12; los vecinos más pequeños y grises, los extremos más claros) y a su derecha un
  **selector de unidad vertical** de 2 opciones: «FT» arriba, «CM» abajo; la elegida en una cápsula gris con
  texto negro, la otra gris sin fondo; «Continuar».
- **Textos**: «Tu cuerpo» · «¿Cuánto mides?» · «Para calcular tus HitPoints y métricas.» · «FT» · «CM» ·
  «Continuar».
- **Interacción**: scroll vertical con snap y háptico de tic por valor (propuesta); cambiar de unidad convierte el
  valor. En «FT» el formato (pies y pulgadas) no está dibujado (Preguntas). Rango y valor inicial no
  especificados.
- **Notas del Figma**: Qué ocurre: «El usuario indica su altura y pulsa «Continuar» para pasar al peso.»

### LOG-06.12 — Peso

- **Referencia**: x6130.
- **Estructura**: igual que la altura: tarjeta (Peso «75 KG» en rojo); rueda («73 … 77», enteros) + selector
  «LB» / «KG»; «Continuar».
- **Textos**: «Tu cuerpo» · «¿Cuánto pesas?» · «Lo necesitamos para tus HitPoints.» · «LB» · «KG» · «Continuar».
- **Interacción**: «Continuar» **guarda la ficha** (ver «Guardado») y, si va bien, abre 06.13.
- **Notas del Figma** (literales): Qué ocurre: «El usuario indica su peso corporal. Con él y la edad, la app lo
  sitúa en su categoría.» · Producto (06.11/06.12): «El peso corporal y la edad sitúan a cada usuario en su
  categoría (p. ej. Masters +40) y sirven para calcular sus HitPoints. La altura y el peso no aparecen en la
  Ranking Card.»

### LOG-06.13 — «¡Ficha completa!» y LOG-06.14 — Ranking

- **Referencia**: x6640 (marco dibujado ≈ 40 pt más arriba, sin barra de estado); x7150 (Ranking).
- **Estructura**: 06.12 con la tarjeta completa (Peso en rojo) bajo scrim; DS `Dialog` centrado (≈ 326 pt): título
  «¡Ficha completa!», mensaje, Button Primary «Aceptar».
- **Textos**: «¡Ficha completa!» · «Ya puedes competir. Sube tu primer Hit y entra en el ranking.» · «Aceptar».
- **Interacción**: «Aceptar» (la flecha del Figma dice «Ver ranking») → Ranking, limpiando la pila de Login (atrás
  ya no vuelve a la Ficha). Ahí se lanza TUT-01 si toca.
- **Notas del Figma** (literales): 06.13 «La ficha ya está completa y un aviso invita a subir un primer Hit o a
  ver el ranking.» · 06.14 «Al elegir «Ver ranking», el usuario entra en el ranking y termina el registro.»

### Guardado de la ficha (endpoints v1 que siguen; P18)

1. Al pulsar «Continuar» en el peso: `POST /api/users/{uid}` (Bearer), cuerpo
   `{ username, gender, countryCode, height, weight, birthDate, unit }`, todos obligatorios salvo `unit`
   (defecto `metric`). **Altura y peso van en la unidad declarada**: `metric` = cm y kg; `imperial` = pulgadas y
   libras (el servidor convierte con `convertHeightToMetric`/`convertWeightToMetric`). Respuesta 201
   `{ message, username }`.
   - `409 USERNAME_TAKEN` («Username already exists») → volver a 06.2 en estado 06.3.
   - `409 USER_ALREADY_EXISTS` → tratar como éxito (ya tenía ficha).
   - `MISSING_FIELDS`, `USER_WEIGHT_INVALID`, `USER_HEIGHT_INVALID`, `UNIT_INVALID` → error genérico.
   - Red → propuesta: snackbar con «Reintentar» (no dibujado).
2. Después, **un** `PATCH /api/users/{uid}/personal-info` multipart con `measurementSystem` (`metric`|`imperial`)
   y, si hay foto, la parte `profilePic`. Motivo: `POST /users/{id}` usa `unit` solo para convertir y **no guarda
   `measurement_system`**; y la foto necesita que el usuario exista. Si este PATCH falla, la ficha ya está creada:
   propuesta, no bloquear y dejar cambiar la foto desde Perfil (Preguntas).
3. Mientras guarda: estado de carga no dibujado (Preguntas). Propuesta: «Continuar» deshabilitado con
   indicador, sin texto nuevo.
4. Analítica: `sign_up_step` al completar cada paso y `sign_up` al terminar.

---

## LOG-08 — Recuperar contraseña

- **Referencia**: Flujo 08 · x520 (08.1 Iniciar sesión), x1030, x1540, x2050, x2560, x3070, x3580, x4090, x4600,
  x5110; y264. Etapas «01 Correo», «02 Código», «03 Nueva contraseña».
- **Ojo (alcance)**: `sources.md` del API pone «Código de 5 dígitos, si exige backend» en **Después**, y P18 dice
  «Login sin cambios de API». No hay endpoint para códigos. Ver «Huecos» para la propuesta de 4.0.

### 08.2 / 08.3 — Confirma tu correo

- **Estructura**: Header Nav «← Recuperar contraseña»; título de sección «Confirma tu correo» (Saira Condensed
  ExtraBold, probable `Display/M`); texto gris; «Correo electrónico» + Text Field («tucorreo@email.com»; con foco
  borde 2 px en 08.3); Button Primary «Cambiar contraseña» anclado abajo.
- **Textos**: «Recuperar contraseña» · «Confirma tu correo» · «Escribe tu correo y te enviaremos un código para
  cambiar tu contraseña.» · «Correo electrónico» · «tucorreo@email.com» · «Cambiar contraseña».
- **Propuesta**: precargar el correo escrito en Iniciar sesión.
- **Notas del Figma** (literales): 08.1 «Punto de partida: en iniciar sesión, el usuario toca «¿Has olvidado tu
  contraseña?».» · 08.2 «Se pide confirmar el correo de la cuenta cuya contraseña se quiere recuperar.» · 08.3
  «Con el correo escrito, «Restaurar contraseña» envía un código de 5 dígitos a ese correo.»

### 08.4 – 08.7 — Escribe el código

- **Estructura**: título «Escribe el código»; texto con el correo; **5 casillas** de un dígito (64 × 64 pt,
  separación ≈ 9,5, radio ≈ 12, borde gris claro; la activa con **borde azul** de foco; dígitos en Saira Condensed
  ExtraBold ≈ 28 centrados); «¿No te ha llegado el correo?» (gris, centrado) y enlace «Reenviar correo»; Button
  Primary «Cambiar contraseña» abajo.
- **Textos**: «Escribe el código» · «Te hemos enviado un código de 5 dígitos a {correo}. Escríbelo aquí para
  continuar.» · «¿No te ha llegado el correo?» · «Reenviar correo» · «El código introducido no es correcto» ·
  «Cambiar contraseña».
- **Estados**: 08.4 vacío (foco en la 1.ª); 08.5 incompleto («2 7», foco en la 3.ª); 08.6 incorrecto (las 5 con
  borde rojo-anaranjado + icono + «El código introducido no es correcto», el bloque «¿No te ha llegado…?» baja);
  08.7 correcto («7 2 5 1 9», bordes grises).
- **Interacción**: teclado numérico; cada dígito pasa a la siguiente casilla; borrar vuelve atrás; pegar un código
  de 5 rellena todo (propuesta). Validación al completar o al pulsar el botón: no especificado (Preguntas).
- **Notas del Figma** (literales): 08.4 «Código de 5 dígitos enviado por correo.» · 08.5 «El usuario va
  escribiendo el código de 5 dígitos; todavía está incompleto.» · 08.6 «El código escrito no es correcto: se
  marca el error y hay que corregirlo.» · 08.7 «Con el código correcto, el usuario puede continuar a elegir la
  nueva contraseña.»

### 08.8 / 08.9 — Crea una nueva contraseña

> No se hace (F15.18): `hitbosss.app` no existe; el enlace del correo abre la página de Firebase, como en la 3.x.

- **Estructura**: título «Crea una nueva contraseña»; texto; «Nueva contraseña» + campo; «Confirmar nueva
  contraseña» + campo (foco en 08.9); Button Primary «Cambiar contraseña».
- **Textos**: «Crea una nueva contraseña» · «Asegúrate de que sea diferente a las anteriores por seguridad.» ·
  «Nueva contraseña» · «Escribe la nueva contraseña» · «Confirmar nueva contraseña» · «Repite la nueva
  contraseña» · «Cambiar contraseña».
- **Validaciones**: no dibujadas. Propuesta: mismas reglas y lista que LOG-05.4 y que coincidan.
- **Notas del Figma** (literales): 08.8 «El usuario escribe su nueva contraseña.» · 08.9 «La contraseña se repite
  para confirmarla y «Restaurar contraseña» la cambia.»

### 08.10 — Contraseña cambiada

> No se hace (F15.18): `hitbosss.app` no existe; el enlace del correo abre la página de Firebase, como en la 3.x.

- **Estructura**: LOG-02.2 (vacía) bajo scrim + DS `Dialog`: título «Contraseña cambiada», mensaje, «Aceptar».
- **Textos**: «Contraseña cambiada» · «¡Listo! Ya has cambiado tu contraseña. Inicia sesión y sigue compitiendo.»
  · «Aceptar».
- **Interacción**: «Aceptar» cierra y deja Iniciar sesión (propuesta: con el correo precargado).
- **Notas del Figma**: «“Aceptar” lleva a iniciar sesión.»

### Datos (hoy y propuesta 4.0)

- Hoy: `FirebaseAuth.sendPasswordResetEmail(email)` → el usuario cambia la contraseña en la web de Firebase.
  Errores actuales: `err_invalid_email`, `err_recover_no_account`, `err_recover_missing_email`,
  `err_recover_send_failed` (este flujo **no** oculta si el correo existe, al revés que LOG-03).
- Propuesta 4.0 sin backend: 08.2 → `sendPasswordResetEmail` → aviso de «revisa tu correo» (pantalla no
  dibujada) → el enlace del correo (`mode=resetPassword&oobCode=…`) abre la app por **App Link** (el
  `assetlinks.json` entra en la 4.0, P17) → 08.8 → `confirmPasswordReset(oobCode, nueva)` → 08.10. Las pantallas
  de código (08.4–08.7) quedan para cuando exista backend.
- **F15.18**: 08.8–08.10 no se hacen: `hitbosss.app` no existe; el enlace del correo abre la página de Firebase,
  como en la 3.x. La app solo hace 08.2/08.3 y el aviso «Revisa tu correo».

---

## LOG-09 — Novedades de la actualización

- **Referencia**: Flujo 09 · x520 y264 (r0c0/r1c0).
- **Estructura**: Ranking (con su tab bar) bajo scrim + DS `Dialog` centrado (≈ 326 pt): título, mensaje,
  Button Primary «Aceptar» a ancho completo.
- **Textos**: «Descubre «Progreso»» · «Mide cómo mejoras en cada ejercicio, semana a semana.» · «Aceptar».
- **Interacción**: «Aceptar» lo cierra. Propuesta: atrás también lo cierra y cuenta como visto.
- **Cuándo sale** (no lo dice el Figma; propuesta): al llegar al Ranking tras arrancar una versión que trae una
  novedad, **una sola vez por versión** y **solo si la app se actualizó** (no en instalación nueva:
  `PackageInfo.firstInstallTime != lastUpdateTime`). Se guarda en local (DataStore) la última versión cuya
  novedad se vio. El contenido (título/mensaje) va en la app por versión. Si coincide con TUT-01, ver Preguntas.
- **Datos**: local. Sin endpoint.
- **Notas del Figma**: descripción: «Aviso al abrir la app tras una actualización con una función nueva.» · Qué
  ocurre: «Aviso tras una actualización con una función nueva. “Aceptar” lo cierra.»

## LOG-10 — Sesión caducada y bloqueos (Figma 2026-11-28 · Login · Flujo 10)

> Fuente: «Novedades para desarrollo» del `.fig` del 2026-11-28, peticiones 01 (actualización obligatoria), 02
> (sesión caducada) y 03 (mantenimiento); sin PDF en `Scope-ref` (textos del `.fig`). Descripción: «Las pantallas que
> bloquean la app (actualización obligatoria y mantenimiento) y qué ve quien tiene la sesión caducada: en mitad del uso
> y al volver a abrir la app.» Etapas: 01 Bloqueos · 02 Sesión caducada.

### LOG-10.1 — Actualización obligatoria (F15.49)

- **Estructura**: componente nuevo «Pantalla / Bloqueo»: pantalla completa **sin X ni atrás**, isotipo 64 arriba y el
  bloque «Aviso · Actualización» (358 × 232) con título, mensaje y Button Primary.
- **Textos**: «Actualiza HitBosss» · «Hay una versión nueva y esta ya no funciona. Actualízala para seguir subiendo
  Hits.» · «Actualizar».
- **Qué ocurre**: «Al abrir la app (o al volver a ella) la versión instalada es menor que la mínima. Pantalla sin X ni
  atrás. «Actualizar» abre la tienda.» **Desarrollo** (petición 01): antes se lanza **In-App Updates IMMEDIATE** de
  Google Play y esta pantalla es el respaldo; se comprueba al abrir **y al volver del segundo plano**.
- **Android (F15.49)**: sin In-App Updates (F15.6 descartada). `ForceUpdateScreen` monta «Pantalla / Bloqueo»
  (`feature/blocking/BlockingScreen`, compartida con Mantenimiento) con los textos del Figma. Se comprueba en el
  arranque (splash) y al volver del segundo plano con la misma consulta `/config` del monitor de mantenimiento
  (`MaintenanceViewModel.forceUpdate`, una por vuelta); `ForceUpdateEffect` lleva a la pantalla dejándola sola en la
  pila, salvo en el splash y grabando (espera). Un fallo de red no bloquea.

### LOG-10.2 — Mantenimiento (F15.16)

- **Estructura**: «Pantalla / Bloqueo» con el bloque «Aviso · Mantenimiento».
- **Textos**: «Estamos en mantenimiento» · «Estamos mejorando HitBosss. Volvemos hacia las 18:00.» (la hora es
  opcional) · «Reintentar».
- **Qué ocurre**: «El servidor está en mantenimiento. La hora de vuelta es opcional. «Reintentar» vuelve a consultar
  y, al terminar, la app entra sola.» Reintenta solo cada 60 s mientras la pantalla está abierta.
- **Datos (D4)**: `/config.maintenance` (con la hora de vuelta) y 503 `MAINTENANCE` en cualquier llamada (API F6.16).
- **Medidas del .fig** (`Plataforma=Android, Tipo=Mantenimiento`): «Contenido» 390 × 804 bajo la barra de estado, pila
  vertical centrada con 16 a los lados y 48 abajo; Isotipo 64 (Marca / Isotipo), 24, y el Empty State `Type=Invitado`
  con el emblema y el botón secundario ocultos (358 × 232).
- **Android (F15.16)**: `feature/maintenance/MaintenanceScreen` (`HbEmptyState(showEmblem = false)`) encima de toda
  la app (`MaintenanceHost` en `AppNavHost`, no es destino del `NavHost`), con `MaintenanceMonitor` encendido por
  `/config` (`ConfigRepositoryImpl`) o por un 503 `MAINTENANCE` (`MaintenanceInterceptor`) y apagado por `/config`. El
  splash espera y vuelve a decidir; en uso, lo abierto recarga (`RefreshCoordinator.onMaintenanceEnded`) y las subidas
  que esperaban se relanzan (`UploadScheduler.resumeAfterMaintenance`). Un 503 `MAINTENANCE` no gasta el tope de
  reintentos de la subida. La hora sale en el formato del sistema y solo si no ha pasado. Si cae otro día (zona del sistema, F15.16b): «Volvemos mañana hacia las 18:00» o «Volvemos el miércoles 2 de
  diciembre hacia las 18:00» (día de la semana + fecha sin año del locale; textos propuestos, sin Figma). Grabando, espera; atrás cierra
  la app. Al volver del segundo plano consulta enseguida.

### LOG-10.3 — Sesión caducada en mitad del uso (F15.5)

- **Estructura**: `Dialog` **Default** sobre la pantalla en uso (el Figma la dibuja sobre el Ranking).
- **Textos**: «Tu sesión ha caducado» · «Por seguridad, vuelve a iniciar sesión. Si estabas subiendo un Hit, lo tienes
  en Hits pendientes.» · «Iniciar sesión».
- **Qué ocurre**: «La sesión caduca mientras se usa la app. El diálogo explica qué pasa y lleva a iniciar sesión. Si
  estaba subiendo un Hit, no se pierde.» Solo sale si falla la renovación silenciosa del token (A9). **Sin Toast.**
- **Android (F15.5)**: el atrás no lo cierra; si se está grabando, se aplaza hasta terminar; una ventana de 3 s
  descarta los 401 de peticiones viejas. «Iniciar sesión» cierra la sesión y abre LOG-10.4 **encima** de la pantalla.
  Los Hits que se estaban subiendo pasan a Hits pendientes y se vuelven a encolar al entrar. El botón va a todo el
  ancho (ficha del Dialog, A20) aunque el marco lo dibuje de 134. Gancho `dev_expire_session` solo con
  `DEV_HOOKS`.

### LOG-10.4 — Volver a entrar (F15.5)

- **Estructura**: LOG-02 (Iniciar sesión) con el correo **ya escrito** y, arriba, la capa nueva «Aviso · Sesión
  caducada»: `Alert` **Info** en línea.
- **Textos**: «Tu sesión ha caducado» · «Vuelve a entrar para seguir donde lo dejaste.»; con cuenta de Google, «Vuelve
  a entrar con Google».
- **Qué ocurre**: «Iniciar sesión con el correo ya escrito y el aviso en línea. Al abrir la app con la sesión caducada
  se llega directamente aquí.» Al entrar, **vuelve a la pantalla donde estaba**.
- **Android (F15.5)**: misma cuenta → vuelve a la pantalla anterior y la recarga (`onSessionRestored`); otra cuenta,
  atrás o ficha sin completar → pila limpia. Al abrir la app con la sesión caducada → Acceso + Iniciar sesión encima.
  Sin «Continuar con Apple» aunque el marco lo dibuje (B12).

## Actualización obligatoria / versión mínima (sin diseño exportado)

> **Superada** por LOG-10.1 (Figma 2026-11-28; tarea F15.6). Queda como histórico de lo que hay hoy.

- El índice lo coloca en el **Flujo 10 · Invitado y sesión** («…las pantallas que bloquean la app: actualización
  obligatoria y man[tenimiento]»), que **no está en el export**. No hay diseño.
- Lógica (se mantiene la de hoy): en el splash, `GET /api/config` → `minimumVersion` (por plataforma, C1) y
  `needsForcedUpdate(versionName, minimumVersion)` comparando por segmentos. Si hace falta → pantalla bloqueante
  con botón a Google Play (`market://details?id=…`). Si `/config` falla, no bloquea.
- Textos actuales de `ForceUpdateScreen` (no son del Figma): «Actualiza HitBoss», «Necesitas la última versión
  para seguir compitiendo.», «Actualizar». Propuesta mientras no haya diseño: DS `Empty State` + Button Primary.
- La 4.0.0 fuerza la actualización de las 3.x (P1): eso lo ven las apps viejas; la 4.0 debe conservar el chequeo
  para el futuro.
- Mantenimiento y sesión caducada: sin diseño ni API (Preguntas).

---

## TUT — Tutoriales (coach-marks)

- **Referencia**: Tutoriales/Tutorial 01 · Ranking (5 pantallas), 02 · Perfil (4), 03 · Comprobar hit (4).
  Indice/Área · Tutoriales: «Tutoriales de bienvenida de Ranking, en Android e iOS.»
- **Qué son**: recorridos sobre la pantalla real (datos reales del usuario), con un **scrim** sobre todo salvo el
  elemento resaltado y una **tarjeta de ayuda** junto a él.

### Componente común (propuesta `HbCoachMarkOverlay` + `HbCoachMarkTooltip`; no hay ficha de DS)

- **Scrim**: `bg/overlay` sobre toda la pantalla (barra de estado y tab bar incluidas).
- **Resaltado**: recorte del elemento con un **margen blanco** (≈ 6–8 pt, el elemento se ve «sobre» una tarjeta
  blanca) y **borde rojo** `border/brand` 2 pt, radio según el elemento (≈ 16 en tarjetas; **círculo** para el
  FAB y el icono de compartir). Puede haber **dos** resaltados a la vez (TUT-02.4).
- **Tarjeta de ayuda**: blanca, radio `radius/md` (16, .fig), ancho 300 (TUT-03: la tarjeta del Hit menos 3 a cada lado), sombra suave;
  colocada encima o debajo del elemento según el hueco (sin flecha):
  - Título en Saira Condensed ExtraBold mayúsculas (≈ 20).
  - Texto Barlow 14 gris oscuro, hasta 3 líneas.
  - Fila inferior: «Saltar» (texto, izquierda) · DS `Page Indicator` de 4 puntos (el activo rojo, los otros
    gris claro; centro) · botón rojo pequeño «Siguiente» (en el último paso «Entendido») a la derecha
    (≈ 28 pt de alto, radio ≈ 8, texto blanco mayúsculas).
- **Interacción**: «Siguiente» → paso siguiente; «Entendido» → cierra; «Saltar» → cierra todo el tutorial. Ambos
  lo marcan como visto. Tocar el scrim o el elemento: no especificado (propuesta: no hace nada). Atrás del
  sistema = «Saltar» (propuesta). Si el elemento no está visible (lista desplazada), hacer scroll hasta arriba
  antes de mostrarlo. Accesibilidad: anunciar «paso X de 4» (DS Page Indicator).
- **Gestos animados** (TUT-03.1/03.2): círculo rojo ≈ 64 pt con icono de mano blanca y flechas blancas a los lados
  (← → o ↑ ↓). Propuesta: la mano se desplaza en la dirección de las flechas en bucle suave.
- **Cuándo salen y cómo se recuerdan** (no lo dice el Figma; propuesta): la primera vez que se abre cada pantalla
  con sesión en ese dispositivo (TUT-01 al entrar en Ranking, también justo tras «¡Ficha completa!»; TUT-02 al
  abrir el Perfil propio; TUT-03 al abrir el visor de un Hit). Bandera local por tutorial en DataStore con claves
  nuevas de la 4.0 (`tutorial_ranking_v4`, `tutorial_profile_v4`, `tutorial_hit_v4`), así quien viene de la 3.x
  también los ve. No hay API (P18). No se puede volver a ver desde Ajustes (no está en el Figma).

### TUT-01 — Recorrido de Ranking (5 pasos)

Descripción (literal): «Recorrido de bienvenida del Ranking: ejercicios, Subir Hit, ranking y filtros. Android.»

| Paso | Marco | Resalta | Tarjeta (textos literales) | Botón |
|---|---|---|---|---|
| 1 · Bienvenida | x520 | — (tarjeta a pantalla casi completa) | ver abajo | «Empezar» |
| 2 · Ejercicios | x1030 | Hero del ejercicio (carrusel «Powerhit · Sentadilla · 1.412 competidores · Ver todos»), rectángulo | «Elige tu ejercicio» · «12 rankings donde medir tu fuerza en POWERHIT, CROSSHIT y STREETHIT. Explóralos.» Tarjeta debajo del hero. Punto 1/4 | «Siguiente» |
| 3 · Subir Hit | x1540 | FAB «+», círculo | «Sube tu primer Hit» · «Un Hit es un levantamiento en vídeo que entra en el ranking. Súbelo.» Tarjeta encima-izquierda del FAB. Punto 2/4 | «Siguiente» |
| 4 · Ranking | x2050 | Lista del ranking (filas 1–5), rectángulo | «Escala puestos del ranking» · «Así se ve cuando compites: tu posición, lo que has levantado y tus HitPoints. Pulsa una fila para ver el vídeo.» Tarjeta encima de la lista. Punto 3/4 | «Siguiente» |
| 5 · Filtros | x2560 | Fila de chips (Orden, Género, Nivel…), rectángulo | «Personaliza el ranking» · «Elige criterios como género, edad o nivel y configura el ranking a tu gusto.» Tarjeta debajo de los chips. Punto 4/4 | «Entendido» |

**Paso 1 · Bienvenida** (x520): sobre el Ranking oscurecido, tarjeta negra de x+16 a x+374 y de y ≈ 96 (bajo la
cabecera «Ranking») a y ≈ 776 (deja ver la tab bar), radio ≈ 24. Contenido: logotipo «HitBosss» arriba a la
izquierda; «Saltar» arriba a la derecha (blanco); ilustración a sangre (monumento con la «S» roja, corona y
estandartes); titular «DEMUESTRA» (blanco) / «TU **FUERZA.**» («FUERZA.» en rojo), Saira Condensed ExtraBold
≈ 48; texto «Sube tu Hit y compite.»; Button Primary «Empezar». Textos: «Saltar» · «DEMUESTRA» · «TU FUERZA.» ·
«Sube tu Hit y compite.» · «Empezar». «Empezar» → paso 2; «Saltar» → cierra todo.

### TUT-02 — Recorrido de Perfil (4 pasos)

Descripción (literal): «Recorrido del Perfil: peso total acumulado, ejercicio estrella, ranking global y cómo
compartir tu perfil con tu cromo. Android.» Pantalla de fondo: Perfil propio (cabecera oscura con «Perfil»,
compartir, editar, ajustes; ficha; pestañas «Resumen / Hits / Progreso»; «Estadísticas» con KG/HP).

| Paso | Marco | Resalta | Tarjeta (textos literales) | Botón |
|---|---|---|---|---|
| 1 · Peso total | x520 | Tarjeta «Peso total acumulado · En 9 ejercicios · 1.269,8 KG» | «Peso total acumulado» · «La suma del peso de todos tus Hits que compiten en el ranking.» Encima. Punto 1/4 | «Siguiente» |
| 2 · Ejercicio estrella | x1030 | Celda «Ejercicio estrella · Peso muerto · 262,5 KG» | «Ejercicio estrella» · «El ejercicio en el que más peso has levantado.» Encima. Punto 2/4 | «Siguiente» |
| 3 · Ranking global | x1540 | Celda «Ranking global · #7 · de 18.492» | «Ranking global» · «Tu posición en el ranking de peso total acumulado.» Encima. Punto 3/4 | «Siguiente» |
| 4 · Compartir y cromo | x2050 | Icono de compartir de la cabecera (círculo) **y** el cromo dentro de la hoja «Compartir perfil» abierta | «Comparte tu perfil» · «Pulsa Compartir y verás tu cromo. Guárdalo o publícalo en tus redes para que más gente vea tu perfil.» Abajo, sobre los botones de la hoja. Punto 4/4 | «Entendido» |

En el paso 4 la hoja está **abierta** («Compartir perfil» / «Cerrar», cromo, botones «Stories», «WhatsApp»,
«Más», «Guardar», «Copiar enlace»): el tutorial la abre él mismo (propuesta) y la cierra al terminar.

### TUT-03 — Recorrido de Comprobar hit (4 pasos)

Descripción (literal): «Recorrido de Comprobar hit: deslizar entre Hits y entre usuarios, comprobar el peso
(discos y barra) y compartir el Hit. Android.» Pantalla de fondo: visor del Hit (cabecera «← {usuario} · 4 Hits
subidos · Ver perfil» con avatar; tarjeta del Hit «Powerhit · Sentadilla · #16», play, acciones laterales «Peso»,
«Compartir», «Denunciar»; debajo «Peso levantado 152,5 KG · HitPoints 90,2 HP · Avanzado · Desde 140 kg»;
indicador de páginas).

| Paso | Marco | Resalta | Tarjeta (textos literales) | Botón |
|---|---|---|---|---|
| 1 · Deslizar | x520 | Toda la tarjeta del Hit + gesto ← mano → | «Desliza entre Hits» · «Desliza hacia los lados para ver los demás Hits de este usuario.» Dentro del resalte, abajo. Punto 1/4 | «Siguiente» |
| 2 · Cambiar de usuario | x1030 | Toda la tarjeta + gesto ↑ mano ↓ | «Cambia de usuario» · «Desliza hacia arriba o abajo para ir al usuario anterior o siguiente.» Punto 2/4 | «Siguiente» |
| 3 · Peso | x1540 | Acción «Peso» (rectángulo redondeado) | «Comprueba el peso» · «Toca Peso para ver la comprobación: cuánto pesan los discos y la barra.» Punto 3/4 | «Siguiente» |
| 4 · Compartir | x2050 | Acción «Compartir» | «Comparte tu Hit» · «Toca Compartir para enviar tu Hit a tus redes sociales y que lo vean más personas.» Punto 4/4 | «Entendido» |

Textos comunes: «Saltar», «Siguiente», «Entendido».

---

## Huecos frente al API

1. **Código de 5 dígitos** (LOG-08.4–08.7): no hay endpoint; Firebase solo envía enlaces. `sources.md` lo deja
   para «Después» y P18 dice «Login sin cambios de API». Propuesta 4.0: enlace de Firebase + App Link
   (`assetlinks.json`, P17) + `confirmPasswordReset` en 08.8. **No se hace (F15.18)**: `hitbosss.app` no existe; el
   enlace del correo abre la página de Firebase, como en la 3.x. Tampoco se puede cumplir «diferente a las
   anteriores» (Firebase no guarda historial).
2. **Formato del nombre**: el Figma dice 25 caracteres y «Letras, números y guion bajo»; D14 y el OpenAPI dicen
   3–16 y también «.» (sin empezar/acabar ni repetir). El error `USERNAME_INVALID` tiene copy en el contrato pero
   no pantalla en el Figma. Propuesta: mandar D14 (es la BBDD) y cambiar contador a «/16» y la ayuda.
3. **Mayúsculas en el nombre**: la disponibilidad es por coincidencia **exacta y sensible a mayúsculas** («como la
   BBDD»), pero el estilo pinta los nombres siempre en mayúsculas: «Marcos_82» y «marcos_82» serían dos usuarios
   que se ven idénticos. Propuesta: pasar a minúsculas al escribir, o que backend haga la unicidad sin distinguir
   mayúsculas. Decisión de José/backend.
4. **`measurement_system` no se guarda al crear**: `POST /api/users/{id}` recibe `unit` pero solo lo usa para
   convertir. Hace falta un `PATCH /personal-info` con `measurementSystem` después (y para la foto).
5. **Dos selectores de unidad** (CM/FT y KG/LB) frente a **un solo** `unit` / `measurementSystem` en el API.
   Propuesta: o se enlazan (cambiar uno cambia el otro) o el de peso decide el sistema y la altura se convierte
   antes de enviar.
6. **Bug actual que no hay que copiar**: `CompleteProfileViewModel` envía cm y kg con `unit = "imperial"` cuando
   el usuario elige imperial; el servidor los interpreta como pulgadas y libras.
7. **Correo ya registrado sin dar pistas**: con Firebase el registro devuelve `EMAIL_ALREADY_IN_USE`; el Figma
   pide no confirmarlo y lo deja como «Decisión de backend» (respuesta igual + email de confirmación).
8. **Reglas de contraseña** (8+, mayúscula, minúscula, número, especial): solo en cliente. Para imponerlas también
   en servidor, activar la política de contraseñas de Firebase (consola, no API). Las cuentas antiguas con
   contraseñas más débiles deben poder seguir entrando (no validar formato al iniciar sesión).
9. **Apple en Android**: sin cambios de API, pero exige configurar el proveedor Apple en Firebase (Services ID,
   URL de retorno). Hoy los usuarios que se registraron con Apple en iOS no pueden entrar en Android.
10. **Consentimientos** (política y términos): no se guardan en ningún sitio; no hay endpoint.
11. **Tutoriales y novedades**: estado solo local (no se sincroniza entre dispositivos); no hay API.
12. **Consentimiento de analítica en la UE** (Consent Mode, `sources.md`): no hay pantalla en el Figma.
13. **Edad mínima**: ni el Figma ni el API la fijan.
14. **Sesión caducada / `AUTH_INVALID`** (P3, todo pide sesión): el diseño está en el Flujo 10, no exportado.
    → **Resuelto**: LOG-10.3/10.4 (F15.5). Mantenimiento sigue sin API: D4 → API F6.16.

## Preguntas y contradicciones del Figma

1. **Apple en Android**: el Figma Android (Flujos 02, 03, 04, 05, 07, 08) y el DS «Botón social» (Android e iOS
   idénticos) dibujan Apple; ADR 002 dice «Apple no aplica». ¿Se implementa Apple con Firebase en Android?
2. **Flujo 10 · Invitado y sesión** (Indice/Área · Login r0c0, 4 pantallas: entrar sin cuenta, sesión caducada,
   actualización obligatoria, mantenimiento) no está en el export. P3 elimina el invitado. ¿Hay diseño de
   actualización obligatoria, mantenimiento y sesión caducada? (Hoy: `ForceUpdateScreen` sin Figma.) → **Resuelta**:
   Figma 2026-11-28, LOG-10.1–10.4.
3. Indice/Área · Login: Flujo 01 «…o entrar como invitado» y Flujo 03 «2 pantallas: correo no registrado y
   contraseña incorrecta»; los flujos exportados no tienen invitado y el 03 tiene 1 pantalla genérica. Se toma
   lo exportado.
4. LOG-03.A (r0c0): solo el campo contraseña se marca en error, el correo no. ¿Marcar los dos?
5. LOG-02.2 y LOG-05.2: el botón principal está activo con los campos vacíos. ¿Activo siempre (y qué pasa al
   tocarlo vacío) o deshabilitado hasta que el formulario sea válido (como hoy en Android y en la Ficha)?
6. LOG-05: no se dibujan «las contraseñas no coinciden», casillas sin marcar al pulsar «Crear cuenta», ni cargando
   / sin conexión. ¿Textos? (Existe hoy «Las contraseñas no coinciden».)
7. LOG-05.4 (Flujo 05 r0c2): la contraseña se ve en claro («Contraseña12») y no hay icono de ver/ocultar en
   ninguna pantalla. ¿Lleva botón de mostrar contraseña?
8. LOG-05.3 (Flujo 05 r0c1–c2): el error de correo aparece con la contraseña aún vacía, como si se comprobara
   antes de enviar. Con Firebase solo se sabe al enviar. ¿Vale que salga al pulsar «Crear cuenta»? ¿Cuándo
   aparece la lista de requisitos (al salir del campo, al enviar, en vivo)?
9. Nombre de usuario (Flujo 06 r0c1–r0c2): contador «0/25» y «Letras, números y guion bajo» frente a D14
   (3–16, admite «.»). ¿Se corrige el Figma? ¿Minúsculas forzadas? Faltan los estados «formato no válido»,
   «comprobando» y «sin conexión».
10. LOG-06.1 (Flujo 06 r1c0): el botón dice «Crear mi ficha» y la nota y la flecha dicen «Completar mi ficha».
    ¿Cuál es?
11. LOG-06.5 → 06.6 (Flujo 06 r0c3): tras «Ahora no» la tarjeta de 06.6 muestra una foto. ¿Error del dibujo? ¿Qué
    pasa al elegir foto (recorte circular, vuelve a 06.5 con la foto y aparece «Continuar», o avanza sola)? ¿La
    insignia «+» del avatar se puede tocar?
12. País (Flujo 06 r0c4): la flecha dice «Elige España» pero se elige Francia; en 06.8 el orden es «Chile,
    Colombia, Francia, Italia, España» (en 06.6 es alfabético); 06.8 no dibuja «Continuar» y usa la tarjeta
    compacta. ¿Cuándo se compacta la tarjeta (al hacer scroll, con teclado, siempre en País)?
13. Género: solo «Hombre» y «Mujer». ¿Confirmado? (El API acepta cualquier texto; D2 habla de «otro».)
14. Fecha (Flujo 06 r0c5): ¿valor inicial vacío o una fecha por defecto? ¿Edad mínima / fecha máxima? Los tres
    campos se dibujan como números grandes: ¿abren el selector del sistema (como dice la nota) o son ruedas?
15. Altura y peso: ¿rangos y valores iniciales? ¿Formato de «FT» (5'11")? ¿Peso con decimales (el dibujo usa
    enteros; hoy hay decimales)? ¿Los dos selectores de unidad van enlazados?
16. LOG-06.13 (Flujo 06 r0c7): la nota dice «invita a subir un primer Hit o a ver el ranking», pero solo hay
    «Aceptar» (la flecha dice «Ver ranking»). ¿Falta un botón «Subir Hit»?
17. Guardado de la ficha: no hay estado de carga ni de error. ¿Qué se enseña si falla `POST /users` o la subida de
    la foto?
18. Atrás en el primer paso de la Ficha (la cuenta Firebase ya existe pero no la ficha): ¿cierra sesión y vuelve
    a Acceso, pide confirmación o no se permite?
19. LOG-07 (Flujo 07 r0c1–c2): «Continuar» de la hoja está activo con las casillas sin marcar; ¿qué hace
    «Cerrar» (y arrastrar la hoja)? La nota dice «sigue en 06.1» (bienvenida) pero la hoja se dibuja sobre 06.2.
    ¿«Política de privacidad» y «Términos…» son enlaces a los textos legales (aquí, en LOG-05 y en la nota de
    Acceso)? ¿Entrar con Google/Apple desde Iniciar sesión con una cuenta nueva (LOG-04) también pasa por la
    hoja?
20. LOG-08 (Flujo 08 r1c1–r1c5): el botón dice «Cambiar contraseña» en las tres etapas y las notas dicen
    «Restaurar contraseña». ¿El código se valida solo al escribir el 5.º dígito? ¿«Reenviar correo» tiene espera
    entre envíos? ¿Se muestran las reglas en la nueva contraseña? ¿Se hace el flujo con código en la 4.0 o el de
    enlace (Huecos 1)?
21. LOG-09: ¿cuándo y cuántas veces sale, y qué novedad lleva la 4.0? ¿Qué va primero si coincide con TUT-01?
22. Splash: LOG-01.1 (Flujo 01 r0c0/r1c0) dibuja la barra de estado **abajo** y sin la cuña roja final que sí
    tiene el storyboard; «Animaciones · Splash» dice «Primera apertura» y la Documentación «primera apertura y
    cada arranque» (se toma cada arranque en frío). El ejemplo de Compose/SwiftUI de la Documentación (r3c0)
    mantiene el logo al 170 % hasta 0,62 s y lo encoge de golpe; la tabla dice que cae de 170 % a 100 % entre
    0,36 y 0,62 s (se toma la tabla). La nota «Android: Splash Screen API con ese mismo fondo» no es posible
    (solo color + icono): se resuelve como en «Cómo se hace en Android». ¿«Versión 4.0» o «Versión 4.0.0»?
    ¿Transición del splash al destino?
23. LOG-01.A: ¿cuándo exactamente se muestra (arranque sin red y sin datos, antes o después de Acceso)?
24. Tutoriales: el índice (Área · Tutoriales) solo nombra el de Ranking; hay tres. Ninguno dice cuándo sale ni si
    se puede repetir. La tab bar dibujada tiene 4 pestañas con «Comunidad», pero P2/`sources.md`: Comunidad sale y
    la barra queda en 3. TUT-01.2 habla de «12 rankings» y «STREETHIT» (StreetHit es «Después»; el API v2 solo
    tiene powerlifting y crossfit). TUT-02.3 «Ranking global» y TUT-03.1 «Desliza entre Hits» eran de la 4.1
    según `sources.md` (TUT-03.1 hecho en F15.51: solo con más de un Hit en el carrusel). ¿Se quitan esos pasos en la 4.0? ¿Qué enseña TUT-02 a un usuario sin Hits?
25. Modo oscuro: Login, Ficha, Recuperar y tutoriales solo están en claro. ¿Se aplican los tokens Dark sin más?
26. Nota legal de Acceso («Al continuar aceptas…») y casillas obligatorias en Crear cuenta: ¿se mantienen las
    dos? ¿La nota lleva enlaces?
27. Textos en inglés: el Figma solo trae español. ¿De dónde salen las traducciones de los textos nuevos?

## Código Android actual

Rutas bajo `app/src/main/java/com/hitbosss/`.

| Pieza | Ruta | Qué se hace |
|---|---|---|
| Firebase Auth (correo, Google, reset, signOut) | `data/repository/AuthRepositoryImpl.kt`, `domain/repository/AuthRepository` | **Se reutiliza**. Añadir Apple (`OAuthProvider("apple.com")` + `startActivityForSignInWithProvider`) si se confirma, y `confirmPasswordReset` para el enlace. |
| Google con Credential Manager | `data/auth/GoogleAuthClient.kt` | **Se reutiliza** tal cual (`GetGoogleIdOption` + `GoogleIdTokenCredential`). |
| Doble capa Firebase + `/login` | `domain/usecase/AuthUseCases.kt` (`ResolvePostLoginUseCase`, reintento 1 s, STAY) y ADR 002 | **Se reutiliza**: no romper el «flujo crítico» (fallo de API ≠ no registrado). |
| Decisión de arranque | `presentation/feature/launch/LaunchViewModel.kt` (`needsForcedUpdate`, config → sesión → `/login`) | **Se reutiliza la lógica**; se añade la espera mínima de 1,7 s y el caso LOG-01.A. |
| Splash | `presentation/feature/launch/LaunchScreen.kt` (foto `im_launch` + spinner) | **Se rehace**: animación ANI-SPL; quitar el spinner; añadir `core-splashscreen` y el tema de arranque. |
| Acceso | `presentation/feature/auth/WelcomeScreen.kt` (carrusel con grupos y eventos) | **Se rehace** como LOG-01.2; el carrusel y sus imágenes `im_onboarding_*` desaparecen. |
| Iniciar sesión / Crear cuenta / Recuperar | `SignInScreen/ViewModel`, `SignUpScreen/ViewModel`, `RecoverPasswordScreen/ViewModel` | **Se rehacen** las pantallas; los ViewModels se adaptan: estado de carga «Entrando…», casillas, reglas de contraseña nuevas (hoy mínimo 6), snackbar con reintento, mensaje genérico de credenciales. |
| Mapeo de errores Firebase | `presentation/feature/auth/AuthCommon.kt` (`toAuthMessage`, `toRecoverMessage`) | **Se adapta**: `USER_NOT_FOUND`/`WRONG_PASSWORD`/`INVALID_CREDENTIAL` → el mensaje único de LOG-03.A; registro → «No hemos podido usar este correo…». |
| Textos legales | `presentation/feature/auth/LegalScreens.kt`, `LegalTexts.kt` (`LegalSheet.Privacy/Terms`) | **Se reutilizan** si las casillas/nota enlazan a los textos (Pregunta 19/26). |
| Completar perfil | `presentation/feature/profile/CompleteProfileScreen/ViewModel.kt` (6 pasos, `isValidUsername`, mapeo `USERNAME_TAKEN` / `USER_ALREADY_EXISTS`) | **Se rehace** como Ficha de 7 pasos con tarjeta. Se reutilizan `isValidUsername` (= D14) y el mapeo de 409. **No copiar** el envío de cm/kg con `unit=imperial` ni la fecha en medianoche local. Añadir disponibilidad v2 con debounce y el `PATCH` de `measurementSystem` + foto. |
| Países | `presentation/feature/settings/CountryData.kt` | **Se adapta**: nombres en el idioma de la app (hoy fijo en español), códigos en mayúsculas para el API. |
| Selector de fotos | patrón de `presentation/feature/settings/EditProfileScreen.kt` (`PickVisualMedia`) | **Se reutiliza** el patrón; añadir cámara (`TakePicture`). |
| Actualización obligatoria | `presentation/feature/forceupdate/ForceUpdateScreen.kt` | **Se adapta** al DS (sin diseño en el Figma). → LOG-10.1 con In-App Updates en F15.6. |
| Sesión caducada (4.0) | `presentation/navigation/SessionExpiry.kt`, `SessionViewModel.kt`, `feature/auth/SignIn*` | LOG-10.3/10.4 hechos en F15.5 (antes: Acceso con un Toast, F2.3). |
| Coach-marks | `presentation/feature/ranking/RankingOnboarding.kt` (`RankingOnboardingOverlay`, `TutorialTracker` en SharedPreferences `hitbosss_tutorial`, 4 pasos de la 3.x) | **Se rehace** el aspecto (tarjeta con Saltar + puntos + Siguiente/Entendido, margen blanco + borde rojo) y los pasos; se reutiliza la técnica (recorte con `Canvas`/`BlendMode.Clear`, posiciones con `onGloballyPositioned`). Persistencia a DataStore con claves nuevas; extraer a un componente común para los 3 tutoriales. |
| API Retrofit | `data/remote/HitbosssApi.kt` (`getConfig`, `checkUserExists`, `createUser`, `updateProfile`) | **Se reutiliza** v1. Añadir cliente v2 (`/api/v2`) con `checkUsernameAvailability`. No sobrescribir el User-Agent de OkHttp (C1). |
