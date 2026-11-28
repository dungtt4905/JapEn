// Gộp TSL 1.2 và BSL 1.2 (Browne & Culligan, CC BY-SA 4.0) rồi bỏ nhóm từ cơ bản:
// mọi từ thuộc 3 nghìn họ từ phổ biến nhất của BNC/COCA.
// Dùng: node tools/content/prepare-toeic.mjs <bnc_coca_25k.csv>
// (từ https://github.com/antdurrant/word.lists, data-raw/list_bnc_coca/)
import { createHash } from 'node:crypto';
import { readFileSync, writeFileSync } from 'node:fs';

const bncPath = process.argv[2];
if (!bncPath) throw new Error('Thiếu đường dẫn bnc_coca_25k.csv');
const read = (path) => readFileSync(path, 'utf8').replace(/^\uFEFF/, '');
const bands = new Map(read(bncPath).split(/\r?\n/).slice(1)
  .map((l) => l.split(',')).map(([word, band]) => [word?.toLowerCase(), Number(band)]));
const list = (file) => read(`content-src/sources/${file}`).split(/[\r\n]+/).slice(1)
  .map((l) => l.split(',')[0].trim().toLowerCase()).filter((w) => /^[a-z][a-z'-]*$/.test(w));

const all = [...new Set([...list('TSL_12_stats.csv'), ...list('BSL_120_stats.csv')])];
const order = (word) => createHash('sha1').update(word).digest('hex');
const candidates = all.filter((w) => !(bands.get(w) <= 3))
  .sort((a, b) => order(a).localeCompare(order(b)))
  .map((word) => ({ word, band: bands.get(word) ?? null }));
writeFileSync('content-src/en/candidates.json', `[\n${candidates.map((c) => JSON.stringify(c)).join(',\n')}\n]\n`);
console.log(`Gộp: ${all.length} · bỏ nhóm cơ bản: ${all.length - candidates.length} · ứng viên: ${candidates.length}`);
