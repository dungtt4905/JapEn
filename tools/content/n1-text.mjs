// Xử lý furigana cho dữ liệu N1; quy tắc giống domain/Furigana.kt của app.

export const KANJI = /[㐀-鿿々]/;
const RUNS = /[㐀-鿿々]+/g;
const FURIGANA = /([㐀-鿿々]+)\{([^{}]*)\}/g;

/** Katakana thành hiragana; giữ nguyên độ dài. */
export const hira = (s) => s.replace(/[ァ-ヶ]/g, (c) => String.fromCharCode(c.charCodeAt(0) - 0x60));
export const plain = (s) => s.replace(FURIGANA, '$1');
export const spoken = (s) => s.replace(FURIGANA, '$2');

const escape = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');

/**
 * Ghép cách đọc vào từng cụm kanji của [word]; phần kana đi kèm so không phân biệt hiragana, katakana.
 * Trả về null nếu cách đọc không khớp.
 */
export function annotate(word, reading) {
  const runs = [...word.matchAll(RUNS)];
  if (!runs.length) return { ruby: word };
  let pattern = '^';
  let last = 0;
  for (const run of runs) {
    pattern += `${escape(hira(word.slice(last, run.index)))}(.+?)`;
    last = run.index + run[0].length;
  }
  pattern += `${escape(hira(word.slice(last)))}$`;
  const found = hira(reading).match(new RegExp(pattern));
  if (!found || found.slice(1).some((r) => !/^[ぁ-ゖー]+$/.test(r))) return null;
  let ruby = '';
  last = 0;
  runs.forEach((run, i) => {
    ruby += `${word.slice(last, run.index)}${run[0]}{${found[i + 1]}}`;
    last = run.index + run[0].length;
  });
  return { ruby: ruby + word.slice(last) };
}
