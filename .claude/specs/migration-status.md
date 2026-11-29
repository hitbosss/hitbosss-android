# Estado de la app Android

> Estado vivo. Actualizar cuando una feature se complete o cambie el estado de deploy.
> Última actualización: 2026-11-25.

## Resumen

La migración iOS→Android (3.x) está **terminada** y publicada desde `develop`. El trabajo actual es la **4.0**
(rama `feature/4.0-android`): rediseño del Figma sobre el API v2, con claro y oscuro. F0–F10, F12.1–F12.2, F13, F14.1–F14.2 y F15 (salvo F15.6, F15.15 y F15.16, pendientes de puertas) hechas, salvo F9.4
(analítica, bloqueada por GA-ANALYTICS); F12.3–F12.4 descartadas (la optimización no cambia el API); falta la puerta GA-PRE (subida real en PRE y release interna en Play). La
versión vive en `app/build.gradle.kts` (local, ignorado; en la rama 4.0: 4.0.0 / versionCode 10; en `develop`:
3.0.2 / 9). `release` va **ofuscado con R8** (ADR-004).

## Features

| Feature | 3.x (`develop`) | 4.0 (`feature/4.0-android`) |
|---|---|---|
| Ranking (filtros, orden peso/HitPoints, búsqueda, Ver Hit) | ✅ (spec 3.x: feature-ranking.md) | ✅ F4, API v2 |
| Comunidad (grupos/eventos) | ✅ | ❌ eliminada (F0.5, API·P2) |
| Subida de Hits | ✅ multipart + foreground service (spec 3.x: feature-hit-pipeline.md) | ✅ F5, WorkManager + S3 firmado (ADR-006); pendiente GA-PRE |
| Progreso (Físico + Fuerza) | ✅ «Métricas» | ✅ F7 |
| Auth (Firebase + Google + `/login`) y ficha | ✅ | ✅ F3 (Apple fuera, B12) |
| Perfil (propio, ajeno, cromo, compartir Hit) | ✅ | ✅ F6 |
| Ajustes | ✅ | ✅ F8 |
| Tutoriales | ✅ onboarding del Ranking | ✅ F9 (coach-marks de Ranking, Mi perfil y Ver Hit) |
| Design System | ✅ `Hit*` solo claro | ✅ `Hb*` claro y oscuro (ADR-007); el 3.x borrado en F10.1 |
| i18n (es base + values-en) | ✅ (ADR-005) | ✅; inglés nuevo pendiente de revisión (GA-COPY) |
| Enlaces | ✅ `hitbosss://` | ✅ enlaces del API (`<api>/deeplink/hit\|profile/<id>`) → `hitbosss://hit\|profile/<id>` (F15.18; sin App Links) |
| Analítica | — | ⛔ F9.4 bloqueada (GA-ANALYTICS) |

## Ramas

- **`develop`**: la 3.x publicada. Contiene — la migración, la eliminación de la capa de use-cases (ADR-001
  enmienda), la sección de Métricas (antes en `feature/metrics`) y el untracking de artefactos (antes
  `slim_refactor`). Esas ramas ya se integraron/limpiaron; no existen sueltas.
- **`feature/4.0-android`** (activa): la 4.0, un commit local por tarea y tag `a4-f<n>-done` por fase. Nunca push ni
  merge sin José.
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
  obligatoria con el DS, sesión caducada → Acceso, conectividad y errores comunes, enlaces (`singleTop`; hoy `hitbosss://` por los enlaces del API, F15.18).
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
  Hits con filtro y paginación, Progreso), perfil de otro competidor (desde Ranking, Ver Hit o enlace de perfil (hoy `hitbosss://profile/<id>`, F15.18),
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
- **F10 Cierre** (F10.1–F10.3, F10.fix-1): fuera todo lo de la 3.x (DS `Hit*`/`HitPopup`, tema solo claro, fuentes Inter, endpoints
  v1 sin uso, `SavedHitStore`), release 4.0.0 / versionCode 10 con R8 comprobada (`qaRelease` contra el API local y
  `release` firmada sin ganchos), `adjustResize` y teclado físico en los formularios, recorrido F0–F9 en debug y
  `qaRelease` (`e2e/F10.md`; reducido: sin publicar ni repetir escrituras ya probadas en su fase) y documentación al
  día (este fichero, `architecture-map.md`, `CLAUDE.md`, ADR-006 y ADR-007). Pendiente: GA-PRE (subida real en PRE,
  aviso de S3 con la app cerrada, release interna), `MINIMUM_VERSION_ANDROID`, probar en un AVD de API 26–29 (no hay
  ninguno creado) y la pasada de optimización de llamadas al servidor (STATUS, «Para revisar al terminar la 4.0»). La
  ráfaga al cambiar el sistema de medida se juntó en F10.fix-1 (46 → 22 peticiones).

Los fixes de la 3.0.1 (bullet «Tú», clip de compartir, notificación de subida, R8) ya están commiteados en `develop`.
Pendiente de la 3.x: localización por fases (ADR-005); renumeración del ranking con filtros (feature-ranking.md).

## Dependencias externas / contraparte API

- **F12 Optimización de llamadas** (F12.1–F12.2, F12.fix-1; F12.3–F12.4 descartadas por José: sin cambios de API): recargas con motivo
  (`RefreshReason`), sistema de medida en la sesión (`MeasureSystemStore`) y caché en memoria de 60 s de páginas de ranking
  y fichas (`core/cache/MemoryCache`), vaciada por señal, por sesión y al tirar. Guardar peso 34 → 11 peticiones, cambio de
  sistema 28 → 21, Fuerza 6 → 3, volver a un ejercicio 0, Ver Hit → perfil 3 → 2, Ajustes 1 → 0 (`4.0/e2e/F12.md`). La build
  `staging` pasa a `com.hitbosss.pre` («HitBosss PRE»), con `-PpreAsPro` para salir como PRO contra PRE.
- **F13 Al día con el API del 2026-11-25** (F13.1–F13.2, F13.fix-1): Editar perfil con las 9 redes de la migración 0013
  y máximo 4 (errores `USER_SOCIALS_*` sin «Reintentar»); Ver Hit con carrusel de los Hits que cuentan del dueño
  (`ownerBests`, igual que iOS), vecinas sin fotograma para no descargar su vídeo (`4.0/e2e/F13.md`).
- **F14 Checklist automatizado con Maestro** (F14.1–F14.2): `maestro/` y `.claude/tools/checklist-auto.sh` lanzan el checklist de
  `docs/checklist-pruebas-4.0.md` en el móvil por USB con la build de los testers (PRE), solo lectura; informe ✅/❌/👤 por punto.
- **F15 Al día con el Figma del 2026-11-28** (F15.1–F15.5, F15.7–F15.14, F15.fix-1; decisiones D1–D10 en `4.0/tasks/F15.md`):
  imágenes nuevas, botón de red social, menú flotante del Hit (`HbFloatingMenu`), Hits archivados, sesión caducada, enlace no
  disponible, notificación de subida con 8 estados y Live Update en Android 16, Editar perfil con contador, calculadora como
  iOS, «Compartir un Hit» rediseñado (6 formatos y destinos) y fotos de progreso con reemplazar y borrar (`4.0/e2e/F15.md`).
- La API 3.0.0 está en PRO (rama `main` de `hitbosss-api`, desplegada). `MINIMUM_VERSION` de PRO sigue en
  2.1.0 a propósito hasta que la 3.x esté descargable en la tienda.
