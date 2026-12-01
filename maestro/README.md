# Checklist 4.0 automatizado (Maestro)

Recorridos de [Maestro](https://maestro.dev) que hacen solos los puntos de `docs/checklist-pruebas-4.0.md`, para
comparar lo que sale aquí con lo que apunta una persona en el móvil. La app no lleva nada de Maestro: estos YAML la
manejan desde fuera, tocando la pantalla como lo haría alguien.

## Qué build y contra qué

La misma que reciben los testers: `staging` con `-PpreAsPro` (paquete `com.hitbosss`, firma de release, contra
**PRE**, sin ganchos de desarrollo). Por eso los recorridos buscan los elementos por el **texto en pantalla** o por
lo que lee TalkBack, no por `testTag`.

Contra PRE, por defecto solo se lanzan los recorridos de **lectura** (`auto`). El resto hay que pedirlo:

| Etiqueta | Qué hace | Cómo se pide |
|---|---|---|
| `write` | Escribe en PRE y **lo deja como estaba** (añade un peso y lo borra, crea un objetivo y lo borra, pone redes y las quita, pasa a Imperial y vuelve). Si un recorrido falla a medias, su limpieza (`onFlowComplete`) deshace lo que llegó a hacer. | `--include-tags auto,write` |
| `partial` | Necesita algo del entorno: la cámara (4.4, 4.5), la app recién instalada (1.6) o una cuenta con contraseña (1.2). No publica nada. | `--include-tags auto,partial` |
| `ubicacion` | 2.5 con el permiso dado: guarda la ubicación del móvil en tu perfil (como cada vez que usas Cerca) y **no se puede deshacer** desde la app. | `--include-tags ubicacion` |
| `publish` | **Publica Hits de prueba de verdad en PRE** (4.7–4.10, 4.12; permitido por José): el vídeo va al bucket de S3, que PRE comparte con PRO, y el Hit publicado no se puede borrar (sí archivar). Graban un Hit pequeño (discos 7,5) para no tocar tu sitio en el ranking. **Contra el API local no se publica nunca.** | Entran solos con `write` cuando la app instalada va contra PRE (ver «A qué API va la app»). Contra cualquier otro destino, no. |

### A qué API va la app

Antes de lanzar nada, el script baja el APK instalado (`adb pull`) y busca en su código la URL del API de su buildType
(`app/build.gradle.kts`): PRE (`staging`), API local (`debug`, `qaRelease`), PRO (`release`), Render (`internal`) o la
IP de casa (`lan`). Lo dice al empezar («Destino de la app instalada: …») y con eso decide:
- `write` y `ubicacion`: solo contra **PRE** o el **API local**.
- `publish`: solo contra **PRE** (José lo permite ahí; contra el API local está prohibido). Entra con `write`.
- Contra PRO, Render, `lan` o si no se puede leer el destino, se niega a escribir (los `auto` sí se lanzan).

Nada de fotos (subir, cambiar o quitar), borrar Hits publicados, cancelar Hits pendientes, borrar la cuenta, mandar
correos ni crear cuentas: eso no lo hace ningún recorrido.

## Preparar el móvil (una vez)

1. **Opciones de desarrollador**: Ajustes › Información del teléfono › toca 7 veces «Número de compilación».
2. **Depuración USB**: Ajustes › Sistema › Opciones de desarrollador › activa «Depuración USB».
3. Conecta el móvil al Mac con el cable y acepta «¿Permitir depuración USB?» (marca «Permitir siempre»).
4. En el Mac, `~/Library/Android/sdk/platform-tools/adb devices` tiene que enseñar el móvil como `device`.
5. Si el móvil tiene la app de Play (u otra `com.hitbosss` con otra firma), hay que desinstalarla antes: el script
   **no desinstala nada** y se para con un aviso. Se pierden los datos de esa app en el móvil (la cuenta no).
6. Abre la app instalada por el script una vez y entra con tu cuenta (Google). Si no, el recorrido lo intenta solo.

## Lanzarlo

```bash
.claude/tools/checklist-auto.sh                     # el único dispositivo conectado; compila e instala la build
.claude/tools/checklist-auto.sh --device <serial>   # si hay varios (serial: el de `adb devices`)
.claude/tools/checklist-auto.sh --no-install        # sin compilar ni instalar: lo que ya tenga el móvil
.claude/tools/checklist-auto.sh --apk <ruta.apk>    # instala ese APK (p. ej. el que se manda a los testers)
.claude/tools/checklist-auto.sh --clean             # empieza con la app limpia (cierra la sesión)
.claude/tools/checklist-auto.sh --include-tags s2   # solo la sección 2 (cada recorrido lleva su sección: s1, s2…)
.claude/tools/checklist-auto.sh --flows maestro/flows/2-ranking/2.2-carrusel.yaml   # un recorrido suelto
.claude/tools/checklist-auto.sh --include-tags auto,write          # lectura y además los que escriben y deshacen
.claude/tools/checklist-auto.sh --include-tags write --flows maestro/flows/7-fisico/7.2-anadir-peso.yaml
.claude/tools/checklist-auto.sh --no-install --include-tags write --flows maestro/flows/4-subir/4.7-publicar.yaml   # un publish suelto (la app instalada tiene que ir contra PRE; los publish llevan también write)
```

Con `--flows`, Maestro no mira las etiquetas: lo hace el script, y se niega a lanzar un recorrido que no lleve
ninguna de las pedidas o que sea `write`/`partial`/`ubicacion`/`publish` sin pedirlo.

Tarda entre 20 s y 2 min por recorrido (la pasada entera, unos 45 recorridos, 30–40 min); los `write`, de 3 a 6 min
cada uno (comprueban antes, escriben, miran y deshacen). No toques el móvil mientras
corre.

Lo que el script toca del móvil y deja como estaba al acabar (también si lo cortas con Ctrl+C):
- **Idioma de la app**: la pone en español durante la pasada (los recorridos buscan textos en español). Usa el idioma
  por app de Android, que es de **Android 13 o superior**: en uno más antiguo, pon el móvil en español a mano.
- **Permisos de la app** (cámara, micro, ubicación, notificaciones): Maestro, si no se le dice nada, los concede
  todos al abrir la app. Los recorridos le dicen que no conceda ninguno (`permissions: all: unset`), lo que además
  los quita mientras dura la pasada, y el script devuelve al final los que tenía la app, con sus marcas de «ya
  respondido» (`user-set`, `user-fixed`). Para 2.5 (Lugar › Actual) borra antes esas marcas de la ubicación, para que
  Android vuelva a preguntar. Un permiso concedido **«solo esta vez»** no se puede volver a marcar así desde adb: queda
  como concedido normal (el script lo avisa al salir).
- **Wifi y datos** (10.1, sin internet): los apaga durante ese recorrido y los deja como estaban. Solo con el móvil
  por **USB**: si está conectado por wifi (`IP:puerto` o `_adb-tls-connect`), 10.1 se omite (⏭), porque apagar la red
  cortaría adb.
- **Tamaño de letra** (10.3): la pone al 130 % durante ese recorrido y la devuelve.
- **Giro automático** (10.2): Maestro gira la pantalla y lo apaga; el script lo devuelve como estaba.
- **Pantalla encendida**: durante la pasada pone «Pantalla siempre encendida» mientras carga (`svc power stayon true`,
  `stay_on_while_plugged_in`) y el apagado de pantalla a 30 min (`screen_off_timeout`), y al acabar los devuelve. Si
  el móvil no lo acepta, o si antes de un recorrido la pantalla estaba apagada igualmente, lo avisa (¿cable sin carga?
  ¿ahorro de batería?).
- **Antes de la pasada y de cada recorrido aparte**: cierra cualquier diálogo de permisos de Android que se haya quedado
  abierto (un diálogo abierto tapa todos los recorridos siguientes), despierta la pantalla y quita el bloqueo si es de
  deslizar. Si el móvil tiene **bloqueo con PIN, patrón o huella**, no puede quitarlo: para con un aviso (antes de
  empezar, no lanza nada; a mitad, los recorridos aparte que quedan salen ⏭ «el móvil estaba bloqueado»). Desbloquéalo
  (o quita el bloqueo mientras dura la pasada) y vuelve a lanzarlo.
- **Modo avión** (4.9, `publish`): lo enciende el recorrido; el script lo deja como estaba. Con el móvil por wifi,
  4.9 se omite (⏭).
- **Permisos de cámara y micro** (4.4, 4.5 y los de `publish`): el script borra antes sus marcas de «ya respondido»
  para que «Grabar Hit» los pida, y al final los devuelve como estaban.
- **Sesión** (1.1, 1.2, 1.3 y 9.12 la cierran): antes de cerrarla comprueban que hay forma de volver a entrar (Google
  en el móvil, o `MAESTRO_EMAIL`/`MAESTRO_PASSWORD`); si no, fallan sin cerrarla. Al acabar, el script abre la app y
  mira si sigue dentro; si no, lo dice.

Lo que **no** vuelve como estaba:
- **El portapapeles** (9.10 pulsa «Copiar» y deja en él el enlace de la app).
- **Hits pendientes** (4.5, `partial`): la app guarda todo lo que se graba, y al volver de Revisar Hit sin publicar la
  grabación se queda como borrador en Ajustes › Hits pendientes (no se sube sola). Bórrala a mano: es la de hoy con el
  peso de la prueba (discos 7,5 + la barra). Los recorridos no borran pendientes.
- **La ubicación guardada en tu perfil** (2.5 con `ubicacion`): queda la de ahora del móvil.
- **Lo que publica `publish`**: los Hits quedan publicados (archívalos desde tu Perfil si quieres).
- **Fechas de modificación** en la base de PRE (`updated_at` del perfil y de las medidas): los valores vuelven, la
  fecha no.

Al salir, el script vuelve a leer cada cosa y, si algo no cuadra (o adb ya no responde), lo dice: «✖ No he podido
devolver … : ponlo a mano». Lo de antes se apunta al empezar en `build/checklist-auto/.estado-previo-<serial>` y se
borra cuando todo ha vuelto; si la pasada se corta sin poder devolverlo (cable fuera), la siguiente en ese dispositivo
lo avisa y devuelve lo apuntado entonces, no lo que dejó la pasada cortada.

Maestro corre con la analítica apagada (`MAESTRO_CLI_NO_ANALYTICS=1`).

### La sesión

- Si la app ya está dentro (se ve la barra Ranking · Progreso · Perfil), se usa esa sesión.
- Si no, **en el móvil** entra con **«Continuar con Google»** y elige en la hoja del sistema la cuenta de
  `MAESTRO_GOOGLE_ACCOUNT` o, si no la pones, la primera. Tu cuenta tiene que existir ya en PRE.
  ```bash
  MAESTRO_GOOGLE_ACCOUNT='tu-correo@gmail.com' .claude/tools/checklist-auto.sh
  ```
- Alternativa: correo y contraseña de una cuenta de pruebas de PRE.
  ```bash
  MAESTRO_EMAIL='…' MAESTRO_PASSWORD='…' .claude/tools/checklist-auto.sh
  ```
  Van como variables de entorno (Maestro lee solas las `MAESTRO_*`), nunca como argumentos ni en el repo, y el script
  las borra de los logs al acabar. Ojo: la captura del paso de entrar puede enseñar el correo.
- **En el emulador** no hay cuenta de Google y no se pulsa Google: entra a mano en la app antes de lanzarlo. Con una
  build de desarrollo (`debug`, contra el API local) el script abre la sesión del usuario de pruebas con
  `dev-login.sh` cuando hace falta (tras `--clean` y tras los recorridos que cierran la sesión).
- Nunca se pulsa «Crear cuenta» ni «Registrarse con Google».

## Leer el informe

Al acabar dice dónde está: `build/checklist-auto/<fecha>/informe.md` (ábrelo en Android Studio o en cualquier visor
de Markdown). Una fila por punto del checklist, con su número (`2.4` = cuarto punto de la sección 2):

| Marca | Qué quiere decir |
|---|---|
| ✅ | El recorrido ha pasado. |
| ❌ | Ha fallado: dice en qué paso y el error. Mira la captura enlazada (la primera es la del fallo). |
| ⏭ | Tiene recorrido pero no se lanzó en esta pasada (p. ej. es `write` y no lo pediste), o se paró antes de empezar porque no se daban sus condiciones (p. ej. 7.4 si ya tienes un objetivo de peso en curso, 5.6 si tu perfil no tiene redes): el detalle dice cuál. |
| 👤 | No hay recorrido: lo prueba una persona con el checklist (el motivo sale en el detalle). |

En los ✅, el detalle dice el **alcance** cuando el recorrido no comprueba todo el punto (por ejemplo, 3.7 abre
Denunciar y elige un motivo pero no envía la denuncia). Eso que falta lo prueba una persona.

Junto al informe: `maestro/<recorrido>/` (capturas, `commands.json` con cada paso, logcat del móvil), los
`junit-*.xml` (uno de la pasada principal y uno por recorrido aparte) y el `config.yaml` con el orden de la pasada.
Un ❌ no siempre es un fallo de la app: mira la captura (puede ser un permiso del sistema o una ventana encima).

Para quien escribe recorridos: un paso que comprueba que el recorrido **se puede** lanzar (no que la app funcione) lleva
en su `label` el prefijo `Requisito:` (p. ej. `label: "Requisito: no tener un objetivo de peso en curso"`). Si el
recorrido se para en ese paso, el informe lo saca como ⏭ con ese motivo, no como ❌.

## Qué hace solo y qué no

- **Solo (`auto`, lectura)**: entrar (1.1, 1.3, 1.7), ranking (2.1–2.9), Ver Hit (3.1–3.8), tu perfil
  (5.1–5.6), el de otra persona (6.1–6.3), Físico y Fuerza en lectura (7.1, 7.5, 8.1, 8.2, 8.5), Ajustes (9.2, 9.3,
  9.4, 9.6–9.8, 9.10–9.12) y situaciones raras (10.1–10.3). Varios llevan **alcance** (lo que no tocan porque
  escribiría en PRE o mandaría algo: denunciar, archivar, guardar el perfil, compartir, la ubicación de 2.5…).
- **`auto` en Subir Hit** (4.1–4.3): abrir Subir Hit, elegir ejercicio y escribir el peso (el total), la etiqueta de
  debajo del peso. No graban ni guardan nada.
- **`write`** (escriben y lo deshacen): 4.11 guardar como registro, 7.2 añadir un peso, 7.3 editarlo y borrarlo, 7.4
  objetivo de peso, 8.3 objetivo de fuerza, 8.4 registro de fuerza y editarlo, 9.1 Editar perfil (redes hasta el
  tope de 4, guardar, comprobar en el Perfil y quitarlas) y 9.5 sistema de medida (Imperial y vuelta). Antes de
  escribir comprueban que se podrá deshacer y, si no, se paran sin tocar nada (⏭ en el informe para 7.2/7.3, 7.4 y
  8.3; ❌ diciendo qué pasa en los demás): 7.2/7.3 no siguen si ya tienes un
  registro de peso de hoy (el API guarda uno por día y lo sustituiría) o si no tienes ninguno anterior en el año;
  7.4/8.3, si ya tienes un objetivo en curso (crear otro archivaría el tuyo); 4.11/4.12/8.4, si hoy ya tienes un
  registro de fuerza con el total de la prueba en ese ejercicio; 9.1, si ya tienes 4 redes.
- **`partial`** (no entran por defecto): 1.2, entrar con correo y contraseña (necesita `MAESTRO_EMAIL` y
  `MAESTRO_PASSWORD` de una cuenta de pruebas); 1.6, los tutoriales (solo salen con la app recién instalada:
  `--clean --include-tags auto,partial`; va el primero de la pasada); 4.4, el permiso de cámara; 4.5 (y 4.6),
  grabar los dos pasos y Revisar Hit, sin publicar (deja un borrador en Hits pendientes, ver arriba).
- **`ubicacion`**: 2.5 con el permiso de ubicación dado (la lista de gente cercana).
- **`publish`** (con `write` en la build de PRE): 4.7 publicar, 4.8 la notificación de la subida, 4.9 sin conexión (modo avión), 4.10 subir desde Hits
  pendientes y 4.12 convertir un registro en Hit.
- **Persona (👤)**: lo que manda algo de verdad (recuperar contraseña, correo de soporte), las fotos de progreso,
  Novedades (solo al actualizar desde la 3.x) y el uso largo y la batería. El motivo de cada uno está en
  `solo-persona.txt`.

Varios recorridos dependen de tus datos: 2.7 necesita que tengas puesto en algún ejercicio; 5.3 y 5.4, algún Hit en
ranking; 5.6, alguna red social en tu perfil. Si no, fallan diciendo qué falta (5.6 sale ⏭, no ❌).

## Cómo está montado

```
maestro/
├── config.yaml                 # qué recorridos hay (flows/**) y que siga aunque uno falle
├── common/                     # subflujos
│   ├── launch.yaml             # abrir sin borrar datos ni conceder permisos y entrar si hace falta
│   ├── open-app.yaml           # launch.yaml + quitar Novedades y tutoriales: deja el Ranking a la vista, en Sentadilla
│   ├── ranking-squat.yaml      # llevar el carrusel a Sentadilla (la app abre en la última página vista)
│   ├── login.yaml              # entrar: correo y contraseña, o Google (solo en móvil)
│   ├── login-email.yaml · login-google.yaml
│   ├── skip-intro.yaml         # cerrar Novedades («Aceptar») y tutoriales («Saltar», «Entendido»)
│   ├── go-tab.yaml             # ir a una pestaña (env TAB)
│   ├── go-settings.yaml        # Perfil › Ajustes
│   ├── open-other-hit.yaml     # abrir el Hit del primer puesto que no es el tuyo
│   ├── can-relogin.yaml        # antes de cerrar la sesión: ¿hay cómo volver a entrar?
│   ├── logout.yaml · relogin.yaml   # cerrar sesión y volver a entrar
│   ├── weight-*.yaml           # 7.2/7.3: comprobar antes, añadir, ver la lista, borrar y la limpieza
│   ├── goal-delete.yaml · goal-cleanup.yaml        # 7.4/8.3: borrar el objetivo de prueba
│   ├── strength-delete(-row).yaml · strength-pick.yaml   # 4.11/8.4/4.12: borrar el registro de fuerza de prueba
│   ├── strength-guard.yaml · strength-record-sheet.yaml · upload-record-prepare.yaml   # comprobar antes de guardar
│   ├── social-add.yaml · social-remove.yaml        # 9.1: poner y quitar redes de prueba
│   ├── set-measure.yaml · check-units.yaml         # 9.5: cambiar el sistema de medida y mirar las unidades
│   ├── set-theme.yaml          # 9.13: elegir la apariencia (Sistema, Claro u Oscuro), local
│   ├── upload-open.yaml · upload-weight.yaml       # Subir Hit y escribir discos/barra
│   ├── record-hit.yaml · allow-camera.yaml         # grabar los dos pasos (y dar los permisos)
│   ├── publish-check.yaml · publish-hit.yaml · wait-published.yaml   # `publish`: barrera, publicar y esperar
│   └── js/                     # fecha.js, numero.js (leer fechas y números de la pantalla)
├── flows/<n>-<sección>/<n.m>-<nombre>.yaml   # un recorrido por punto, con el número del checklist
└── solo-persona.txt            # puntos sin recorrido y por qué (sale en el informe)
```

El script ordena los recorridos por número de punto (genera un `config.yaml` con ese orden en la carpeta de la
pasada; el `config.yaml` de aquí vale para lanzar Maestro a mano). Los que necesitan preparar el dispositivo con adb
llevan una etiqueta `adb-…` y van aparte, uno a uno, después de la pasada principal:

| Etiqueta | Antes | Después (y en el trap si se corta) |
|---|---|---|
| `adb-sesion` | — | en el emulador con build de desarrollo, `dev-login.sh` |
| `adb-sin-red` | apaga wifi y datos | los deja como estaban y espera a tener internet |
| `adb-letra` | letra al 130 % | la devuelve |
| `adb-giro` | — | giro automático como estaba |
| `adb-idioma` | — | la app otra vez en español |
| `adb-permisos` | borra las marcas de «ya respondido» de la ubicación | (los permisos y sus marcas se devuelven al final) |
| `adb-camara` | lo mismo con la cámara y el micro | (ídem) |
| `adb-avion` | — (lo enciende el recorrido) | modo avión, wifi y datos como estaban; se omite con adb por wifi |

Cada recorrido puede llevar en su cabecera una línea `# Alcance: …` con lo que no comprueba; el informe la enseña.
Con `# Puntos: 4.5, 4.6` un recorrido cubre también otros puntos (4.5 graba y revisa: así se graba una vez). Un punto
puede tener varios recorridos (2.5: el «No» en `auto` y el «Sí» en `ubicacion`); sale ❌ si falla alguno de los
lanzados.

Los recorridos `write` deshacen lo suyo también si fallan a medias: su cabecera lleva `onFlowComplete` (Maestro lo
ejecuta pase lo que pase) con una limpieza que solo actúa si el recorrido llegó a escribir.

Etiquetas de cada recorrido: `auto` (comprueba solo, lectura), `partial` (necesita algo del entorno: cámara, la app
limpia, una contraseña), `write` (escribe en PRE y lo deja como estaba), `ubicacion`, `publish` (ver arriba) y la
sección (`s1`, `s2`…).

## Notas

- Subir Hit: las casillas Discos y Barra son un nodo cada una con su nombre y su valor para TalkBack (F15.17): los
  recorridos las tocan por el nombre («Discos»).
- `common/skip-intro.yaml` solo pulsa el «Aceptar» que está debajo del título de Novedades («Descubre «…»»): no
  acepta otros diálogos.

**Cortar una pasada**: con Ctrl+C se para al momento y devuelve todo. Con `kill` (SIGTERM), bash espera a que acabe el `maestro test` en marcha antes de devolver, y puede tardar minutos. Si se corta del todo (SIGKILL, cable fuera), la próxima pasada lo avisa y lo devuelve.
