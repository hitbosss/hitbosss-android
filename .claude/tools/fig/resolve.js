// Resuelve instancias (master + overrides + propiedades + medidas derivadas) y saca las propiedades visuales de cada
// nodo en px del Figma (= dp en Android: los marcos de pantalla miden 390 de ancho).
'use strict';
const { gid } = require('./load');

const HIDDEN_TYPES = new Set(['VARIABLE', 'VARIABLE_SET', 'KEYFRAME_TRACK', 'BRUSH']);
const SHAPE_TYPES = new Set(['VECTOR', 'BOOLEAN_OPERATION', 'STAR', 'LINE', 'ELLIPSE', 'REGULAR_POLYGON']);

// Índices auxiliares: por clave publicada (variables, estilos y componentes importados de la LIBRARY).
function indexFig(F) {
  if (F.byKey) return F;
  F.byKey = new Map();
  for (const n of F.nodes.values()) if (n.key && !F.byKey.has(n.key)) F.byKey.set(n.key, n);
  return F;
}

function refNode(F, ref) {
  if (!ref) return null;
  if (ref.guid) return F.nodes.get(gid(ref.guid)) || null;
  if (ref.assetRef) return F.byKey.get(ref.assetRef.key) || null;
  if (ref.sessionID !== undefined) return F.nodes.get(gid(ref)) || null;
  return null;
}

const r2 = v => (v === undefined || v === null) ? v : Math.round(v * 100) / 100;
const hex = c => '#' + [c.r, c.g, c.b].map(x => Math.round(x * 255).toString(16).padStart(2, '0')).join('').toUpperCase()
  + (c.a !== undefined && c.a < 0.999 ? Math.round(c.a * 255).toString(16).padStart(2, '0').toUpperCase() : '');

function varName(F, colorVar) {
  const a = colorVar && colorVar.value && colorVar.value.alias;
  if (!a) return null;
  const v = refNode(F, a);
  return v ? v.name : '?var';
}

// Clave de una colección de variables: su clave publicada (las copias de la misma colección en el fichero la comparten).
function setKey(F, ref) {
  if (!ref) return null;
  if (ref.assetRef) return ref.assetRef.key;
  const s = refNode(F, ref);
  return s ? (s.key || s.id) : null;
}

// Modos activos (colección → modo) tras aplicar el variableModeBySetMap de un nodo u override.
function withModes(F, modes, map) {
  const entries = (map && map.entries) || [];
  if (!entries.length) return modes;
  const m = new Map(modes);
  for (const e of entries) { const k = setKey(F, e.variableSetID); if (k && e.variableModeID) m.set(k, gid(e.variableModeID)); }
  return m;
}

// Valor de color de una variable en los modos activos (sigue alias). null si no se puede resolver.
function resolveColorVar(F, v, modes, depth = 0) {
  if (!v || depth > 10) return null;
  const set = refNode(F, v.variableSetID);
  const setModes = (set && set.variableSetModes) || [];
  const entries = (v.variableDataValues && v.variableDataValues.entries) || [];
  if (!entries.length) return null;
  const k = setKey(F, v.variableSetID);
  const want = (k && modes && modes.get(k)) || (setModes[0] && gid(setModes[0].id));
  const e = entries.find(x => gid(x.modeID) === want) || (entries.length === 1 || !want ? entries[0] : null);
  if (!e) return null;
  const val = e.variableData && e.variableData.value || {};
  if (val.alias) return resolveColorVar(F, refNode(F, val.alias), modes, depth + 1);
  return val.colorValue || null;
}

// Color de un relleno, borde o sombra: manda la variable resuelta con el modo del marco (claro/oscuro); el hex guardado
// en el relleno puede estar desfasado. Si hay variable y no se puede resolver, se marca como «hex guardado».
function colorOf(F, stored, colorVar, modes) {
  const a = colorVar && colorVar.value && colorVar.value.alias;
  if (!a) return { color: hex(stored) };
  const v = refNode(F, a);
  const c = v ? resolveColorVar(F, v, modes) : null;
  if (!c) return { color: hex(stored), var: v ? v.name : '?var', stored: true };
  // La opacidad del relleno va aparte; el alfa del color sale de la variable.
  return { color: hex(c), var: v.name };
}

function paint(F, p, modes) {
  if (!p || p.visible === false) return null;
  const op = p.opacity !== undefined && p.opacity < 0.999 ? r2(p.opacity) : undefined;
  if (p.type === 'SOLID') {
    const o = colorOf(F, p.color, p.colorVar, modes);
    if (op !== undefined) o.opacity = op;
    return o;
  }
  if (p.type && p.type.startsWith('GRADIENT')) {
    const o = { gradient: p.type.replace('GRADIENT_', '').toLowerCase(), stops: (p.stops || []).map(s => {
      const c = colorOf(F, s.color, s.colorVar, modes);
      return `${c.color}@${r2(s.position)}` + (c.var ? `(${c.var}${c.stored ? ', hex guardado' : ''})` : '');
    }) };
    if (op !== undefined) o.opacity = op;
    return o;
  }
  if (p.type === 'IMAGE') return { image: p.imageScaleMode || 'FILL', ...(op !== undefined ? { opacity: op } : {}) };
  return { type: p.type };
}

function effect(F, e, modes) {
  if (!e || e.visible === false) return null;
  const o = { type: e.type };
  if (e.color) Object.assign(o, colorOf(F, e.color, e.colorVar, modes));
  if (e.offset) { o.x = r2(e.offset.x); o.y = r2(e.offset.y); }
  if (e.radius !== undefined) o.blur = r2(e.radius);
  if (e.spread) o.spread = r2(e.spread);
  return o;
}

function boundVars(F, n) {
  const out = {};
  for (const e of (n.variableConsumptionMap && n.variableConsumptionMap.entries) || []) {
    const a = e.variableData && e.variableData.value && e.variableData.value.alias;
    const v = a ? refNode(F, a) : null;
    if (v) out[e.variableField] = v.name;
  }
  return out;
}

function unitVal(u, fontSize) {
  if (!u) return undefined;
  if (u.units === 'PIXELS') return { px: r2(u.value) };
  if (u.units === 'PERCENT') return { pct: r2(u.value), px: fontSize ? r2(u.value * fontSize / 100) : undefined };
  if (u.units === 'RAW') return { mult: r2(u.value), px: fontSize ? r2(u.value * fontSize) : undefined };
  return { value: r2(u.value), units: u.units };
}

// Propiedades visuales de un nodo ya resuelto (props = master + overrides + derivados).
function visual(F, n, modes) {
  const o = {};
  if (n.opacity !== undefined && n.opacity < 0.999) o.opacity = r2(n.opacity);
  const fills = (n.fillPaints || []).map(p => paint(F, p, modes)).filter(Boolean);
  if (fills.length) o.fills = fills;
  const fs = refNode(F, n.styleIdForFill); if (fs) o.fillStyle = fs.name;
  const strokes = (n.strokePaints || []).map(p => paint(F, p, modes)).filter(Boolean);
  if (strokes.length) {
    o.strokes = strokes;
    if (n.borderStrokeWeightsIndependent) {
      o.strokeWeight = { t: r2(n.borderTopWeight || 0), r: r2(n.borderRightWeight || 0), b: r2(n.borderBottomWeight || 0), l: r2(n.borderLeftWeight || 0) };
    } else o.strokeWeight = r2(n.strokeWeight);
    if (n.strokeAlign) o.strokeAlign = n.strokeAlign;
    if (n.dashPattern && n.dashPattern.length) o.dash = n.dashPattern.map(r2);
    const ss = refNode(F, n.styleIdForStrokeFill); if (ss) o.strokeStyle = ss.name;
  }
  if (n.rectangleCornerRadiiIndependent) {
    const c = [n.rectangleTopLeftCornerRadius, n.rectangleTopRightCornerRadius, n.rectangleBottomRightCornerRadius, n.rectangleBottomLeftCornerRadius].map(x => r2(x || 0));
    if (c.some(x => x)) o.radius = c.every(x => x === c[0]) ? c[0] : c;
  } else if (n.cornerRadius) o.radius = r2(n.cornerRadius);
  const fx = (n.effects || []).map(e => effect(F, e, modes)).filter(Boolean);
  if (fx.length) o.effects = fx;
  const es = refNode(F, n.styleIdForEffect); if (es) o.effectStyle = es.name;
  if (n.stackMode && n.stackMode !== 'NONE') {
    const l = { dir: n.stackMode === 'HORIZONTAL' ? 'row' : n.stackMode === 'VERTICAL' ? 'column' : n.stackMode };
    l.gap = n.stackPrimaryAlignItems === 'SPACE_BETWEEN' ? 'auto' : r2(n.stackSpacing || 0);
    const pad = [n.stackVerticalPadding || 0, n.stackPaddingRight || 0, n.stackPaddingBottom || 0, n.stackHorizontalPadding || 0].map(r2);
    if (pad.some(x => x)) l.pad = pad; // t r b l
    if (n.stackPrimaryAlignItems && n.stackPrimaryAlignItems !== 'MIN') l.main = n.stackPrimaryAlignItems;
    if (n.stackCounterAlignItems && n.stackCounterAlignItems !== 'MIN') l.cross = n.stackCounterAlignItems;
    if (n.stackWrap === 'WRAP') { l.wrap = true; if (n.stackCounterSpacing) l.crossGap = r2(n.stackCounterSpacing); }
    l.sizing = `${(n.stackPrimarySizing || 'FIXED').replace('RESIZE_TO_FIT_WITH_IMPLICIT_SIZE', 'HUG').replace('RESIZE_TO_FIT', 'HUG')}/${(n.stackCounterSizing || 'FIXED').replace('RESIZE_TO_FIT_WITH_IMPLICIT_SIZE', 'HUG').replace('RESIZE_TO_FIT', 'HUG')}`;
    o.layout = l;
  }
  const child = {};
  if (n.stackPositioning === 'ABSOLUTE') child.absolute = true;
  if (n.stackChildPrimaryGrow) child.grow = r2(n.stackChildPrimaryGrow);
  if (n.stackChildAlignSelf === 'STRETCH') child.stretch = true;
  if (Object.keys(child).length) o.child = child;
  if (n.type === 'TEXT') {
    const fsz = n.fontSize;
    const t = { font: n.fontName ? `${n.fontName.family} ${n.fontName.style}` : undefined, size: r2(fsz) };
    const lh = unitVal(n.lineHeight, fsz);
    if (lh && !(lh.pct === 100 && n.lineHeight.units === 'PERCENT' && false)) t.lineHeight = lh;
    const ls = unitVal(n.letterSpacing, fsz);
    if (ls && ls.px) t.letterSpacing = ls;
    if (n.textCase && n.textCase !== 'ORIGINAL') t.case = n.textCase;
    if (n.textDecoration && n.textDecoration !== 'NONE') t.decoration = n.textDecoration;
    if (n.textAlignHorizontal && n.textAlignHorizontal !== 'LEFT') t.align = n.textAlignHorizontal;
    if (n.textAutoResize) t.resize = n.textAutoResize;
    const ts = refNode(F, n.styleIdForText); if (ts) t.style = ts.name;
    o.text = t;
  }
  const bv = boundVars(F, n);
  if (Object.keys(bv).length) o.vars = bv;
  return o;
}

function propValue(a) {
  const v = (a.varValue && a.varValue.value) || {};
  if (v.textDataValue) return { text: v.textDataValue.characters };
  if (v.boolValue !== undefined) return { bool: !!v.boolValue };
  if (v.symbolIdValue && v.symbolIdValue.guid) return { symbol: gid(v.symbolIdValue.guid) };
  const w = a.value || {};
  if (w.textValue) return { text: w.textValue.characters };
  if (w.boolValue !== undefined) return { bool: !!w.boolValue };
  if (w.guidValue) return { symbol: gid(w.guidValue) };
  return null;
}

const pkey = p => p.join('>');

// Recorre el árbol resuelto. Devuelve un nodo { id, type, name, master?, x, y, w, h, rot?, props visuales, text?, children }.
// opts: { depth, hidden, shapes }
function resolveTree(F, rootId, opts = {}) {
  indexFig(F);
  const maxDepth = opts.depth === undefined ? 99 : opts.depth;
  const root = F.nodes.get(rootId);
  if (!root) throw new Error('No existe el nodo ' + rootId);

  // scope (uno por instancia): { ov: Map(ruta → override), dv: Map(ruta → derivado), props: Map(defId → valor) }.
  // Rutas «a>b>c» con las claves de las instancias anidadas desde la instancia del ámbito.
  // modes: colección → modo activo (claro/oscuro, Android/iOS), heredado del árbol y fijado por nodos u overrides.
  function walk(nodeId, path, scope, ax, ay, depth, isRoot, modes) {
    const base = F.nodes.get(nodeId);
    if (!base || HIDDEN_TYPES.has(base.type)) return null;
    const k = path.length ? pkey(path) : null;
    const ov = (k && scope.ov.get(k)) || {};
    const dv = (k && scope.dv.get(k)) || {};
    const n = Object.assign({}, base, ov);
    for (const f of ['size', 'transform']) if (dv[f]) n[f] = dv[f];
    if (dv.derivedTextData) n.derivedTextData = dv.derivedTextData;
    modes = withModes(F, withModes(F, modes, base.variableModeBySetMap), ov.variableModeBySetMap);

    // Visibilidad: master, override y propiedad booleana.
    let visible = n.visible !== false;
    let text = null, swapTo = null;
    for (const r of base.componentPropRefs || []) {
      const pv = scope.props.get(gid(r.defID));
      if (!pv) continue;
      if (r.componentPropNodeField === 'VISIBLE' && pv.bool !== undefined) visible = pv.bool;
      if (r.componentPropNodeField === 'TEXT_DATA' && pv.text !== undefined) text = pv.text;
      if (r.componentPropNodeField === 'OVERRIDDEN_SYMBOL_ID' && pv.symbol) swapTo = pv.symbol;
    }
    if (!visible && !opts.hidden && !isRoot) return null;

    const t = n.transform || { m00: 1, m01: 0, m10: 0, m11: 1, m02: 0, m12: 0 };
    const x = isRoot ? 0 : ax + t.m02, y = isRoot ? 0 : ay + t.m12;
    const out = { id: base.id, type: base.type, name: n.name, x: r2(x), y: r2(y), w: r2(n.size && n.size.x), h: r2(n.size && n.size.y) };
    const rot = Math.atan2(t.m10, t.m00) * 180 / Math.PI;
    if (Math.abs(rot) > 0.5) out.rot = r2(rot);
    if (!visible) out.hidden = true;
    Object.assign(out, visual(F, n, modes));
    if (base.type === 'TEXT') {
      if (text === null) text = ov.textData && ov.textData.characters !== undefined ? ov.textData.characters : (base.textData && base.textData.characters) || '';
      out.chars = text;
      return out;
    }

    let childScope = scope, kids;
    if (base.type === 'INSTANCE') {
      const sd = n.symbolData || base.symbolData || {};
      let sym = swapTo || (ov.overriddenSymbolID && gid(ov.overriddenSymbolID)) || (sd.symbolID && gid(sd.symbolID));
      const master = F.nodes.get(sym);
      if (master) {
        out.master = master.name;
        const parent = F.nodes.get(F.parent.get(master.id));
        if (parent && parent.type === 'SYMBOL') out.master = master.name; // variantes: el nombre ya trae Prop=Valor
        const set = parent && (parent.isStateGroup || (parent.componentPropDefs && parent.componentPropDefs.length)) ? parent.name : null;
        if (set) out.component = set;
      } else out.master = '(componente no incluido en el fichero)';
      // Nuevo ámbito: overrides heredados (con este prefijo) mandan sobre los propios de la instancia.
      const nov = new Map(), ndv = new Map();
      for (const o of base.symbolData && base.symbolData.symbolOverrides || []) {
        const kk = pkey(o.guidPath.guids.map(gid));
        nov.set(kk, Object.assign(nov.get(kk) || {}, o));
      }
      for (const d of base.derivedSymbolData || []) ndv.set(pkey(d.guidPath.guids.map(gid)), d);
      if (k) {
        const pre = k + '>';
        for (const [kk, o] of scope.ov) if (kk.startsWith(pre)) { const s = kk.slice(pre.length); nov.set(s, Object.assign(nov.get(s) || {}, o)); }
        for (const [kk, d] of scope.dv) if (kk.startsWith(pre)) { const s = kk.slice(pre.length); ndv.set(s, Object.assign({}, ndv.get(s) || {}, d)); }
      }
      const props = new Map(scope.props);
      for (const a of [...(base.componentPropAssignments || []), ...(ov.componentPropAssignments || [])]) {
        const pv = propValue(a); if (pv) props.set(gid(a.defID), pv);
      }
      childScope = { ov: nov, dv: ndv, props };
      kids = master ? F.kids.get(master.id) || [] : [];
    } else {
      kids = F.kids.get(nodeId) || [];
    }

    if (SHAPE_TYPES.has(base.type) && !opts.shapes) return out;
    if (depth >= maxDepth) { if (kids.length) out.more = kids.length; return out; }
    const children = [];
    for (const c of kids) {
      const cn = F.nodes.get(c);
      // Dentro de una instancia, las rutas de overrides solo llevan las claves de las instancias anidadas y la del
      // nodo final (los marcos intermedios no cuentan): la clave de un nodo es su overrideKey (o su guid).
      const ck = cn.overrideKey ? gid(cn.overrideKey) : cn.id;
      const r = walk(c, [ck], childScope, x, y, depth + 1, false, modes);
      if (r) children.push(r);
    }
    if (children.length) out.children = children;
    // Iconos: instancias o grupos que solo tienen vectores se resumen en una línea.
    if (!opts.shapes && children.length && children.every(ch => SHAPE_TYPES.has(ch.type) && !ch.children)) {
      out.icon = true; delete out.children;
    }
    return out;
  }

  // Para un nodo dentro de una instancia no hay contexto: se dibuja desde él como si fuera raíz.
  // Modos que fijan los antepasados reales del nodo raíz (sección, flujo…).
  const chain = [];
  for (let p = F.parent.get(rootId); p; p = F.parent.get(p)) chain.unshift(p);
  let modes = new Map();
  for (const id of chain) modes = withModes(F, modes, F.nodes.get(id).variableModeBySetMap);
  return walk(rootId, [], { ov: new Map(), dv: new Map(), props: new Map() }, 0, 0, 0, true, modes);
}

module.exports = { resolveTree, indexFig, refNode, visual, paint, hex, r2, unitVal };
