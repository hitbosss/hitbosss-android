# Hitbosss Android 4.0 — Punto de entrada

> Plan para rehacer la app Android según el Figma de la 4.0 y conectarla al API v2. Lo ejecuta una sesión de
> Claude Code con la skill **`/a4-dev`** (orquestador) y los agentes `a4-implementer` / `a4-reviewer`.
> Rama: **`feature/4.0-android`**. Estado vivo: **`STATUS.md`**.

## Para empezar (sesión nueva)

1. Lee este fichero, `00-decisions.md` y `STATUS.md`.
2. Ejecuta `/a4-dev` (o `/a4-dev F<n>.<m>` para una tarea concreta). La skill hace las comprobaciones de arranque.

## Mapa de documentos

| Documento | Qué tiene | Quién lo lee |
|---|---|---|
| `00-decisions.md` | **Fuente única** de decisiones (producto heredado del API y A1–A24 de Android y los criterios B1–B53) y reglas | todos |
| `01-architecture.md` | Paquetes, Design System, navegación, patrón de pantalla, subida con WorkManager, vídeo, dependencias | implementador, revisor |
| `02-api-client.md` | Cómo habla la app con el API: v2, lo que sigue en v1, tipos, errores, entorno local | implementador, revisor |
| `03-plan.md` | Fases, puertas de José, cómo se trabaja, git, cuándo parar | orquestador |
| `04-testing.md` | Tests, capturas Roborazzi + comparación con el Figma, e2e en el emulador, release | todos |
| `05-api-gaps.md` | Lo que el Figma pinta y el API no da (o al revés): para la revisión del contrato (G2 del API) | José |
| `design/*.md` | **Qué** construir: una spec por área y por grupo de componentes, sacada del Figma | implementador, revisor |
| `tasks/F0.md` … | Las tareas, con «hecho cuando» y comprobaciones | implementador, revisor |
| `e2e/F<n>.md` | Guion de extremo a extremo de cada fase en el emulador | orquestador al cerrar fase |
| `STATUS.md` | Estado de cada tarea, puertas, hallazgos, inglés por revisar, registro | orquestador |

## Herramientas (`.claude/tools/`, verificadas)

| Herramienta | Para qué |
|---|---|
| `gw` | Gradle del proyecto (el repo no trae `gradlew`): `.claude/tools/gw :app:testDebugUnitTest` |
| `figma_ref.py` | `build` (referencia navegable del Figma, ya generada en `Remodelacion/Figma/Scope-ref/`), `zoom` (ver una zona a más resolución), `compare` (Figma vs captura, misma escala) |
| `emu.py` | Manejar la app en el emulador: `ui`, `tap`, `wait`, `shot`, `swipe`, `launch`, `crash` |
| `dev-login.sh` | Abrir la build debug con sesión del usuario de pruebas (sin contraseña; necesita F0.4) |
| `symbols.py` | Material Symbols Sharp → vector drawables `ic_ms_*` |
| `pdf2vec.py` | PDF vectorial del Figma (marca, iconos propios, banderas) → VectorDrawable o SVG, solo con Ghostscript (opacidad y máscaras: `foundations.md` Anexo A) |
| `flags.py` | Las 201 banderas del Figma → `ic_flag_<iso>.xml` + `HbFlags.kt` (`python3 -I .claude/tools/flags.py`; ranking.md 6.04) |
| `openapi_fixtures.py` | Ejemplos del OpenAPI v2 → `app/src/test/resources/openapi-v2/*.json` para los tests de contrato |

## Fuentes

- **Figma**: PDFs en `/Users/joselopez/Documents/Fitboss/Remodelacion/Figma/Scope/`; referencia navegable (texto
  exacto + teselas) en `/Users/joselopez/Documents/Fitboss/Remodelacion/Figma/Scope-ref/` (ver `design/README.md`).
- **API v2**: repo `/Users/joselopez/Documents/Fitboss/repos/hitbosss-api`, rama `feature/4.0-api` —
  `src/docs/openapi-v2.yaml` (contrato), `.claude/specs/4.0/` (decisiones `API·P*`, `API·C*`, `API·D*`, contrato
  explicado, estado). La API se levanta en local con datos inventados (`02-api-client.md` §6).
- **App 3.x** (lo que hay hoy): `../architecture-map.md`, `../features/feature-hit-pipeline.md`,
  `../features/feature-ranking.md`, ADRs en `../decisions/`.
