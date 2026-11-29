# 4.0 Android — Inglés por revisar (GA-COPY)

Generado el 2026-11-25 (F9.3) y puesto al día con F15 el 2026-11-29 (F15.fix-1) a partir de `app/src/main/res/values/strings*.xml` (español) y
`app/src/main/res/values-en/strings*.xml` (inglés), comparados con la base de la 3.x (`42a0d64`, punto de partida de
`feature/4.0-android`). Está todo lo que la 4.0 añade o cambia: **889 claves** (876 nuevas y
13 cambiadas) y **248 marcadas con ⚠**.

## Cómo usarla

- José corrige **aquí mismo**: tacha o reescribe el inglés (o el español) en la línea de la clave, o añade
  `→ «texto nuevo»` al final. No hace falta tocar los XML.
- Lo que cambie entra como tarea **`F9.fix-copy`**: el implementador pasa las correcciones a los `strings_*.xml`
  (es + en) y, si cambia la longitud de un texto dibujado, regraba las capturas afectadas.
- ⚠ = el Figma no trae ese texto (errores, motivos de denuncia, estados o TalkBack no dibujados, copy propio o
  derivado) o ya se señaló como dudoso. Al lado va el motivo. Sin ⚠ = literal del Figma en español con traducción
  nuestra al inglés: también hay que revisar el inglés, pero el español ya viene del diseño.
- Formato: `clave` — es: «…» — en: «…». « / » dentro de un texto = salto de línea (`\n`). Plurales: `[one]`/`[many]`/`[other]`. Listas (`string-array`): elementos
  separados por `|`. `%1$s`/`%1$d` son huecos que rellena la app; `<a href>` marca un enlace. «cambiada» = la clave ya
  existía en la 3.x y aquí está su texto anterior.
- Para regenerarla tras cambios: el script que la produjo leía los XML y comparaba con `42a0d64` (no está en el
  repo); basta repetir la comparación o editar este fichero a mano.

## Recuento

| Área | Claves | ⚠ |
|---|---|---|
| Auth | 112 | 25 |
| Ranking | 52 | 4 |
| Ver Hit | 79 | 23 |
| Subida | 117 | 29 |
| Perfil | 87 | 11 |
| Progreso | 177 | 68 |
| Ajustes | 135 | 22 |
| Legal | 6 | 0 |
| Tutoriales | 21 | 1 |
| DS | 55 | 17 |
| Errores | 48 | 48 |
| **Total** | **889** | **248** |

Áreas por fichero: Auth = `strings_auth`, `strings_launch`, `strings_whatsnew`; Ver Hit = `strings_hit` +
`strings_report`; Perfil = `strings_profile` + `strings_link` («Enlace no disponible», común a Perfil y Ver Hit); Progreso = `strings_metrics`; Errores = `err_*` de `strings.xml`; Legal = enlaces y avisos legales
(`auth_access_legal`, `auth_accept_*`, `auth_terms_sheet_message`, `settings_privacy_intro`, `settings_terms_of_use`);
DS = `strings_ds`.

## ⚠ más importantes (decidir antes de PRE)

1. **«registro» en Progreso**: Físico lo traduce **«entry»** (`metrics_evolution_records` «Entries»,
   `metrics_record_*` «Add/Edit/Delete … entry») y Fuerza **«record»** (`metrics_strength_legend_record`,
   `metrics_strength_record_*`, `metrics_record_view` «View record»); en Subida «récord» = «best» y «registro» =
   «record» (`upload_save_as_record`, `upload_record_*`). «record» en inglés suena a «récord»: elegir un término.
2. **`tutorial_ranking_exercises_text`**: ya es `plurals` (la forma `[one]` «1 ranking… Explóralo.» es copy propio). El
   Figma dice «12 rankings… y STREETHIT» (sin StreetHIT, B3).
3. **`settings_guide_reference`** «Updated 12/03/25» (es «Actualizado el 03/12/25»): fecha ambigua en inglés;
   proponer «Updated Dec 3, 2025» o formato ISO.
4. **Niveles**: `ds_level_noob` «Noob» y abreviaturas `ds_level_*_short` en inglés (ELT/ADV/INT/NOV/BEG; el Figma en
   español: ELT/AVZ/INT/NOV/PRI): confirmar con un Figma en inglés.
5. **Errores (48)**: ninguno está en el Figma; los `err_title_*`/`err_*` del contrato v2 llevan su inglés literal,
   el resto es copy propio.
6. **Denuncias**: `report_reason_*` (motivos, notas en inglés propias), `report_hit_title` «Report Hit» (no dibujado,
   Q18) y `report_comment_*` (Q28).
7. **Sin diseño, textos propios en los dos idiomas**: gestionar un Hit propio (`hit_own_*`, `hit_edit_start_*`, B5),
   Hits archivados (`settings_archived_*`, F15.4: ya en el Figma salvo `settings_archived_note`, D1), actualización obligatoria
   (`launch_update_*`, textos de la 3.x), avisos de recuperar contraseña (`auth_recover_sent_*`, `auth_link_expired_*`,
   `auth_password_changed_other_account_message`).
8. **`auth_profile_username_hint`** «Letters, numbers and underscores»: literal del Figma que no menciona el «.» que
   admite D14 (ver «Para diseño»).
9. **Copy derivado**: `metrics_record_edit_description_*`, `profile_share_text`/`profile_share_other_message` (Q29),
   `metrics_strength_goal_empty_message` (inventado), guía de grabar de Banca/Peso muerto/Sumo/Clean/Clean & Jerk
   (`settings_guide_{bench,deadlift,sumo,clean,clean_jerk}_*`, adaptada de la 3.x).
10. **Sin cambios desde la 3.x pero señalada**: `auth_forgot_password` «Have you forgotten your password?» → propuesta
    «Forgot your password?» (ver apéndice).
11. **F15, sin dibujo o derivados**: menú de las fotos de progreso con los textos de iOS (`metrics_photos_replace*`,
    `metrics_photos_delete*`, `metrics_photos_replaced`/`_deleted`, D9), descripciones de los formatos de Compartir Hit
    (`hit_share_format_*_description`, escritas a partir de las notas del Figma; la de «Tarjeta clara», inventada) y
    los Toast de Guardar (`hit_share_video_saved`/`_image_saved`, `hit_share_settings`). «Preparando tu vídeo»
    (`hit_share_preparing_*`) ya es literal del Figma (16.2).

## Textos legales

Los textos legales (`presentation/feature/legal/LegalTexts.kt`, generados del xcstrings de iOS, B28) **no van en
esta lista**: se revisan en `Legal+Localizable.xcstrings` de iOS (luego `python3 .claude/tools/legal_texts.py`), con
las erratas ya anotadas en STATUS «Hallazgos» F8.3a (correos `administracin@`/`administración@`, «Almera», CIF y
domicilio sin rellenar en inglés, intro de los términos en español, política es/en con contenidos distintos, `**`
suelto en «Datos personales tratados»). Aquí solo van las 6 claves de enlaces y avisos legales de la app.

## Auth (109 claves, 25 ⚠)

- `auth_access_offline_message` — es: «Necesitamos internet para cargar el ranking la primera vez. Revisa tu conexión.» — en: «We need an internet connection to load the ranking the first time. Check your connection.»
- `auth_email_placeholder` — es: «tucorreo@email.com» — en: «youremail@email.com»
- `auth_sign_in_password_placeholder` — es: «Tu contraseña» — en: «Your password»
- `auth_sign_in_loading` — es: «Entrando…» — en: «Signing in…»
- `auth_sign_in_no_account` — es: «¿No tienes cuenta?» — en: «Don't have an account?»
- `auth_sign_in_error_credentials` — es: «El correo o la contraseña no son correctos.» — en: «The email or password is incorrect.»
- `auth_sign_up_password_placeholder` — es: «Crea una contraseña» — en: «Create a password»
- `auth_confirm_password` — es: «Confirmar contraseña» — en: «Confirm password» — *cambiada; antes es: «Confirma tu contraseña» / en: «Confirm your password»*
- `auth_sign_up_confirm_placeholder` — es: «Repite la contraseña» — en: «Repeat the password»
- `auth_sign_up_email_rejected` — es: «No hemos podido usar este correo. Prueba con otro.» — en: «We couldn't use this email. Try another one.»
- `auth_sign_up_google` — es: «Registrarse con Google» — en: «Sign up with Google»
- `auth_sign_up_have_account` — es: «¿Ya tienes cuenta?» — en: «Already have an account?»
- `auth_password_rules_hint` — es: «Mínimo 8 caracteres, con mayúscula, número y carácter especial» — en: «At least 8 characters, with an uppercase letter, a number and a special character»
- `auth_password_rules_error` — es: «La contraseña no cumple los requisitos.» — en: «The password doesn't meet the requirements.»
- `auth_password_rules_title` — es: «Debe contener:» — en: «It must contain:»
- `auth_password_rule_length` — es: «Al menos 8 caracteres» — en: «At least 8 characters»
- `auth_password_rule_case` — es: «Una letra mayúscula y minúsculas» — en: «Uppercase and lowercase letters»
- `auth_password_rule_number` — es: «Al menos un número» — en: «At least one number»
- `auth_password_rule_special` — es: «Al menos un carácter especial» — en: «At least one special character»
- ⚠ `auth_password_rule_met` — es: «Cumplido» — en: «Met» — ⚠ TalkBack, sin Figma
- ⚠ `auth_password_rule_unmet` — es: «Pendiente» — en: «Missing» — ⚠ TalkBack, sin Figma
- `auth_recover_title` — es: «Recuperar contraseña» — en: «Recover password»
- `auth_recover_email_title` — es: «Confirma tu correo» — en: «Confirm your email»
- `auth_recover_email_message` — es: «Escribe tu correo y te enviaremos un enlace para cambiar tu contraseña.» — en: «Enter your email and we'll send you a link to change your password.»
- `auth_recover_submit` — es: «Restaurar contraseña» — en: «Reset password»
- ⚠ `auth_recover_sent_title` — es: «Revisa tu correo» — en: «Check your email» — ⚠ no dibujado (B6), provisional
- ⚠ `auth_recover_sent_message` — es: «Si hay una cuenta con %1$s, te hemos enviado un enlace para cambiar tu contraseña.» — en: «If there's an account for %1$s, we've sent you a link to change your password.» — ⚠ no dibujado (B6), provisional
- `auth_new_password_title` — es: «Crea una nueva contraseña» — en: «Create a new password»
- `auth_new_password_message` — es: «Asegúrate de que sea diferente a las anteriores por seguridad.» — en: «For your security, make sure it's different from your previous ones.»
- ⚠ `auth_new_password_account` — es: «Cuenta: %1$s» — en: «Account: %1$s» — ⚠ no dibujado (B6), provisional
- `auth_new_password` — es: «Nueva contraseña» — en: «New password»
- `auth_new_password_placeholder` — es: «Escribe la nueva contraseña» — en: «Enter your new password»
- `auth_new_password_confirm` — es: «Confirmar nueva contraseña» — en: «Confirm new password»
- `auth_new_password_confirm_placeholder` — es: «Repite la nueva contraseña» — en: «Repeat your new password»
- ⚠ `auth_link_expired_title` — es: «Enlace caducado» — en: «Link expired» — ⚠ no dibujado (B6), provisional
- ⚠ `auth_link_expired_message` — es: «El enlace para cambiar la contraseña ha caducado o ya se ha usado. Pide uno nuevo.» — en: «The link to change your password has expired or has already been used. Request a new one.» — ⚠ no dibujado (B6), provisional
- ⚠ `auth_link_expired_action` — es: «Pedir otro enlace» — en: «Request a new link» — ⚠ no dibujado (B6), provisional
- `auth_password_changed_title` — es: «Contraseña cambiada» — en: «Password changed»
- `auth_password_changed_message` — es: «¡Listo! Ya has cambiado tu contraseña. Inicia sesión y sigue compitiendo.» — en: «All set! You've changed your password. Sign in and keep competing.»
- ⚠ `auth_password_changed_other_account_message` — es: «¡Listo! Ya has cambiado la contraseña de %1$s. La sesión abierta en este móvil no cambia.» — en: «All set! The password for %1$s has been changed. The session open on this phone stays as it is.» — ⚠ no dibujado (B6), provisional
- `auth_profile_title` — es: «Ficha de competición» — en: «Competitor profile»
- `auth_profile_card_competition` — es: «Competición» — en: «Competition»
- `auth_profile_card_name_placeholder` — es: «Tu nombre» — en: «Your name»
- `auth_profile_card_weight` — es: «Peso» — en: «Weight»
- `auth_profile_card_height` — es: «Altura» — en: «Height»
- `auth_profile_card_age` — es: «Edad» — en: «Age»
- `auth_profile_username_overline` — es: «Quién eres» — en: «Who you are»
- `auth_profile_username_title` — es: «¿Cómo quieres que te conozcan?» — en: «How do you want to be known?»
- `auth_profile_username_subtitle` — es: «Así aparecerás en el ranking.» — en: «This is how you'll appear in the ranking.»
- `auth_profile_username_placeholder` — es: «tu_usuario» — en: «your_username»
- ⚠ `auth_profile_username_hint` — es: «Letras, números y guion bajo» — en: «Letters, numbers and underscores» — ⚠ dudosa: literal del Figma, no menciona el «.» que admite D14
- `auth_profile_username_taken` — es: «Ese nombre de usuario ya existe» — en: «That username already exists»
- `auth_profile_username_available` — es: «Nombre disponible» — en: «Username available»
- ⚠ `auth_profile_username_check_failed` — es: «No hemos podido comprobar el nombre. Inténtalo de nuevo.» — en: «We couldn't check the username. Try again.» — ⚠ no dibujado (B6)
- `auth_profile_welcome_overline` — es: «Bienvenido/a a HitBosss» — en: «Welcome to HitBosss»
- `auth_profile_welcome_title_lead` — es: «Aquí tu fuerza» — en: «Here, your strength»
- `auth_profile_welcome_title_accent` — es: «habla por ti.» — en: «speaks for you.»
- `auth_profile_welcome_action` — es: «Completar mi ficha» — en: «Complete my profile»
- `auth_profile_photo_overline` — es: «Tu cara» — en: «Your face»
- `auth_profile_photo_title` — es: «Ponle cara a tu nombre» — en: «Put a face to your name»
- `auth_profile_photo_subtitle` — es: «Opcional. Puedes hacerlo luego.» — en: «Optional. You can do it later.»
- `auth_profile_photo_camera` — es: «Hacer una foto» — en: «Take a photo»
- `auth_profile_photo_gallery` — es: «Elegir de la galería» — en: «Choose from gallery»
- `auth_profile_photo_skip` — es: «Ahora no» — en: «Not now»
- ⚠ `auth_profile_photo_failed` — es: «No hemos podido usar esa foto. Prueba con otra.» — en: «We couldn't use that photo. Try another one.» — ⚠ no dibujado (B6)
- ⚠ `auth_profile_photo_camera_denied` — es: «Para hacer una foto, permite el acceso a la cámara.» — en: «To take a photo, allow access to the camera.» — ⚠ no dibujado (B6)
- ⚠ `auth_profile_photo_no_camera` — es: «No hay cámara disponible.» — en: «No camera available.» — ⚠ no dibujado (B6)
- ⚠ `auth_profile_photo_no_gallery` — es: «No hay galería disponible.» — en: «No photo gallery available.» — ⚠ no dibujado (B6)
- `auth_profile_country_overline` — es: «Tu bandera» — en: «Your flag»
- `auth_profile_country_title` — es: «¿A quién representas?» — en: «Who do you represent?»
- `auth_profile_country_subtitle` — es: «Preseleccionado según tu región.» — en: «Preselected based on your region.»
- `auth_profile_country_search` — es: «Buscar país» — en: «Search country»
- ⚠ `auth_profile_country_no_results_title` — es: «Sin resultados» — en: «No results» — ⚠ no dibujado (B6)
- ⚠ `auth_profile_country_no_results_message` — es: «No hay ningún país que coincida con «%1$s».» — en: «No country matches “%1$s”.» — ⚠ no dibujado (B6)
- `auth_profile_gender_overline` — es: «Tu categoría» — en: «Your category»
- `auth_profile_gender_title` — es: «¿Cuál es tu género?» — en: «What is your gender?»
- `auth_profile_gender_subtitle` — es: «Así podrás filtrar el ranking.» — en: «So you can filter the ranking.»
- `auth_profile_birth_overline` — es: «Tu edad» — en: «Your age»
- `auth_profile_birth_title` — es: «¿Cuándo naciste?» — en: «When were you born?»
- `auth_profile_birth_subtitle` — es: «Para calcular tu edad.» — en: «To calculate your age.»
- `auth_profile_birth_day` — es: «Día» — en: «Day»
- `auth_profile_birth_month` — es: «Mes» — en: «Month»
- `auth_profile_birth_year` — es: «Año» — en: «Year»
- `auth_profile_body_overline` — es: «Tu cuerpo» — en: «Your body»
- `auth_profile_height_title` — es: «¿Cuánto mides?» — en: «How tall are you?»
- `auth_profile_height_subtitle` — es: «Para calcular tus HitPoints y métricas.» — en: «To calculate your HitPoints and metrics.»
- `auth_profile_weight_title` — es: «¿Cuánto pesas?» — en: «How much do you weigh?»
- `auth_profile_weight_subtitle` — es: «Lo necesitamos para tus HitPoints.» — en: «We need it for your HitPoints.»
- ⚠ `auth_profile_unit_ft_spoken` — es: «pies y pulgadas» — en: «feet and inches» — ⚠ TalkBack, sin Figma
- ⚠ `auth_profile_unit_cm_spoken` — es: «centímetros» — en: «centimeters» — ⚠ TalkBack, sin Figma
- `auth_profile_card_years` (plural) — es: «[one] año · [many] años · [other] años» — en: «[one] year · [other] years»
- `auth_profile_complete_title` — es: «¡Ficha completa!» — en: «Profile complete!»
- `auth_profile_complete_message` — es: «Ya puedes competir. Sube tu primer Hit y entra en el ranking.» — en: «You're ready to compete. Upload your first Hit and get into the ranking.»
- ⚠ `auth_profile_photo_upload_failed` — es: «No hemos podido subir tu foto. Puedes ponerla luego desde tu perfil.» — en: «We couldn't upload your photo. You can add it later from your profile.» — ⚠ no dibujado (B6, Pregunta 17)
- `launch_slogan_prove` — es: «Demuestra» — en: «Prove»
- `launch_slogan_compete` — es: «Compite» — en: «Compete»
- `launch_slogan_improve` — es: «Mejora» — en: «Improve»
- `launch_version` — es: «Versión %1$s» — en: «Version %1$s»
- ⚠ `launch_update_title` — es: «Actualiza HitBosss» — en: «Update HitBosss» — ⚠ sin diseño en el Figma: textos de la 3.x (B6)
- ⚠ `launch_update_message` — es: «Necesitas la última versión para seguir compitiendo.» — en: «You need the latest version to keep competing.» — ⚠ sin diseño en el Figma: textos de la 3.x (B6)
- ⚠ `launch_update_action` — es: «Actualizar» — en: «Update» — ⚠ sin diseño en el Figma: textos de la 3.x (B6)
- `launch_maintenance_title` — es: «Estamos en mantenimiento» — en: «We're under maintenance»
- `launch_maintenance_message` — es: «Estamos mejorando HitBosss.» — en: «We're improving HitBosss.»
- `launch_maintenance_message_until` — es: «Estamos mejorando HitBosss. Volvemos hacia las %1$s.» — en: «We're improving HitBosss. We'll be back around %1$s.»
- ⚠ `launch_maintenance_message_until_tomorrow` — es: «Estamos mejorando HitBosss. Volvemos mañana hacia las %1$s.» — en: «We're improving HitBosss. We'll be back tomorrow around %1$s.» — ⚠ sin Figma (F15.16b): propuesto a partir de LOG-10.2
- ⚠ `launch_maintenance_message_until_day` — es: «Estamos mejorando HitBosss. Volvemos el %1$s %2$s hacia las %3$s.» — en: «We're improving HitBosss. We'll be back on %1$s, %2$s around %3$s.» — ⚠ sin Figma (F15.16b): propuesto; %1$s = día de la semana, %2$s = fecha sin año del locale («miércoles 2 de diciembre» / «Wednesday, December 2»), %3$s = hora
- `whatsnew_progress_title` — es: «Descubre «Progreso»» — en: «Discover “Progress”»
- `whatsnew_progress_message` — es: «Mide cómo mejoras en cada ejercicio, semana a semana.» — en: «Track how you improve in each exercise, week by week.»
- `auth_session_expired_title` — es: «Tu sesión ha caducado» — en: «Your session has expired»
- `auth_session_expired_dialog_message` — es: «Por seguridad, vuelve a iniciar sesión. Si estabas subiendo un Hit, lo tienes en Hits pendientes.» — en: «For your security, please sign in again. If you were uploading a Hit, you'll find it in Pending Hits.»
- `auth_session_expired_alert_message` — es: «Vuelve a entrar para seguir donde lo dejaste.» — en: «Sign in again to pick up where you left off.»
- `auth_session_expired_alert_google` — es: «Vuelve a entrar con Google» — en: «Sign in again with Google»

## Ranking (52 claves, 4 ⚠)

- `ranking_title` — es: «Ranking» — en: «Ranking»
- `ranking_search_action` — es: «Buscar competidor» — en: «Search competitor»
- `ranking_competitors` (plural) — es: «[one] %1$s competidor · [other] %1$s competidores» — en: «[one] %1$s competitor · [other] %1$s competitors»
- `ranking_total_overline` — es: «Sumatorio» — en: «Total»
- `ranking_filter_order` — es: «Orden» — en: «Order»
- `ranking_filter_gender` — es: «Género» — en: «Gender»
- `ranking_filter_level` — es: «Nivel» — en: «Level»
- `ranking_filter_age` — es: «Edad» — en: «Age»
- `ranking_filter_place` — es: «Lugar» — en: «Place»
- `ranking_empty_title` — es: «Todavía no hay Hits» — en: «No Hits yet»
- `ranking_empty_message` — es: «Nadie ha subido un Hit en este ejercicio. Graba el tuyo y abre el ranking.» — en: «Nobody has uploaded a Hit for this exercise yet. Record yours and open the ranking.»
- `ranking_offline_message` — es: «Error de conexión: no hemos podido cargar el ranking. Revisa tu internet.» — en: «Connection error: we couldn't load the ranking. Check your internet.»
- `ranking_error_message` — es: «No hemos podido cargar el ranking. Inténtalo de nuevo en unos segundos.» — en: «We couldn't load the ranking. Try again in a few seconds.»
- `ranking_dot_join` — es: «%1$s · %2$s» — en: «%1$s · %2$s»
- `ranking_official_lifts` (plural) — es: «[one] %d ejercicio · [other] %d ejercicios» — en: «[one] %d exercise · [other] %d exercises»
- `ranking_exercises_title` — es: «Todos los ejercicios» — en: «All exercises»
- `ranking_exercises_total` — es: «%1$s · Sumatorio» — en: «%1$s · Total»
- `ranking_level_from` — es: «Desde %1$s %2$s» — en: «From %1$s %2$s»
- `ranking_level_between` — es: «%1$s–%2$s %3$s» — en: «%1$s–%2$s %3$s»
- `ranking_level_up_to` — es: «Hasta %1$s %2$s» — en: «Up to %1$s %2$s»
- ⚠ `ranking_filter_more` — es: «%1$s +%2$d» — en: «%1$s +%2$d» — ⚠ chip «+1» no dibujado (Q26)
- `ranking_order_title` — es: «Ordenar por» — en: «Sort by»
- `ranking_order_lift_note` — es: «Kilos en la barra» — en: «Weight on the bar»
- `ranking_order_hitpoints_note` — es: «Peso levantado y tu peso corporal» — en: «Lifted weight and your bodyweight»
- `ranking_gender_all` — es: «Ambos» — en: «Both»
- `ranking_gender_all_note` — es: «Hombres y mujeres» — en: «Men and women»
- `ranking_level_title` — es: «Nivel del levantamiento» — en: «Lift level»
- `ranking_level_all` — es: «Todos los niveles» — en: «All levels»
- `ranking_level_all_note` — es: «De principiante a élite» — en: «From beginner to elite»
- `ranking_age_title` — es: «Categoría de edad» — en: «Age category»
- `ranking_age_all` — es: «Todas las edades» — en: «All ages»
- `ranking_age_all_note` — es: «Desde 14 años» — en: «From 14 years old»
- `ranking_age_subjunior` — es: «Subjunior» — en: «Subjunior»
- `ranking_age_subjunior_note` — es: «14 a 18 años» — en: «14 to 18 years old»
- `ranking_age_junior` — es: «Junior» — en: «Junior»
- `ranking_age_junior_note` — es: «19 a 23 años» — en: «19 to 23 years old»
- `ranking_age_open` — es: «Open» — en: «Open»
- `ranking_age_open_note` — es: «Desde 24 años» — en: «From 24 years old»
- `ranking_age_masters` — es: «Masters» — en: «Masters»
- `ranking_age_masters_note` — es: «Desde 40 años» — en: «From 40 years old»
- `ranking_no_results_title` — es: «Sin resultados» — en: «No results»
- `ranking_no_results_message` — es: «Ningún Hit coincide con %1$s. Prueba a quitar algún filtro.» — en: «No Hit matches %1$s. Try removing a filter.»
- `ranking_place_title` — es: «Localización» — en: «Location»
- `ranking_place_world` — es: «Global» — en: «Global»
- `ranking_place_national` — es: «Nacional» — en: «National»
- ⚠ `ranking_place_national_no_country` — es: «Añade tu país en tu perfil» — en: «Add your country to your profile» — ⚠ aviso no dibujado (B49), copy propio
- `ranking_place_near` — es: «Actual» — en: «Current»
- `ranking_place_near_note` — es: «Tu ubicación · radio de 50 km» — en: «Your location · 50 km radius»
- `ranking_search_placeholder` — es: «Buscar competidor» — en: «Search competitor»
- ⚠ `ranking_search_close` — es: «Cerrar búsqueda» — en: «Close search» — ⚠ sin fuente: copy propio (Q30)
- ⚠ `ranking_search_no_results_message` — es: «Ningún competidor coincide con «%1$s». Prueba con otro nombre.» — en: «No competitor matches “%1$s”. Try another name.» — ⚠ sin fuente: copy propio (Q30)
- `ranking_photo_rank` — es: «#%1$d en %2$s» — en: «#%1$d in %2$s»

## Ver Hit (79 claves, 23 ⚠)

- `hit_detail_hits_uploaded` (plural) — es: «[one] %1$s Hit subido · [other] %1$s Hits subidos» — en: «[one] %1$s Hit uploaded · [other] %1$s Hits uploaded»
- `hit_detail_view_profile` — es: «Ver perfil» — en: «View profile»
- `hit_detail_action_weight` — es: «Peso» — en: «Weight»
- `hit_detail_action_report` — es: «Denunciar» — en: «Report»
- `hit_detail_lifted` — es: «Peso levantado» — en: «Weight lifted»
- `hit_detail_play` — es: «Reproducir» — en: «Play»
- `hit_detail_pause` — es: «Pausar» — en: «Pause»
- `hit_check_weight_title` — es: «Comprobar peso» — en: «Check the weight»
- `hit_check_weight_plates` — es: «Peso discos» — en: «Plates weight»
- `hit_check_weight_bar` — es: «Peso barra» — en: «Bar weight»
- `hit_check_weight_total` — es: «Peso total» — en: «Total weight»
- `hit_check_weight_note` — es: «Primeros segundos del mismo vídeo: los discos en la barra antes del levantamiento. Así cualquiera puede comprobar el peso.» — en: «The first seconds of the same video: the plates on the bar before the lift. This way anyone can check the weight.»
- ⚠ `hit_own_menu_title` — es: «Opciones del Hit» — en: «Hit options» — ⚠ solo TalkBack (no dibujado)
- `hit_own_edit_start` — es: «Editar inicio» — en: «Edit start»
- `hit_own_archive` — es: «Archivar» — en: «Archive»
- `hit_own_unarchive` — es: «Mostrar en el perfil» — en: «Show on profile»
- `hit_own_delete_title` — es: «¿Eliminar este Hit?» — en: «Delete this Hit?»
- `hit_own_delete_message` — es: «Se borrará el vídeo de tu %1$s de %2$s y dejará de contar en tus métricas. No se puede deshacer.» — en: «The video of your %2$s %1$s will be deleted and it will no longer count in your metrics. This can't be undone.»
- `hit_own_delete_message_ranked` — es: «Se borrará el vídeo de tu %1$s de %2$s y dejará de contar en tus métricas. Saldrás del ranking de %1$s o contará tu siguiente mejor Hit. No se puede deshacer.» — en: «The video of your %2$s %1$s will be deleted and it will no longer count in your metrics. You'll leave the %1$s ranking or your next best Hit will count. This can't be undone.»
- `hit_own_archived` — es: «Hit archivado» — en: «Hit archived»
- `hit_own_undo` — es: «Deshacer» — en: «Undo»
- `hit_own_shown` — es: «Hit visible en tu perfil» — en: «Hit visible on your profile»
- `hit_own_deleted` — es: «Hit eliminado» — en: «Hit deleted»
- ⚠ `hit_own_not_found` — es: «Este Hit ya no existe.» — en: «This Hit no longer exists.» — ⚠ no dibujado
- `hit_edit_start_saved` — es: «Inicio del Hit guardado» — en: «Hit start saved»
- `hit_detail_action_share` — es: «Compartir» — en: «Share»
- `hit_share_preparing_title` — es: «Preparando tu vídeo» — en: «Preparing your video»
- `hit_share_preparing_message` — es: «Estamos generando tu Hit en alta calidad. Solo tarda unos segundos.» — en: «We're creating your Hit in high quality. It only takes a few seconds.»
- `hit_share_chooser` — es: «Compartir Hit» — en: «Share Hit»
- `hit_share_video_ranking` — es: «Ranking global» — en: «Global ranking»
- `hit_share_video_level` — es: «Nivel» — en: «Level»
- `hit_share_video_of_total` — es: «de %1$s» — en: «of %1$s»
- `hit_share_video_record_beaten` — es: «Superas tu récord · +%1$s» — en: «You beat your record · +%1$s»
- `hit_share_video_new_record` — es: «Nuevo récord» — en: «New record»
- ⚠ `report_hit_title` — es: «Denunciar Hit» — en: «Report Hit» — ⚠ «Denunciar Hit» no dibujado (Q18)
- `report_intro` — es: «Selecciona el motivo. Revisaremos tu denuncia y actuaremos si incumple las normas.» — en: «Choose a reason. We'll review your report and take action if it breaks the rules.»
- ⚠ `report_reason_inappropriate` — es: «Contenido inapropiado» — en: «Inappropriate content» — ⚠ motivo de denuncia: español del Figma, inglés propio
- ⚠ `report_reason_inappropriate_note` — es: «Imágenes o textos no aptos» — en: «Unsuitable images or text» — ⚠ motivo de denuncia: español del Figma, inglés propio
- ⚠ `report_reason_spam` — es: «Spam o engaño» — en: «Spam or scam» — ⚠ motivo de denuncia: español del Figma, inglés propio
- ⚠ `report_reason_spam_note` — es: «Publicidad o información engañosa» — en: «Advertising or misleading information» — ⚠ motivo de denuncia: español del Figma, inglés propio
- ⚠ `report_reason_offensive` — es: «Acoso o lenguaje ofensivo» — en: «Harassment or offensive language» — ⚠ motivo de denuncia: español del Figma, inglés propio
- ⚠ `report_reason_offensive_note` — es: «Insultos, amenazas o discriminación» — en: «Insults, threats or discrimination» — ⚠ motivo de denuncia: español del Figma, inglés propio
- ⚠ `report_reason_other` — es: «Otro motivo» — en: «Other reason» — ⚠ motivo de denuncia: español del Figma, inglés propio
- ⚠ `report_reason_other_note` — es: «Cuéntanos qué ocurre» — en: «Tell us what's going on» — ⚠ motivo de denuncia: español del Figma, inglés propio
- `report_send` — es: «Enviar denuncia» — en: «Send report»
- `report_sent` — es: «Denuncia enviada. Gracias por avisarnos.» — en: «Report sent. Thanks for letting us know.»
- ⚠ `report_comment_label` — es: «Comentario (opcional)» — en: «Comment (optional)» — ⚠ comentario opcional no dibujado (Q28): etiqueta propia
- ⚠ `report_comment_placeholder` — es: «Escribe un comentario…» — en: «Write a comment…» — ⚠ comentario opcional no dibujado (Q28): etiqueta propia
- `hit_share_sheet_title` — es: «Compartir Hit» — en: «Share Hit»
- `hit_share_tab_video` — es: «Vídeo» — en: «Video»
- `hit_share_tab_image` — es: «Imagen» — en: «Image»
- `hit_share_format_epic` — es: «Épico» — en: «Epic»
- ⚠ `hit_share_format_epic_description` — es: «Tu levantamiento y, al cortar, tus datos» — en: «Your lift and, at the cut, your stats» — ⚠ descripción nuestra a partir de la nota del Figma (15.x), no literal
- `hit_share_format_clean_a` — es: «Limpio A» — en: «Clean A»
- ⚠ `hit_share_format_clean_a_description` — es: «Tu levantamiento con el logo y el cierre» — en: «Your lift with the logo and the closing» — ⚠ descripción nuestra a partir de la nota del Figma (15.x), no literal
- `hit_share_format_clean_b` — es: «Limpio B» — en: «Clean B»
- ⚠ `hit_share_format_clean_b_description` — es: «Con tu nombre, ejercicio y peso fijos en pantalla» — en: «With your name, exercise and weight on screen» — ⚠ descripción nuestra a partir de la nota del Figma (15.x), no literal
- `hit_share_format_dark_card` — es: «Tarjeta oscura» — en: «Dark card»
- ⚠ `hit_share_format_dark_card_description` — es: «Tarjeta con tus datos y fondo oscuro» — en: «Card with your stats on a dark background» — ⚠ descripción nuestra a partir de la nota del Figma (15.x), no literal
- ⚠ `hit_share_format_light_card` — es: «Tarjeta clara» — en: «Light card» — ⚠ nombre propio: el Figma dibuja una Tarjeta que «se desliza entre fondo oscuro y claro»
- ⚠ `hit_share_format_light_card_description` — es: «Tarjeta con tus datos y fondo claro» — en: «Card with your stats on a light background» — ⚠ no dibujado: la de la Tarjeta oscura con «claro» (copy propio)
- `hit_share_format_minimal` — es: «Minimal» — en: «Minimal»
- ⚠ `hit_share_format_minimal_description` — es: «Solo tus datos, con fondo transparente (PNG)» — en: «Just your stats, on a transparent background (PNG)» — ⚠ descripción nuestra a partir de la nota del Figma (15.x), no literal
- `hit_share_destination_stories` — es: «Stories» — en: «Stories»
- `hit_share_destination_tiktok` — es: «TikTok» — en: «TikTok»
- `hit_share_destination_whatsapp` — es: «WhatsApp» — en: «WhatsApp»
- `hit_share_destination_more` — es: «Más» — en: «More»
- `hit_share_destination_save` — es: «Guardar» — en: «Save»
- `hit_share_copy_link` — es: «Copiar enlace» — en: «Copy link»
- `hit_share_link_copied` — es: «Enlace copiado» — en: «Link copied»
- `hit_share_prepare_error` — es: «No se pudo preparar el vídeo. Inténtalo de nuevo.» — en: «Couldn't prepare the video. Please try again.»
- ⚠ `hit_share_video_saved` — es: «Vídeo guardado en la galería» — en: «Video saved to your gallery» — ⚠ Toast 16.7: copy propio (el del cromo con «Vídeo»)
- ⚠ `hit_share_image_saved` — es: «Imagen guardada en la galería» — en: «Image saved to your gallery» — ⚠ Toast 16.7: copy propio (el del cromo con «Imagen»)
- `hit_share_save_error` — es: «No se pudo guardar. Reinténtalo» — en: «Couldn't save. Try again»
- `hit_share_view` — es: «Ver» — en: «View»
- ⚠ `hit_share_settings` — es: «Ajustes» — en: «Settings» — ⚠ acción «Ajustes» del aviso de permiso de galería (Android 8–9, Q19): no dibujada
- `hit_link_header` — es: «Hit» — en: «Hit»
- `hit_link_unavailable_title` — es: «Hit no disponible» — en: «Hit unavailable»
- `hit_link_unavailable_message` — es: «No podemos mostrar este Hit. Comprueba el enlace o descubre otros Hits en el ranking.» — en: «We can't show this Hit. Check the link or discover other Hits in the ranking.»

## Subida (114 claves, 26 ⚠)

- `upload_notif_uploading` — es: «Subiendo tu Hit · %1$s» — en: «Uploading your Hit · %1$s»
- `upload_notif_waiting_network` — es: «Esperando conexión · %1$s» — en: «Waiting for connection · %1$s»
- ⚠ `upload_chip_retrying_in` — es: «Reintentando en %1$s» — en: «Retrying in %1$s» — ⚠ sin Figma
- `upload_chip_retrying` — es: «Reintentando…» — en: «Retrying…»
- `upload_notif_published_position` — es: «Hit publicado · Puesto #%1$s» — en: «Hit published · Rank #%1$s»
- `upload_notif_published` — es: «Hit publicado» — en: «Hit published»
- `upload_notif_cancelled_title` — es: «Subida cancelada» — en: «Upload canceled»
- `upload_notif_cancelled_text` — es: «Tu Hit está en Hits pendientes» — en: «Your Hit is in Pending Hits»
- `upload_notif_failed_title` — es: «No se pudo subir tu Hit» — en: «Couldn't upload your Hit»
- `upload_notif_failed_text` — es: «Lo tienes en Hits pendientes» — en: «You'll find it in Pending Hits»
- `upload_notif_view_hit` — es: «Ver Hit» — en: «View Hit» — *cambiada; antes es: «Ver HIT» / en: «View HIT»*
- `upload_notif_view` — es: «Ver» — en: «View»
- ⚠ `upload_notif_channel_progress` — es: «Subida de Hits» — en: «Hit uploads» — ⚠ nombre del canal en Ajustes del sistema: no está en el Figma
- ⚠ `upload_notif_channel_alerts` — es: «Avisos de la subida de Hits» — en: «Hit upload alerts» — ⚠ nombre del canal en Ajustes del sistema: no está en el Figma
- `upload_title` — es: «Subir Hit» — en: «Upload Hit»
- `upload_how_to_record` — es: «Cómo grabar tu Hit» — en: «How to record your Hit»
- `upload_total_weight` — es: «Peso total» — en: «Total weight»
- `upload_weight_breakdown` — es: «Desglose del peso» — en: «Weight breakdown»
- `upload_plates` — es: «Discos» — en: «Plates»
- `upload_bar` — es: «Barra» — en: «Bar»
- `upload_plates_required` — es: «Añade el peso de los discos» — en: «Add the weight of the plates»
- ⚠ `upload_weight_max` — es: «El peso total no puede pasar de %1$s» — en: «Total weight can't be more than %1$s» — ⚠ sin Figma (F15.17): tope de 500 kg / 1102 lbs en Subir Hit y en «Nuevo registro»; %1$s = «500 kg»
- ⚠ `upload_weight_tile_value_kg` — es: «%1$s kilos» — en: «%1$s kilos» — ⚠ TalkBack sin Figma (F15.17): valor de las casillas Discos y Barra
- ⚠ `upload_weight_tile_value_lbs` — es: «%1$s libras» — en: «%1$s pounds» — ⚠ TalkBack sin Figma (F15.17)
- `upload_tag_beats` — es: «Superas tu récord · +%1$s» — en: «You beat your best · +%1$s»
- `upload_tag_equals` — es: «Igualas tu récord» — en: «You match your best»
- `upload_tag_below` — es: «No superas tu récord · −%1$s» — en: «Below your best · −%1$s»
- `upload_tag_first` — es: «Tu primer Hit» — en: «Your first Hit»
- `upload_tag_level_up` — es: «Subes de nivel · +%1$s» — en: «Level up · +%1$s»
- `upload_tag_level_down` — es: «Bajas de nivel · −%1$s» — en: «Level down · −%1$s»
- ⚠ `upload_pending_prefix` (plural) — es: «[one] Tienes %1$d Hit sin subir en · [other] Tienes %1$d Hits sin subir en» — en: «[one] You have %1$d Hit not uploaded in · [other] You have %1$d Hits not uploaded in» — ⚠ plural: el singular no está dibujado
- `upload_pending_link` — es: «Hits pendientes» — en: «Pending Hits»
- ⚠ `upload_record_hit` — es: «Grabar Hit» — en: «Record Hit» — ⚠ dudosa: «récord» = «best» y «registro» = «record» en Subida
- ⚠ `upload_save_as_record` — es: «Guardar como registro» — en: «Save as a record» — ⚠ dudosa: «récord» = «best» y «registro» = «record» en Subida
- ⚠ `upload_record_help` — es: «Un registro suma a tus métricas. Para entrar en el ranking, sube un Hit (registro + vídeo).» — en: «A record adds to your metrics. To enter the ranking, upload a Hit (record + video).» — ⚠ dudosa: «récord» = «best» y «registro» = «record» en Subida
- `upload_exercise_sheet_title` — es: «Elige el ejercicio» — en: «Choose the exercise»
- `upload_help_title` — es: «Cómo se calcula el peso» — en: «How the weight is calculated»
- `upload_help_plates_text` — es: «Suma de todos los discos, de los dos lados de la barra.» — en: «Add up all the plates, on both sides of the bar.»
- `upload_help_bar_text` — es: «Encuentra el peso de la barra en su extremo.» — en: «You'll find the bar's weight on its end.»
- `upload_help_example` — es: «Ejemplo» — en: «Example»
- `upload_help_example_plates` — es: «Discos · 2 × (%1$s)» — en: «Plates · 2 × (%1$s)»
- `upload_help_total` — es: «Total del Hit» — en: «Hit total»
- `upload_help_rounding` — es: «El total se redondea a %1$s.» — en: «The total is rounded to %1$s.»
- `upload_help_ok` — es: «Entendido» — en: «Got it»
- `upload_bodyweight_add` — es: «Añadir peso» — en: «Add weight»
- `upload_record_guide_title` — es: «Graba tu Hit» — en: «Record your Hit»
- `upload_record_guide_note` — es: «La grabación no se detiene entre un paso y otro.» — en: «Recording doesn't stop between one step and the next.»
- `upload_record_step` — es: «Paso %1$d» — en: «Step %1$d»
- `upload_record_step_plates_title` — es: «Discos y barra» — en: «Plates and bar»
- `upload_record_step_plates_text` — es: «Enseña de cerca cada disco y la barra para que se lea su peso.» — en: «Show each plate and the bar up close so their weight can be read.»
- `upload_record_step_lift_title` — es: «Levantamiento» — en: «Lift»
- `upload_record_step_lift_text` — es: «Aléjate para que se vea el levantamiento completo, de pies a barra.» — en: «Step back so the whole lift can be seen, from feet to bar.»
- `upload_record_hud_plates` — es: «Grabando discos y barra · %1$s» — en: «Recording plates and bar · %1$s»
- `upload_record_hud_lift` — es: «Grabando levantamiento» — en: «Recording lift»
- `upload_record_switch_camera` — es: «Cambiar cámara» — en: «Switch camera»
- ⚠ `upload_record_limit_reached` — es: «La grabación ha llegado al máximo de %1$s.» — en: «Recording reached the %1$s limit.» — ⚠ sin dibujo (B41)
- ⚠ `upload_camera_permission_title` — es: «Necesitamos tu cámara» — en: «We need your camera» — ⚠ sin dibujo (B41)
- ⚠ `upload_camera_permission_text` — es: «Para grabar un Hit, HitBosss necesita acceso a la cámara. Puedes cambiarlo en Ajustes.» — en: «To record a Hit, HitBosss needs access to the camera. You can change this in Settings.» — ⚠ sin dibujo (B41)
- ⚠ `upload_camera_permission_grant` — es: «Dar permiso» — en: «Allow access» — ⚠ sin dibujo (B41)
- ⚠ `upload_camera_permission_not_now` — es: «Ahora no» — en: «Not now» — ⚠ sin dibujo (B41)
- `upload_review_title` — es: «Revisar Hit» — en: «Review Hit»
- `upload_review_start` — es: «Inicio» — en: «Start»
- `upload_review_minus_second` — es: «−1s» — en: «−1s»
- `upload_review_plus_second` — es: «+1s» — en: «+1s»
- `upload_review_publish` — es: «Publicar Hit» — en: «Publish Hit»
- ⚠ `upload_review_trim_start` — es: «Inicio del recorte» — en: «Trim start» — ⚠ TalkBack, sin Figma
- ⚠ `upload_review_trim_end` — es: «Fin del recorte» — en: «Trim end» — ⚠ TalkBack, sin Figma
- ⚠ `upload_review_trim_earlier` — es: «1 s antes» — en: «1 s earlier» — ⚠ TalkBack, sin Figma
- ⚠ `upload_review_trim_later` — es: «1 s después» — en: «1 s later» — ⚠ TalkBack, sin Figma
- ⚠ `upload_toast_paused` — es: «La subida se pausa y sigue sola al volver la conexión.» — en: «Upload paused. It will resume on its own when you're back online.» — ⚠ Toasts sin dibujo propio
- ⚠ `upload_toast_failed` — es: «No se pudo subir tu Hit. Lo tienes en Hits pendientes.» — en: «We couldn't upload your Hit. It's in Pending Hits.» — ⚠ Toasts sin dibujo propio
- ⚠ `upload_toast_cancelled` — es: «Subida cancelada. Tu Hit está en Hits pendientes.» — en: «Upload cancelled. Your Hit is in Pending Hits.» — ⚠ Toasts sin dibujo propio
- `upload_published_record` — es: «Nueva marca personal» — en: «New personal best»
- `upload_published_position` — es: «Puesto» — en: «Rank»
- `upload_published_previous` — es: «desde #%1$s» — en: «from #%1$s»
- `upload_published_level` — es: «Nivel» — en: «Level»
- `upload_published_view_ranking` — es: «Ver mi Hit en el ranking» — en: «See my Hit in the ranking»
- `upload_published_share` — es: «Compartir» — en: «Share»
- ⚠ `upload_published_a11y_record` — es: «Nueva marca personal.» — en: «New personal best.» — ⚠ TalkBack, sin Figma
- ⚠ `upload_published_a11y_hit_kg` — es: «%1$s, %2$s kilos» — en: «%1$s, %2$s kilos» — ⚠ TalkBack, sin Figma
- ⚠ `upload_published_a11y_hit_lbs` — es: «%1$s, %2$s libras» — en: «%1$s, %2$s pounds» — ⚠ TalkBack, sin Figma
- ⚠ `upload_published_a11y_improvement_kg` — es: «, %1$s kilos más» — en: «, %1$s kilos more» — ⚠ TalkBack, sin Figma
- ⚠ `upload_published_a11y_improvement_lbs` — es: «, %1$s libras más» — en: «, %1$s pounds more» — ⚠ TalkBack, sin Figma
- ⚠ `upload_published_a11y_position` — es: «. Puesto %1$s» — en: «. Rank %1$s» — ⚠ TalkBack, sin Figma
- `upload_pending_title` — es: «Hits pendientes» — en: «Pending Hits»
- ⚠ `upload_pending_count` (plural) — es: «[one] %1$d Hit sin subir · [other] %1$d Hits sin subir» — en: «[one] %1$d Hit not uploaded · [other] %1$d Hits not uploaded» — ⚠ plural: el singular no está dibujado
- `upload_pending_context` — es: «Ranking · %1$s» — en: «Ranking · %1$s»
- `upload_pending_upload` — es: «Subir» — en: «Upload»
- `upload_pending_delete` — es: «Borrar» — en: «Delete»
- `upload_pending_delete_title` — es: «¿Borrar este Hit?» — en: «Delete this Hit?»
- `upload_pending_delete_message` — es: «Se eliminará de tu dispositivo y no podrás recuperarlo.» — en: «It will be removed from your device and you won't be able to recover it.»
- `upload_pending_empty_title` — es: «No tienes Hits pendientes» — en: «You have no pending Hits»
- `upload_pending_empty_message` — es: «Cuando un Hit no se pueda subir, aparecerá aquí para que lo subas más tarde.» — en: «When a Hit can't be uploaded, it will show up here so you can upload it later.»
- `upload_record_saved_title` — es: «Registro guardado» — en: «Record saved»
- `upload_record_saved_subtitle` — es: «%1$s · %2$s» — en: «%1$s · %2$s»
- `upload_record_mark_new` — es: «Nueva marca personal · +%1$s» — en: «New personal best · +%1$s»
- `upload_record_mark_equal` — es: «Igualas tu marca personal» — en: «You match your personal best»
- `upload_record_mark_first` — es: «Primer registro» — en: «First record»
- `upload_record_plates` — es: «Peso discos» — en: «Plates weight»
- `upload_record_bar` — es: «Peso barra» — en: «Bar weight»
- `upload_record_note_title` — es: «Es un registro, no un Hit» — en: «It's a record, not a Hit»
- `upload_record_note_text` — es: «Suma a tu progreso, pero no entra en el ranking. Para competir, añade un vídeo y conviértelo en Hit.» — en: «It adds to your progress, but it doesn't enter the ranking. To compete, add a video and turn it into a Hit.»
- `upload_record_view_progress` — es: «Ver en mi progreso» — en: «See my progress»
- `upload_record_convert` — es: «Convertir en Hit» — en: «Turn into a Hit»
- `upload_record_edit_title` — es: «Editar registro» — en: «Edit record»
- `upload_record_edit_exercise` — es: «Ejercicio» — en: «Exercise»
- `upload_record_edit_total` — es: «Peso total (%1$s)» — en: «Total weight (%1$s)»
- `upload_record_edit_date` — es: «Fecha» — en: «Date»
- `upload_record_edit_note_title` — es: «Sigue siendo un registro» — en: «It's still a record»
- `upload_record_edit_note_text` — es: «Si cambias los pesos, se actualiza tu gráfica. No afecta al ranking.» — en: «If you change the weight, your chart is updated. It doesn't affect the ranking.»
- `upload_record_updated` — es: «Registro actualizado» — en: «Record updated»
- `upload_notif_preparing` — es: «Preparando tu vídeo» — en: «Preparing your video»
- `upload_notif_many_title` — es: «Subiendo %1$s Hits» — en: «Uploading %1$s Hits»
- `upload_notif_many_text` — es: «%1$s de %2$s · %3$s» — en: «%1$s of %2$s · %3$s»
- `upload_notif_stopped_title` — es: «Subida detenida» — en: «Upload stopped»
- `upload_notif_stopped_text` — es: «Abre HitBosss para continuar» — en: «Open HitBosss to continue»
- `upload_notif_open` — es: «Abrir» — en: «Open»

## Perfil (87 claves, 11 ⚠)

- `profile_title` — es: «Perfil» — en: «Profile»
- `profile_action_share` — es: «Compartir perfil» — en: «Share profile»
- `profile_action_edit` — es: «Editar perfil» — en: «Edit profile»
- `profile_action_settings` — es: «Ajustes» — en: «Settings»
- `profile_gender_male` — es: «Hombre» — en: «Male»
- `profile_gender_female` — es: «Mujer» — en: «Female»
- `profile_weight` — es: «Peso» — en: «Weight»
- `profile_height` — es: «Altura» — en: «Height»
- `profile_age` — es: «Edad» — en: «Age»
- `profile_age_years` (plural) — es: «[one] año · [other] años» — en: «[one] year · [other] years»
- `profile_tab_summary` — es: «Resumen» — en: «Summary»
- `profile_tab_hits` — es: «Hits» — en: «Hits» — *cambiada; antes es: «HITS» / en: «HITS»*
- `profile_tab_progress` — es: «Progreso» — en: «Progress»
- `profile_stats_title` — es: «Estadísticas» — en: «Stats»
- `profile_best_marks_title` — es: «Mejores marcas» — en: «Best marks»
- `profile_best_marks_exercise` — es: «Ejercicio» — en: «Exercise»
- `profile_best_marks_rank` — es: «RK» — en: «RK»
- ⚠ `profile_best_marks_row_description` — es: «%1$s: %2$s, %3$s, %4$s» — en: «%1$s: %2$s, %3$s, %4$s» — ⚠ TalkBack, sin Figma
- ⚠ `profile_best_marks_position_spoken` — es: «puesto %1$s» — en: «rank %1$s» — ⚠ TalkBack, sin Figma
- ⚠ `profile_best_marks_no_mark_spoken` — es: «sin marca» — en: «no mark» — ⚠ TalkBack, sin Figma
- `profile_hits_chip_ranked` — es: «En ranking» — en: «Ranked»
- `profile_hits_chip_beaten` — es: «Superados» — en: «Beaten»
- `profile_hits_section_ranked` (plural) — es: «[one] En ranking · %1$s Hit · [other] En ranking · %1$s Hits» — en: «[one] Ranked · %1$s Hit · [other] Ranked · %1$s Hits»
- `profile_hits_section_ranked_description` — es: «Tu mejor marca en cada ejercicio. Son las que puntúan.» — en: «Your best mark in each exercise. These are the ones that score.»
- `profile_hits_section_beaten` (plural) — es: «[one] Superados · %1$s Hit · [other] Superados · %1$s Hits» — en: «[one] Beaten · %1$s Hit · [other] Beaten · %1$s Hits»
- `profile_hits_section_beaten_description` — es: «Marcas que ya has batido. Siguen en tu historial, pero no puntúan.» — en: «Marks you have already beaten. They stay in your history, but they don't score.»
- `profile_hits_tag_ranked` — es: «En ranking» — en: «Ranked»
- `profile_hits_tag_beaten` — es: «Superado» — en: «Beaten»
- `profile_hits_exercise_sumo_short` — es: «P. muerto sumo» — en: «Sumo deadlift»
- ⚠ `profile_hits_thumbnail_description` — es: «%1$s, %2$s, %3$s, %4$s» — en: «%1$s, %2$s, %3$s, %4$s» — ⚠ TalkBack, sin Figma
- `profile_hits_filter` — es: «Filtrar por disciplina» — en: «Filter by discipline»
- `profile_hits_filter_active` (plural) — es: «[one] %1$d activa · [other] %1$d activas» — en: «[one] %1$d active · [other] %1$d active»
- `profile_hits_filter_title` — es: «Filtrar por disciplina» — en: «Filter by discipline»
- `profile_hits_filter_count` (plural) — es: «[one] %1$s Hit · [other] %1$s Hits» — en: «[one] %1$s Hit · [other] %1$s Hits»
- `profile_hits_filter_apply` — es: «Aplicar filtro» — en: «Apply filter»
- `profile_hits_filter_clear` — es: «Limpiar» — en: «Clear»
- `profile_hits_empty_title` — es: «Aún no tienes Hits» — en: «No Hits yet»
- `profile_hits_empty_message` — es: «Sube tu primer Hit y empieza a sumar HitPoints en tu ficha.» — en: «Upload your first Hit and start adding HitPoints to your profile.»
- `profile_hits_no_results_title` — es: «No tienes Hits de %1$s» — en: «You have no %1$s Hits»
- `profile_hits_no_results_message` — es: «Prueba con otra disciplina o quita el filtro.» — en: «Try another discipline or clear the filter.»
- `profile_progress_total_title` — es: «Mejora total desde tu primer Hit» — en: «Total improvement since your first Hit»
- `profile_progress_total_unit` — es: «%1$s entre todos los ejercicios» — en: «%1$s across all exercises»
- `profile_progress_legend_start` — es: «Al empezar» — en: «At the start»
- `profile_progress_legend_improvement` — es: «Tu mejora» — en: «Your improvement»
- `profile_progress_start` — es: «%1$s al empezar» — en: «%1$s at the start»
- `profile_progress_today` — es: «%1$s hoy» — en: «%1$s today»
- ⚠ `profile_progress_row_description` — es: «%1$s: %2$s, %3$s, mejora de %4$s» — en: «%1$s: %2$s, %3$s, improvement of %4$s» — ⚠ TalkBack, sin Figma
- `profile_origin_ranking` — es: «Ranking» — en: «Ranking»
- `profile_origin_hit` — es: «Hit» — en: «Hit»
- `profile_hits_section_ranked_description_other` — es: «Su mejor marca en cada ejercicio. Son las que puntúan.» — en: «Their best mark in each exercise. These are the ones that score.»
- `profile_hits_section_beaten_description_other` — es: «Marcas que ya ha batido. Siguen en su historial, pero no puntúan.» — en: «Marks they have already beaten. They stay in their history, but don't score.»
- `profile_hits_no_results_title_other` — es: «No tiene Hits de %1$s» — en: «They have no %1$s Hits»
- `profile_progress_total_title_other` — es: «Mejora total desde su primer Hit» — en: «Total improvement since their first Hit»
- `profile_progress_legend_improvement_other` — es: «Su mejora» — en: «Their improvement»
- `profile_other_empty_title` — es: «Todavía sin Hits» — en: «No Hits yet»
- `profile_other_empty_message` — es: «Cuando %1$s suba su primer Hit lo verás aquí.» — en: «When %1$s uploads their first Hit, you'll see it here.»
- `profile_other_error_title` — es: «No se ha podido cargar» — en: «Couldn't load»
- `profile_other_error_message` — es: «La ficha de este competidor no responde ahora mismo. Inténtalo de nuevo en unos segundos.» — en: «This competitor's profile isn't responding right now. Try again in a few seconds.»
- ⚠ `profile_not_found_title` — es: «Este perfil ya no existe» — en: «This profile no longer exists» — ⚠ USER_NOT_FOUND no dibujado (Q30)
- ⚠ `profile_not_found_message` — es: «Puede que haya cambiado su nombre de usuario o borrado su cuenta.» — en: «They may have changed their username or deleted their account.» — ⚠ USER_NOT_FOUND no dibujado (Q30)
- `profile_options_title` — es: «Opciones del perfil» — en: «Profile options»
- `profile_options_share_note` — es: «Envía el enlace de este perfil» — en: «Send the link to this profile»
- `profile_options_report` — es: «Denunciar perfil» — en: «Report profile»
- `profile_options_report_note` — es: «Avisa si incumple las normas» — en: «Let us know if it breaks the rules»
- ⚠ `profile_share_other_message` — es: «Comparte el enlace de este perfil para que otros competidores vean sus Hits y su posición en el ranking.» — en: «Share the link to this profile so other competitors can see their Hits and ranking position.» — ⚠ copy derivado (Q29): el Figma solo dibuja el del perfil propio
- `profile_share_link_label` — es: «Enlace del perfil» — en: «Profile link»
- `profile_share_link` — es: «Compartir enlace» — en: «Share link»
- `profile_share_copy` — es: «Copiar enlace» — en: «Copy link»
- `profile_share_copied` — es: «Enlace copiado» — en: «Link copied»
- ⚠ `profile_share_text` — es: «Mira el perfil de %1$s en HitBosss: %2$s» — en: «Check out %1$s's profile on HitBosss: %2$s» — *cambiada; antes es: «Comparte este perfil para que tus amigos los vean competir en los rankings. / %1$s» / en: «Share this profile so your friends can see them compete in the rankings. / %1$s»* — ⚠ copy derivado (Q29): el Figma solo dibuja el del perfil propio
- `profile_share_chooser_title` — es: «%1$s · Perfil» — en: «%1$s · Profile»
- `profile_card_stories` — es: «Stories» — en: «Stories»
- `profile_card_whatsapp` — es: «WhatsApp» — en: «WhatsApp»
- `profile_card_more` — es: «Más» — en: «More»
- `profile_card_save` — es: «Guardar» — en: «Save»
- `profile_card_saved` — es: «Guardado» — en: «Saved»
- `profile_card_saved_toast` — es: «Cromo guardado en la galería» — en: «Card saved to your gallery»
- `profile_card_save_error` — es: «No se pudo guardar. Reinténtalo» — en: «Couldn't save. Try again»
- `profile_card_first_hit` — es: «Primer Hit / en camino» — en: «First Hit / on its way»
- ⚠ `profile_card_description` — es: «Cromo de %1$s» — en: «%1$s's card» — ⚠ TalkBack, sin Figma
- `profile_card_share_text` — es: «Mira mi perfil en HitBosss: %1$s» — en: «Check out my profile on HitBosss: %1$s»
- `link_go_to_ranking` — es: «Ir al ranking» — en: «Go to ranking»
- `link_offline_header` — es: «Enlace» — en: «Link»
- `link_offline_message` — es: «No hemos podido abrir el enlace. Revisa tu internet.» — en: «We couldn't open the link. Check your internet connection.»
- ⚠ `profile_social_account` — es: «%1$s de %2$s» — en: «%2$s on %1$s» — ⚠ solo TalkBack (red y cuenta del botón de red social): sin Figma
- `profile_link_unavailable_title` — es: «Perfil no disponible» — en: «Profile unavailable»
- `profile_link_unavailable_message` — es: «No podemos mostrar este perfil. Comprueba el enlace o busca al competidor.» — en: «We can't show this profile. Check the link or search for the competitor.»

## Progreso (177 claves, 68 ⚠)

- `metrics_title` — es: «Progreso» — en: «Progress»
- `metrics_segment_physical` — es: «Físico» — en: «Physical»
- `metrics_segment_strength` — es: «Fuerza» — en: «Strength»
- `metrics_physical_section_state` — es: «Estado físico» — en: «Body status»
- `metrics_physical_section_goals` — es: «Objetivos» — en: «Goals»
- `metrics_physical_section_stats` — es: «Estadísticas» — en: «Statistics»
- `metrics_physical_section_visual` — es: «Evolución visual» — en: «Visual progress»
- `metrics_measures_title` — es: «Medidas corporales» — en: «Body measurements»
- `metrics_measures_height` — es: «Altura» — en: «Height»
- `metrics_measures_weight` — es: «Peso» — en: «Weight»
- `metrics_bmi_low_title` — es: «IMC bajo» — en: «Low BMI»
- `metrics_bmi_low_message` — es: «Tu IMC está por debajo de 18,5. Consúltalo con un especialista y revisa tu alimentación.» — en: «Your BMI is below 18.5. Check with a specialist and review your diet.»
- `metrics_bmi_healthy_title` — es: «IMC saludable» — en: «Healthy BMI»
- `metrics_bmi_healthy_message` — es: «Tu IMC está dentro del rango recomendado (18,5 – 24,9). ¡Sigue así!» — en: «Your BMI is within the recommended range (18.5 – 24.9). Keep it up!»
- `metrics_composition_title` — es: «Composición corporal» — en: «Body composition»
- `metrics_composition_fat` — es: «Grasa corporal» — en: «Body fat»
- `metrics_composition_muscle` — es: «Masa muscular» — en: «Muscle mass»
- `metrics_split_title` — es: «Reparto del peso» — en: «Weight breakdown»
- `metrics_split_fat` — es: «Grasa %1$s» — en: «Fat %1$s»
- `metrics_split_muscle` — es: «Músculo %1$s» — en: «Muscle %1$s»
- `metrics_split_other` — es: «Otros» — en: «Other»
- `metrics_measures_sheet_description` — es: «Actualiza tu altura y tu peso para recalcular tu IMC.» — en: «Update your height and weight to recalculate your BMI.»
- `metrics_measures_sheet_height` — es: «Altura (%1$s)» — en: «Height (%1$s)»
- `metrics_measures_sheet_weight` — es: «Peso (%1$s)» — en: «Weight (%1$s)»
- `metrics_composition_sheet_description` — es: «Escribe tu porcentaje de grasa y tu masa muscular.» — en: «Enter your body fat percentage and your muscle mass.»
- `metrics_composition_sheet_fat` — es: «Grasa corporal (%)» — en: «Body fat (%)»
- `metrics_composition_sheet_muscle` — es: «Masa muscular (%1$s)» — en: «Muscle mass (%1$s)»
- `metrics_sheet_save` — es: «Guardar» — en: «Save»
- ⚠ `metrics_empty_title` — es: «Empieza a registrar» — en: «Start tracking» — ⚠ vacío «Empieza a registrar» no dibujado (A20.3)
- ⚠ `metrics_empty_message` — es: «Añade tu peso y tus medidas para ver tu evolución y compararte con la comunidad.» — en: «Add your weight and measurements to see your progress and compare yourself with the community.» — ⚠ vacío «Empieza a registrar» no dibujado (A20.3)
- ⚠ `metrics_empty_action` — es: «Añadir medidas» — en: «Add measurements» — ⚠ vacío «Empieza a registrar» no dibujado (A20.3)
- `metrics_save_weight_error` — es: «No se ha podido guardar el peso» — en: «Couldn't save your weight»
- ⚠ `metrics_save_composition_error` — es: «No se ha podido guardar la composición corporal» — en: «Couldn't save your body composition» — ⚠ no dibujado
- `metrics_goal_title_weight` — es: «Objetivo de peso» — en: «Weight goal»
- `metrics_goal_title_fat` — es: «Objetivo de grasa» — en: «Body fat goal»
- `metrics_goal_title_muscle` — es: «Objetivo de masa muscular» — en: «Muscle mass goal»
- `metrics_goal_progress` — es: «Progreso» — en: «Progress»
- `metrics_goal_remaining` — es: «Te faltan %1$s %2$s para alcanzar tu objetivo» — en: «%1$s %2$s left to reach your goal»
- `metrics_goals_history` — es: «Historial de objetivos» — en: «Goal history»
- `metrics_goal_tag_in_progress` — es: «En curso» — en: «In progress»
- `metrics_goal_tag_reached` — es: «Conseguido» — en: «Achieved»
- `metrics_goal_empty_title` — es: «Sin objetivos» — en: «No goals»
- `metrics_goal_empty_message` — es: «Marca un objetivo de peso, grasa o músculo y te diremos cuánto te falta cada semana.» — en: «Set a weight, body fat or muscle goal and we'll tell you how far you are each week.»
- `metrics_goal_sheet_title_weight` — es: «Añadir objetivo de peso» — en: «Add weight goal»
- `metrics_goal_sheet_title_fat` — es: «Añadir objetivo de grasa» — en: «Add body fat goal»
- `metrics_goal_sheet_title_muscle` — es: «Añadir objetivo de masa muscular» — en: «Add muscle mass goal»
- `metrics_goal_sheet_description` — es: «Marca un objetivo y sigue tu progreso semana a semana.» — en: «Set a goal and track your progress week by week.»
- `metrics_goal_sheet_target` — es: «Objetivo (%1$s)» — en: «Goal (%1$s)»
- `metrics_goal_sheet_placeholder` — es: «Ej. 75» — en: «E.g. 75»
- `metrics_goal_sheet_save` — es: «Guardar objetivo» — en: «Save goal»
- `metrics_goal_delete_question` — es: «¿Eliminar este objetivo?» — en: «Delete this goal?»
- `metrics_goal_delete_question_message` — es: «Perderás el objetivo y todo su progreso. No se puede deshacer.» — en: «You'll lose the goal and all its progress. This can't be undone.»
- ⚠ `metrics_goals_history_expanded` — es: «Desplegado» — en: «Expanded» — ⚠ TalkBack, sin Figma
- ⚠ `metrics_goals_history_collapsed` — es: «Plegado» — en: «Collapsed» — ⚠ TalkBack, sin Figma
- `metrics_evolution_title_weight` — es: «Evolución de peso» — en: «Weight progress»
- `metrics_evolution_title_fat` — es: «Evolución de grasa» — en: «Body fat progress»
- `metrics_evolution_title_muscle` — es: «Evolución de músculo» — en: «Muscle progress»
- `metrics_evolution_more` — es: «Más detalles» — en: «More details»
- `metrics_evolution_range_week` — es: «Semana» — en: «Week»
- `metrics_evolution_range_month` — es: «Mes» — en: «Month»
- `metrics_evolution_range_half_year` — es: «6 meses» — en: «6 months»
- `metrics_evolution_range_year` — es: «Año» — en: «Year»
- `metrics_evolution_week_label` — es: «Semana del %1$d al %2$d de %3$s» — en: «Week of %3$s %1$d–%2$d»
- `metrics_evolution_week_label_cross` — es: «Semana del %1$d de %2$s al %3$d de %4$s» — en: «Week of %2$s %1$d – %4$s %3$d»
- `metrics_evolution_legend_weight` — es: «Peso» — en: «Weight»
- `metrics_evolution_legend_fat` — es: «Grasa» — en: «Body fat»
- `metrics_evolution_legend_muscle` — es: «Músculo» — en: «Muscle»
- `metrics_evolution_legend_goal` — es: «Objetivo» — en: «Goal»
- ⚠ `metrics_evolution_current_week` — es: «Semana actual» — en: «This week» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_previous_week` — es: «Semana pasada» — en: «Last week» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_current_month` — es: «Mes actual» — en: «This month» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_previous_month` — es: «Mes pasado» — en: «Last month» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_lost_week` — es: «Has perdido %1$s %2$s esta semana» — en: «You've lost %1$s %2$s this week» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_gained_week` — es: «Has ganado %1$s %2$s esta semana» — en: «You've gained %1$s %2$s this week» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_same_week` — es: «Sin cambios esta semana» — en: «No change this week» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_lost_month` — es: «Has perdido %1$s %2$s este mes» — en: «You've lost %1$s %2$s this month» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_gained_month` — es: «Has ganado %1$s %2$s este mes» — en: «You've gained %1$s %2$s this month» — ⚠ no está en el Figma (F7.4a)
- ⚠ `metrics_evolution_same_month` — es: «Sin cambios este mes» — en: «No change this month» — ⚠ no está en el Figma (F7.4a)
- `metrics_evolution_average` — es: «Media» — en: «Average»
- ⚠ `metrics_evolution_records` — es: «Registros» — en: «Entries» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- `metrics_evolution_record_date` — es: «%1$d %2$s %3$d» — en: «%2$s %1$d, %3$d»
- ⚠ `metrics_evolution_previous_period` — es: «Período anterior» — en: «Previous period» — ⚠ estado/TalkBack sin dibujo (B6)
- ⚠ `metrics_evolution_next_period` — es: «Período siguiente» — en: «Next period» — ⚠ estado/TalkBack sin dibujo (B6)
- ⚠ `metrics_evolution_empty_title` — es: «Sin registros» — en: «No entries» — ⚠ estado/TalkBack sin dibujo (B6)
- ⚠ `metrics_evolution_empty_message` — es: «No hay registros en este período.» — en: «There are no entries in this period.» — ⚠ estado/TalkBack sin dibujo (B6)
- ⚠ `metrics_evolution_chart_description` — es: «%1$s de %2$s a %3$s %4$s» — en: «%1$s from %2$s to %3$s %4$s» — ⚠ estado/TalkBack sin dibujo (B6)
- ⚠ `metrics_evolution_chart_description_goal` — es: «%1$s de %2$s a %3$s %4$s. Objetivo: %5$s %4$s» — en: «%1$s from %2$s to %3$s %4$s. Goal: %5$s %4$s» — ⚠ estado/TalkBack sin dibujo (B6)
- ⚠ `metrics_evolution_chart_description_empty` — es: «%1$s: sin registros» — en: «%1$s: no entries» — ⚠ estado/TalkBack sin dibujo (B6)
- ⚠ `metrics_evolution_add_record` — es: «Añadir registro» — en: «Add entry» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_title_weight` — es: «Añadir registro de peso» — en: «Add weight entry» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_title_fat` — es: «Añadir registro de grasa» — en: «Add body fat entry» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_title_muscle` — es: «Añadir registro de músculo» — en: «Add muscle entry» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_description` — es: «Registra tu medición de hoy para ver tu evolución.» — en: «Log today's measurement to track your progress.» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_weight` — es: «Peso (%1$s)» — en: «Weight (%1$s)» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_fat` — es: «Grasa (%)» — en: «Body fat (%)» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_muscle` — es: «Músculo (%1$s)» — en: «Muscle (%1$s)» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_placeholder` — es: «Ej. 70,5» — en: «E.g. 70.5» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_date` — es: «Fecha» — en: «Date» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_sheet_save` — es: «Guardar registro» — en: «Save entry» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_edit_title_weight` — es: «Editar registro de peso» — en: «Edit weight entry» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_edit_title_fat` — es: «Editar registro de grasa» — en: «Edit body fat entry» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_edit_title_muscle` — es: «Editar registro de músculo» — en: «Edit muscle entry» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_edit_description_weight` — es: «Cambia el peso de tu registro.» — en: «Change the weight of your entry.» — ⚠ copy derivado (F7.4b): «Cambia el peso / la grasa / el músculo de tu registro»
- ⚠ `metrics_record_edit_description_fat` — es: «Cambia la grasa de tu registro.» — en: «Change the body fat of your entry.» — ⚠ copy derivado (F7.4b): «Cambia el peso / la grasa / el músculo de tu registro»
- ⚠ `metrics_record_edit_description_muscle` — es: «Cambia el músculo de tu registro.» — en: «Change the muscle of your entry.» — ⚠ copy derivado (F7.4b): «Cambia el peso / la grasa / el músculo de tu registro»
- ⚠ `metrics_record_edit_save` — es: «Guardar cambios» — en: «Save changes» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_updated` — es: «Registro actualizado» — en: «Entry updated» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_delete_question` — es: «¿Eliminar este registro?» — en: «Delete this entry?» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_delete_message` — es: «Se eliminará el registro del %1$s (%2$s). No se puede deshacer.» — en: «The entry from %1$s (%2$s) will be deleted. This can't be undone.» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_deleted` — es: «Registro eliminado» — en: «Entry deleted» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- ⚠ `metrics_record_options` — es: «Opciones del registro del %1$s» — en: «Options for the entry from %1$s» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- `metrics_photos_title` — es: «Fotos de progreso» — en: «Progress photos»
- `metrics_photos_individual` — es: «Individual» — en: «Single» — *cambiada; antes es: «Individual» / en: «Individual»*
- `metrics_photos_compare` — es: «Comparado» — en: «Compare» — *cambiada; antes es: «Comparado» / en: «Compared»*
- `metrics_photos_weight` — es: «Peso» — en: «Weight»
- `metrics_photos_fat` — es: «Grasa» — en: «Fat»
- `metrics_photos_muscle` — es: «Músculo» — en: «Muscle»
- `metrics_photos_empty_title` — es: «Tu evolución visual» — en: «Your visual progress»
- `metrics_photos_empty_message` — es: «Sube tu primera foto para comparar tu cuerpo con el paso del tiempo. Solo la ves tú.» — en: «Upload your first photo to compare your body over time. Only you can see it.»
- `metrics_photos_add_title` — es: «Añadir foto de progreso» — en: «Add progress photo»
- `metrics_photos_add_description` — es: «Haz una foto o elige una de tu galería. Se guardará con tu peso, grasa y músculo de ese día.» — en: «Take a photo or choose one from your gallery. It will be saved with that day's weight, fat and muscle.»
- `metrics_photos_add_camera` — es: «Hacer una foto» — en: «Take a photo»
- `metrics_photos_add_gallery` — es: «Elegir de la galería» — en: «Choose from gallery»
- ⚠ `metrics_photos_photo_of` — es: «Foto del %1$s» — en: «Photo from %1$s» — ⚠ TalkBack, sin Figma
- `metrics_weekday_initials` (lista) — es: «L | M | X | J | V | S | D» — en: «M | T | W | T | F | S | S»
- `metrics_month_initials` (lista) — es: «E | F | M | A | M | J | J | A | S | O | N | D» — en: «J | F | M | A | M | J | J | A | S | O | N | D»
- `metrics_month_names` (lista) — es: «enero | febrero | marzo | abril | mayo | junio | julio | agosto | septiembre | octubre | noviembre | diciembre» — en: «January | February | March | April | May | June | July | August | September | October | November | December»
- `metrics_month_short` (lista) — es: «ene | feb | mar | abr | may | jun | jul | ago | sep | oct | nov | dic» — en: «Jan | Feb | Mar | Apr | May | Jun | Jul | Aug | Sep | Oct | Nov | Dec»
- `metrics_strength_section_competitive` — es: «Datos competitivos» — en: «Competitive stats»
- `metrics_strength_goal_title` — es: «Tu objetivo» — en: «Your goal»
- `metrics_strength_goal_sheet_title` — es: «Objetivo · %1$s» — en: «Goal · %1$s»
- ⚠ `metrics_strength_goal_empty_message` — es: «Marca un objetivo de peso para este ejercicio y te diremos cuánto te falta.» — en: «Set a weight goal for this exercise and we'll tell you how far you are from it.» — ⚠ copy inventado, sin Figma
- `metrics_strength_improvement` — es: «Mejora acumulada» — en: «Total improvement»
- `metrics_strength_rate` — es: «Ritmo de progreso» — en: «Progress rate»
- `metrics_strength_advantage` — es: «Ventaja comunidad» — en: «Community edge»
- `metrics_strength_ranking` — es: «Porcentaje de ranking» — en: «Ranking percentage»
- `metrics_strength_rival` — es: «Próximo rival a superar» — en: «Next rival to beat»
- `metrics_strength_per_month` — es: «%1$s/mes» — en: «%1$s/mo»
- `metrics_strength_rival_gap` — es: «Te saca una ventaja de %1$s %2$s» — en: «They lead you by %1$s %2$s»
- ⚠ `metrics_strength_no_rival` — es: «No hay ningún rival por encima. ¡Eres el número 1!» — en: «No rival above you. You're number 1!» — ⚠ texto de la 3.x, sin Figma
- `metrics_strength_info_improvement` — es: «Kilos que has sumado en este ejercicio desde tu primer registro: tu mejor marca actual menos tu primera marca.» — en: «Weight you've added in this exercise since your first log: your current best minus your first mark.»
- `metrics_strength_info_rate` — es: «Media de kilos que mejoras al mes en este ejercicio, calculada con tus registros de los últimos 6 meses.» — en: «Average weight you improve per month in this exercise, based on your logs from the last 6 months.»
- `metrics_strength_info_advantage` — es: «Diferencia entre tu mejor marca y la media de los competidores de tu nivel, género y peso corporal.» — en: «Difference between your best and the average of competitors of your level, gender and body weight.»
- `metrics_strength_info_ranking` — es: «Tu posición en el ranking expresada en porcentaje: estás por delante del %1$d %% de los competidores.» — en: «Your ranking position as a percentage: you're ahead of %1$d %% of competitors.»
- `metrics_strength_info_ranking_unknown` — es: «Tu posición en el ranking expresada en porcentaje.» — en: «Your ranking position as a percentage.»
- `metrics_strength_info_rival` — es: «Competidor inmediatamente por encima de ti en el ranking de este ejercicio y los kilos que te saca.» — en: «The competitor right above you in this exercise's ranking and how much more they lift.»
- `metrics_strength_info_ok` — es: «Entendido» — en: «Got it»
- ⚠ `metrics_strength_info_action` — es: «Qué significa %1$s» — en: «What %1$s means» — ⚠ TalkBack, sin Figma
- `metrics_strength_evolution_title` — es: «Evolución» — en: «Progress»
- ⚠ `metrics_strength_legend_record` — es: «Registro» — en: «Record» — ⚠ dudosa: «registro» = «record» en Fuerza (Físico dice «entry»); «record» choca con «récord»
- `metrics_strength_legend_hit` — es: «Hit» — en: «Hit»
- `metrics_strength_gained_week` — es: «Has subido %1$s %2$s respecto a la semana pasada» — en: «You're up %1$s %2$s from last week»
- `metrics_strength_lost_week` — es: «Has bajado %1$s %2$s respecto a la semana pasada» — en: «You're down %1$s %2$s from last week»
- `metrics_strength_same_week` — es: «Sin cambios respecto a la semana pasada» — en: «No change from last week»
- `metrics_strength_gained_month` — es: «Has subido %1$s %2$s respecto al mes pasado» — en: «You're up %1$s %2$s from last month»
- `metrics_strength_lost_month` — es: «Has bajado %1$s %2$s respecto al mes pasado» — en: «You're down %1$s %2$s from last month»
- `metrics_strength_same_month` — es: «Sin cambios respecto al mes pasado» — en: «No change from last month»
- `metrics_strength_empty_title` — es: «Sin datos de fuerza» — en: «No strength data»
- `metrics_strength_empty_message` — es: «Sube tu primer Hit de %1$s para ver tu progreso, tu ritmo y tu próximo rival.» — en: «Upload your first %1$s Hit to see your progress, your pace and your next rival.»
- ⚠ `metrics_record_view` — es: «Ver registro» — en: «View record» — ⚠ dudosa: «registro» = «entry» en Físico y «record» en Fuerza; unificar
- `metrics_strength_evolution_detail_title` — es: «Evolución · %1$s» — en: «Progress · %1$s»
- `metrics_strength_best` — es: «Mejor marca» — en: «Best lift»
- ⚠ `metrics_strength_record_title` — es: «Nuevo registro» — en: «New record» — ⚠ dudosa: «registro» = «record» en Fuerza (Físico dice «entry»); «record» choca con «récord»
- ⚠ `metrics_strength_record_total_hint` — es: «Discos + barra» — en: «Plates + bar» — ⚠ dudosa: «registro» = «record» en Fuerza (Físico dice «entry»); «record» choca con «récord»
- ⚠ `metrics_strength_record_plates` — es: «Discos (%1$s)» — en: «Plates (%1$s)» — ⚠ dudosa: «registro» = «record» en Fuerza (Físico dice «entry»); «record» choca con «récord»
- ⚠ `metrics_strength_record_bar` — es: «Barra (%1$s)» — en: «Bar (%1$s)» — ⚠ dudosa: «registro» = «record» en Fuerza (Físico dice «entry»); «record» choca con «récord»
- ⚠ `metrics_strength_record_plates_placeholder` — es: «Ej. 160» — en: «E.g. 160» — ⚠ dudosa: «registro» = «record» en Fuerza (Físico dice «entry»); «record» choca con «récord»
- ⚠ `metrics_strength_record_note` — es: «Suma a tu progreso, pero no entra en el ranking. Para competir, sube un Hit con vídeo.» — en: «It counts towards your progress, but not the ranking. To compete, upload a Hit with video.» — ⚠ dudosa: «registro» = «record» en Fuerza (Físico dice «entry»); «record» choca con «récord»
- ⚠ `metrics_strength_record_view_title` — es: «Registro» — en: «Record» — ⚠ dudosa: «registro» = «record» en Fuerza (Físico dice «entry»); «record» choca con «récord»
- ⚠ `metrics_photos_options` — es: «Opciones de la foto» — en: «Photo options» — ⚠ solo TalkBack (acción de mantener pulsada una foto, D9): sin Figma
- ⚠ `metrics_photos_replace` — es: «Reemplazar foto» — en: «Replace photo» — ⚠ sin Figma (D9, F15.14): texto literal de iOS
- ⚠ `metrics_photos_delete` — es: «Eliminar foto» — en: «Delete photo» — ⚠ sin Figma (D9, F15.14): texto literal de iOS
- ⚠ `metrics_photos_replace_description` — es: «Haz una foto o elige una de tu galería. Mantendrá la fecha, el peso, la grasa y el músculo de la foto que sustituye.» — en: «Take a photo or choose one from your gallery. It keeps the date, weight, fat and muscle of the photo it replaces.» — ⚠ sin Figma (D9, F15.14): texto literal de iOS
- ⚠ `metrics_photos_delete_title` — es: «¿Eliminar esta foto?» — en: «Delete this photo?» — ⚠ sin Figma (D9, F15.14): texto literal de iOS
- ⚠ `metrics_photos_delete_message` — es: «Se eliminará la foto del %1$s. No se puede deshacer.» — en: «The photo from %1$s will be deleted. This can't be undone.» — ⚠ sin Figma (D9, F15.14): texto literal de iOS
- ⚠ `metrics_photos_replaced` — es: «Foto reemplazada» — en: «Photo replaced» — ⚠ sin Figma (D9, F15.14): texto literal de iOS
- ⚠ `metrics_photos_deleted` — es: «Foto eliminada» — en: «Photo deleted» — ⚠ sin Figma (D9, F15.14): texto literal de iOS

## Ajustes (134 claves, 22 ⚠)

- `settings_section_account` — es: «Cuenta» — en: «Account»
- `settings_section_compete` — es: «Competir» — en: «Compete»
- `settings_section_community` — es: «Comunidad y ayuda» — en: «Community and help»
- `settings_section_session` — es: «Sesión» — en: «Session»
- `settings_edit_profile_note` — es: «Foto, usuario, redes y datos personales» — en: «Photo, username, socials and personal details»
- `settings_language_current` — es: «Español» — en: «English»
- `settings_measurement` — es: «Sistema de medida» — en: «Measurement system»
- `settings_measurement_metric` — es: «Métrico» — en: «Metric»
- `settings_measurement_imperial` — es: «Imperial» — en: «Imperial»
- `settings_archived_hits` — es: «Hits archivados» — en: «Archived Hits» — *F15.4: sustituye a `settings_hidden_hits` («Hits ocultos» / «Hidden Hits»)*
- `settings_rules` — es: «Reglas de HitBosss» — en: «HitBosss rules»
- `settings_record_guide` — es: «Guía para grabar un Hit» — en: «How to record a Hit»
- `settings_calculator` — es: «Calculadora de HitPoints» — en: «HitPoints calculator»
- `settings_invite` — es: «Invita a tus amigos» — en: «Invite your friends»
- `settings_share_text` — es: «Únete a nuestra comunidad en HitBosss y compite en el ranking. Descarga la app aquí: %1$s» — en: «Join our community on HitBosss and compete in the ranking. Download the app here: %1$s» — *cambiada; antes es: «Únete a nuestra comunidad en HitBoss y compite en el ranking. Descarga la app aquí: https://play.google.com/store/apps/details?id=com.hitbosss» / en: «Join our community on HitBoss and compete in the ranking. Download the app here: https://play.google.com/store/apps/details?id=com.hitbosss»*
- `settings_version` — es: «HitBosss · versión %1$s» — en: «HitBosss · version %1$s»
- `settings_support_message` — es: «¿Tienes algún problema con la app o con un Hit? Escríbenos y te responderemos lo antes posible.» — en: «Having a problem with the app or a Hit? Write to us and we'll get back to you as soon as possible.»
- `settings_support_write` — es: «Escribir al equipo de soporte» — en: «Write to the support team»
- `settings_support_rules` — es: «Consultar las reglas» — en: «Check the rules»
- ⚠ `settings_mail_copied` — es: «No hay ninguna app de correo. Hemos copiado la dirección: %1$s» — en: «No email app found. We've copied the address: %1$s» — ⚠ no dibujado
- `settings_feedback_message` — es: «¿Cómo prefieres escribirnos? Cuéntanos lo que quieras, estamos deseando leerte.» — en: «How would you like to reach us? Tell us anything, we can't wait to read it.»
- `settings_feedback_mail` — es: «Correo electrónico» — en: «Email»
- `settings_feedback_instagram` — es: «Mensaje de Instagram» — en: «Instagram message»
- `settings_invite_title` — es: «Compartir app» — en: «Share app»
- `settings_invite_message` — es: «Comparte la app y compite con tus amigos en el ranking.» — en: «Share the app and compete with your friends in the ranking.»
- `settings_invite_mail` — es: «Correo» — en: «Email»
- `settings_invite_copy` — es: «Copiar» — en: «Copy»
- `settings_invite_link_label` — es: «Enlace de la app» — en: «App link»
- ⚠ `settings_archived_count` (plural) — es: «[one] %1$d Hit archivado · [many] %1$d Hits archivados · [other] %1$d Hits archivados» — en: «[one] %1$d archived Hit · [other] %1$d archived Hits» — ⚠ plural: el singular no está dibujado
- ⚠ `settings_archived_note` — es: «Solo tú los ves. Mientras estén archivados, no cuentan en el ranking.» — en: «Only you can see them. While archived, they don't count in the ranking.» — ⚠ copy propio por D1 (un archivado no cuenta en el ranking); el Figma dice «Solo tú los ves. Si alguno es tu mejor marca, sigue en el ranking.»
- `settings_archived_empty_title` — es: «No tienes Hits archivados» — en: «You have no archived Hits»
- `settings_archived_empty_message` — es: «Cuando archives un Hit desde tu perfil, aparecerá aquí. Solo tú los verás.» — en: «When you archive a Hit from your profile, it will show up here. Only you will see them.»
- `settings_language_title` — es: «Cambia el idioma» — en: «Change the language» — *cambiada; antes es: «Cambia el idioma» / en: «Change language»*
- `settings_language_message` — es: «Elige el idioma de HitBosss en la siguiente pantalla y vuelve a competir.» — en: «Choose the HitBosss language on the next screen and get back to competing.» — *cambiada; antes es: «Configura el idioma de HitBosss en la siguiente pantalla y sigue compitiendo sin distracciones.» / en: «Change the app's language on the next screen and carry on competing without any distractions.»*
- `settings_measurement_sheet_title` — es: «Elige sistema de medida» — en: «Choose measurement system»
- `settings_measurement_metric_option` — es: «Sistema métrico» — en: «Metric system»
- `settings_measurement_metric_note` — es: «Kilos y centímetros» — en: «Kilograms and centimetres»
- `settings_measurement_imperial_option` — es: «Sistema imperial» — en: «Imperial system»
- `settings_measurement_imperial_note` — es: «Libras, pies y pulgadas» — en: «Pounds, feet and inches»
- `settings_measurement_confirm_title` — es: «¿Cambiar el sistema de medida?» — en: «Change the measurement system?»
- `settings_measurement_confirm_message` — es: «Todas las unidades se actualizarán automáticamente. Puedes volver a cambiarlo cuando quieras.» — en: «All units will update automatically. You can change it back whenever you like.»
- `settings_measurement_confirm` — es: «Cambiar» — en: «Change»
- `settings_logout_message` — es: «Si mantienes tu sesión iniciada, podrás consultar el ranking más rápido.» — en: «If you stay signed in, you'll be able to check the ranking faster.» — *cambiada; antes es: «Si sigues con la sesión iniciada, podrás consultar el ranking más rápido.» / en: «If you remain signed in, you will be able to check the ranking more quickly.»*
- `settings_delete_title` — es: «¿De verdad quieres eliminar tu cuenta?» — en: «Do you really want to delete your account?» — *cambiada; antes es: «¿Seguro que quieres eliminar tu cuenta?» / en: «Are you sure you want to delete your account?»*
- `settings_delete_message` — es: «Una vez eliminada no podrás recuperarla. Quizás prefieras darte un tiempo de descanso y cerrar sesión.» — en: «Once deleted, you won't be able to recover it. Maybe you'd rather take a break and sign out.» — *cambiada; antes es: «Una vez eliminada tu cuenta, no podrás recuperarla. Quizá prefieras tomarte un descanso.» / en: «Once your account is deleted, you won't be able to recover it. Maybe you'd prefer to take a break.»*
- `settings_delete_confirm` — es: «Eliminar» — en: «Delete»
- `settings_edit_photo_section` — es: «Foto de perfil» — en: «Profile photo»
- `settings_edit_photo_title` — es: «Tu foto» — en: «Your photo»
- `settings_edit_photo_note` — es: «Se muestra en tu perfil y en el ranking» — en: «Shown on your profile and in the ranking»
- `settings_edit_photo_remove` — es: «Eliminar foto» — en: «Remove photo»
- `settings_edit_photo_add` — es: «Añadir foto» — en: «Add photo»
- `settings_edit_photo_change` — es: «Cambiar foto» — en: «Change photo»
- `settings_edit_profile_section` — es: «Perfil» — en: «Profile»
- `settings_edit_username` — es: «Nombre de usuario» — en: «Username»
- `settings_edit_username_help` — es: «Es lo que verán los demás en tu perfil y en el ranking» — en: «It's what others will see on your profile and in the ranking»
- `settings_edit_social_section` — es: «Redes sociales» — en: «Social networks»
- `settings_edit_social_placeholder` — es: «Tu usuario de %1$s» — en: «Your %1$s username»
- `settings_edit_social_remove` — es: «Quitar %1$s» — en: «Remove %1$s»
- `settings_edit_social_add` — es: «Añadir red social» — en: «Add social network»
- `settings_edit_social_help` — es: «Puedes mostrar hasta %1$d redes en tu perfil.» — en: «You can show up to %1$d networks on your profile.»
- `settings_edit_personal_section` — es: «Datos personales» — en: «Personal details»
- `settings_edit_gender` — es: «Género» — en: «Gender»
- `settings_edit_birth` — es: «Fecha de nacimiento» — en: «Date of birth»
- ⚠ `settings_edit_birth_pattern` — es: «dd/MM/yyyy» — en: «MM/dd/yyyy» — ⚠ dudosa: formato MM/dd/yyyy en inglés
- `settings_edit_country` — es: «País» — en: «Country»
- `settings_edit_info_title` — es: «¿Buscas tu peso o tu altura?» — en: «Looking for your weight or height?»
- `settings_edit_info_message` — es: «Se actualizan desde Progreso › Físico, junto al resto de tus medidas.» — en: «They're updated from Progress › Physical, along with the rest of your measurements.»
- `settings_edit_save` — es: «Guardar cambios» — en: «Save changes»
- `settings_edit_photo_sheet` — es: «Foto principal» — en: «Main photo»
- `settings_edit_social_added` — es: «Ya añadida» — en: «Already added»
- `settings_edit_social_add_account` — es: «Añadir tu cuenta» — en: «Add your account»
- `settings_edit_leave_title` — es: «¿Salir sin guardar?» — en: «Leave without saving?»
- `settings_edit_leave_message` — es: «Tienes cambios sin guardar. Si sales ahora, los perderás.» — en: «You have unsaved changes. If you leave now, you'll lose them.»
- `settings_edit_leave_confirm` — es: «No guardar» — en: «Don't save»
- `settings_rules_intro` — es: «Compite con honestidad, respeta a la comunidad y alcanza tu mejor versión.» — en: «Compete honestly, respect the community and become your best self.»
- `settings_rules_norms_note` — es: «Cómo competir de forma justa» — en: «How to compete fairly»
- `settings_rules_errors_note` — es: «Lo que tiene consecuencias» — en: «What has consequences»
- `settings_rules_tips_note` — es: «Mejorar no es solo levantar más peso» — en: «Improving is not just lifting more weight»
- `settings_rules_norms_title` — es: «Las 7 normas de la comunidad» — en: «The 7 community rules»
- `settings_rules_norms_subtitle` — es: «Compite con honestidad, respeta a la comunidad y alcanza tu mejor versión.» — en: «Compete honestly, respect the community and become your best self.»
- `settings_rules_norms_items` (lista) — es: «No mientas con los pesos | Técnica correcta siempre | Sube los Hits en el ejercicio correspondiente | No edites ni manipules los vídeos | No hagas trampas | Evita contenido inapropiado o engañoso | Participa con responsabilidad» — en: «Don't lie about the weights | Correct technique, always | Upload Hits to the right exercise | Don't edit or tamper with videos | Don't cheat | Avoid inappropriate or misleading content | Take part responsibly»
- `settings_rules_norms_texts` (lista) — es: «La transparencia es clave. Sé honesto con los kilos que levantas. | Sigue los estándares de los tutoriales para validar tu levantamiento. | Registra cada levantamiento en su categoría correcta. | Los vídeos deben grabarse y subirse desde la app, sin modificaciones. | Si intentas engañar, te penalizamos. | Nada ofensivo, manipulado o ajeno a la app. Usa el sistema de reportes con responsabilidad. | Asegúrate de estar en condiciones óptimas para levantar.» — en: «Transparency is key. Be honest about the kilos you lift. | Follow the tutorial standards to validate your lift. | Log each lift in its correct category. | Videos must be recorded and uploaded from the app, unmodified. | If you try to cheat, we'll penalize you. | Nothing offensive, manipulated or unrelated to the app. Use the reporting system responsibly. | Make sure you're in top condition to lift.»
- `settings_rules_errors_title` — es: «Los 7 errores que no debes cometer» — en: «The 7 mistakes you must not make»
- `settings_rules_errors_subtitle` — es: «Queremos una comunidad que sea justa y respetuosa.» — en: «We want a community that is fair and respectful.»
- `settings_rules_errors_items` (lista) — es: «No reportes sin motivo | Si mientes con los pesos o la técnica, hay consecuencias | Si manipulas vídeos o datos, te expulsamos | Nada de burlas ni faltas de respeto | No subas contenido ajeno o robado | No manipules el sistema de clasificación | Si abusas, te vetamos para siempre» — en: «Don't report without a reason | If you lie about weights or technique, there are consequences | If you tamper with videos or data, you're out | No mocking or disrespect | Don't upload someone else's or stolen content | Don't game the ranking system | If you abuse it, you're banned for good»
- `settings_rules_errors_texts` (lista) — es: «Un reporte falso puede traerte sanciones o restricciones. | Puedes salir del ranking o quedar vetado. | Tolerancia cero con las alteraciones. | Esto es una comunidad de apoyo, no de juicio. | Cada Hit tiene que ser tuyo. Si no lo es, te sancionamos. | Si registras Hits en categorías erróneas, perderás tu puesto. | Respetar las normas es lo que te mantiene compitiendo.» — en: «A false report can lead to penalties or restrictions. | You can be removed from the ranking or banned. | Zero tolerance for alterations. | This is a supportive community, not a judgmental one. | Every Hit has to be yours. If it isn't, we'll penalize you. | If you log Hits in the wrong categories, you'll lose your position. | Respecting the rules is what keeps you competing.»
- `settings_rules_tips_title` — es: «Los 7 consejos para crecer» — en: «The 7 tips to grow»
- `settings_rules_tips_subtitle` — es: «Mejorar no es solo levantar más peso.» — en: «Improving is not just lifting more weight.»
- `settings_rules_tips_items` (lista) — es: «Acude a un entrenador profesional | Domina la técnica antes de subir peso | Calienta antes de tu intento máximo | Escucha a tu cuerpo | La constancia es clave | Usa equipamiento adecuado | Disfruta el proceso y la comunidad» — en: «Work with a professional coach | Master technique before adding weight | Warm up before your max attempt | Listen to your body | Consistency is key | Use the right gear | Enjoy the process and the community»
- `settings_rules_tips_texts` (lista) — es: «Te ayudará a evitar lesiones y mejorar tu progreso. | Un levantamiento limpio vale más que uno mal hecho. | Haz series progresivas para preparar cuerpo y mente. | Si hay dolor o molestias, descansa. | Sé paciente, sigue un plan y descansa bien. | Rodilleras, cinturón, muñequeras… Seguridad ante todo. | Aprende, comparte y crece con otros atletas.» — en: «They'll help you avoid injuries and improve your progress. | A clean lift is worth more than a sloppy one. | Do progressive sets to prepare body and mind. | If there's pain or discomfort, rest. | Be patient, follow a plan and rest well. | Knee sleeves, belt, wrist wraps… Safety first. | Learn, share and grow with other athletes.»
- `settings_guide_intro` — es: «Elige un ejercicio para ver la técnica válida, cómo grabarlo y los umbrales de cada nivel.» — en: «Choose an exercise to see the valid technique, how to record it and the thresholds for each level.»
- `settings_guide_video` — es: «Vídeo tutorial» — en: «Tutorial video»
- `settings_guide_criteria_title` — es: «Criterios obligatorios» — en: «Mandatory criteria»
- `settings_guide_criteria_message` — es: «Son necesarios para validar tu repetición como 1RM oficial en HitBosss.» — en: «They're required to validate your rep as an official 1RM on HitBosss.»
- `settings_guide_technique` — es: «Técnica del ejercicio (1RM)» — en: «Exercise technique (1RM)»
- `settings_guide_recording` — es: «Cómo grabar el ejercicio» — en: «How to record the exercise»
- `settings_guide_thresholds` — es: «Umbrales» — en: «Thresholds»
- `settings_guide_male` — es: «Masculino» — en: «Male»
- `settings_guide_female` — es: «Femenino» — en: «Female»
- ⚠ `settings_guide_reference` — es: «Peso corporal de referencia: %1$s · Actualizado el 03/12/25» — en: «Reference body weight: %1$s · Updated 12/03/25» — ⚠ dudosa: «Updated 12/03/25», formato de fecha en inglés
- `settings_guide_level` — es: «Nivel» — en: «Level»
- `settings_guide_squat_description` — es: «La base de la fuerza del tren inferior. Trabaja sobre todo cuádriceps y glúteos, y también activa isquios y core. Mide tu potencia, tu movilidad y tu control.» — en: «The foundation of lower-body strength. It mainly works the quads and glutes, and also activates the hamstrings and core. It measures your power, mobility and control.»
- `settings_guide_squat_technique` (lista) — es: «Profundidad obligatoria: la cadera debe romper el paralelo. | Extensión completa al subir: rodillas y caderas bloqueadas en la posición final. | Pies totalmente apoyados durante todo el movimiento. | Barra sobre los trapecios o deltoides posteriores. Nunca en el cuello. | Rodillas ligeramente abiertas, siguiendo la línea de los pies. | Agarre firme y cerrado. Sin ayuda externa: una única repetición máxima (1RM).» — en: «Mandatory depth: the hips must break parallel. | Full extension on the way up: knees and hips locked in the final position. | Feet fully planted throughout the movement. | Bar on the traps or rear delts. Never on the neck. | Knees slightly open, following the line of the feet. | Firm, closed grip. No external help: a single maximum repetition (1RM).»
- `settings_guide_squat_recording` (lista) — es: «Muestra los discos uno a uno (mismo lado, separados y con sonido). | Enseña el peso grabado en el extremo de la barra. | Graba desde un ángulo diagonal donde se vea la profundidad, la colocación de la barra y el rango completo.» — en: «Show the plates one by one (same side, separated and with sound). | Show the weight engraved on the end of the bar. | Record from a diagonal angle that shows the depth, the bar placement and the full range.»
- ⚠ `settings_guide_bench_description` — es: «Ejercicio base de fuerza horizontal. Trabaja pecho, tríceps y deltoides anteriores. Perfecto para medir potencia y progresión.» — en: «A core horizontal strength exercise. It works the chest, triceps and front delts. Perfect for measuring power and progression.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_bench_technique` (lista) — es: «Pies totalmente apoyados en el suelo. | Glúteos siempre en contacto con el banco. | La barra debe bajar hasta tocar el pecho. | Pausa de al menos 1 segundo en el pecho. | Subida con extensión completa de brazos. | Agarre con índices a máximo 81 cm de distancia. | Debe ser una sola repetición máxima (1RM), sin ayuda.» — en: «Feet fully planted on the floor. | Glutes always in contact with the bench. | The bar must come down until it touches the chest. | Pause of at least 1 second on the chest. | Press up with full arm extension. | Grip with index fingers no more than 81 cm apart. | It must be a single maximum repetition (1RM), without assistance.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_bench_recording` (lista) — es: «Muestra los discos uno a uno (mismo extremo, separados y con sonido). | Enseña el peso grabado en el extremo de la barra. | Graba el levantamiento completo desde un ángulo de perfil o diagonal.» — en: «Show the plates one by one (same end, separated and with sound). | Show the weight engraved on the end of the bar. | Record the full lift from a side or diagonal angle.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_deadlift_description` — es: «Ejercicio esencial para el desarrollo de fuerza total. Activa principalmente glúteos, isquios y zona lumbar, además de implicar core, dorsales y antebrazos. Es uno de los mejores indicadores de fuerza funcional y potencia general.» — en: «An essential exercise for developing total strength. It mainly activates the glutes, hamstrings and lower back, and also involves the core, lats and forearms. It is one of the best indicators of functional strength and overall power.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_deadlift_technique` (lista) — es: «Pies completamente apoyados en el suelo. | Espalda recta durante todo el movimiento. | La barra debe partir desde el suelo. | Extensión completa de caderas y rodillas al finalizar. | Permitido soltar la barra al terminar. | Sin asistencia externa. | Solo una repetición válida (1RM).» — en: «Feet fully planted on the floor. | Back straight throughout the movement. | The bar must start from the floor. | Full extension of hips and knees at the end. | You may drop the bar when you finish. | No external assistance. | Only one valid repetition (1RM).» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_deadlift_recording` (lista) — es: «Muestra los discos uno a uno desde el mismo extremo, ligeramente separados y con sonido. | Enseña el peso grabado en el extremo de la barra. | Graba desde perfil o diagonal, donde se vea la posición de los pies, la postura de la espalda y el rango completo de movimiento.» — en: «Show the plates one by one from the same end, slightly separated and with sound. | Show the weight engraved on the end of the bar. | Record from the side or diagonal, showing the position of the feet, the posture of the back and the full range of motion.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_sumo_description` — es: «Variante del peso muerto con posición amplia de pies. Ideal para personas altas o con limitaciones de movilidad. Activa glúteos, cuádriceps, aductores, isquios, trapecios y zona lumbar, con un patrón más vertical y menor estrés lumbar.» — en: «A deadlift variation with a wide foot stance. Ideal for tall people or those with mobility limitations. It activates the glutes, quads, adductors, hamstrings, traps and lower back, with a more vertical pattern and less lumbar stress.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_sumo_technique` (lista) — es: «Pies abiertos (posición sumo), bien apoyados. | Rodillas apuntando hacia fuera. | Espalda recta en todo momento. | La barra debe partir desde el suelo. | Extensión completa de caderas y rodillas al finalizar. | Permitido soltar la barra al finalizar. | Una única repetición máxima (1RM), sin ayuda.» — en: «Wide feet (sumo stance), well planted. | Knees pointing outward. | Back straight at all times. | The bar must start from the floor. | Full extension of hips and knees at the end. | You may drop the bar when you finish. | A single maximum repetition (1RM), without assistance.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_sumo_recording` (lista) — es: «Muestra los discos uno a uno desde el mismo lado, separados y con sonido. | Enseña el peso grabado en el extremo de la barra. | Graba desde un ángulo lateral o diagonal, donde se vea la apertura de piernas, la alineación de rodillas y espalda y el final del levantamiento.» — en: «Show the plates one by one from the same side, separated and with sound. | Show the weight engraved on the end of the bar. | Record from a side or diagonal angle, showing the width of the stance, the alignment of the knees and back and the completion of the lift.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- `settings_guide_snatch_description` — es: «Levantamiento olímpico en el que la barra se eleva del suelo hasta el bloqueo de brazos por encima de la cabeza en un solo movimiento. Evalúa potencia explosiva, movilidad y coordinación.» — en: «Olympic lift in which the bar is raised from the floor to a locked-out overhead position in a single movement. It assesses explosive power, mobility and coordination.»
- `settings_guide_snatch_technique` (lista) — es: «Posición inicial: la barra parte del suelo, pies a la anchura de las caderas y agarre amplio. | Levantamiento continuo, con la barra siempre cerca del cuerpo. | Triple extensión de caderas, rodillas y tobillos para impulsar la barra. | Recepción por encima de la cabeza con los brazos completamente extendidos. | Controla la barra y mantén el equilibrio en posición overhead. | Finaliza de pie con caderas y rodillas bloqueadas.» — en: «Starting position: the bar starts on the floor, feet at hip width and a wide grip. | Continuous lift, with the bar always close to the body. | Triple extension of hips, knees and ankles to drive the bar. | Overhead reception with the arms fully extended. | Control the bar and keep your balance in the overhead position. | Finish standing with hips and knees locked.»
- ⚠ `settings_guide_clean_description` — es: «El Clean es el levantamiento en el que la barra se eleva del suelo hasta los hombros en un solo movimiento continuo, recibiéndola generalmente en sentadilla frontal profunda. Evalúa potencia explosiva, coordinación, movilidad de caderas y tobillos, y la capacidad de transferir fuerza desde el tren inferior al superior. Se diferencia del Clean & Jerk en que solo se realiza la primera fase, del suelo hasta los hombros.» — en: «The Clean is the lift in which the bar is raised from the floor to the shoulders in a single continuous movement, usually received in a deep front squat. It assesses explosive power, coordination, hip and ankle mobility, and the ability to transfer force from the lower body to the upper body. It differs from the Clean & Jerk in that only the first phase is performed, from the floor to the shoulders.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_clean_technique` (lista) — es: «La barra parte desde el suelo, pies a la anchura de las caderas, agarre medio. | Levantamiento fluido y continuo hasta los hombros. | Extensión completa de cadera, rodillas y tobillos para generar impulso. | Recepción en sentadilla frontal profunda, codos altos y torso erguido. | Control total de la barra antes de completar la repetición. | Ponte de pie completamente, con caderas y rodillas bloqueadas.» — en: «The bar starts from the floor, feet at hip width, medium grip. | Fluid, continuous lift up to the shoulders. | Full extension of hips, knees and ankles to generate drive. | Reception in a deep front squat, high elbows and upright torso. | Full control of the bar before completing the rep. | Stand up fully, with hips and knees locked.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_clean_recording` (lista) — es: «Muestra los discos uno a uno, separados y con sonido. | Enseña claramente el peso de la barra. | Graba desde un ángulo diagonal donde se vea la barra del suelo a los hombros, la recepción estable en sentadilla frontal y la posición final erguida, con caderas y rodillas bloqueadas.» — en: «Show the plates one by one, separated and with sound. | Clearly show the weight on the bar. | Record from a diagonal angle that shows the bar from the floor to the shoulders, a stable reception in the front squat and the final upright position, with hips and knees locked.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_clean_jerk_description` — es: «Levantamiento olímpico en el que la barra se eleva del suelo hasta los hombros (Clean) y después desde los hombros hasta el bloqueo de brazos por encima de la cabeza (Jerk), en dos fases consecutivas y controladas. Evalúa fuerza total, potencia explosiva, coordinación y estabilidad overhead. Es el levantamiento que permite mover más carga absoluta dentro de CrossHIT.» — en: «Olympic lift in which the bar is raised from the floor to the shoulders (Clean) and then from the shoulders to a locked-out overhead position (Jerk), in two consecutive, controlled phases. It assesses total strength, explosive power, coordination and overhead stability. It is the lift that moves the most absolute load in CrossHIT.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_clean_jerk_technique` (lista) — es: «Posición inicial: la barra parte desde el suelo, con los pies a la anchura de las caderas, agarre medio, espalda neutra y hombros ligeramente por delante de la barra. | Clean: eleva la barra en un movimiento continuo, cerca del cuerpo, y recíbela sobre los hombros en front rack estable, con los codos altos y el pecho erguido (power clean o sentadilla frontal). | Control obligatorio: antes del jerk, ponte completamente de pie y estabiliza la barra sobre los hombros. No se permite empezarlo desde una posición inestable o en movimiento. | Jerk: desde la posición de pie, flexión corta y vertical de rodillas y empuje explosivo con las piernas hasta llevar la barra por encima de la cabeza. El impulso viene del tren inferior, no de los brazos. | Bloqueo overhead: brazos completamente extendidos, muñecas estables y la barra alineada sobre el centro del cuerpo. | Estabilidad final: control claro de la barra overhead, sin pasos excesivos, desequilibrios ni movimientos continuos. | Finaliza erguido, con caderas y rodillas bloqueadas y la barra firme por encima de la cabeza.» — en: «Starting position: the bar starts from the floor, with feet at hip width, a medium grip, a neutral back and the shoulders slightly in front of the bar. | Clean: raise the bar in a continuous movement, close to the body, and receive it on the shoulders in a stable front rack, with high elbows and an upright chest (power clean or front squat). | Mandatory control: before the jerk, stand up fully and stabilize the bar on the shoulders. Starting it from an unstable or moving position is not allowed. | Jerk: from standing, a short, vertical knee bend and an explosive leg drive to take the bar overhead. The drive comes from the lower body, not the arms. | Overhead lockout: arms fully extended, stable wrists and the bar aligned over the center of the body. | Final stability: clear control of the bar overhead, without excessive steps, imbalances or continuous movements. | Finish upright, with hips and knees locked and the bar firm overhead.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- ⚠ `settings_guide_clean_jerk_recording` (lista) — es: «Muestra los discos uno a uno, en el mismo lado, separados y con sonido. | Enseña claramente el peso grabado en el extremo de la barra. | Graba desde un ángulo diagonal donde se vea el Clean del suelo a los hombros, la posición frontal estable antes del Jerk, el bloqueo overhead y la posición final erguida.» — en: «Show the plates one by one, on the same side, separated and with sound. | Clearly show the weight engraved on the end of the bar. | Record from a diagonal angle that shows the Clean from the floor to the shoulders, the stable front position before the Jerk, the overhead lockout and the final upright position.» — ⚠ adaptado de la 3.x (el Figma solo trae Sentadilla y Snatch)
- `settings_calculator_result` — es: «Tus HitPoints» — en: «Your HitPoints»
- `settings_calculator_gender` — es: «Género» — en: «Gender»
- `settings_calculator_body_weight` — es: «Peso corporal» — en: «Body weight»
- `settings_calculator_lifted_weight` — es: «Peso levantado» — en: «Lifted weight»
- `settings_calculator_use_profile` — es: «Usar mi peso del perfil» — en: «Use my profile weight»
- `settings_calculator_note` — es: «Puntuación justa: tiene en cuenta tu peso corporal y el peso que levantas.» — en: «Fair score: it takes into account your body weight and the weight you lift.» — *F15.11: sin la frase «No hace falta elegir ejercicio.» del Figma, como iOS*
- ⚠ `settings_calculator_result_description` — es: «Tus HitPoints %1$s» — en: «Your HitPoints %1$s» — ⚠ TalkBack, no dibujado
- ⚠ `settings_calculator_result_level_description` — es: «Tus HitPoints %1$s, %2$s» — en: «Your HitPoints %1$s, %2$s» — ⚠ TalkBack, no dibujado (%2$s = nivel)
- `settings_calculator_range_error` — es: «Introduce un peso entre %1$s y %2$s %3$s.» — en: «Enter a weight between %1$s and %2$s %3$s.»
- `settings_edit_social_count` — es: «%1$d de %2$d» — en: «%1$d of %2$d»
- `settings_edit_social_help_empty` — es: «Añade hasta %1$d redes para mostrarlas en tu perfil.» — en: «Add up to %1$d networks to show them on your profile.»
- `settings_edit_social_limit_title` — es: «Has llegado al máximo de %1$d redes» — en: «You've reached the maximum of %1$d networks»
- `settings_edit_social_limit_message` — es: «Quita una para poder añadir otra.» — en: «Remove one to add another.»
- `settings_edit_camera_message` — es: «Para hacerte la foto, HitBosss necesita acceso a la cámara. Puedes cambiarlo en Ajustes.» — en: «To take your photo, HitBosss needs access to the camera. You can change this in Settings.»

## Legal (6 claves, 0 ⚠)

- `auth_access_legal` — es: «Al continuar aceptas las <a href="terms">condiciones de uso</a> y la <a href="privacy">política de privacidad</a>.» — en: «By continuing you agree to the <a href="terms">terms of use</a> and the <a href="privacy">privacy policy</a>.»
- `auth_accept_privacy` — es: «Acepto la <a href="privacy">Política de privacidad</a>» — en: «I accept the <a href="privacy">Privacy Policy</a>»
- `auth_accept_terms` — es: «Acepto los <a href="terms">Términos y condiciones de uso</a>» — en: «I accept the <a href="terms">Terms and Conditions of Use</a>»
- `auth_terms_sheet_message` — es: «Para continuar, acepta nuestra Política de privacidad y nuestros Términos y condiciones de uso.» — en: «To continue, accept our Privacy Policy and our Terms and Conditions of Use.»
- `settings_privacy_intro` — es: «Consulta cómo tratamos tus datos y las condiciones de uso de HitBosss.» — en: «See how we handle your data and the HitBosss terms of use.»
- `settings_terms_of_use` — es: «Términos y condiciones de uso» — en: «Terms and conditions of use»

## Tutoriales (21 claves, 1 ⚠)

- `tutorial_welcome_line1` — es: «Demuestra» — en: «Show»
- `tutorial_welcome_line2` — es: «Tu %1$s» — en: «your %1$s»
- `tutorial_welcome_highlight` — es: «fuerza.» — en: «strength.»
- `tutorial_welcome_message` — es: «Sube tu Hit y compite.» — en: «Upload your Hit and compete.»
- `tutorial_welcome_start` — es: «Empezar» — en: «Get started»
- `tutorial_ranking_exercises_title` — es: «Elige tu ejercicio» — en: «Choose your exercise»
- ⚠ `tutorial_ranking_exercises_text` (plural) — es: «[one] %1$d ranking donde medir tu fuerza en POWERHIT y CROSSHIT. Explóralo. · [other] %1$d rankings donde medir tu fuerza en POWERHIT y CROSSHIT. Explóralos.» — en: «[one] %1$d ranking to measure your strength in POWERHIT and CROSSHIT. Explore it. · [other] %1$d rankings to measure your strength in POWERHIT and CROSSHIT. Explore them.» — ⚠ ya es plural: `[one]` es copy propio (el Figma solo trae el plural)
- `tutorial_ranking_upload_title` — es: «Sube tu primer Hit» — en: «Upload your first Hit»
- `tutorial_ranking_upload_text` — es: «Un Hit es un levantamiento en vídeo que entra en el ranking. Súbelo.» — en: «A Hit is a lift on video that enters the ranking. Upload it.»
- `tutorial_ranking_list_title` — es: «Escala puestos del ranking» — en: «Climb the ranking»
- `tutorial_ranking_list_text` — es: «Así se ve cuando compites: tu posición, lo que has levantado y tus HitPoints. Pulsa una fila para ver el vídeo.» — en: «This is how it looks when you compete: your position, what you lifted and your HitPoints. Tap a row to watch the video.»
- `tutorial_ranking_filters_title` — es: «Personaliza el ranking» — en: «Customize the ranking»
- `tutorial_ranking_filters_text` — es: «Elige criterios como género, edad o nivel y configura el ranking a tu gusto.» — en: «Pick criteria like gender, age or level and set up the ranking your way.»
- `tutorial_profile_total_text` — es: «La suma del peso de todos tus Hits que compiten en el ranking.» — en: «The sum of the weight of all your Hits that compete in the ranking.»
- `tutorial_profile_star_text` — es: «El ejercicio en el que más peso has levantado.» — en: «The exercise in which you have lifted the most weight.»
- `tutorial_profile_share_title` — es: «Comparte tu perfil» — en: «Share your profile»
- `tutorial_profile_share_text` — es: «Pulsa Compartir y verás tu cromo. Guárdalo o publícalo en tus redes para que más gente vea tu perfil.» — en: «Tap Share to see your card. Save it or post it on your social networks so more people see your profile.»
- `tutorial_hit_weight_title` — es: «Comprueba el peso» — en: «Check the weight»
- `tutorial_hit_weight_text` — es: «Toca Peso para ver la comprobación: cuánto pesan los discos y la barra.» — en: «Tap Weight to see the check: how much the plates and the bar weigh.»
- `tutorial_hit_share_title` — es: «Comparte tu Hit» — en: «Share your Hit»
- `tutorial_hit_share_text` — es: «Toca Compartir para enviar tu Hit a tus redes sociales y que lo vean más personas.» — en: «Tap Share to send your Hit to your social networks so more people see it.»

## DS (55 claves, 17 ⚠)

- `ds_language_tag` — es: «es» — en: «en»
- `ds_loading` — es: «Cargando» — en: «Loading»
- `ds_fab_upload_hit` — es: «Subir Hit» — en: «Upload Hit»
- `ds_record_start` — es: «Empezar grabación» — en: «Start recording»
- `ds_record_to_lift` — es: «Pasar al levantamiento» — en: «Start the lift»
- `ds_record_stop` — es: «Terminar grabación» — en: «Stop recording»
- `ds_social_continue_google` — es: «Continuar con Google» — en: «Continue with Google»
- `ds_badge_overflow` — es: «%1$d+» — en: «%1$d+»
- `ds_search_clear` — es: «Borrar» — en: «Clear»
- ⚠ `ds_password_show` — es: «Mostrar contraseña» — en: «Show password» — ⚠ TalkBack del ojo, sin dibujo (ds-forms P16)
- ⚠ `ds_password_hide` — es: «Ocultar contraseña» — en: «Hide password» — ⚠ TalkBack del ojo, sin dibujo (ds-forms P16)
- ⚠ `ds_exercise_selector_action` — es: «elegir el ejercicio» — en: «choose the exercise» — ⚠ TalkBack, sin Figma
- `ds_avatar_view_photo` — es: «Ver foto de %1$s» — en: «View photo of %1$s»
- `ds_stats_total_weight` — es: «Peso total acumulado» — en: «Total weight lifted»
- `ds_stats_total_hitpoints` — es: «HitPoints totales acumulados» — en: «Total HitPoints»
- `ds_stats_exercises` (plural) — es: «[one] En %1$d ejercicio · [many] En %1$d ejercicios · [other] En %1$d ejercicios» — en: «[one] Across %1$d exercise · [other] Across %1$d exercises»
- `ds_stats_star_exercise` — es: «Ejercicio estrella» — en: «Top exercise»
- `ds_percent` — es: «%1$d\u00A0%%» — en: «%1$d%%»
- ⚠ `ds_unit_kg_spoken` — es: «kilos» — en: «kilograms» — ⚠ TalkBack, sin Figma
- ⚠ `ds_unit_lbs_spoken` — es: «libras» — en: «pounds» — ⚠ TalkBack, sin Figma
- ⚠ `ds_unit_hp_spoken` — es: «HitPoints» — en: «HitPoints» — ⚠ TalkBack, sin Figma
- `ds_hero_see_all` — es: «Ver todos» — en: «See all»
- `ds_page_position` — es: «%1$d de %2$d» — en: «%1$d of %2$d»
- `ds_photo_viewer_view_profile` — es: «Ver perfil» — en: «View profile»
- `ds_photo_viewer_photo_of` — es: «Foto de %1$s» — en: «Photo of %1$s»
- `ds_tab_ranking` — es: «Ranking» — en: «Ranking»
- `ds_tab_progress` — es: «Progreso» — en: «Progress»
- `ds_tab_profile` — es: «Perfil» — en: «Profile»
- `ds_header_back` — es: «Volver» — en: «Back»
- ⚠ `ds_sheet_handle` — es: «Asa» — en: «Drag handle» — ⚠ TalkBack, sin Figma
- ⚠ `ds_header_title_action` — es: «ver todos los ejercicios» — en: «see all exercises» — ⚠ TalkBack, sin Figma
- `ds_empty_offline_title` — es: «Sin conexión» — en: «No connection»
- `ds_empty_offline_message` — es: «Revisa tu conexión a internet. Te mostraremos los datos en cuanto vuelvas.» — en: «Check your internet connection. We'll show your data as soon as you're back online.»
- `ds_empty_error_title` — es: «Algo ha fallado» — en: «Something went wrong»
- `ds_empty_retry` — es: «Reintentar» — en: «Try again»
- `ds_level_elite` — es: «Élite» — en: «Elite»
- `ds_level_advanced` — es: «Avanzado» — en: «Advanced»
- `ds_level_intermediate` — es: «Intermedio» — en: «Intermediate»
- ⚠ `ds_level_noob` — es: «Novato» — en: «Noob» — ⚠ dudosa: «Noob» / abreviatura «NOV» en inglés; confirmar con el Figma en inglés
- `ds_level_beginner` — es: «Principiante» — en: «Beginner»
- `ds_level_elite_short` — es: «ELT» — en: «ELT»
- ⚠ `ds_level_advanced_short` — es: «AVZ» — en: «ADV» — ⚠ abreviatura inglesa propia (ADV/BEG; el Figma en español: AVZ/PRI)
- `ds_level_intermediate_short` — es: «INT» — en: «INT»
- ⚠ `ds_level_noob_short` — es: «NOV» — en: «NOV» — ⚠ dudosa: «Noob» / abreviatura «NOV» en inglés; confirmar con el Figma en inglés
- ⚠ `ds_level_beginner_short` — es: «PRI» — en: «BEG» — ⚠ abreviatura inglesa propia (ADV/BEG; el Figma en español: AVZ/PRI)
- `ds_your_position_title` — es: «Tu posición · #%1$d» — en: «Your position · #%1$d»
- `ds_your_position_see` — es: «Ver» — en: «View»
- ⚠ `ds_ranking_position_spoken` — es: «Puesto %1$d» — en: «Rank %1$d» — ⚠ TalkBack, sin Figma
- ⚠ `ds_ranking_mine_spoken` — es: «tú» — en: «you» — ⚠ TalkBack, sin Figma
- ⚠ `ds_your_position_spoken` — es: «Tu posición: puesto %1$d» — en: «Your position: rank %1$d» — ⚠ TalkBack, sin Figma
- ⚠ `ds_your_position_see_spoken` — es: «Ver tu puesto en la lista» — en: «Show your rank in the list» — ⚠ TalkBack, sin Figma
- `ds_coachmark_skip` — es: «Saltar» — en: «Skip»
- `ds_coachmark_next` — es: «Siguiente» — en: «Next»
- `ds_coachmark_done` — es: «Entendido» — en: «Got it»
- ⚠ `ds_coachmark_step` — es: «Paso %1$d de %2$d» — en: «Step %1$d of %2$d» — ⚠ TalkBack, sin Figma

## Errores (48 claves, 48 ⚠)

- ⚠ `err_offline_toast` — es: «Sin conexión. Revisa tu red e inténtalo de nuevo» — en: «No connection. Check your network and try again» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_delete_account` — es: «No se ha podido eliminar la cuenta. Inténtalo más tarde» — en: «Couldn't delete the account. Try again later» — *cambiada; antes es: «No se pudo eliminar la cuenta» / en: «Couldn't delete the account»* — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_measurement_system` — es: «No se ha podido cambiar el sistema de medida. Inténtalo más tarde» — en: «Couldn't change the measurement system. Try again later» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_save_profile` — es: «No se han podido guardar los cambios» — en: «Couldn't save the changes» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_weight_invalid` — es: «El peso debe ser un número positivo» — en: «Weight must be a positive number» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_height_invalid` — es: «La altura debe ser un número positivo» — en: «Height must be a positive number» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_comment_invalid` — es: «El comentario no puede superar los 1000 caracteres» — en: «The comment can't exceed 1000 characters» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_invalid_data` — es: «Hay datos que no son válidos. Revísalos e inténtalo de nuevo.» — en: «Some data is invalid. Please review it and try again.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_forbidden` — es: «No tienes permiso para realizar esta acción» — en: «You don't have permission to perform this action» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_not_member` — es: «No eres miembro de esta comunidad» — en: «You're not a member of this community» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_not_found` — es: «No se ha encontrado el recurso» — en: «The resource was not found» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_event_not_active` — es: «Este evento no está activo ahora mismo» — en: «This event isn't currently active» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_event_finalized` — es: «No se puede modificar un evento finalizado» — en: «You can't modify a finalized event» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_self_report` — es: «No puedes denunciarte a ti mismo» — en: «You can't report yourself» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_photo_limit` — es: «Has alcanzado el máximo de fotos» — en: «You've reached the maximum number of photos» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_socials_limit` — es: «Puedes añadir 4 redes sociales como máximo» — en: «You can add up to 4 social networks» — ⚠ error del API (`USER_SOCIALS_LIMIT`, F13.1): copy propio
- ⚠ `err_socials_invalid` — es: «Revisa tus redes sociales: alguna no es válida o está repetida» — en: «Check your social networks: one is invalid or repeated» — ⚠ error del API (`USER_SOCIALS_INVALID`, F13.1): copy propio
- ⚠ `err_title_socials_limit` — es: «Límite de redes sociales» — en: «Social network limit reached» — ⚠ error del API (`USER_SOCIALS_LIMIT`, F13.1): copy propio
- ⚠ `err_payload_too_large` — es: «El archivo es demasiado grande» — en: «The file is too large» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_session_expired` — es: «Tu sesión ha expirado. Vuelve a iniciar sesión.» — en: «Your session has expired. Please sign in again.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_conflict` — es: «Ya está en uso» — en: «Already in use» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_invalid_data` — es: «Datos no válidos» — en: «Invalid data» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_forbidden` — es: «Sin permiso» — en: «No permission» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_not_member` — es: «No eres miembro» — en: «Not a member» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_not_found` — es: «No encontrado» — en: «Not found» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_event` — es: «Evento no disponible» — en: «Event unavailable» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_report` — es: «Denuncia no válida» — en: «Invalid report» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_photo_limit` — es: «Límite de fotos» — en: «Photo limit reached» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_payload` — es: «Archivo demasiado grande» — en: «File too large» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_session` — es: «Sesión caducada» — en: «Session expired» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_offline` — es: «Sin conexión» — en: «No connection» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_rate_limited` — es: «Demasiados intentos» — en: «Too many attempts» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_last_admin` — es: «Eres el último admin» — en: «You're the last admin» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_cant_remove` — es: «No se puede quitar» — en: «Can't remove it» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_upload_not_image` — es: «Solo puedes subir imágenes.» — en: «You can only upload images.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_last_admin` — es: «Nombra a otro administrador antes de salir, o elimina la comunidad si ya no la necesitas.» — en: «Make someone else an admin before leaving, or delete the community if you no longer need it.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_event_time_range` — es: «La fecha de fin tiene que ser posterior a la de inicio.» — en: «The end date must be after the start date.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_exercise_has_hits` — es: «Este ejercicio ya tiene Hits registrados y no se puede quitar.» — en: «This exercise already has Hits and can't be removed.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_official_sport_has_data` — es: «Este deporte oficial ya tiene datos y no se puede quitar.» — en: «This official sport already has data and can't be removed.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_official_sport_missing_exercises` — es: «Un deporte oficial necesita al menos un ejercicio.» — en: «An official sport needs at least one exercise.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_load_invalid` — es: «Revisa el peso» — en: «Check the weight» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_load_invalid` — es: «El peso de la barra o de los discos no es válido para este ejercicio.» — en: «The bar or plate weight isn't valid for this exercise.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_near_no_location` — es: «Guarda tu ubicación» — en: «Save your location» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_near_no_location` — es: «Para ver quién levanta cerca de ti, guarda tu ubicación.» — en: «To see who lifts near you, save your location.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_bodyweight_required` — es: «Añade tu peso» — en: «Add your weight» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_bodyweight_required` — es: «Necesitamos tu peso corporal para calcular los HitPoints de tu Hit.» — en: «We need your body weight to work out your Hit's HitPoints.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_title_username_invalid` — es: «Nombre no válido» — en: «Invalid username» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)
- ⚠ `err_username_invalid` — es: «Usa de 3 a 16 letras o números. Puedes poner . o _ en medio, sin repetirlos.» — en: «Use 3 to 16 letters or numbers. You can put . or _ in the middle, not twice in a row.» — ⚠ error del API: el Figma no trae errores (copy del contrato v2 o propio)


## Apéndice A — Sin traducir (`translatable="false"`, 62)

Formatos, unidades, símbolos y marcas: iguales en los dos idiomas; no se revisan salvo que alguno deba traducirse.
`auth_profile_card_empty`, `auth_profile_card_no_name_initials`, `auth_profile_username_counter`, `auth_profile_unit_ft`, `auth_profile_unit_cm`, `auth_profile_unit_lb`, `auth_profile_unit_kg`, `auth_profile_card_meters`, `ds_discipline_powerhit`, `ds_discipline_crosshit`, `ds_separator_dot`, `ds_ranking_values`, `hit_detail_position`, `hit_detail_hitpoints`, `hit_check_weight_range`, `metrics_no_value`, `metrics_unit_percent`, `metrics_goal_target`, `metrics_goal_percent`, `metrics_goal_value`, `metrics_goal_dates`, `metrics_evolution_month_label`, `metrics_evolution_half_year_label`, `metrics_evolution_half_year_label_cross`, `metrics_evolution_delta_down`, `metrics_evolution_delta_up`, `metrics_strength_signed`, `metrics_strength_rival_position`, `profile_separator`, `profile_height_meters`, `profile_no_value`, `profile_position`, `profile_unit_hp`, `profile_social_instagram`, `profile_social_tiktok`, `profile_social_facebook`, `profile_social_x`, `profile_social_youtube`, `profile_social_strava`, `profile_social_threads`, `profile_social_snapchat`, `profile_social_telegram`, `profile_progress_plus`, `profile_share_link_display`, `report_comment_counter`, `settings_invite_whatsapp`, `settings_invite_instagram`, `settings_invite_facebook`, `settings_invite_tiktok`, `settings_invite_x`, `settings_invite_mail_mark`, `settings_guide_unit_kg`, `settings_guide_unit_lb`, `settings_guide_hitpoints`, `upload_notif_hit_title`, `upload_chip_retrying_short`, `upload_plus`, `upload_record_elapsed`, `upload_review_time`, `upload_published_position_value`, `upload_published_hitpoints`, `upload_published_improvement`.

## Apéndice B — Sin cambios desde la 3.x (61)

Se movieron de fichero o se reutilizan sin cambiar el texto (la 3.x ya tenía su inglés). Solo una está señalada:

- ⚠ `auth_forgot_password` — es: «¿Has olvidado tu contraseña?» — en: «Have you forgotten your password?» — ⚠ dudosa
  (F3.2): propuesta «Forgot your password?»

Resto: `common_cancel`, `common_accept`, `common_continue`, `common_delete`, `common_something_wrong`, `common_male`, `common_female`, `common_or`, `legal_privacy_policy`, `legal_terms`, `err_invalid_email`, `err_email_in_use`, `err_network`, `err_too_many_requests`, `ranking_search`, `filter_sort_by`, `order_lift`, `loc_perm_title`, `loc_perm_msg`, `common_back`, `common_close`, `common_select`, `common_description`, `exercise_squat`, `exercise_bench`, `exercise_deadlift_sumo`, `exercise_snatch`, `exercise_clean`, `exercise_clean_jerk`, `common_save_changes`, `exercise_deadlift`, `exercise_sumo`, `category_official`, `common_all`, `common_unexpected_error`, `common_unexpected_error_msg`, `onboarding_username_taken`, `common_edit`, `err_no_session`, `err_verify_account`, `err_generic_action`, `metrics_photo_needs_update_title`, `metrics_photo_needs_update`, `metrics_photo_limit`, `auth_create_account`, `auth_email`, `auth_password`, `auth_passwords_no_match`, `auth_sign_in`, `auth_forgot_password`, `metrics_bmi`, `settings_title`, `settings_edit_profile`, `settings_language`, `settings_privacy`, `settings_feedback`, `settings_support`, `settings_logout`, `settings_delete_account`, `settings_deleting_account`, `settings_logout_title`.

## Apéndice C — Borradas

La 4.0 quitó 472 claves de la 3.x que ya no se usan (es y en; detalle por tarea en STATUS «Registro» y
`git diff 42a0d64 -- app/src/main/res/values*/strings*.xml`). No se revisan.

Borradas después de F9.3 (ya no están en los XML; quitadas de esta lista en F15.fix-1): `profile_social_open` (F15.2),
`settings_invite_whatsapp_mark`, `settings_invite_instagram_mark`, `settings_invite_facebook_mark`,
`settings_invite_tiktok_mark`, `settings_invite_x_mark` (apéndice A), `settings_hidden_hits` (F15.4, sustituida por
`settings_archived_hits`), `error_conn_ranking`, `error_conn_refresh`, `level_elite`, `level_advanced`,
`level_intermediate`, `level_noob` y `level_beginner` (apéndice B).
