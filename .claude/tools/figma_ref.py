#!/usr/bin/env python3
"""Referencia navegable de los PDFs del Figma (4.0).

Los PDFs exportados del Figma son lienzos enormes (hasta 7600x7100 pt) con varias pantallas, notas y flechas.
Este script los convierte en algo que un agente puede leer sin perder detalle:

  build  SRC OUT      Para cada PDF de SRC crea OUT/<ruta sin .pdf>/ con
                        overview.jpg  vista entera reducida (máx. 1800 px) para orientarse
                        tiles/rRcC.jpg teselas de 1200 px a escala 1.25 (1 pt = 1.25 px), con 100 px de solape;
                                       las teselas vacías (solo fondo) no se guardan
                        text.md       el texto real del PDF agrupado por tesela, línea a línea con su [x,y] en pt
                      y OUT/INDEX.md con todos los PDFs.
  zoom   PDF X Y W H [--scale 3] [--out f.png]
                      Renderiza solo esa zona (en pt, origen arriba a la izquierda, como en text.md) a más
                      resolución (~1 s). Sin --out: build/figma-check/zoom.png del repo (ignorado por git).
  compare PDF X Y W H SHOT.png [--out f.png]
                      Pone la zona del Figma (escala 3 = xxhdpi) y una captura (Roborazzi o emulador) lado a lado,
                      a la misma altura, para revisar la paridad visual. Sin --out: build/figma-check/compare.png.

El texto de text.md es el del diseño ANTES de las transformaciones de mayúsculas del Figma: «Sentadilla» en el
texto se pinta «SENTADILLA» en la imagen. Para strings.xml vale el texto; las mayúsculas las pone el estilo.

Requiere Ghostscript (`gs`) y Pillow. Sin más dependencias.
"""
import argparse
import html
import json
import os
import re
import subprocess
import sys
import tempfile
from concurrent.futures import ThreadPoolExecutor

from PIL import Image, ImageStat

Image.MAX_IMAGE_PIXELS = None

SCALE = 1.25          # px por pt en las teselas
TILE = 1200           # px
OVERLAP = 100         # px
OVERVIEW_MAX = 1800   # px


def media_box(pdf):
    out = subprocess.run(
        ["gs", "-q", "-dNODISPLAY", "-dNOSAFER", "-c",
         f"({pdf}) (r) file runpdfbegin 1 pdfgetpage /MediaBox pget pop == quit"],
        capture_output=True, text=True, check=True).stdout
    nums = [float(n) for n in re.findall(r"-?\d+(?:\.\d+)?", out)]
    return nums[2] - nums[0], nums[3] - nums[1]


def render(pdf, png, dpi):
    subprocess.run(["gs", "-q", "-dNOPAUSE", "-dBATCH", "-sDEVICE=png16m", f"-r{dpi}",
                    "-dTextAlphaBits=4", "-dGraphicsAlphaBits=4", "-o", png, pdf], check=True)


def render_region(pdf, x, y, w, h, scale, png):
    """Renderiza solo la zona (pt, origen arriba-izquierda): ~1 s frente a minutos del lienzo entero a escala 3."""
    _, page_h = media_box(pdf)
    y_bottom = page_h - y - h  # PageOffset va en coordenadas PDF (origen abajo-izquierda); verificado con Flujo 09
    subprocess.run(["gs", "-q", "-dNOPAUSE", "-dBATCH", "-sDEVICE=png16m", f"-r{72 * scale}",
                    f"-g{round(w * scale)}x{round(h * scale)}", "-dFIXEDMEDIA",
                    "-dTextAlphaBits=4", "-dGraphicsAlphaBits=4", "-o", png,
                    "-c", f"<</PageOffset [{-x} {y_bottom}]>> setpagedevice", "-f", pdf], check=True)


def text_lines(pdf):
    """Líneas de texto con su caja en pt (origen arriba a la izquierda)."""
    with tempfile.NamedTemporaryFile(suffix=".xml", delete=False) as f:
        tmp = f.name
    try:
        subprocess.run(["gs", "-q", "-dNOPAUSE", "-dBATCH", "-sDEVICE=txtwrite", "-dTextFormat=1",
                        "-o", tmp, pdf], check=True)
        raw = open(tmp, encoding="utf-8", errors="replace").read()
    finally:
        os.unlink(tmp)
    lines = []
    for line in re.findall(r"<line>(.*?)</line>", raw, re.S):
        spans = []
        for bbox, body in re.findall(r'<span bbox="([^"]+)"[^>]*>(.*?)</span>', line, re.S):
            x0, y0, x1, y1 = (float(v) for v in bbox.split())
            chars = "".join(html.unescape(c) for c in re.findall(r'c="([^"]*)"', body))
            if chars.strip():
                spans.append((x0, y0, x1, chars))
        if not spans:
            continue
        spans.sort()
        text, last_x1 = "", None
        for x0, _, x1, chars in spans:
            if last_x1 is not None and x0 - last_x1 > 4 and not text.endswith(" "):
                text += "  "
            text += chars
            last_x1 = x1
        lines.append((spans[0][0], spans[0][1], re.sub(r"[ \t]+$", "", text)))
    return lines


def tile_grid(w_px, h_px):
    step = TILE - OVERLAP
    xs = list(range(0, max(1, w_px - OVERLAP), step)) or [0]
    ys = list(range(0, max(1, h_px - OVERLAP), step)) or [0]
    return xs, ys


def is_blank(img):
    stat = ImageStat.Stat(img.convert("L"))
    return stat.stddev[0] < 2.0


def build_one(pdf, rel, out_root):
    out_dir = os.path.join(out_root, os.path.splitext(rel)[0])
    tiles_dir = os.path.join(out_dir, "tiles")
    os.makedirs(tiles_dir, exist_ok=True)
    w_pt, h_pt = media_box(pdf)
    with tempfile.TemporaryDirectory() as tmp:
        png = os.path.join(tmp, "full.png")
        render(pdf, png, 72 * SCALE)
        img = Image.open(png).convert("RGB")
    w_px, h_px = img.size

    ov = img.copy()
    ov.thumbnail((OVERVIEW_MAX, OVERVIEW_MAX))
    ov.save(os.path.join(out_dir, "overview.jpg"), quality=85)

    xs, ys = tile_grid(w_px, h_px)
    step = TILE - OVERLAP
    tiles = []
    for r, y in enumerate(ys):
        for c, x in enumerate(xs):
            box = (x, y, min(x + TILE, w_px), min(y + TILE, h_px))
            crop = img.crop(box)
            name = f"r{r}c{c}"
            blank = is_blank(crop)
            if not blank:
                crop.save(os.path.join(tiles_dir, name + ".jpg"), quality=90)
            tiles.append({"name": name, "r": r, "c": c, "px": box, "blank": blank,
                          "pt": [round(v / SCALE) for v in box]})

    # Cada línea va a una sola tesela: la del núcleo (sin solape) que contiene su inicio.
    by_tile = {}
    for x, y, text in text_lines(pdf):
        c = min(int(x * SCALE // step), len(xs) - 1)
        r = min(int(y * SCALE // step), len(ys) - 1)
        by_tile.setdefault((r, c), []).append((y, x, text))

    md = [f"# {rel}", "",
          f"Lienzo {w_pt:.0f} x {h_pt:.0f} pt. Teselas de {TILE} px a escala {SCALE} (1 pt = {SCALE} px), "
          f"rejilla {len(ys)} filas x {len(xs)} columnas. Coordenadas [x,y] en pt desde arriba a la izquierda.",
          "Vista general: overview.jpg. Zoom: `figma_ref.py zoom \"<pdf>\" X Y W H`.", ""]
    for t in tiles:
        lines = sorted(by_tile.get((t["r"], t["c"]), []))
        if t["blank"] and not lines:
            continue
        x0, y0, x1, y1 = t["pt"]
        img_ref = "(vacía, solo fondo)" if t["blank"] else f"tiles/{t['name']}.jpg"
        md.append(f"## {t['name']} — x {x0}–{x1}, y {y0}–{y1} — {img_ref}")
        for y, x, text in lines:
            md.append(f"[{x:.0f},{y:.0f}] {text}")
        md.append("")
    with open(os.path.join(out_dir, "text.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(md))
    meta = {"pdf": rel, "w_pt": w_pt, "h_pt": h_pt, "scale": SCALE, "tile": TILE, "overlap": OVERLAP,
            "rows": len(ys), "cols": len(xs), "tiles": tiles}
    with open(os.path.join(out_dir, "meta.json"), "w") as f:
        json.dump(meta, f)
    return rel, w_pt, h_pt, sum(1 for t in tiles if not t["blank"])


def cmd_build(args):
    src, out = os.path.abspath(args.src), os.path.abspath(args.out)
    pdfs = []
    for root, _, files in os.walk(src):
        for fn in files:
            if fn.lower().endswith(".pdf"):
                full = os.path.join(root, fn)
                pdfs.append((full, os.path.relpath(full, src)))
    pdfs.sort(key=lambda p: p[1])
    results = []
    with ThreadPoolExecutor(max_workers=args.jobs) as ex:
        for res in ex.map(lambda p: build_one(p[0], p[1], out), pdfs):
            results.append(res)
            print(f"ok {res[0]} ({res[3]} teselas)", flush=True)
    idx = ["# Referencia del Figma 4.0", "",
           f"Origen: `{src}`. Generado con `.claude/tools/figma_ref.py build`.", "",
           "| PDF | Lienzo (pt) | Teselas | Carpeta |", "|---|---|---|---|"]
    for rel, w, h, n in sorted(results):
        folder = os.path.splitext(rel)[0]
        idx.append(f"| {rel} | {w:.0f}x{h:.0f} | {n} | `{folder}/` |")
    with open(os.path.join(out, "INDEX.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(idx) + "\n")
    print(f"{len(results)} PDFs -> {out}")


def default_out(name):
    """build/figma-check/ del repo (ignorado por git): así no hace falta permiso para escribir en /tmp."""
    d = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "build",
                     "figma-check")
    os.makedirs(d, exist_ok=True)
    return os.path.join(d, name)


def cmd_zoom(args):
    out = args.out or default_out("zoom.png")
    render_region(args.pdf, args.x, args.y, args.w, args.h, args.scale, out)
    print(out)


def cmd_compare(args):
    """Figma (zona en pt a escala 3 = xxhdpi) a la izquierda, captura a la derecha, misma altura."""
    with tempfile.TemporaryDirectory() as tmp:
        png = os.path.join(tmp, "region.png")
        render_region(args.pdf, args.x, args.y, args.w, args.h, 3, png)
        fig = Image.open(png).convert("RGB")
    shot = Image.open(args.shot).convert("RGB")
    h = fig.height
    shot = shot.resize((round(shot.width * h / shot.height), h))
    gap = 24
    out = Image.new("RGB", (fig.width + gap + shot.width, h), (255, 0, 255))
    out.paste(fig, (0, 0))
    out.paste(shot, (fig.width + gap, 0))
    if out.width > 2400:
        out = out.resize((2400, round(out.height * 2400 / out.width)))
    path = args.out or default_out("compare.png")
    out.save(path)
    print(path)


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = p.add_subparsers(dest="cmd", required=True)
    b = sub.add_parser("build")
    b.add_argument("src")
    b.add_argument("out")
    b.add_argument("--jobs", type=int, default=6)
    z = sub.add_parser("zoom")
    z.add_argument("pdf")
    for k in ("x", "y", "w", "h"):
        z.add_argument(k, type=float)
    z.add_argument("--scale", type=float, default=3)
    z.add_argument("--out")
    c = sub.add_parser("compare")
    c.add_argument("pdf")
    for k in ("x", "y", "w", "h"):
        c.add_argument(k, type=float)
    c.add_argument("shot")
    c.add_argument("--out")
    args = p.parse_args()
    {"build": cmd_build, "zoom": cmd_zoom, "compare": cmd_compare}[args.cmd](args)


if __name__ == "__main__":
    sys.exit(main())
