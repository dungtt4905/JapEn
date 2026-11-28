// Tiến độ soạn dữ liệu và các mục cần soạn tiếp. Dùng để dừng rồi chạy tiếp được.
// Dùng: node tools/content/next.mjs            -> tiến độ
//       node tools/content/next.mjs ja 100     -> 100 từ N2 tiếp theo theo thứ tự học
//       node tools/content/next.mjs en 100     -> 100 từ TOEIC tiếp theo
import { readdirSync, readFileSync } from 'node:fs';
import { buildPattern, parseEnLine, parseJaLine, parseToeicText } from './rules.mjs';

const read = (path) => readFileSync(path, 'utf8').replace(/^﻿/, '');
const files = (dir, pattern) => readdirSync(dir).filter((f) => pattern.test(f)).sort().map((f) => `${dir}/${f}`);
const lines = (dir) => files(dir, /^words-\d+\.txt$/)
  .flatMap((f) => read(f).split(/\r?\n/)).filter((l) => l.trim() && !l.startsWith('#'));
const grammar = (dir) => files(dir, /^grammar-\d+\.(json|txt)$/)
  .flatMap((f) => (f.endsWith('.json') ? JSON.parse(read(f)) : parseToeicText(read(f))));
const skipped = (path) => new Set(read(path).split(/\r?\n/)
  .filter((l) => l.trim() && !l.startsWith('#')).map((l) => l.split('|')[0]));

const ja = new Set(lines('content-src/ja').map((l) => parseJaLine(l).id));
const en = new Set(lines('content-src/en').map((l) => parseEnLine(l).word));
const jaCandidates = JSON.parse(read('content-src/ja/candidates.json'));
const enCandidates = JSON.parse(read('content-src/en/candidates.json'));
const jaSkipped = skipped('content-src/ja/skipped.txt');
const enSkipped = skipped('content-src/en/skipped.txt');
const jaTodo = jaCandidates.filter((c) => !ja.has(c.id) && !jaSkipped.has(c.id));
const enTodo = enCandidates.filter((c) => !en.has(c.word) && !enSkipped.has(c.word));

const [area, count = '100'] = process.argv.slice(2);
if (area === 'ja') {
  for (const c of jaTodo.slice(0, Number(count))) {
    console.log(`${c.word}|${c.kana} [${c.pos.join(',')}] ${c.en.slice(0, 2).join(' / ').slice(0, 60)}`);
  }
} else if (area === 'en') {
  console.log(enTodo.slice(0, Number(count)).map((c) => c.word).join(' '));
} else {
  const n2 = grammar('content-src/ja').map(buildPattern).length;
  const topics = grammar('content-src/en');
  const questions = topics.reduce((n, t) => n + t.questions.length, 0);
  console.log(`Từ N2: ${ja.size} / 1700–1800 (còn ${jaTodo.length} ứng viên, đã bỏ ${jaSkipped.size})`);
  console.log(`Từ TOEIC: ${en.size} / khoảng 1500 (còn ${enTodo.length} ứng viên, đã bỏ ${enSkipped.size})`);
  console.log(`Mẫu ngữ pháp N2: ${n2} / 180–200`);
  console.log(`Chủ điểm TOEIC: ${new Set(topics.map((t) => t.key)).size} / khoảng 40`);
  console.log(`Câu ngữ pháp TOEIC: ${questions} / khoảng 1000`);
}
