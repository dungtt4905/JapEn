// Ghi phiên âm IPA (giọng Mỹ) cho từ TOEIC vào content-src/en/ipa.tsv.
// Nguồn: ipa-dict en_US (https://github.com/open-dict-data/ipa-dict, data/en_US.txt), giấy phép MIT.
// Dùng: node tools/content/prepare-ipa.mjs <en_US.txt>
// File nguồn ghi âm hẹp (ɫ, ɹ) và không phân biệt trọng âm của ɝ/ə; script đổi sang ký hiệu từ điển quen thuộc.
import { readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { parseEnLine } from './rules.mjs';

const dictPath = process.argv[2];
if (!dictPath) throw new Error('Thiếu đường dẫn en_US.txt');
const read = (path) => readFileSync(path, 'utf8').replace(/^﻿/, '');

const dict = new Map();
for (const line of read(dictPath).split(/\r?\n/)) {
  const [word, ipa] = line.split('\t');
  if (ipa) dict.set(word.toLowerCase(), ipa.split(',').map((s) => s.trim().replace(/^\/|\/$/g, '')));
}

// Số thứ tự cách đọc cần lấy khi cách đầu tiên sai với từ loại hoặc hiếm gặp.
const PICK = {
  politically: 1, emergence: 1, erode: 1, devise: 1, detach: 1, effectiveness: 1, inequality: 1,
  genuinely: 1, electronically: 1, governmental: 1, upgrade: 1, intrigue: 1, incline: 1,
  escort: 1, duplicate: 1, syndicate: 1, affiliate: 1, subordinate: 1, aggregate: 1, inadequate: 1,
  presenter: 1, buffet: 1, adverse: 1, premier: 1, composite: 1, sophisticate: 1, aisle: 1,
};
// Cách đọc viết tay: từ không có trong nguồn hoặc nguồn chỉ có cách đọc của từ loại khác.
const MANUAL = {
  repairperson: 'rɪˈpɛrˌpɝsən',
  externality: 'ˌɛkstɚˈnæləti',
  vend: 'vɛnd',
  'by-law': 'ˈbaɪˌlɑ',
  unsecured: 'ˌʌnsɪˈkjʊrd',
  overlap: 'ˌoʊvɚˈlæp',
  complement: 'ˈkɑmpləˌmɛnt',
  refinance: 'ˌriˈfaɪnæns',
};

const VOWEL = /[aeiouæɑɒɔɛɪʊəɝɚʌ]/;

/** Đổi âm hẹp sang ký hiệu từ điển; ɝ/ə không nhấn thành ɚ/ə, ə có nhấn thành ʌ. */
function normalize(ipa) {
  const s = [...ipa.replace(/ɫ/g, 'l').replace(/ɹ/g, 'r')];
  let stressed = false; // đang ở âm tiết có dấu nhấn, chưa gặp nguyên âm nào
  for (let i = 0; i < s.length; i++) {
    const c = s[i];
    if (c === 'ˈ' || c === 'ˌ') { stressed = true; continue; }
    if (!VOWEL.test(c)) continue;
    if (c === 'ɝ' && !stressed) s[i] = 'ɚ';
    if (c === 'ə' && stressed) s[i] = 'ʌ';
    stressed = false;
  }
  const out = s.join('');
  // Từ một âm tiết không cần dấu nhấn (như từ điển Cambridge, Oxford).
  const syllables = out.split(/[^aeiouæɑɒɔɛɪʊəɝɚʌ]+/).filter(Boolean).length;
  return syllables === 1 ? out.replace(/^ˈ/, '') : out;
}

function lookup(word) {
  const key = word.toLowerCase();
  if (MANUAL[key]) return MANUAL[key];
  const found = dict.get(key);
  if (found) return normalize(found[PICK[key] ?? 0]);
  // Từ ghép viết cách hoặc gạch nối: ghép cách đọc từng phần.
  const parts = key.split(/[\s-]+/);
  if (parts.length > 1 && parts.every((p) => dict.has(p))) return parts.map((p) => normalize(dict.get(p)[0])).join(' ');
  return null;
}

const dir = 'content-src/en';
const words = readdirSync(dir).filter((f) => /^words-\d+\.txt$/.test(f)).sort().flatMap((file) =>
  read(`${dir}/${file}`).split(/\r?\n/).filter((l) => l.trim() && !l.startsWith('#')).map((l) => parseEnLine(l).word));

const rows = [];
const missing = [];
for (const word of [...new Set(words)].sort()) {
  const ipa = lookup(word);
  if (ipa) rows.push(`${word}\t/${ipa}/`);
  else missing.push(word);
}
writeFileSync(`${dir}/ipa.tsv`, `# từ\tphiên âm IPA (giọng Mỹ) — tạo bằng tools/content/prepare-ipa.mjs\n${rows.join('\n')}\n`);
console.log(`Có phiên âm: ${rows.length} · thiếu: ${missing.length}${missing.length ? ` (${missing.join(', ')})` : ''}`);
