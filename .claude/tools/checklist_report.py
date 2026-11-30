#!/usr/bin/env python3
"""Informe del checklist automatizado (lo llama checklist-auto.sh).

  checklist_report.py --checklist docs/checklist-pruebas-4.0.md --flows maestro/flows \
      --junit RUN/junit.xml --debug RUN/maestro --out RUN/informe.md [--title "..."]

Una fila por punto del checklist, numerado como en el documento (sección.orden: «2.4» = cuarto punto de la sección 2):
  ✅ el recorrido pasó · ❌ falló (con el paso y el error) · ⏭ hay recorrido pero no se lanzó (sus etiquetas no
  entraron) o se paró en una comprobación previa · 👤 no hay recorrido: lo prueba una persona.
Comprobación previa: un paso cuya etiqueta empieza por «Requisito:» (p. ej. «Requisito: no tener un objetivo de peso en
curso»). Si el recorrido falla ahí, no es un fallo de la app sino que no se dan las condiciones para lanzarlo: sale ⏭
con ese motivo.
Las capturas se enlazan con rutas relativas al informe. En ✅ el detalle es el «Alcance» del recorrido (línea
`# Alcance: …` de su cabecera: lo que no comprueba) y en 👤 el motivo de `maestro/solo-persona.txt`.
Un punto puede tener varios recorridos (`2.5-lugar-cerca.yaml` y `2.5-lugar-cerca-actual.yaml`) y un recorrido puede
cubrir más puntos que el de su nombre (línea `# Puntos: 4.5, 4.6` de su cabecera). El punto sale ❌ si falla alguno de
los lanzados, ✅ si pasan todos los lanzados (y dice cuáles no se lanzaron) y ⏭ si no se lanzó ninguno.

  checklist_report.py select --flows maestro/flows|<recorrido.yaml> --tags auto,s2

Lista (una línea «id<TAB>ruta<TAB>etiquetas», por número de punto) los recorridos que entran con esas etiquetas: los que
llevan alguna de ellas, sin `write`, `partial`, `publish` ni `ubicacion` salvo que se pidan (GATED). Lo usa
checklist-auto.sh para ordenar la pasada.
"""
import argparse
import glob
import json
import os
import re
import sys
import xml.etree.ElementTree as ET

SECTION = re.compile(r"^##\s+.*?(\d+)\.\s+(.+?)\s*$")
ITEM = re.compile(r"^- \[ \] (.+)$")
CONT = re.compile(r"^ {6}(\S.*)$")
FLOW_ID = re.compile(r"^(\d+\.\d+)-")
# Etiquetas que solo entran si se piden expresamente: escriben en PRE (write), necesitan algo del entorno (partial),
# publican un Hit de verdad (publish) o guardan la ubicación del móvil en el perfil sin poder deshacerlo (ubicacion).
GATED = ("write", "partial", "publish", "ubicacion")
# Etiqueta de los pasos que comprueban que se puede lanzar el recorrido (si fallan, ⏭ y no ❌).
REQUISITE = "Requisito:"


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


def header_line(path, prefix):
    """El resto de la línea «# <prefix> …» de la cabecera del recorrido, si la tiene."""
    for line in open(path, encoding="utf-8"):
        s = line.strip()
        if s == "---":
            break
        if s.startswith(prefix):
            return s[len(prefix):].strip()
    return None


def flow_scope(path):
    """La línea «# Alcance: …» de la cabecera del recorrido, si la tiene."""
    return header_line(path, "# Alcance:")


def flow_points(path, own):
    """Los puntos que cubre: el de su nombre y los de «# Puntos: 4.5, 4.6»."""
    extra = header_line(path, "# Puntos:") or ""
    pts = [own] + [p.strip() for p in extra.split(",") if re.fullmatch(r"\d+\.\d+", p.strip())]
    return list(dict.fromkeys(pts))


def point_key(pid):
    return tuple(int(x) for x in pid.split("."))


def flow_files(target):
    if os.path.isfile(target):
        return [target]
    return sorted(glob.glob(os.path.join(target, "**", "*.yaml"), recursive=True))


def flows(flows_dir):
    """{id: [(nombre del recorrido, etiquetas, alcance)]}: todos los recorridos que cubren cada punto."""
    out = {}
    for f in flow_files(flows_dir):
        name = os.path.splitext(os.path.basename(f))[0]
        m = FLOW_ID.match(name)
        if m:
            for pid in flow_points(f, m.group(1)):
                out.setdefault(pid, []).append((name, flow_tags(f), flow_scope(f)))
    return out


def select(target, wanted):
    """[(id, ruta, etiquetas)] de los recorridos que entran con `wanted`, por número de punto."""
    out = []
    for f in flow_files(target):
        m = FLOW_ID.match(os.path.basename(f))
        if not m:
            continue
        tags = set(flow_tags(f))
        if not tags & wanted or any(t in tags and t not in wanted for t in GATED):
            continue
        out.append((m.group(1), os.path.abspath(f), sorted(tags)))
    return sorted(out, key=lambda r: point_key(r[0]))


def solo_reasons(path):
    """{id: motivo} de solo-persona.txt."""
    out = {}
    if path and os.path.exists(path):
        for line in open(path, encoding="utf-8"):
            line = line.strip()
            if line and not line.startswith("#") and ":" in line:
                pid, why = line.split(":", 1)
                out[pid.strip()] = why.strip()
    return out


def junit(paths):
    """{nombre: (ok, mensaje)} de uno o varios junit.xml (la pasada principal y los recorridos aparte)."""
    res = {}
    for path in paths:
        if os.path.exists(path):
            res.update(_junit(path))
    return res


def _junit(path):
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


def point_row(pid, point_flows, results, omitted, reasons, debug_dir, out_dir):
    """(marca, detalle, capturas) de un punto a partir de sus recorridos (puede tener varios, o ninguno)."""
    if not point_flows:
        return "👤", short(reasons.get(pid, "Sin recorrido: lo prueba una persona"), 200), ""
    ran, skipped, unmet = [], [], {}
    for name, tags, scope in point_flows:
        if name in omitted:
            skipped.append(f"{name}: {omitted[name]}")
        elif name not in results:
            skipped.append(f"{name}: no lanzado (etiquetas: {', '.join(tags) or '—'})")
        else:
            ok, msg = results[name]
            step = None if ok else failed_step(debug_dir, name)
            if step and step.startswith(REQUISITE):
                unmet[name] = f"Parado antes de empezar, no se cumple: {step[len(REQUISITE):].strip()}"
                skipped.append(f"{name}: {unmet[name]}")
            else:
                ran.append((name, scope, ok, msg))
    if not ran:
        # Los parados por requisito enlazan la captura del paso en que se pararon (para ver por qué).
        links = " ".join(
            f"[{os.path.splitext(os.path.basename(s))[0]}](<{os.path.relpath(s, out_dir)}>)"
            for name in unmet
            for s in screenshots(debug_dir, name, False)
        )
        if len(point_flows) == 1:
            name, tags, _ = point_flows[0]
            why = omitted.get(name) or unmet.get(name) or f"No lanzado en esta pasada (etiquetas: {', '.join(tags) or '—'})"
            return "⏭", short(why, 200), links
        return "⏭", short(" · ".join(skipped), 300), links
    several = len(point_flows) > 1
    failed = [r for r in ran if not r[2]]
    parts = []
    for name, scope, ok, msg in (failed or ran):
        prefix = f"{name}: " if several else ""
        if not ok:
            step = failed_step(debug_dir, name)
            parts.append(prefix + short(f"Paso: {step}. " if step else "", 200) + short(msg or "", 200))
        elif scope:
            parts.append(prefix + short(f"Alcance: {scope}", 220))
    if not failed and skipped:
        parts.append("Sin lanzar: " + " · ".join(skipped))
    links = " ".join(
        f"[{os.path.splitext(os.path.basename(s))[0]}](<{os.path.relpath(s, out_dir)}>)"
        for name, _, ok, _ in ran
        for s in screenshots(debug_dir, name, ok)
    )
    return ("❌" if failed else "✅"), " · ".join(parts), links


def main():
    if len(sys.argv) > 1 and sys.argv[1] == "select":
        sp = argparse.ArgumentParser(prog="checklist_report.py select")
        sp.add_argument("--flows", required=True)
        sp.add_argument("--tags", required=True)
        a = sp.parse_args(sys.argv[2:])
        wanted = {t.strip() for t in a.tags.split(",") if t.strip()}
        for pid, path, tags in select(a.flows, wanted):
            print(f"{pid}\t{path}\t{','.join(tags)}")
        return 0
    ap = argparse.ArgumentParser()
    ap.add_argument("--checklist", required=True)
    ap.add_argument("--flows", required=True)
    ap.add_argument("--junit", nargs="*", default=[])
    ap.add_argument("--omitted", default=None, help="recorridos que el script no lanzó a propósito: «nombre<TAB>motivo»")
    ap.add_argument("--solo", default=None, help="motivos de los 👤 (por defecto, solo-persona.txt junto a flows/)")
    ap.add_argument("--debug", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--title", default="")
    a = ap.parse_args()

    points = checklist_points(a.checklist)
    known = flows(a.flows)
    results = junit(a.junit)
    omitted = {}
    if a.omitted and os.path.exists(a.omitted):
        for line in open(a.omitted, encoding="utf-8"):
            if "\t" in line:
                name, why = line.rstrip("\n").split("\t", 1)
                omitted[name] = why
    reasons = solo_reasons(a.solo or os.path.join(os.path.dirname(os.path.abspath(a.flows)), "solo-persona.txt"))
    out_dir = os.path.dirname(os.path.abspath(a.out))
    rows, counts, section = [], {"✅": 0, "❌": 0, "⏭": 0, "👤": 0}, None
    for pid, title, text in points:
        if title != section:
            section = title
            rows.append(f"\n### {pid.split('.')[0]}. {title}\n")
            rows.append("| Punto | Qué se comprueba | Resultado | Detalle | Capturas |")
            rows.append("|---|---|---|---|---|")
        mark, detail, links = point_row(pid, known.get(pid), results, omitted, reasons, a.debug, out_dir)
        counts[mark] += 1
        rows.append(f"| {pid} | {short(text)} | {mark} | {detail} | {links} |")

    head = [
        "# Checklist 4.0 automatizado",
        "",
        a.title,
        "",
        f"✅ {counts['✅']} pasan · ❌ {counts['❌']} fallan · ⏭ {counts['⏭']} no lanzados o sin requisito · 👤 {counts['👤']} solo persona",
        "",
        "Leyenda: ✅ el recorrido pasó · ❌ falló (paso y error) · ⏭ tiene recorrido pero sus etiquetas no entraron en "
        "esta pasada, o no se daban las condiciones para lanzarlo (el detalle dice cuál) · 👤 no hay recorrido, lo "
        "prueba una persona con `docs/checklist-pruebas-4.0.md`.",
    ]
    with open(a.out, "w", encoding="utf-8") as f:
        f.write("\n".join(head + rows) + "\n")
    print(f"Informe: {a.out} (✅ {counts['✅']} · ❌ {counts['❌']} · ⏭ {counts['⏭']} · 👤 {counts['👤']})")
    return 1 if counts["❌"] else 0


if __name__ == "__main__":
    raise SystemExit(main())
