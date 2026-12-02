// fig selftest: comprobaciones rápidas de la herramienta contra el SCOPE del 2026-12-02 y la LIBRARY del 2026-11-28
// (si cambian los .fig, puede que haya que actualizar los valores esperados).
'use strict';
const assert = require('assert');
const { loadFig } = require('./load');
const { resolveTree, indexFig } = require('./resolve');
const { dsCheck } = require('./ds-check');

function find(tree, pred) {
  if (pred(tree)) return tree;
  for (const c of tree.children || []) { const r = find(c, pred); if (r) return r; }
  return null;
}

module.exports = function selftest(files, repo) {
  const checks = [];
  const ok = (name, fn) => { try { fn(); checks.push(`OK   ${name}`); } catch (e) { checks.push(`FALLA ${name}: ${e.message}`); process.exitCode = 1; } };
  const S = indexFig(loadFig(files.scope));
  const L = indexFig(loadFig(files.lib));

  ok('SCOPE: Ver Hit (RNK-07.1) mide 390×844 con su top bar de 52', () => {
    const t = resolveTree(S, '14412:480729');
    assert.strictEqual(t.w, 390); assert.strictEqual(t.h, 844);
    const bar = find(t, n => n.name === 'Top bar');
    assert.ok(bar && bar.h === 52 && bar.y === 40, 'top bar');
    const name = find(t, n => n.name === 'Nombre' && n.type === 'TEXT');
    assert.strictEqual(name.chars, 'Marcos Vidal'); assert.strictEqual(name.text.style, 'Title/M');
  });
  ok('SCOPE: cambio de variante por override (Editar perfil sin foto → «Añadir foto»)', () => {
    const t = resolveTree(S, '14828:23727');
    const row = find(t, n => n.name === 'Foto principal');
    assert.ok(/Sin foto/.test(row.master), row.master);
    assert.ok(find(row, n => n.type === 'TEXT' && n.chars === 'Añadir foto'), 'sin «Añadir foto»');
    assert.ok(!find(row, n => n.type === 'TEXT' && n.chars === 'Eliminar foto'), 'sale «Eliminar foto»');
  });
  ok('SCOPE: color por el modo del marco (09.1 · Ranking · tap Subir Hit: Glass «Ver todos» en oscuro)', () => {
    const t = resolveTree(S, '14412:480773');
    const btn = find(t, n => n.type === 'INSTANCE' && (n.children || []).some(c => c.chars === 'Ver todos'));
    assert.ok(btn, 'sin botón «Ver todos»');
    assert.deepStrictEqual(btn.fills[0], { color: '#1C1C1C', var: 'bg/surface' });
    assert.strictEqual(btn.strokes[0].color, '#2B2B2B');
    assert.strictEqual(btn.children.find(c => c.chars === 'Ver todos').fills[0].color, '#FFFFFF');
    assert.strictEqual(t.fills[0].color, '#FFFFFF', 'el fondo de la pantalla sigue en claro');
  });
  ok('SCOPE 2026-12-02: Progreso de otro competidor (08.2) con columna Objetivo y su marca en la barra', () => {
    const t = resolveTree(S, '14393:195332');
    const card = find(t, n => n.name === 'Sentadilla' && n.type === 'FRAME' && (n.children || []).some(c => c.name === 'Valores'));
    assert.ok(card, 'sin tarjeta Sentadilla');
    const cols = card.children.find(c => c.name === 'Valores').children.map(c => c.name);
    assert.deepStrictEqual(cols, ['Col · Inicio', 'Col · Actual', 'Col · Objetivo']);
    assert.ok(find(card, n => n.name === 'Objetivo · marca' && n.w === 2 && n.h === 16), 'sin marca de objetivo');
    assert.ok(find(t, n => n.type === 'TEXT' && n.chars === 'OBJETIVO'), 'sin «OBJETIVO» en la leyenda');
  });
  ok('SCOPE 2026-12-02: Calculadora (12.4) sin etiqueta de nivel, cabecera de 16', () => {
    const t = resolveTree(S, '14410:378964');
    const m = find(t, n => n.name === 'Marcador');
    assert.strictEqual(m.h, 174);
    const head = m.children.find(c => c.name === 'Cabecera');
    assert.strictEqual(head.h, 16);
    assert.ok(!find(head, n => n.name === 'Nivel (estado)'), 'sigue la etiqueta de nivel');
  });
  ok('SCOPE 2026-12-02: componente Pantalla / Acceso (Android) con su id nuevo', () => {
    const t = resolveTree(S, '14853:73746');
    assert.strictEqual(t.type, 'SYMBOL'); assert.strictEqual(t.w, 390); assert.strictEqual(t.h, 844);
  });
  ok('LIBRARY: botón Primary L = 44 de alto, radio 12, Label/L/Bold', () => {
    const t = resolveTree(L, '3057:1091');
    assert.strictEqual(t.h, 44); assert.strictEqual(t.radius, 12);
    assert.strictEqual(t.children[0].text.style, 'Label/L/Bold');
  });
  ok('LIBRARY: ds-check lee los tokens de la app', () => {
    const md = dsCheck(L, repo);
    assert.ok(/Iguales en claro y oscuro: \d+/.test(md));
  });
  console.log(checks.join('\n'));
};
