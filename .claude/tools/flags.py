"""Banderas del DS (ranking.md 6.04, FLAGS) desde el Figma: las 201 de `Design System/ranking/Ranking Card/País.pdf`
como vector drawables `ic_flag_<iso>.xml` y el mapa `HbFlags.kt` (código -> recurso). Solo necesita Ghostscript.

Uso (desde la raíz del repo):  python3 -I .claude/tools/flags.py [SCOPE]
  SCOPE  carpeta `Scope` de los PDF del Figma (por defecto ../../Remodelacion/Figma/Scope desde la raíz del repo)

- Códigos y posiciones: el texto de la hoja (Ghostscript txtwrite). Rejilla de 12 columnas: bandera de 8 de alto en
  (20 + 55·c, 20,5 + 36·f) pt y el código 4 pt a su derecha; el ancho de la bandera es x del código - 4 - x de la
  bandera (11; Vaticano 9 y Nepal 7).
- Cada bandera: `pdf2vec.py --crop X Y W 8 --precision 2` (esquinas redondeadas = máscara del Figma, filo al 10 % =
  `/ca`; ver pdf2vec.py).
- Fallo del Figma corregido: la hoja rotula «BH» la bandera de Bahamas y «BS» la de Bahréin (y FLAGS.pdf igual); BH
  (Bahréin) sale del dibujo rotulado «BS» y BS (Bahamas) del rotulado «BH» (FIGMA_SWAPPED).
"""
import os, re, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
SCOPE = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, '..', '..', 'Remodelacion', 'Figma', 'Scope')
SHEET = 'Design System/ranking/Ranking Card/País.pdf'
PDF = os.path.join(SCOPE, SHEET)
PDF2VEC = os.path.join(ROOT, '.claude', 'tools', 'pdf2vec.py')
DRAWABLES = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable')
KOTLIN = os.path.join(ROOT, 'app', 'src', 'main', 'java', 'com', 'hitbosss', 'presentation', 'designsystem', 'icons',
                      'HbFlags.kt')
PRECISION = 2
FIGMA_SWAPPED = {'BH': 'BS', 'BS': 'BH'}  # código -> rótulo del Figma de su dibujo


def labels():
    """Rótulos de la hoja con la caja de su código (pt, enteros de txtwrite): {código: (x, y)}."""
    with tempfile.NamedTemporaryFile(suffix='.xml', delete=False) as f:
        tmp = f.name
    try:
        subprocess.run(['gs', '-q', '-dNOPAUSE', '-dBATCH', '-sDEVICE=txtwrite', '-dTextFormat=1', '-o', tmp, PDF],
                       check=True)
        raw = open(tmp, encoding='utf-8', errors='replace').read()
    finally:
        os.unlink(tmp)
    found = {}
    for sx, sy, body in re.findall(r'<span bbox="(\d+) (\d+) \d+ \d+"[^>]*>(.*?)</span>', raw, re.S):
        code = ''.join(re.findall(r'c="([^"]*)"', body))
        assert re.fullmatch(r'[A-Z]{2}', code) and code not in found, code
        found[code] = (int(sx), int(sy))
    return found


def crop(label):
    """Recorte (x, y, ancho) de la bandera rotulada [label]."""
    sx, sy = LABELS[label]
    c, r = round((sx - 35) / 55), round((sy - 29) / 36)
    x, y = 20 + 55 * c, 20.5 + 36 * r
    return x, y, sx - 4 - x


def build(code):
    label = FIGMA_SWAPPED.get(code, code)
    x, y, w = crop(label)
    with tempfile.NamedTemporaryFile(suffix='.xml', delete=False) as f:
        tmp = f.name
    try:
        r = subprocess.run([sys.executable, '-I', PDF2VEC, PDF, tmp, '--crop', '%g' % x, '%g' % y, '%g' % w, '8',
                            '--precision', str(PRECISION)], check=True, capture_output=True, text=True)
        if r.stderr.strip():  # p. ej. un degradado sustituido por gris: que no pase en silencio
            sys.stderr.write('%s: %s' % (code, r.stderr))
        body = open(tmp).read()
    finally:
        os.unlink(tmp)
    note = ', rotulada «%s» en el Figma por error' % label if label != code else ''
    # Sin «--» en la cabecera: un comentario XML no puede contenerlo.
    header = ('<?xml version="1.0" encoding="utf-8"?>\n'
              '<!-- Bandera %s (%s, recorte %g %g %g 8%s). Generada con python3 -I .claude/tools/flags.py (pdf2vec.py, '
              'precisión %d; ranking.md 6.04): no editar a mano. -->\n' % (code, SHEET, x, y, w, note, PRECISION))
    open(os.path.join(DRAWABLES, 'ic_flag_%s.xml' % code.lower()), 'w').write(header + body)
    return code


KT = '''package com.hitbosss.presentation.designsystem.icons

import androidx.annotation.DrawableRes
import com.hitbosss.R
import java.util.Locale

/**
 * Banderas del DS (ranking.md 6.04, FLAGS): los %(n)d vectores del Figma por código ISO 3166-1 alfa-2
 * (`ic_flag_<código>`), extraídos de `%(sheet)s`. Se pintan con `HbFlag`. Los códigos
 * que el Figma no trae (el selector de país ofrece todos los ISO) no tienen bandera. BH y BS van cambiadas respecto a
 * los rótulos del Figma (fallo del Figma: rotula «BH» la de Bahamas).
 *
 * Generado con `python3 -I .claude/tools/flags.py` (cada bandera, `pdf2vec.py --crop X Y W 8 --precision %(p)d`): no
 * editar a mano.
 */
object HbFlags {
    /** Código normalizado (sin espacios, en mayúsculas) si son dos letras A–Z; si no, `null`. */
    fun normalize(countryCode: String?): String? =
        countryCode?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 && it.all { c -> c in 'A'..'Z' } }

    /** Bandera de [countryCode] o `null` si no es un código o el Figma no la trae. */
    @DrawableRes
    fun forCode(countryCode: String?): Int? = normalize(countryCode)?.let { flags[it] }

    /** Códigos con bandera. */
    val codes: Set<String> get() = flags.keys

    private val flags: Map<String, Int> = mapOf(
%(entries)s,
    )
}
'''

if __name__ == '__main__':
    LABELS = labels()
    codes = sorted(LABELS)
    with ThreadPoolExecutor(8) as pool:
        list(pool.map(build, codes))
    entries = ',\n'.join('        "%s" to R.drawable.ic_flag_%s' % (cc, cc.lower()) for cc in codes)
    open(KOTLIN, 'w').write(KT % {'n': len(codes), 'sheet': SHEET, 'p': PRECISION, 'entries': entries})
    print('%d banderas en %s y %s' % (len(codes), os.path.relpath(DRAWABLES, ROOT), os.path.relpath(KOTLIN, ROOT)))
