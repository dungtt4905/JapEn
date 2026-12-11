// Kiểm tra nội dung trong content-src/ rồi đóng gói vào app/src/main/assets/content/.
// Dùng: node tools/content/build.mjs [--jmdict <JMdict_e>]
// Có lỗi thì không ghi gì và thoát với mã 1. Tăng content-src/version.txt mỗi khi đổi nội dung.
import { createHash } from 'node:crypto';
import { createReadStream, mkdirSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { createInterface } from 'node:readline';
import { pathToFileURL } from 'node:url';
import { checkN1Pattern, checkN1Word } from './n1-check.mjs';
import { buildZh } from './zh-build.mjs';
import { buildKanji } from './kanji.mjs';
import {
  buildPattern, checkBjtQuestion, checkEnWord, checkJaWord, checkLogiQuestion, checkLogiWord, checkPattern,
  checkToeicQuestion, furiganaPairs, parseBjtText, parseEnLine, parseJaLine, parseLogiLine, parseToeicText, validId,
} from './rules.mjs';

const errors = [];
const warnings = [];
const read = (path) => readFileSync(path, 'utf8').replace(/^﻿/, '');

function lines(dir) {
  return readdirSync(dir).filter((f) => /^words-\d+\.txt$/.test(f)).sort().flatMap((file) =>
    read(`${dir}/${file}`).split(/\r?\n/)
      .map((text, i) => ({ text, where: `${file}:${i + 1}` }))
      .filter((l) => l.text.trim() && !l.text.startsWith('#')));
}

function load(dir, parse, check) {
  const items = [];
  for (const { text, where } of lines(dir)) {
    try {
      const item = parse(text);
      check(item).forEach((e) => errors.push(`${where} ${item.word}: ${e}`));
      items.push(item);
    } catch (e) {
      errors.push(`${where}: ${e.message}`);
    }
  }
  return items;
}

const candidates = JSON.parse(read('content-src/ja/candidates.json'));
const candidateIds = new Map(candidates.map((c, i) => [c.id, i]));
const englishList = new Set(['TSL_12_stats.csv', 'BSL_120_stats.csv'].flatMap((f) =>
  read(`content-src/sources/${f}`).split(/[\r\n]+/).slice(1).map((l) => l.split(',')[0].trim().toLowerCase())));

const ja = load('content-src/ja', parseJaLine, checkJaWord);
const en = load('content-src/en', parseEnLine, checkEnWord);

for (const w of ja) if (!candidateIds.has(w.id)) errors.push(`${w.id}: không có trong danh sách N2 đã đối chiếu JMdict`);
for (const w of en) if (!englishList.has(w.word)) errors.push(`${w.id}: không có trong TSL 1.2 hoặc BSL 1.2`);

// Phiên âm do prepare-ipa.mjs tạo; thêm từ mới thì chạy lại script đó.
const ipa = new Map(read('content-src/en/ipa.tsv').split(/\r?\n/)
  .filter((l) => l && !l.startsWith('#')).map((l) => l.split('\t')));
en.forEach((w, i) => {
  if (!ipa.has(w.word)) errors.push(`${w.id}: chưa có phiên âm trong content-src/en/ipa.tsv`);
  const { id, word, pos, ...rest } = w;
  en[i] = { id, word, ipa: ipa.get(w.word), pos, ...rest };
});

for (const [name, items] of [['Nhật', ja], ['Anh', en]]) {
  const ids = new Set();
  const meanings = new Map();
  const examples = new Set();
  const posCount = new Map();
  for (const w of items) {
    if (ids.has(w.id)) errors.push(`${w.id}: trùng ID`);
    ids.add(w.id);
    const meaning = w.meaningVi.toLowerCase();
    if (meanings.has(meaning)) warnings.push(`${w.id}: nghĩa Việt trùng hệt ${meanings.get(meaning)}`);
    meanings.set(meaning, w.id);
    for (const e of w.examples) {
      if (examples.has(e.text)) errors.push(`${w.id}: trùng câu ví dụ`);
      examples.add(e.text);
    }
    posCount.set(w.pos, (posCount.get(w.pos) ?? 0) + 1);
  }
  // Trắc nghiệm cần ít nhất 3 đáp án nhiễu cùng từ loại.
  for (const [pos, n] of posCount) if (n < 4) errors.push(`Khu ${name}: từ loại ${pos} chỉ có ${n} từ (cần từ 4)`);
}

const grammarSources = (dir) => readdirSync(dir).filter((f) => /^grammar-\d+\.(json|txt)$/.test(f)).sort()
  .flatMap((f) => {
    try {
      const text = read(`${dir}/${f}`);
      return f.endsWith('.json') ? JSON.parse(text) : parseToeicText(text);
    } catch (e) {
      errors.push(`${f}: ${e.message}`);
      return [];
    }
  });
const patterns = [];
const topics = [];
const toeic = [];
const grammarIds = new Set();
const unique = (id) => {
  if (!validId(id)) errors.push(`ID không hợp lệ: ${id}`);
  if (grammarIds.has(id)) errors.push(`${id}: trùng ID`);
  grammarIds.add(id);
};
for (const source of grammarSources('content-src/ja')) {
  try {
    const p = buildPattern(source);
    unique(p.id);
    checkPattern(p).forEach((e) => errors.push(`${p.id}: ${e}`));
    patterns.push(p);
  } catch (e) {
    errors.push(`n:${source.key}: ${e.message}`);
  }
}
const toeicPrompts = new Set();
for (const topic of grammarSources('content-src/en')) {
  const id = `g:topic:${topic.key}`;
  // File sau có thể bổ sung câu cho chủ điểm đã khai báo, chỉ cần ghi lại key.
  if (!topics.some((t) => t.id === id)) {
    unique(id);
    if (!topic.name || !topic.structure) errors.push(`${id}: thiếu tên hoặc cấu trúc`);
    topics.push({ id, name: topic.name, structure: topic.structure });
  }
  for (const { key, ...rest } of topic.questions) {
    const q = { id: `g:${key}`, topicId: id, ...rest, answerIndex: 0 };
    unique(q.id);
    checkToeicQuestion(q).forEach((e) => errors.push(e));
    const text = `${q.context ?? ''}|${q.prompt}`.toLowerCase();
    if (toeicPrompts.has(text)) errors.push(`${q.id}: trùng câu hỏi`);
    toeicPrompts.add(text);
    toeic.push(q);
  }
}

// N1: chuyển từ file Excel bằng prepare-n1.mjs; có lỗi nội dung thì sửa ở file nguồn rồi chạy lại.
const n1Items = (path) => JSON.parse(read(path)).items;
const n1Words = n1Items('content-src/ja/n1-words.json').map(({ row, ...w }) => ({ ...w, level: 'N1' }));
const n1Patterns = n1Items('content-src/ja/n1-grammar.json').map((p) => ({ ...p, level: 'N1' }));
const n2WordIds = new Set(ja.map((w) => w.id));
for (const w of n1Words) {
  if (n2WordIds.has(w.id)) errors.push(`${w.id}: trùng ID`);
  n2WordIds.add(w.id);
  checkN1Word(w).forEach((e) => errors.push(`${w.id}: ${e}`));
}
const n1Pos = new Map();
for (const w of n1Words) n1Pos.set(w.pos, (n1Pos.get(w.pos) ?? 0) + 1);
for (const [pos, n] of n1Pos) if (n < 4) errors.push(`N1: từ loại ${pos} chỉ có ${n} từ (cần từ 4)`);
for (const p of n1Patterns) {
  unique(p.id);
  p.questions.forEach((q) => unique(q.id));
  checkN1Pattern(p).forEach((e) => errors.push(`${p.id}: ${e}`));
}

// Khu BJT: từ thương mại (bỏ từ đã có ở N2) và câu luyện theo chủ điểm.
const bjtWords = [];
const bjtIds = new Set();
const bjtExamples = new Set();
const n2Words = new Set(ja.map((w) => w.id));
for (const w of load("content-src/bjt", parseJaLine, checkJaWord)) {
  if (n2Words.has(w.id)) {
    warnings.push(`BJT ${w.word}: đã có trong từ N2, bỏ qua`);
    continue;
  }
  const id = `b:${w.word}:${w.kana}`;
  if (bjtIds.has(id)) errors.push(`${id}: trùng ID`);
  bjtIds.add(id);
  for (const e of w.examples) {
    if (bjtExamples.has(e.text)) errors.push(`${id}: trùng câu ví dụ`);
    bjtExamples.add(e.text);
  }
  bjtWords.push({ ...w, id });
}
const bjtPos = new Map();
for (const w of bjtWords) bjtPos.set(w.pos, (bjtPos.get(w.pos) ?? 0) + 1);
for (const [pos, n] of bjtPos) if (n < 4) errors.push(`BJT: từ loại ${pos} chỉ có ${n} từ (cần từ 4)`);

const bjtTopics = [];
const bjtQuestions = [];
const bjtPrompts = new Set();
const bjtFiles = readdirSync("content-src/bjt").filter((f) => /^questions-\d+\.txt$/.test(f)).sort();
for (const file of bjtFiles) {
  let parsed = [];
  try {
    parsed = parseBjtText(read(`content-src/bjt/${file}`));
  } catch (e) {
    errors.push(`${file}: ${e.message}`);
  }
  for (const topic of parsed) {
    const id = `bt:topic:${topic.key}`;
    if (!bjtTopics.some((t) => t.id === id)) {
      if (!topic.name || !topic.structure) errors.push(`${id}: thiếu tên hoặc ghi nhớ`);
      bjtTopics.push({ id, name: topic.name, structure: topic.structure });
    }
    for (const { key, ...rest } of topic.questions) {
      const q = { id: `bq:${key}`, topicId: id, ...rest, answerIndex: 0 };
      if (!/^bq:[a-z0-9-]+$/.test(q.id)) errors.push(`ID không hợp lệ: ${q.id}`);
      if (bjtQuestions.some((o) => o.id === q.id)) errors.push(`${q.id}: trùng ID`);
      checkBjtQuestion(q).forEach((e) => errors.push(e));
      const text = `${q.context ?? ""}|${q.prompt}|${q.options[0]}`;
      if (bjtPrompts.has(text)) errors.push(`${q.id}: trùng câu hỏi`);
      bjtPrompts.add(text);
      bjtQuestions.push(q);
    }
  }
}

// Sổ tay kính ngữ: kiểm tra chủ điểm, mã bài và furigana, rồi gắn câu luyện, quiz cuối bài và từ vựng vào bài.
let bjtGuide = "";
try {
  const guide = JSON.parse(read("content-src/bjt/guide.json"));
  const lessons = new Map(guide.lessons.map((l) => [l.id, l]));
  if (lessons.size !== guide.lessons.length) errors.push("Sổ tay BJT: trùng mã bài");
  for (const g of guide.groups) {
    if (!bjtTopics.some((t) => t.id === g.topicId)) errors.push(`Sổ tay BJT: không có chủ điểm ${g.topicId}`);
    for (const id of g.lessons) if (!lessons.has(id)) errors.push(`Sổ tay BJT: không có bài ${id}`);
  }
  for (const l of guide.lessons) {
    const texts = JSON.stringify(l).match(/"(?:[^"\\]|\\.)*"/g) ?? [];
    for (const t of texts) if (/[{}]/.test(t.replace(/([㐀-鿿々]+)\{([^{}]*)\}/g, " "))) errors.push(`Sổ tay BJT ${l.id}: dấu { } sai cú pháp: ${t}`);
  }

  // Câu luyện chỉ mở khi đã đọc bài: chủ điểm một bài thì tự gắn, nhiều bài thì ghi trong mục "questions".
  guide.questions ??= {};
  for (const [q, lesson] of Object.entries(guide.questions)) {
    if (!bjtQuestions.some((x) => x.id === q)) errors.push(`Sổ tay BJT: không có câu ${q}`);
    if (!lessons.has(lesson)) errors.push(`Sổ tay BJT: không có bài ${lesson}`);
  }
  for (const q of bjtQuestions) {
    const group = guide.groups.find((g) => g.topicId === q.topicId);
    if (!guide.questions[q.id] && group?.lessons.length === 1) guide.questions[q.id] = group.lessons[0];
    if (!guide.questions[q.id]) errors.push(`${q.id}: chưa gắn với bài nào trong sổ tay`);
  }

  // Quiz cuối bài: content-src/bjt/review-NNN.txt.
  const quizzed = new Set();
  for (const file of readdirSync("content-src/bjt").filter((f) => /^review-\d+\.txt$/.test(f)).sort()) {
    let parsed = [];
    try {
      parsed = parseBjtText(read(`content-src/bjt/${file}`));
    } catch (e) {
      errors.push(`bjt/${file}: ${e.message}`);
    }
    for (const part of parsed) {
      const lesson = lessons.get(part.key);
      if (!lesson) {
        errors.push(`bjt/${file}: không có bài ${part.key}`);
        continue;
      }
      if (quizzed.has(lesson.id)) errors.push(`bjt/${file}: bài ${lesson.id} có hai phần quiz`);
      quizzed.add(lesson.id);
      if (part.questions.length < 2) errors.push(`${lesson.id}: quiz cần ít nhất 2 câu`);
      for (const { key, ...rest } of part.questions) {
        const q = { id: `bb:${key.replace(/^bjt-/, "")}`, topicId: lesson.topicId, ...rest, answerIndex: 0 };
        if (!/^bb:[a-z0-9-]+$/.test(q.id)) errors.push(`ID không hợp lệ: ${q.id}`);
        if (bjtQuestions.some((o) => o.id === q.id)) errors.push(`${q.id}: trùng ID`);
        checkBjtQuestion(q).forEach((e) => errors.push(e));
        const text = `${q.context ?? ""}|${q.prompt}|${q.options[0]}`;
        if (bjtPrompts.has(text)) errors.push(`${q.id}: trùng câu hỏi`);
        bjtPrompts.add(text);
        bjtQuestions.push(q);
        guide.questions[q.id] = lesson.id;
      }
    }
  }
  for (const l of guide.lessons) if (!quizzed.has(l.id)) warnings.push(`Sổ tay BJT: bài ${l.id} chưa có quiz`);

  // Từ vựng của bài (flashcard đi theo bài đã đọc): mỗi dòng "mã bài|từ từ từ", mỗi từ đúng một bài.
  const wordIds = new Map(bjtWords.map((w) => [w.word, w.id]));
  const assigned = new Set();
  for (const line of read("content-src/bjt/lesson-words.txt").split(/\r?\n/)) {
    if (!line.trim() || line.startsWith("#")) continue;
    const [lessonId, list = ""] = line.split("|").map((x) => x.trim());
    const lesson = lessons.get(lessonId);
    if (!lesson) {
      errors.push(`Từ theo bài BJT: không có bài ${lessonId}`);
      continue;
    }
    for (const word of list.split(/\s+/).filter(Boolean)) {
      const id = wordIds.get(word);
      if (!id) errors.push(`Từ theo bài BJT: không có từ ${word}`);
      else if (assigned.has(id)) errors.push(`Từ theo bài BJT: ${word} nằm ở hai bài`);
      else {
        assigned.add(id);
        (lesson.words ??= []).push(id);
      }
    }
  }
  const missing = bjtWords.filter((w) => !assigned.has(w.id));
  if (missing.length) errors.push(`Từ theo bài BJT: ${missing.length} từ chưa thuộc bài nào: ${missing.map((w) => w.word).join(" ")}`);
  bjtGuide = JSON.stringify(guide, null, 2);
} catch (e) {
  errors.push(`Sổ tay BJT: ${e.message}`);
}

// Khu Logistics: thuật ngữ tiếng Anh nghĩa Việt, câu luyện theo chủ điểm (cùng định dạng câu BJT) và sổ tay.
const logiWords = load('content-src/logi', parseLogiLine, checkLogiWord);
{
  const ids = new Set();
  const examples = new Set();
  const posCount = new Map();
  for (const w of logiWords) {
    if (ids.has(w.id)) errors.push(`${w.id}: trùng ID`);
    ids.add(w.id);
    for (const e of w.examples) {
      if (examples.has(e.text)) errors.push(`${w.id}: trùng câu ví dụ`);
      examples.add(e.text);
    }
    posCount.set(w.pos, (posCount.get(w.pos) ?? 0) + 1);
  }
  for (const [pos, n] of posCount) if (n < 4) errors.push(`Logistics: từ loại ${pos} chỉ có ${n} từ (cần từ 4)`);
}
const logiTopics = [];
const logiQuestions = [];
const logiPrompts = new Set();
for (const file of readdirSync('content-src/logi').filter((f) => /^questions-\d+\.txt$/.test(f)).sort()) {
  let parsed = [];
  try {
    parsed = parseBjtText(read(`content-src/logi/${file}`));
  } catch (e) {
    errors.push(`logi/${file}: ${e.message}`);
  }
  for (const topic of parsed) {
    const id = `lt:topic:${topic.key}`;
    if (!logiTopics.some((t) => t.id === id)) {
      if (!topic.name || !topic.structure) errors.push(`${id}: thiếu tên hoặc ghi nhớ`);
      logiTopics.push({ id, name: topic.name, structure: topic.structure });
    }
    for (const { key, ...rest } of topic.questions) {
      const q = { id: `lq:${key}`, topicId: id, ...rest, answerIndex: 0 };
      if (!/^lq:[a-z0-9-]+$/.test(q.id)) errors.push(`ID không hợp lệ: ${q.id}`);
      if (logiQuestions.some((o) => o.id === q.id)) errors.push(`${q.id}: trùng ID`);
      checkLogiQuestion(q).forEach((e) => errors.push(e));
      const text = `${q.context ?? ''}|${q.prompt}|${q.options[0]}`;
      if (logiPrompts.has(text)) errors.push(`${q.id}: trùng câu hỏi`);
      logiPrompts.add(text);
      logiQuestions.push(q);
    }
  }
}
let logiGuide = '';
try {
  logiGuide = read('content-src/logi/guide.json');
  const guide = JSON.parse(logiGuide);
  const lessonIds = new Set(guide.lessons.map((l) => l.id));
  if (lessonIds.size !== guide.lessons.length) errors.push('Sổ tay Logistics: trùng mã bài');
  const used = new Set();
  for (const g of guide.groups) {
    if (!logiTopics.some((t) => t.id === g.topicId)) errors.push(`Sổ tay Logistics: không có chủ điểm ${g.topicId}`);
    for (const id of g.lessons) {
      if (!lessonIds.has(id)) errors.push(`Sổ tay Logistics: không có bài ${id}`);
      used.add(id);
    }
  }
  for (const l of guide.lessons) {
    if (!used.has(l.id)) errors.push(`Sổ tay Logistics: bài ${l.id} không thuộc nhóm nào`);
    if (!guide.groups.some((g) => g.topicId === l.topicId && g.lessons.includes(l.id))) errors.push(`Sổ tay Logistics: bài ${l.id} sai chủ điểm`);
  }
  for (const [q, lesson] of Object.entries(guide.questions ?? {})) {
    if (!logiQuestions.some((x) => x.id === q)) errors.push(`Sổ tay Logistics: không có câu ${q}`);
    if (!lessonIds.has(lesson)) errors.push(`Sổ tay Logistics: câu ${q} trỏ tới bài không có ${lesson}`);
  }
  for (const t of logiTopics) if (!guide.groups.some((g) => g.topicId === t.id)) warnings.push(`Sổ tay Logistics: chủ điểm ${t.id} chưa có bài`);
  // Câu luyện chỉ mở khi đã đọc bài chứa kiến thức của nó, nên câu nào cũng phải gắn với một bài.
  for (const q of logiQuestions) if (!guide.questions?.[q.id]) errors.push(`${q.id}: chưa gắn với bài nào trong sổ tay (mục "questions" của guide.json)`);

  // Quiz cuối bài: @topic ghi mã bài; câu lấy chủ điểm của bài và được gắn vào bài trong sổ tay.
  guide.questions ??= {};
  const quizzed = new Set();
  for (const file of readdirSync('content-src/logi').filter((f) => /^review-\d+\.txt$/.test(f)).sort()) {
    let parsed = [];
    try {
      parsed = parseBjtText(read(`content-src/logi/${file}`));
    } catch (e) {
      errors.push(`logi/${file}: ${e.message}`);
    }
    for (const block of parsed) {
      const lesson = guide.lessons.find((l) => l.id === block.key);
      if (!lesson) {
        errors.push(`logi/${file}: không có bài ${block.key}`);
        continue;
      }
      if (quizzed.has(lesson.id)) errors.push(`logi/${file}: bài ${lesson.id} có hai phần quiz`);
      quizzed.add(lesson.id);
      if (block.questions.length < 2) errors.push(`${lesson.id}: quiz cần ít nhất 2 câu`);
      for (const { key, ...rest } of block.questions) {
        const q = { id: `lb:${key.replace(/^logi-/, '')}`, topicId: lesson.topicId, ...rest, answerIndex: 0 };
        if (!/^lb:[a-z0-9-]+$/.test(q.id)) errors.push(`ID không hợp lệ: ${q.id}`);
        if (logiQuestions.some((o) => o.id === q.id)) errors.push(`${q.id}: trùng ID`);
        checkLogiQuestion(q).forEach((e) => errors.push(e));
        const text = `${q.context ?? ''}|${q.prompt}|${q.options[0]}`;
        if (logiPrompts.has(text)) errors.push(`${q.id}: trùng câu hỏi`);
        logiPrompts.add(text);
        logiQuestions.push(q);
        guide.questions[q.id] = lesson.id;
      }
    }
  }
  for (const l of guide.lessons) if (!quizzed.has(l.id)) warnings.push(`Sổ tay Logistics: bài ${l.id} chưa có quiz`);
  logiGuide = JSON.stringify(guide, null, 2);

  // Đáp án đúng dài hơn hẳn mọi đáp án sai thì nhìn độ dài là đoán được.
  for (const q of logiQuestions) {
    const [right, ...wrong] = q.options.map((o) => o.length);
    if (wrong.every((n) => right > n * 1.3)) warnings.push(`${q.id}: đáp án đúng dài hơn hẳn các đáp án sai`);
  }
} catch (e) {
  errors.push(`Sổ tay Logistics: ${e.message}`);
}

// Khu tiếng Trung: từ HSK1, câu luyện, quiz cuối bài và sổ tay Lộ trình HSK1 (pinyin gắn tự động, xem zh.mjs).
const zh = buildZh({ errors, warnings });

// Đối chiếu cách đọc của cụm từ 2 kanji trở lên với JMdict (chỉ cảnh báo, cần người xem).
const jmdictFlag = process.argv.indexOf('--jmdict');
if (jmdictFlag > 0) {
  const pairs = new Map();
  for (const w of ja) for (const e of w.examples) {
    for (const [base, reading] of furiganaPairs(e.text)) {
      if ([...base].length >= 2) pairs.set(`${base}|${reading}`, w.id);
    }
  }
  const bases = new Set([...pairs.keys()].map((k) => k.split('|')[0]));
  const known = new Map();
  let block = null;
  for await (const line of createInterface({ input: createReadStream(process.argv[jmdictFlag + 1], 'utf8'), crlfDelay: Infinity })) {
    if (line === '<entry>') block = { kebs: [], rebs: [] };
    else if (line === '</entry>') {
      for (const k of block.kebs) if (bases.has(k)) {
        const set = known.get(k) ?? known.set(k, new Set()).get(k);
        block.rebs.forEach((r) => set.add(r));
      }
      block = null;
    } else if (block) {
      const k = line.match(/^<keb>(.*)<\/keb>$/);
      const r = line.match(/^<reb>(.*)<\/reb>$/);
      if (k) block.kebs.push(k[1]);
      if (r) block.rebs.push(r[1]);
    }
  }
  for (const [key, id] of pairs) {
    const [base, reading] = key.split('|');
    if (!known.has(base)) warnings.push(`${id}: JMdict không có mục "${base}" (đọc ${reading})`);
    else if (!known.get(base).has(reading)) {
      warnings.push(`${id}: "${base}" đọc ${reading}, JMdict ghi ${[...known.get(base)].join('/')}`);
    }
  }
}

console.log(`Từ N2: ${ja.length} · Từ TOEIC: ${en.length}`);
console.log(`Mẫu N2: ${patterns.length} · Chủ điểm TOEIC: ${topics.length} · Câu TOEIC: ${toeic.length}`);
console.log(`Từ N1: ${n1Words.length} · Mẫu N1: ${n1Patterns.length}`);
console.log(`Từ BJT: ${bjtWords.length} · Chủ điểm BJT: ${bjtTopics.length} · Câu BJT: ${bjtQuestions.length} (nghe ${bjtQuestions.filter((q) => q.listening).length})`);
console.log(`Thuật ngữ Logistics: ${logiWords.length} · Chủ điểm: ${logiTopics.length} · Câu: ${logiQuestions.length}`);
console.log(`Từ HSK1: ${zh.words.length} · Chủ điểm: ${zh.topics.length} · Câu: ${zh.questions.length} (nghe ${zh.questions.filter((q) => q.listening).length})`);
// Quiz cuối bài: hai dấu hiệu giúp đoán đáp án mà không cần hiểu, đo trên cả bộ.
for (const [name, quiz] of [
  ["Quiz BJT", bjtQuestions.filter((q) => q.id.startsWith("bb:"))],
  ["Quiz Logistics", logiQuestions.filter((q) => q.id.startsWith("lb:"))],
]) {
  if (!quiz.length) continue;
  const bare = (o) => o.replace(/{[^{}]*}/g, "");
  const absolute = /(^|s)(chỉ|luôn|không cần|mọi|tất cả|không bao giờ|bất kỳ|hoàn toàn|chắc chắn)(s|$)/i;
  const longest = quiz.filter((q) => q.options.slice(1).every((o) => bare(q.options[0]).length > bare(o).length)).length;
  const right = quiz.filter((q) => absolute.test(q.options[0])).length / quiz.length;
  const wrong = quiz.flatMap((q) => q.options.slice(1));
  const wrongShare = wrong.filter((o) => absolute.test(o)).length / wrong.length;
  const pct = (x) => Math.round(100 * x);
  if (longest / quiz.length > 0.3) warnings.push(`${name}: đáp án đúng là câu dài nhất ở ${pct(longest / quiz.length)}% số câu`);
  if (wrongShare > 0.05 && wrongShare > 2 * right) {
    warnings.push(`${name}: từ tuyệt đối có ở ${pct(wrongShare)}% đáp án sai nhưng ${pct(right)}% đáp án đúng`);
  }
}

// Chiết tự: chép từ tài liệu scan, giữ nguyên nội dung nên chỉ kiểm tra định dạng và số lượng.
const kanji = buildKanji(errors);

console.log(`Lỗi: ${errors.length} · Cảnh báo: ${warnings.length}`);
[...errors.map((e) => `LỖI ${e}`), ...warnings.map((w) => `CẢNH BÁO ${w}`)].forEach((m) => console.log(m));
if (errors.length) process.exit(1);

const version = Number(read('content-src/version.txt').trim());
const out = 'app/src/main/assets/content';
const write = (path, data) => {
  mkdirSync(`${out}/${path}`.replace(/\/[^/]+$/, ''), { recursive: true });
  writeFileSync(`${out}/${path}`, data);
};
const itemsJson = (items) => `{"items":[\n${items.map((i) => JSON.stringify(i)).join(',\n')}\n]}\n`;
// Thứ tự trong file là thứ tự học; theo danh sách ứng viên để đợt sau nối tiếp được.
ja.sort((a, b) => candidateIds.get(a.id) - candidateIds.get(b.id));
write('ja/words.json', itemsJson(ja));
write('ja/kanji.json', itemsJson(kanji));
write('ja/words-n1.json', itemsJson(n1Words));
write('ja/grammar-n1.json', itemsJson(n1Patterns));
write('en/words.json', itemsJson(en));
write('ja/grammar.json', itemsJson(patterns));
write('en/topics.json', itemsJson(topics));
write('en/questions.json', itemsJson(toeic));
write('bjt/words.json', itemsJson(bjtWords));
write('bjt/topics.json', itemsJson(bjtTopics));
write('bjt/questions.json', itemsJson(bjtQuestions));
write('bjt/guide.json', bjtGuide);
write('logi/words.json', itemsJson(logiWords));
write('logi/topics.json', itemsJson(logiTopics));
write('logi/questions.json', itemsJson(logiQuestions));
write('logi/guide.json', logiGuide);
write('zh/words.json', itemsJson(zh.words));
write('zh/topics.json', itemsJson(zh.topics));
write('zh/questions.json', itemsJson(zh.questions));
write('zh/guide.json', zh.guide);
write('manifest.json', `${JSON.stringify({
  version,
  files: [
    { type: 'ja_word', path: 'ja/words.json' },
    { type: 'ja_word', path: 'ja/words-n1.json' },
    { type: 'en_word', path: 'en/words.json' },
    { type: 'n2_pattern', path: 'ja/grammar.json' },
    { type: 'n2_pattern', path: 'ja/grammar-n1.json' },
    { type: 'kanji', path: 'ja/kanji.json' },
    { type: 'toeic_topic', path: 'en/topics.json' },
    { type: 'toeic_question', path: 'en/questions.json' },
    { type: 'ja_word', path: 'bjt/words.json' },
    { type: 'toeic_topic', path: 'bjt/topics.json' },
    { type: 'toeic_question', path: 'bjt/questions.json' },
    { type: 'en_word', path: 'logi/words.json' },
    { type: 'toeic_topic', path: 'logi/topics.json' },
    { type: 'toeic_question', path: 'logi/questions.json' },
    { type: 'ja_word', path: 'zh/words.json' },
    { type: 'toeic_topic', path: 'zh/topics.json' },
    { type: 'toeic_question', path: 'zh/questions.json' },
  ],
}, null, 2)}\n`);

// Mẫu ngẫu nhiên 5% mỗi loại để người dùng xem.
const sample = (items) => [...items]
  .sort((a, b) => hash(`${version}${a.id}`).localeCompare(hash(`${version}${b.id}`)))
  .slice(0, Math.ceil(items.length * 0.05));
function hash(s) { return createHash('sha1').update(s).digest('hex'); }
const show = (w) => [
  `### ${w.word}${w.kana && w.kana !== w.word ? `（${w.kana}）` : ''}${w.ipa ? ` ${w.ipa}` : ''} — ${w.pos}`,
  w.hanViet ? `- Hán Việt: ${w.hanViet}` : null,
  `- Nghĩa: ${w.meaningVi}`,
  `- English: ${w.meaningEn}`,
  w.collocations ? `- Đi kèm: ${w.collocations.join('; ')}` : null,
  w.synonyms ? `- Đồng nghĩa: ${w.synonyms.join('; ')}` : null,
  w.wordFamily ? `- Họ từ: ${w.wordFamily.join('; ')}` : null,
  ...w.examples.map((e) => `- ${e.text}\n  - ${e.translation}`),
].filter(Boolean).join('\n');
const showOptions = (q) => q.options.map((o, i) => (i ? o : `**${o}**`)).join(' / ');
const showPattern = (p) => [
  `### ${p.pattern} — ${p.meaningVi}`, `- Cách nối: ${p.connection}`, `- Lưu ý: ${p.notes}`,
  ...p.confusables.map((c) => `- Dễ nhầm ${c.pattern}: ${c.difference}`),
  ...p.examples.map((e) => `- ${e.text}\n  - ${e.translation}`),
  ...p.questions.map((q) => `- Câu hỏi: ${q.prompt}\n  - ${showOptions(q)}\n  - ${q.explanation}`),
].join('\n');
const showToeic = (q) => [
  `### ${q.id}`, q.context, q.prompt, `- ${showOptions(q)}`,
  `- ${q.explanation}`, `- Cấu trúc: ${q.structure}`, `- Lưu ý: ${q.note}`,
].filter(Boolean).join('\n');
mkdirSync('docs/mau', { recursive: true });
writeFileSync(`docs/mau/mau-v${version}.md`,
  `# Mẫu ngẫu nhiên 5% — nội dung phiên bản ${version}\n\n## Tiếng Nhật\n\n${sample(ja).map(show).join('\n\n')}\n\n## Tiếng Anh\n\n${sample(en).map(show).join('\n\n')}\n\n## Ngữ pháp N2\n\n${sample(patterns).map(showPattern).join('\n\n')}\n\n## Ngữ pháp TOEIC\n\n${sample(toeic).map(showToeic).join('\n\n')}\n\n## Từ BJT\n\n${sample(bjtWords).map(show).join('\n\n')}\n\n## Câu BJT\n\n${sample(bjtQuestions).map(showToeic).join('\n\n')}\n\n## Thuật ngữ Logistics\n\n${sample(logiWords).map(show).join('\n\n')}\n\n## Câu Logistics\n\n${sample(logiQuestions).map(showToeic).join('\n\n')}\n\n## Từ tiếng Trung\n\n${sample(zh.words).map(show).join('\n\n')}\n\n## Câu tiếng Trung\n\n${sample(zh.questions).map(showToeic).join('\n\n')}\n`);
console.log(`Đã đóng gói phiên bản ${version}; mẫu: docs/mau/mau-v${version}.md`);
