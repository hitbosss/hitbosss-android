#!/usr/bin/env python3
"""Genera los textos legales de la app (política de privacidad y términos, es/en) desde iOS.

Fuente: `Legal+Localizable.xcstrings` de iOS (`privacyPolicyFullText`, `termsAndConditionFullText`).
Salida: `app/src/main/java/com/hitbosss/presentation/feature/legal/LegalTexts.kt` (generado: no se edita a mano).

Cada texto se parte con la maqueta del Figma (settings.md SET-02.2/02.3):
- la primera línea (`**Título de iOS**`) se descarta: el título lo pone la pantalla (literal del Figma);
- la segunda es la fecha de entrada en vigor;
- lo que va hasta el primer `**N. Título**` es la introducción;
- cada `**N. Título**` abre una sección (encabezado + cuerpo).
El cuerpo conserva el markdown en línea de iOS (`**negrita**`, `[texto](url)`); las viñetas `- ` pasan a `• ` y las
citas `> ` pierden la marca. Nada más se toca: ni erratas ni textos.

Uso:
  python3 .claude/tools/legal_texts.py            # escribe el .kt
  python3 .claude/tools/legal_texts.py --check    # falla (código 1) si el .kt no es lo que genera el script
"""
import argparse
import json
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
DEFAULT_SOURCE = REPO.parent / "Hitbosss_iOS/Hitbosss/Hitbosss/Presentation/Resources/Localizable/Legal+Localizable.xcstrings"
OUTPUT = REPO / "app/src/main/java/com/hitbosss/presentation/feature/legal/LegalTexts.kt"

DOCUMENTS = [
    # (clave de iOS, nombre en Kotlin)
    ("privacyPolicyFullText", "privacyPolicy"),
    ("termsAndConditionFullText", "terms"),
]
LANGUAGES = ["es", "en"]

TITLE = re.compile(r"^\*\*(.+)\*\*$")
SECTION = re.compile(r"^\*\*(\d+\.\s.*?)\*\*$")
BULLET = re.compile(r"^(\s*)- ")
QUOTE = re.compile(r"^(\s*)> ")


def dedent(lines):
    indents = [len(l) - len(l.lstrip(" ")) for l in lines if l.strip()]
    cut = min(indents) if indents else 0
    return [l[cut:] if l.strip() else "" for l in lines]


def clean_body(lines):
    out = []
    for line in lines:
        line = line.rstrip()
        line = BULLET.sub(r"\1• ", line)
        line = QUOTE.sub(r"\1", line)
        if not line.strip():
            if out and out[-1] != "":
                out.append("")
            continue
        out.append(line)
    while out and out[-1] == "":
        out.pop()
    return "\n".join(out)


def parse(text, where):
    lines = text.replace("\r\n", "\n").split("\n")
    while lines and not lines[0].strip():
        lines.pop(0)
    if not lines or not TITLE.match(lines[0].strip()):
        sys.exit(f"{where}: la primera línea no es el título en negrita")
    rest = dedent(lines[1:])
    while rest and not rest[0].strip():
        rest.pop(0)
    if not rest:
        sys.exit(f"{where}: falta la fecha de entrada en vigor")
    date = rest[0].strip()
    intro, sections, current = [], [], None
    for line in rest[1:]:
        match = SECTION.match(line.strip())
        if match and not line.startswith(" "):
            current = (match.group(1).strip(), [])
            sections.append(current)
        elif current is None:
            intro.append(line)
        else:
            current[1].append(line)
    if len(sections) < 10:
        sys.exit(f"{where}: solo {len(sections)} secciones numeradas")
    numbers = [int(h.split(".")[0]) for h, _ in sections]
    if numbers != list(range(1, len(numbers) + 1)):
        sys.exit(f"{where}: secciones fuera de orden: {numbers}")
    return {
        "date": date,
        "intro": clean_body(intro),
        "sections": [(h, clean_body(b)) for h, b in sections],
    }


def kt(value):
    escaped = value.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$").replace("\n", "\\n")
    return f'"{escaped}"'


def render(docs):
    out = [
        "// GENERADO por .claude/tools/legal_texts.py desde iOS Legal+Localizable.xcstrings. No editar a mano:",
        "// se cambia el texto en iOS y se vuelve a ejecutar el script (`--check` comprueba que está al día).",
        "package com.hitbosss.presentation.feature.legal",
        "",
        "/** Política de privacidad y términos, en español y en inglés, con la maqueta de SET-02.2/02.3. */",
        "internal object LegalTexts {",
    ]
    for _, name in DOCUMENTS:
        for lang in LANGUAGES:
            doc = docs[(name, lang)]
            out.append(f"    val {name}{lang.capitalize()} = LegalDocument(")
            out.append(f"        effectiveDate = {kt(doc['date'])},")
            out.append(f"        intro = {kt(doc['intro'])},")
            out.append("        sections = listOf(")
            for heading, body in doc["sections"]:
                out.append(f"            LegalSection(")
                out.append(f"                heading = {kt(heading)},")
                out.append(f"                body = {kt(body)},")
                out.append(f"            ),")
            out.append("        ),")
            out.append("    )")
            out.append("")
    if out[-1] == "":
        out.pop()
    out.append("}")
    return "\n".join(out) + "\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", type=Path, default=DEFAULT_SOURCE)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()

    strings = json.loads(args.source.read_text(encoding="utf-8"))["strings"]
    docs = {}
    for key, name in DOCUMENTS:
        for lang in LANGUAGES:
            value = strings[key]["localizations"][lang]["stringUnit"]["value"]
            docs[(name, lang)] = parse(value, f"{key}/{lang}")
    content = render(docs)

    if args.check:
        current = OUTPUT.read_text(encoding="utf-8") if OUTPUT.exists() else ""
        if current != content:
            sys.exit(f"{OUTPUT.relative_to(REPO)} no coincide con lo que genera el script")
        print("LegalTexts.kt al día")
        return
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(content, encoding="utf-8")
    for (name, lang), doc in docs.items():
        print(f"{name}/{lang}: {len(doc['sections'])} secciones, fecha «{doc['date']}»")


if __name__ == "__main__":
    main()
