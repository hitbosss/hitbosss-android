// fig ds-check: compara los tokens del Design System de la app (HbPalette, HbColors, HbTypography, HbDimens) con las
// variables y estilos de la LIBRARY. Saca Markdown (base de design/fig-tokens.md).
'use strict';
const fs = require('fs');
const path = require('path');
const { gid } = require('./load');
const { indexFig, refNode, hex, r2 } = require('./resolve');

const THEME = 'app/src/main/java/com/hitbosss/presentation/designsystem/theme';

// «bg/inverse-pressed» → bgInversePressed · «Label/M/SemiBold» → labelMSemiBold · «Figure/XL» → figureXl
const camel = s => s.split(/[\/\-\s]+/).filter(Boolean).map((w, i) => {
  const x = /^[^a-z]*$/.test(w) ? w.toLowerCase() : w; // «XL», «2XS» → xl, 2xs; «SemiBold» se queda
  return i === 0 ? x.charAt(0).toLowerCase() + x.slice(1) : x.charAt(0).toUpperCase() + x.slice(1);
}).join('');

function libVars(F) {
  const out = new Map(); // name → { set, type, values: {mode: final} }
  for (const v of F.nodes.values()) {
    if (v.type !== 'VARIABLE' || v.isSoftDeleted || v.sourceLibraryKey) continue;
    const set = refNode(F, v.variableSetID);
    if (!set || set.isSoftDeleted) continue;
    const vals = {};
    for (const m of set.variableSetModes || []) vals[m.name] = finalValue(F, v, m.name);
    out.set(`${set.name}::${v.name}`, { set: set.name, name: v.name, type: v.variableResolvedType, values: vals });
  }
  return out;
}

function finalValue(F, v, modeName, depth = 0) {
  if (!v || depth > 8) return null;
  const set = refNode(F, v.variableSetID);
  const modes = (set && set.variableSetModes) || [];
  const mode = modes.find(m => m.name === modeName) || modes[0];
  const entries = (v.variableDataValues && v.variableDataValues.entries) || [];
  const e = (mode && entries.find(x => gid(x.modeID) === gid(mode.id))) || entries[0];
  if (!e) return null;
  const val = e.variableData.value || {};
  if (val.alias) return finalValue(F, refNode(F, val.alias), modeName, depth + 1);
  if (val.colorValue) return hex(val.colorValue);
  if (val.floatValue !== undefined) return r2(val.floatValue);
  if (val.textValue !== undefined) return val.textValue;
  return null;
}

function read(repo, f) { return fs.readFileSync(path.join(repo, THEME, f), 'utf8'); }

function parsePalette(src) {
  const pal = {};
  for (const m of src.matchAll(/val (\w+) = Color\(0x([0-9A-Fa-f]{8})\)/g)) {
    const a = m[2].slice(0, 2).toUpperCase(), rgb = m[2].slice(2).toUpperCase();
    pal[m[1]] = '#' + rgb + (a === 'FF' ? '' : a);
  }
  return pal;
}

function alphaHex(base, a) { return base.slice(0, 7) + Math.round(a * 255).toString(16).padStart(2, '0').toUpperCase(); }

function parseColors(src, pal) {
  const blocks = {};
  for (const [name, mode] of [['LightHbColors', 'Light'], ['DarkHbColors', 'Dark']]) {
    const start = src.indexOf(`val ${name} = HbColors(`);
    const body = src.slice(start, src.indexOf('\n)', start));
    const map = {};
    for (const m of body.matchAll(/^\s+(\w+) = HbPalette\.(\w+)(?:\((\d*\.?\d+)f\))?,/gm)) {
      const [, tok, ref, alpha] = m;
      if (alpha) map[tok] = alphaHex(ref === 'alphaBlack' ? pal.Black : pal.White, parseFloat(alpha));
      else map[tok] = pal[ref] || `?${ref}`;
    }
    blocks[mode] = map;
  }
  // Metales: Light = HbPalette.<Metal><Parte>; Dark igual salvo surface = <Metal>SurfaceDark.
  for (const metal of ['Gold', 'Silver', 'Bronze']) {
    for (const part of ['Surface', 'Start', 'End', 'Edge', 'Ink']) {
      const tok = camel(`metal/${metal}-${part}`);
      blocks.Light[tok] = pal[metal + part];
      blocks.Dark[tok] = part === 'Surface' ? pal[metal + 'SurfaceDark'] : pal[metal + part];
    }
  }
  return blocks;
}

const WEIGHTS = { Normal: 'Regular', Medium: 'Medium', SemiBold: 'SemiBold', Bold: 'Bold', ExtraBold: 'ExtraBold' };

function parseTypography(src) {
  const consts = {};
  for (const m of src.matchAll(/const val (\w+) = (-?\d*\.?\d+)f/g)) consts[m[1]] = parseFloat(m[2]);
  const start = src.indexOf('val DefaultHbTypography = HbTypography(');
  const body = src.slice(start, src.indexOf('\n)', start));
  const styles = {};
  for (const m of body.matchAll(/^\s+(\w+) = hb\((\w+), FontWeight\.(\w+), (\d+), (\d+)(.*)\),?$/gm)) {
    const [, tok, fam, w, size, lh, rest] = m;
    const tr = rest.match(/trackingEm = (-?\d*\.?\d+f|\w+)/);
    let tracking = 0;
    if (tr) tracking = tr[1].endsWith('f') ? parseFloat(tr[1]) : consts[tr[1]];
    styles[tok] = { family: fam === 'SairaCondensed' ? 'Saira Condensed' : fam, weight: WEIGHTS[w] || w, size: +size,
      lineHeight: +lh, trackingPct: r2(tracking * 100), caps: /caps = true/.test(rest), underline: /underline = true/.test(rest) };
  }
  return styles;
}

// «Label/M/SemiBold» → labelMSemiBold; Regular (Body), Medium (Label) y Bold (Figure) son el estilo base sin sufijo.
function styleToken(name) {
  const p = name.split('/');
  if (p[0] === 'Body' && p[2] === 'Regular') p.pop();
  else if (p[0] === 'Label' && p[2] === 'Medium') p.pop();
  else if (p[0] === 'Figure' && p[2] === 'Bold') p.pop();
  return camel(p.join('/'));
}

function parseDimens(src) {
  const obj = name => {
    const s = src.indexOf(`object ${name} {`);
    if (s < 0) return {};
    const body = src.slice(s, src.indexOf('\n}', s));
    const o = {};
    for (const m of body.matchAll(/val (\w+)(?:: \w+)? = (\d+(?:\.\d+)?)\.dp/g)) o[m[1]] = +m[2];
    if (/val full: Shape = CircleShape/.test(body)) o.full = 999;
    return o;
  };
  return { spacing: obj('HbSpacing'), radius: obj('HbRadius'), border: obj('HbBorder'), motion: (() => {
    const s = src.indexOf('object HbMotion {'); const body = s < 0 ? '' : src.slice(s, src.indexOf('\n}', s));
    const o = {}; for (const m of body.matchAll(/const val (\w+) = (\d+)/g)) o[m[1]] = +m[2]; return o;
  })(), shadows: (() => {
    const o = {}; for (const m of src.matchAll(/(\w+)\(HbShadow\(offsetY = (\d+)\.dp, blur = (\d+)\.dp, alpha = (\d*\.?\d+)f\)\)/g)) o[m[1]] = { y: +m[2], blur: +m[3], alpha: +m[4] }; return o;
  })() };
}

// «space/3xs» → xs3 ; «radius/2xs» → xs2 ; «space/md» → md
function scaleToken(name) {
  const last = name.split('/').pop();
  const m = last.match(/^(\d)(\w+)$/);
  return m ? m[2] + m[1] : last;
}

function dsCheck(F, repo) {
  indexFig(F);
  const vars = libVars(F);
  const pal = parsePalette(read(repo, 'HbPalette.kt'));
  const colors = parseColors(read(repo, 'HbColors.kt'), pal);
  const type = parseTypography(read(repo, 'HbTypography.kt'));
  const dim = parseDimens(read(repo, 'HbDimens.kt'));
  const L = [];
  const row = (...c) => L.push('| ' + c.join(' | ') + ' |');

  // 1. Primitivas
  L.push('### Primitivas (LIBRARY «Primitives» frente a `HbPalette`)', '');
  row('Variable', 'LIBRARY', 'App', 'Estado'); row('---', '---', '---', '---');
  let okP = 0;
  for (const v of vars.values()) {
    if (v.set !== 'Primitives' || v.type !== 'COLOR') continue;
    const lib = v.values.Value;
    let tok = null;
    const m = v.name.match(/^(\w+)(?:-(\w+))?\/(\d+)$/);
    if (v.name === 'base/white') tok = 'White';
    else if (v.name === 'base/black') tok = 'Black';
    else if (v.name === 'base/transparent') tok = null;
    else if (m && !m[2]) tok = m[1].charAt(0).toUpperCase() + m[1].slice(1) + m[3];
    else if (v.name.startsWith('metal/')) tok = camel(v.name.replace('metal/', '')).replace(/^./, c => c.toUpperCase());
    let app = tok ? pal[tok] : undefined;
    if (!app && m && m[2]) { // alpha-black/400 → alphaBlack(0.24)
      const alphas = { 100: 0.04, 200: 0.08, 300: 0.16, 400: 0.24, 500: 0.40, 600: 0.56, 700: 0.72, 800: 0.88 };
      app = alphaHex(m[2] === 'black' ? pal.Black : pal.White, alphas[m[3]]);
      tok = `alpha${m[2] === 'black' ? 'Black' : 'White'}(${alphas[m[3]]})`;
    }
    if (v.name === 'grey/550') { tok = 'TertiarySample'; app = pal.TertiarySample; }
    if (app === lib) { okP++; continue; }
    row(`\`${v.name}\``, lib, app ? `${tok} = ${app}` : '—', app ? '**distinto**' : 'falta');
  }
  L.push('', `Iguales: ${okP}.`, '');

  // 2. Semánticos
  L.push('### Color semántico (LIBRARY «Semantic» Light/Dark frente a `LightHbColors`/`DarkHbColors`)', '');
  row('Variable', 'Token', 'LIBRARY claro', 'App claro', 'LIBRARY oscuro', 'App oscuro', 'Estado'); row('---', '---', '---', '---', '---', '---', '---');
  let okS = 0; const seen = new Set();
  for (const v of vars.values()) {
    if (v.set !== 'Semantic') continue;
    const tok = camel(v.name);
    seen.add(tok);
    const a = colors.Light[tok], b = colors.Dark[tok];
    const la = v.values.Light, lb = v.values.Dark;
    if (a === la && b === lb) { okS++; continue; }
    const st = a === undefined ? 'falta en la app' : 'distinto';
    row(`\`${v.name}\``, `\`${tok}\``, la, a || '—', lb, b || '—', `**${st}**`);
  }
  for (const tok of Object.keys(colors.Light)) if (!seen.has(tok)) row('—', `\`${tok}\``, '—', colors.Light[tok], '—', colors.Dark[tok], 'solo en la app');
  L.push('', `Iguales en claro y oscuro: ${okS}.`, '');

  // 3. Tipografía
  L.push('### Tipografía (estilos de texto de la LIBRARY frente a `DefaultHbTypography`)', '');
  row('Estilo', 'Token', 'LIBRARY', 'App', 'Estado'); row('---', '---', '---', '---', '---');
  const styles = [...F.nodes.values()].filter(n => n.styleType === 'TEXT' && !n.isSoftDeleted);
  const seenT = new Set(); let okT = 0;
  for (const s of styles) {
    const tok = styleToken(s.name); seenT.add(tok);
    const lh = s.lineHeight && s.lineHeight.units === 'PIXELS' ? r2(s.lineHeight.value) : s.lineHeight && s.lineHeight.units === 'PERCENT' ? r2(s.lineHeight.value * s.fontSize / 100) : '?';
    const tr = s.letterSpacing && s.letterSpacing.units === 'PERCENT' ? r2(s.letterSpacing.value) : s.letterSpacing && s.letterSpacing.units === 'PIXELS' ? r2(s.letterSpacing.value / s.fontSize * 100) : 0;
    const lib = { family: s.fontName.family, weight: s.fontName.style, size: r2(s.fontSize), lineHeight: lh, trackingPct: tr,
      caps: s.textCase === 'UPPER', underline: s.textDecoration === 'UNDERLINE' };
    const app = type[tok];
    const desc = o => `${o.family} ${o.weight} ${o.size}/${o.lineHeight} · ${o.trackingPct}%${o.caps ? ' · MAYÚS' : ''}${o.underline ? ' · subrayado' : ''}`;
    if (!app) { row(`\`${s.name}\``, `\`${tok}\``, desc(lib), '—', '**falta en la app**'); continue; }
    const diffs = Object.keys(lib).filter(k => String(lib[k]) !== String(app[k]));
    if (!diffs.length) { okT++; continue; }
    row(`\`${s.name}\``, `\`${tok}\``, desc(lib), desc(app), `**distinto** (${diffs.join(', ')})`);
  }
  for (const tok of Object.keys(type)) if (!seenT.has(tok)) row('—', `\`${tok}\``, '—', 'definido', 'solo en la app');
  L.push('', `Iguales: ${okT}.`, '');

  // 4. Espacio, radios, bordes
  L.push('### Espacio, radios y bordes (LIBRARY «Space & Radius» frente a `HbSpacing`/`HbRadius`/`HbBorder`)', '');
  row('Variable', 'Token', 'LIBRARY', 'App', 'Estado'); row('---', '---', '---', '---', '---');
  let okD = 0;
  for (const v of vars.values()) {
    if (v.set !== 'Space & Radius') continue;
    const [grp] = v.name.split('/');
    const tok = scaleToken(v.name);
    const tbl = grp === 'space' ? dim.spacing : grp === 'radius' ? dim.radius : grp === 'border' ? dim.border : {};
    const objName = grp === 'space' ? 'HbSpacing' : grp === 'radius' ? 'HbRadius' : 'HbBorder';
    const app = tbl[tok];
    if (app === v.values.Value) { okD++; continue; }
    row(`\`${v.name}\``, `\`${objName}.${tok}\``, v.values.Value, app === undefined ? '—' : app, app === undefined ? '**falta en la app**' : '**distinto**');
  }
  L.push('', `Iguales: ${okD}.`, '');

  // 5. Motion
  L.push('### Motion (LIBRARY «Motion» frente a `HbMotion`)', '');
  row('Variable', 'LIBRARY', 'App', 'Estado'); row('---', '---', '---', '---');
  for (const v of vars.values()) {
    if (v.set !== 'Motion') continue;
    if (!v.name.startsWith('motion/duration/')) { row(`\`${v.name}\``, JSON.stringify(v.values[Object.keys(v.values)[0]]), '—', 'sin token (no aplica o no se usa)'); continue; }
    const tok = camel('duration/' + v.name.split('/').pop()) + 'Ms';
    const lib = v.values[Object.keys(v.values)[0]];
    const app = dim.motion[tok];
    row(`\`${v.name}\``, lib, app === undefined ? '—' : `${tok} = ${app}`, app === undefined ? 'falta en la app' : app === lib ? 'igual' : '**distinto**');
  }
  L.push('');

  // 6. Sombras
  L.push('### Sombras (estilos de efecto frente a `HbElevation`)', '');
  row('Estilo', 'LIBRARY', 'App', 'Estado'); row('---', '---', '---', '---');
  for (const s of F.nodes.values()) {
    if (s.styleType !== 'EFFECT' || s.isSoftDeleted) continue;
    const e = (s.effects || []).find(x => x.visible !== false);
    if (!e) continue;
    const lib = { y: r2(e.offset.y), blur: r2(e.radius), alpha: r2(e.color.a), color: hex({ ...e.color, a: 1 }) };
    const app = dim.shadows[s.name.split('/').pop()];
    const libS = `${lib.color} α${lib.alpha} 0,${lib.y} blur ${lib.blur}${e.spread ? ' spread ' + r2(e.spread) : ''}`;
    const appS = app ? `#111111 α${app.alpha} 0,${app.y} blur ${app.blur}` : '—';
    const same = app && app.y === lib.y && app.blur === lib.blur && Math.abs(app.alpha - lib.alpha) < 0.005 && lib.color === '#111111';
    row(`\`${s.name}\``, libS, appS, same ? 'igual' : '**distinto**');
  }
  L.push('');

  // 7. Plataforma (valores de componente por plataforma)
  L.push('### Plataforma (colección «iOS / Android», modo Android)', '');
  row('Variable', 'Android', 'iOS'); row('---', '---', '---');
  for (const v of vars.values()) if (v.set === 'iOS / Android') row(`\`${v.name}\``, v.values.Android, v.values.iOS);
  L.push('');
  return L.join('\n');
}

// «metal/gold-surface» → gold.surface (HbMetal); el resto, camelCase.
const appToken = n => { const m = n.match(/^metal\/(\w+)-(\w+)$/); return m ? `${m[1]}.${m[2]}` : camel(n); };

// Equivalencias de nombres: las variables que usan las pantallas del SCOPE (copias de versiones anteriores de la
// librería, p. ej. «background/interface/canvas») frente a los tokens de la LIBRARY, casando por valor claro + oscuro.
function scopeAliases(S, Lf) {
  indexFig(S); indexFig(Lf);
  const lib = [...libVars(Lf).values()].filter(v => v.set === 'Semantic');
  const out = [];
  const seen = new Set();
  for (const v of S.nodes.values()) {
    if (v.type !== 'VARIABLE' || v.variableResolvedType !== 'COLOR' || seen.has(v.name)) continue;
    const set = refNode(S, v.variableSetID);
    if (!set || !(set.variableSetModes || []).some(m => m.name === 'Dark')) continue;
    seen.add(v.name);
    const l = finalValue(S, v, 'Light'), d = finalValue(S, v, 'Dark');
    const same = lib.filter(x => x.values.Light === l && x.values.Dark === d).map(x => x.name);
    const exact = same.find(x => x === v.name) || same.find(x => x.split('/').pop() === v.name.split('/').pop());
    out.push({ scope: v.name, light: l, dark: d, lib: exact || same[0] || null, others: same.filter(x => x !== (exact || same[0])) });
  }
  out.sort((a, b) => a.scope < b.scope ? -1 : 1);
  const L = ['| Variable en el SCOPE | Claro | Oscuro | Token de la LIBRARY (mismo valor) | Token de la app |', '|---|---|---|---|---|'];
  for (const o of out) L.push(`| \`${o.scope}\` | ${o.light} | ${o.dark} | ${o.lib ? '`' + o.lib + '`' + (o.others.length ? ' (o ' + o.others.map(x => '`' + x + '`').join(', ') + ')' : '') : '**ninguno**'} | ${o.lib ? '`' + appToken(o.lib) + '`' : '—'} |`);
  return L.join('\n');
}

module.exports = { dsCheck, scopeAliases };
