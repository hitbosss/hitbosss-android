#!/usr/bin/env node
// fig — lee los .fig de la 4.0 (assets-4.0/) y saca medidas, colores y tipografías. Ver README.md.
'use strict';
const fs = require('fs');
const path = require('path');
const { loadFig, gid } = require('./load');
const { resolveTree, indexFig, refNode, hex, r2, unitVal } = require('./resolve');

const REPO = path.resolve(__dirname, '..', '..', '..');
const FILES = {
  scope: path.join(REPO, 'assets-4.0', 'HITBOSSS SCOPE.fig'),
  lib: path.join(REPO, 'assets-4.0', 'HITBOSSS LIBRARY.fig'),
};
// Prefijo del id de pantalla de las specs → página del SCOPE. La numeración de algunas specs no coincide con el Figma
// del 2026-11-28 (Ajustes renumerado, UPL con otro orden): si no sale, buscar por nombre con `fig find`.
const AREA_PAGE = { LOG: 'Login', RNK: 'Ranking', UPL: 'Ranking', PRF: 'Perfil', SET: 'Ajustes', MTF: 'Métricas',
  MTS: 'Métricas', SHR: 'Sharering', TUT: 'Tutoriales', ANI: 'Animaciones', ADP: 'Pantallas Especiales' };

const USAGE = `Uso: .claude/tools/fig/fig [--lib|--scope|--file F.fig] <orden> ...

  pages                         páginas y sus secciones/marcos de primer nivel
  find <texto> [--type T,..] [--in <página>] [--text] [--limit N]
                                busca nodos por nombre (o por contenido con --text); da id, tipo, tamaño y ruta
  dump <ref> [--depth N] [--json] [--hidden] [--shapes] [--no-vars] [--abs]
                                árbol resuelto (instancias con overrides) con medidas en dp, auto-layout, radios,
                                bordes, rellenos (color + variable/estilo), sombras y texto
  tokens [--json]               variables (colecciones × modos) y estilos de texto/color/efecto (mejor con --lib)
  ds-check                      compara los tokens de la app (HbPalette, HbColors, HbTypography, HbDimens) con la
                                LIBRARY y saca tablas Markdown (base de design/fig-tokens.md)
  aliases                       equivalencias de las variables de color del SCOPE con los tokens de la LIBRARY
  usage <estilo|variable> [--in <página>]
                                dónde se usa un estilo de texto o una variable (por componente o pantalla), p. ej.
                                «Figure/M/ExtraBold» o «bg/media»; casa por contenido del nombre
  node <id>                     el nodo crudo en JSON (depuración)
  selftest                      comprobaciones de la herramienta con los dos .fig

  <ref>: id «1234:5678» · id de pantalla de las specs «RNK-07.1» (Android) · ruta «Ranking/Android/07.1»
         (segmentos separados por «/» sin espacios; cada uno casa con el nombre exacto, por prefijo o contenido)
  Por defecto: SCOPE para find/dump/pages y LIBRARY para tokens.`;

function parseArgs(argv) {
  const a = { _: [], flags: {} };
  for (let i = 0; i < argv.length; i++) {
    const x = argv[i];
    if (x.startsWith('--')) {
      const k = x.slice(2);
      if (['type', 'in', 'limit', 'depth', 'file'].includes(k)) a.flags[k] = argv[++i];
      else a.flags[k] = true;
    } else a._.push(x);
  }
  return a;
}

const norm = s => (s || '').normalize('NFC').toLowerCase().replace(/\s+/g, ' ').trim();

function pathOf(F, id) {
  const a = [];
  let cur = F.parent.get(id);
  while (cur && cur !== F.root) { a.unshift(F.nodes.get(cur).name); cur = F.parent.get(cur); }
  return a;
}

function matchScore(name, seg) {
  const n = norm(name), s = norm(seg);
  if (!s) return 0;
  if (n === s) return 4;
  if (n.startsWith(s + ' ·') || n.startsWith(s + ' ')) return 3;
  if (n.startsWith(s)) return 2;
  if (n.includes(s)) return 1;
  return 0;
}

// Resuelve <ref> a una lista de candidatos ordenada (el primero es el que se usa).
function resolveRef(F, ref) {
  if (/^\d+:\d+$/.test(ref)) return F.nodes.has(ref) ? [ref] : [];
  let segs;
  const m = ref.match(/^([A-Z]{3})-(N?)(\d+[A-Z]?(?:\.\d+)?)$/);
  if (m && AREA_PAGE[m[1]]) segs = [AREA_PAGE[m[1]], 'Android', m[3]];
  else segs = ref.split(/(?<! )\/(?! )/);
  const last = segs[segs.length - 1];
  const before = segs.slice(0, -1);
  const cands = [];
  for (const n of F.nodes.values()) {
    if (!n.name || n.type === 'CANVAS' || n.type === 'DOCUMENT') continue;
    const sc = matchScore(n.name, last);
    if (!sc) continue;
    const anc = pathOf(F, n.id);
    // el primer segmento es la página: tiene que casar con anc[0]
    let i = 0, ok = true, bonus = 0;
    for (const s of before) {
      let found = false;
      while (i < anc.length) { const v = matchScore(anc[i++], s); if (v) { found = true; bonus += v; break; } }
      if (!found) { ok = false; break; }
    }
    if (!ok) continue;
    const frameBonus = ['FRAME', 'INSTANCE', 'SYMBOL', 'SECTION', 'COMPONENT_SET'].includes(n.type) ? 1 : 0;
    const android = anc.some(x => /android/i.test(x)) ? 0.5 : 0;
    cands.push({ id: n.id, score: sc * 10 + bonus + frameBonus + android - anc.length * 0.01 });
  }
  cands.sort((a, b) => b.score - a.score);
  return cands.map(c => c.id);
}

function fmt(v) { return v === undefined || v === null ? '' : String(r2(v)); }

function paintStr(p) {
  if (p.color) return p.color + (p.opacity !== undefined ? ` ×${p.opacity}` : '') + (p.var ? ` (${p.var}${p.stored ? ', hex guardado' : ''})` : '');
  if (p.gradient) return `gradiente ${p.gradient} [${p.stops.join(', ')}]` + (p.opacity !== undefined ? ` ×${p.opacity}` : '');
  if (p.image) return `imagen` + (p.opacity !== undefined ? ` ×${p.opacity}` : '');
  return p.type;
}

function lineFor(o, opts) {
  const bits = [];
  const kind = o.type === 'INSTANCE' ? '[I]' : o.type === 'TEXT' ? 'T' : o.type;
  let head = `${kind} «${o.name}»`;
  if (o.type === 'INSTANCE' && o.master && o.master !== o.name) head += ` ⟵ ${o.component ? o.component + ' › ' : ''}${o.master}`;
  if (o.icon) head += ' (icono)';
  bits.push(head);
  bits.push(`${fmt(o.w)}×${fmt(o.h)} @${fmt(o.x)},${fmt(o.y)}` + (o.rot ? ` rot ${o.rot}°` : ''));
  if (o.hidden) bits.push('OCULTO');
  if (o.opacity !== undefined) bits.push(`opacidad ${o.opacity}`);
  if (o.layout) {
    const l = o.layout;
    let s = `${l.dir} gap ${l.gap}`;
    if (l.pad) s += ` pad ${l.pad[0]}/${l.pad[1]}/${l.pad[2]}/${l.pad[3]}`;
    if (l.main) s += ` main ${l.main}`;
    if (l.cross) s += ` cross ${l.cross}`;
    if (l.wrap) s += ` wrap${l.crossGap ? ' ' + l.crossGap : ''}`;
    s += ` ${l.sizing}`;
    bits.push(s);
  }
  if (o.child) bits.push(Object.entries(o.child).map(([k, v]) => v === true ? k : `${k} ${v}`).join(' '));
  if (o.radius !== undefined) bits.push(`radio ${Array.isArray(o.radius) ? o.radius.join('/') : o.radius}`);
  if (o.fills && o.type !== 'TEXT') bits.push('fondo ' + o.fills.map(paintStr).join(' + ') + (o.fillStyle ? ` [${o.fillStyle}]` : ''));
  if (o.strokes) {
    const w = typeof o.strokeWeight === 'object' ? `t${o.strokeWeight.t} r${o.strokeWeight.r} b${o.strokeWeight.b} l${o.strokeWeight.l}` : o.strokeWeight;
    bits.push(`borde ${w} ${(o.strokeAlign || '').toLowerCase()} ` + o.strokes.map(paintStr).join(' + ') + (o.dash ? ` dash ${o.dash.join(',')}` : '') + (o.strokeStyle ? ` [${o.strokeStyle}]` : ''));
  }
  if (o.effects) bits.push(o.effects.map(e => `${e.type.toLowerCase()} ${e.color || ''}${e.var ? ' (' + e.var + (e.stored ? ', hex guardado' : '') + ')' : ''} ${fmt(e.x)},${fmt(e.y)} blur ${fmt(e.blur)}${e.spread ? ' spread ' + e.spread : ''}`).join(' + ') + (o.effectStyle ? ` [${o.effectStyle}]` : ''));
  if (o.text) {
    const t = o.text;
    let s = `${t.font} ${t.size}`;
    if (t.lineHeight) s += `/${t.lineHeight.px !== undefined ? t.lineHeight.px : '?'}` + (t.lineHeight.pct !== undefined ? ` (${t.lineHeight.pct}%)` : t.lineHeight.mult !== undefined ? ` (×${t.lineHeight.mult})` : '');
    if (t.letterSpacing) s += ` ls ${t.letterSpacing.px}` + (t.letterSpacing.pct !== undefined ? ` (${t.letterSpacing.pct}%)` : '');
    if (t.case) s += ` ${t.case}`;
    if (t.align) s += ` ${t.align.toLowerCase()}`;
    if (t.decoration) s += ` ${t.decoration.toLowerCase()}`;
    if (o.fills) s += ' ' + o.fills.map(paintStr).join(' + ');
    if (t.style) s += ` [${t.style}]`;
    bits.push(s);
  }
  if (o.vars && !opts['no-vars']) bits.push('vars{' + Object.entries(o.vars).map(([k, v]) => `${k.toLowerCase()}=${v}`).join(', ') + '}');
  if (o.more) bits.push(`… ${o.more} hijos (sube --depth)`);
  let line = bits.join(' · ');
  if (o.type === 'TEXT') line += `\n${'"' + (o.chars || '').replace(/\n/g, ' ⏎ ').slice(0, 160) + '"'}`;
  return line;
}

function printTree(o, opts, depth = 0, parentXY = null) {
  const ind = '  '.repeat(depth);
  const show = opts.abs || !parentXY ? o : Object.assign({}, o, { x: r2(o.x - parentXY[0]), y: r2(o.y - parentXY[1]) });
  const lines = lineFor(show, opts).split('\n');
  console.log(ind + lines[0]);
  for (const l of lines.slice(1)) console.log(ind + '    ' + l);
  for (const c of o.children || []) printTree(c, opts, depth + 1, [o.x, o.y]);
}

function cmdPages(F) {
  for (const pg of F.kids.get(F.root) || []) {
    const p = F.nodes.get(pg);
    console.log(`PÁGINA «${p.name}»`);
    for (const c of F.kids.get(pg) || []) {
      const n = F.nodes.get(c);
      if (['SECTION', 'FRAME', 'COMPONENT_SET', 'SYMBOL', 'INSTANCE'].includes(n.type) && n.name) console.log(`  ${n.id} ${n.type} «${n.name}» ${fmt(n.size && n.size.x)}×${fmt(n.size && n.size.y)}`);
    }
  }
}

function cmdFind(F, q, flags) {
  // Un id de pantalla de las specs («RNK-07.1») o una ruta («Ranking/Android/07.1»): candidatos de dump.
  if (/^[A-Z]{3}-N?\d/.test(q) || /(?<! )\/(?! )/.test(q)) {
    const c = resolveRef(F, q).slice(0, +(flags.limit || 20));
    for (const id of c) { const n = F.nodes.get(id); console.log(`${id} ${n.type} ${fmt(n.size && n.size.x)}×${fmt(n.size && n.size.y)} «${n.name}»\n    ${pathOf(F, id).join(' / ')}`); }
    if (!c.length) { console.log('Sin resultados.'); process.exitCode = 1; }
    return;
  }
  const types = flags.type ? new Set(flags.type.toUpperCase().split(',')) : null;
  const limit = +(flags.limit || 60);
  const nq = norm(q);
  let shown = 0, total = 0;
  for (const n of F.nodes.values()) {
    if (types && !types.has(n.type)) continue;
    if (n.type === 'DOCUMENT' || n.type === 'CANVAS') continue;
    const hay = flags.text ? (n.textData && n.textData.characters) : n.name;
    if (!hay || !norm(hay).includes(nq)) continue;
    const anc = pathOf(F, n.id);
    if (flags.in && !norm(anc[0] || '').includes(norm(flags.in))) continue;
    total++;
    if (shown >= limit) continue;
    shown++;
    const extra = flags.text ? ` "${n.textData.characters.replace(/\n/g, ' ⏎ ').slice(0, 80)}"` : '';
    console.log(`${n.id} ${n.type} ${fmt(n.size && n.size.x)}×${fmt(n.size && n.size.y)} «${n.name}»${extra}\n    ${anc.join(' / ')}`);
  }
  if (total > shown) console.log(`… ${total - shown} más (--limit, --type, --in)`);
  if (!total) { console.log('Sin resultados.'); process.exitCode = 1; }
}

function cmdDump(F, ref, flags) {
  const c = resolveRef(F, ref);
  if (!c.length) { console.error(`No encuentro «${ref}». Prueba con fig find.`); process.exitCode = 1; return; }
  if (c.length > 1) {
    console.error(`«${ref}»: ${c.length} candidatos; uso el primero. Otros:`);
    for (const id of c.slice(1, 6)) console.error(`  ${id} ${F.nodes.get(id).type} «${F.nodes.get(id).name}» — ${pathOf(F, id).join(' / ')}`);
  }
  const id = c[0];
  const tree = resolveTree(F, id, { depth: flags.depth !== undefined ? +flags.depth : 99, hidden: !!flags.hidden, shapes: !!flags.shapes });
  if (flags.json) { console.log(JSON.stringify(tree, null, 1)); return; }
  console.log(`# ${pathOf(F, id).join(' / ')} / ${F.nodes.get(id).name}  (${id})`);
  console.log(`# medidas en dp (1 px del Figma = 1 dp); @x,y ${flags.abs ? 'respecto al marco raíz' : 'respecto al padre'}; pad = arriba/dcha/abajo/izda; tamaño texto/interlineado`);
  printTree(tree, flags);
}

function varValueStr(F, vd, depth = 0) {
  if (!vd || !vd.value) return '?';
  const v = vd.value;
  if (v.alias) { const t = refNode(F, v.alias); return t ? `→ ${t.name}` : '→ ?'; }
  if (v.colorValue) return hex(v.colorValue);
  if (v.floatValue !== undefined) return fmt(v.floatValue);
  if (v.textValue !== undefined) return JSON.stringify(v.textValue);
  if (v.boolValue !== undefined) return String(v.boolValue);
  return JSON.stringify(v).slice(0, 60);
}

// Valor final de una variable en un modo (sigue alias entre colecciones; si la colección destino tiene un solo modo, usa ese).
function finalValue(F, varNode, modeName, seen = 0) {
  if (!varNode || seen > 8) return null;
  const set = refNode(F, varNode.variableSetID);
  const modes = (set && set.variableSetModes) || [];
  const entries = (varNode.variableDataValues && varNode.variableDataValues.entries) || [];
  let mode = modes.find(m => m.name === modeName) || modes[0];
  let e = mode ? entries.find(x => gid(x.modeID) === gid(mode.id)) : null;
  if (!e) e = entries[0];
  if (!e) return null;
  const v = e.variableData.value || {};
  if (v.alias) return finalValue(F, refNode(F, v.alias), modeName, seen + 1);
  if (v.colorValue) return hex(v.colorValue);
  if (v.floatValue !== undefined) return fmt(v.floatValue);
  return varValueStr(F, e.variableData);
}

function cmdTokens(F, flags) {
  indexFig(F);
  const sets = [...F.nodes.values()].filter(n => n.type === 'VARIABLE_SET' && !n.isSoftDeleted);
  const vars = [...F.nodes.values()].filter(n => n.type === 'VARIABLE' && !n.isSoftDeleted);
  const out = { collections: [], textStyles: [], fillStyles: [], effectStyles: [] };
  for (const s of sets) {
    const vs = vars.filter(v => { const t = refNode(F, v.variableSetID); return t && t.id === s.id; });
    if (!vs.length) continue;
    const modes = (s.variableSetModes || []).map(m => m.name);
    const col = { name: s.name, modes, vars: [] };
    for (const v of vs.sort((a, b) => (a.sortPosition || '') < (b.sortPosition || '') ? -1 : 1)) {
      const entries = (v.variableDataValues && v.variableDataValues.entries) || [];
      const vals = {};
      for (const m of s.variableSetModes || []) {
        const e = entries.find(x => gid(x.modeID) === gid(m.id));
        const raw = e ? varValueStr(F, e.variableData) : '—';
        const fin = finalValue(F, v, m.name);
        vals[m.name] = raw.startsWith('→') && fin ? `${raw} = ${fin}` : raw;
      }
      col.vars.push({ name: v.name, type: v.variableResolvedType, values: vals });
    }
    out.collections.push(col);
  }
  for (const n of F.nodes.values()) {
    if (!n.styleType || n.isSoftDeleted) continue;
    if (n.styleType === 'TEXT') {
      const lh = unitVal(n.lineHeight, n.fontSize), ls = unitVal(n.letterSpacing, n.fontSize);
      out.textStyles.push({ name: n.name, font: n.fontName && `${n.fontName.family} ${n.fontName.style}`, size: r2(n.fontSize),
        lineHeight: lh && (lh.px !== undefined ? lh.px : null), lineHeightRaw: n.lineHeight, letterSpacing: ls && ls.px,
        letterSpacingRaw: n.letterSpacing, case: n.textCase && n.textCase !== 'ORIGINAL' ? n.textCase : undefined, id: n.id });
    } else if (n.styleType === 'FILL') {
      out.fillStyles.push({ name: n.name, fills: (n.fillPaints || []).map(p => require('./resolve').paint(F, p)).filter(Boolean), id: n.id });
    } else if (n.styleType === 'EFFECT') {
      out.effectStyles.push({ name: n.name, effects: (n.effects || []).filter(e => e.visible !== false).map(e => ({ type: e.type, color: e.color && hex(e.color), x: e.offset && r2(e.offset.x), y: e.offset && r2(e.offset.y), blur: r2(e.radius), spread: r2(e.spread) })), id: n.id });
    }
  }
  if (flags.json) { console.log(JSON.stringify(out, null, 1)); return; }
  for (const c of out.collections) {
    console.log(`\n## Colección «${c.name}» (${c.modes.join(' · ')})`);
    for (const v of c.vars) console.log(`  ${v.name} [${v.type}] ` + c.modes.map(m => (c.modes.length > 1 ? m + ': ' : '') + v.values[m]).join(' | '));
  }
  console.log('\n## Estilos de texto');
  for (const t of out.textStyles) {
    const lh = t.lineHeightRaw ? `${t.lineHeight} (${r2(t.lineHeightRaw.value)} ${t.lineHeightRaw.units.toLowerCase()})` : '—';
    const ls = t.letterSpacingRaw ? `${fmt(t.letterSpacing)} (${r2(t.letterSpacingRaw.value)} ${t.letterSpacingRaw.units.toLowerCase()})` : '—';
    console.log(`  ${t.name}: ${t.font} ${t.size} · interlineado ${lh} · tracking ${ls}${t.case ? ' · ' + t.case : ''}  (${t.id})`);
  }
  console.log('\n## Estilos de color');
  for (const s of out.fillStyles) console.log(`  ${s.name}: ${s.fills.map(paintStr).join(' + ')}  (${s.id})`);
  console.log('\n## Estilos de efecto');
  for (const s of out.effectStyles) console.log(`  ${s.name}: ${s.effects.map(e => `${e.type.toLowerCase()} ${e.color} ${e.x},${e.y} blur ${e.blur}${e.spread ? ' spread ' + e.spread : ''}`).join(' + ')}  (${s.id})`);
}

// Componente (SYMBOL, con su set de variantes) o página que contiene un nodo.
function ownerOf(F, id) {
  let p = F.parent.get(id), last = id;
  while (p && p !== F.root) {
    const n = F.nodes.get(p);
    if (n.type === 'SYMBOL') {
      const q = F.nodes.get(F.parent.get(p));
      return q && q.isStateGroup ? `${q.name} › ${n.name}` : n.name;
    }
    last = p; p = F.parent.get(p);
  }
  return '[pantallas] ' + (F.nodes.get(last).name || '?');
}

function cmdUsage(F, q, flags) {
  const nq = norm(q);
  const agg = new Map();
  const add = (n, what) => {
    if (flags.in && !norm(pathOf(F, n.id)[0] || '').includes(norm(flags.in))) return;
    const k = `${what} :: ${ownerOf(F, n.id)}`;
    agg.set(k, (agg.get(k) || 0) + 1);
  };
  const scan = (o, n, depth) => {
    if (!o || typeof o !== 'object' || depth > 8) return;
    if (o.alias && (o.alias.guid || o.alias.assetRef)) {
      const v = refNode(F, o.alias);
      if (v && norm(v.name).includes(nq)) add(n, v.name);
      return;
    }
    for (const k in o) if (k !== 'derivedSymbolData' && k !== 'fillGeometry' && k !== 'strokeGeometry' && k !== 'textData') scan(o[k], n, depth + 1);
  };
  for (const n of F.nodes.values()) {
    if (n.type === 'VARIABLE' || n.type === 'VARIABLE_SET') continue;
    for (const f of ['styleIdForText', 'styleIdForFill', 'styleIdForEffect', 'styleIdForStrokeFill']) {
      const s = refNode(F, n[f]);
      if (s && norm(s.name).includes(nq)) add(n, s.name);
    }
    scan({ a: n.fillPaints, b: n.strokePaints, c: n.effects, d: n.variableConsumptionMap }, n, 0);
    for (const o of (n.symbolData && n.symbolData.symbolOverrides) || []) {
      for (const f of ['styleIdForText', 'styleIdForFill']) { const s = refNode(F, o[f]); if (s && norm(s.name).includes(nq)) add(n, s.name + ' (override)'); }
      scan({ a: o.fillPaints, b: o.strokePaints, c: o.variableConsumptionMap }, n, 0);
    }
  }
  const rows = [...agg.entries()].sort((a, b) => a[0] < b[0] ? -1 : 1);
  for (const [k, v] of rows) console.log(`${String(v).padStart(4)}  ${k}`);
  if (!rows.length) { console.log('Sin usos.'); process.exitCode = 1; }
}

function main() {
  const a = parseArgs(process.argv.slice(2));
  const cmd = a._[0];
  if (!cmd || a.flags.help || cmd === 'help') { console.log(USAGE); return; }
  if (cmd === 'selftest') return require('./selftest')(FILES, REPO);
  if (cmd === 'ds-check' || cmd === 'aliases') {
    const { dsCheck, scopeAliases } = require('./ds-check');
    const L = indexFig(loadFig(FILES.lib));
    if (cmd === 'ds-check') console.log(dsCheck(L, REPO));
    else console.log(scopeAliases(indexFig(loadFig(FILES.scope)), L));
    return;
  }
  const which = a.flags.file ? a.flags.file : a.flags.lib ? FILES.lib : a.flags.scope ? FILES.scope : cmd === 'tokens' ? FILES.lib : FILES.scope;
  if (!fs.existsSync(which)) { console.error(`No está ${which} (los .fig van en assets-4.0/, ignorados por git).`); process.exit(2); }
  const F = indexFig(loadFig(which));
  switch (cmd) {
    case 'pages': return cmdPages(F);
    case 'find': if (!a._[1]) break; return cmdFind(F, a._.slice(1).join(' '), a.flags);
    case 'dump': if (!a._[1]) break; return cmdDump(F, a._.slice(1).join(' '), a.flags);
    case 'tokens': return cmdTokens(F, a.flags);
    case 'usage': if (!a._[1]) break; return cmdUsage(F, a._.slice(1).join(' '), a.flags);
    case 'node': {
      const n = F.nodes.get(a._[1]);
      if (!n) { console.error('No existe ' + a._[1]); process.exitCode = 1; return; }
      const { fillGeometry, strokeGeometry, derivedSymbolData, ...rest } = n;
      console.log(JSON.stringify(rest, null, 1));
      return;
    }
  }
  console.log(USAGE); process.exitCode = 2;
}

main();
