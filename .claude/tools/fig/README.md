# fig — medidas, colores y tipografías desde los .fig de la 4.0

Lee `assets-4.0/HITBOSSS SCOPE.fig` (pantallas, exportado el 2026-12-02) y `assets-4.0/HITBOSSS LIBRARY.fig` (Design
System, del 2026-11-28), los dos ignorados por git, y saca por marco el árbol **resuelto** (instancias con master, overrides, cambios de variante,
propiedades de texto y visibilidad, y las medidas que el Figma recalcula tras el auto-layout) con:

- tamaño y posición de cada nodo, en **dp** (1 px del Figma = 1 dp: los marcos de pantalla miden 390 de ancho);
- auto-layout: dirección, `gap`, padding (arriba/dcha/abajo/izda), alineación, tamaño fijo/hug, hijos con `grow`,
  `stretch` o posición absoluta;
- radios, bordes (grosor por lado, dentro/fuera, color), rellenos (color + variable o estilo; degradados; imagen),
  sombras y desenfoques;
- texto: contenido, familia, peso, tamaño, interlineado, tracking, mayúsculas, subrayado, alineación, color y el
  **estilo de texto** de la LIBRARY (`[Label/M/Bold]`);
- las variables enlazadas a medidas (`vars{stack_spacing=space/xs, …}`).

Solo es una herramienta de desarrollo: no la usa la app ni toca `app/build.gradle.kts`.

## Instalar (una vez)

Node ≥ 18. Las dependencias (`kiwi-schema`, `pako`, `fzstd`) quedan en `.claude/tools/fig/node_modules/`, ignorado
por git:

```bash
(cd .claude/tools/fig && npm ci)
```

## Uso

```bash
.claude/tools/fig/fig dump RNK-07.1                    # id de pantalla de las specs (busca en Flujos · Android)
.claude/tools/fig/fig dump "Ranking/Android/07.1"      # ruta: página/…/marco (cada trozo, por nombre o prefijo)
.claude/tools/fig/fig dump 14412:480729 --depth 3      # por id de nodo; --depth corta el árbol
.claude/tools/fig/fig dump RNK-07.1 --abs              # @x,y respecto al marco raíz (por defecto, respecto al padre)
.claude/tools/fig/fig dump RNK-07.1 --json             # el mismo árbol en JSON
.claude/tools/fig/fig find "Comprobar peso"            # nodos por nombre (--text: por contenido; --type, --in, --limit)
.claude/tools/fig/fig find RNK-07.2                    # candidatos de un id o una ruta
.claude/tools/fig/fig usage "Figure/M/ExtraBold"       # dónde se usa un estilo o una variable (--in <página>)
.claude/tools/fig/fig --lib dump "Button/Type=Primary, Size=L, State=Default"   # componente de la LIBRARY
.claude/tools/fig/fig tokens                           # variables (con modos Light/Dark) y estilos de la LIBRARY
.claude/tools/fig/fig ds-check                         # tokens de la app frente a la LIBRARY (tablas Markdown)
.claude/tools/fig/fig aliases                          # nombres de variable del SCOPE ↔ tokens de la LIBRARY/app
.claude/tools/fig/fig selftest                         # comprobaciones de la herramienta con los dos .fig
```

`--lib` / `--scope` / `--file F.fig` eligen el fichero (por defecto SCOPE; `tokens` usa la LIBRARY). Cada orden
descodifica el .fig de nuevo (~2 s el SCOPE).

**Ids de pantalla.** `RNK-07.1` → página Ranking, «Flujos · Android», marco cuyo nombre empieza por «07.1 ·». Prefijos:
LOG Login · RNK y UPL Ranking · PRF Perfil · SET Ajustes · MTF y MTS Métricas · SHR Sharering · TUT Tutoriales ·
ANI Animaciones · ADP Pantallas Especiales. **Ojo**: la numeración de algunas specs no es la del Figma del 2026-11-28
(Ajustes se renumeró, `settings.md` § «Numeración del Figma»; los `UPL-09.x` no siguen los marcos «09.x»). Si hay
varios candidatos, `dump` usa el primero y lista los demás en stderr; si no es el que buscas, `fig find` y el id del
nodo.

## Cómo leer el árbol

```
[I] «Button» ⟵ Button › Type=Tertiary, Size=S, State=Default, Icon only=No · 99×28 @275,12 · row gap 4 pad 0/12/0/12
    main CENTER cross CENTER FIXED/FIXED · radio 8 · borde t1 r1 b1 l1 inside #CCCCCC (border/interface/strong)
  T «Label» · 73×16 @13,6 · Barlow Bold 13/16 ls 0.52 (4%) UPPER #111111 (content/interface/primary) [Label/M/Bold]
      "Ver perfil"
```

- `[I]` instancia (`⟵ set › variante` del master), `T` texto; `(icono)`: instancia o grupo que solo tiene vectores.
- `ancho×alto @x,y`; `row`/`column` = auto-layout; `gap auto` = `SPACE_BETWEEN`; `FIXED/HUG` = tamaño en el eje
  principal / en el cruzado.
- Colores en `#RRGGBB[AA]`, `×0.6` = opacidad del relleno; entre paréntesis la variable. Las pantallas del SCOPE usan
  copias con nombres antiguos (`content/interface/primary`): `fig aliases` da su token (`contentPrimary`).
- Texto: `familia peso tamaño/interlineado ls tracking-en-dp (en %)`.

## Límites conocidos

- Las capas ocultas no salen (`--hidden` las enseña). Los vectores no se listan (`--shapes`).
- **Manda la variable.** Cada color con variable se resuelve en el modo (Light/Dark, Android/iOS) que fija el marco o
  el antepasado más cercano (o un override de instancia); si nada lo fija, el primero (Light). El hex guardado en el
  relleno puede estar desfasado (el Glass «Ver todos» de 09.1 guarda #FFFFFF y en su modo Dark es #1C1C1C). Si la
  variable no se puede resolver, sale el hex guardado marcado «(…, hex guardado)»: no corrijas colores con ese valor
  sin mirar el PDF. El oscuro de una pantalla dibujada en claro, con `fig tokens`.
- Las medidas son las del Figma: el `HbText` de la app ya iguala la caja de texto (`lineHeight × líneas`).
- `selftest` comprueba nodos concretos del SCOPE del 2026-12-02 y la LIBRARY del 2026-11-28; con un .fig nuevo puede
  que haya que actualizarlo. Al cambiar de .fig, los ids de **marco** de los flujos se han mantenido; los de
  **componente** (y sus capas) a veces cambian (en el del 2026-12-02, 341 de 2282, sobre todo `Pantalla / …`, `Hoja / …`
  y `Button`): comprueba el id con `fig dump` y, si no aparece, búscalo con `fig find`
  (`.claude/specs/4.0/design/figma-2026-12-02.md` §3).
- `selftest`, `aliases` y `ds-check` **no respetan `--file`** (ni `--lib`/`--scope`): leen siempre
  `assets-4.0/HITBOSSS SCOPE.fig` y `HITBOSSS LIBRARY.fig`. Para pasarlos por otro .fig, llama al módulo desde
  `node` (`require('./selftest')({ scope, lib }, repo)`, o `scopeAliases` de `ds-check.js`).

## Ficheros

`fig` (envoltorio) · `fig.js` (órdenes) · `load.js` (zip → `canvas.fig` → kiwi + deflate/zstd) · `resolve.js`
(instancias y propiedades visuales) · `ds-check.js` (comparación con el DS de la app) · `selftest.js`.
