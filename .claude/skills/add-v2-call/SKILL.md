---
name: add-v2-call
description: Añade una llamada al API v2 en Android (endpoint Retrofit, DTOs, mapper, repositorio y test de contrato con los ejemplos del OpenAPI). Uso: /add-v2-call operationId
---

Llamada v2: $ARGUMENTS (operationId del OpenAPI)

1. **Contrato**: busca la operación en `/Users/joselopez/Documents/Fitboss/repos/hitbosss-api/src/docs/openapi-v2.yaml`
   (`operationId: $ARGUMENTS`): ruta, parámetros, cuerpo, respuestas y esquemas. Resumen y notas en
   `.claude/specs/4.0/02-api-client.md` §2 y §5. Si el OpenAPI y la spec difieren, manda el OpenAPI (anótalo).
2. **Fixtures**: si `app/src/test/resources/openapi-v2/` no tiene sus ejemplos (o el OpenAPI cambió), regénéralos:
   `python3 .claude/tools/openapi_fixtures.py`.
3. **Endpoint** en `data/remote/HitbosssApiV2.kt`: `suspend fun`, rutas relativas sin `/` inicial (la base
   acaba en `v2/`), `@Query` para filtros (CSV para listas: `levels=elite,advanced`), `@Body` con DTO. 204 →
   `Response<Unit>`. Respuestas `oneOf` (p. ej. `createHit` 200) → `JsonObject` y se ramifica en el mapper por `status`.
4. **DTOs** en `data/remote/dto/v2/` (`@Serializable`, sufijo `Dto`): los nombres de campo exactos del JSON; todo
   campo nullable o que pueda faltar → nullable con `= null`; listas con `= emptyList()`; enums del servidor como
   `String` (el mapper los traduce y tolera valores nuevos).
5. **Mapper** `toDomain()` en `data/mapper/`: a los tipos de dominio de `02-api-client.md` §4 (`Weight`, `LoadPart`,
   `Segments`, `Page<T>`). Nunca recalcular en cliente lo que da el servidor (posiciones, HitPoints, niveles, totales).
6. **Repositorio**: método en la interfaz del área (`domain/repository/`) e impl (`data/repository/`):
   `runCatching { api.xxx(...).toDomain() }` → `Result`. El `unit` sale del sistema de medida del usuario. Sin
   `withContext(Dispatchers.IO)`.
7. **Tests** (`app/src/test/.../data/`):
   - Contrato: decodifica **cada** ejemplo de la operación (`<operationId>.<status>*.json`) con el `Json` de la app y
     comprueba el dominio (nulos, listas vacías, variantes).
   - Repositorio con `MockWebServer`: método, ruta y query exactas, cuerpo enviado, y que un 4xx con cuerpo de error
     llega como `Result.failure` con su `errorCode` (usa los ejemplos de error de la misma operación).
8. **Errores**: si la operación tiene un `errorCode` que la app trata aparte (`02-api-client.md` §5) y no está en
   `ApiErrorMessages.kt`, añádelo con su copy (`/add-string`).
9. **R8**: los DTOs en `data.remote.dto.v2` quedan cubiertos por la keep-rule `com.hitbosss.data.remote.dto.**`
   (ADR-004). No los pongas en otro paquete. `assembleRelease` al cerrar fase.
