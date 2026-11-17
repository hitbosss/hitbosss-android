---
name: review
description: Revisa el diff actual de la app Android contra las convenciones del proyecto y, en la rama 4.0, contra el Figma y el contrato v2. Uso: /review
disable-model-invocation: true
---

Revisa los cambios pendientes (`git diff`, `git diff --cached`) de la app Android. En `feature/4.0-android` aplica
además `.claude/specs/4.0/00-decisions.md` (y lo que haría el agente `a4-reviewer`, `.claude/agents/a4-reviewer.md`).

Comprueba, en este orden:

1. **Arquitectura**: pantalla pasiva + `Route` + ViewModel (`StateFlow`, eventos de un solo uso); ViewModel →
   repositorio (use case solo con lógica propia) → API. Sin saltos de capa; navegación solo en los grafos.
2. **Design System**: en la 4.0 solo tokens `HbTheme` y componentes `Hb*`; cero `Color(0x…)`/`TextStyle(...)`
   sueltos. (En pantallas 3.x aún sin migrar, los tokens viejos.)
3. **Figma** (4.0): cada pantalla/componente tocado tiene capturas por estado en claro y oscuro y pasó `/figma-check`.
4. **Datos**: DTOs tolerantes (nullable con defecto, `ignoreUnknownKeys`), `unit` en cada petición, la app no
   calcula lo que da el servidor (puestos, HitPoints, niveles, totales), errores por `errorCode`.
5. **Concurrencia**: nada bloqueante en el hilo principal, `viewModelScope`, sin `GlobalScope`, recursos liberados
   (reproductor, cámara), cancelación de búsquedas.
6. **Errores**: repositorios con `Result`; ninguna excepción de red llega a la UI sin `UiError`.
7. **Localización**: cero texto de usuario hardcodeado; recurso en `values/` y `values-en/` (en la 4.0, en
   `strings_<área>.xml`).
8. **R8/release** (ADR-004): DTO nuevo `@Serializable` en `data.remote.dto.**`; `assembleRelease` al cerrar fase.
9. **Flujos críticos**: auth en dos capas; la subida nunca pierde un vídeo (copia local hasta publicar), `clientHitId`
   intacto.
10. **Accesibilidad**: `contentDescription` en iconos que actúan, área táctil ≥ 48 dp.
11. **Git**: nada de `app/build.gradle.kts`, `google-services.json`, `keystore.properties`, `*.jks` en el índice; si hay
    dependencia nueva, también en `app/build.gradle.kts.example`.

Devuelve una lista priorizada (bloqueante / recomendado / nit) con fichero:línea y la corrección concreta.
