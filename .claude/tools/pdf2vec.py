"""PDF vectorial exportado de Figma -> VectorDrawable (.xml) o SVG (.svg). Solo necesita Ghostscript.
Uso: python3 -I pdf2vec.py IN.pdf OUT.(xml|svg) [--crop X Y W H] [--skip-color RRGGBB] [--precision N]
  --crop        recorte en pt (origen arriba-izquierda, como text.md); el viewport pasa a W x H
  --skip-color  descarta rellenos de ese color (p. ej. 000000 = máscaras/fondos de marco de Figma)
  --precision   decimales de las coordenadas (3 por defecto; 2 basta en iconos pequeños y pesa menos)
Opacidad de relleno (`/ca` del ExtGState) -> fillAlpha / fill-opacity. Máscara suave de Figma (`/SMask`, p. ej. las
esquinas redondeadas de las banderas) -> clip-path con la forma de la máscara (solo su geometría: la máscara de Figma
es una forma opaca). Como en PDF, la opacidad y la máscara de cuando se pinta un grupo (Form XObject) se aplican al
grupo entero: dentro empiezan en 1 y sin máscara, y lo de dentro queda recortado por las dos (grupos anidados)."""
import os, re, subprocess, sys, tempfile

args = sys.argv[1:]
src, out = args[0], args[1]
skip = args[args.index('--skip-color') + 1].upper() if '--skip-color' in args else None
prec = int(args[args.index('--precision') + 1]) if '--precision' in args else 3
tmp = tempfile.mktemp(suffix='.pdf')
# Sin flujos de objetos: los ExtGState (opacidad, máscaras) quedan como objetos legibles.
subprocess.run(['gs', '-q', '-dNOPAUSE', '-dBATCH', '-sDEVICE=pdfwrite', '-dCompressPages=false',
                '-dWriteObjStms=false', '-dWriteXRefStm=false', '-o', tmp, src], check=True)
pdf = open(tmp, 'rb').read().decode('latin-1')
os.remove(tmp)
PW, PH = [float(v) for v in re.search(r'/MediaBox\s*\[\s*\S+\s+\S+\s+(\S+)\s+(\S+)\s*\]', pdf).groups()]
CX, CY, W, H = [float(v) for v in args[args.index('--crop') + 1:args.index('--crop') + 5]] if '--crop' in args else (0, 0, PW, PH)


def stream(num):
    m = re.search(r'\n%d 0 obj\s*(<<.*?>>)\s*stream\r?\n(.*?)endstream' % num, pdf, re.S)
    return m.group(1), m.group(2)


def obj(num):
    m = re.search(r'\n%d 0 obj\s*(.*?)endobj' % num, pdf, re.S)
    return m.group(1) if m else ''


def ref(name):  # recurso con nombre (/R12) -> número de objeto (gs nombra cada recurso por su objeto)
    m = re.search(r'%s\s+(\d+) 0 R' % re.escape(name), pdf)
    return int(m.group(1)) if m else None


def mul(m, n):  # aplica m y luego n
    a, b, c, d, e, f = m
    A, B, C, D, E, F = n
    return [a*A + b*C, a*B + b*D, c*A + d*C, c*B + d*D, e*A + f*C + E, e*B + f*D + F]


TOK = re.compile(r'\((?:\\.|[^\\()])*\)|<[0-9A-Fa-f\s]*>|/[^\s/\[\]()<>]+|\[|\]|<<|>>|[-+]?\d*\.?\d+|[A-Za-z\'"*]+')
paths = []  # (pathData, RRGGBB, regla, opacidad, recortes: tupla de pathData, de fuera adentro)


def run(content, ctm, sink, group_alpha=1.0, outer=()):
    stack, saved, cur, last, start, fill, alpha, clip = [], [], '', '', '', '000000', 1.0, None

    def pt(x, y):  # coordenadas PDF -> viewport (origen arriba-izquierda, recortado)
        return '%.*f,%.*f' % (prec, ctm[0]*x + ctm[2]*y + ctm[4] - CX, prec, PH - (ctm[1]*x + ctm[3]*y + ctm[5]) - CY)

    for t in TOK.findall(content):
        if re.fullmatch(r'[-+]?\d*\.?\d+', t):
            stack.append(float(t)); continue
        if t[0] in '/(<' or t in ('[', ']', '>>'):
            stack.append(t); continue
        n = len(stack)
        if t == 'q': saved.append((ctm[:], fill, alpha, clip))
        elif t == 'Q': ctm, fill, alpha, clip = saved.pop()
        elif t == 'cm': ctm = mul(stack[-6:], ctm)
        elif t == 'm': last = start = pt(*stack[-2:]); cur += 'M' + last
        elif t == 'l': last = pt(*stack[-2:]); cur += 'L' + last
        elif t == 'c':
            p = [pt(*stack[n+i:n+i+2]) for i in (-6, -4, -2)]
            cur += 'C' + ' '.join(p); last = p[-1]
        elif t == 'v':  # el primer punto de control es el punto actual
            p = [pt(*stack[n+i:n+i+2]) for i in (-4, -2)]
            cur += 'C' + ' '.join([last] + p); last = p[-1]
        elif t == 'y':  # el segundo punto de control es el punto final
            p = [pt(*stack[n+i:n+i+2]) for i in (-4, -2)]
            cur += 'C' + ' '.join(p + [p[-1]]); last = p[-1]
        elif t == 're':
            x, y, w, h = stack[-4:]
            cur += 'M%sL%sL%sL%sZ' % (pt(x, y), pt(x+w, y), pt(x+w, y+h), pt(x, y+h)); last = start = pt(x, y)
        elif t == 'h': cur += 'Z'; last = start  # cerrar vuelve al inicio del subtrayecto
        elif t in ('scn', 'sc', 'rg', 'g'):
            nums = [v for v in stack if isinstance(v, float)]
            if not nums:  # patrón/degradado: VectorDrawable necesita <gradient> a mano
                print('aviso: relleno con patrón/degradado sustituido por gris', file=sys.stderr); fill = '808080'
            else:
                rgb = nums[-3:] if len(nums) >= 3 and t != 'g' else nums[-1:] * 3
                fill = '%02X%02X%02X' % tuple(round(v * 255) for v in rgb)
        elif t == 'gs':  # opacidad de relleno y máscara suave
            num = ref(stack[-1])
            state = obj(num) if num else ''
            m = re.search(r'/ca\s+([\d.]+)', state)
            if m: alpha = float(m.group(1))
            if re.search(r'/SMask\s*/None', state): clip = None
            else:
                m = re.search(r'/SMask\s+(\d+) 0 R', state)
                g = re.search(r'/G\s+(\d+) 0 R', obj(int(m.group(1)))) if m else None
                if g:
                    hdr, body = stream(int(g.group(1)))
                    mm = re.search(r'/Matrix\s*\[([^\]]*)\]', hdr)
                    shape = []
                    run(body, mul([float(v) for v in mm.group(1).split()] if mm else [1, 0, 0, 1, 0, 0], ctm), shape)
                    clip = ''.join(p for p, _, _, _, _ in shape) or None
                    xy = [float(v) for v in re.findall(r'-?\d+\.\d+', clip or '')]
                    # Una máscara que sobresale del viewport por todos los lados (el marco de la hoja) no recorta nada.
                    if xy and min(xy[0::2]) < -0.5 < W + 0.5 < max(xy[0::2]) \
                            and min(xy[1::2]) < -0.5 < H + 0.5 < max(xy[1::2]):
                        clip = None
        elif t in ('f', 'f*', 'F'):
            xy = [float(v) for v in re.findall(r'-?\d+\.\d+', cur)]
            inside = xy and max(xy[0::2]) > 0 and min(xy[0::2]) < W and max(xy[1::2]) > 0 and min(xy[1::2]) < H
            if inside and fill != skip:
                rule = 'evenOdd' if t == 'f*' else 'nonZero'
                sink.append((cur, fill, rule, group_alpha * alpha, outer + ((clip,) if clip else ())))
            cur = ''
        elif t in ('n', 'S', 's'): cur = ''
        elif t == 'Do':  # Form XObject (grupos de transparencia de Figma)
            hdr, body = stream(ref(stack[-1]))
            if '/Form' in hdr:
                mm = re.search(r'/Matrix\s*\[([^\]]*)\]', hdr)
                run(body, mul([float(v) for v in mm.group(1).split()] if mm else [1, 0, 0, 1, 0, 0], ctm), sink,
                    group_alpha * alpha, outer + ((clip,) if clip else ()))
        stack = []


page = re.search(r'/Type\s*/Page\b.*?/Contents\s+(\d+) 0 R', pdf, re.S)
run(stream(int(page.group(1)))[1], [1, 0, 0, 1, 0, 0], paths)


def runs():  # tramos seguidos con el mismo recorte
    group = []
    for p in paths:
        if group and group[-1][4] != p[4]:
            yield group[0][4], group; group = []
        group.append(p)
    if group: yield group[0][4], group


if out.endswith('.svg'):
    defs, body, n = '', '', 0
    for clips, group in runs():
        items = ''.join('<path fill="#%s" fill-rule="%s"%s d="%s"/>'
                        % (c, r.lower(), ' fill-opacity="%g"' % a if a < 1 else '', p) for p, c, r, a, _ in group)
        for clip in reversed(clips):
            n += 1
            defs += '<clipPath id="c%d"><path d="%s"/></clipPath>' % (n, clip)
            items = '<g clip-path="url(#c%d)">%s</g>' % (n, items)
        body += items
    open(out, 'w').write('<svg xmlns="http://www.w3.org/2000/svg" width="%g" height="%g" viewBox="0 0 %g %g">%s%s</svg>'
                         % (W, H, W, H, '<defs>%s</defs>' % defs if defs else '', body))
else:
    body = ''
    for clips, group in runs():
        pad = '    ' * (len(clips) + 1)
        text = ''.join('\n%s<path android:fillColor="#%s" android:fillType="%s"%s\n%s    android:pathData="%s" />'
                       % (pad, c, r, ' android:fillAlpha="%g"' % a if a < 1 else '', pad, p) for p, c, r, a, _ in group)
        for depth in range(len(clips), 0, -1):  # de dentro afuera
            ind = '    ' * depth
            text = '\n%s<group>\n%s    <clip-path android:pathData="%s" />%s\n%s</group>' % (ind, ind, clips[depth - 1], text, ind)
        body += text
    open(out, 'w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
                         '    android:width="%gdp" android:height="%gdp"\n'
                         '    android:viewportWidth="%g" android:viewportHeight="%g">%s\n</vector>\n'
                         % (W, H, W, H, body))
print('%s: %d paths, viewport %gx%g' % (out, len(paths), W, H))
