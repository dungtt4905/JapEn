// Quy tắc đọc và kiểm tra từng mục từ vựng. Test: node --test tools/content/

const KANJI_RUN = /[㐀-鿿々]+/g;
const FURIGANA = /([㐀-鿿々]+)\{([^{}]*)\}/g;
const HIRAGANA = /^[ぁ-ゖー]+$/;
const JA_POS = ['n', 'v', 'adj-i', 'adj-na', 'adv'];
const EN_POS = ['n', 'v', 'adj', 'adv'];
const IRREGULAR = { mislead: ['misled'], withhold: ['withheld'], rebuild: ['rebuilt'], axis: ['axes'], businessman: ['businessmen'] };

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

const blanks = (text) => (text.match(/_{3,}|＿{3,}/g) ?? []).length;

function checkOptions(q, errors, where) {
  if (!Array.isArray(q.options) || q.options.length !== 4 || q.options.some((o) => !o?.trim())) {
    errors.push(`${where}: cần đúng 4 đáp án`);
  } else if (new Set(q.options.map((o) => plain(o).trim().toLowerCase())).size !== 4) {
    errors.push(`${where}: đáp án trùng`);
  }
  if (!q.explanation?.trim()) errors.push(`${where}: thiếu giải thích`);
  if (blanks(`${q.context ?? ''} ${q.prompt ?? ''}`) !== 1) errors.push(`${where}: cần đúng một chỗ trống`);
}

/** Nguồn ghi đáp án đúng ở vị trí đầu tiên; app tự xáo khi hiển thị. */
export function buildPattern(source) {
  return {
    id: `n:${source.key}`,
    pattern: source.pattern,
    meaningVi: source.meaningVi,
    connection: source.connection,
    notes: source.notes,
    confusables: source.confusables,
    examples: source.examples.map(([marked, translation]) => parseExample(marked, translation)),
    questions: source.questions.map((q, i) => ({ id: `n:${source.key}#${i + 1}`, ...q, answerIndex: 0 })),
  };
}

/** ID không được chứa furigana, khoảng trắng hay ký tự phân tách. */
export const validId = (id) => /^[jeng]:[^{}\s#|]+(#\d+)?$/.test(id);

export function checkPattern(p) {
  const errors = [];
  if (!validId(p.id)) errors.push(`ID không hợp lệ: ${p.id}`);
  for (const key of ['pattern', 'meaningVi', 'connection', 'notes']) if (!p[key]?.trim()) errors.push(`thiếu ${key}`);
  if (!p.confusables?.length) errors.push('thiếu mẫu dễ nhầm');
  if (p.examples.length !== 3) errors.push('cần đúng 3 ví dụ');
  if (p.questions.length !== 4) errors.push('cần đúng 4 câu hỏi');
  const japanese = [p.pattern, p.connection, p.notes, p.meaningVi];
  for (const c of p.confusables ?? []) japanese.push(c.pattern, c.difference);
  for (const e of p.examples) {
    if (!e.translation || !e.target) errors.push('ví dụ thiếu phần');
    japanese.push(e.text);
  }
  const prompts = new Set();
  for (const q of p.questions) {
    checkOptions(q, errors, q.id);
    if (prompts.has(q.prompt)) errors.push(`${q.id}: trùng câu hỏi`);
    prompts.add(q.prompt);
    japanese.push(q.prompt, q.explanation, ...(q.options ?? []), q.context ?? '');
  }
  for (const text of japanese) errors.push(...furiganaErrors(text ?? ''));
  return errors;
}

const VIETNAMESE = /[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđ]/i;

export function checkToeicQuestion(q) {
  const errors = [];
  checkOptions(q, errors, q.id);
  if (!VIETNAMESE.test((q.explanation ?? '').normalize('NFC'))) errors.push(`${q.id}: giải thích phải bằng tiếng Việt`);
  for (const key of ['prompt', 'note', 'structure']) if (!q[key]?.trim()) errors.push(`${q.id}: thiếu ${key}`);
  return errors;
}

const PART6_PROMPT = 'Chọn đáp án điền vào chỗ trống trong đoạn văn.';

/**
 * Định dạng gọn cho câu TOEIC, trả về cùng cấu trúc với file JSON.
 *   @topic|key|tên|cấu trúc          (chủ điểm đã khai báo ở file trước chỉ cần @topic|key)
 *   số|câu hỏi|đúng;sai;sai;sai|giải thích|lưu ý|cấu trúc
 * Câu hỏi bắt đầu bằng "P6:" là đoạn văn Part 6; \n trong đoạn là xuống dòng.
 */
export function parseToeicText(text) {
  const topics = [];
  for (const [i, line] of text.split(/\r?\n/).entries()) {
    if (!line.trim() || line.startsWith('#')) continue;
    const f = line.split('|').map((s) => s.trim());
    if (f[0] === '@topic') {
      topics.push({ key: f[1], name: f[2], structure: f[3], questions: [] });
      continue;
    }
    if (f.length !== 6 || !/^\d+$/.test(f[0]) || !topics.length) throw new Error(`dòng ${i + 1} sai định dạng`);
    const [number, prompt, options, explanation, note, structure] = f;
    const topic = topics[topics.length - 1];
    const part6 = prompt.startsWith('P6:');
    topic.questions.push({
      key: `${topic.key}-${number.padStart(2, '0')}`,
      ...(part6 ? { context: prompt.slice(3).trim().replaceAll('\\n', '\n') } : {}),
      prompt: part6 ? PART6_PROMPT : prompt,
      options: options.split(';').map((s) => s.trim()),
      explanation,
      note,
      structure,
    });
  }
  return topics;
}

/**
 * Câu luyện BJT, mỗi file một hoặc nhiều chủ điểm:
 *   @topic|key|tên|ghi nhớ           (chủ điểm đã khai báo ở file trước chỉ cần @topic|key)
 *   >dòng đoạn văn                    (đọc hiểu: email, thông báo; nhiều dòng liền nhau thành một đoạn)
 *   ~Người nói：lời nói               (nghe hiểu: hội thoại được đọc to, chữ ẩn đến khi trả lời)
 *   số|câu hỏi|đúng;sai;sai;sai|giải thích|lưu ý|ghi nhớ
 * Đoạn văn hoặc hội thoại gắn vào câu ngay sau nó. Đáp án đúng ghi đầu tiên; app tự xáo.
 */
export function parseBjtText(text) {
  const topics = [];
  let context = [];
  let listening = false;
  for (const [i, line] of text.split(/\r?\n/).entries()) {
    if (!line.trim() || line.startsWith('#')) continue;
    if (line.startsWith('>') || line.startsWith('~')) {
      const kind = line.startsWith('~');
      if (context.length && kind !== listening) throw new Error(`dòng ${i + 1}: trộn đoạn văn với hội thoại`);
      listening = kind;
      context.push(line.slice(1).trim());
      continue;
    }
    const f = line.split('|').map((s) => s.trim());
    if (f[0] === '@topic') {
      if (context.length) throw new Error(`dòng ${i + 1}: đoạn văn chưa có câu hỏi`);
      topics.push({ key: f[1], name: f[2], structure: f[3], questions: [] });
      continue;
    }
    if (f.length !== 6 || !/^\d+$/.test(f[0]) || !topics.length) throw new Error(`dòng ${i + 1} sai định dạng`);
    const [number, prompt, options, explanation, note, structure] = f;
    const topic = topics[topics.length - 1];
    topic.questions.push({
      key: `${topic.key}-${number.padStart(2, '0')}`,
      ...(context.length ? { context: context.join('\n') } : {}),
      ...(listening ? { listening: true } : {}),
      prompt,
      options: options.split(';').map((s) => s.trim()),
      explanation,
      note,
      structure,
    });
    context = [];
    listening = false;
  }
  if (context.length) throw new Error('đoạn văn cuối file chưa có câu hỏi');
  return topics;
}

export function checkBjtQuestion(q) {
  const errors = [];
  const where = q.id;
  if (!Array.isArray(q.options) || q.options.length !== 4 || q.options.some((o) => !o?.trim())) {
    errors.push(`${where}: cần đúng 4 đáp án`);
  } else if (new Set(q.options.map((o) => plain(o).trim())).size !== 4) {
    errors.push(`${where}: đáp án trùng`);
  }
  if (blanks(`${q.context ?? ''} ${q.prompt ?? ''}`) > 1) errors.push(`${where}: nhiều hơn một chỗ trống`);
  if (!VIETNAMESE.test((q.explanation ?? '').normalize('NFC'))) errors.push(`${where}: giải thích phải bằng tiếng Việt`);
  for (const key of ['prompt', 'note', 'structure']) if (!q[key]?.trim()) errors.push(`${where}: thiếu ${key}`);
  if (q.listening && !/[：:]/.test(q.context ?? '')) errors.push(`${where}: hội thoại cần tên người nói`);
  // Chữ Nhật trong câu, đáp án và đoạn văn phải có furigana; giải thích và ghi chú chỉ cần đúng cú pháp.
  for (const text of [q.prompt, q.context ?? '', ...(q.options ?? [])]) {
    furiganaErrors(text).forEach((e) => errors.push(`${where}: ${e}`));
  }
  for (const text of [q.explanation, q.note, q.structure]) {
    if (/[{}]/.test((text ?? '').replace(FURIGANA, ' '))) errors.push(`${where}: dấu { } sai cú pháp`);
  }
  return errors;
}

/**
 * Thuật ngữ Logistics (tiếng Anh, nghĩa Việt), mỗi dòng 10 trường:
 *   thuật ngữ|từ loại|nghĩa Việt|nghĩa Anh|đi kèm (;)|đồng nghĩa, viết tắt (;)|ví dụ 1|dịch 1|ví dụ 2|dịch 2
 * Thuật ngữ có thể nhiều chữ hoặc viết tắt (bill of lading, FOB); đồng nghĩa có thể để trống.
 */
export function parseLogiLine(line) {
  const f = line.split('|').map((s) => s.trim());
  if (f.length !== 10) throw new Error(`cần 10 trường, có ${f.length}`);
  const [word, pos, meaningVi, meaningEn, collocations, synonyms, ex1, tr1, ex2, tr2] = f;
  return {
    id: `l:${word.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '')}`, word, pos, meaningVi, meaningEn,
    collocations: list(collocations), synonyms: list(synonyms), wordFamily: [],
    examples: [parseExample(ex1, tr1), parseExample(ex2, tr2)],
  };
}

const LOGI_IRREGULAR = { 'lead time': ['lead times'], bear: ['bore', 'borne'] };

export function checkLogiWord(w) {
  const errors = [];
  common(w, errors);
  if (!['n', 'v', 'adj'].includes(w.pos)) errors.push(`từ loại lạ: ${w.pos}`);
  if (w.id === 'l:') errors.push('ID rỗng');
  if (new Set(w.synonyms).size !== w.synonyms.length) errors.push('đồng nghĩa bị lặp');
  if (w.synonyms.some((s) => s.toLowerCase() === w.word.toLowerCase())) errors.push('đồng nghĩa trùng chính từ đó');
  if (!w.collocations.length) errors.push('thiếu từ đi kèm');
  // Thuật ngữ nhiều chữ: so phần đầu (bỏ đuôi e/y của chữ cuối) để chấp nhận dạng số nhiều, chia động từ.
  const base = w.word.toLowerCase().replace(/(e|y)$/, '');
  for (const e of w.examples) {
    const target = e.target.toLowerCase();
    if (!target.startsWith(base) && !(LOGI_IRREGULAR[w.word] ?? []).includes(target)) {
      errors.push(`ví dụ không chứa từ: "${e.target}"`);
    }
    if (/[{}]/.test(e.text)) errors.push('ví dụ tiếng Anh không dùng { }');
    if (!VIETNAMESE.test(e.translation.normalize('NFC'))) errors.push('bản dịch phải là tiếng Việt');
  }
  if (!VIETNAMESE.test(w.meaningVi.normalize('NFC')) && !/^[A-Za-z0-9 ,/()-]+$/.test(w.meaningVi)) errors.push('nghĩa Việt lạ');
  return errors;
}

/** Câu luyện Logistics: cùng định dạng file với câu BJT (parseBjtText), không có furigana. */
export function checkLogiQuestion(q) {
  const errors = [];
  const where = q.id;
  if (!Array.isArray(q.options) || q.options.length !== 4 || q.options.some((o) => !o?.trim())) {
    errors.push(`${where}: cần đúng 4 đáp án`);
  } else if (new Set(q.options.map((o) => o.trim().toLowerCase())).size !== 4) {
    errors.push(`${where}: đáp án trùng`);
  }
  if (blanks(`${q.context ?? ''} ${q.prompt ?? ''}`) > 1) errors.push(`${where}: nhiều hơn một chỗ trống`);
  if (!VIETNAMESE.test((q.explanation ?? '').normalize('NFC'))) errors.push(`${where}: giải thích phải bằng tiếng Việt`);
  for (const key of ['prompt', 'note', 'structure']) if (!q[key]?.trim()) errors.push(`${where}: thiếu ${key}`);
  if (q.listening) errors.push(`${where}: khu Logistics không có câu nghe`);
  for (const text of [q.prompt, q.context ?? '', ...(q.options ?? []), q.explanation, q.note, q.structure]) {
    if (/[{}]/.test(text ?? '')) errors.push(`${where}: không dùng dấu { }`);
  }
  return errors;
}
