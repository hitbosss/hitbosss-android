# 4.0 — Specs de diseño (sacadas del Figma)

> Una spec por área. Dicen **qué** hay que construir pantalla a pantalla y componente a componente, con los
> textos exactos y de dónde sale cada dato. El **cómo** (arquitectura, tareas, pruebas) está en `../`.
> Si una spec y el Figma no coinciden, manda el Figma: se corrige la spec y se anota en `../STATUS.md`.

## Fuente

- PDFs originales: `/Users/joselopez/Documents/Fitboss/Remodelacion/Figma/Scope/` (280 lienzos, 528 MB).
- **Referencia navegable** (lo que se lee): `/Users/joselopez/Documents/Fitboss/Remodelacion/Figma/Scope-ref/`.
  Una carpeta por PDF con:
  - `text.md`: el texto real del PDF agrupado por tesela, línea a línea con su `[x,y]` en pt. **Es la fuente de
    los textos** (strings.xml). Ojo: el texto va sin las mayúsculas que aplica el estilo («Sentadilla» se pinta
    «SENTADILLA»); las mayúsculas las pone el estilo de texto, no el string.
  - `overview.jpg`: el lienzo entero reducido, para orientarse.
  - `tiles/rRcC.jpg`: teselas de 1200 px (escala 1.25: 1 pt = 1.25 px) con 100 px de solape. Fila R, columna C.
    Las vacías no existen.
  - `INDEX.md` en la raíz: todos los PDFs con su tamaño y número de teselas.
- Zoom de una zona (en pt, como `text.md`), p. ej. para medir un componente:
  `python3 .claude/tools/figma_ref.py zoom "<ruta al PDF original>" X Y W H --scale 3 --out /tmp/z.png`
  y leer la imagen.

Cómo están dibujados los flujos (de `Indice/Portada`): cada flujo es una acción del usuario de principio a fin.
Las **etapas** van en barras rojas («01 Ranking»); las de **estados y casos límite** en rojo suave («A Estados y
casos límite»). Sobre cada pantalla, a la derecha, su **estado** (Happy path, Cargando, Error, Vacío, Invitado…).
Debajo, la tarjeta **«Qué ocurre»** y, si hace falta, notas **Diseño**, **Desarrollo** y **Producto**: son
requisitos, se copian literales en la spec.

El Figma dibuja casi siempre el marco de iPhone (390 × 844 pt, 9:41) y documenta Android en las fichas del
Design System y en pantallas propias (`Login/9 flujos · 48 pantallas · Android`, `Notificación de subida ·
Android`, iconos Material Symbols Sharp). **Android usa 390 × 844 dp como referencia compact**; las medidas en pt
del Figma se traducen 1:1 a dp. Lo que el Figma marque como solo iOS (Live Activity, Liquid Glass, SF Symbols,
Dynamic Island) tiene su equivalente Android en el propio Figma: se usa ese.

## Ficheros

| Fichero | Área | Fuente (carpetas de Scope-ref) |
|---|---|---|
| `foundations.md` | Tokens: color claro/oscuro, tipografía, espacio, radios, elevación, iconos, marca | Design System/Foundations, Design System/Brand, Indice |
| `ds-actions.md` | Button, FAB, Botón grabar, Botón social, Tab Bar · Subir hit, Chip, Segmented Control, Tab Item, Tag, Badge | Design System/Buttons, Chips and tabs, Tags and badges |
| `ds-forms.md` | Text Field, Search Field, Checkbox, Radio, Switch, Stepper, Option Row, Exercise Selector, notificaciones | Design System/Form Controls, Notificacions |
| `ds-content.md` | Cards (Hero, Stat, Ficha de estadísticas, Visor · Foto de perfil, Group/Event Card) y Lists (Avatar, List Item, Person Row, Comment Row, Section Header, Divider) | Design System/Cards, Lists |
| `ds-navigation-feedback.md` | Header, Sheet Header, Tab Bar, Tab Bar Item, Page Indicator, Status Bar; Alert, Dialog, Toast, Empty State, Skeleton, Spinner, Progress Bar | Design System/Navigation, Feedback |
| `ranking.md` | Ranking: pantalla inicial, ejercicios, filtros, scroll, Tu puesto, **Ver Hit y Comprobar peso**, foto; componentes de ranking | Ranking (Flujos 01–08, Exploración), Design System/ranking |
| `upload.md` | Subir un Hit (y Street Hit, fuera de la 4.0.0), ajustar el peso, guardar como registro, editar/convertir registro, Hits pendientes, Hit publicado, notificación de subida | Ranking (Flujos 09–14), Animaciones (Hit publicado, Live Activity/notificación) |
| `login.md` | Primera apertura, iniciar sesión, errores, Google/Apple, crear cuenta, configurar perfil, recuperar contraseña, novedades; splash; tutoriales | Login, Animaciones (Splash), Tutoriales |
| `profile.md` | Mi ficha, mi progreso, compartir perfil, ajustes, ranking global, perfil de otro, opciones, foto; compartir Hit | Perfil, Animaciones (Compartir Hit) |
| `metrics-physical.md` | Métricas · Físico (peso, músculo, grasa, objetivos, registros, fotos) | Metricas/Fisico |
| `metrics-strength.md` | Métricas · Fuerza (ejercicio, módulos, objetivos, registros) | Metricas/Fuerza |
| `settings.md` | Ajustes (13 flujos) | Ajustes |
| `adaptive.md` | Pantallas especiales: plegables y tablets (window size classes) | Pantallas Especiales (00–04, también 02 · Ver Hit) |

## Ids

- Pantallas: `<ÁREA>-<flujo>.<n>`, p. ej. `RNK-01.1` (Ranking, flujo 01, primera pantalla). Áreas: `LOG`, `RNK`
  (Ver Hit es `RNK-07`), `UPL`, `PRF`, `MTF` (físico), `MTS` (fuerza), `SET`, `TUT`, `ANI`, `ADP`. Las tareas citan estos ids.
- Componentes del Design System: el nombre del Figma (`Button`, `Ranking Card`, `Tu posición`…). En Compose,
  `Hb` + nombre en inglés sin espacios (`HbButton`, `HbRankingCard`, `HbYourPosition`).

## Plantilla de una spec de área (pantallas)

```
# Diseño 4.0 — <Área>
> Fuente: <carpetas>. Leído: <lista de PDFs>. Última revisión: <fecha>.

## Resumen
Qué hace el área, cómo se entra y se sale, qué pantallas tiene. Diagrama de navegación si ayuda (mermaid).

## Inventario
| Id | Pantalla | PDF · teselas | Estados dibujados |

## <Id> — <Nombre>
- **Referencia**: PDF, teselas y coordenadas (pt) del marco.
- **Estructura** (de arriba abajo): componentes del DS con su variante (Header large con búsqueda, Chip filtro
  seleccionado…) y medidas que no salgan del DS.
- **Textos** (exactos, es): cada literal con su papel; los dinámicos con su forma (`{n} competidores`).
- **Estados**: cargando / vacío / error / sin conexión / casos límite, tal como los dibuja el Figma.
- **Interacción y navegación**: qué se toca, adónde va, gestos, animaciones y duraciones.
- **Datos**: de qué endpoint y campo sale cada dato (API v2 o v1 que sigue), o si es local.
- **Notas del Figma**: «Qué ocurre», Diseño, Desarrollo, Producto (literales).
- **Android**: diferencias con iOS que marque el Figma.

## Huecos frente al API
Datos que el diseño pinta y el contrato v2 no da (o al revés), con propuesta.

## Preguntas y contradicciones del Figma

## Código Android actual
Qué hay hoy para esta área (rutas) y qué se reutiliza, se adapta o se borra.
```

Para las specs del Design System, cada componente lleva: para qué sirve y cuándo no; anatomía; variantes y
propiedades (tipo, tamaño, estado); medidas (alto, padding, radio, icono, tipografía) y tokens de color por
estado en claro y oscuro; comportamiento (pulsado, deshabilitado, foco, animación); accesibilidad; lo propio de
Android (equivalente Material 3); y la **API Compose propuesta** (`@Composable fun HbButton(...)`).

## Estado de las specs (2026-11-17)

Las 13 están escritas leyendo el texto y **todas** las teselas de cada PDF, con medidas sacadas del vector de los
PDFs donde el Figma no rotula. Cada una acaba con «Huecos frente al API», «Preguntas y contradicciones del Figma» y
«Código Android actual». Las preguntas tienen respuesta por defecto en `../00-decisions.md` §4 (B1–B53); los huecos
del API están reunidos en `../05-api-gaps.md`.
