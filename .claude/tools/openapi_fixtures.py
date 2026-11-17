#!/usr/bin/env python3
"""Saca los ejemplos de respuesta del OpenAPI v2 del API a ficheros JSON para los tests de contrato de Android.

  openapi_fixtures.py [--yaml RUTA] [--out app/src/test/resources/openapi-v2]

Escribe <operationId>.<status>[.<ejemplo>].json por cada ejemplo (`example` o cada uno de `examples`) de cada
respuesta application/json, resolviendo `$ref` a components/examples y components/responses, y un SOURCE.md con el
commit del API del que salen. Volver a ejecutarlo cuando cambie el OpenAPI (el test de contrato fallará si un DTO
deja de leer un ejemplo).
"""
import argparse
import json
import os
import re
import subprocess

import yaml

DEFAULT_YAML = "/Users/joselopez/Documents/Fitboss/repos/hitbosss-api/src/docs/openapi-v2.yaml"


def resolve(doc, node):
    while isinstance(node, dict) and "$ref" in node:
        path = node["$ref"].lstrip("#/").split("/")
        node = doc
        for p in path:
            node = node[p]
    return node


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--yaml", default=DEFAULT_YAML)
    p.add_argument("--out", default="app/src/test/resources/openapi-v2")
    a = p.parse_args()
    doc = yaml.safe_load(open(a.yaml, encoding="utf-8"))
    os.makedirs(a.out, exist_ok=True)
    for f in os.listdir(a.out):
        if f.endswith(".json"):
            os.remove(os.path.join(a.out, f))
    n = 0
    for path, ops in doc["paths"].items():
        for method, op in ops.items():
            if not isinstance(op, dict) or "operationId" not in op:
                continue
            for status, resp in (op.get("responses") or {}).items():
                resp = resolve(doc, resp)
                media = (resp.get("content") or {}).get("application/json")
                if not media:
                    continue
                examples = []
                if "example" in media:
                    examples.append(("", media["example"]))
                for name, ex in (media.get("examples") or {}).items():
                    ex = resolve(doc, ex)
                    examples.append((name, ex.get("value")))
                for name, value in examples:
                    safe = re.sub(r"[^A-Za-z0-9_-]", "_", name)
                    fn = f"{op['operationId']}.{status}" + (f".{safe}" if safe else "") + ".json"
                    with open(os.path.join(a.out, fn), "w", encoding="utf-8") as f:
                        json.dump(value, f, ensure_ascii=False, indent=2)
                    n += 1
    api_dir = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(a.yaml))))
    try:
        sha = subprocess.run(["git", "-C", api_dir, "log", "-1", "--format=%h %cs", "--", a.yaml],
                             capture_output=True, text=True).stdout.strip()
    except Exception:
        sha = "?"
    with open(os.path.join(a.out, "SOURCE.md"), "w", encoding="utf-8") as f:
        f.write(f"Ejemplos de `{a.yaml}` (commit {sha}). Generado con `.claude/tools/openapi_fixtures.py`: no editar a mano.\n")
    print(f"{n} ejemplos -> {a.out} (OpenAPI {sha})")


if __name__ == "__main__":
    main()
