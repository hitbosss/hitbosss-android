# Diseño 4.0 — Subir un Hit

> Fuente: `Scope-ref/Ranking` (Flujos 09, 09B, 10–14), `Scope-ref/Animaciones` (Hit publicado, Live Activity y
> notificación de subida), `Scope-ref/Ajustes/Flujo 05 · Hits pendientes` (destino del flujo 14),
> `Scope-ref/Indice/Área · Ranking`, `Scope-ref/Design System/Buttons` (Ficha · Botón grabar, Ficha · Tab Bar · Subir
> hit) y `Scope-ref/Design System/Notificacions` (Notificación de subida · Android, Ficha · Notificación de subida).
> Leído: `Ranking/Flujo 09 · Subir un Hit` (24 teselas), `Flujo 09B · Subir un Street Hit`, `Flujo 10 · Ajustar el
> peso`, `Flujo 11 · Guardar como registro`, `Flujo 12 · Editar un registro recién guardado`, `Flujo 13 · Convertir un
> registro en Hit`, `Flujo 14 · Hits pendientes`, `Animaciones/Animaciones · Hit publicado · iOS`, `Documentación ·
> Hit publicado`, `Storyboard · Hit publicado`, `Documentación · Live Activity y notificación de subida`,
> `Ajustes/Flujo 05 · Hits pendientes`, `Ajustes/Flujo 07 · Guía para grabar un Hit` (solo para el enlace «Cómo grabar
> tu Hit»), `Indice/Área · Ranking`, las fichas del DS citadas. API: `hitbosss-api/.claude/specs/4.0/02-contract-v2.md`,
> `00-decisions.md`, `sources.md` §B, `src/docs/openapi-v2.yaml`, `HitbosssApi.kt` (v1 que sigue).
> Última revisión: 2026-11-17.
> **Puesta al día (F15.10, 2026-11-29)** con el Figma del 2026-11-28 (`figma-2026-11-28.md` §3g: «Novedades», página
> Ranking · «33 · Live Activity y notificación de subida» y LIBRARY «Notificación de subida» 4 × 8) y con F15.8: la
> notificación pasa a **8 estados** (UPL-NOT). Revisar Hit en modo edición (Perfil · Flujo 12): UPL-09.6. En los
> Flujos 09–14 y 09B el Figma nuevo no cambia textos ni notas.
>
> Medidas en pt del Figma = dp en Android (marco 390 × 844). «≈» = medido sobre la tesela/zoom, no viene en el DS.
> Los textos van como en `text.md` (sin las mayúsculas del estilo); los literales entre comillas son strings.

---

## Resumen

Subir un Hit = registrar un levantamiento **con vídeo** para entrar en el ranking. Un Hit es «registro + vídeo»; un
**registro** es solo el peso (sin vídeo, no entra en el ranking, suma a Progreso).

Recorrido (Flujo 09, 19 pantallas):

1. **Preparar** — desde el FAB «+» del Ranking se abre **Subir Hit** (pantalla completa): ejercicio (hoja «Elige el
   ejercicio»), peso en **Discos** + **Barra** con el teclado numérico del sistema; la tarjeta **Peso total** calcula
   el total, el nivel y la comparación con tu récord **en cada tecla** (Flujo 10). Alternativa: **Guardar como
   registro** (Flujos 11–13). Acceso a **Hits pendientes** si hay alguno (Flujo 14).
2. **Grabar** — guía de dos pasos y **un solo vídeo continuo**: primero el **pesaje** (discos y barra de cerca),
   después el **levantamiento**. El usuario marca el cambio de paso con el **Botón grabar** («Pasar al levantamiento»).
3. **Revisar y publicar** — revisión del vídeo: marcar a mano el **inicio del levantamiento** (±1 s) y recortar.
   «Publicar Hit» vuelve **al momento** al Ranking; la subida sigue en segundo plano (notificación de progreso del
   sistema; en Android 16, Live Update con chip en la barra de estado).
4. **Fuera de la app** — la notificación sigue en la pantalla de bloqueo; al terminar confirma con el puesto.
5. **Hit publicado** — modal de celebración (animación de 3,0 s con contador, golpe y resplandor) sobre la pantalla en
   la que estés, o al tocar «Ver Hit» en la notificación.
6. **Errores** — sin permiso de cámara, sin conexión (pausa y sigue sola), fallo (queda en Hits pendientes), cancelar
   (queda en Hits pendientes). Regla de producto: **«Ningún Hit se pierde»**.

**Street Hit** (Flujo 09B, calistenia: peso corporal + lastre) está dibujado sin marca de «después», pero el plan del
rediseño lo deja **para después de la 4.0** («Ranking · Después: … StreetHit», `sources.md` §A) y el API v2 no tiene
sus ejercicios ni los tipos de carga `bodyweight`/`ballast` (P11). Se documenta para cuando entre; ver Preguntas P1.

```mermaid
flowchart TD
  RK[Ranking · FAB +] --> S[UPL-09.1 Subir Hit]
  S -->|tap ejercicio| EX[UPL-09.2 Elige el ejercicio] --> S
  S -->|tap Discos/Barra| KB[UPL-10.1–10.5 Teclado] --> S
  S -->|tap i| HELP[UPL-10.A2 Cómo se calcula el peso] --> S
  S -->|Hits pendientes| PEND[UPL-14.2 Hits pendientes]
  PEND -->|atrás| S
  S -->|Guardar como registro| RG[UPL-11.1 Registro guardado]
  RG -->|Editar| ER[UPL-12.1 Editar registro] -->|Guardar cambios| S2[UPL-12.2 Subir Hit + Snackbar]
  RG -->|Convertir en Hit| S3[UPL-13.1 Subir Hit precargado]
  RG -->|Ver en mi progreso| PRG[Progreso]
  S -->|Grabar Hit| PERM{¿Cámara?}
  PERM -->|denegado| A1[UPL-09.A1 Necesitamos tu cámara]
  PERM -->|concedido| G[UPL-09.3 Graba tu Hit]
  G -->|Entendido| RD[Cámara en espera · F15.21] -->|Empezar grabación| P1[UPL-09.4 Paso 1 · Discos y barra]
  P1 -->|Pasar al levantamiento| P2[UPL-09.5 Paso 2 · Levantamiento]
  P2 -->|Terminar grabación| RV[UPL-09.6 Revisar Hit]
  RV -->|Publicar Hit| BG[UPL-09.7 Ranking + subida en 2.º plano]
  BG --> NT[UPL-NOT notificación]
  BG -->|publicado, app delante| HP[UPL-09.9 Hit publicado]
  NT -->|Ver Hit| HP
  BG -->|cancelar / error| PEND
  HP -->|Ver mi Hit en el ranking| RK2[UPL-09.10 Ranking actualizado]
  HP -->|Compartir| SH[Compartir Hit · profile.md]
```

---

## Inventario

| Id | Pantalla | PDF · teselas | Estados dibujados |
|---|---|---|---|
| UPL-09.0 | Ranking (punto de partida, FAB «+») | Flujo 09 · r0c0, r1c0 | Happy path (lo documenta `ranking.md`) |
| UPL-09.1 | Subir Hit | Flujo 09 · r0c1, r1c1 (x≈1030) | Happy path |
| UPL-09.2 | Hoja «Elige el ejercicio» | Flujo 09 · r0c1, r1c1 (x≈1460); Flujo 09B · r0c0, r1c0 | Happy path |
| UPL-09.3 | Graba tu Hit (guía antes de grabar) | Flujo 09 · r0c2, r1c2 (x≈2050) | Happy path |
| UPL-09.4 | Grabando · Paso 1 Discos y barra | Flujo 09 · r0c3, r1c3 (x≈2560) | Happy path |
| UPL-09.5 | Grabando · Paso 2 Levantamiento | Flujo 09 · r0c3, r1c3 (x≈3070) | Happy path |
| UPL-09.6 | Revisar Hit | Flujo 09 · r0c4, r1c4 (x≈3580) | Happy path |
| UPL-09.7 | Ranking con la subida en curso | Flujo 09 · r0c4, r1c4 (x≈4090) | Cargando (65 %) |
| UPL-09.8 | Seguir navegando (visor de un Hit) + cortina con la notificación | Flujo 09 · r0c5, r1c5 | Happy path (90 %), cortina 65 % |
| UPL-09.9 | Modal «Hit publicado» | Flujo 09 · r0c6, r1c6 (x≈5620); r0c8, r1c8 (x≈7660) | Happy path |
| UPL-09.10 | Ranking tras publicar | Flujo 09 · r0c6–r0c7, r1c7 | Happy path |
| UPL-09.11 | Pantalla de bloqueo · subiendo | Flujo 09 · r0c7, r1c7 (x≈6640) | Cargando |
| UPL-09.12 | Pantalla de bloqueo · Hit publicado | Flujo 09 · r0c8, r1c8 (x≈7150) | Happy path |
| UPL-09.A1 | Permiso de cámara | Flujo 09 · r0c9, r1c9 (x≈8170) | Error |
| UPL-09.A2 | Subida en pausa sin conexión | Flujo 09 · r0c9–r0c10, r1c10 | Error |
| UPL-09.A3 | No se pudo subir (aviso emergente) | Flujo 09 · r0c10, r1c10 (x≈9190) | Error |
| UPL-09.A4 | Subida cancelada (aviso emergente) | Flujo 09 · r0c11, r1c11 | Error |
| UPL-NOT.1–8 | Notificación de subida (Subiendo, Sin conexión, Publicado, Cancelada, Error; **nuevos** Preparando, Varios Hits, Detenida) | DS/Notificacions · Notificación de subida · Android; Animaciones/Documentación · Live Activity…; Figma 2026-11-28: Ranking · «33 · Live Activity…» y LIBRARY 11 | 8 estados × contraída/expandida/chip/alternativa (4 × 8) |
| UPL-09B.1 | Subir Hit · Street Hit (peso corporal + lastre) | Flujo 09B · r0c1, r1c1 | Happy path |
| UPL-09B.2 | Street Hit con lastre 0 | Flujo 09B · r0c1–r0c2, r1c1 | Happy path |
| UPL-10.1 | Subir Hit · foco en Discos + teclado | Flujo 10 · r0c1, r1c1 (x≈1030) | Happy path |
| UPL-10.2 | Escribiendo Discos (170) | Flujo 10 · r0c1–r0c2, r1c1 (x≈1540) | Happy path |
| UPL-10.3 | Foco en Barra | Flujo 10 · r0c2, r1c2 (x≈2050) | Happy path |
| UPL-10.4 | Escribiendo Barra (15) | Flujo 10 · r0c2–r0c3 (x≈2560) | Happy path |
| UPL-10.5 | Teclado cerrado (redondeo) | Flujo 10 · r0c3, r1c3 (x≈3070) | Happy path |
| UPL-10.A1 | Error: discos vacíos | Flujo 10 · r0c4, r1c4 (x≈3580) | Error |
| UPL-10.A2 | Hoja «Cómo se calcula el peso» | Flujo 10 · r0c4–r0c5, r1c4–r1c5 (x≈4090) | Happy path |
| UPL-10.C1–C6 | Casos de la tarjeta Peso total | Flujo 10 · r1c0–r1c3 (y≈1326–1650) | 6 variantes |
| UPL-11.1 | Hoja «Registro guardado» | Flujo 11 · r0c1, r1c1 | Happy path |
| UPL-12.1 | Hoja «Editar registro» | Flujo 12 · r0c1, r1c1 (x≈1030) | Happy path |
| UPL-12.2 | Subir Hit con Snackbar «Registro actualizado» | Flujo 12 · r0c1–r0c2, r1c1 (x≈1540) | Happy path |
| UPL-13.1 | Subir Hit precargado desde un registro | Flujo 13 · r0c1, r1c1 | Happy path |
| UPL-14.1 | Enlace «Hits pendientes» en Subir Hit | Flujo 14 · r0c0, r1c0 | Happy path |
| UPL-14.2 | Hits pendientes (lista) | Flujo 14 · r0c1; Ajustes/Flujo 05 · r0c1 | Happy path |
| UPL-14.3 | Reproducir un Hit pendiente | Ajustes/Flujo 05 · r0c1–r0c2 | Happy path |
| UPL-14.4 | Confirmar borrado | Ajustes/Flujo 05 · r0c2 | Confirmación |
| UPL-14.5 | Sin Hits pendientes | Ajustes/Flujo 05 · r0c2–r0c3 | Vacío |
| ANI-HP | Animación «Hit publicado» (12 fotogramas + 2 de Street Hit) | Animaciones/Storyboard · Hit publicado; Documentación · Hit publicado; Animaciones · Hit publicado · iOS | — |

**Total documentado: 45 ids de pantalla/estado** (sin contar UPL-09.0, que es de `ranking.md`): Flujo 09 16 ids
(18 marcos: 09.8 y 09.9 tienen dos cada uno) · notificación 5 estados (8 desde el Figma del 2026-11-28) · 09B 2 · Flujo 10 7 ids (8 marcos con el
inicial, que es UPL-09.1) + 6 casos de tarjeta · 11 1 · 12 2 · 13 1 · 14/Ajustes 05 5 · **+ la animación ANI-HP**.
`UPL-14.2–14.5` son las mismas pantallas que `SET-05.x` de `settings.md`: aquí se especifica su comportamiento de
subida; si las dos specs difieren, manda esta en lo relativo a subir/borrar.

---

## Componentes propios del área

Los genéricos (Button, Header, Sheet Header, Option Row, Text Field, Snackbar, Dialog, FAB, **Botón grabar**,
notificación de subida) están en `ds-actions.md`, `ds-forms.md`, `ds-navigation-feedback.md`. Estos son del área (no
hay ficha en el DS); nombre Compose propuesto entre paréntesis.

### Tarjeta «Peso total» (`HbTotalWeightCard`)
- Tarjeta oscura (fondo casi negro) 358 × 220 (192 sin tag), radio 24 (`radius/xl`), borde `border/default` de 1 por
  dentro (F15.30, .fig), foto a la derecha: **barra con disco** en pesas; en
  Street Hit, **disco con cadena (lastre)** con luz roja (Flujo 09B). La foto la decide el tipo de ejercicio.
- Arriba a la izquierda «Peso total» (etiqueta pequeña, gris claro, mayúsculas por estilo). Arriba a la derecha el
  **tag de nivel** (píldora negra, texto blanco, p. ej. «Élite», «Avanzado»).
- Cifra enorme (Display/2XL, blanca) + unidad «KG» (Title/L, gris claro) pegada a la cifra (8 de separación,
  en la misma `Row`; el ancho sigue al número).
- Abajo a la izquierda el **tag de comparación** (rojo de marca, texto blanco, mayúsculas por estilo).
- Variantes (Flujo 10 «Casos de la tarjeta del peso · el tag cambia según tu récord», r1c0–r1c3):

  | Caso | Ejemplo | Tag (literal) | Regla del Figma |
  |---|---|---|---|
  | C1 Superas tu mejor Hit | 180 KG · Élite | «Superas tu récord · +7,5 kg» | «Superas tu récord (tu mejor Hit en este ejercicio) y cuánto.» |
  | C2 Igualas tu mejor Hit | 172,5 KG · Élite | «Igualas tu récord» | «Mismo peso que tu récord.» |
  | C3 Por debajo | 170 KG · Élite | «No superas tu récord · −2,5 kg» | «Por debajo de tu récord. Mismo tag rojo de marca que el resto: el rojo es el color del tag, no significa error (los errores son rojo-anaranjado con icono).» |
  | C4 Primer Hit | 180 KG · Élite | «Tu primer Hit» | «No hay récord con el que comparar.» |
  | C5 Subes de nivel | 190 KG · Élite | «Subes de nivel · +17,5 kg» | «El tag anuncia el cambio y el nivel nuevo se ve arriba a la derecha. Desarrollo puede añadir un destello al cambiar de nivel.» |
  | C6 Bajas de nivel | 160 KG · Avanzado | «Bajas de nivel · −12,5 kg» | «Por debajo del mínimo de tu nivel actual: el tag lo avisa y el nivel de arriba muestra el que corresponde a este peso (Avanzado). Mismo rojo de marca: es información, no un error.» |

  El signo menos es «−» (U+2212). La diferencia se calcula siempre contra el récord (172,5 kg en los ejemplos).
  Orden de prioridad de los tags: no lo dice el Figma (Preguntas P6). Propuesta: sin récord → C4; nivel nuevo >
  nivel del récord → C5; nivel nuevo < nivel del récord → C6; si no, C1/C2/C3 según la diferencia.
- **Estado error** (UPL-10.A1): sin tag de nivel ni de comparación; la cifra muestra el total que haya (p. ej. «20»).

### Desglose del peso (`HbWeightBreakdown` + `HbWeightTile`)
- Tarjeta blanca con borde gris claro, radio 24, 358 × 214 (1 + 16 de margen, 8 entre filas; F15.30, .fig). Cabecera
  de 20 «Desglose del peso» (izquierda, gris oscuro, mayúsculas) + icono **(i)** de 20 relleno gris oscuro a la
  derecha (zona de 48; abre UPL-10.A2).
- Dos tiles gris claro (147 × 152, radio 16; cifra Figure/XL/ExtraBold) con «+» (Figure/L) entre ellos: imagen arriba (discos rojos apilados / barra
  olímpica; en Street Hit silueta de persona / disco con cadena), valor grande + «KG», etiqueta abajo («Discos»,
  «Barra»; Street Hit «Peso corporal», «Lastre»).
- **Foco** (UPL-10.1, 10.3): borde **azul** de 2 alrededor del tile y el valor **seleccionado** (fondo de selección
  rosado detrás del número) para que la primera tecla lo sustituya; cursor rojo al escribir (UPL-10.2).
- **Error** (UPL-10.A1): borde rojo-anaranjado (token de error) en el tile «Discos» + línea bajo la tarjeta con icono
  (!) y «Añade el peso de los discos» en color de error.
- Cada tile es un `BasicTextField` numérico (no un `OutlinedTextField`): se toca el tile entero.

### Fila de ejercicio de la hoja (`HbExerciseOptionRow`)
- Fila ≈ 358 × 56 (separación 8), radio ≈ 8, fondo gris claro; nombre (negrita, mayúsculas por estilo) + disciplina debajo
  («Powerhit», «Crosshit», «Streethit», gris, pequeño). Seleccionada: fondo negro, textos blancos, check blanco a la
  derecha. Es el «Option Row»/«Exercise Selector» del DS si encaja (ver `ds-forms.md`).

### HUD de grabación (`HbRecordingHud`)
- Ver UPL-09.4/09.5: píldora de tiempo, píldora del paso, barra de progreso de dos tramos, rejilla 3×3, marco rojo.

### Línea de tiempo de revisión (`HbTrimTimeline`)
- Ver UPL-09.6: tira de miniaturas con asas de recorte y marcador rojo del inicio del levantamiento.

### Modal «Hit publicado» (`HbHitPublishedModal`)
- Ver UPL-09.9 y ANI-HP.

---

## UPL-09.1 — Subir Hit

- **Referencia**: Flujo 09 · r0c1 + r1c1, marco x 1030–1420, y 264–1108 pt (zoom: `1030 264 390 430` y `1030 690
  390 420`).
- **Estructura** (de arriba abajo, márgenes laterales 16):
  1. Status bar.
  2. Header de pantalla modal: icono **× (cerrar)** a la izquierda + título «Subir Hit» (≈ 22 pt condensada, y ≈ 66).
     Sin acciones a la derecha.
  3. **Selector de ejercicio** (y ≈ 116): nombre del ejercicio en grande (≈ 32 pt condensada, negro) + chevron ▾.
     Toda la fila es tocable → UPL-09.2.
  4. Enlace «Cómo grabar tu Hit» (y ≈ 150): icono ▷ (play en contorno) + texto subrayado, mayúsculas por estilo.
  5. `HbTotalWeightCard` (y 176–396).
  6. `HbWeightBreakdown` (y 408–622).
  7. Aviso de pendientes (y ≈ 666, centrado): icono de historial (reloj con flecha) + «Tienes {n} Hits sin subir en»
     + enlace «Hits pendientes» (rojo de marca, negrita, subrayado). **Solo si n > 0** (si no, no ocupa sitio).
  8. Button primario full width «Grabar Hit» (y 692–736, alto 44): icono de cámara de vídeo a la izquierda del texto y
     flecha → a la derecha.
  9. Enlace «Guardar como registro» (y ≈ 758, centrado, negrita subrayada, negro). «Enlace de texto bajo el botón
     principal. No compite con «Grabar Hit».»
  10. Texto de ayuda (y ≈ 788–805, centrado, gris, ≈ 13 pt): «Un registro suma a tus métricas. Para entrar en el
      ranking, sube un Hit (registro + vídeo).»
  - Sin tab bar (es una pantalla a pantalla completa por encima del shell). Con el teclado abierto el contenido se
    desplaza: arriba queda el header y la tarjeta Peso total (UPL-10.1).
- **Textos**: «Subir Hit»; nombre de ejercicio (strings de ejercicio compartidos con Ranking); «Cómo grabar tu Hit»;
  «Peso total»; nivel («Élite»…); `{total}` + «KG»/«LBS»; tags de C1–C6; «Desglose del peso»; «Discos»; «Barra»;
  «+»; «Tienes {n} Hits sin subir en» + «Hits pendientes» (plural; singular no dibujado: propuesta «Tienes 1 Hit sin
  subir en»); «Grabar Hit»; «Guardar como registro»; «Un registro suma a tus métricas. Para entrar en el ranking, sube
  un Hit (registro + vídeo).»
- **Estados**:
  - Cargando: no dibujado. Propuesta: valores por defecto visibles al instante y se rellenan al llegar
    `last-load`; tag y nivel aparecen cuando haya récord/perfil.
  - Error de validación: UPL-10.A1. Sin conexión al abrir: no dibujado (se puede grabar igualmente; ver Preguntas).
- **Interacción y navegación**:
  - Se abre desde el **FAB «+»** del Ranking («Punto de partida: el botón + flotante abre Subir Hit.»). En Android es
    el FAB; en iOS la pestaña prominente (Ficha · Tab Bar · Subir hit: «Sustituye al FAB de Android»). Transición:
    pantalla completa modal (no dibujada; propuesta: deslizar desde abajo).
  - Ejercicio inicial: el del Ranking activo (el Figma pasa de Ranking «Sentadilla» a Subir Hit «Sentadilla»).
  - × cierra y vuelve a donde estaba (descarta lo escrito; no hay confirmación dibujada).
  - Tap en el ejercicio → UPL-09.2. Tap en un tile → foco + teclado (UPL-10). Tap en (i) → UPL-10.A2.
  - «Hits pendientes» → UPL-14.2 («Mismo destino (deep link) que la fila «Hits pendientes» de Ajustes. Al volver, se
    regresa a Subir Hit.»).
  - «Grabar Hit» (deshabilitado si hay error): comprueba permiso de cámara → UPL-09.3 o UPL-09.A1.
  - «Guardar como registro» → guarda al instante → UPL-11.1.
  - «Cómo grabar tu Hit» → destino no dibujado (Preguntas P22).
- **Datos**:
  - Valores iniciales: `GET /api/v2/me/last-load/{exercise}?unit=` → `load` (`bar`, `plates`) del último Hit publicado
    («Se abre con los valores de tu último Hit: 160 + 20 = 180 KG.»). `load: null` → Barra 20 (kg) y Discos vacío/0
    (Preguntas P14). Se repite al cambiar de ejercicio. Desde «Convertir en Hit» (UPL-13.1) no se llama: se usan los
    del registro.
  - `unit` = `measurement_system` del usuario (`metric`/`imperial`); la unidad pintada es «KG» o «LBS».
  - Récord para el tag: Preguntas P5. Opción A «tu mejor Hit» = `GET /api/v2/users/{miId}` → `bests[]` (el del
    ejercicio, `total`). Opción B «Hits y registros» = `GET /api/v2/users/{miId}/progress` → `items[].current.total`.
  - Nivel del total escrito: **no hay endpoint** (Huecos H3). Se calcula en la app con los umbrales de kg por
    ejercicio y género (`getLevels.js` del backend) y el `gender` del perfil (`GET /api/v2/users/{miId}`).
  - Aviso de pendientes: **local** (número de Hits en el almacén local en estado fallido/cancelado/sin subir).
- **Notas del Figma**:
  - Qué ocurre: «Eliges ejercicio y escribes el peso de discos y barra. El total, el nivel y la comparación con tu
    récord se actualizan al momento.»
  - Diseño (Flujo 11): «Enlace de texto bajo el botón principal. No compite con «Grabar Hit». El texto de ayuda
    recuerda que un registro no entra en el ranking.»
  - Diseño (Flujo 09B): «El tipo de ejercicio (barra o Street Hit) decide qué bloques de peso se muestran.»
- **Android**: FAB en vez de pestaña prominente. Teclado del sistema numérico (`KeyboardType.Decimal`): el Figma
  dibuja el de Android (filas 1 2 3 − / 4 5 6 ␣ / 7 8 9 ⌫ / , 0 . acción).

## UPL-09.2 — Hoja «Elige el ejercicio»

- **Referencia**: Flujo 09 · r0c1/r1c1, x 1460–1850; Flujo 09B · r0c0/r1c0 (con Dominada seleccionada).
- **Estructura**: bottom sheet sobre Subir Hit (velo gris; se ve el header «Subir Hit» atenuado), asa arriba, Sheet
  Header: título «Elige el ejercicio» (izquierda, negrita, mayúsculas) + enlace «Cerrar» (derecha, subrayado). Lista de
  `HbExerciseOptionRow` (≈ 358 × 56, separación 8, márgenes 16). La hoja empieza en y ≈ 102 del marco y llega abajo;
  la lista hace scroll si no cabe (zoom: `1460 264 390 846`).
- **Textos** (orden exacto): «Sentadilla»/«Powerhit», «Press banca»/«Powerhit» (la app: «Press de banca», punto 11), «Peso muerto»/«Powerhit», «Peso
  muerto sumo»/«Powerhit», «Snatch»/«Crosshit», «Clean»/«Crosshit», «Clean & Jerk»/«Crosshit», «Dominada»/«Streethit»,
  «Muscle-up»/«Streethit», «Fondo»/«Streethit». Cabecera «Elige el ejercicio», «Cerrar».
- **Estados**: el seleccionado en negro con check.
- **Interacción**: tap en una fila → selecciona, cierra la hoja y Subir Hit cambia de ejercicio («Al tocar el
  ejercicio se abre una hoja con la lista, para cambiar de ejercicio sin salir de Subir Hit.»), vuelve a pedir
  `last-load` y recalcula tag/nivel. Elegir un Streethit → versión calistenia (UPL-09B.1). «Cerrar», arrastrar abajo o
  atrás → cierra sin cambios.
- **Datos**: lista fija en la app (mismos `exercise` de API: `squat`, `benchpress`, `deadlift`, `sumoDeadlift`,
  `snatch`, `clean`, `cleanAndJerk`; deporte `powerlifting` = «Powerhit», `crossfit` = «Crosshit»). Streethit no existe
  en el API (Preguntas P1: propuesta, ocultar las tres filas en la 4.0).
- **Android**: `ModalBottomSheet` con el Sheet Header del DS.

## UPL-09.3 — Graba tu Hit (guía)

- **Referencia**: Flujo 09 · r0c2/r1c2, x 2050–2440.
- **Estructura** (fondo oscuro con foto de discos difuminada; ver Preguntas P19 sobre si es la cámara):
  1. Status bar clara sobre oscuro.
  2. Flecha ← (blanca) arriba a la izquierda.
  3. Título «Graba tu Hit» (≈ 44 pt condensada, blanco).
  4. Línea con icono de cámara de vídeo rojo + «La grabación no se detiene entre un paso y otro.» (blanco, ≈ 17 pt).
  5. Dos tarjetas de paso (fondo gris muy oscuro, radio ≈ 20, ≈ 358 × 150) unidas por una línea vertical fina:
     miniatura a la izquierda (≈ 72 × 128, radio 8; paso 1 discos en la barra, paso 2 levantamiento), tag rojo
     «Paso 1»/«Paso 2», título («Discos y barra»/«Levantamiento», condensada blanca ≈ 24 pt) y descripción (gris
     claro ≈ 14 pt).
  6. Abajo, centrado: **Botón grabar** en estado «Antes de empezar» (anillo blanco ≈ 77 de diámetro con círculo rojo
     dentro) + etiqueta «Empezar grabación» (blanca, mayúsculas, y ≈ 800).
- **Textos**: «Graba tu Hit»; «La grabación no se detiene entre un paso y otro.»; «Paso 1»; «Discos y barra»;
  «Enseña de cerca cada disco y la barra para que se lea su peso.»; «Paso 2»; «Levantamiento»; «Aléjate para que se
  vea el levantamiento completo, de pies a barra.»; «Empezar grabación».
- **Interacción**: tap en el botón → empieza a grabar (UPL-09.4). ← → vuelve a Subir Hit.
- **Datos**: local. Al pulsar se genera el `clientHitId` (UUID, `[A-Za-z0-9_-]{1,64}`) y se guarda la fecha de inicio
  (`performedAt`, Unix s).
- **Notas del Figma**: «Se abre la cámara con una guía de los dos pasos que se van a grabar: primero el pesaje y
  después el levantamiento.»
- **Android**: los permisos se piden aquí, no al arrancar la app (Desarrollo, UPL-09.A1).

## UPL-09.4 — Grabando · Paso 1 Discos y barra

- **Referencia**: Flujo 09 · r0c3/r1c3, x 2560–2950 (zoom de los dos pasos: `2580 264 800 846`).
- **Estructura** (cámara a pantalla completa):
  - **Marco rojo**: borde fino rojo de marca + resplandor interior rojo en los bordes (indica que graba).
  - **Rejilla 3×3** (líneas blancas finas, ≈ 30 % de opacidad) a todo el marco.
  - Arriba: ← a la izquierda; **píldora de tiempo** centrada (fondo negro translúcido, punto rojo + «00:09», cifras
    tabulares); icono **cambiar cámara** a la derecha.
  - Bajo ella, **píldora de paso** centrada (negro translúcido, texto blanco condensado): «Grabando discos y barra ·
    180 KG» (= `Grabando discos y barra · {total} {UNIDAD}`).
  - Abajo: degradado oscuro; **barra de progreso de dos tramos** (ancho ≈ 342, 3 de alto, hueco entre tramos):
    tramo 1 **rojo** (activo), tramo 2 gris oscuro. Debajo, **Botón grabar** en estado «Discos y barra» (anillo
    blanco, icono de levantador rojo dentro) + etiqueta «Pasar al levantamiento».
- **Textos**: «{mm}:{ss}»; «Grabando discos y barra · {total} {unidad}»; «Pasar al levantamiento».
- **Interacción**: tap en el botón → marca dónde empieza el ejercicio («Inicio» = segundo actual del vídeo, B55) y pasa a
  UPL-09.5 **sin cortar la grabación**. Cambiar cámara: ver Preguntas P19. ←: no dibujado (Preguntas P16).
- **Datos**: local (tiempo transcurrido).
- **Notas del Figma**: Qué ocurre «Se graba el pesaje: discos de los dos lados y la barra.» · Producto «Un solo vídeo:
  primero el pesaje y después el levantamiento. Así cualquiera puede comprobar el peso del Hit.»

## UPL-09.5 — Grabando · Paso 2 Levantamiento

- **Referencia**: Flujo 09 · r0c3/r1c3, x 3070–3460.
- **Estructura**: igual que UPL-09.4 con: píldora «00:21»; píldora de paso «Grabando levantamiento»; barra de dos
  tramos con tramo 1 **blanco** (hecho) y tramo 2 **rojo** (activo); Botón grabar en estado «Levantamiento» (anillo
  blanco, cuadrado rojo redondeado dentro) + «Terminar grabación».
- **Textos**: «Grabando levantamiento»; «Terminar grabación».
- **Interacción**: tap → para la grabación → UPL-09.6 («Tap · termina la grabación»).
- **Notas del Figma**: «Se graba el levantamiento en el mismo vídeo.»
- **Límites**: el Figma no dibuja duración máxima ni aviso. Hoy la app corta a 2:30 (`MAX_SECONDS = 150`, igual que
  iOS 3.x) y el servidor rechaza > 200 MB (`PAYLOAD_TOO_LARGE`, D10). Preguntas P17.

## UPL-09.6 — Revisar Hit

- **Referencia**: Flujo 09 · r0c4/r1c4, x 3580–3970 (zoom: `3580 264 390 846`).
- **Estructura**:
  1. Header: ← + «Revisar Hit».
  2. **Previsualización** (≈ 278 × 496, radio ≈ 16, centrada, y 96–592): el vídeo con la misma capa que el visor de
     Hits: arriba «Powerhit» (pequeño), «Sentadilla» (≈ 34 pt condensada blanca), «180 KG»; ▷ en el centro; columna
     derecha de acciones: **«Peso»** (icono de discos con lupa, activo) y, atenuados, compartir y bandera; abajo
     «0:00 / 0:34» y la barra de progreso del vídeo.
  3. Fila de ajuste (y ≈ 609–637): botón contorno «−1s» · bloque centrado «Inicio» (etiqueta) + «0:14» (≈ 22 pt
     condensada) · botón contorno «+1s».
  4. **Línea de tiempo** (16–374, y 654–718, fondo negro radio ≈ 12): tira de miniaturas; ventana de recorte con marco
     blanco y asas «|» en los extremos (lo de fuera, atenuado); **marcador rojo** vertical con punto arriba = inicio
     del levantamiento.
  5. Button primario full width «Publicar Hit» (y ≈ 768–811).
- **Textos**: «Revisar Hit»; «Powerhit»; «Sentadilla»; «180 KG»; «Peso»; «{m}:{ss} / {m}:{ss}»; «−1s»; «Inicio»;
  «{m}:{ss}»; «+1s»; «Publicar Hit».
- **Interacción**:
  - «Antes de publicar se revisa el vídeo: se puede marcar el inicio del levantamiento a mano y recortar.» Si todo está
    bien, se publica sin tocar nada (confirmado por diseño, B55).
  - Marcador rojo (arrastrar) y «−1s»/«+1s» mueven **Inicio** (`liftStart`). Valor inicial: el segundo en que se pulsó
    «Pasar al levantamiento».
  - Asas de recorte: inicio y fin del vídeo final.
  - ▷ reproduce/pausa. «Peso»: no dibujado (propuesta: como «Comprobar peso» del visor, RNK-07.2: desglose + vídeo local **entero
    dentro del recorte**, aún sin exportar, con `ClippingConfiguration` de Media3; B55).
  - «Publicar Hit» → copia local + subida en segundo plano → **vuelve al Ranking al momento** (UPL-09.7). Se cierran
    Subir Hit, la cámara y la revisión (no quedan en la pila).
  - ←: no dibujado (Preguntas P16).
- **Datos** (todo local hasta Publicar). Segmentos que se envían (segundos **del vídeo ya recortado**, decimales
  permitidos, `0 ≤ weighInStart ≤ weighInEnd ≤ liftStart ≤ durationSeconds`, API §3 paso 6):
  - `weighInStart` = 0 (el pesaje empieza al principio del vídeo recortado).
  - `liftStart` = marcador «Inicio» − inicio del recorte.
  - `weighInEnd` = `liftStart` (un solo marcador: lo anterior al ejercicio es el pesaje; B55).
  - Las asas no cruzan el marcador: inicio del recorte < «Inicio» ≤ fin del recorte − 1 s (B42).
- **Android**: Media3 ExoPlayer para la previsualización; miniaturas con `MediaMetadataRetriever` (se reutiliza
  `EditVideoViewModel.generateFrames`).
- **Modo edición** (Figma 2026-11-28, Perfil · Flujo 12; F15.3, `EditHitStartRoute`): la misma pantalla sobre un Hit
  **publicado** desde «Editar inicio» del «Menú · Hit», con el inicio actual marcado y el botón **«Guardar cambios»**
  en lugar de «Publicar Hit». Solo se guarda el segundo de inicio (`PATCH /v2/hits/{id}` `{segments}`) y se vuelve
  con el Toast «Inicio del Hit guardado» (`profile.md` PRF-N12).

## UPL-09.7 — Ranking con la subida en curso

- **Referencia**: Flujo 09 · r0c4/r1c4, x 4090–4480 (estado «Cargando»).
- **Estructura**: el Ranking normal + **chip en la barra de estado** junto a la hora: píldora roja con el icono S de
  HitBosss + «65 %».
- **Interacción**: «Vuelves al ranking al momento; el chip de la barra de estado enseña el progreso.» El usuario sigue
  usando la app (UPL-09.8).
- **Android**: el chip es el de la **Live Update de Android 16** (notificación promocionada; ficha DS: «En Android 16
  es una Live Update: además aparece el chip en la barra de estado»). Lo pinta el sistema, no la app. En Android 8–15
  no hay chip: solo el icono de la notificación en la barra de estado (Preguntas P25). **D6 → F15.12** (Live Update).
- **Superado por F15.23 (José 2026-11-30)**: la app ya **no** pinta su chip (`HbUploadChip`/`UploadChipOverlay` de
  F5.6, borrados). Se dibujaba en la franja de la barra de estado, pero el sistema pinta sus iconos **encima** de la
  ventana de la app: el icono «S» de la notificación de la subida (y los demás) quedaba superpuesto al chip. El progreso
  queda en la notificación (UPL-NOT) y, en Android 16, en el chip de la Live Update que pinta el sistema. Toasts, modal
  «Hit publicado» y Hits pendientes, igual. Responde a la pregunta 25: basta con la notificación.

## UPL-09.8 — Seguir navegando + cortina

- **Referencia**: Flujo 09 · r0c5/r1c5. Izquierda: visor de un Hit ajeno con chip «90 %» (en Android, sin chip de la
  app: superado por F15.23, José 2026-11-30; ver UPL-09.7). Derecha: cortina bajada.
- **Interacción**: «Mientras el Hit se sube en segundo plano, el usuario sigue usando la app con normalidad, por
  ejemplo viendo otros Hits.» · «Al bajar la cortina: ejercicio, peso, progreso y Cancelar.» → UPL-NOT.1 expandida.

## UPL-NOT — Notificación de subida (Android)

> **Al día con el Figma del 2026-11-28 y F15.8** (8 estados). La versión de 5 estados de 2026-11-17 queda abajo como
> histórico («Antes de F15.8»).

- **Referencia**: DS/Notificacions · Notificación de subida · Android (r0c0); Ficha · Notificación de subida;
  Animaciones · Documentación · Live Activity y notificación de subida (r1c0, r2c0); Flujo 09 r0c5, r0c7, r0c8,
  r0c10, r0c11. **Figma 2026-11-28**: «Novedades» petición 11, página Ranking · «33 · Live Activity y notificación de
  subida» (columna Android) y LIBRARY 11 · Notifications («Ejes de variante: Formato (4) · Estado (8). El chip solo
  existe con la subida en curso.»).
- **Regla del DS**: «Notificación de progreso de Android para la subida del Hit en segundo plano. La dibuja el sistema
  con Roboto y sus formas; de HitBosss solo van el icono y el color de acento.» «El estado también va en texto, no
  solo en el progreso.» Plantillas estándar de `NotificationCompat`: **sin `RemoteViews`**.
- **Formatos (4)**: Contraída, Expandida, **Chip barra de estado** («El chip solo existe mientras la subida está en
  curso.»; Live Update de Android 16) y **Alternativa a Live Activity** («La misma barra dentro de la app, para
  teléfonos cuyo sistema no admite la actividad en directo.»: barra de 36 dp «Subiendo Hit…» con progreso de 4 dp y
  luego «100 %»; solo Subiendo y Hit publicado).
- **Estados** (cabecera del sistema «HitBosss · ahora»; icono pequeño = S de HitBosss con el acento, salvo Error):

  | Id | Estado | Título | Texto | Progreso | Acción (expandida) | Toque | Canal (sonido) |
  |---|---|---|---|---|---|---|---|
  | UPL-NOT.6 | **Preparando** (nuevo) | «Sentadilla · 180 kg» | «Preparando tu vídeo» | barra a 0 % | «Cancelar» | la app | progreso (silencio) |
  | UPL-NOT.1 | Subiendo | «Sentadilla · 180 kg» | «Subiendo tu Hit · 65 %» | barra determinada, rojo de marca | «Cancelar» | la app | progreso |
  | UPL-NOT.7 | **Varios Hits** (nuevo) | «Subiendo 2 Hits» | «1 de 2 · 40 %» | barra del Hit en curso | «Ver» | la app | progreso |
  | UPL-NOT.2 | Sin conexión | «Sentadilla · 180 kg» | «Esperando conexión · 65 %» | barra **gris**, congelada | «Cancelar» | la app | progreso |
  | UPL-NOT.8 | **Detenida** (nuevo) | «Subida detenida» | «Abre HitBosss para continuar» | — | «Abrir» | la app (reanuda) | progreso |
  | UPL-NOT.3 | Hit publicado | «Hit publicado · Puesto #9» (sin puesto: «Hit publicado») | «Sentadilla · 180 kg» | — | «Ver Hit» | el Hit | **alertas (suena)** |
  | UPL-NOT.4 | Cancelada | «Subida cancelada» | «Tu Hit está en Hits pendientes» | — | «Ver» (Android) | Hits pendientes | progreso (silencio) |
  | UPL-NOT.5 | Error | «No se pudo subir tu Hit» | «Lo tienes en Hits pendientes» | — | «Ver» (Android) | Hits pendientes | **alertas (suena)** |

  Formato: `{Ejercicio} · {total} {unidad}`; `Puesto #{position}`; porcentaje del idioma («65 %» con espacio en es);
  «n de m» con las cifras del idioma. Error lleva el icono (!) `content/error` en lugar de la S.
- **Cuándo sale cada uno (F15.8)**:
  - **Preparando**: desde que empieza la pasada hasta el primer byte del `PUT` a S3.
  - **Varios Hits**: cuando hay más de un Hit en la cola de la pasada (`UploadBatch` en memoria): «n» = posición del
    que sube, «m» = total. «Ver» abre la app con la subida en curso (los que suben no salen en Hits pendientes).
  - **Detenida**: el sistema no deja la subida en primer plano (desde el principio) o la para (Android 12+). Sin
    primer plano no hay porcentaje en la notificación.
  - **Al tocar** (nota del Figma, igual en iOS): «Preparando, Subiendo y Sin conexión: la pantalla de la subida. Hit
    publicado: el Hit. Cancelada y Error: Hits pendientes. Detenida: la app, que reanuda.»
- **Notas del Figma 2026-11-28** (literales): «Sonar solo en Hit publicado y Error.» · Live Update: «Notificación en
  curso, con título, sin vistas personalizadas. El chip lleva texto corto. Al terminar deja de ser en curso.» ·
  Criterio de Google: «Reservada a actividades iniciadas por el usuario y urgentes. Prever siempre la notificación de
  progreso normal.» · Permiso: «Sin permiso de notificaciones no hay aviso del sistema.» · Porcentaje: «Pendiente de
  confirmar cómo se actualiza con la app cerrada o el móvil bloqueado. Si no se puede garantizar, no mostrar cifra.»
  · «Antes de Android 16: Notificación de progreso normal, sin chip.»
- **Interacción**:
  - «Cancelar» → cancela (pipeline, paso C) y pasa a Cancelada. «Ver Hit» → la app con el modal Hit publicado
    (UPL-09.9). «Ver» (Cancelada/Error) → Hits pendientes (UPL-14.2). «Abrir» → la app, que reanuda.
  - «Si sales de la app, la notificación sigue en la pantalla de bloqueo.» (visibilidad pública).
  - Error y Hit publicado salen como **aviso emergente** (canal de alertas). Cancelada va al canal silencioso, así que
    deja de ser el aviso emergente que dibuja UPL-09.A4 (manda la nota «sonar solo en Hit publicado y Error»).
- **Android (F15.8)**: una sola notificación que cambia de estado (`core/upload/UploadNotifications.kt`,
  `uploadNoticeContent`); dos canales de siempre (`hit_upload_v3` progreso, silencioso; `hit_upload_alerts`, alta):
  **Publicado pasa al de alertas y Cancelada al de progreso** (antes al revés), sin canales nuevos. `UploadPipeline`
  sin tocar.
  - **Live Update de Android 16 (F15.12, D6)**: en API 36+ los estados en curso (Preparando, Subiendo, Varios Hits,
    Sin conexión) se construyen con `Notification.Builder` nativo + `ProgressStyle` (un segmento: rojo de marca; gris
    `content/tertiary` en Sin conexión), `setShortCriticalText` con el porcentaje del idioma («65 %»; en Preparando sin cifra, chip solo
    con el icono: «si no se puede garantizar, no mostrar cifra») y la petición de promoción (extra
    `android.requestPromotedOngoing`; permiso `POST_PROMOTED_NOTIFICATIONS`). Los finales no la piden (dejan de ser en
    curso). Si la construcción de la Live Update lanza, se cae a la notificación normal (log sin datos personales): la
    subida no pierde el primer plano por esto. Antes de Android 16, `NotificationCompat` con `setProgress()` y sin chip,
    como antes. El color del chip lo pone el sistema (el Figma lo pinta rojo en Subiendo y negro en Sin conexión).
    `HbUploadChip` (F5.6) se quitó en F15.23 (José 2026-11-30): el único chip es el del sistema.
  - **Sin probar en dispositivo** (no hay AVD de API 36; Robolectric 4.14 llega a la 35). **Guion en el móvil Android 16**
    (build `debug` contra el API local o `staging` contra PRE; un Hit de prueba):
    0. Durante toda la prueba, `adb logcat -s UploadNotifications`: no debe salir «Live Update not built…» (si sale, el nombre de la excepción dice qué falló y la app ha usado la notificación normal).
    1. Subir un Hit y, con la subida en curso, `adb shell dumpsys notification --noredact` → la entrada de
       `com.hitbosss` con `id=2001`: canal `hit_upload_v3`, flags con `FLAG_FOREGROUND_SERVICE` (0x40) y
       `FLAG_ONGOING_EVENT`, `template=android.app.Notification$ProgressStyle`, acción «Cancelar»,
       `android.requestPromotedOngoing=true`, `android.shortCriticalText` con el %.
    2. Con Android 16 QPR1 (36.1) o posterior: flags con `FLAG_PROMOTED_ONGOING` (0x40000 = 262144) y el chip en la
       barra de estado con el logo y «65 %». En Preparando, chip solo con el icono. Si no sale `FLAG_PROMOTED_ONGOING`:
       mirar Ajustes › Notificaciones › HitBosss (promoción permitida) y `canPostPromotedNotifications()`.
    3. «Cancelar» desde la notificación expandida → Cancelada (no fija, sin promoción).
    4. Sin conexión (modo avión a mitad del `PUT`): notificación de estado (`id=2002`, etiqueta = `clientHitId`) con la
       barra **gris** congelada, sigue promocionada y el chip con el último %.
    5. Al publicar: «Hit publicado · Puesto #n» en `hit_upload_alerts`, suena, sin `FLAG_ONGOING_EVENT` ni
       `FLAG_PROMOTED_ONGOING`, sin chip.
    6. ~~Con la app delante: ¿conviven el chip del sistema y `HbUploadChip`?~~ Superado por F15.23 (José 2026-11-30): la
       app ya no pinta chip.
  - Varios Hits, Publicado y Cancelada solo probados en tests (probar en PRE).
- **Diferencias con el Figma**: Cancelada y Error llevan «Ver» (a Hits pendientes) en Android; la tabla de iOS no lleva
  acción. Detenida no tiene porcentaje.

### Antes de F15.8 (histórico, Figma 2026-11-17)

- **Referencia**: DS/Notificacions · Notificación de subida · Android (r0c0); Ficha · Notificación de subida;
  Animaciones · Documentación · Live Activity y notificación de subida (r1c0, r2c0); Flujo 09 r0c5, r0c7, r0c8,
  r0c10, r0c11.
- **Regla del DS**: «Notificación de progreso de Android para la subida del Hit en segundo plano. La dibuja el sistema
  con Roboto y sus formas; de HitBosss solo van el icono y el color de acento.» Formatos: **Contraída, Expandida y
  Chip barra de estado**. «El estado también va en texto, no solo en el progreso.» Plantillas estándar de
  `NotificationCompat`: **sin `RemoteViews`**.
- **Estados** (cabecera del sistema «HitBosss · ahora»; icono pequeño = S de HitBosss en círculo rojo, salvo Error):

  | Id | Estado | Título | Texto | Progreso | Acción (expandida) | Chip (Android 16) |
  |---|---|---|---|---|---|---|
  | UPL-NOT.1 | Subiendo | «Sentadilla · 180 kg» | «Subiendo tu Hit · 65 %» | barra determinada, rojo de marca | «Cancelar» | píldora roja «65 %» |
  | UPL-NOT.2 | Sin conexión | «Sentadilla · 180 kg» | «Esperando conexión · 65 %» | barra **gris**, congelada | «Cancelar» | píldora negra «65 %» |
  | UPL-NOT.3 | Hit publicado | «Hit publicado · Puesto #9» | «Sentadilla · 180 kg» | — | «Ver Hit» | — |
  | UPL-NOT.4 | Cancelada | «Subida cancelada» | «Tu Hit está en Hits pendientes» | — | «Ver» | — |
  | UPL-NOT.5 | Error | «No se pudo subir tu Hit» | «Lo tienes en Hits pendientes» | — | «Ver» | — |

  El icono pequeño es la S en monocromo y el sistema la pinta con el acento (`setColor` = rojo de marca); Error lleva
  icono (!) en contorno rojo-anaranjado en lugar de la S. Formato: `{Ejercicio} · {total} {unidad}`;
  `Puesto #{position}`; `· {pct} %` (con espacio antes de %). «kg» en minúscula en el DS y «KG» en los flujos
  (Preguntas P12).
- **Interacción**:
  - «Cancelar» → cancela (pipeline, paso C). «Ver Hit» → abre la app con el modal Hit publicado (UPL-09.9) del
    `hitId` («Al tocar Ver Hit se abre la app con el modal Hit publicado.»). «Ver» → abre Hits pendientes (UPL-14.2).
  - Tocar el cuerpo: no dibujado (propuesta: igual que su acción; en Subiendo/Sin conexión abre la app).
  - «Si sales de la app, la notificación sigue en la pantalla de bloqueo.» (visibilidad pública).
  - Error y Cancelada salen como **aviso emergente** encima de la app (UPL-09.A3/A4: heads-up del sistema).
- **Android**: Android 16 (API 36): `Notification.ProgressStyle` + petición de notificación promocionada
  (`setRequestPromotedOngoing(true)`, texto corto del chip = «65 %»). Android ≤ 15: `setProgress()` estándar. La
  progresión vive en un foreground service (`dataSync`). Para que Error/Cancelada salgan como heads-up hace falta un
  canal de importancia alta separado del de progreso (silencioso). Permiso `POST_NOTIFICATIONS` (13+): cuándo pedirlo,
  Preguntas P18.

## UPL-09.9 — Modal «Hit publicado»

- **Referencia**: Flujo 09 · r0c6/r1c6 (sobre el visor; zoom `5620 264 390 846`), r0c8/r1c8 (sobre el Ranking,
  desde la notificación); Animaciones · Hit publicado · iOS; Storyboard; Documentación (ANI-HP).
- **Estructura** (sobre la pantalla en la que estés; fondo **estático**, velo negro ≈ 78 %):
  - **Modal** ≈ 340 × 666, centrado (margen lateral ≈ 25, y ≈ 91–757), radio ≈ 24, **borde 2 rojo de marca**
    (`background/brand/default`, rgb 224,0,56) + **resplandor rojo** (sombra de color sin desplazamiento, radio 28,
    45 %), fondo `background/interface/surface` oscuro.
  - **Franja de cabecera** (alto ≈ 45, fondo casi negro): logo «HitBosss» (S roja + palabra blanca) a la izquierda;
    sello «Nueva marca personal» a la derecha (rojo claro, mayúsculas, ≈ 13 pt).
  - **Foto de cabecera** por disciplina (ocupa la mitad superior, se funde a oscuro hacia abajo con el degradado
    «Fundido»): pesas = discos olímpicos y barra con luz roja y la S en el disco; Street Hit = disco con la S colgado de
    una cadena (sin personas).
  - **Atleta**: avatar 24 + nombre (blanco, ≈ 17 pt, mayúsculas).
  - **Ejercicio**: «Sentadilla» (≈ 28 pt condensada blanca).
  - **Peso**: cifra ≈ 96 pt condensada blanca (cifras tabulares) + «KG» ≈ 28 pt gris claro a 8 de la cifra.
  - **Mejora**: tag rojo con flecha ↑ + «+7,5 kg».
  - **Datos** en 3 columnas con separadores verticales: «Puesto» / «#9» / «↑ desde #16» · «HitPoints» / «96,4» «HP» /
    «↑ +6,2» · «Nivel» / «Avanzado». La app pinta los HitPoints con 2 decimales fijos («96,40»), como iOS (F15.37,
    ranking.md Q32). Etiquetas gris claro ≈ 12 pt; valores ≈ 22 pt condensada blanca; flechas rojas.
  - **Acciones**: Button primario «Ver mi Hit en el ranking» (rojo, ≈ 298 × 44) y secundario contorno «Compartir»
    (borde gris, fondo oscuro).
  - El Storyboard y la pieza iOS añaden un botón **×** (círculo oscuro) arriba a la derecha de la foto; el Flujo 09 no
    lo tiene (Preguntas P2).
- **Textos**: «HitBosss» (logo, imagen); «Nueva marca personal»; `{usuario}`; `{Ejercicio}`; `{total}`; «KG»;
  «+{mejora} kg»; «Puesto»; «#{position}»; «desde #{previousPosition}»; «HitPoints»; `{hitPoints}`; «HP»;
  «+{Δ HitPoints}»; «Nivel»; `{nivel}`; «Ver mi Hit en el ranking»; «Compartir».
- **Estados**:
  - Marca personal (dibujado): animación completa ANI-HP.
  - **No es marca personal** (no dibujado): «Si no es marca personal, se usa el modal sin sello, sin golpe y sin
    resplandor (zoom in, contador y acciones)». Qué pinta «Puesto» si `position` es `null`: Huecos H5.
  - Reducir movimiento: ver ANI-HP §9.
- **Interacción y navegación**:
  - «Al terminar, el modal aparece sobre la pantalla en la que estés.» (UPL-09.9 sobre el visor) · desde la
    notificación «Ver Hit» se abre la app con el modal (r0c8 → r0c8 derecha, sobre el Ranking).
  - «Ver mi Hit en el ranking» → cierra con fundido de 220 ms y lleva al **Ranking** (UPL-09.10).
  - «Compartir» → hoja de Compartir Hit (`profile.md`).
  - Atrás del sistema: no dibujado (propuesta: cierra como «Ver mi Hit en el ranking» pero sin navegar; P2).
- **Datos** (`HitDetail` de `POST /api/v2/hits/{id}/complete`, o `GET /api/v2/hits/{id}` si se abre desde la
  notificación o el modal no se pudo mostrar):
  - Atleta: `user.username` + `user.profilePic` (el Figma pinta un nombre con espacio, «Marcos Vidal»: v2 no da
    nombre completo, P10 → Huecos H2).
  - Ejercicio: `exercise`; peso: `total.value` + `total.unit` (cuenta de 0 a `total.value`).
  - Mejora: `improvement` (`null` o ≤ 0 → no se pinta el tag).
  - Puesto: `position`; «desde #»: `previousPosition` (`null` → se oculta la línea).
  - HitPoints: `hitPoints`; «+6,2»: **no está en el API** (Huecos H1).
  - Nivel: `levelWeight` o `levelHitPoints` (Preguntas P4).
  - ¿Marca personal? `improvement != null && improvement.value > 0` (propuesta; primer Hit con `improvement == null`:
    Preguntas P26).
- **Notas del Figma**: Documentación §1–11 (en ANI-HP).
- **Android**: overlay a pantalla completa en la raíz de la app (por encima del `NavHost` y del shell), disparado por
  el gestor de subidas; no un `Dialog` por pantalla. Foto según el `sport`: `powerlifting`/`crossfit` = pesas.

## ANI-HP — Animación «Hit publicado»

Fuente única de tiempos: **Documentación · Hit publicado** (tabla de movimiento y código de referencia); el Storyboard
son fotogramas calculados de esa tabla. Duración de la acción **3,0 s** («en Figma el frame dura 4 s»). Es la **única
animación de la app con resplandor** y el único resorte con rebote del sistema (intencionado).

### Fotogramas (Storyboard · Hit publicado)

| # | t | Nombre | Qué se ve (literal) |
|---|---|---|---|
| 01 | 0,00 s | Ranking de fondo | «Solo se ve el Ranking, tal cual. El velo y el modal aún no han entrado.» |
| 02 | 0,30 s | Empieza el zoom | «El modal aparece en el centro, pequeño (70 %) y transparente, y empieza a crecer.» |
| 03 | 0,55 s | Zoom in | «El modal crece desde el centro con la curva estándar (arranca pronto, frena largo).» |
| 04 | 0,95 s | Arranca el cálculo | «Modal al 100 % con foto, atleta y ejercicio. Aparece la cifra en 0 y empieza a contar. Aún no hay «KG».» |
| 05 | 1,30 s | Contando | «La cifra salta de valor en valor (0 → 42 → 88 → 124…), una cada ≈ 0,12 s: da la sensación de que se está calculando el peso levantado.» |
| 06 | 1,75 s | Cuenta a pleno ritmo | «Los pasos se alargan al acercarse al final: 151 → 167 → 175 → 178. Sigue sin «KG».» |
| 07 | 2,05 s | Casi llega | «178: el último paso antes de la cifra final.» |
| 08 | 2,13 s | Impacto · 180 | «Llega el 180: aparece grande (135 %) y se encoge. El borde se marca y se enciende el resplandor rojo. Todavía no hay «KG».» |
| 09 | 2,20 s | Golpe | «El modal vibra (±9 px en x, ±6 px en y) y da un pequeño golpe de escala (≈ 103 %). El resplandor llega a su máximo.» |
| 10 | 2,42 s | Aparecen KG y el sello | «Tras el golpe aparece «KG» junto a la cifra, ya estática, y entra el sello «Nueva marca personal» girado −8° y grande (180 %).» |
| 11 | 2,70 s | Mejora y datos | «El sello se asienta. Aparece la mejora («+7,5 kg») y empiezan a entrar los datos.» |
| 12 | 3,00 s | Fin | «Datos y acciones completos. El resplandor queda sutil (45 %) rodeando el borde. Composición final.» |
| 13 | 1,75 s | Street Hit · contando | «Misma animación con la foto de calistenia (lastre y barra de dominadas, sin personas). La cifra cuenta de 0 al peso final del lastre.» |
| 14 | 3,00 s | Street Hit · composición final | «Composición final con la foto de calistenia. Ejemplo: Dominadas, 40 KG, +2,5 KG.» |

### Tabla de movimiento (literal de la Documentación)

| Capa | Propiedad | Tiempo | Valores (en orden) | Curva por tramo |
|---|---|---|---|---|
| Velo | Opacidad | 0 → 0,35 s | 0 % → 100 % (de su opacidad final ≈ 78 %) | ease-out (0, 0, .58, 1) |
| Paso 0 | Opacidad | visible 0,7 → 1,2 s | 0 % → 100 % → 0 % | salto (sin transición) |
| Paso 42 | Opacidad | visible 1,2 → 1,32 s | 0 % → 100 % → 0 % | salto |
| Paso 88 | Opacidad | visible 1,32 → 1,44 s | 0 % → 100 % → 0 % | salto |
| Paso 124 | Opacidad | visible 1,44 → 1,56 s | 0 % → 100 % → 0 % | salto |
| Paso 151 | Opacidad | visible 1,56 → 1,68 s | 0 % → 100 % → 0 % | salto |
| Paso 167 | Opacidad | visible 1,68 → 1,8 s | 0 % → 100 % → 0 % | salto |
| Paso 175 | Opacidad | visible 1,8 → 1,94 s | 0 % → 100 % → 0 % | salto |
| Paso 178 | Opacidad | visible 1,94 → 2,1 s | 0 % → 100 % → 0 % | salto |
| Paso 180 | Opacidad | desde 2,1 s | 0 % → 100 % (se queda) | salto |
| Modal | Opacidad | 0,15 → 0,3 s | 0 % → 100 % | ease-out (0, 0, .58, 1) |
| Modal | Escala | 0,15 → 2,32 s | 70 % → 100 % (0,8 s) → 100 % → 103,5 % (2,16 s) → 100 % (2,32 s) | cubic-bezier(0.5, 0, 0.15, 1) · lineal · ease-out · ease-in-out (.42, 0, .58, 1) |
| Atleta | Opacidad / Mover Y | 0,6 → 0,9 s | 0 → 100 % / 16 px → 0 | ease-out |
| Ejercicio | Opacidad / Mover Y | 0,7 → 1 s | 0 → 100 % / 16 px → 0 | ease-out |
| Paso 180 | Escala | 2,1 → 2,45 s | 135 % → 100 % | resorte (≈ cubic-bezier .2, .8, .2, 1) |
| Modal | Grosor de borde | 2,1 → 3 s | 0 px → 4 px (2,18 s) → 2 px | ease-out · ease-in-out |
| Modal (resplandor) | color/opacidad | 2,1 → 3 s | alfa 0 % → 100 % (2,16 s) → 45 % | ease-out · ease-in-out |
| Modal (resplandor) | radio | 2,1 → 3 s | 0 px → 44 px (2,16 s) → 28 px | ease-out · ease-in-out |
| Modal | Mover X | 2,15 → 2,41 s | 0 → −9 (2,19) → 8 (2,23) → −6 (2,27) → 4 (2,31) → −2 (2,35) → 0 px | lineal · ease-out |
| Modal | Mover Y | 2,15 → 2,41 s | 0 → 6 (2,19) → −3 (2,23) → 1 (2,27) → 0 px (2,31) | lineal · ease-out |
| Unidad «KG» | Opacidad | 2,24 → 2,25 s | 0 % → 100 % | salto |
| Mejora | Opacidad / Mover Y | 2,3 → 2,55 s | 0 → 100 % / 10 px → 0 | ease-out (el código usa cubic-bezier(.2,.8,.2,1)) |
| Logro (sello) | Opacidad | 2,4 → 2,45 s | 0 % → 100 % | lineal |
| Logro | Rotación | 2,4 → 2,6 s | −8° → 0° | ease-out |
| Logro | Escala | 2,4 → 2,6 s | 180 % → 100 % | ease-out-back (.34, 1.56, .64, 1) |
| Datos | Opacidad | 2,55 → 2,85 s | 0 % → 100 % | ease-out |
| Acciones | Opacidad | 2,7 → 3 s | 0 % → 100 % | ease-out |

### Notas para desarrollo (literales, Documentación «Para desarrollo · qué hay que construir»)

1. «Disparador: cuando el servidor confirma el Hit como nueva marca personal. Si no es marca personal, se usa el modal
   sin sello, sin golpe y sin resplandor (zoom in, contador y acciones)»
2. «Estructura: Fondo (Ranking), Velo (negro, opacidad ≈ 78 %), Modal (borde de 2 px en color de marca, fondo
   background/interface/surface, foto de cabecera), Atleta, Ejercicio, Peso (cifra + KG), sello «Nueva marca
   personal», mejora, Datos (Puesto, HitPoints, Nivel) y dos botones (principal «Ver mi Hit en el ranking» +
   secundario «Compartir»)»
3. «Entrada: zoom in. El modal nace en el centro al 70 % y con opacidad 0 y crece al 100 % en 0,65 s (de 0,15 s a
   0,8 s) con la curva estándar (.5, 0, .15, 1), mientras la opacidad sube de 0 a 100 % en 0,15 s. No hay
   desplazamiento vertical ni rebote. Atleta y ejercicio entran con 16 px de desplazamiento entre 0,6 s y 1,0 s»
4. «Contador: 9 cifras discretas (0, 42, 88, 124, 151, 167, 175, 178, 180) que sustituyen a la anterior sin
   transición (salto): 0 de 0,7 a 1,2 s; 42, 88, 124, 151, 167 durante 0,12 s cada una (la de 167, 0,12 s); 175
   durante 0,14 s; 178 durante 0,16 s; 180 desde 2,10 s. No se interpola el número. Tipografía con cifras tabulares.
   En código, reparte las cifras intermedias proporcionalmente al peso final (en Street Hit: 0, 5, 12, 20, 28, 34, 37,
   39, 40 para 40 kg). «KG» no se ve durante la cuenta». Fracciones de 180: 0 · 0,233 · 0,489 · 0,689 · 0,839 · 0,928
   · 0,972 · 0,989 · 1 (el ejemplo de 40 kg no sigue las mismas fracciones: Preguntas P29).
5. «Impacto (2,10 s): la cifra final entra al 135 % y se encoge a 100 % en 0,35 s. El modal vibra 0,3 s (±9 px y
   ±6 px) y da un pulso de escala a 103,5 % (2,16 s) que vuelve a 100 % en 2,32 s. El borde pasa de 0 a 4 px y vuelve
   a 2 px. «KG» aparece a los 2,25 s, justo después del golpe»
6. «Resplandor neón (solo aquí): sombra roja de marca (background/brand/default) sin desplazamiento que rodea todo el
   borde del modal. Se enciende a partir de 2,10 s: opacidad 0 → 100 % en 0,06 s y radio 0 → 44 px; luego se calma
   hasta opacidad 45 % y radio 28 px a los 3,0 s y se queda así mientras el modal está abierto. Debe verse sutil, como
   una luz que se enciende, no como un halo difuso»
7. «Sello: entra a 2,40 s (−8° y 180 % → 0° y 100 %) con un resorte corto (rebote 0,32, el único del sistema,
   intencionado para celebrar). Después mejora (2,30–2,55 s), datos (2,55–2,85 s) y acciones (2,70–3,00 s)»
8. «Háptico: un pulso suave por cada cifra del contador (selection) y impact-heavy en el impacto (2,10 s); success al
   sellar (2,40 s). iOS UISelectionFeedbackGenerator + UIImpactFeedbackGenerator(.heavy) +
   UINotificationFeedbackGenerator(.success). Android HapticFeedbackConstants.CONFIRM» (Android solo nombra CONFIRM:
   Preguntas P28).
9. «Accesibilidad: con «Reducir movimiento», sin zoom, cuenta, golpe ni resplandor animado: el modal aparece con
   fundido de 220 ms ya con los kilos, el sello y el resplandor fijo al 45 %. VoiceOver / TalkBack leen una sola frase
   al abrir: «Nueva marca personal. Sentadilla, 180 kilos, 7,5 kilos más. Puesto 9» (no se leen las cifras
   intermedias). Las acciones reciben el foco al terminar»
10. «Rendimiento: translate, scale, rotate, opacity, grosor de borde y una sombra de color (única animación con
    sombra). Android: las sombras de color nativas (elevation) no sirven por debajo de API 28; dibujar el resplandor
    con drawBehind + paint con setShadowLayer o un blur. El Ranking de fondo es estático (captura)»
11. «Cierre: «Ver mi Hit en el ranking» cierra el modal con fundido de 220 ms y lleva al Ranking; «Compartir» abre la
    hoja de Compartir Hit.»

Foto de cabecera (literal): «Formato de las fotos: cuadrada, ≥ 1024 × 1024 px, con el motivo a la derecha y la mitad
izquierda e inferior oscuras y con poco detalle para que se lea el texto; el degradado «Fundido» del modal la oscurece
de abajo arriba.» · «Unidad «KG»: va pegada a la cifra (8 px de separación), no en una posición fija…» · «Si un Street
Hit no lleva lastre, se muestra la misma foto con el número de repeticiones en lugar de kilos (a definir con
producto)». Referencia Compose de la Documentación: `drawBehind { drawIntoCanvas { c -> c.drawRoundRect(..., Paint().
apply{ color = brand.copy(alpha = glow); asFrameworkPaint().setShadowLayer(radius, 0f, 0f, brand.copy(alpha =
glow).toArgb()) }) } }`.

**Android**: `minSdk` 26 → en API 26–27 `setShadowLayer` solo se ve con capa por software (`graphicsLayer` /
`View.LAYER_TYPE_SOFTWARE` en ese composable) o con un blur; probar en 26. «Reducir movimiento» = escala de
animaciones del sistema a 0 (`Settings.Global.ANIMATOR_DURATION_SCALE`). La frase de TalkBack se anuncia con
`liveRegion`/`announceForAccessibility` una vez; luego el foco va a «Ver mi Hit en el ranking».

## UPL-09.10 — Ranking tras publicar

- **Referencia**: Flujo 09 · r0c6 derecha / r0c7 izquierda, r1c7.
- **Interacción/Datos**: «De vuelta al ranking: «Tu posición» ya muestra #9 con 180 KG.» → al publicar se invalida el
  ranking del ejercicio y se recarga `GET /api/v2/ranking/{sport}/{exercise}` (`me`). El dibujo aún pinta «#16 ·
  180 KG» (Preguntas P3).

## UPL-09.11 — Pantalla de bloqueo · subiendo / UPL-09.12 — publicado

- **Referencia**: Flujo 09 · r0c7 (x≈6640, «Cargando»), r0c8 (x≈7150).
- **Estructura**: notificación de sistema oscura en la pantalla de bloqueo: UPL-NOT.1 expandida (con «Cancelar») y
  UPL-NOT.3 («Hit publicado · Puesto #9», «Sentadilla · 180 KG», «Ver Hit»).
- **Notas del Figma**: «Si sales de la app, la notificación sigue en la pantalla de bloqueo.» · «Al terminar, la
  notificación lo confirma con tu nuevo puesto.» · «Al tocar Ver Hit se abre la app con el modal Hit publicado.»

## UPL-09.A1 — Permiso de cámara

- **Referencia**: Flujo 09 · r0c9/r1c9, x 8170–8560.
- **Estructura**: pantalla blanca; centrado: círculo gris claro con borde (≈ 104) con icono de cámara tachada negra;
  título «Necesitamos tu cámara» (condensada ≈ 26 pt); texto gris centrado; Button primario «Dar permiso» (≈ 262 ×
  44) y secundario contorno «Ahora no».
- **Textos**: «Necesitamos tu cámara»; «Para grabar un Hit, HitBosss necesita acceso a la cámara. Puedes cambiarlo en
  Ajustes.»; «Dar permiso»; «Ahora no».
- **Interacción**: «Sin acceso a la cámara: explicamos para qué y llevamos a Ajustes del sistema.» «Dar permiso» →
  si el sistema aún puede preguntar, diálogo del sistema; si no (denegado permanente), abre los ajustes de la app
  (`Settings.ACTION_APPLICATION_DETAILS_SETTINGS`); al volver con permiso → UPL-09.3. «Ahora no» → vuelve a Subir Hit.
- **Notas del Figma**: Desarrollo «Los permisos (cámara, micrófono) se piden cuando el usuario va a hacer la acción
  concreta (grabar), no en el primer inicio de la app.»
- **Android**: `CAMERA` y `RECORD_AUDIO` juntos al tocar «Grabar Hit». Micrófono denegado: no dibujado (P18).

## UPL-09.A2 — Subida en pausa sin conexión

- **Referencia**: Flujo 09 · r0c9 derecha/r0c10 izquierda, r1c10.
- **Estructura**: Ranking normal; chip de la barra de estado **negro** con «65 %»; notificación UPL-NOT.2. En Android,
  sin chip de la app (superado por F15.23, José 2026-11-30): Toast de pausa + notificación UPL-NOT.2.
- **Notas del Figma**: «La subida se pausa y sigue sola al volver la conexión.»

## UPL-09.A3 — No se pudo subir

- **Referencia**: Flujo 09 · r0c10, x 9190–9580.
- **Estructura**: aviso emergente (heads-up) sobre la app: icono (!) rojo-anaranjado, «HitBosss · ahora», «No se pudo
  subir tu Hit», «Lo tienes en Hits pendientes».
- **Notas del Figma**: «Aviso emergente; el Hit queda en Hits pendientes.» · Producto «Ningún Hit se pierde: si algo
  falla queda guardado en Hits pendientes (flujo 14).»

## UPL-09.A4 — Subida cancelada

- **Referencia**: Flujo 09 · r0c11.
- **Estructura**: aviso emergente con la S de HitBosss, «Subida cancelada», «Tu Hit está en Hits pendientes».
  **Superado en parte (F15.8)**: Cancelada va al canal silencioso («sonar solo en Hit publicado y Error», Figma
  2026-11-28): se actualiza la notificación, sin aviso emergente.
- **Notas del Figma**: «Al pulsar Cancelar, el Hit pasa a Hits pendientes.»

---

## Pipeline de subida (lo que hace la app, en orden)

Base: `sources.md` §B «Subida directa a S3» («Ningún Hit se pierde: la app guarda vídeo y datos antes de cualquier
paso y solo los borra cuando el servidor confirma la publicación»), contrato §3 y D5, D6, D10, D11, D24, D26, C15.

### Modelo local (`PendingHit`, sustituye a `SavedHit`)

Un fichero de metadatos por Hit (o un índice JSON con escritura atómica: temporal + rename) y el vídeo en
`filesDir/pending_hits/<clientHitId>.mp4` (nunca en `cacheDir`, que el sistema puede vaciar). Campos:
`clientHitId` (UUID, también id local) · `hitId?` · `sport` · `exercise` · `unit` (`metric`/`imperial`) · `load`
(`bar`, `plates` en esa unidad) · `performedAt` (inicio de grabación, Unix s) · `segments` · `rawVideo` (grabación
original) · `video` (fichero final) · `contentType` (`video/mp4`) · `sizeBytes` · `durationSeconds` · `trim`
(inicio/fin) · `trainingId?` (si viene de «Convertir en Hit») · `status` · `progress` · `lastErrorCode?` ·
`attempts` · `createdAt`.

Estados locales: `draft` (grabado, en revisión; no se lista) → `queued` (Publicar) → `preparing` (recorte/remux) →
`creating` (`POST /hits`) → `uploading` (PUT) ⇄ `waiting_network` → `completing` (`POST /complete`) → borrado al
publicar. Terminales visibles en Hits pendientes: `failed`, `cancelled` (y cualquier activo sin trabajo vivo tras morir
el proceso).

### Pasos

| # | Momento | Antes de seguir, la app guarda en local | Llamada | Respuesta → siguiente |
|---|---|---|---|---|
| 0 | «Empezar grabación» | `clientHitId`, `performedAt` (ahora) | — | — |
| 1 | «Terminar grabación» | vídeo original movido a `filesDir/pending_hits/`, «Inicio» del tap, `status=draft` | — | Revisar |
| 2 | «Publicar Hit» | `trim`, `segments`, `load`, `unit`, `exercise`, `status=queued` (**antes de exportar y de tocar la red**) | — | vuelve al Ranking, arranca el servicio |
| 3 | Preparar | — | — (Media3: recorte + remux compatible iOS: sin audio AMR, con rotación) | guarda `video`, `sizeBytes` exacto, `durationSeconds`; borra el original |
| 4 | Crear pendiente | `status=creating` | `POST /api/v2/hits` `{clientHitId, sport, exercise, unit, load:[{type:"bar",weight},{type:"plates",weight}], performedAt, segments, video:{contentType, sizeBytes, durationSeconds}}` | 201/200 `CreateHitResponse` → guarda `hitId` y `upload` (url, headers, expiresAt). 200 `HitDetail` (ya publicado) → paso 7 |
| 5 | Subir vídeo | `status=uploading`, `progress` | `PUT upload.url` con **exactamente** `upload.headers` (Content-Type, Content-Length firmados), cuerpo = fichero, **sin** `Authorization` (cliente HTTP sin el interceptor de Firebase) | 200 → paso 6. % = bytes enviados / `sizeBytes` |
| 6 | Publicar | `status=completing` | `POST /api/v2/hits/{hitId}/complete` (cuerpo opcional `{unit}`) | 200 `HitDetail` → paso 7 |
| 7 | Publicado | **borra vídeo y metadatos** solo ahora | — | notificación UPL-NOT.3, modal UPL-09.9 si la app está delante, invalida Ranking/Perfil/Progreso |

Reglas de cada paso:
- **URL caducada** (`expiresAt` pasado o S3 responde 403): `POST /api/v2/hits/{hitId}/upload-url` → `{upload}` nuevo →
  repetir el PUT (desde 0; un PUT simple no se reanuda). Caduca a la hora (D11).
- **Sin conexión** en 4, 5 o 6: `status=waiting_network` (UPL-NOT.2, chip negro, % congelado); al volver la red se
  repite el paso (todos son idempotentes por `clientHitId`/`hitId`). Mantener la lógica actual de
  `HitUploadManager.waitForConnection`.
- **`RANK_HIT_EXPIRED` (410)** en `upload-url` o `complete` (pendiente de más de 14 días, P16): «Crea el Hit de nuevo
  sin avisar» → `POST /api/v2/hits` con el **mismo `clientHitId`** (el servidor lo reactiva con el mismo `hitId`).
- **`RANK_VIDEO_NOT_RECEIVED` (409)** en `complete`: «Reintenta la subida» → repetir el PUT y `complete`.
- **`RANK_HIT_NOT_PENDING` (409)** en `upload-url` o al cancelar: «Lo trata como publicado» → `GET
  /api/v2/hits/{hitId}` → paso 7.
- El servidor también publica solo (aviso de S3, y barrido cada 15 min, C15/D26): si la app muere tras el PUT, al
  reintentar `POST /hits` o `complete` devuelven el `HitDetail` publicado.
- **`RATE_LIMITED` (429)**: 10/min en `POST /hits` y `upload-url` (D17) → reintento con espera; no reintentar en bucle.
- **Errores no recuperables** (`USER_BODYWEIGHT_REQUIRED`, `RANK_LOAD_INVALID`, `PAYLOAD_TOO_LARGE`,
  `VALIDATION_ERROR`, `RANK_EXERCISE_NOT_ALLOWED`, S3 4xx distinto de 403, reintentos agotados): `status=failed` +
  `lastErrorCode`, UPL-NOT.5 / UPL-09.A3. El Hit queda en Hits pendientes.
- **`AUTH_REQUIRED`/`AUTH_INVALID`**: renovar el token y repetir; si la sesión no vuelve, `failed` (se sube al volver a
  entrar).
- **`HIT_NOT_FOUND` al repetir `POST /hits`** (publicado y borrado después, «a confirmar en G2»): Preguntas P33.
- Al arrancar la app: entradas en estados activos sin trabajo vivo → se reanudan (si el gestor las encola) o pasan a
  `failed` y salen en Hits pendientes (como `SavedHitStore.reconcile` hoy). Una subida a la vez (como hoy; P23).

### Cancelar (C)

«Cancelar» en la notificación (o largo en la isla en iOS): detener el PUT → si hay `hitId`, `DELETE
/api/v2/hits/{hitId}?onlyPending=true` (204: el servidor pasa a `cancelled` y borra el objeto de S3 si llegó) →
`status=cancelled`, se **conserva** la copia local → UPL-NOT.4 / UPL-09.A4. `409 RANK_HIT_NOT_PENDING` → se había
publicado: paso 7. `404 HIT_NOT_FOUND` o sin red → se ignora (el barrido de 14 días limpia; reintentar con el mismo
`clientHitId` reactiva el `cancelled`).

### Reintentar desde Hits pendientes («Subir»)

Mismo `clientHitId` → paso 3 si no hay `video` preparado, si no paso 4. `POST /api/v2/hits` responde: pendiente vivo →
URL nueva (los datos de la repetición se ignoran: vale el primero); `cancelled`/`expired` → reactivado con los datos de
esta petición; publicado → `HitDetail` (paso 7).

### Borrar desde Hits pendientes

Confirmación UPL-14.4 → borrar vídeo y metadatos locales; si hay `hitId`, `DELETE
/api/v2/hits/{hitId}?onlyPending=true` sin esperar (404/409 se ignoran; nunca sin `onlyPending`: borraría un Hit
publicado, D24).

### Analítica (sources §B, sin datos personales)

`hit_published`; `hit_upload_failed` (`stage` = create/put/complete, `error_code`, `attempt`); `hit_upload_retried`;
`hit_upload_cancelled`; `training_saved` (UPL-11.1).

---

## UPL-09B.1 — Subir Hit · Street Hit (fuera de la 4.0.0)

- **Referencia**: Flujo 09B · r0c1/r1c1, x 1030–1420 (Dominada, 78 + 20 = 98 KG).
- **Estructura**: UPL-09.1 con: foto de la tarjeta = disco con cadena y fondo rojo; tiles **«Peso corporal»**
  (silueta de persona) y **«Lastre»** (disco para colgar).
- **Textos**: «Peso corporal»; «Lastre»; resto igual que UPL-09.1.
- **Interacción**: «Al elegir un ejercicio de Street Hit (Dominada, Muscle-up, Fondo…), Subir Hit cambia a la versión
  de calistenia.» Tocar Lastre → teclado como en UPL-10.
- **Datos**: Peso corporal «viene rellenado con el peso registrado en la app» (`GET /api/v2/users/{miId}` →
  `weight`), editable; Lastre editable, 0 válido. Total = peso corporal + lastre. API: no existe (P11 «después
  `bodyweight`, `ballast`»; sin ejercicios de calistenia).
- **Notas del Figma**: Qué ocurre «No hay discos ni barra. «Peso corporal» (silueta de una persona) y «Lastre» (disco
  para colgar) suman el peso total. La tarjeta Peso total muestra el lastre en vez de la barra con discos.» · Diseño
  «Mismos bloques que Desglose del peso: cambian el icono, la etiqueta y la foto.» · Producto «Peso corporal viene
  rellenado con el peso registrado en la app, pero se puede cambiar. Lastre también es editable: puede ser 0 o
  cualquier valor. Peso total = peso corporal + lastre.»

## UPL-09B.2 — Street Hit con lastre 0

- **Referencia**: Flujo 09B · r0c1 derecha / r0c2 (78 + 0 = 78 KG).
- **Notas del Figma**: «Con el lastre a 0, el peso total es solo el peso corporal. Tanto el peso corporal como el
  lastre se pueden editar siempre.» · Producto «Lastre a 0 es un valor válido en Street Hit.»

---

## UPL-10.1–10.5 — Ajustar el peso (teclado)

- **Referencia**: Flujo 10 · r0c1–r0c3, r1c1–r1c3. Descripción: «Discos y Barra se escriben con el teclado numérico
  del sistema. El total, el nivel y el tag de comparación con tu récord se actualizan con cada tecla. Incluye el error
  de discos vacíos y la hoja de ayuda de la «i».»
- **Estructura con teclado**: header «Subir Hit»; el contenido sube y quedan visibles la tarjeta Peso total, el
  Desglose y el aviso de pendientes; el teclado numérico del sistema ocupa la parte baja.
- **Secuencia**:
  - 10.1 (Tap en Discos): «Borde de foco, valor seleccionado y teclado numérico con «Siguiente».» (tecla de acción →).
  - 10.2 (Escribe 170): «Total 190 KG y tag actualizados con cada tecla.» («Superas tu récord · +17,5 kg»).
  - 10.3 (Tap en Siguiente): «El foco salta a Barra (20 KG por defecto); la tecla pasa a «Listo».» (tecla ✓).
  - 10.4 (Escribe 15): «Se escribe el peso de la barra (15 KG, p. ej. barra de mujer). El total y el tag se
    actualizan con cada tecla.» (185 KG, «+12,5 KG»).
  - 10.5 (Tap en Listo): «Teclado cerrado. Se redondea a 2,5 KG al salir del campo.»
- **Interacción**: Discos `ImeAction.Next` → Barra; Barra `ImeAction.Done` → cierra teclado y quita el foco. Tocar
  fuera también. Acepta «,» y «.» como separador decimal. Redondeo al múltiplo de 2,5 kg más cercano al perder el foco
  (en lbs: P13). El recálculo del total, nivel y tag es por tecla (sin esperar al redondeo).
- **Datos**: local (ver UPL-09.1).
- **Primera pantalla** (r0c0/r1c0): «Se abre con los valores de tu último Hit: 160 + 20 = 180 KG.»

## UPL-10.A1 — Error: discos vacíos

- **Referencia**: Flujo 10 · r0c4/r1c4, x 3580–3970 (Discos 0, Barra 20, total 20).
- **Estructura**: tile Discos con borde de error; línea «(!) Añade el peso de los discos» bajo el desglose; tarjeta
  sin nivel ni tag; «Grabar Hit» **deshabilitado** (gris claro, texto e iconos grises).
- **Notas del Figma**: «Error con icono, tag y nivel ocultos, Grabar Hit desactivado.»
- **Regla**: discos ≤ 0 o vacío → error. El API además exige total > 0 y pesos ≥ 0 (`RANK_LOAD_INVALID`, P11).
  «Guardar como registro» se ve activo en el dibujo (P15).

## UPL-10.A2 — Hoja «Cómo se calcula el peso»

- **Referencia**: Flujo 10 · r0c4–r0c5, r1c4–r1c5, x 4090–4480.
- **Estructura**: bottom sheet: asa; cabecera «Cómo se calcula el peso» + «Cerrar»; dos filas con miniatura (≈ 80 ×
  64, fondo gris, radio 8) + título negrita + descripción; sección «Ejemplo» (etiqueta gris) con tres filas separadas
  por divisores (etiqueta izquierda, valor derecha «120 KG», «20 KG», total **en rojo** «140 KG»); nota gris; Button
  primario «Entendido».
- **Textos**: «Cómo se calcula el peso»; «Cerrar»; «Discos»; «Suma de todos los discos, de los dos lados de la
  barra.»; «Barra»; «Encuentra el peso de la barra en su extremo.»; «Ejemplo»; «Discos · 2 × (25 + 20 + 10 + 5)»;
  «120 KG»; «Barra»; «20 KG»; «Total del Hit»; «140 KG»; «El total se redondea a 2,5 KG.»; «Entendido».
- **Interacción**: «Hoja de ayuda al tocar la «i» del desglose.» «Entendido»/«Cerrar»/arrastrar → cierra.
- **Datos**: estático (en lbs: P13).

---

## UPL-11.1 — Hoja «Registro guardado»

- **Referencia**: Flujo 11 · r0c1/r1c1 (y Flujo 12 r0c0, Flujo 13 r0c0).
- **Estructura**: bottom sheet alto sobre Subir Hit (velo): asa; enlace «Editar» arriba a la derecha (subrayado);
  círculo verde claro con check verde (≈ 56); título «Registro guardado» (condensada ≈ 26 pt); subtítulo gris
  «Sentadilla · 30 jun 2026»; **tag verde** «Nueva marca personal · +7,5 KG»; tres filas con divisor: «Peso discos»
  «160 KG», «Peso barra» «20 KG», «Peso total» «180 KG» (cifra roja); recuadro gris claro con título negrita «Es un
  registro, no un Hit» y texto; Button primario **negro** «Ver en mi progreso»; Button secundario contorno «Convertir
  en Hit».
- **Textos**: «Editar»; «Registro guardado»; «{Ejercicio} · {d MMM yyyy}» (fecha corta en español, «30 jun 2026»);
  «Nueva marca personal · +{Δ} KG»; «Peso discos»; «Peso barra»; «Peso total»; «Es un registro, no un Hit»; «Suma a
  tu progreso, pero no entra en el ranking. Para competir, añade un vídeo y conviértelo en Hit.»; «Ver en mi
  progreso»; «Convertir en Hit».
- **Estados**: tag según el resultado — «Etiqueta: Marca personal, Igualada, Inferior (sin etiqueta) o Primer
  registro.» Solo está dibujado «Nueva marca personal · +7,5 KG» (P30).
- **Interacción**: «Editar» → UPL-12.1. «Ver en mi progreso» → Progreso del ejercicio (destino exacto P32).
  «Convertir en Hit» → UPL-13.1. Arrastrar/atrás → cierra y queda en Subir Hit.
- **Datos**: `POST /api/metrics/strength/{exercise}/trainings` (v1, P14) con `{ load: [{type:"bar",weight},
  {type:"plates",weight}], unit, performedAt? }` («Guarda directamente el registro con los datos de Subir Hit
  (exercise, plates_kg, bar_kg, total_kg) y la fecha de hoy. No hay formulario intermedio.»). Responde
  `201 {success:true}` **sin id** (Huecos H6). El servidor guarda solo el total (D19): el desglose de la hoja sale de
  lo que escribió el usuario. Marca: «se compara con el mejor peso total del usuario en ese ejercicio (Hits y
  registros)» → `GET /api/v2/users/{miId}/progress` (`current` = mejor marca, incluye entrenamientos) leído **antes**
  de guardar. Tras guardar, invalidar Progreso/Métricas («El registro aparece en la gráfica con la leyenda
  «Registro».»).
- **Notas del Figma**: Diseño «Etiqueta: Marca personal, Igualada, Inferior (sin etiqueta) o Primer registro. «Ver en
  mi progreso» y «Convertir en Hit» son las acciones. Arriba a la derecha, el enlace «Editar».» · Desarrollo citado
  arriba · Producto «Hit = registro + vídeo. Registro = solo peso, sin vídeo. Si quiere otra fecha, puede editar el
  registro después.» · «El registro suma a tu progreso pero no entra en el ranking. Convertirlo en Hit requiere
  vídeo.»

## UPL-12.1 — Hoja «Editar registro»

- **Referencia**: Flujo 12 · r0c1/r1c1, x 1030–1420.
- **Estructura**: bottom sheet: cabecera «Editar registro» + «Cerrar»; «Ejercicio» + desplegable (Text Field con
  chevron, «Sentadilla»); recuadro gris «Peso total» / «Discos + barra» con «180 KG» a la derecha (calculado, no
  editable); dos Text Field en fila «Discos (KG)» «160» y «Barra (KG)» «20»; «Fecha» + Text Field «30/06/2026»;
  recuadro **azul claro** con icono (i) negro, título negrita «Sigue siendo un registro» y texto; Button primario
  «Guardar cambios».
- **Textos**: «Editar registro»; «Cerrar»; «Ejercicio»; «Peso total»; «Discos + barra»; «Discos (KG)»; «Barra
  (KG)»; «Fecha»; «dd/MM/yyyy»; «Sigue siendo un registro»; «Si cambias los pesos, se actualiza tu gráfica. No afecta
  al ranking.»; «Guardar cambios».
- **Interacción**: «Justo después de guardar, el modal muestra arriba a la derecha el enlace «Editar». El usuario lo
  toca para corregir el registro.» Total recalculado al escribir. «Guardar cambios» → UPL-12.2. Selector de fecha:
  no dibujado (date picker del sistema / del DS).
- **Datos**: `PATCH /api/metrics/strength/trainings/{trainingId}` (v1) `{ weight: total, load, unit, performedAt? }`
  (F6.7 del API: `load` manda sobre `weight`; el ejercicio no se cambia: H7, B20). «Abre la hoja «Editar registro» con
  los datos del registro recién creado (record_id).» **Android (F15.52)**: la misma hoja y lógica que Evolución
  (MTS-22.3, `StrengthRecordEditing`): se precarga con los discos, la barra y la fecha guardados; solo se redondea el
  campo que se cambia; «Guardar cambios» con total > 0 y discos ≥ 0, sin pasar el tope; sin cambios se cierra sin
  llamar al API. Si falla, el error va en un Alert de la hoja. Editar no enlaza el registro a un Hit (F15.47).
- **Notas del Figma**: Diseño «Misma hoja que «Nuevo registro» con el botón «Guardar cambios» y un aviso que recuerda
  que sigue siendo un registro.» · Desarrollo «PATCH del registro con los campos modificados. Se recalcula total_kg y
  la comparación con la marca personal.» · Producto «Editar un registro no lo convierte en Hit ni cambia su fecha de
  creación en el ranking.» · Diseño (12.0) «Enlace discreto en la esquina superior derecha del modal. No compite con
  «Ver en mi progreso» ni con «Convertir en Hit».» · Producto (12.0) «Permite corregir un fallo de dedo sin buscar el
  registro en la lista.»

## UPL-12.2 — Subir Hit con Snackbar «Registro actualizado»

- **Referencia**: Flujo 12 · r0c1–r0c2, r1c1 (x≈1540).
- **Estructura**: Subir Hit con un Snackbar oscuro (borde izquierdo verde, check blanco, «Registro actualizado»)
  encima de «Guardar como registro».
- **Notas del Figma**: «Se cierra la hoja y vuelve a Subir Hit con un toast «Registro actualizado».» · Diseño «Toast
  de éxito (Snackbar en Android) sin acción. Se muestra unos segundos.» · Desarrollo «Si la edición cambia la marca
  personal, la gráfica de Progreso se actualiza en la siguiente carga.» · Producto «Mismo comportamiento si el usuario
  edita desde la lista de registros (menú ⋯).»

## UPL-13.1 — Convertir un registro en Hit

- **Referencia**: Flujo 13 · r0c0–r0c1, r1c0–r1c1.
- **Interacción**: en UPL-11.1 «Convertir en Hit» → «Cierra el modal y abre Subir Hit con ejercicio, discos y barra
  del registro recién guardado.» → Subir Hit normal (ejercicio, discos 160, barra 20) → «Grabar Hit» y el flujo 09.
- **Notas del Figma**: Diseño «Es el segundo botón del modal. No compite con «Ver en mi progreso».» · «Es la pantalla
  de Subir Hit de siempre. «Guardar como registro» se mantiene por si el usuario cambia de idea.» · Desarrollo «El Hit
  se vincula al registro existente (record_id): al subirlo no se duplica el punto en la gráfica, el registro pasa a
  ser Hit.» · Producto «Hit = registro + vídeo. Convertir un registro en Hit es el camino al ranking oficial.» ·
  «Tras grabar y subir el vídeo, sigue el flujo normal de Grabar Hit y verificación.»
- **Datos**: `trainingId` (el id del registro que devolvió el API) se guarda en el `PendingHit` y va en
  `POST /v2/hits` (F6.7; F15.47); el servidor borra el registro al publicar el Hit (Huecos H8, resuelto).

---

## UPL-14.1 — Enlace «Hits pendientes» en Subir Hit

- **Referencia**: Flujo 14 · r0c0/r1c0.
- **Notas del Figma**: «Enlace «Hits pendientes»: solo aparece si hay Hits sin subir. Es un acceso directo a la
  sección de Ajustes.» · Flujo: «Hits que no se pudieron subir (fallo de subida o de conexión). El aviso «Tienes N
  Hits sin subir en Hits pendientes» de Subir Hit, que solo aparece si hay alguno, es un acceso directo a la pantalla
  Hits pendientes de Ajustes.»

## UPL-14.2 — Hits pendientes (lista)

- **Referencia**: Flujo 14 · r0c1; Ajustes/Flujo 05 · r0c1 (x≈1030).
- **Estructura**: fondo gris claro; header ← «Hits pendientes»; control segmentado «Ranking» (negro, seleccionado) /
  «Grupos» / «Eventos» (P7); contador gris «3 Hits sin subir»; tarjeta blanca (radio ≈ 12, sombra suave) con filas
  separadas por divisor: línea 1 «185 KG» (negrita) + «Peso muerto»; línea 2 gris «Ranking · 22/10/2026»; a la derecha
  Button pequeño rojo «Subir» y papelera negra.
- **Textos**: «Hits pendientes»; «Ranking»; «Grupos»; «Eventos»; «{n} Hits sin subir» (singular propuesto «1 Hit sin
  subir»); «{total} {UNIDAD}»; `{Ejercicio}`; «Ranking · {dd/MM/yyyy}»; «Subir».
- **Interacción**: tap en la fila → UPL-14.3 («Al tocar un Hit se reproduce su vídeo.»); «Subir» → reintento
  (pipeline); papelera → UPL-14.4. Atrás → a donde se vino (Subir Hit o Ajustes). Mientras uno se sube: no dibujado
  (propuesta: la fila desaparece de la lista porque pasa a activo y el progreso va en la notificación; P23).
- **Datos**: **solo local** (el servidor no lista pendientes). Fecha: `performedAt` (fecha de grabación, propuesta
  P34). Orden: más reciente primero (como el dibujo).
- **Notas del Figma**: «Hits sin subir por contexto (Ranking, Grupos, Eventos). Cada Hit solo se puede subir o borrar
  con la papelera.» · Desarrollo «Esta pantalla también se abre desde el aviso «Tienes N Hits sin subir» de Subir
  Hit: es un acceso directo (deep link) a la misma pantalla.» · Ajustes: «Punto de partida: en Ajustes, el usuario
  toca «Hits pendientes», que muestra cuántos Hits hay sin subir.» (contador rojo en la fila de Ajustes).

## UPL-14.3 — Reproducir un Hit pendiente

- **Referencia**: Ajustes/Flujo 05 · r0c1 derecha.
- **Estructura**: reproductor a pantalla completa negro; círculo blanco arriba a la izquierda (cerrar); ▷ blanco
  grande en el centro; abajo a la izquierda «185 KG · Peso muerto» (negrita blanca) y «Ranking · 22/10/2026» (gris).
- **Datos**: el fichero local.

## UPL-14.4 — Confirmar borrado

- **Referencia**: Ajustes/Flujo 05 · r0c2 (estado «Confirmación»).
- **Estructura**: Dialog del DS: icono (!) rojo-anaranjado; «¿Borrar este Hit?»; texto; botones «Cancelar» (contorno)
  y «Borrar» (destructivo rojo-anaranjado).
- **Textos**: «¿Borrar este Hit?»; «Se eliminará de tu dispositivo y no podrás recuperarlo.»; «Cancelar»; «Borrar».
- **Notas del Figma**: «Borrar pide confirmación para no perder un Hit sin querer.»
- **Android**: `HitPopup`/Dialog del DS, no `AlertDialog` de Material.

## UPL-14.5 — Sin Hits pendientes

- **Referencia**: Ajustes/Flujo 05 · r0c2–r0c3 (estado «Sin Hits»).
- **Estructura**: tres filas fantasma con borde discontinuo («1», «2», «3»), título «No tienes Hits pendientes»,
  texto gris centrado.
- **Textos**: «No tienes Hits pendientes»; «Cuando un Hit no se pueda subir, aparecerá aquí para que lo subas más
  tarde.»
- **Notas del Figma**: «Sin Hits pendientes aparece el estado vacío y el contador de Ajustes desaparece.»

---

## Huecos frente al API

| # | Qué pinta el diseño | Qué da el API | Propuesta |
|---|---|---|---|
| H1 | Modal: HitPoints «96,4 HP» con «↑ +6,2» | `HitDetail.hitPoints`; no hay HitPoints anteriores ni su diferencia | Añadir `hitPointsImprovement` (o `previousHitPoints`) a `HitDetail`, guardado al publicar como `improvement` (D25). Sin él, ocultar la línea |
| H2 | Nombre «Marcos Vidal» en el modal | v2 solo da `username` (P10 prohíbe `fullname`) | Usar `username` |
| H3 | Nivel del peso escrito y «Subes/Bajas de nivel» en cada tecla | Ningún endpoint calcula el nivel de un peso arbitrario | Copiar en la app la tabla `EXERCISE_LEVELS` de `src/utils/helpers/getLevels.js` (kg por ejercicio y género; nivel = `classify`) con un test que la compare con el backend; o `GET /v2/levels` |
| H4 | Récord para el tag de Subir Hit y la marca del registro | No hay «mi mejor marca en X» directo | Hit: `GET /v2/users/{miId}` `bests[]`; Hits + registros: `GET /v2/users/{miId}/progress` `current` (P5) |
| H5 | Modal sin marca personal y notificación «Puesto #9» | `position` = `null` si el Hit no es el que cuenta (D4) | Definir qué se pinta («Puesto —» o sin columna; notificación «Hit publicado» sin puesto) |
| H6 | «Editar» el registro recién guardado y «Convertir en Hit» con `record_id` | `POST /metrics/strength/{exercise}/trainings` responde `{success:true}` sin id | Responder `201 {id, weight, performedAt}` (cambio v1 declarado en `v1-expected-changes.json`) |
| H7 | Editar registro: cambiar **ejercicio** y desglose | `PATCH /metrics/strength/trainings/{id}` solo `weight` + `performedAt`; el servidor guarda solo el total (D19) | Cambio de ejercicio = borrar + crear, o ampliar el PATCH; desglose solo en local |
| H8 | «El Hit se vincula al registro existente (record_id): no se duplica el punto» | **Resuelto** (F6.7): `CreateHitRequest.trainingId?` (entero ≥ 1); el servidor borra el registro al publicar, en la misma transacción. La app lo manda desde F15.47 | — |
| H9 | Street Hit (peso corporal + lastre, Dominada/Muscle-up/Fondo) | Sin ejercicios ni tipos `bodyweight`/`ballast` (P11: «después») | Fuera de la 4.0.0 (P1) |
| H10 | Errores de la subida en segundo plano con motivo | Los códigos llegan, pero el diseño no tiene dónde mostrarlos | Pre-comprobar peso corporal antes de grabar (`GET /v2/users/{miId}.weight == null` → aviso `USER_BODYWEIGHT_REQUIRED`, copy del contrato §1 «Añade tu peso» / «Necesitamos tu peso corporal para calcular los HitPoints de tu HIT.»); `lastErrorCode` en la fila de pendientes (P24) |
| H11 | «PESO» en la revisión | Local | Hoja Comprobar peso con el vídeo local entero dentro del recorte (B55) |

## Preguntas y contradicciones del Figma

1. **Street Hit en la 4.0**: el Flujo 09B no lo marca como «después» y la hoja del Flujo 09 lista Dominada,
   Muscle-up y Fondo; el plan del rediseño lo deja para después y el API no lo soporta. Propuesta: ocultar Streethit
   en la hoja de la 4.0.0. (Flujo 09 r1c1; Flujo 09B; `sources.md` §A.)
2. **× del modal Hit publicado**: está en Storyboard (todos los fotogramas) y en Animaciones · Hit publicado · iOS
   (r0c0); no está en Flujo 09 r0c6 ni r0c8. ¿Lleva ×? ¿Qué hace el «atrás» de Android?
3. **Tu posición tras publicar**: el texto dice «#9 con 180 KG» y el dibujo pinta «#16 · 180 KG» (Flujo 09 r0c7,
   x≈6150). Se sigue el texto.
4. **Nivel del modal**: «Avanzado» para 180 kg de sentadilla, mientras Subir Hit pinta «Élite» para los mismos 180
   (Flujo 09 r0c1 vs r0c6). Con los umbrales del backend 180 kg = élite por peso y 96,4 HP = avanzado por HitPoints:
   ¿el modal usa `levelHitPoints`?
5. **Base del récord**: Flujo 10 r1c0 «tu mejor Hit en este ejercicio» vs Flujo 11 r1c1 «mejor peso total … (Hits y
   registros)». ¿Uno para Subir Hit y otro para el registro, o el mismo?
6. **Prioridad de tags** C1–C6 no definida; y el ejemplo C5 (190 kg «Subes de nivel» desde 172,5) no cambia de nivel
   con los umbrales reales (ambos élite) (Flujo 10 r1c2).
7. **Pestañas Grupos/Eventos** en Hits pendientes (Flujo 14 r0c1; Ajustes 05 r0c1) contradicen P2 (Comunidad sale).
   Propuesta: sin control segmentado; los Hits de grupo/evento guardados por la 3.x, ver 33.
8. Flujo 14 r1c1 dice «flujo 04 de Ajustes»; la pantalla es **Ajustes · Flujo 05**.
9. **Índice desfasado** (Indice/Área · Ranking): numera 08–13, llama «Guardar sin vídeo» a «Guardar como registro»,
   marca Hits pendientes «PENDIENTE DE TRABAJAR» y cita un «13 · Invitado y sesión» que no existe (y P3 quita el modo
   invitado).
10. **Tab bar con «Comunidad»** (4 pestañas) en todo el Flujo 09, contra P2 («La barra queda en 3 pestañas»).
11. «Press de banca» (Hits pendientes) vs «Press banca» (hoja de ejercicios). Un solo string. → **«Press de banca»
    (José, 2026-11-30, F15.37)**.
12. «180 kg» (DS · Notificación de subida) vs «180 KG» (Flujo 09, Documentación Live Activity). La notificación no
    aplica mayúsculas por estilo: ¿cuál?
13. **Imperial**: el Figma solo pinta KG. ¿Paso de redondeo en lbs (5 lb?), barra por defecto (45 lb?), ejemplo de la
    hoja de ayuda en lbs, «Discos (KG)» → «Discos (LBS)»?
14. **Sin Hit previo** (`last-load` = `null`): ¿Discos vacío o 0 y error inmediato, o el error solo tras tocar?
15. Con el error de discos vacíos, «Guardar como registro» se ve activo (Flujo 10 r1c4). ¿Se puede guardar un
    registro con solo la barra? ¿Barra 0 es válida?
16. **Salir sin publicar**: ← en la grabación y en Revisar Hit, × en Subir Hit con datos: ¿confirmación?, ¿se
    descarta o va a Hits pendientes? (no dibujado).
17. **Duración máxima** y aviso: no dibujados. Hoy 2:30; el servidor corta en 200 MB. ¿Se mantiene 2:30 y calidad
    720p?
18. **Permisos**: micrófono denegado (¿se graba sin audio? La guía de Ajustes pide los discos «con sonido») y cuándo
    pedir `POST_NOTIFICATIONS` (Android 13+); sin él la notificación no se ve.
19. **Graba tu Hit**: ¿la cámara ya está en vivo detrás de la guía o es una imagen? ¿Se puede cambiar de cámara
    **durante** la grabación? (en CameraX requiere grabación persistente, `asPersistentRecording()`).
20. **Recorte y segmentos**: ¿puede el recorte dejar fuera el pesaje? ¿«Inicio» puede ir antes del tap de «Pasar al
    levantamiento»? **Resuelta por diseño (2026-11-17)**: B55 y B42.
21. Revisar Hit: ¿qué hace «Peso»? ¿Compartir y denunciar están desactivados o sobran? (r0c4, iconos atenuados). «Peso»: B55; lo atenuado sigue abierto.
22. «Cómo grabar tu Hit»: destino no dibujado. Propuesta: la guía del ejercicio de Ajustes · Flujo 07 (pantalla del
    ejercicio).
23. **Una subida a la vez**: «Subir» en pendientes mientras otra sube, ¿cola o bloqueo con aviso?
24. **Motivo del error** en segundo plano (`USER_BODYWEIGHT_REQUIRED`, `RANK_LOAD_INVALID`, `PAYLOAD_TOO_LARGE`): el
    contrato dice «Pide completar el peso» / «Vuelve a Ajustar el peso», pero el diseño solo tiene «No se pudo subir
    tu Hit». ¿Dónde y con qué texto?
25. **Progreso dentro de la app en Android 8–15**: sin chip de sistema, el Figma no dibuja ningún indicador en la app.
    ¿Basta con la notificación? **Sí (F15.23, José 2026-11-30)**: sin chip de la app.
26. **Primer Hit** (`improvement` y `previousPosition` `null`): ¿es «Nueva marca personal» con animación completa?
    ¿Y el modal sin marca personal (no dibujado)?
27. Si la subida termina con la app en segundo plano, ¿se enseña el modal al volver a la app aunque no se toque la
    notificación?
28. **Hápticos en Android**: la Documentación solo nombra `CONFIRM`. Propuesta: `CLOCK_TICK` por cifra,
    `VibrationEffect.EFFECT_HEAVY_CLICK` en el impacto, `CONFIRM` en el sello.
29. **Contador proporcional**: el ejemplo de Street Hit (0, 5, 12, 20…) no usa las fracciones de 180. ¿Fracciones
    fijas de 180? ¿Cómo se muestran pesos con decimal (172,5) en los pasos intermedios?
30. Textos de las otras etiquetas de «Registro guardado» (Igualada, Primer registro): no dibujados.
31. Editar registro permite cambiar el ejercicio (desplegable): ¿se mantiene, dado que el API no lo permite?
32. «Ver en mi progreso»: ¿pestaña Progreso del perfil o Métricas · Fuerza del ejercicio?
33. **Hits guardados por la 3.x** (formato viejo: total sin desglose, `performedAt` = segundo del vídeo, contexto
    grupo/evento): ¿se migran (barra 20 + discos resto como P12, `weighInEnd = liftStart = performedAt`) o se borran?
    ¿Y `HIT_NOT_FOUND` al reintentar uno publicado y luego borrado?
34. Fecha de la fila de pendientes: ¿de grabación o del fallo?
35. El README asigna `Pantallas Especiales/02 · Ver Hit` a `upload.md`, pero es el visor en iPhone Duo/iPad (Comprobar
    peso en panel lateral): no es subida. No se documenta aquí; propuesta: `ranking.md`/`adaptive.md`.
36. FAB desde una pestaña **Official** del Ranking: ¿qué ejercicio se preselecciona? (hoy sale un aviso «no es un
    ejercicio»).
37. Foto de Street Hit: Documentación «barra de dominadas que cruza el borde superior» vs Animaciones iOS «foto con
    lastre, sin barra».

## Código Android actual

| Fichero | Hoy | 4.0 |
|---|---|---|
| `presentation/feature/hit/HitUploadSheet.kt` (+ `HitUploadViewModel.kt`) | FAB + bottom sheet «Registra tu HIT» (peso total) y aviso de pestaña oficial | **Se borra**: Subir Hit pasa a pantalla completa (UPL-09.1) con `SubirHitViewModel` nuevo (ejercicio, discos, barra, `last-load`, récord, nivel, validación). El FAB pasa al DS (`HbFab`). `TutorialVideoDialog` puede servir para «Cómo grabar tu Hit» |
| `RecordHitScreen.kt` / `RecordHitViewModel.kt` | CameraX (Recorder HD, cambio de lente, permisos, contador, corte a 2:30); el VM tiene una subida directa v1 (`uploadHit`, `videoMidpointSeconds`) | **Se adapta**: se reutiliza el montaje de CameraX, permisos y contador; se rehace la UI (UPL-09.3–09.5: guía, HUD, Botón grabar de 3 estados, barra de dos tramos, rejilla, marco rojo) y se añaden `clientHitId`, `performedAt` y `weighInEnd`. Se borra la subida del VM |
| `EditVideoScreen.kt` / `EditVideoViewModel.kt` | «Divide el vídeo en dos partes»: recorte + pin (`performedAt` = segundo del pin), subida, editar Hit subido, guardar para luego, descargar | **Se adapta** a Revisar Hit (UPL-09.6): se reutilizan `generateFrames`, `trimVideo` (Media3) y `ensureIosCompatible`; el pin pasa a ser **Inicio** (`segments.liftStart`, ±1 s). Fuera: contextos grupo/evento, `performedAt` como segundo, subida en el VM. Editar un Hit publicado = `PATCH /v2/hits/{id}` `{segments}` (pantalla de `profile.md`). Descargar a galería no está en el Figma |
| `core/upload/HitUploadManager.kt` | Subida multipart v1 (`ranking/uploadhit`) con `clientRequestId`, una a la vez, espera de red, notificaciones de resultado | **Se adapta**: pipeline v2 (POST `/v2/hits` → PUT S3 con progreso → `complete`; `upload-url`, `RANK_HIT_EXPIRED`, cancelar con `DELETE ?onlyPending=true`); se mantiene una-a-la-vez y `waitForConnection`. Publica un evento para el modal (UPL-09.9) |
| `core/upload/HitUploadService.kt` | Foreground service `dataSync`, canal `hit_upload_v3` | **Se mantiene** con notificación nueva: plantillas del sistema, `ProgressStyle` + promocionada en API 36, canal de resultados de importancia alta (heads-up). Al cambiar la config, subir el id del canal. **Hoy (4.0)**: `core/upload/UploadNotifications.kt` + `UploadWorker` (F5.2c; 8 estados y canales en F15.8). |
| `core/upload/UploadNotification.kt` | `RemoteViews` a medida | **Se borra** (DS: «Sistema puro»; solo icono y acento) |
| `data/local/SavedHitStore.kt` + `domain/model/SavedHit.kt` | Índice JSON + vídeo en `filesDir/saved_hits/`; `lift`, `performedAt` (segundo), contexto, `clientRequestId`, `reconcile()` | **Se adapta** a `PendingHit` (modelo de arriba): escritura atómica, estados nuevos, migración o limpieza de los guardados por la 3.x (P33) |
| `SavedHitsScreen.kt` / `SavedHitsViewModel.kt` | «HITS guardados» con filtro por contexto, borrar, reintentar | **Se rehace** como Hits pendientes (UPL-14.2–14.5); deep link interno `hitbosss://savedhits` → nuevo destino de Hits pendientes (lo usa «Ver» de la notificación) |
| `HitVideoBranding.kt`, `HitVideoEffects.kt`, `HitActions.kt` | Exportación para compartir (clip desde `performedAt` + outro) | Pasan a Compartir Hit (`profile.md`); el clip debe empezar en `segments.liftStart` (o `performedAt` 3.x en Hits viejos sin `segments`) |
| `HitVideoDialog.kt`, `VideoCache.kt` | Visor de Hits | Visor → `ranking.md`; el seek usa `segments.liftStart` |
| `data/remote/HitbosssApi.kt` | v1: `ranking/uploadhit` multipart; `createTraining` con `weight` | Nuevo cliente v2: `createHit`, `renewUploadUrl`, `completeHit`, `deleteHit(onlyPending)`, `getHit`, `getLastLoad`; cliente OkHttp aparte **sin** interceptor de auth para el PUT a S3. `CreateTrainingRequestDto` gana `load`. `uploadhit` se deja de usar |
| `domain/util/WilksCalculator.kt` | HitPoints en la app (se enviaban al subir) | Ya no se usa al subir (HitPoints en servidor, C12); sigue para la calculadora |
| `.claude/specs/features/feature-hit-pipeline.md` | `performedAt` = segundo del vídeo; idempotencia `clientRequestId` | **Actualizar**: `performedAt` v2 = fecha de grabación (D5) y el segundo va en `segments.liftStart`; idempotencia por `clientHitId`; se mantiene el remux (audio AAC, rotación) |
