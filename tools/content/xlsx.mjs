// Đọc file .xlsx cho script chuyển đổi nội dung: trả về [{ name, rows: [{ n, cells: [] }] }].
import { readFileSync } from 'node:fs';
import { inflateRawSync } from 'node:zlib';

export function readXlsx(path) {
  const buf = readFileSync(path);
  let end = buf.length - 22;
  while (buf.readUInt32LE(end) !== 0x06054b50) end--;
  const files = new Map();
  let p = buf.readUInt32LE(end + 16);
  for (let i = 0; i < buf.readUInt16LE(end + 10); i++) {
    const method = buf.readUInt16LE(p + 10);
    const size = buf.readUInt32LE(p + 20);
    const nameLen = buf.readUInt16LE(p + 28);
    const local = buf.readUInt32LE(p + 42);
    const name = buf.toString('utf8', p + 46, p + 46 + nameLen);
    const start = local + 30 + buf.readUInt16LE(local + 26) + buf.readUInt16LE(local + 28);
    const data = buf.subarray(start, start + size);
    files.set(name, () => (method === 8 ? inflateRawSync(data) : data).toString('utf8'));
    p += 46 + nameLen + buf.readUInt16LE(p + 30) + buf.readUInt16LE(p + 32);
  }
  const decode = (s) => s.replace(/&(#x?[0-9a-fA-F]+|\w+);/g, (m, e) => (e[0] === '#'
    ? String.fromCodePoint(e[1] === 'x' ? parseInt(e.slice(2), 16) : Number(e.slice(1)))
    : { amp: '&', lt: '<', gt: '>', quot: '"', apos: "'" }[e] ?? m)).replace(/_x000D_/g, '');
  const texts = (xml) => decode([...xml.replace(/<rPh\b[\s\S]*?<\/rPh>/g, '').matchAll(/<t(?:\s[^>]*)?>([\s\S]*?)<\/t>/g)].map((m) => m[1]).join(''));
  const shared = files.has('xl/sharedStrings.xml')
    ? [...files.get('xl/sharedStrings.xml')().matchAll(/<si>([\s\S]*?)<\/si>/g)].map((m) => texts(m[1])) : [];
  const attr = (tag, name) => tag.match(new RegExp(`\\s${name}="([^"]*)"`))?.[1];
  const rels = new Map([...files.get('xl/_rels/workbook.xml.rels')().matchAll(/<Relationship\b[^>]*>/g)]
    .map(([t]) => [attr(t, 'Id'), attr(t, 'Target').replace(/^\/?(xl\/)?/, 'xl/')]));
  return [...files.get('xl/workbook.xml')().matchAll(/<sheet\b[^>]*>/g)].map(([t]) => {
    const rows = [];
    for (const [, rowAttr, body] of files.get(rels.get(attr(t, 'r:id')))().matchAll(/<row\b([^>]*?)(?<!\/)>([\s\S]*?)<\/row>/g)) {
      const cells = [];
      for (const [, a, inner = ''] of body.matchAll(/<c\b([^>]*?)(?:\/>|>([\s\S]*?)<\/c>)/g)) {
        const col = [...attr(a, 'r').match(/^[A-Z]+/)[0]].reduce((n, c) => n * 26 + c.charCodeAt(0) - 64, 0) - 1;
        const type = attr(a, 't');
        const v = inner.match(/<v>([\s\S]*?)<\/v>/)?.[1];
        const text = type === 's' ? shared[Number(v)] : type === 'inlineStr' ? texts(inner) : decode(v ?? '');
        cells[col] = (text ?? '').normalize('NFC').trim();
      }
      if (cells.some(Boolean)) rows.push({ n: Number(attr(rowAttr, 'r')), cells: Array.from(cells, (c) => c ?? '') });
    }
    return { name: decode(attr(t, 'name')), rows };
  });
}
