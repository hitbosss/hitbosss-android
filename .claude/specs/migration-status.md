# Estado de la migración iOS → Android

> Estado vivo. Actualizar cuando una feature se complete o cambie el estado de deploy.
> Última actualización: 2026-11-18.

## Resumen

Migración iOS→Android **TERMINADA**. El trabajo actual son **fixes + features nuevas** y preparar el release
a la tienda. La versión vive en `app/build.gradle.kts` (local, ignorado; hoy 3.0.2 / versionCode 9). `release` va **ofuscado con R8** (ADR-004).

## Features

| Feature | Estado |
|---|---|
| Ranking (global, filtros, orden peso/Points, detalle) | ✅ (spec: feature-ranking.md) |
| Community (grupos/eventos) | ❌ eliminada en la 4.0 (F0.5, API·P2) |
| Hit (grabar + trim/pin + subida multipart idempotente + compartir/export + saved hits) | ✅ (spec: feature-hit-pipeline.md) |
| Métricas (Físico + Fuerza) | ✅ 3.x en develop; 4.0 «Progreso» hecho en F7 |
| Auth (Firebase + Google Sign-In + check-user-exists) | ✅ |
| ForceUpdate · Navigation root + MainTab · CompleteProfile · Profile · Settings | ✅ |
| Design system (theme + components) | ✅ 3.x; 4.0 (`Hb*`) hecho en F1 y en uso en las pantallas 4.0 (F3–F7) |
| i18n (es base + values-en) | ✅ base; migración por fases en curso (ADR-005) |
| Deeplinks | ✅ |

## Ramas

- **`develop`** (activa): contiene todo — la migración, la eliminación de la capa de use-cases (ADR-001
  enmienda), la sección de Métricas (antes en `feature/metrics`) y el untracking de artefactos (antes
  `slim_refactor`). Esas ramas ya se integraron/limpiaron; no existen sueltas.
- **iOS** counterpart: `../Hitbosss_iOS` rama `develop` (verificar que esté actualizada antes de paridad).

## 4.0 (rama `feature/4.0-android`)

Rediseño del Figma + API v2, por fases con tag local `a4-f<n>-done`. Estado vivo: `.claude/specs/4.0/STATUS.md`.
- **F0 Base** (`a4-f0-done`): Robolectric/Roborazzi y dependencias de test, `DEV_HOOKS` y buildType `qaRelease`,
  cliente v2 (tipos comunes, errores con `details`, cliente S3, formato de cifras), refresco de token ante 401 y
  `SessionEvents`, dev login para el emulador, y fuera Comunidad.
- **F1 Design System** (`a4-f1-done`): tokens claro/oscuro, Saira/Barlow, `HbTheme`/`HbText`, iconos y marca (launcher
  provisional), y todos los componentes `Hb*` del Figma con capturas Roborazzi comparadas con el Figma en claro y
  oscuro; 201 banderas; catálogo de depuración (`DEV_HOOKS`). Las pantallas siguen en la 3.x hasta F2–F8.
- **F2 Shell** (`a4-f2-done`): rutas tipadas y un grafo por área, barra de 3 pestañas (Ranking · Progreso · Perfil) con
  FAB «Subir Hit», `HbWindow` (480 centrado en ≥ 600 dp), splash con animación y arranque con topes, actualización
  obligatoria con el DS, sesión caducada → Acceso, conectividad y errores comunes, enlaces `hitbosss.app` (`singleTop`).
  Las pantallas de cada área siguen en la 3.x (en `LegacyScreen`) hasta F3–F8.
- **F3 Acceso y ficha** (`a4-f3-done`): Acceso (siempre oscura) y «Sin conexión» de la primera apertura, Iniciar sesión
  con correo y Google (errores de Firebase con su texto; `/login` fallido nunca manda a la ficha), Crear cuenta con las
  reglas de la contraseña y la hoja de términos (aceptación recordada por cuenta), Recuperar contraseña y el enlace de
  cambiarla, «Mostrar contraseña» en todos los campos, la ficha 4.0 entera (bienvenida, nombre con comprobación en vivo
  v2, foto, país, género, fecha, altura y peso con un solo sistema, B14) con `POST /users` + `PATCH personal-info` y
  «¡Ficha completa!», y «Novedades» de la actualización. Fuera de la 3.x: Welcome, CompleteProfile, WheelPicker,
  LegalFooter. Arreglados fallos de la 3.x publicada (hoja legal vacía, errores de Firebase que no llegaban, `/login`
  sin `isUserInApi` → ficha). Pendiente de backend: el alta no guarda `measurement_system` (STATUS, GA-G2).
- **F4 Ranking y Ver Hit** (`a4-f4-done`): Ranking 4.0 sobre el API v2 (ventana paginada, fila «Tú», franjas de nivel
  con la tabla local en kg/lbs/HitPoints y niveles libres), carrusel de ejercicios + hoja «Todos los ejercicios»,
  filtros (orden, género, nivel múltiple), lugar con «Actual» (ubicación con tope de 10 s y `PATCH personal-info`),
  búsqueda con debounce, Ver Hit (vídeo Media3, «Comprobar peso», denuncia con motivo y comentario), visor de la foto
  del competidor. Fuera de la 3.x: Ranking, `HitVideoDialog`, `VideoPlayer`, `reportHit` v1. Pendiente: perfil del
  competidor (F6.3), Q31, G9 (umbral de género en `HitDetail`).
- **F5 Subida de Hits** (`a4-f5-done`): almacén local de pendientes (migra los HITS guardados 3.x como borradores),
  subida v2 en WorkManager con reintentos y notificaciones, Subir Hit (ejercicio, peso con desglose, récord), grabación
  en dos pasos con CameraX, Revisar Hit (recorte y segmentos) y publicar, chip de subida y modal «Hit publicado», Hits
  pendientes (reintentar, borrar) y registros (guardar, editar, convertir en Hit; depende de F6.7 del API). Fuera de la 3.x:
  `HitUploadManager`/`HitUploadService`, `RecordHit`, `EditVideo` nuevo, «HITS guardados». Pendiente: GA-PRE (subida real
  en PRE), huérfanos sin meta, P33, editar el peso de un pendiente.
- **F6 Perfil** (`a4-f6-done`): mi ficha sobre el API v2 (cabecera, Resumen KG/HP con la regla Official, Mejores marcas,
  Hits con filtro y paginación, Progreso), perfil de otro competidor (desde Ranking, Ver Hit o enlace `hitbosss.app/<usuario>`,
  visor de foto, compartir enlace, denunciar, «ya no existe»), gestionar mis Hits (ocultar/mostrar, editar inicio, eliminar;
  provisional sin Figma), compartir perfil con el cromo (galería, Stories/WhatsApp/Más) y vídeo de Compartir Hit (Media3, sin
  música). Fuera de la 3.x: perfil viejo (grupos/eventos, TOP %), `EditVideo`, `HitActions`/`HitVideoBranding/Effects`, acciones
  v1 de Hit. Pendiente: «HITs ocultos» de Ajustes sigue 3.x (F8.4); assets del vídeo y del cromo (GA-DESIGN/GA-ASSETS); decisiones
  de José (disciplina incompleta, «Objetivo», B51 en Hits 3.x).
- **F7 Progreso** (`a4-f7-done`): Progreso 4.0 con selector Físico | Fuerza. Físico: medidas e IMC, composición, objetivos con
  historial, estadísticas y detalle de evolución (Semana/Mes/6 meses/Año) con registros (añadir, editar, borrar) y fotos de progreso
  (cámara y selector del sistema, compresión ≤ 5 MB, Individual y Comparado). Fuerza: objetivo, datos competitivos con «i», rival,
  evolución, nuevo registro y detalle con editar/borrar, «Convertir en Hit». Fuera de la 3.x: toda la sección de Métricas (pantallas,
  detalle, `LineChart`, endpoints sin uso). Probado en PRE (staging): subida real, ocultar/mostrar y denuncia (F5.fix-5 salió de ahí).
  Pendiente: redondeo silencioso del total en registros (P15/B45), P18 (filas Hit), desglose de registros (B20/GA-G2), idempotencia de
  `POST progress-photos` (API), inglés nuevo (GA-COPY).
- **F8 Ajustes** (`a4-f8-done`): Ajustes 4.0 (idioma del sistema, sistema de medida, cerrar sesión, eliminar cuenta), Editar
  perfil (foto, nombre en vivo, redes, datos personales), Privacidad con documentos legales únicos para Ajustes y Login (texto de
  iOS generado), Reglas, Guía para grabar por ejercicio (también desde Subir Hit), Calculadora de HitPoints, Soporte / Feedback /
  Invitar y Hits ocultos (en Privacidad). Fuera de la 3.x: todas las pantallas de Ajustes, tutoriales, `LegacyScreen`, lectura v1
  de ocultos. Pendiente: erratas legales en el xcstrings de iOS (antes de publicar), cuenta de Instagram, correo de soporte
  (help@ / soporte@), enlace de invitación propio, iconos de marca, decimales lbs (A19) y altura imperial (P17), Hits ocultos sin
  Figma (GA-DESIGN).
- **F9 Tutoriales y accesibilidad** (`a4-f9-done`): tutoriales (coach-marks) de Ranking, Mi perfil y Ver Hit, una vez cada
  uno; repaso de accesibilidad al 130 % y con TalkBack real (error de credenciales, chip de subida, badge), «Hit» en vez de
  «HIT», lista del inglés para GA-COPY (`copy-review.md`, 826 claves). Fuera de la 3.x: onboarding del Ranking y
  `TutorialTracker`. Pendiente: correcciones de inglés (F9.fix-copy, tras GA-COPY), analítica (F9.4, GA-ANALYTICS),
  ilustración de bienvenida (GA-ASSETS), TalkBack sobre el velo y teclado físico (F10.3).

Los fixes de la 3.0.1 (bullet «Tú», clip de compartir, notificación de subida, R8) ya están commiteados en `develop`.
Pendiente de la 3.x: localización por fases (ADR-005); renumeración del ranking con filtros (feature-ranking.md).

## Dependencias externas / contraparte API

- La API 3.0.0 está en PRO (rama `main` de `hitbosss-api`, desplegada). `MINIMUM_VERSION` de PRO sigue en
  2.1.0 a propósito hasta que la 3.x esté descargable en la tienda.
