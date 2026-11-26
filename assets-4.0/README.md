# Assets de la 4.0 por traer del Figma

Deja aquí cada fichero con **el nombre de la columna «Fichero»**. Cuando estén, una tarea los pasa a `res/`, cambia
los placeholders y regraba las capturas. Las imágenes de esta carpeta no se suben a git (ver `.gitignore`): solo esta
lista.

**Tamaños**: la app pinta a xxhdpi (×3). Si una imagen va a sangre a 390 dp de ancho, necesita ≥ 1170 px. Si el Figma
la tiene más grande, mejor: la app la reduce.

**Formatos**:
- Fotos en JPG (calidad 85) o PNG.
- Iconos en SVG, de un solo color y sin fondo, para que la app los pinte de blanco o de negro.
- Lo que va sobre otra cosa en PNG con transparencia.

Marca con `[x]` lo que ya esté en la carpeta.

## 1. Fotos de cabecera del Ranking (Hero)

390 × 200 dp → **≥ 1170 × 600 px**. El sujeto va a la derecha, porque el texto va a la izquierda sobre un degradado.
Sin logos de marcas a la vista. Las 4 de hoy, sacadas del PDF, los llevan en los discos y las rodilleras.

| ✓ | Fichero | Ejercicio | Hoy |
|---|---|---|---|
| [ ] | `hero_powerhit.jpg` | PowerHIT · Sumatorio | Foto del PDF con marcas |
| [ ] | `hero_squat.jpg` | Sentadilla | Foto del PDF con marcas |
| [ ] | `hero_bench.jpg` | Press banca | Foto del PDF con marcas |
| [ ] | `hero_deadlift.jpg` | Peso muerto | Foto del PDF con marcas |
| [ ] | `hero_sumo_deadlift.jpg` | Peso muerto sumo | Sin foto |
| [ ] | `hero_crosshit.jpg` | CrossHIT · Sumatorio | Sin foto |
| [ ] | `hero_snatch.jpg` | Snatch | Sin foto |
| [ ] | `hero_clean.jpg` | Clean | Sin foto |
| [ ] | `hero_clean_and_jerk.jpg` | Clean & Jerk | Sin foto |

> iOS ya tiene las 9 en la rama `feature/4.0.0` (`Images.xcassets/hero*.imageset`). Clean, Clean & Jerk, CrossHIT y
> las 3 de PowerHIT están a 1170 × 600. **Peso muerto, Snatch y Sumo solo están a 390 × 200**: esas 3 hay que sacarlas
> más grandes.

## 2. Fotos a pantalla completa y fondos

| ✓ | Fichero | Qué es | Dónde sale | Mínimo | Hoy |
|---|---|---|---|---|---|
| [ ] | `splash_podium.jpg` | Foto del podio | Splash al abrir la app y cierre del vídeo de Compartir Hit | 1170 × 2532 | Fondo negro liso (splash) y podio dibujado (vídeo) |
| [ ] | `access_photo.jpg` | Dos atletas ante la «S» roja con brillo, **aplanada** (foto + máscara + brillo + «S» en una sola imagen) | Pantalla de acceso (LOG-01.2), entre el logo y los botones | 1170 × 2532 | Fondo negro liso |
| [ ] | `texture_profile_header.jpg` | Textura oscura con tajo rojo | Cabecera del Perfil (390 × 288 dp) | 1170 × 1000 | Fondo oscuro liso |
| [ ] | `texture_competitor_card.jpg` | La misma textura, para la tarjeta | «Ficha de competición» al crear la cuenta (358 × 226 dp, radio 16) | 1432 × 904 | Fondo oscuro liso con borde |
| [ ] | `welcome_modal.jpg` | Filas de ranking sobre un brazo con polvo rojo, sin personas reales de prueba | Modal de bienvenida de la ficha (LOG-06.1, 326 × 188 dp) | 1304 × 752 | Bloque oscuro liso |
| [ ] | `tutorial_welcome.jpg` | Ilustración del monumento con la «S» | Tutorial de bienvenida (TUT-01.1, 358 dp de ancho) | 1074 de ancho | Recorte del PDF a 941 px (borroso) |
| [ ] | `upload_published.jpg` | Foto de cabecera, cuadrada | «Hit publicado» | 1024 × 1024 | Recorte del PDF a 1344 × 848 |
| [ ] | `gender_female_color.jpg` | Foto «Mujer» **en color**, en 2:3 como la del hombre | Ficha, paso de género (tarjeta elegida) | 1024 × 1536 | Solo existe en blanco y negro |
| [ ] | `gender_male.jpg` | Foto «Hombre» en color, 2:3 (si hay una mejor) | Ficha, paso de género | 1024 × 1536 | La del PDF (vale) |

## 3. Subir Hit (recortes con transparencia)

| ✓ | Fichero | Qué es | Dónde sale | Hoy |
|---|---|---|---|---|
| [ ] | `upload_plates.png` | Discos sin fondo (PNG transparente) | Subir Hit, «Desglose del peso» | Recortado a mano del PDF |
| [ ] | `upload_bar.png` | Barra sin fondo (PNG transparente) | Subir Hit, «Desglose del peso» | Recortada a mano del PDF |
| [ ] | `record_step_plates.jpg` | Miniatura del paso 1 (discos y barra de cerca) | Guía «Graba tu Hit» | Recorte del PDF |
| [ ] | `record_step_lift.jpg` | Miniatura del paso 2 (levantamiento de lejos) | Guía «Graba tu Hit» | Recorte del PDF |

Las demás fotos de Subir Hit y la de la calculadora salen bien del PDF. Solo hacen falta si cambian en el Figma.

## 4. Iconos de redes y apps (SVG de un color, 24 × 24)

| ✓ | Fichero | Dónde sale | Hoy |
|---|---|---|---|
| [ ] | `social_instagram.svg` | Perfil (botón blanco), Editar perfil, Compartir app | Icono de cámara genérico |
| [ ] | `social_tiktok.svg` | Ídem | Nota musical genérica |
| [ ] | `social_facebook.svg` | Ídem | Icono de enlace |
| [ ] | `social_x.svg` | Ídem | Icono de enlace |
| [ ] | `social_youtube.svg` | Perfil, Editar perfil | Icono de enlace |
| [ ] | `social_strava.svg` | Perfil, Editar perfil | Icono de enlace |
| [ ] | `social_threads.svg` | Perfil, Editar perfil | Icono de enlace |
| [ ] | `social_snapchat.svg` | Perfil, Editar perfil | Icono de enlace |
| [ ] | `social_telegram.svg` | Perfil, Editar perfil | Icono de enlace |
| [ ] | `share_whatsapp.svg` | Compartir app | Círculo con «WA» |
| [ ] | `share_mail.svg` | Compartir app (correo) | Círculo con «@» |

> iOS ya tiene los 9 de redes en `feature/4.0.0` (`Images.xcassets/social*.imageset`): son SVG de un color, como hacen
> falta aquí. WhatsApp y correo no los tiene.

## 5. Marca, tiendas y sonido

| ✓ | Fichero | Qué es | Dónde sale | Hoy |
|---|---|---|---|---|
| [ ] | `badge_app_store.png` | Insignia **oficial** «Download on the App Store» (la de Apple, sin retocar) | Cierre del vídeo de Compartir Hit | Una del PDF |
| [ ] | `badge_google_play.png` | Insignia **oficial** «Get it on Google Play» | Cierre del vídeo de Compartir Hit | Una del PDF |
| [ ] | `app_icon_512.png` | Icono de la app para la ficha de Play Store, 512 × 512 sin transparencia | Play Console | Sin definir (B43: fondo #E00038, isotipo blanco) |
| [ ] | `share_music.mp3` (o `.m4a`) | Música del vídeo de Compartir Hit, **con licencia** para usarla | Vídeo de Compartir Hit | Sin música |

## 6. Banderas que faltan (opcional)

El selector de país tiene unos 50 países sin bandera, que salen solo con el código: XK, KN, PR, GI, MO, FO, GL, KY…
Si el Figma las tiene, déjalas como `flag_<código ISO en minúsculas>.svg` (por ejemplo `flag_xk.svg`). Si no, se
quedan con el código.

## Para confirmar (no son ficheros)

- [ ] ¿Se pueden usar fotos con logos de marcas a la vista? Si no, hacen falta las 4 de PowerHIT del punto 1.
- [ ] La «G» de Google del botón social sale del PDF con sus colores oficiales: confirmar que vale.
