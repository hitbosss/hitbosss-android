"""PDF vectorial exportado de Figma -> VectorDrawable (.xml) o SVG (.svg). Solo necesita Ghostscript.
Uso: python3 -I pdf2vec.py IN.pdf OUT.(xml|svg) [--crop X Y W H] [--skip-color RRGGBB]
  --crop        recorte en pt (origen arriba-izquierda, como text.md); el viewport pasa a W x H
  --skip-color  descarta rellenos de ese color (p. ej. 000000 = máscaras/fondos de marco de Figma)"""
import os, re, subprocess, sys, tempfile

args = sys.argv[1:]
src, out = args[0], args[1]
skip = args[args.index('--skip-color') + 1].upper() if '--skip-color' in args else None
tmp = tempfile.mktemp(suffix='.pdf')
subprocess.run(['gs', '-q', '-dNOPAUSE', '-dBATCH', '-sDEVICE=pdfwrite', '-dCompressPages=false', '-o', tmp, src], check=True)
pdf = open(tmp, 'rb').read().decode('latin-1')
os.remove(tmp)
PW, PH = [float(v) for v in re.search(r'/MediaBox\s*\[\s*\S+\s+\S+\s+(\S+)\s+(\S+)\s*\]', pdf).groups()]
CX, CY, W, H = [float(v) for v in args[args.index('--crop') + 1:args.index('--crop') + 5]] if '--crop' in args else (0, 0, PW, PH)


def stream(num):
    m = re.search(r'\n%d 0 obj\s*(<<.*?>>)\s*stream\r?\n(.*?)endstream' % num, pdf, re.S)
    return m.group(1), m.group(2)


def mul(m, n):  # aplica m y luego n
    a, b, c, d, e, f = m
    A, B, C, D, E, F = n
    return [a*A + b*C, a*B + b*D, c*A + d*C, c*B + d*D, e*A + f*C + E, e*B + f*D + F]


TOK = re.compile(r'\((?:\\.|[^\\()])*\)|<[0-9A-Fa-f\s]*>|/[^\s/\[\]()<>]+|\[|\]|<<|>>|[-+]?\d*\.?\d+|[A-Za-z\'"*]+')
paths = []


def run(content, ctm):
    stack, saved, cur, fill = [], [], '', '000000'

    def pt(x, y):  # coordenadas PDF -> viewport (origen arriba-izquierda, recortado)
        return '%.3f,%.3f' % (ctm[0]*x + ctm[2]*y + ctm[4] - CX, PH - (ctm[1]*x + ctm[3]*y + ctm[5]) - CY)

    for t in TOK.findall(content):
        if re.fullmatch(r'[-+]?\d*\.?\d+', t):
            stack.append(float(t)); continue
        if t[0] in '/(<' or t in ('[', ']', '>>'):
            stack.append(t); continue
        n = len(stack)
        if t == 'q': saved.append((ctm[:], fill))
        elif t == 'Q': ctm, fill = saved.pop()
        elif t == 'cm': ctm = mul(stack[-6:], ctm)
        elif t == 'm': cur += 'M' + pt(*stack[-2:])
        elif t == 'l': cur += 'L' + pt(*stack[-2:])
        elif t == 'c': cur += 'C' + ' '.join(pt(*stack[n+i:n+i+2]) for i in (-6, -4, -2))
        elif t == 're':
            x, y, w, h = stack[-4:]
            cur += 'M%sL%sL%sL%sZ' % (pt(x, y), pt(x+w, y), pt(x+w, y+h), pt(x, y+h))
        elif t == 'h': cur += 'Z'
        elif t in ('scn', 'sc', 'rg', 'g'):
            nums = [v for v in stack if isinstance(v, float)]
            if not nums:  # patrón/degradado: VectorDrawable necesita <gradient> a mano
                print('aviso: relleno con patrón/degradado sustituido por gris', file=sys.stderr); fill = '808080'
            else:
                rgb = nums[-3:] if len(nums) >= 3 and t != 'g' else nums[-1:] * 3
                fill = '%02X%02X%02X' % tuple(round(v * 255) for v in rgb)
        elif t in ('f', 'f*', 'F'):
            xy = [float(v) for v in re.findall(r'-?\d+\.\d+', cur)]
            inside = xy and max(xy[0::2]) > 0 and min(xy[0::2]) < W and max(xy[1::2]) > 0 and min(xy[1::2]) < H
            if inside and fill != skip: paths.append((cur, fill, 'evenOdd' if t == 'f*' else 'nonZero'))
            cur = ''
        elif t in ('n', 'S', 's'): cur = ''
        elif t == 'Do':  # Form XObject (grupos de transparencia de Figma)
            ref = re.search(r'%s\s+(\d+) 0 R' % re.escape(stack[-1]), pdf)
            hdr, body = stream(int(ref.group(1)))
            if '/Form' in hdr:
                mm = re.search(r'/Matrix\s*\[([^\]]*)\]', hdr)
                run(body, mul([float(v) for v in mm.group(1).split()] if mm else [1, 0, 0, 1, 0, 0], ctm))
        stack = []


page = re.search(r'/Type\s*/Page\b.*?/Contents\s+(\d+) 0 R', pdf, re.S)
run(stream(int(page.group(1)))[1], [1, 0, 0, 1, 0, 0])
if out.endswith('.svg'):
    body = ''.join('<path fill="#%s" fill-rule="%s" d="%s"/>' % (c, r.lower(), p) for p, c, r in paths)
    open(out, 'w').write('<svg xmlns="http://www.w3.org/2000/svg" width="%g" height="%g" viewBox="0 0 %g %g">%s</svg>'
                         % (W, H, W, H, body))
else:
    body = ''.join('\n    <path android:fillColor="#%s" android:fillType="%s"\n        android:pathData="%s" />'
                   % (c, r, p) for p, c, r in paths)
    open(out, 'w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
                         '    android:width="%gdp" android:height="%gdp"\n'
                         '    android:viewportWidth="%g" android:viewportHeight="%g">%s\n</vector>\n'
                         % (W, H, W, H, body))
print('%s: %d paths, viewport %gx%g' % (out, len(paths), W, H))
