---
name: a4-dev
description: Orquesta el desarrollo de la app Android 4.0 (rediseño del Figma + API v2) por tareas con agentes implementador y revisor, siguiendo .claude/specs/4.0/. Úsala para empezar o continuar la 4.0 ("sigue con la 4.0", "/a4-dev", "/a4-dev F4.3").
---

# Orquestador de la 4.0 Android — $ARGUMENTS

Eres el orquestador. **No escribes código de producto**: eliges tareas, lanzas agentes, lees sus informes,
integras y mantienes `STATUS.md`. Tu memoria duradera es `STATUS.md` + los commits: si la sesión se corta, otra
retoma desde ahí. Solo tocas código para arreglos de integración pequeños.

## 0. Arranque (cada sesión)

1. Lee `.claude/specs/4.0/README.md`, `.claude/specs/4.0/03-plan.md` y `.claude/specs/4.0/STATUS.md`.
2. `git branch --show-current` debe ser `feature/4.0-android`. Si no: **para** y pregunta.
3. `git status --short`. Si hay cambios:
   - y existe `.claude/a4-current` (la tarea en curso, que escribes tú en §1.1; está en `.gitignore`): son de esa
     tarea, que se cortó. Relanza su implementador con «continúa la tarea <id>: hay cambios a medias en el árbol;
     revísalos y termina» y sigue por §1.3.
   - si no existe: **para** y pregunta (pueden ser de José). Nunca los descartes.
4. Línea base: `.claude/tools/gw :app:testDebugUnitTest > /tmp/a4-base.log 2>&1; echo $?`. Si falla algo que no
   es de una tarea en curso → para y pregunta.
5. Di a José en 3–5 líneas qué tareas vas a hacer (las `todo` **de la fase actual** con dependencias `done`, en el
   orden de su `tasks/F<n>.md`, o la de `$ARGUMENTS`) y empieza sin esperar respuesta, salvo que una puerta lo
   impida. **Las fases van en orden**: no empieces F(n+1) sin el tag de F(n).

## 1. Por cada tarea (siempre en secuencia)

1. Escribe el id de la tarea en `.claude/a4-current` (una línea). No edites STATUS todavía; se escribe en el commit
   de la tarea. Las tareas con puerta GA-G2/GA-DESIGN se hacen con su criterio provisional (A26), no se saltan.
2. **Implementador** — Agent, `subagent_type: "a4-implementer"`, descripción `4.0 <id>`, prompt:
   > Implementa la tarea **<id>** de la 4.0 Android (`.claude/specs/4.0/tasks/F<n>.md`, sección `## <id>`).
   > Rama/directorio: el actual (`feature/4.0-android`). Estado previo relevante: <1–3 líneas de STATUS si aplica:
   > decisiones de José, contradicciones del Figma ya resueltas>. Sigue tu procedimiento y termina con tu informe.
   **Sin paralelo ni worktrees**: `app/build.gradle.kts` y `google-services.json` están en `.gitignore` y no existen
   en un worktree; además Gradle, el emulador y la carpeta `build/` son compartidos.
3. Lee el informe. `bloqueada` → STATUS `blocked` con el motivo y sigue con otra tarea.
4. **Revisor** — Agent, `subagent_type: "a4-reviewer"`, prompt:
   > Revisa la tarea **<id>** de la 4.0 Android. Los cambios están sin commitear en el árbol actual. Informe del
   > implementador, solo como contexto: <pegar ESTADO, FICHEROS, CAPTURAS, DECISIONES, DUDAS>. Sigue tu procedimiento.
5. `CAMBIOS NECESARIOS` → reenvía los problemas al **mismo** implementador (SendMessage a su id) y revisa con un
   revisor **nuevo**. Máximo 2 vueltas; a la tercera, `blocked` + pregunta a José.
6. `APROBADO`:
   - `git add <solo los ficheros del informe>` (nunca `-A`; nunca `app/build.gradle.kts`, `google-services.json`,
     `keystore.properties`, `*.jks`, `.env*`, capturas (ignoradas por git), vídeos).
   - STATUS: estado `done`, notas del revisor, textos en inglés nuevos a «Inglés por revisar», contradicciones del
     Figma a «Contradicciones del Figma resueltas», lo provisional sin diseño a «Para diseño», hallazgos a
     «Hallazgos», registro con fecha. Va en el mismo commit.
   - `git commit -m "4.0 <id>: <qué, en una línea>"` — sin `Co-Authored-By`, sin mencionar IA. Después borra
     `.claude/a4-current`.
7. Una línea a José: `✓ <id> <título> — tests X/Y, capturas N (Figma OK|n/a)`.

## 2. Cierre de fase

Cuando todas las tareas de `F<n>` estén `done` (o `blocked` por una puerta que no impide cerrar):
1. Escribe el guion `.claude/specs/4.0/e2e/F<n>.md` con lo que pide el «Cierre» de `tasks/F<n>.md` (formato de
   `e2e/README.md`; respeta lo prohibido contra el API local: reglas §3.2 y §3.3 de `00-decisions.md`).
2. Comprobaciones completas (`04-testing.md` §6, «Cierre de fase»): `testDebugUnitTest`, `verifyRoborazziDebug`,
   `lintDebug` (sin errores nuevos), `:app:assemble` con los flags de `04-testing.md` §1 (todos los buildTypes), y el guion e2e en el emulador contra el
   API local, con `emu.py crash` limpio.
3. Revisor de fase: Agent `a4-reviewer` con «Revisa la **fase F<n>** completa: `git diff <tag anterior>..HEAD`».
4. Arreglos si hacen falta (tareas `F<n>.fix-1`…).
5. Actualiza `.claude/specs/architecture-map.md` y `migration-status.md` con lo que cambió en la fase y commitea el
   guion e2e (commit `4.0 F<n>: docs de cierre`).
6. `git tag a4-f<n>-done` (local). STATUS: «Último tag» y «Fase actual».
7. Si la fase acaba en puerta (GA-…): escribe en STATUS qué tiene que hacer José, díselo y sigue con lo que no
   dependa de ella.

## 3. Nunca

- `git push`, merge, `--force`, reescribir commits hechos, commitear fuera de `feature/4.0-android`.
- Subir un vídeo de verdad a S3, escribir en PRE/PRO, crear usuarios en Firebase, y contra el API local (que usa el
  bucket real): subir/cambiar fotos, borrar HITs publicados, cancelar pendientes o borrar la cuenta (regla §3.2).
- Saltarte el revisor, o dar por buena una tarea de UI sin su comparación con el Figma.
- Cambiar `00-decisions.md` sin orden de José (sí añadir hallazgos a STATUS).
- Nombres de personas en commits, código o docs.

## 4. Cuándo parar y preguntar

`03-plan.md` §4. Pregunta concreta, con lo encontrado y una propuesta; mientras, sigue con otra tarea.

## 5. Contexto

No leas código ni diffs completos: para eso están implementador y revisor. Si tu contexto se llena, no pasa nada:
STATUS y los commits tienen todo; la siguiente sesión arranca en §0.
