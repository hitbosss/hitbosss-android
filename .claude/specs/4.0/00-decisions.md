# 4.0 Android — Decisiones (fuente única)

> Todo lo decidido para la app Android 4.0, en un solo sitio. Si otro documento contradice esta página, **manda
> esta página**. Si una tarea necesita algo que no está aquí ni en las specs de diseño, se para y se pregunta a José
> (no se inventa). Las decisiones del API se citan con su id del repo del API: `API·P2`, `API·D24`…
> (`/Users/joselopez/Documents/Fitboss/repos/hitbosss-api/.claude/specs/4.0/00-decisions.md`).

## 1. Producto (heredado del API: lo que cambia en la app)

| Id | Decisión | Qué implica en Android |
|---|---|---|
| API·P1 | La 4.0.0 rehace la app según el Figma y fuerza la actualización. Lo que no está en el Figma desaparece. | Se rehace toda la UI. La versión mínima la sube José en el API al publicar (`MINIMUM_VERSION_ANDROID`). |
| API·P2 | **Comunidad sale** (grupos, eventos, sus pestañas y enlaces). | Se borra todo el código de comunidad (F0.5). La barra queda en 3 pestañas + Subir Hit. Si alguna pantalla del Figma aún dibuja «Comunidad», manda P2 (ver A20). |
| API·P3 | Todo pide sesión; sin modo invitado. | Sin sesión no se entra a nada; 401 → refresco de token y, si falla, al login (A9). |
| API·P4–P8 | Ranking en servidor: órdenes kg/HitPoints, desempates, puestos únicos dentro de los filtros, buscar no cambia el puesto, HIT que cuenta = el de más peso, Official = suma. | La app **no ordena ni filtra ni numera**: pinta lo que devuelve `GET /v2/ranking`. Se borra `RankingSort.kt` y la lógica de filtros en cliente. |
| API·P9 | «Cerca» = 50 km desde la ubicación guardada; se pide al tocar «Cerca» la primera vez. | Permiso de ubicación al tocar Cerca → guardar con `PATCH /api/users/{id}/personal-info` (v1; el servidor redondea) → recargar. Sin ubicación: `RANK_NEAR_NO_LOCATION`. |
| API·P10 | Perfil con peso, altura y edad; nunca fecha de nacimiento. | La app no pinta fecha de nacimiento de nadie (la propia solo en editar perfil). |
| API·P11 | Peso del HIT = desglose (`bar`, `plates`); el servidor suma. | La app envía `load`, nunca el total ni HitPoints, nivel, puesto anterior. |
| API·P13 | HitPoints con el último peso corporal del usuario. | `USER_BODYWEIGHT_REQUIRED` → pedir el peso (flujo del Figma) y reintentar. |
| API·P14 | Guardar sin vídeo = entrenamiento v1 con `load`. | `POST /api/metrics/strength/{exercise}/trainings` con `load`. |
| API·P15 | Denuncias con motivo de lista cerrada + comentario ≤ 1000. | Motivos `inappropriate_content`, `spam`, `offensive_language`, `other`. |
| API·P16 | Pendientes que no se completan: el servidor los borra a los 14 días. | La copia local no se borra hasta que el servidor confirma (A10); pasado el plazo se vuelve a crear con el mismo `clientHitId` (lo reactiva el servidor). |
| API·P17 | Enlaces `hitbosss.app` con `assetlinks.json`. | App Links con `autoVerify`; el fichero lo publica José (puerta GA-LINKS). |
| API·P18 | Ajustes igual que hoy + Hits ocultos; Métricas igual que hoy; Login sin cambios de API. | Ajustes, Métricas y Login siguen en v1 salvo lo que diga el contrato v2 (disponibilidad de nombre, Hits ocultos). |
| API·P19 | Analítica = Firebase Analytics en las apps. | **Bloqueado** hasta que José decida (A16). |
| API·P20 | CDN para vídeos y fotos. | Nada en la app: las URLs llegan ya montadas (`videoUrl`, `profilePic`). |
| API·C5 | Miniaturas: las genera el dispositivo desde el vídeo. | Coil con `coil-video` (ya está) y caché en disco (A12). |
| API·C9 | La 4.0 traduce errores por `errorCode`, no por status. | `ApiError.errorCode` → copy (A8). |
| API·C17 | HITs antiguos sin `segments`: sin reproducción del pesaje, se muestra el desglose. | `segments == null` → Comprobar peso reproduce igual el vídeo entero (el de la 3.x ya empieza con el pesaje), sin etiqueta del tramo (B50, B55). |

## 2. Decisiones de Android (A1–A26)

Las marcadas **(revisable)** son valores por defecto que José puede cambiar sin rehacer nada grande.

| Id | Decisión | Por qué |
|---|---|---|
| A1 | **Fuente de verdad de la 4.0**: el Figma (a través de `design/*.md`) para pantallas, textos y comportamiento; el contrato v2 (`02-api-client.md` y el OpenAPI del API) para los datos. **iOS no es referencia en la 4.0** (no ha empezado su 4.0); la regla «Android espejo de iOS» vale para la 3.x. Lo que el Figma no cambia (doble capa de auth, remux compatible con iOS, idempotencia de la subida) se conserva de la 3.x. | El Figma documenta las dos plataformas, también Android. |
| A2 | **Git**: rama `feature/4.0-android`, que sale de `develop` (42a0d64) con los cambios de robustez de errores que había sin commitear (primer commit). Un commit local por tarea, tag `a4-fN-done` por fase. **Nunca push, nunca merge**, nunca `--force`. Commits sin `Co-Authored-By` ni mención a IA. Fuera de esta rama sigue la regla de no commitear Android. | Decisión de José (2026-11-17). |
| A3 | **Toolchain sin cambios**: AGP 8.13.2, Kotlin 2.1.0, Compose BOM 2024.12.01, Gradle 8.13, minSdk 26, target 36. Verificado: compila y pasan los tests. Subir versiones no entra en la 4.0 salvo que una tarea lo necesite de verdad (entonces es una tarea aparte con el OK de José). Las librerías nuevas se eligen en versiones compiladas con Kotlin ≤ 2.1 (ver 01-architecture §8, todas verificadas). | El ecosistema va por Kotlin 2.4 / BOM 2026: saltar dos años a mitad de un rediseño multiplica el riesgo. |
| A4 | **Rehacer por áreas, en el sitio** («strangler»). El Design System nuevo (`Hb*`) convive con el viejo (`Hit*`, `HitbosssType`, `Color.kt`) hasta la limpieza final (F10). Cada tarea de área **sustituye** su paquete `presentation/feature/<área>` y borra lo viejo de esa área en la misma tarea. La app compila y arranca al final de cada tarea. | Sin ramas largas dentro de la rama ni código muerto; siempre hay una app que probar. |
| A5 | **Tema claro y oscuro** según el sistema por defecto, con opción en Ajustes para elegir Sistema · Claro · Oscuro (José 2026-11-30, F15.25) (salvo que `design/foundations.md` o `settings.md` digan otra cosa). Se revoca «light-only» de la 3.x. `HbTheme` da los tokens por `CompositionLocal` y los mapea a `MaterialTheme` para que los componentes Material los usen. | El Figma está en Light · Dark (API·P1, plan del rediseño). |
| A6 | **Navegación**: `navigation-compose` 2.8.5 con **rutas tipadas** (`@Serializable`). Un fichero de grafo por área (`fun NavGraphBuilder.rankingGraph(...)`); `AppNavHost` solo los compone. La navegación se cablea en el grafo, nunca dentro de una pantalla (como hoy). | Ya disponible en la versión actual; evita cadenas de rutas a mano. |
| A7 | **Datos v2**: una interfaz Retrofit nueva `HitbosssApiV2` sobre el mismo OkHttp, base `<API_BASE_URL>v2/`. interfaz en `data/remote/HitbosssApiV2.kt`, DTOs en `data/remote/dto/v2/` (paquete cubierto por la keep-rule `data.remote.dto.**` de R8), mappers en `data/mapper/`, repositorios por área. Pesos en dominio como `Weight(value, unit)`. Lo que sigue en v1 se queda en `HitbosssApi`. Detalle en `02-api-client.md`. | Contrato separado (`API·D23`); v1 sigue igual para lo que no migra. |
| A8 | **Errores**: se amplía lo que ya hay (`core/network/ApiError.kt`, `ApiErrorMessages.kt`) con los códigos v2 (3022–3029, 7013–7015) y `details` (`field`, `reason`, `param`). Copy de los 4 con texto propio: el del Figma si lo dibuja; si no, el propuesto en el contrato v2 §1. Los demás, genérico. | `API·C9`. |
| A9 | **Sesión**: el token va en cada petición (como hoy). Ante 401, un `Authenticator` de OkHttp pide un token nuevo (`getIdToken(true)`) y repite **una vez**; si vuelve a fallar, cierra sesión y lleva al login. | Tokens de Firebase caducan a la hora; hoy no se refresca a la fuerza. **Superada en parte (F15.5)**: si el reintento falla, no se cierra sesión: diálogo «Sesión caducada» y, tras volver a entrar, se vuelve a la misma pantalla. |
| A10 | **Subida «ningún Hit se pierde»**: antes de cualquier llamada, la app copia el vídeo y los datos a un almacén local (`filesDir/pending/<clientHitId>/`). Un **WorkManager** (`CoroutineWorker` con `setForeground`, tipo `dataSync`) hace: `POST /v2/hits` → `PUT` a la URL firmada (cabeceras exactas, progreso) → `POST /complete` → borra la copia local **solo** cuando hay `HitDetail` publicado. Reintentos y errores en `01-architecture.md` §5. Sustituye a `HitUploadManager`/`HitUploadService`. | Sobrevive a cierres de la app y reinicios; restricciones de red y reintentos sin código propio. Verificado: `work-runtime-ktx` 2.10.0 + `hilt-work` 1.2.0 compilan. |
| A11 | **Vídeo**: se conservan CameraX (grabar), Media3 Transformer (recortar, exportar) y el remux de compatibilidad con iOS (quitar AMR, conservar rotación). Los «segmentos» del Figma se guardan en segundos del vídeo final: `weighInStart ≤ weighInEnd ≤ liftStart ≤ duración`. `performedAt` v2 = **fecha de grabación** en segundos Unix (`API·D5`); ya no es el segundo del vídeo. | Lo difícil ya funciona en la 3.x. |
| A12 | **Imágenes**: Coil 2.7 (ya está). Miniaturas de HIT desde `videoUrl` con `VideoFrameDecoder` de `coil-video` y caché en disco. | `API·C5`. |
| A13 | **Textos**: un fichero por área, `res/values/strings_<área>.xml` (es) y `res/values-en/strings_<área>.xml` (en), con prefijo de área en la clave. El español es el **literal del Figma**. El inglés lo escribe la tarea (iOS no tiene estos textos) y queda en la lista de revisión de `STATUS.md` (puerta GA-COPY). Las mayúsculas las pone el estilo, no el string. **Excepción**: los textos de error (`err_*`) y los comunes (`common_*`) se quedan en `values/strings.xml` y `values-en/strings.xml`, porque `hitbosss-api/scripts/gen-error-reference.js` los lee de ahí como fuente de los textos de error de las apps. | Evita conflictos en un `strings.xml` único; el Figma solo está en español. |
| A14 | **Iconos**: Material Symbols Sharp como vector drawables generados con `.claude/tools/symbols.py` (`ic_ms_<nombre>[_fill][_wNNN]`), sin dependencia de fuentes. Los iconos de marca y deporte, de los PDFs de Brand. | Verificado: se descargan del repo oficial y se pintan bien. |
| A15 | **Pantallas grandes** (plegables y tablets, `design/adaptive.md`): **(revisable)** la 4.0.0 sale con el layout compact en todos los tamaños (ancho máximo de contenido centrado si hace falta). Lo adaptativo es una fase aparte (F11) que José activa. | El plan del rediseño deja «iPhone Duo e iPad» para la 4.2; Android sigue la misma línea. |
| A16 | **Analítica (Firebase Analytics)**: **bloqueada** hasta que José decida (puede chocar con «no dar datos a terceros»). La tarea queda escrita y `blocked`. Nada más depende de ella. | Decisión de José (2026-11-17). |
| A17 | **Enlaces**: App Links `https://hitbosss.app/...` (perfil por nombre y HIT, según `design/profile.md` y `ranking.md`) con `autoVerify`. Hasta que exista `assetlinks.json` abren el navegador; la app ya los atiende si se abren con ella. El esquema `hitbosss://group|event` se borra con comunidad. | `API·P17`, `API·C10`. **Completada (F15.7)**: un perfil o Hit que no existe abre «Enlace no disponible». Formatos y deeplinks sin cambios (D7, 2026-11-28). **Superada (José 2026-11-29, F15.18)**: `hitbosss.app` no existe ni está previsto (desliz del diseño; D7 no aplica a ese dominio). Se comparten los enlaces del API `<base>/api/deeplink/hit|profile/<id>` (302 → `hitbosss://hit|profile/<id>`); sin App Links ni `assetlinks.json`; grupos y eventos no se atienden; «Crea una nueva contraseña» fuera (el correo abre la página de Firebase). |
| A18 | **Versión mínima**: `GET /api/config` decide por User-Agent (`okhttp` → Android). **No se toca el User-Agent por defecto de OkHttp** (hay test). La pantalla de actualizar es la del Figma si existe. | `API·C1`. **En revisión (F15.6)**: propuesta de actualización obligatoria con In-App Updates de Google Play, pendiente de aprobar. |
| A19 | **Unidades**: `unit` de cada petición = sistema de medida del usuario (`metric`/`imperial`, el de hoy). Formato al pintar: el de `design/foundations.md`/`ranking.md`; si no lo dicen, kg y lbs con máximo 1 decimal y coma decimal en español. En imperial las partes del desglose pueden no sumar exacto el total (lo avisa el API): se pinta el `total` del servidor. | Hallazgo del API (redondeo de lbs). |
| A20 | **Contradicciones del Figma**, por este orden: (1) una decisión de producto (API·P*, A*, B*) manda sobre cualquier dibujo; (2) entre la ficha de un componente y una pantalla, la **ficha manda en el aspecto** (medidas, colores, radios, tipografía) y la **pantalla manda en el contenido** (qué se muestra, textos, orden); (3) entre el dibujo y su nota («Qué ocurre», Desarrollo, Producto), manda la nota salvo que choque con el API; (4) una «Exploración» nunca manda; (5) si aun así no se puede decidir, la tarea se para y pregunta. Cada caso se anota en STATUS («Contradicciones resueltas»). | El Figma tiene decenas de contradicciones documentadas en las specs (§ «Preguntas»). |
| A21 | **Paginación**: `limit` 50, `offset` incremental al hacer scroll; «Tu puesto → Ver» calcula la página con `me.position`. Búsqueda (`q`) y comprobación de nombre con *debounce* de 400 ms y cancelando la petición anterior. | Límite de 50 peticiones/min por usuario (`API·D17`). |
| A22 | **Sin conexión**: estados de error y sin conexión del Figma; datos en memoria mientras la pantalla vive. «Último ranking sin conexión» es de la 4.1 (fuera). | Plan del rediseño. |
| A23 | **Pruebas** (detalle en `04-testing.md`): unitarias (JUnit + coroutines-test + Turbine), contrato con MockWebServer y los ejemplos del OpenAPI, **capturas Roborazzi en español** (`es-rES`) comparadas con el Figma, y de extremo a extremo en el emulador contra el API local con datos inventados. Una tarea de UI no está hecha sin su comparación con el Figma revisada. El **oscuro** de los componentes se compara con su ficha Light · Dark; el de las pantallas (el Figma solo las dibuja en claro) se revisa contra los tokens oscuros de `foundations.md`, sin comparación con el Figma. Las imágenes de referencia de Roborazzi **no se versionan** (`app/src/test/screenshots/` en `.gitignore`: serían cientos de MB); protegen de regresiones en esta máquina. Si José quiere versionarlas, Git LFS. | Lo que no se ve no se puede dar por bueno. |
| A24 | **`app/build.gradle.kts` está en `.gitignore`** (lleva la IP LAN y la versión). Cada dependencia nueva se añade **también** a `app/build.gradle.kts.example` (lo que se versiona), en el mismo commit. | Si no, la rama no se puede compilar desde un clon limpio. |
| A25 | **Ganchos de desarrollo** (`buildConfigField("boolean", "DEV_HOOKS", …)`): `true` en `debug`, `lan` y `qaRelease` (las que apuntan al API local); `false` en `staging`, `release` e `internal`. Van en `main` dentro de `if (BuildConfig.DEV_HOOKS)` (R8 los elimina en release; no se usan source sets propios, que no compilarían en los otros buildTypes): el dev login por intent, los `testTag` como resource-id y el **S3 falso**. El S3 falso está **siempre** activo con `DEV_HOOKS`: el `PUT` de la subida responde 200 sin salir del móvil, para que ninguna prueba contra el API local escriba en el bucket real. La única subida real se hace con `staging` en la puerta GA-PRE. Comprobación de que no están en release: `mapping.txt` + `dexdump` de build-tools. | `staging` es debuggable (`BuildConfig.DEBUG` no sirve para separar) y `qaRelease` no ve `src/debug`. |
| A26 | **Puertas que no paran fases**: una tarea marcada con GA-G2 o GA-DESIGN se implementa con su criterio provisional (B*) y queda `done`; lo que decida José entra después como tarea `F<n>.fix-…`. Solo quedan `gate`/`blocked` las tareas que no se pueden hacer sin la puerta (F9.4, F11). | Si no, una dependencia en `gate` bloquearía fases enteras. |

## 3. Reglas que no se negocian

1. **Nunca push ni merge**; commits solo en `feature/4.0-android`. Nada de `git add -A` a ciegas: nunca `.env*`,
   `google-services.json`, `keystore.properties`, `*.jks`, `app/build.gradle.kts`, capturas sueltas ni vídeos.
2. **Nunca se escriben datos de prueba en el bucket real `hitbosss-media`** ni en PRE/PRO. Una subida de verdad
   (PUT a S3) solo con permiso explícito de José en la puerta GA-PRE. Las pruebas de subida van contra MockWebServer y,
   en el emulador, con el S3 falso de A25. **Ojo: el API local usa las credenciales reales de `.env.pre`**: contra él,
   en el emulador **no** se sube ni se cambia ninguna foto (perfil ni progreso), **no** se borra un HIT publicado,
   **no** se cancela una subida pendiente y **no** se borra la cuenta (todo eso escribe o borra en el bucket real).
   **Autorización de José (2026-11-24, GA-PRE):** con el API ya en PRE, se puede probar contra PRE desde la build
   `staging` (sin DEV_HOOKS: S3 real), incluida una subida real de Hit, guardar datos, ocultar/mostrar y denunciar, con
   una cuenta de pruebas que **ya exista** en PRE (nunca se crean usuarios en Firebase, §3.3). Sigue prohibido contra PRE:
   borrar HITs publicados, cancelar pendientes ajenos a la prueba y borrar la cuenta. Nada contra PRO.
   Esos caminos se prueban con MockWebServer.
3. **Nunca se crean usuarios en Firebase** (es el mismo proyecto que PRO). La sesión de pruebas es la del usuario de
   pruebas que ya existe (`.claude/tools/dev-login.sh`). En el emulador nunca se tocan los botones de Google/Apple ni
   se envía el formulario de crear cuenta (crearían el usuario); esos flujos se prueban con tests.
4. **Flujos críticos** (de la 3.x, siguen): auth en dos capas (si `GET /login` falla, no se asume que el usuario no
   existe) y la subida (nunca se pierde un vídeo; idempotencia por `clientHitId`).
5. **Privacidad**: la app no guarda ni pinta fecha de nacimiento ni coordenadas de otros usuarios; no se loguean
   tokens ni URLs firmadas.
6. **Release**: cada DTO nuevo pasa `assembleRelease` con R8 (ADR-004) al cerrar la fase.
7. Sin nombres de terceros (socios, diseñadores, usuarios reales) en código, commits, specs ni skills. José aparece
   en los documentos internos como quien decide; nunca en código ni commits. Los nombres de ejemplo del Figma
   («Marcos Vidal», «laser»…) son inventados y pueden usarse en tests y capturas.

## 4. Huecos y contradicciones del Figma: qué se hace por defecto (B1–B54)

> Las specs de diseño dejan ~300 preguntas (sección «Preguntas» de cada una). Para no parar el desarrollo, estas son
> las respuestas por defecto (2026-11-17), **todas revisables por José**. Las que dependen del API llevan `GA-G2`
> (`05-api-gaps.md`); las de diseño, `GA-DESIGN` (lista «Para diseño» de STATUS). Si una pregunta de una spec no está
> aquí, se aplica A20; si A20 no basta, se pregunta.

| Id | Tema | Por defecto |
|---|---|---|
| B1 | Barra y FAB | 3 pestañas **Ranking · Progreso · Perfil** (NavigationBar de M3 del DS; iconos `leaderboard`, `monitoring`, `account_circle`, provisionales: GA-DESIGN). «Subir Hit» = FAB **solo en Ranking**, como el Figma Android |
| B2 | Comunidad dibujada | No se construye nada de Comunidad que aparezca en el Figma: pestaña, rail con Comunidad, pestañas Grupos/Eventos de Hits pendientes, «círculo» en la búsqueda, filtro Círculo (API·P2) |
| B3 | StreetHIT / BodyHIT | Fuera de la 4.0.0 en todas partes: Dominada, Muscle-up, Fondo, sección y disciplina, guía, tutoriales, cromo. Carrusel del ranking de 9 páginas. Nombres de disciplina como el Figma: **PowerHIT** (`powerlifting`) y **CrossHIT** (`crossfit`) |
| B4 | Lo dibujado que es de la 4.1 | No se construye: ranking global (celda «#n de N» y pantalla), cara a cara, deslizar entre Hits, ranking guardado sin conexión, código de 5 dígitos, filtro y sello «Verificado». Sus accesos se quitan **Superada en parte (F13)**: deslizar entre Hits ya se hace (carrusel de Ver Hit, como iOS). |
| B5 | Gestionar Hits propios y Hits ocultos (P18, sin pantallas en el Figma) | UI mínima con componentes del DS: menú ⋯ en un Hit propio (Ocultar/Mostrar, Editar inicio, Eliminar con Dialog Destructive) y «Hits ocultos» en Ajustes › Privacidad (lista, mostrar, borrar). GA-DESIGN **Superada (F15.3/F15.4, Figma 2026-11-28)**: menú flotante del Hit, «Archivar» con «Deshacer» y «Hits archivados» en Ajustes. |
| B6 | Estados no dibujados | Cargando, error, sin conexión, vacío, sesión caducada, actualización obligatoria y estados en pantalla ancha: con Skeleton, Empty State (sus 7 tipos), Toast y Alert del DS, imitando el estado dibujado más parecido. Lista en STATUS «Para diseño» **Superada en parte (F15)**: ya están dibujados y hechos sesión caducada (F15.5), permiso de cámara (F15.9), «Preparando tu vídeo» y su error (F15.13d) y mantenimiento (F15.16). |
| B7 | Tokens cuyo rótulo no cuadra con la muestra | Vale la **muestra**: `content/tertiary` claro #6B6B6B, `content/warning` oscuro #FDDDB6, `metal/*-surface` oscuro (#4E4731, #484B4E, #4B4137) |
| B8 | Avatar sin foto | Iniciales sobre `bg/inverse` (regla de Perfil F03); sin el placeholder «S» de la 3.x; sin foto, tocar no abre el visor |
| B9 | Piezas siempre oscuras | Hero, Header Compact, visor de foto y notificación de subida van con `HbTheme(darkTheme = true)` |
| B10 | Glass de iOS («Ver todos» del Hero, botones Glass) | Relleno sólido del DS sin desenfoque (#1C1C1C al 20 % sobre la foto o el equivalente que dé `ds-actions.md`) |
| B11 | Nombre de usuario | Formato D14 del API (3–16; letras, números, `.` y `_` en medio sin repetir), contador «/16», error `USERNAME_INVALID` con el copy del contrato. Mayúsculas **como hoy** (se distinguen) hasta que José/backend decidan (GA-G2: «Marcos_82» y «marcos_82» se ven iguales) |
| B12 | Apple en Android | Fuera hasta que José decida (exige configurar el proveedor en Firebase; ADR-002). Los botones de Apple no se muestran en Android |
| B13 | Recuperar contraseña | Enlace de Firebase (como hoy). «Crea una nueva contraseña» dentro de la app solo cuando el enlace abra la app (App Link, GA-LINKS); sin código de 5 dígitos |
| B14 | Ficha de competición | `POST /api/users/{id}` y después `PATCH personal-info` con `measurementSystem` y foto. Un solo sistema de medida (el selector de peso decide; la altura se convierte); valores enviados en la unidad declarada (no repetir el bug de la 3.x) |
| B15 | Splash | `core-splashscreen` (color + icono transparente) y la animación propia en Compose de `login.md`; sin animación con «Quitar animaciones» |
| B16 | Tutoriales y novedades | Estado en local con claves nuevas de la 4.0. Tutoriales una vez, saltables. Novedades una vez por versión y solo a quien actualiza |
| B17 | Modal «Hit publicado» | `username` en vez de nombre completo; sin «↑ +x HP» hasta que el API dé la mejora de HitPoints (GA-G2); si `position` es `null` (no es el Hit que cuenta), sin puesto (y la notificación dice «Hit publicado» sin puesto) |
| B18 | Niveles fuera del API (nivel en vivo en Subir Hit, umbrales de las franjas y de Ver Hit) | Tabla local copiada de `hitbosss-api/src/utils/helpers/getLevels.js` (Anexo A de `ranking.md`) con test de paridad; en lbs, convertida. GA-G2 por si backend prefiere un endpoint |
| B19 | Registro recién guardado (el API no devuelve id) | La app lee la evolución del ejercicio antes de guardar (mejor marca previa, para «Nueva marca personal») y después (localiza el registro nuevo, para «Editar»). «Convertir en Hit» **no** borra el registro (punto duplicado aceptado, sin riesgo de perder datos) hasta que exista `trainingId` (GA-G2) |
| B20 | Desglose de un registro | Solo el total (API·D19): «Ver/Editar registro» muestran y editan el total; no se cambia el ejercicio al editar. GA-G2 |
| B21 | Grasa en % | La UI la pide y la pinta en %; la conversión con la masa del API (`fat_kg` ↔ %, con el peso del mismo día) vive en **una** función. **Bloqueante de producto** (GA-G2): iOS 3.x guardó % en ese campo y los datos pueden estar mezclados |
| B22 | Fechas de Métricas | Registros físicos con fecha de hoy, no editable; editar = solo el valor. Sin «Fecha límite» en objetivos (físico y fuerza). GA-G2 |
| B23 | Fotos de progreso | Selector de fotos del sistema (sin permiso: no se hace «Necesitamos tus fotos») o cámara; compresión a ≤ 5 MB; sin borrar foto (no está en el Figma, API·P1) **Superada (D9, F15.14)**: las fotos se borran o se reemplazan con pulsación larga, como iOS. |
| B24 | Idioma en Android 8–12 | Diálogo del Figma y, al aceptar, ajustes de idioma **del sistema** (`ACTION_LOCALE_SETTINGS`); en 13+, los de la app |
| B25 | Editar perfil sin soporte del API | Sin «Eliminar foto», sin quitar la última red, sin YouTube/Strava hasta que el API lo permita (GA-G2) **Superada (API F6.13/F6.15)**: «Eliminar foto» (F15.15), quitar la última red y las 9 redes (F13). |
| B26 | Invitar y compartir sin ruta propia | Enlace de Google Play con el texto del Figma; «Stories»/«WhatsApp» con intent a esa app si está instalada y, si no, la hoja del sistema |
| B27 | Correo de soporte | El actual de la 3.x hasta que José confirme el del Figma |
| B28 | Textos legales | Maqueta del Figma con el texto **completo** es/en de iOS (`Legal+Localizable.xcstrings`), sacado con script |
| B29 | Calculadora de HitPoints | Sin `Tag` de nivel (no hay tabla de niveles sin ejercicio) **Superada (D5, F15.11)**: selector de ejercicio y `Tag` de nivel, como iOS. |
| B30 | Notificación de subida | Plantilla del sistema (icono y acento), **una** notificación que cambia de estado, canal silencioso visible en bloqueo para el progreso y canal de importancia alta para error/cancelada. **Sin Live Update de Android 16** en la 4.0.0 (`core-ktx` 1.15 no lo trae, A3, y no hay emulador API 36 para probarlo) **Superada (D6, F15.12)**: chip de Live Update en Android 16 con `Notification.Builder` nativo y vuelta a la notificación normal si falla. |
| B31 | Toast | Snackbar inferior en Android (manda la ficha del DS aunque algún flujo lo pinte arriba); 4 s sin acción, 8 s con acción |
| B32 | Pantallas ≥ 600 dp en la 4.0.0 | Layout compact centrado con ancho máximo de 480 dp (también hojas y diálogos); `HbWindowLayout` preparado para F11 |
| B33 | Próximo rival y % de ranking (Fuerza) | Con `GET /v2/ranking/{sport}/{exercise}` en la vista sin filtros (API·D4): `me.position` y la fila anterior; top % = `ceil(position / total × 100)` |
| B34 | Total acumulado y RK del perfil | Regla de Official (API·D3) en kilos y en HitPoints; RK propio por disciplina = `me.position` del ranking `official` sin filtros; en el perfil ajeno, sin RK |
| B35 | Hits ocultos en el perfil propio | No cuentan en «Superados» ni en los totales (se filtran por `isHidden`) hasta que el API tenga un parámetro (GA-G2) **Confirmada (D1, 2026-11-28)**: los ocultos pasan a llamarse archivados (F15.4) y siguen sin contar. |
| B36 | Miniatura de un Hit | Fotograma al 50 % del vídeo hasta que `HitSummary` traiga `liftStart` (GA-G2) |
| B37 | Rangos de nivel con Género = Ambos | Sin franjas ni rangos (el ranking mixto no lleva cabeceras, como dice la nota de Producto) |
| B38 | Hits guardados en la 3.x | Pasan a Hits pendientes como borrador para revisar (segmentos y peso) antes de subir; nunca se borran sin subir o sin que el usuario lo pida |
| B39 | `last-load` nulo | Barra 20 kg (45 lb) y discos vacíos |
| B40 | Peso corporal antes de grabar | Si el perfil no tiene peso, aviso con el copy de `USER_BODYWEIGHT_REQUIRED` y acción a Progreso › Físico; no se graba hasta tenerlo |
| B41 | Límites de grabación | Máximo 2:30 (como la 3.x) con aviso al llegar; 720p con bitrate fijado a ~6 Mbps (`Recorder.Builder().setTargetVideoEncodingBitRate`) para que 2:30 quede en ~115 MB, lejos del tope de 200 MB del API (hoy no se fija y según el móvil puede rozarlo); si aun así el fichero pasa de 200 MB no se sube (aviso de `PAYLOAD_TOO_LARGE`); micrófono denegado → graba sin audio |
| B42 | Recorte y segmentos | Las asas del recorte no cruzan el marcador: inicio del recorte < «Inicio» ≤ fin del recorte − 1 s. Segundos recalculados sobre el vídeo recortado (B55) |
| B43 | Icono del launcher | Adaptive icon: fondo #E00038, isotipo blanco, capa monocroma; icono de notificación = silueta blanca. GA-DESIGN |
| B44 | Exercise Selector | Dos disposiciones: la de la ficha (a todo ancho) y la de Subir Hit (flecha junto al nombre) |
| B45 | Botones de enviar con el formulario incompleto | Deshabilitados hasta que el formulario es válido (los dibujos activos se toman como errata) |
| B46 | «Tu posición» sin `me` | No se muestra |
| B47 | Franjas de nivel pegajosas | Solo con Género = Hombre o Mujer (ver B37) |
| B48 | Qué abre cada toque en el ranking | Fila → Ver Hit (Ranking F07 manda sobre Perfil F06); foto de la fila → visor; usuario en Ver Hit → perfil |
| B49 | Filtros del ranking | Hojas de una opción se cierran al elegir; las de varias (Nivel, Edad) se aplican al cerrar la hoja; búsqueda solo de competidores (sin «círculo»); contadores de Localización con `/summary` por lugar; «Nacional» sin país en el perfil → deshabilitado con aviso |
| B50 | Hits antiguos sin `segments` | Ver Hit empieza en 0 hasta que el API dé el `liftStart` de los antiguos (GA-G2). Comprobar peso reproduce el vídeo entero (B55), sin etiqueta del tramo |
| B51 | Vídeo de Compartir Hit | «SUPERAS TU RÉCORD · +X» si `improvement` > 0; «NUEVO RÉCORD» si no había marca (`improvement` nulo); nada en otro caso. Sin música hasta tener licencia (GA-DESIGN) |
| B52 | Colores de las métricas en gráficas | Los de la tarjeta de evolución (M4) de cada métrica, en todas las pantallas |
| B53 | Hojas «i» de Fuerza que no cuadran con el cálculo | Se dejan los textos del Figma y se pide a backend ajustar el cálculo (GA-G2); mientras, cálculo actual (anotado en STATUS) |
| B54 | Permiso de notificaciones (Android 13+) | Se pide la primera vez que se pulsa «Publicar Hit»; si se deniega, la subida sigue igual (el progreso se ve en la app) |
| B55 | Grabar → Revisar → Comprobar peso (**confirmado por diseño el 2026-11-17**) | Un solo marcador. «Pasar al levantamiento» marca durante la grabación dónde empieza el ejercicio (= «Inicio»). En Revisar Hit (UPL-09.6, ya está en el Figma) el usuario puede publicar tal cual, mover «Inicio» (marcador rojo de la tira, la «chincheta» de la 3.x, y ±1 s) y recortar principio y fin. **Comprobar peso reproduce el vídeo publicado entero, de 0:00 al final**; **Ver Hit, de `liftStart` al final en bucle**. Segmentos enviados: `weighInStart = 0`, `weighInEnd = liftStart` (lo anterior al ejercicio es el pesaje). Ejemplo: 23 s recortados a 15 con «Inicio» en 10 → Comprobar peso 0–15, Ver Hit 10–15 en bucle. **Superada en parte (José 2026-11-30, F15.22)**: Comprobar peso (Ver Hit y Revisar Hit) reproduce de 0:00 hasta `liftStart` (los pesos), sin bucle; sin segundo del ejercicio, entero |
