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

Tarda entre 40 s y 2 min por recorrido. No toques el móvil mientras corre.

Lo que el script toca del móvil y deja como estaba al acabar (también si lo cortas con Ctrl+C):
- **Idioma de la app**: la pone en español durante la pasada (los recorridos buscan textos en español). Usa el idioma
  por app de Android, que es de **Android 13 o superior**: en uno más antiguo, pon el móvil en español a mano.
- **Permisos de la app** (cámara, micro, ubicación, notificaciones): Maestro, si no se le dice nada, los concede
  todos al abrir la app. Los recorridos le dicen que no conceda ninguno (`permissions: all: unset`), lo que además
  los quita mientras dura la pasada, y el script devuelve al final los que tenía la app.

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
- **En el emulador** no hay cuenta de Google y no se pulsa Google: entra a mano en la app antes de lanzarlo.
- Nunca se pulsa «Crear cuenta» ni «Registrarse con Google».

## Leer el informe

Al acabar dice dónde está: `build/checklist-auto/<fecha>/informe.md` (ábrelo en Android Studio o en cualquier visor
de Markdown). Una fila por punto del checklist, con su número (`2.4` = cuarto punto de la sección 2):

| Marca | Qué quiere decir |
|---|---|
| ✅ | El recorrido ha pasado. |
| ❌ | Ha fallado: dice en qué paso y el error. Mira la captura enlazada (la primera es la del fallo). |
| ⏭ | Tiene recorrido pero no se lanzó en esta pasada (p. ej. es `write` y no lo pediste). |
| 👤 | No hay recorrido: lo prueba una persona con el checklist. |

Junto al informe: `maestro/<recorrido>/` (capturas, `commands.json` con cada paso, logcat del móvil) y `junit.xml`.
Un ❌ no siempre es un fallo de la app: mira la captura (puede ser un permiso del sistema o una ventana encima).

## Cómo está montado

```
maestro/
├── config.yaml                 # qué recorridos hay (flows/**) y que siga aunque uno falle
├── common/                     # subflujos
│   ├── open-app.yaml           # abrir sin borrar datos, entrar si hace falta, quitar Novedades y tutoriales
│   ├── login.yaml              # entrar: correo y contraseña, o Google (solo en móvil)
│   ├── login-email.yaml · login-google.yaml
│   ├── skip-intro.yaml         # cerrar Novedades («Aceptar») y tutoriales («Saltar», «Entendido»)
│   └── go-tab.yaml             # ir a una pestaña (env TAB)
└── flows/<n>-<sección>/<n.m>-<nombre>.yaml   # un recorrido por punto, con el número del checklist
```

Etiquetas de cada recorrido: `auto` (comprueba solo, lectura), `partial` (necesita algo del entorno: cámara,
permisos, conexión), `write` (escribe en PRE y lo deja como estaba; pide permiso) y la sección (`s1`, `s2`…).
