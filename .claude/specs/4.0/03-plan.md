# 4.0 Android — Plan de desarrollo

> Cómo se ejecuta. Las tareas, con todo el detalle, en `tasks/F0.md` … `tasks/F11.md`. Estado vivo en `STATUS.md`.
> Procedimiento de cada agente en `.claude/agents/` y de la sesión en la skill `/a4-dev`.

## 1. Fases y puertas

```mermaid
flowchart LR
  F0[F0 Base] --> F1[F1 Design System] --> F2[F2 Shell] --> F3[F3 Login] --> F4[F4 Ranking y Ver Hit] --> F5[F5 Subir Hit] --> F6[F6 Perfil] --> F7[F7 Métricas] --> F8[F8 Ajustes] --> F9[F9 Tutoriales y acabado] --> F10[F10 Limpieza y release]
  F10 -.-> F11[F11 Pantallas grandes · si José lo activa]
  F1 -.-> GA1{{GA-ASSETS José: fuentes e imágenes}}
  F4 -.-> GA2{{GA-G2 José + backend: huecos del API}}
  F9 -.-> GA3{{GA-COPY José: inglés y textos finales}}
  F10 -.-> GA4{{GA-PRE José: API en PRE + subida real + Play}}
```

**Las fases van en orden; una empieza cuando la anterior tiene su tag** (`a4-fN-done`). Así cada tag contiene solo
las fases hasta ella y José puede llevar a `develop` exactamente lo que quiera cuando decida. Las puertas
(discontinuas) no bloquean la fase siguiente: una tarea marcada con GA-G2 o GA-DESIGN se hace con su criterio
provisional (B*) y queda `done`; lo que decida José entra después como `F<n>.fix-…` (A26). Solo quedan `gate` o
`blocked` las que no se pueden hacer sin la puerta (F9.4 analítica, F11 pantallas grandes).

| Fase | Qué | Estimación (1 persona) |
|---|---|---|
| F0 | Base: herramientas de test, cliente v2, errores, sesión, dev login, `qaRelease`, borrar Comunidad | 2–3 días |
| F1 | Design System: tokens claro/oscuro, fuentes, iconos, marca y todos los componentes `Hb*` con capturas | 6–8 días |
| F2 | Shell: splash, arranque, navegación tipada, barra con Subir Hit, toasts/diálogos, versión mínima, enlaces | 2–3 días |
| F3 | Login y onboarding: primera apertura, sesión, errores, crear cuenta, ficha de competición, recuperar, novedades | 4–5 días |
| F4 | Ranking v2 (cabecera, filtros, búsqueda, Tu puesto, paginación, Official, Cerca) y Ver Hit | 6–8 días |
| F5 | Subir Hit: almacén local, WorkManager, cámara, segmentos, peso, publicación, Hit publicado, pendientes, registros | 7–9 días |
| F6 | Perfil propio y ajeno, Hits, Progreso, HITs propios, denuncias, compartir perfil y Hit | 5–6 días |
| F7 | Métricas (Físico y Fuerza) con la nueva imagen sobre v1 | 5–6 días |
| F8 | Ajustes (13 flujos) | 3–4 días |
| F9 | Tutoriales (coach-marks), accesibilidad, revisión de textos, analítica (bloqueada) | 2–3 días |
| F10 | Limpieza del código viejo, R8, e2e completo, versión 4.0.0 | 2–3 días |
| F11 | Plegables y tablets (`design/adaptive.md`) — solo si José lo activa | 4–6 días |

## 2. Cómo se trabaja (detalle en `/a4-dev`)

1. **Orquestador** = la sesión principal. Lee README, este fichero y STATUS; elige las tareas `todo` de la fase
   actual con dependencias `done`, y por cada una lanza un **`a4-implementer`**. No escribe código de producto.
2. **Implementador**: lee su tarea y solo lo que cita (spec de diseño por id, arquitectura, contrato), mira el Figma,
   escribe tests y capturas, implementa, compara con el Figma, deja todo verde y devuelve un informe.
3. **Revisor** (`a4-reviewer`, sin el contexto del implementador): revisa el diff contra la tarea, la spec, el Figma
   (hace sus propias comparaciones) y las decisiones; vuelve a ejecutar los tests. `APROBADO` o problemas con
   fichero:línea. Máximo 2 vueltas de arreglos; después, `blocked` y pregunta a José.
4. **Integración**: el orquestador hace **un commit local por tarea** (`4.0 F4.3a: hojas de filtro del ranking`), sin
   atribución de IA, y actualiza STATUS en el mismo commit.
5. **Todo en secuencia.** Sin worktrees: los ficheros ignorados que necesita el build (`app/build.gradle.kts`,
   `google-services.json`) no existen en un worktree, y Gradle, el emulador y `build/` son compartidos.
6. **Cierre de fase**: el orquestador escribe el guion `e2e/F<n>.md` y lo ejecuta en el emulador contra el API local,
   comprobaciones completas (`04-testing.md` §6), revisión de fase, docs (`architecture-map.md`,
   `migration-status.md`) y tag `a4-fN-done`.
7. **Si la sesión se corta** a mitad de tarea: `.claude/a4-current` (ignorado por git) dice qué tarea estaba en curso;
   la siguiente sesión la retoma (skill `/a4-dev` §0).

## 3. Git (decidido por José el 2026-11-17; no cambiarlo sin su orden)

- Todo en **`feature/4.0-android`**. El primer commit lleva los cambios de robustez de errores que estaban sin
  commitear en `feature/robustness-errors-logging` (José decidió traerlos a la 4.0); el segundo, este plan.
- Commits locales por tarea: sí. **Nunca `git push`**, nunca merge a `develop`/`main`, nunca `--force`. José revisa
  y decide cuándo sube cada fase (`git merge a4-f1-done` lleva hasta F1).
- Sin `Co-Authored-By` ni mención a IA. Autor = la configuración de git de la máquina.
- Antes de cada commit: solo los ficheros de la tarea (nunca `git add -A`; nunca los ignorados de la regla 1 de
  `00-decisions.md` §3).

## 4. Cuándo parar y preguntar a José

- La tarea necesita una decisión que no está en `00-decisions.md` ni en la spec, o el Figma se contradice y A20 no
  lo resuelve.
- El API no da algo que la pantalla necesita y no hay alternativa en `05-api-gaps.md` (no se inventan endpoints ni
  se calculan en cliente cosas que deben venir del servidor).
- Hace falta tocar el repo del API, AWS, Play Console, Firebase, PRE o PRO, o instalar algo fuera de las
  dependencias previstas (`01-architecture.md` §8).
- Un test que ya existía falla y no es por la tarea.
- Se llega a una puerta (`GA-…`).
- Falta un asset que no se puede sacar del PDF con calidad suficiente (puerta GA-ASSETS).

## 5. Puertas de José

| Puerta | Qué hace José | Qué desbloquea |
|---|---|---|
| GA-ASSETS | Fuentes con licencia (si no son libres) y exportaciones del Figma que no salen bien del PDF (fotos de ejercicios, ilustraciones, animaciones). Lista exacta en STATUS tras F1.2 | Que F1 use los definitivos en vez de recortes del PDF |
| GA-G2 | Decidir con backend los huecos de `05-api-gaps.md` (y las «revisables» del API: D4, D10–D13, D16, D24) | Las tareas marcadas `gate GA-G2` (usan el comportamiento provisional hasta entonces) |
| GA-DESIGN | Revisar lo que se construye sin pantalla en el Figma (lista «Para diseño» de STATUS: Hits ocultos y gestionar Hits propios, estados no dibujados, iconos de la barra, launcher, música) | Que lo provisional pase a definitivo (si cambia, tareas `F<n>.fix`) |
| GA-COPY | Revisar el inglés nuevo (lista en STATUS) y los textos finales que el Figma no trae (errores, motivos de denuncia) | Cierre de F9 |
| GA-LINKS | Publicar `https://hitbosss.app/.well-known/assetlinks.json` con la huella de la clave de firma de Google Play | Que los enlaces abran la app sin elegir |
| GA-ANALYTICS | Decidir si entra Firebase Analytics (A16) | F9.4 |
| GA-ADAPTIVE | Decidir si la 4.0.0 lleva plegables/tablets (A15) | F11 |
| GA-PRE | Con el API 4.0 en PRE (puertas G0/G1/G4 del API): permiso para una subida real desde la app de test, prueba completa y release interna en Play | Publicar |
