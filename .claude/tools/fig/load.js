// Descodifica un .fig (zip con canvas.fig: "fig-kiwi" + versión + trozos [esquema kiwi, mensaje], deflate-raw o zstd).
'use strict';
const fs = require('fs');
const zlib = require('zlib');
const kiwi = require('kiwi-schema');
const pako = require('pako');
const fzstd = require('fzstd');

// Lee un fichero del zip sin dependencias (el .fig de SCOPE pesa 128 MB: se busca por el directorio central).
function readZipEntry(file, name) {
  const fd = fs.openSync(file, 'r');
  try {
    const size = fs.fstatSync(fd).size;
    const tailLen = Math.min(size, 65557);
    const tail = Buffer.alloc(tailLen);
    fs.readSync(fd, tail, 0, tailLen, size - tailLen);
    let eocd = -1;
    for (let i = tailLen - 22; i >= 0; i--) if (tail.readUInt32LE(i) === 0x06054b50) { eocd = i; break; }
    if (eocd < 0) throw new Error('No es un zip: ' + file);
    let cdSize = tail.readUInt32LE(eocd + 12), cdOff = tail.readUInt32LE(eocd + 16), count = tail.readUInt16LE(eocd + 10);
    if (cdOff === 0xffffffff || count === 0xffff) { // zip64
      const loc = tail.readUInt32LE(eocd - 20) === 0x07064b50 ? Number(tail.readBigUInt64LE(eocd - 20 + 8)) : -1;
      const z = Buffer.alloc(56); fs.readSync(fd, z, 0, 56, loc);
      count = Number(z.readBigUInt64LE(32)); cdSize = Number(z.readBigUInt64LE(40)); cdOff = Number(z.readBigUInt64LE(48));
    }
    const cd = Buffer.alloc(cdSize); fs.readSync(fd, cd, 0, cdSize, cdOff);
    let p = 0;
    for (let k = 0; k < count; k++) {
      const method = cd.readUInt16LE(p + 10);
      let csize = cd.readUInt32LE(p + 20);
      const nlen = cd.readUInt16LE(p + 28), xlen = cd.readUInt16LE(p + 30), clen = cd.readUInt16LE(p + 32);
      let lho = cd.readUInt32LE(p + 42);
      const fname = cd.toString('utf8', p + 46, p + 46 + nlen);
      if (csize === 0xffffffff || lho === 0xffffffff) { // extra zip64
        let q = p + 46 + nlen; const end = q + xlen;
        while (q < end) {
          const id = cd.readUInt16LE(q), len = cd.readUInt16LE(q + 2); let r = q + 4;
          if (id === 1) {
            if (cd.readUInt32LE(p + 24) === 0xffffffff) r += 8;
            if (csize === 0xffffffff) { csize = Number(cd.readBigUInt64LE(r)); r += 8; }
            if (lho === 0xffffffff) { lho = Number(cd.readBigUInt64LE(r)); }
          }
          q += 4 + len;
        }
      }
      if (fname === name) {
        const lh = Buffer.alloc(30); fs.readSync(fd, lh, 0, 30, lho);
        const start = lho + 30 + lh.readUInt16LE(26) + lh.readUInt16LE(28);
        const data = Buffer.alloc(csize); fs.readSync(fd, data, 0, csize, start);
        return method === 0 ? data : zlib.inflateRawSync(data);
      }
      p += 46 + nlen + xlen + clen;
    }
    throw new Error(`${name} no está en ${file}`);
  } finally { fs.closeSync(fd); }
}

function inflate(c) {
  if (c[0] === 0x28 && c[1] === 0xb5 && c[2] === 0x2f && c[3] === 0xfd) return fzstd.decompress(c);
  return pako.inflateRaw(c);
}

function decodeCanvas(buf) {
  if (buf.toString('latin1', 0, 8) !== 'fig-kiwi') throw new Error('canvas.fig sin cabecera fig-kiwi');
  let off = 12;
  const chunks = [];
  while (off < buf.length) { const n = buf.readUInt32LE(off); off += 4; chunks.push(buf.subarray(off, off + n)); off += n; }
  const schema = kiwi.compileSchema(kiwi.decodeBinarySchema(inflate(chunks[0])));
  return schema.decodeMessage(inflate(chunks[1]));
}

const gid = g => g ? `${g.sessionID}:${g.localID}` : null;

// Devuelve { file, nodes: Map id→node, kids: Map id→[ids ordenados], parent: Map id→id, root }.
function loadFig(file) {
  const msg = decodeCanvas(readZipEntry(file, 'canvas.fig'));
  const nodes = new Map(), kids = new Map(), parent = new Map();
  for (const n of msg.nodeChanges || []) {
    const id = gid(n.guid); n.id = id; nodes.set(id, n);
  }
  const tmp = new Map();
  for (const n of nodes.values()) {
    const p = n.parentIndex; if (!p) continue;
    const pid = gid(p.guid); parent.set(n.id, pid);
    if (!tmp.has(pid)) tmp.set(pid, []);
    tmp.get(pid).push([p.position || '', n.id]);
  }
  for (const [k, arr] of tmp) { arr.sort((a, b) => (a[0] < b[0] ? -1 : a[0] > b[0] ? 1 : 0)); kids.set(k, arr.map(x => x[1])); }
  let root = null;
  for (const n of nodes.values()) if (n.type === 'DOCUMENT') { root = n.id; break; }
  return { file, nodes, kids, parent, root, blobs: msg.blobs || [] };
}

module.exports = { loadFig, gid };
