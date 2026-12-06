// Đóng gói khu tiếng Trung từ content-src/zh/: từ HSK, câu luyện theo chủ điểm, quiz cuối bài và sổ tay Lộ trình HSK1.
// Được build.mjs gọi; lỗi và cảnh báo ghi vào hai mảng truyền vào.
import { readdirSync, readFileSync } from 'node:fs';
import { parseBjtText } from './rules.mjs';
import {
  annotateGuide, checkZhQuestion, finishZhWord, makeAnnotator, parseLexicon, parseZhLine, posGroup, stripPinyin,
} from './zh.mjs';

const read = (path) => readFileSync(path, 'utf8').replace(/^﻿/, '');

export function buildZh({ errors, warnings, dir = 'content-src/zh' }) {
  const files = (pattern) => readdirSync(dir).filter((f) => pattern.test(f)).sort();

  // 1. Đọc từ vựng thô.
  const raw = [];
  for (const file of files(/^words-(h[23456]-)?\d+\.txt$/)) {
    read(`${dir}/${file}`).split(/\r?\n/).forEach((text, i) => {
      if (!text.trim() || text.startsWith('#')) return;
      try {
        raw.push({ ...parseZhLine(text), where: `${file}:${i + 1}`, hsk: file.startsWith('words-h6-') ? 'Z6' : file.startsWith('words-h5-') ? 'Z5' : file.startsWith('words-h4-') ? 'Z4' : file.startsWith('words-h3-') ? 'Z3' : file.startsWith('words-h2-') ? 'N1' : null });
      } catch (e) {
        errors.push(`zh/${file}:${i + 1}: ${e.message}`);
      }
    });
  }

  // 2. Bảng từ: bảng riêng cộng các từ HSK. Từ HSK ghi trong file words là nguồn đúng cho chính nó.
  const lexicon = parseLexicon(read(`${dir}/lexicon.tsv`), 'zh/lexicon.tsv', errors);
  for (const w of raw) {
    if (lexicon.has(w.word) && lexicon.get(w.word) !== w.kana) {
      errors.push(`${w.where} ${w.word}: lexicon.tsv ghi ${lexicon.get(w.word)}, file từ ghi ${w.kana}`);
    }
    lexicon.set(w.word, w.kana);
  }
  const unknown = new Map();
  let where = '';
  const annotate = makeAnnotator(lexicon, (c) => {
    if (!unknown.has(c)) unknown.set(c, where);
  });
  const at = (label, fn) => {
    where = label;
    return fn();
  };

  // 3. Từ vựng.
  const words = [];
  const ids = new Set();
  const examples = new Set();
  for (const w of raw) {
    const done = at(w.where, () => finishZhWord(w, annotate));
    done.errors.forEach((e) => errors.push(`${w.where} ${w.word}: ${e}`));
    done.warnings.forEach((m) => warnings.push(m));
    if (ids.has(w.id)) errors.push(`${w.id}: trùng ID`);
    ids.add(w.id);
    for (const e of done.word.examples) {
      const key = stripPinyin(e.text);
      if (examples.has(key)) errors.push(`${w.id}: trùng câu ví dụ "${key}"`);
      examples.add(key);
    }
    // Cấp lưu chung cột level với cấp JLPT: HSK 1 = N2 (mặc định), HSK 2 = N1 (xem HskLevel.kt).
    words.push(w.hsk ? { ...done.word, level: w.hsk } : done.word);
  }
  // Trắc nghiệm cần ít nhất 3 đáp án nhiễu cùng nhóm từ loại.
  const groups = new Map();
  for (const w of words) groups.set(posGroup(w.pos), (groups.get(posGroup(w.pos)) ?? 0) + 1);
  for (const [group, n] of groups) if (n < 4) errors.push(`Tiếng Trung: nhóm từ loại ${group} chỉ có ${n} từ (cần từ 4)`);

  // 4. Câu luyện theo chủ điểm.
  const topics = [];
  const questions = [];
  const prompts = new Set();
  const addQuestion = (q, file, topicId, annotated) => {
    const context = at(q.id, () => ({
      ...q,
      topicId,
      prompt: annotate(q.prompt),
      ...(q.context ? { context: annotate(q.context) } : {}),
      options: q.options.map((o) => annotate(o)),
      explanation: annotate(q.explanation),
      note: annotate(q.note),
      structure: annotate(q.structure),
      answerIndex: 0,
    }));
    if (!/^z[qb]:[a-z0-9-]+$/.test(context.id)) errors.push(`ID không hợp lệ: ${context.id}`);
    if (annotated.some((o) => o.id === context.id)) errors.push(`${context.id}: trùng ID`);
    checkZhQuestion(context).forEach((e) => errors.push(`zh/${file}: ${e}`));
    const key = `${stripPinyin(context.context ?? '')}|${stripPinyin(context.prompt)}|${stripPinyin(context.options[0])}`;
    if (prompts.has(key)) errors.push(`${context.id}: trùng câu hỏi`);
    prompts.add(key);
    annotated.push(context);
  };
  for (const file of files(/^questions-(h[23456]-)?\d+\.txt$/)) {
    let parsed = [];
    try {
      parsed = parseBjtText(read(`${dir}/${file}`));
    } catch (e) {
      errors.push(`zh/${file}: ${e.message}`);
    }
    for (const topic of parsed) {
      const id = `zt:topic:${topic.key}`;
      if (!topics.some((t) => t.id === id)) {
        if (!topic.name || !topic.structure) errors.push(`${id}: thiếu tên hoặc ghi nhớ`);
        topics.push({ id, name: topic.name, structure: topic.structure });
      }
      for (const { key, ...rest } of topic.questions) addQuestion({ id: `zq:${key}`, ...rest }, file, id, questions);
    }
  }

  // 5. Sổ tay: gắn pinyin, kiểm tra nhóm, bài, mở khóa câu luyện và quiz cuối bài.
  let guideText = '';
  try {
    const source = JSON.parse(read(`${dir}/guide.json`));
    const unlock = source.unlock ?? {};
    delete source.unlock;
    const guide = at('guide.json', () => annotateGuide(source, annotate));
    const lessonIds = new Set(guide.lessons.map((l) => l.id));
    if (lessonIds.size !== guide.lessons.length) errors.push('Sổ tay HSK1: trùng mã bài');
    const used = new Set();
    for (const g of guide.groups) {
      for (const id of g.lessons) {
        if (!lessonIds.has(id)) errors.push(`Sổ tay HSK1: không có bài ${id}`);
        used.add(id);
      }
    }
    for (const l of guide.lessons) {
      if (!used.has(l.id)) errors.push(`Sổ tay HSK1: bài ${l.id} không thuộc nhóm nào`);
      if (!guide.groups.some((g) => g.topicId === l.topicId && g.lessons.includes(l.id))) errors.push(`Sổ tay HSK1: bài ${l.id} sai chủ điểm`);
    }
    // Chủ điểm của nhóm phải có trong danh sách chủ điểm để app hiện tên: thêm chủ điểm cho nhóm chỉ có bài.
    for (const g of guide.groups) {
      if (!topics.some((t) => t.id === g.topicId)) topics.push({ id: g.topicId, name: g.title, structure: g.title });
    }
    // Câu luyện mở theo bài: gắn riêng từng câu (mục questions) hoặc theo chủ điểm (mục unlock của file nguồn).
    guide.questions ??= {};
    for (const q of questions) {
      if (guide.questions[q.id]) continue;
      const topicKey = q.topicId.replace(/^zt:topic:/, '');
      const lesson = unlock[topicKey];
      if (lesson) guide.questions[q.id] = lesson;
      else errors.push(`${q.id}: chưa gắn với bài nào (mục "unlock" hoặc "questions" của guide.json)`);
    }
    for (const [q, lesson] of Object.entries(guide.questions)) {
      if (!questions.some((x) => x.id === q)) errors.push(`Sổ tay HSK1: không có câu ${q}`);
      if (!lessonIds.has(lesson)) errors.push(`Sổ tay HSK1: câu ${q} trỏ tới bài không có ${lesson}`);
    }
    // Quiz cuối bài: @topic ghi mã bài; câu lấy chủ điểm của bài và được gắn vào bài.
    const quizzed = new Set();
    for (const file of files(/^review-(h[23456]-)?\d+\.txt$/)) {
      let parsed = [];
      try {
        parsed = parseBjtText(read(`${dir}/${file}`));
      } catch (e) {
        errors.push(`zh/${file}: ${e.message}`);
      }
      for (const block of parsed) {
        const lesson = guide.lessons.find((l) => l.id === block.key);
        if (!lesson) {
          errors.push(`zh/${file}: không có bài ${block.key}`);
          continue;
        }
        if (quizzed.has(lesson.id)) errors.push(`zh/${file}: bài ${lesson.id} có hai phần quiz`);
        quizzed.add(lesson.id);
        if (block.questions.length < 2) errors.push(`${lesson.id}: quiz cần ít nhất 2 câu`);
        for (const { key, ...rest } of block.questions) {
          const id = `zb:${key.replace(/^zh-/, '')}`;
          addQuestion({ id, ...rest }, file, lesson.topicId, questions);
          guide.questions[id] = lesson.id;
        }
      }
    }
    for (const l of guide.lessons) if (!quizzed.has(l.id)) warnings.push(`Sổ tay HSK1: bài ${l.id} chưa có quiz`);
    guideText = JSON.stringify(guide, null, 2);
  } catch (e) {
    errors.push(`Sổ tay HSK1: ${e.message}`);
  }

  // Đáp án đúng dài hơn hẳn mọi đáp án sai thì nhìn độ dài là đoán được.
  for (const q of questions) {
    const [right, ...wrong] = q.options.map((o) => [...stripPinyin(o)].length);
    if (wrong.every((n) => right > n * 1.3 + 1)) warnings.push(`${q.id}: đáp án đúng dài hơn hẳn các đáp án sai`);
  }

  // Chữ chưa có trong bảng làm hỏng cách tách chú thích kế bên; chỉ báo chữ lạ để thêm vào bảng trước.
  if (unknown.size) {
    const noise = /chữ Hán chưa có pinyin|không khớp \d+ chữ|cách đọc ".*" không khớp|pinyin sai/;
    for (let i = errors.length - 1; i >= 0; i--) if (noise.test(errors[i])) errors.splice(i, 1);
  }
  for (const [c, w] of unknown) errors.push(`${w}: chữ "${c}" chưa có trong bảng từ (thêm vào content-src/zh/lexicon.tsv)`);
  return { words, topics, questions, guide: guideText };
}
