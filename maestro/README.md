# Checklist 4.0 automatizado (Maestro)

Recorridos de [Maestro](https://maestro.dev) que hacen solos los puntos de `docs/checklist-pruebas-4.0.md`, para
comparar lo que sale aquí con lo que apunta una persona en el móvil. La app no lleva nada de Maestro: estos YAML la
manejan desde fuera, tocando la pantalla como lo haría alguien.

## Qué build y contra qué

La misma que reciben los testers: `staging` con `-PpreAsPro` (paquete `com.hitbosss`, firma de release, contra
**PRE**, sin ganchos de desarrollo). Por eso los recorridos buscan los elementos por el **texto en pantalla** o por
lo que lee TalkBack, no por `testTag`.

Contra PRE, por defecto solo se lanzan los recorridos de **lectura** (`auto`). Los que escriben (`write`: guardar un
peso, editar el perfil…) dejan los datos como estaban, pero **necesitan tu permiso** cada vez: solo entran con
`--include-tags write`. Los de subida (`partial`) no publican nada.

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
```

Con `--flows`, Maestro no mira las etiquetas: lo hace el script, y se niega a lanzar un recorrido que no lleve
ninguna de las pedidas o que sea `write`/`partial` sin pedirlo.

Tarda entre 20 s y 2 min por recorrido (la pasada entera, unos 45 recorridos, 30–40 min). No toques el móvil mientras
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
- **Sesión** (1.1, 1.2, 1.3 y 9.12 la cierran): antes de cerrarla comprueban que hay forma de volver a entrar (Google
  en el móvil, o `MAESTRO_EMAIL`/`MAESTRO_PASSWORD`); si no, fallan sin cerrarla. Al acabar, el script abre la app y
  mira si sigue dentro; si no, lo dice.

Lo que **no** vuelve como estaba:
- **El portapapeles** (9.10 pulsa «Copiar» y deja en él el enlace de la app).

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
| ⏭ | Tiene recorrido pero no se lanzó en esta pasada (p. ej. es `write` y no lo pediste). |
| 👤 | No hay recorrido: lo prueba una persona con el checklist (el motivo sale en el detalle). |

En los ✅, el detalle dice el **alcance** cuando el recorrido no comprueba todo el punto (por ejemplo, 3.7 abre
Denunciar y elige un motivo pero no envía la denuncia). Eso que falta lo prueba una persona.

Junto al informe: `maestro/<recorrido>/` (capturas, `commands.json` con cada paso, logcat del móvil), los
`junit-*.xml` (uno de la pasada principal y uno por recorrido aparte) y el `config.yaml` con el orden de la pasada.
Un ❌ no siempre es un fallo de la app: mira la captura (puede ser un permiso del sistema o una ventana encima).

## Qué hace solo y qué no

- **Solo (`auto`, lectura)**: entrar (1.1, 1.3, 1.7), ranking (2.1–2.9), Ver Hit (3.1–3.8), tu perfil
  (5.1–5.6), el de otra persona (6.1–6.3), Físico y Fuerza en lectura (7.1, 7.5, 8.1, 8.2, 8.5), Ajustes (9.2, 9.3,
  9.4, 9.6–9.8, 9.10–9.12) y situaciones raras (10.1–10.3). Varios llevan **alcance** (lo que no tocan porque
  escribiría en PRE o mandaría algo: denunciar, archivar, guardar el perfil, compartir, la ubicación de 2.5…).
- **`partial`** (no entran por defecto): 1.2, entrar con correo y contraseña (necesita `MAESTRO_EMAIL` y
  `MAESTRO_PASSWORD` de una cuenta de pruebas), y 1.6, los tutoriales (solo salen con la app recién instalada:
  `--clean --include-tags auto,partial`; va el primero de la pasada).
- **Persona (👤)**: lo que manda algo de verdad (recuperar contraseña, correo de soporte), lo que escribe en
  PRE (subir Hits, pesos, objetivos, editar perfil, sistema de medida: F14.3, con permiso), Novedades (solo al
  actualizar desde la 3.x) y el uso largo y la batería. El motivo de cada uno está en `solo-persona.txt`.

Varios recorridos dependen de tus datos: 2.7 necesita que tengas puesto en algún ejercicio; 5.3 y 5.4, algún Hit en
ranking; 5.6, alguna red social en tu perfil. Si no, fallan diciendo qué falta.

## Cómo está montado

```
maestro/
├── config.yaml                 # qué recorridos hay (flows/**) y que siga aunque uno falle
├── common/                     # subflujos
│   ├── launch.yaml             # abrir sin borrar datos ni conceder permisos y entrar si hace falta
│   ├── open-app.yaml           # launch.yaml + quitar Novedades y tutoriales: deja el Ranking a la vista
│   ├── login.yaml              # entrar: correo y contraseña, o Google (solo en móvil)
│   ├── login-email.yaml · login-google.yaml
│   ├── skip-intro.yaml         # cerrar Novedades («Aceptar») y tutoriales («Saltar», «Entendido»)
│   ├── go-tab.yaml             # ir a una pestaña (env TAB)
│   ├── go-settings.yaml        # Perfil › Ajustes
│   ├── open-other-hit.yaml     # abrir el Hit del primer puesto que no es el tuyo
│   ├── can-relogin.yaml        # antes de cerrar la sesión: ¿hay cómo volver a entrar?
│   └── logout.yaml · relogin.yaml   # cerrar sesión y volver a entrar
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

Cada recorrido puede llevar en su cabecera una línea `# Alcance: …` con lo que no comprueba; el informe la enseña.

Etiquetas de cada recorrido: `auto` (comprueba solo, lectura), `partial` (necesita algo del entorno: cámara,
permisos, conexión), `write` (escribe en PRE y lo deja como estaba; pide permiso) y la sección (`s1`, `s2`…).

## Notas para F14.3

- `common/skip-intro.yaml` pulsa cualquier «Aceptar» que vea (lo usa para cerrar Novedades). Ojo en los recorridos
  `write`: un diálogo de confirmación con «Aceptar» se aceptaría solo. Antes de usarlo con diálogos que escriben,
  acotarlo (p. ej. con `below`/`childOf` del título de Novedades).
- 2.5 se queda en el «No»: con el permiso dado, «Actual» guarda la ubicación en el perfil (`PATCH personal-info`), así
  que la lista de gente cercana va como `write`.

**Cortar una pasada**: con Ctrl+C se para al momento y devuelve todo. Con `kill` (SIGTERM), bash espera a que acabe el `maestro test` en marcha antes de devolver, y puede tardar minutos. Si se corta del todo (SIGKILL, cable fuera), la próxima pasada lo avisa y lo devuelve.
