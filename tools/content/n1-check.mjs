// Kiểm tra n1-words.json và n1-grammar.json (quy tắc lỏng hơn N2: một ví dụ mỗi từ, đoạn đích có thể trống).
import { annotate, hira, plain, spoken } from './n1-text.mjs';
import { furiganaErrors, validId } from './rules.mjs';

export function checkN1Word(w) {
  const errors = [];
  for (const key of ['word', 'kana', 'pos', 'meaningVi', 'meaningEn']) if (!w[key]) errors.push(`thiếu ${key}`);
  if (!validId(w.id)) errors.push('ID không hợp lệ');
  // App ghép furigana đầu mục từ cách đọc nên phần kana của hai bên phải khớp.
  const made = annotate(w.word, hira(w.kana));
  if (!made || spoken(made.ruby) !== (made.ruby === w.word ? w.word : w.kana)) errors.push(`cách đọc ${w.kana} không khớp`);
  if (!w.examples.length) errors.push('thiếu ví dụ');
  for (const e of w.examples) {
    if (!e.text || !e.translation) errors.push('ví dụ thiếu phần');
    if (e.target && !e.text.includes(e.target)) errors.push(`ví dụ không chứa đoạn đích ${e.target}`);
    errors.push(...furiganaErrors(e.text));
  }
  return errors;
}

export function checkN1Pattern(p) {
  const errors = [];
  if (!validId(p.id)) errors.push('ID không hợp lệ');
  for (const key of ['pattern', 'meaningVi', 'connection']) if (!p[key]?.trim()) errors.push(`thiếu ${key}`);
  if (!p.examples.length || !p.questions.length) errors.push('thiếu ví dụ hoặc câu hỏi');
  const japanese = [p.pattern, p.connection, ...p.confusables.map((c) => c.pattern)];
  for (const e of p.examples) {
    if (!e.translation || !e.target || !e.text.includes(e.target)) errors.push(`ví dụ sai: ${e.text}`);
    japanese.push(e.text);
  }
  for (const q of p.questions) {
    if (new Set(q.options.map((o) => plain(o).trim())).size !== 4 || q.options.some((o) => !o)) errors.push(`${q.id}: cần 4 đáp án khác nhau`);
    if (!/[＿_]{3,}/.test(q.prompt)) errors.push(`${q.id}: thiếu chỗ trống`);
    if (!q.explanation) errors.push(`${q.id}: thiếu giải thích`);
    japanese.push(q.prompt, ...q.options);
  }
  for (const text of japanese) errors.push(...furiganaErrors(text));
  return errors;
}
