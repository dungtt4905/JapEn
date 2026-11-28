// Quy tắc đọc và kiểm tra từng mục từ vựng. Test: node --test tools/content/

const KANJI_RUN = /[㐀-鿿々]+/g;
const FURIGANA = /([㐀-鿿々]+)\{([^{}]*)\}/g;
const HIRAGANA = /^[ぁ-ゖー]+$/;
const JA_POS = ['n', 'v', 'adj-i', 'adj-na', 'adv'];
const EN_POS = ['n', 'v', 'adj', 'adv'];
const IRREGULAR = { mislead: ['misled'], withhold: ['withheld'] };

const list = (s) => s.split(';').map((x) => x.trim()).filter(Boolean);

export function parseExample(marked, translation) {
  const matches = [...marked.matchAll(/【([^【】]*)】/g)];
  const text = marked.replace(/[【】]/g, '');
  if (matches.length !== 1 || (marked.match(/[【】]/g) ?? []).length !== 2) {
    throw new Error(`ví dụ phải có đúng một đoạn 【】: ${marked}`);
  }
  return { text, translation: translation.trim(), target: matches[0][1] };
}

export function parseJaLine(line) {
  const f = line.split('|').map((s) => s.trim());
  if (f.length !== 10) throw new Error(`cần 10 trường, có ${f.length}`);
  const [word, kana, pos, hanViet, meaningVi, meaningEn, ex1, tr1, ex2, tr2] = f;
  return {
    id: `j:${word}:${kana}`, word, kana, pos, ...(hanViet ? { hanViet } : {}), meaningVi, meaningEn,
    examples: [parseExample(ex1, tr1), parseExample(ex2, tr2)],
  };
}

export function parseEnLine(line) {
  const f = line.split('|').map((s) => s.trim());
  if (f.length !== 11) throw new Error(`cần 11 trường, có ${f.length}`);
  const [word, pos, meaningVi, meaningEn, collocations, synonyms, family, ex1, tr1, ex2, tr2] = f;
  return {
    id: `e:${word}`, word, pos, meaningVi, meaningEn,
    collocations: list(collocations), synonyms: list(synonyms), wordFamily: list(family),
    examples: [parseExample(ex1, tr1), parseExample(ex2, tr2)],
  };
}

/** Bỏ phần đọc, giữ chữ gốc. */
export const plain = (text) => text.replace(FURIGANA, '$1');
/** Thay kanji bằng cách đọc. */
export const reading = (text) => text.replace(FURIGANA, '$2');
export const furiganaPairs = (text) => [...text.matchAll(FURIGANA)].map((m) => [m[1], m[2]]);

export function furiganaErrors(text) {
  const errors = [];
  for (const [base, kana] of furiganaPairs(text)) {
    if (!HIRAGANA.test(kana)) errors.push(`cách đọc "${kana}" của "${base}" không phải hiragana`);
  }
  const rest = text.replace(FURIGANA, ' ');
  if (/[{}]/.test(rest)) errors.push(`dấu { } sai cú pháp: ${text}`);
  const bare = rest.match(KANJI_RUN);
  if (bare) errors.push(`kanji chưa có furigana: ${bare.join(', ')} trong ${text}`);
  return errors;
}

/** Phần không đổi khi chia: bỏ đuôi của động từ và tính từ -i. */
function stem(value, pos) {
  if (pos === 'v' && value.endsWith('ずる')) return value.slice(0, -2);
  if (pos === 'v' || pos === 'adj-i') return value.slice(0, -1);
  return value;
}

function common(w, errors) {
  for (const key of ['word', 'pos', 'meaningVi', 'meaningEn']) if (!w[key]) errors.push(`thiếu ${key}`);
  if (w.examples.length !== 2) errors.push('cần đúng 2 ví dụ');
  for (const e of w.examples) if (!e.text || !e.translation || !e.target) errors.push('ví dụ thiếu phần');
}

export function checkJaWord(w) {
  const errors = [];
  common(w, errors);
  if (!w.kana) errors.push('thiếu kana');
  if (!JA_POS.includes(w.pos)) errors.push(`từ loại lạ: ${w.pos}`);
  const kanji = (w.word.match(KANJI_RUN) ?? []).join('').length;
  const syllables = (w.hanViet ?? '').split(/\s+/).filter(Boolean).length;
  if (kanji !== syllables) errors.push(`Hán Việt có ${syllables} âm nhưng từ có ${kanji} kanji`);
  if (w.hanViet && w.hanViet !== w.hanViet.toLocaleUpperCase('vi')) errors.push('Hán Việt phải viết hoa');
  for (const e of w.examples) {
    errors.push(...furiganaErrors(e.text));
    const surface = plain(e.target);
    const spoken = reading(e.target);
    if (!surface.startsWith(stem(w.word, w.pos))) errors.push(`ví dụ không chứa từ: "${surface}"`);
    if (!spoken.startsWith(stem(w.kana, w.pos))) errors.push(`cách đọc "${spoken}" không khớp kana ${w.kana}`);
  }
  return errors;
}

export function checkEnWord(w) {
  const errors = [];
  common(w, errors);
  if (!EN_POS.includes(w.pos)) errors.push(`từ loại lạ: ${w.pos}`);
  for (const key of ['collocations', 'synonyms', 'wordFamily']) {
    if (!w[key].length) errors.push(`thiếu ${key}`);
    if (new Set(w[key]).size !== w[key].length) errors.push(`${key} bị lặp`);
  }
  if (w.synonyms.some((s) => s.toLowerCase() === w.word)) errors.push('đồng nghĩa trùng chính từ đó');
  const base = w.word.replace(/(e|y)$/, '');
  for (const e of w.examples) {
    const target = e.target.toLowerCase();
    if (!target.startsWith(base) && !(IRREGULAR[w.word] ?? []).includes(target)) {
      errors.push(`ví dụ không chứa từ: "${e.target}"`);
    }
    if (/[{}]/.test(e.text)) errors.push('ví dụ tiếng Anh không dùng { }');
  }
  return errors;
}
