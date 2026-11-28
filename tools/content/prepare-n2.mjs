// Làm sạch danh sách N2 (tanos.co.uk, Jonathan Waller, CC BY) và đối chiếu JMdict (EDRDG, CC BY-SA).
// Dùng: node tools/content/prepare-n2.mjs <JMdict_e>
// Ghi: content-src/ja/candidates.json (theo thứ tự học cố định) và content-src/ja/cleaning-report.txt
import { createHash } from 'node:crypto';
import { createReadStream, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { createInterface } from 'node:readline';

const jmdictPath = process.argv[2];
if (!jmdictPath) throw new Error('Thiếu đường dẫn JMdict_e');

const KANJI = /[㐀-鿿々]/;
const KANA_ONLY = /^[ぁ-ヿー]+$/;

const report = [];
const rows = readFileSync('content-src/sources/n2_vocab.csv', 'utf8')
  .replace(/^﻿/, '').split(/\r?\n/).slice(1).filter((l) => l.trim());

// Sửa tay các dòng nguồn bị cụt chữ hoặc không phải từ.
const fixes = new Map(readFileSync('content-src/sources/n2_fixes.csv', 'utf8').split(/\r?\n/)
  .filter((l) => l.trim() && !l.startsWith('#'))
  .map((l) => l.split('|')).map(([from, to, why]) => [from, { to, why }]));

const seen = new Set();
const pending = [];
for (const source of rows) {
  const fix = fixes.get(source.trim());
  if (fix && !fix.to) { report.push(`BỎ (${fix.why}): ${source}`); continue; }
  if (fix) report.push(`SỬA (${fix.why}): ${source} -> ${fix.to}`);
  const line = fix ? fix.to : source;
  const parts = line.split(',').map((s) => s.trim());
  const [word, reading] = parts;
  if (parts.length !== 2 || !word || !reading) { report.push(`BỎ (sai cột): ${line}`); continue; }
  if (!KANJI.test(word) && word !== reading) { report.push(`BỎ (cặp kana lệch): ${line}`); continue; }
  const key = `${word}|${reading}`;
  if (seen.has(key)) { report.push(`BỎ (trùng): ${line}`); continue; }
  seen.add(key);
  pending.push({ word, reading });
}

// Đọc JMdict từng mục.
const wanted = new Set(pending.map((p) => p.word.replace(/^[～~]|[～~]$/g, '')));
const index = new Map();
const all = (block, tag) => [...block.matchAll(new RegExp(`<${tag}>([\\s\\S]*?)</${tag}>`, 'g'))].map((m) => m[1]);
const decode = (s) => s.replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&quot;/g, '"')
  .replace(/&apos;/g, "'").replace(/&amp;/g, '&');

let block = null;
for await (const line of createInterface({ input: createReadStream(jmdictPath, 'utf8'), crlfDelay: Infinity })) {
  if (line === '<entry>') block = [];
  else if (line === '</entry>') {
    const text = block.join('\n');
    block = null;
    const kebs = all(text, 'keb');
    const rebs = all(text, 'r_ele').map((r) => ({ reb: all(r, 'reb')[0], restr: all(r, 're_restr') }));
    const keys = [...kebs, ...rebs.map((r) => r.reb)].filter((k) => wanted.has(k));
    if (!keys.length) continue;
    let lastPos = [];
    const senses = all(text, 'sense').map((s) => {
      const pos = all(s, 'pos').map((p) => p.replace(/[&;]/g, ''));
      if (pos.length) lastPos = pos;
      return { pos: lastPos, gloss: all(s, 'gloss').map(decode), misc: all(s, 'misc').map((m) => m.replace(/[&;]/g, '')) };
    });
    const entry = { kebs, rebs, senses, common: /<(ke|re)_pri>(news1|ichi1|spec1|gai1)</.test(text) };
    for (const k of new Set(keys)) (index.get(k) ?? index.set(k, []).get(k)).push(entry);
  } else block?.push(line);
}

const categories = (pos) => {
  const out = [];
  const add = (c) => out.includes(c) || out.push(c);
  for (const p of pos) {
    if (/^v[1245]|^vk$|^vz$|^vs-[is]$/.test(p)) add('verb');
    else if (p === 'vs') add('suru_noun');
    else if (/^adj-i/.test(p)) add('adj_i');
    else if (p === 'adj-na') add('adj_na');
    else if (/^adv/.test(p)) add('adverb');
    else if (/^n($|-)|^pn$/.test(p)) add('noun');
    else if (p === 'conj') add('conjunction');
    else if (p === 'exp' || p === 'int') add('expression');
    else if (/^(adj-pn|adj-f|pref|suf|ctr|prt|n-suf|n-pref)$/.test(p)) add('other');
  }
  return out;
};

const candidates = [];
for (const { word, reading } of pending) {
  const bare = word.replace(/^[～~]|[～~]$/g, '');
  const kana = reading.replace(/^[～~]|[～~]$/g, '');
  const matches = (index.get(bare) ?? []).filter((e) =>
    KANJI.test(bare)
      ? e.kebs.includes(bare) && e.rebs.some((r) => r.reb === kana && (!r.restr.length || r.restr.includes(bare)))
      : e.rebs.some((r) => r.reb === bare));
  if (!matches.length || !KANA_ONLY.test(kana)) {
    report.push(`CẦN XEM (không khớp JMdict): ${word},${reading}`);
    continue;
  }
  // Từ viết kana: ưu tiên mục thường viết bằng kana hoặc không có kanji, rồi mục phổ biến.
  const score = (e) => (e.common ? 2 : 0) +
    (!KANJI.test(bare) && (!e.kebs.length || e.senses[0].misc.includes('uk')) ? 3 : 0);
  const entry = matches.sort((a, b) => score(b) - score(a))[0];
  const senses = entry.senses.slice(0, 3);
  candidates.push({
    id: `j:${bare}:${kana}`,
    word: bare,
    kana,
    affix: bare !== word,
    pos: categories(senses[0].pos),
    en: senses.map((s) => s.gloss.slice(0, 3).join(', ')),
    ambiguous: matches.length > 1,
  });
}

const unique = [...new Map(candidates.map((c) => [c.id, c])).values()];
const order = (c) => createHash('sha1').update(c.id).digest('hex');
unique.sort((a, b) => order(a).localeCompare(order(b)));

mkdirSync('content-src/ja', { recursive: true });
writeFileSync('content-src/ja/candidates.json', `[\n${unique.map((c) => JSON.stringify(c)).join(',\n')}\n]\n`);
const summary = `Dòng nguồn: ${rows.length}\nSau làm sạch: ${pending.length}\nKhớp JMdict: ${unique.length}\n`;
writeFileSync('content-src/ja/cleaning-report.txt', `${summary}\n${report.join('\n')}\n`);
console.log(summary);
console.log(report.join('\n'));
