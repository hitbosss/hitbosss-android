#!/usr/bin/env python3
"""Material Symbols Sharp -> vector drawables de Android (sin dependencias en la app).

  symbols.py NAME[:fill][:wWEIGHT][:oOPSZ] ... [--out app/src/main/res/drawable]

  ej.: symbols.py arrow_upward add:fill tune:w300 search:o48   (son nombres de icono; no hay subcomandos)

Descarga el SVG oficial de github.com/google/material-design-icons (symbols/web/<name>/materialsymbolssharp/)
y escribe `ic_ms_<name>[_fill][_w<weight>][_o<opsz>].xml` (24 dp, viewport 960, color negro: se tiñe con
`tint`/`Icon`). Peso por defecto 400, relleno 0, grado 0, tamaño óptico 24 (lo que diga foundations.md manda).
`:o48` (o 20/40) toma el dibujo de ese tamaño óptico y lo pinta igualmente a 24 dp: el Figma de la 4.0 dibuja así
muchos iconos de contorno (trazo más fino); son los `ic_ms_*_o48` que usa `HbIcons`.
Nombres = los del catálogo de Material Symbols (fonts.google.com/icons), en minúsculas con guiones bajos.
"""
import argparse
import os
import re
import sys
import urllib.request

BASE = "https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web"


def fetch(name, fill, weight, opsz=24):
    # El repo usa: name_24px.svg, name_fill1_24px.svg, name_wght300_24px.svg, name_wght300fill1_24px.svg
    # (y lo mismo con _20px, _40px y _48px para los otros tamaños ópticos)
    variant = (f"_wght{weight}" if weight != 400 else "") + ("fill1" if fill and weight != 400 else "_fill1" if fill else "")
    url = f"{BASE}/{name}/materialsymbolssharp/{name}{variant}_{opsz}px.svg"
    try:
        with urllib.request.urlopen(url, timeout=20) as r:
            return r.read().decode()
    except Exception as e:
        sys.exit(f"{name}: no se pudo descargar {url} ({e}). ¿Existe ese nombre/variante en Material Symbols?")


def to_vector(svg):
    m = re.search(r'viewBox="([-\d. ]+)"', svg)
    vx, vy, vw, vh = (float(v) for v in m.group(1).split())
    paths = re.findall(r'<path[^>]*\sd="([^"]+)"', svg)
    if not paths:
        sys.exit("SVG sin <path>")
    body = "\n".join(f'        <path android:fillColor="#FF000000" android:pathData="{d}" />' for d in paths)
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- Material Symbols Sharp (Apache 2.0). Generado con .claude/tools/symbols.py: no editar a mano. -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="24dp" android:height="24dp"\n'
        f'    android:viewportWidth="{vw:g}" android:viewportHeight="{vh:g}">\n'
        f'    <group android:translateX="{-vx:g}" android:translateY="{-vy:g}">\n{body}\n    </group>\n'
        "</vector>\n"
    )


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("icons", nargs="+")
    p.add_argument("--out", default="app/src/main/res/drawable")
    a = p.parse_args()
    os.makedirs(a.out, exist_ok=True)
    for spec in a.icons:
        parts = spec.split(":")
        name, fill, weight, opsz = parts[0], "fill" in parts[1:], 400, 24
        for x in parts[1:]:
            if x.startswith("w"):
                weight = int(x[1:])
            elif x.startswith("o"):
                opsz = int(x[1:])
        res = (f"ic_ms_{name}" + ("_fill" if fill else "") + (f"_w{weight}" if weight != 400 else "")
               + (f"_o{opsz}" if opsz != 24 else ""))
        path = os.path.join(a.out, res + ".xml")
        with open(path, "w") as f:
            f.write(to_vector(fetch(name, fill, weight, opsz)))
        print(path)


if __name__ == "__main__":
    main()
