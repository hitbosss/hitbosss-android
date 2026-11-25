# Hitbosss Android — CLAUDE.md

App Android nativa (Kotlin + Jetpack Compose). Nació como migración 1:1 de la app iOS 3.x (`../Hitbosss_iOS`); la
**4.0** es un rediseño propio: la fuente de verdad es el **Figma** (`.claude/specs/4.0/design/`) para pantallas,
textos y comportamiento, y el **API v2** (`.claude/specs/4.0/02-api-client.md`) para los datos (A1). Misma API REST
(la dockerizada en `../hitbosss-api`), con `/api/v2/` para lo nuevo y lo que queda de v1.

> **Rama `feature/4.0-android`.** Antes de tocar nada, lee `.claude/specs/4.0/README.md` y usa la skill
> **`/a4-dev`**. Estado vivo: `.claude/specs/4.0/STATUS.md`. Decisiones: `.claude/specs/4.0/00-decisions.md`. En esa
> rama (solo en esa) se hace **un commit local por tarea** (nunca push ni merge).

## Flujo de trabajo

| Quiero... | Hacer |
|---|---|
| Pantalla nueva | `/new-screen <id de pantalla del Figma> [Feature]` |
| Componente del Design System | `/hb-component <Nombre>` |
| Llamada al API v2 | `/add-v2-call` |
| Texto nuevo | `/add-string` (es + en, `strings_<área>.xml`) |
| Paridad visual | `/figma-check` (obligatoria en UI) |
| Use case nuevo | `/new-usecase NombreUseCase Feature` |
| Tests nuevos | `/new-test NombreClase [Mapper\|Repository\|UseCase\|ViewModel]` |
| Revisar cambios | `/review` |
| DTO nuevo / build de tienda | `/release-build` (R8, ADR-004) |
| Decisión arquitectónica | Crear ADR en `.claude/specs/decisions/` |

Estado general: `.claude/specs/migration-status.md` (resumen) y `.claude/specs/4.0/STATUS.md` (tareas de la 4.0).

## Recuperación de contexto (sesión nueva)

Leer en este orden antes de tocar nada:
1. **`.claude/specs/architecture-map.md`** (mapa navegable del repo — orienta sin re-explorar) + este fichero + `.claude/specs/migration-status.md` y `.claude/specs/4.0/STATUS.md` (estado vivo — mantenerlos al día al completar tareas).
   - Decisiones de robustez: `decisions/004-release-r8-obfuscacion.md`, `005-localizacion.md`, `006-subida-workmanager.md`, `007-design-system-4.md`.
   - `specs/features/feature-ranking.md` y `feature-hit-pipeline.md` describen la **3.x** (histórico): el ranking y la subida 4.0 están en `architecture-map.md` y en `.claude/specs/4.0/`.
2. `git log --oneline -10` y `git diff --stat` (trabajo en curso real).
3. `../hitbosss-api/PENDING.md`, `PENDING-2.1.0.md` y `CHANGELOG.md` (tareas API y contrato PRE vs PRO).
4. Si se toca iOS: `../Hitbosss_iOS/Hitbosss/CLAUDE.md`.

Repos hermanos: `../hitbosss-api` (API), `../Hitbosss_iOS` (referencia de la 3.x y de los textos legales), `../Hitbosss_Android` (scaffold viejo, NO trabajar ahí).

## El producto
App de fuerza: el usuario compite en un ranking grabando vídeos de sus ejercicios desde la app.
Deportes: **Powerlifting** (PowerHIT) y **Crossfit** (CrossHIT). Núcleo = subida de Hits (vídeo + stats) y rankings.
Pestañas: Ranking · Progreso · Perfil (Comunidad se quitó en la 4.0).

## Arquitectura — Clean Architecture + MVVM

```
// Lectura
API → DTO → Mapper → Model(dominio) → Repository → ViewModel → Composable

// Escritura (subida vídeo, registros, perfil…)
Composable → ViewModel → Repository → API

// UseCase solo se intercala cuando hay lógica propia (ver convenciones)
… → ViewModel → UseCase → Repository → …
```

| Capa | Paquete |
|------|---------|
| Inyección (Hilt `@Module`/`@Binds`) | `core/di/` |
| Data (DTO/Mapper/Networking/Repo) | `data/` |
| Domain (modelos, use cases, interfaces de repositorio) | `domain/` |
| Presentation (features, Design System, navegación) | `presentation/` |

## Estructura de paquetes

```
com.hitbosss
├── core/{di, network, upload, video, media, deeplink, format, dev}
├── data/{remote(+dto, dto/v2), mapper, repository}
├── domain/{model, repository, usecase}
└── presentation/{designsystem/{theme, components, icons, catalog}, navigation, feature/<área>}
```

## Convenciones (Android)

- **Pantallas**: `XxxRoute` (conecta el ViewModel) + `XxxScreen` pasiva (estado y callbacks, sin lógica de negocio).
- **ViewModels**: `XxxViewModel` con `@HiltViewModel`, exponen `StateFlow<XxxUiState>`. Lógica aquí, nunca en el Composable.
- **Use Cases**: SOLO si tienen lógica propia (combinan fuentes, transforman parámetros, calculan, reintentan). Clase con `@Inject constructor` y un `operator fun invoke(...)`. **Un use case que solo hace `= repository.metodo(args)` no se escribe**: el ViewModel inyecta el repositorio y llama directo.
- **Repositorios**: interfaz en `domain/repository/`, impl `XxxRepositoryImpl` en `data/repository/`, bind en `core/di/RepositoryModule`. Son la dependencia normal de un ViewModel.
- **DTOs**: `@Serializable`, sufijo `Dto`, en `data/remote/dto/` (v2 en `dto/v2/`). Mappers en `data/mapper/` (`fun XxxDto.toDomain()`).
- **Colores, tipografía y medidas**: SIEMPRE desde el Design System 4.0 (`presentation/designsystem/theme/`: `HbTheme`, `HbColors`, `HbTypography` + `HbText`, `HbDimens`) y sus componentes `Hb*`. Nunca `Color(0x...)`, `TextStyle(...)` ni `dp` sueltos en UI (ADR-007).
- **Textos**: `res/values/strings_<área>.xml` (es, literal del Figma) y `values-en/` (en); nunca en el código.
- **Navegación**: la gestiona el `NavHost` (`presentation/navigation/` + `feature/<área>/<Área>Graph.kt`), no las pantallas.
- **Ganchos de desarrollo** (dev login, testTags, S3 falso, catálogo): solo dentro de `if (BuildConfig.DEV_HOOKS)` (A25).
- **Concurrencia**: `suspend` + Coroutines. **Sin `withContext(Dispatchers.IO)` alrededor de llamadas Retrofit** — sus `suspend fun` ya salen del hilo principal solas; envolver solo trabajo bloqueante de verdad (`Tasks.await` de Firebase, ficheros grandes). UI state en el main thread vía `StateFlow`.
- Comentarios en inglés/español cortos, solo cuando aportan.

## Decisiones tomadas (no abrir a debate)
- Clean Architecture + MVVM (ADR 001).
- Firebase Auth se mantiene aunque la DB sea Supabase (ADR 002).
- Entornos por **buildType**: debug→Docker local (`10.0.2.2:3001`), staging→PRE, release→PROD, qaRelease→R8 contra el Docker local (ADR 003, A25).
- Tema claro y oscuro según el sistema (A5; la 3.x era solo claro).
- Subida de Hits con WorkManager y pendientes en disco (ADR 006).
- Vídeo: no se sube desde galería, se graba en la app.

## Flujos críticos (nunca pueden fallar)
- **Auth doble capa**: Firebase ≠ registro en la DB. Tras login Firebase → `GET /login` para ver si el usuario existe; si no, completar la ficha. **Si la API falla, NO asumir que no está registrado** (no dejar al usuario en bucle).
- **Subida de vídeo**: es la prueba de competición; no puede perderse. Cada Hit es un pendiente en `filesDir/pending/<clientHitId>/` (vídeo + `meta.json`) que solo se borra cuando el API lo da por publicado; la subida es idempotente por `clientHitId` (ADR 006).
