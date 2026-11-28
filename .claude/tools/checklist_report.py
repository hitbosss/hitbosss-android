#!/usr/bin/env python3
"""Informe del checklist automatizado (lo llama checklist-auto.sh).

  checklist_report.py --checklist docs/checklist-pruebas-4.0.md --flows maestro/flows \
      --junit RUN/junit.xml --debug RUN/maestro --out RUN/informe.md [--title "..."]

Una fila por punto del checklist, numerado como en el documento (sección.orden: «2.4» = cuarto punto de la sección 2):
  ✅ el recorrido pasó · ❌ falló (con el paso y el error) · ⏭ hay recorrido pero no se lanzó (sus etiquetas no
  entraron) · 👤 no hay recorrido: lo prueba una persona.
Las capturas se enlazan con rutas relativas al informe.
"""
import argparse
import glob
import json
import os
import re
import xml.etree.ElementTree as ET

SECTION = re.compile(r"^##\s+.*?(\d+)\.\s+(.+?)\s*$")
ITEM = re.compile(r"^- \[ \] (.+)$")
CONT = re.compile(r"^ {6}(\S.*)$")
FLOW_ID = re.compile(r"^(\d+\.\d+)-")


def checklist_points(path):
    """[(id, sección, texto)] en el orden del documento."""
    points, section, title, n, current = [], None, None, 0, None
    for line in open(path, encoding="utf-8"):
        line = line.rstrip("\n")
        m = SECTION.match(line)
        if m:
            section, title, n, current = int(m.group(1)), m.group(2), 0, None
            continue
        if line.startswith("## "):
            section, current = None, None
            continue
        if section is None:
            continue
        m = ITEM.match(line)
        if m:
            n += 1
            current = [f"{section}.{n}", title, m.group(1)]
            points.append(current)
            continue
        m = CONT.match(line)
        if m and current is not None:
            current[2] += " " + m.group(1)
        elif line.strip() and not line.startswith("  "):
            current = None
    return [(p[0], p[1], p[2]) for p in points]


def short(text, limit=110):
    text = re.sub(r"\*\*|«|»", "", text).replace("|", "/")
    return text if len(text) <= limit else text[: limit - 1].rstrip() + "…"


def flow_tags(path):
    tags, inside = [], False
    for line in open(path, encoding="utf-8"):
        s = line.strip()
        if s == "---":
            break
        if s.startswith("tags:"):
            inside = True
            inline = s[len("tags:"):].strip()
            if inline.startswith("["):
                return [t.strip() for t in inline.strip("[]").split(",") if t.strip()]
            continue
        if inside:
            if s.startswith("- "):
                tags.append(s[2:].strip())
            elif s:
                inside = False
    return tags


def flows(flows_dir):
    """{id: (nombre del recorrido, etiquetas)}."""
    out = {}
    for f in sorted(glob.glob(os.path.join(flows_dir, "**", "*.yaml"), recursive=True)):
        name = os.path.splitext(os.path.basename(f))[0]
        m = FLOW_ID.match(name)
        if m:
            out[m.group(1)] = (name, flow_tags(f))
    return out


def junit(path):
    """{nombre: (ok, mensaje)}."""
    if not path or not os.path.exists(path):
        return {}
    res = {}
    for tc in ET.parse(path).getroot().iter("testcase"):
        fail = tc.find("failure")
        if fail is None:
            fail = tc.find("error")
        msg = None if fail is None else (fail.get("message") or fail.text or "").strip()
        res[tc.get("name")] = (fail is None and tc.get("status", "SUCCESS") == "SUCCESS", msg)
    return res


def failed_step(debug_dir, name):
    """Etiqueta (o tipo) del paso más profundo que falló, leído de commands.json."""
    path = os.path.join(debug_dir, name, "commands.json")
    if not os.path.exists(path):
        return None
    try:
        cmds = json.load(open(path, encoding="utf-8"))
    except (OSError, ValueError):
        return None
    step = None
    for c in cmds:
        if c.get("metadata", {}).get("status") != "FAILED":
            continue
        cmd = c.get("command", {})
        kind = next(iter(cmd), "?")
        body = cmd.get(kind, {}) if isinstance(cmd.get(kind), dict) else {}
        if kind == "runFlowCommand":
            continue
        step = body.get("label") or describe(kind, body)
    return step


def describe(kind, body):
    """«Ver «PowerHIT, Sentadilla.*»», «Tocar «Perfil»»… para los pasos sin `label`."""
    def sel(d):
        d = d or {}
        return d.get("textRegex") or d.get("idRegex") or ""
    cond = body.get("condition") or {}
    if kind == "assertConditionCommand":
        if "visible" in cond:
            return f"ver «{sel(cond['visible'])}»"
        if "notVisible" in cond:
            return f"que no se vea «{sel(cond['notVisible'])}»"
    if kind == "tapOnElement":
        return f"tocar «{sel(body.get('selector'))}»"
    return kind.replace("Command", "")


def screenshots(debug_dir, name, ok):
    base = os.path.join(debug_dir, name)
    shots = sorted(glob.glob(os.path.join(base, "takeScreenshot", "*.png")))
    if not ok:
        # screenshots/step-NNN-…: la del paso que falló es la de número más alto.
        fails = sorted(glob.glob(os.path.join(base, "screenshots", "step-*.png")))
        shots = fails[-1:] + shots
    return shots


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--checklist", required=True)
    ap.add_argument("--flows", required=True)
    ap.add_argument("--junit", required=True)
    ap.add_argument("--debug", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--title", default="")
    a = ap.parse_args()

    points = checklist_points(a.checklist)
    known = flows(a.flows)
    results = junit(a.junit)
    out_dir = os.path.dirname(os.path.abspath(a.out))
    rows, counts, section = [], {"✅": 0, "❌": 0, "⏭": 0, "👤": 0}, None
    for pid, title, text in points:
        if title != section:
            section = title
            rows.append(f"\n### {pid.split('.')[0]}. {title}\n")
            rows.append("| Punto | Qué se comprueba | Resultado | Detalle | Capturas |")
            rows.append("|---|---|---|---|---|")
        flow = known.get(pid)
        detail, links = "", ""
        if flow is None:
            mark, detail = "👤", "Sin recorrido: lo prueba una persona"
        else:
            name, tags = flow
            if name not in results:
                mark, detail = "⏭", f"No lanzado en esta pasada (etiquetas: {', '.join(tags) or '—'})"
            else:
                ok, msg = results[name]
                mark = "✅" if ok else "❌"
                if not ok:
                    step = failed_step(a.debug, name)
                    detail = short(f"Paso: {step}. " if step else "", 200) + short(msg or "", 200)
                shots = screenshots(a.debug, name, ok)
                links = " ".join(
                    f"[{os.path.splitext(os.path.basename(s))[0]}](<{os.path.relpath(s, out_dir)}>)"
                    for s in shots
                )
        counts[mark] += 1
        rows.append(f"| {pid} | {short(text)} | {mark} | {detail} | {links} |")

    head = [
        "# Checklist 4.0 automatizado",
        "",
        a.title,
        "",
        f"✅ {counts['✅']} pasan · ❌ {counts['❌']} fallan · ⏭ {counts['⏭']} no lanzados · 👤 {counts['👤']} solo persona",
        "",
        "Leyenda: ✅ el recorrido pasó · ❌ falló (paso y error) · ⏭ tiene recorrido pero sus etiquetas no entraron en "
        "esta pasada · 👤 no hay recorrido, lo prueba una persona con `docs/checklist-pruebas-4.0.md`.",
    ]
    with open(a.out, "w", encoding="utf-8") as f:
        f.write("\n".join(head + rows) + "\n")
    print(f"Informe: {a.out} (✅ {counts['✅']} · ❌ {counts['❌']} · ⏭ {counts['⏭']} · 👤 {counts['👤']})")
    return 1 if counts["❌"] else 0


if __name__ == "__main__":
    raise SystemExit(main())
