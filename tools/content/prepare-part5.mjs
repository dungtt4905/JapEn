// Tách bản chữa 10 đề Part 5 (PDF ba cột) thành app/src/main/assets/content/en/part5.json cho trò Chữ rơi.
// Dùng: node tools/content/prepare-part5.mjs <thư mục chứa node_modules/pdfjs-dist> [file PDF]
// Cài công cụ ở ngoài dự án: npm install pdfjs-dist@4.10.38 --prefix <thư mục>
import { readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { join, resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import { ANSWERS, FIXES, NOTES, REPLACE } from './part5-fixes.mjs';

const [toolDir, pdfArg] = process.argv.slice(2);
if (!toolDir) throw new Error('cần đường dẫn thư mục đã cài pdfjs-dist');
const SOURCE = 'docs/toeic-materials';
const pdf = pdfArg ?? join(SOURCE, readdirSync(SOURCE).find((f) => f.includes('PART 5')));
const require = createRequire(pathToFileURL(`${resolve(toolDir)}/package.json`));
const pdfjs = await import(pathToFileURL(require.resolve('pdfjs-dist/legacy/build/pdf.mjs')));
const doc = await pdfjs.getDocument({ data: new Uint8Array(readFileSync(pdf)), verbosity: 0 }).promise;

/** Mép trái của các cột (điểm PDF): số câu, câu hỏi, đáp án, giải thích. */
const column = (x) => (x < 70 ? 'number' : x < 295 ? 'question' : x < 326 ? 'answer' : 'explanation');
const FURNITURE = /^(Zenlish|Bản chữa chi tiết|TEST \d+$|CÂU( HỎI)?$|Đ\/A$|GIẢI THÍCH CHI TIẾT$)/;

// Mọi dòng của cả tài liệu theo thứ tự đọc: mỗi dòng thuộc một cột.
const lines = [];
let test = 0;
for (let p = 1; p <= doc.numPages; p++) {
  const { items } = await (await doc.getPage(p)).getTextContent();
  const rows = new Map();
  for (const it of items) {
    if (!it.str) continue;
    const [x, y] = [it.transform[4], it.transform[5]];
    const at = [...rows.keys()].find((k) => Math.abs(k - y) < 4) ?? y;
    if (!rows.has(at)) rows.set(at, []);
    rows.get(at).push({ x, str: it.str, end: x + (it.str.trim() ? it.width : 0) });
  }
  for (const y of [...rows.keys()].sort((a, b) => b - a)) {
    const parts = rows.get(y).sort((a, b) => a.x - b.x);
    const whole = parts.map((i) => i.str).join('').trim();
    const header = /^TEST (\d+)$/.exec(whole);
    if (header) test = Number(header[1]);
  const cells = {};
    const ends = {};
    for (const part of parts) {
      if (!part.str.trim() && !Object.keys(cells).length) continue;
      const name = column(part.x);
      cells[name] = (cells[name] ?? '') + part.str;
      ends[name] = Math.max(ends[name] ?? 0, part.end);
    }
    for (const [name, raw] of Object.entries(cells)) {
      const text = raw.replace(/\s+/g, ' ').trim();
      if (text && !FURNITURE.test(text) && !FURNITURE.test(whole)) lines.push({ test, column: name, text, end: ends[name], page: p, y });
    }
  }
}

// Mỗi hàng của bảng bắt đầu bằng "Phân loại" ở cột giải thích; ba cột được căn theo mép trên.
const starts = lines.filter((l) => l.column === 'explanation' && /^Phân loại/.test(l.text));
const below = (line, start) => line.page > start.page || (line.page === start.page && line.y <= start.y + 6);
const rows = starts.map((start) => ({ start, test: start.test, question: [], answer: [], explanation: [] }));
for (const line of lines) {
  let row;
  for (let i = starts.length - 1; i >= 0 && !row; i--) if (below(line, starts[i])) row = rows[i];
  if (row && line.column !== 'number') row[line.column].push(line.column === 'explanation' ? line : line.text);
}

const BLOCK = /^(Giải thích|Dịch|Từ vựng|Đáp án|[-–•+*]|=>|->)/;
/** Mép phải của cột giải thích. */
const EDGE = Math.max(...lines.filter((l) => l.column === 'explanation').map((l) => l.end));
/**
 * Người soạn tự xuống dòng: chữ đầu của dòng sau còn dư chỗ ở dòng trước mà vẫn bị đẩy xuống,
 * và dòng sau mở đầu như một ý mới.
 */
const hardBreak = (before, line) => {
  const word = line.text.split(' ')[0].length + 1;
  const width = ((line.end - 336) * word) / line.text.length;
  return before.end + width + 15 < EDGE && /^[\p{Lu}“"'(=~→]/u.test(line.text);
};
/** Nối các dòng bị ngắt do khổ giấy, giữ xuống dòng ở đầu mỗi mục và mỗi ý. */
const reflow = (parts) => parts.reduce((all, line, i) => {
  if (!all) return line.text;
  const apart = BLOCK.test(line.text) || /Từ vựng:?$/.test(all) || hardBreak(parts[i - 1], line);
  return `${all}${apart ? '\n' : ' '}${line.text}`;
}, '');

/** Chỗ trống thống nhất là năm gạch dưới; bỏ khoảng trắng và dấu gạch thừa do dàn trang. */
const tidy = (text) => text
  .replace(/_{2,}|-{3,}|…{2,}/g, '_____')
  .replace(/- _____|_____ -(?=\s|$)/g, '_____')
  .replace(/_____(?=[A-Za-z])/g, '_____ ')
  .replace(/,_____/g, ', _____')
  .replace(/_____，/g, '_____.')
  .replace(/([a-z0-9])- ([a-z])/g, '$1-$2')
  .replace(/([A-Za-z])_____/g, '$1 _____')
  .replace(/ ,/g, ',')
  .replace(/\s+/g, ' ')
  .trim()
  .replace(/([^.?!"”])$/, '$1.');

const problems = [];
let number = 0;
let current = 0;
const questions = rows.map((row) => {
  if (row.test !== current) { current = row.test; number = 0; }
  number++;
  const id = `p5-t${row.test}-q${number}`;
  const stem = [];
  const options = [];
  for (const line of row.question) {
    const option = /^\(?([A-D])\s*[.)]\s*(.*)$/.exec(line);
    if (option && option[1] === 'ABCD'[options.length]) options.push(option[2].trim());
    else if (options.length) options[options.length - 1] += ` ${line}`;
    else stem.push(line);
  }
  const prompt = tidy(stem.join(' '));
  const printed = row.answer.join('').replace(/[^A-D]/g, '');
  const letter = ANSWERS[id] ?? printed;
  const [first, ...rest] = row.explanation;
  const head = first.text;
  const kind = /ngữ pháp/i.test(head) ? 'Ngữ pháp' : /ngữ nghĩa|từ vựng/i.test(head) ? 'Ngữ nghĩa' : '';
  const question = {
    id, test: row.test, number, kind, prompt,
    options: options.map((o) => o.trim()),
    answer: letter ? 'ABCD'.indexOf(letter) : -1,
    explanation: [NOTES[id], (REPLACE[id] ?? []).reduce((t, [a, b]) => t.replace(a, b), reflow(rest))].filter(Boolean).join('\n'),
    ...FIXES[id],
  };
  if (question.prompt.split('_____').length !== 2) problems.push(`${id}: chỗ trống: ${question.prompt}`);
  if (question.options.length !== 4 || new Set(question.options).size !== 4) problems.push(`${id}: phương án ${question.options}`);
  if (letter.length !== 1 || question.answer < 0) problems.push(`${id}: đáp án "${printed}"`);
  if (printed && ANSWERS[id] && !NOTES[id]) problems.push(`${id}: PDF đã ghi đáp án ${printed}, đang ghi đè`);
  return question;
});

const out = 'app/src/main/assets/content/en/part5.json';
writeFileSync(out, `[\n${questions.map((q) => JSON.stringify(q)).join(',\n')}\n]\n`);
console.log(`${questions.length} câu → ${out}`);
console.log(problems.join('\n') || 'Không có lỗi cấu trúc.');
