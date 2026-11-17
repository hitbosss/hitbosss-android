#!/usr/bin/env python3
"""Manejar la app en el emulador desde la terminal (pruebas de extremo a extremo de los agentes).

  shot OUT [--width 540]       captura de pantalla (reducida a WIDTH px de ancho para leerla barata)
  ui [--all]                   árbol de accesibilidad: texto, contentDescription, resource-id (testTag) y centro
  tap (--text T | --desc D | --id ID | --xy X Y)   toca el primer nodo que coincide (texto exacto o, si no, que lo contiene)
  wait (--text T | --desc D | --id ID) [--timeout 15]   espera a que aparezca; sale con 1 si no aparece
  type TEXT                    escribe en el campo con foco
  key back|enter|home          pulsa una tecla
  swipe up|down|left|right     desliza en el centro de la pantalla
  launch [--clear] [--locale es-ES]  abre la app (con --clear borra antes sus datos) con el idioma de la app en
                               español (el emulador está en inglés; el Figma, en español). --locale en-US para inglés
  crash [--since SEG]          (900 por defecto) busca crashes de la app en logcat (FATAL EXCEPTION / AndroidRuntime); sale con 1 si hay

Los testTag salen como resource-id solo si la raíz de la app pone `Modifier.semantics { testTagsAsResourceId = true }`
(la 4.0 lo hace en debug). Paquete por defecto `com.hitbosss` (cámbialo con HB_PACKAGE).
"""
import argparse
import os
import re
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET

ADB = os.path.expanduser(os.environ.get("ADB", "~/Library/Android/sdk/platform-tools/adb"))
PKG = os.environ.get("HB_PACKAGE", "com.hitbosss")


def adb(*args, check=True, capture=True):
    r = subprocess.run([ADB, *args], capture_output=capture, check=False)
    if check and r.returncode != 0:
        sys.exit(f"adb {' '.join(args)} falló: {r.stderr.decode(errors='replace').strip()}")
    return r.stdout


def nodes():
    remote = "/sdcard/hb-ui.xml"
    adb("shell", "uiautomator", "dump", remote)
    xml = adb("exec-out", "cat", remote).decode("utf-8", errors="replace")
    root = ET.fromstring(xml[xml.index("<"):])
    out = []
    for n in root.iter("node"):
        b = re.findall(r"\d+", n.get("bounds", ""))
        if len(b) != 4:
            continue
        x0, y0, x1, y1 = map(int, b)
        out.append({
            "text": n.get("text", ""), "desc": n.get("content-desc", ""),
            "id": n.get("resource-id", "").split("/")[-1], "click": n.get("clickable") == "true",
            "x": (x0 + x1) // 2, "y": (y0 + y1) // 2, "bounds": (x0, y0, x1, y1),
        })
    return out


def find(args):
    want = [(k, v) for k, v in (("text", args.text), ("desc", args.desc), ("id", args.id)) if v]
    if not want:
        return None
    key, val = want[0]
    ns = nodes()
    exact = [n for n in ns if n[key] == val]
    loose = [n for n in ns if val.lower() in n[key].lower()]
    hits = exact or loose
    return hits[0] if hits else None


def cmd_shot(a):
    from PIL import Image
    png = adb("exec-out", "screencap", "-p")
    with tempfile.NamedTemporaryFile(suffix=".png", delete=False) as f:
        f.write(png)
        tmp = f.name
    img = Image.open(tmp)
    if a.width and img.width > a.width:
        img = img.resize((a.width, round(img.height * a.width / img.width)))
    img.save(a.out)
    os.unlink(tmp)
    print(a.out)


def cmd_ui(a):
    for n in nodes():
        if not a.all and not (n["text"] or n["desc"] or n["id"]):
            continue
        label = " | ".join(p for p in (n["text"] and f'"{n["text"]}"', n["desc"] and f'desc="{n["desc"]}"',
                                       n["id"] and f'id={n["id"]}') if p)
        print(f'{"*" if n["click"] else " "} ({n["x"]},{n["y"]}) {label}')


def cmd_tap(a):
    if a.xy:
        x, y = a.xy
    else:
        n = find(a)
        if not n:
            sys.exit("no encontrado")
        x, y = n["x"], n["y"]
    adb("shell", "input", "tap", str(x), str(y))
    print(f"tap {x},{y}")


def cmd_wait(a):
    end = time.time() + a.timeout
    while time.time() < end:
        if find(a):
            print("ok")
            return
        time.sleep(1)
    sys.exit(1)


def cmd_type(a):
    adb("shell", "input", "text", a.text.replace(" ", "%s"))


def cmd_key(a):
    adb("shell", "input", "keyevent", {"back": "4", "enter": "66", "home": "3"}[a.key])


def cmd_swipe(a):
    size = adb("shell", "wm", "size").decode()
    w, h = map(int, re.findall(r"(\d+)x(\d+)", size)[-1])
    cx, cy, dx, dy = w // 2, h // 2, w // 3, h // 3
    x0, y0, x1, y1 = {"up": (cx, cy + dy, cx, cy - dy), "down": (cx, cy - dy, cx, cy + dy),
                      "left": (cx + dx, cy, cx - dx, cy), "right": (cx - dx, cy, cx + dx, cy)}[a.dir]
    adb("shell", "input", "swipe", str(x0), str(y0), str(x1), str(y1), "300")


def cmd_launch(a):
    if a.clear:
        adb("shell", "pm", "clear", PKG)
    # Idioma por app (Android 13+): se pierde con pm clear, así que se fija en cada arranque.
    adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", a.locale, check=False)
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")


def cmd_crash(a):
    args = ["logcat", "-d", "-v", "time"]
    if a.since:
        args += ["-T", time.strftime("%m-%d %H:%M:%S.000", time.localtime(time.time() - a.since))]
    lines = adb(*args).decode(errors="replace").splitlines()
    hits = []
    for i, l in enumerate(lines):
        if "FATAL EXCEPTION" in l and any(f"Process: {PKG}" in n for n in lines[i + 1:i + 3]):
            hits.append("\n".join(lines[i:i + 12]))
    for h in hits:
        print(h, end="\n\n")
    sys.exit(1 if hits else 0)


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    s = p.add_subparsers(dest="cmd", required=True)
    x = s.add_parser("shot"); x.add_argument("out"); x.add_argument("--width", type=int, default=540)
    x = s.add_parser("ui"); x.add_argument("--all", action="store_true")
    for name in ("tap", "wait"):
        x = s.add_parser(name)
        x.add_argument("--text"); x.add_argument("--desc"); x.add_argument("--id")
        if name == "tap":
            x.add_argument("--xy", nargs=2, type=int)
        else:
            x.add_argument("--timeout", type=int, default=15)
    x = s.add_parser("type"); x.add_argument("text")
    x = s.add_parser("key"); x.add_argument("key", choices=["back", "enter", "home"])
    x = s.add_parser("swipe"); x.add_argument("dir", choices=["up", "down", "left", "right"])
    x = s.add_parser("launch"); x.add_argument("--clear", action="store_true"); x.add_argument("--locale", default="es-ES")
    x = s.add_parser("crash"); x.add_argument("--since", type=int, default=900)
    a = p.parse_args()
    globals()["cmd_" + a.cmd](a)


if __name__ == "__main__":
    main()
