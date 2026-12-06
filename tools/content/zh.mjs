// Công cụ cho khu tiếng Trung: kiểm tra pinyin, tự gắn pinyin lên chữ Hán và kiểm tra từ vựng, câu hỏi.
// Nội dung nguồn viết bằng chữ Hán thuần; pinyin lấy từ bảng từ (lexicon) nên mỗi chữ chỉ có một nguồn đúng.
// Test: node --test tools/content/

const MARKED = {
  ā: ['a', 1], á: ['a', 2], ǎ: ['a', 3], à: ['a', 4],
  ē: ['e', 1], é: ['e', 2], ě: ['e', 3], è: ['e', 4],
  ī: ['i', 1], í: ['i', 2], ǐ: ['i', 3], ì: ['i', 4],
  ō: ['o', 1], ó: ['o', 2], ǒ: ['o', 3], ò: ['o', 4],
  ū: ['u', 1], ú: ['u', 2], ǔ: ['u', 3], ù: ['u', 4],
  ǖ: ['ü', 1], ǘ: ['ü', 2], ǚ: ['ü', 3], ǜ: ['ü', 4],
};

/** Mọi âm tiết không dấu của tiếng Phổ thông (kèm r của âm cuối儿 xử lý riêng). */
const SYLLABLES = new Set(`
a ai an ang ao
ba bai ban bang bao bei ben beng bi bian biao bie bin bing bo bu
ca cai can cang cao ce cen ceng ci cong cou cu cuan cui cun cuo
cha chai chan chang chao che chen cheng chi chong chou chu chua chuai chuan chuang chui chun chuo
da dai dan dang dao de dei den deng di dia dian diao die ding diu dong dou du duan dui dun duo
e ei en eng er
fa fan fang fei fen feng fo fou fu
ga gai gan gang gao ge gei gen geng gong gou gu gua guai guan guang gui gun guo
ha hai han hang hao he hei hen heng hong hou hu hua huai huan huang hui hun huo
ji jia jian jiang jiao jie jin jing jiong jiu ju juan jue jun
ka kai kan kang kao ke kei ken keng kong kou ku kua kuai kuan kuang kui kun kuo
la lai lan lang lao le lei leng li lia lian liang liao lie lin ling liu lo long lou lu luan lun luo lü lüe
ma mai man mang mao me mei men meng mi mian miao mie min ming miu mo mou mu
na nai nan nang nao ne nei nen neng ni nian niang niao nie nin ning niu nong nou nu nuan nuo nü nüe
o ou
pa pai pan pang pao pei pen peng pi pian piao pie pin ping po pou pu
qi qia qian qiang qiao qie qin qing qiong qiu qu quan que qun
ran rang rao re ren reng ri rong rou ru ruan rui run ruo
sa sai san sang sao se sen seng si song sou su suan sui sun suo
sha shai shan shang shao she shei shen sheng shi shou shu shua shuai shuan shuang shui shun shuo
ta tai tan tang tao te teng ti tian tiao tie ting tong tou tu tuan tui tun tuo
wa wai wan wang wei wen weng wo wu
xi xia xian xiang xiao xie xin xing xiong xiu xu xuan xue xun
ya yan yang yao ye yi yin ying yo yong you yu yuan yue yun
za zai zan zang zao ze zei zen zeng zi zong zou zu zuan zui zun zuo
zha zhai zhan zhang zhao zhe zhei zhen zheng zhi zhong zhou zhu zhua zhuai zhuan zhuang zhui zhun zhuo
`.split(/\s+/).filter(Boolean));

export const HAN = /[㐀-鿿々]/;
export const HAN_RUN = /[㐀-鿿々]+/g;
const ANNOTATED = /([㐀-鿿々]+)\{([^{}]*)\}/g;
const KANA = /[぀-ヿ]/;

/** Chữ phồn thể hoặc kiểu chữ Nhật hay lẫn vào; HSK dùng chữ giản thể. */
const NOT_SIMPLIFIED = new Set([...'這說學們個來國會後對時點還沒開買賣認識謝話讀寫語們從為麼麽覺樂愛電腦飛機館鐘兒歲號體圖書書認請問見師鐘錢裡裏邊車門東長間關熱']);

/** Bỏ dấu thanh, giữ ü. */
export const bare = (text) => [...text].map((c) => MARKED[c]?.[0] ?? c).join('');

/** Thanh (1–4) của chữ cái có dấu; 0 nếu không có dấu. */
export const toneOfChar = (c) => MARKED[c]?.[1] ?? 0;

/** Vị trí đặt dấu trong một âm tiết không dấu: a hoặc e; "ou" ở o; còn lại nguyên âm cuối. -1 nếu không có nguyên âm. */
export function markIndex(syllable) {
  const s = syllable.toLowerCase();
  const ae = [...s].findIndex((c) => c === 'a' || c === 'e');
  if (ae >= 0) return ae;
  if (s.includes('ou')) return s.indexOf('ou');
  for (let i = s.length - 1; i >= 0; i--) if ('iouü'.includes(s[i])) return i;
  return -1;
}

/** Mọi cách cắt chuỗi không dấu thành âm tiết hợp lệ; mỗi cách là danh sách [bắt đầu, độ dài]. */
function* splits(lower, from = 0) {
  if (from === lower.length) {
    yield [];
    return;
  }
  for (let len = Math.min(6, lower.length - from); len >= 1; len--) {
    const piece = lower.slice(from, from + len);
    // r đứng cuối là âm cuối 儿 (nǎr, zhèr), tính như một chữ.
    const ok = SYLLABLES.has(piece) || (piece === 'r' && from + len === lower.length && from > 0);
    if (!ok) continue;
    for (const rest of splits(lower, from + len)) yield [[from, len], ...rest];
  }
}

/**
 * Kiểm tra pinyin của một từ [hanziCount] chữ: ký tự hợp lệ, cắt được thành đúng số âm tiết, mỗi âm tiết có tối đa
 * một dấu và dấu nằm đúng nguyên âm. Trả về danh sách lỗi (rỗng nếu đúng).
 */
export function pinyinErrors(pinyin, hanziCount) {
  if (!pinyin) return ['thiếu pinyin'];
  if (!/^[A-Za-zāáǎàēéěèīíǐìōóǒòūúǔùǖǘǚǜü' ·]+$/.test(pinyin)) return [`pinyin có ký tự lạ: ${pinyin}`];
  if (/[A-Z]/.test(pinyin.slice(1))) return [`chỉ viết hoa chữ đầu: ${pinyin}`];
  const pieces = pinyin.split(/['·\s]+/).filter(Boolean);
  // Mỗi mảnh (tách bởi dấu nháy hay cách) tối thiểu một âm tiết; tổng phải bằng số chữ.
  let totals = new Set([0]);
  for (const piece of pieces) {
    const lower = piece.toLowerCase();
    const plain = bare(lower);
    const counts = new Set();
    for (const cut of splits(plain)) {
      const marksOk = cut.every(([start, len]) => {
        const syllable = lower.slice(start, start + len);
        const marked = [...syllable].map((c, i) => (toneOfChar(c) ? i : -1)).filter((i) => i >= 0);
        if (marked.length === 0) return true;
        return marked.length === 1 && marked[0] === markIndex(bare(syllable));
      });
      if (marksOk) counts.add(cut.length);
    }
    if (!counts.size) return [`pinyin sai (âm tiết hoặc vị trí dấu thanh): ${pinyin}`];
    totals = new Set([...totals].flatMap((t) => [...counts].map((c) => t + c)));
  }
  if (!totals.has(hanziCount)) return [`pinyin "${pinyin}" không khớp ${hanziCount} chữ`];
  return [];
}

/** Thanh của âm tiết đầu trong pinyin (0 là thanh nhẹ). */
export function firstTone(pinyin) {
  const first = pinyin.split(/['·\s]+/)[0].toLowerCase();
  // Âm tiết đầu kết thúc ở nguyên âm có dấu đầu tiên hoặc trước âm tiết kế; dùng dấu đầu tiên xuất hiện.
  for (const c of first) if (toneOfChar(c)) return toneOfChar(c);
  return 0;
}

// ---------- Bảng từ và gắn pinyin ----------

/** Đọc `từ<TAB>pinyin` mỗi dòng; dòng bắt đầu bằng # là chú thích. */
export function parseLexicon(text, where, errors) {
  const map = new Map();
  text.split(/\r?\n/).forEach((line, i) => {
    if (!line.trim() || line.startsWith('#')) return;
    const [word, pinyin] = line.split('\t').map((s) => s.trim());
    if (!word || !pinyin) {
      errors.push(`${where}:${i + 1}: cần "từ<TAB>pinyin"`);
      return;
    }
    const chars = [...word];
    if (!chars.every((c) => HAN.test(c))) errors.push(`${where}:${i + 1} ${word}: chỉ nhận chữ Hán`);
    pinyinErrors(pinyin, chars.length).forEach((e) => errors.push(`${where}:${i + 1} ${word}: ${e}`));
    if (map.has(word) && map.get(word) !== pinyin) errors.push(`${where}:${i + 1} ${word}: hai cách đọc ${map.get(word)} và ${pinyin}`);
    map.set(word, pinyin);
  });
  return map;
}

const TIME_LIKE_BEFORE_ONE = '第十二三四五六七八九零百千万期';

/**
 * Tạo hàm gắn pinyin. Chữ Hán đã có {pinyin} giữ nguyên. Còn lại cắt theo từ dài nhất có trong [lexicon].
 * Biến điệu theo cách ghi của sách giáo trình: 不 trước thanh 4 đọc bú; 一 trước thanh 4 là yí, trước thanh 1-3 là yì,
 * đứng cuối hoặc làm số thứ tự thì yī. Hai thanh 3 liền nhau vẫn ghi nguyên (nǐ hǎo). Cần ngoại lệ thì ghi tay 一{yī}.
 */
export function makeAnnotator(lexicon, onUnknown) {
  const maxLen = Math.max(1, ...[...lexicon.keys()].map((w) => [...w].length));

  function annotateRun(run) {
    const chars = [...run];
    const tokens = [];
    for (let i = 0; i < chars.length;) {
      let found = null;
      for (let len = Math.min(maxLen, chars.length - i); len >= 1; len--) {
        const word = chars.slice(i, i + len).join('');
        if (lexicon.has(word)) {
          found = word;
          break;
        }
      }
      if (!found) {
        onUnknown(chars[i]);
        tokens.push({ word: chars[i], pinyin: null });
        i++;
      } else {
        tokens.push({ word: found, pinyin: lexicon.get(found) });
        i += [...found].length;
      }
    }
    tokens.forEach((t, i) => {
      const next = tokens[i + 1];
      const nextTone = next?.pinyin ? firstTone(next.pinyin) : null;
      if (t.word === '不' && nextTone === 4) t.pinyin = 'bú';
      if (t.word === '一') {
        const before = tokens[i - 1]?.word.slice(-1) ?? '';
        const nextWord = next?.word ?? '';
        const keep = !next || (before !== '' && TIME_LIKE_BEFORE_ONE.includes(before)) || '月号日楼'.includes(nextWord[0]) ||
          (nextWord === '点' && tokens[i + 2]?.word !== '儿');
        if (keep) t.pinyin = 'yī';
        else t.pinyin = nextTone === 4 ? 'yí' : 'yì';
      }
    });
    return tokens.map((t) => (t.pinyin ? `${t.word}{${t.pinyin}}` : t.word)).join('');
  }

  /** Gắn pinyin cho mọi chữ Hán chưa có pinyin trong [text]. */
  return function annotate(text) {
    let out = '';
    let last = 0;
    const plainPart = (s) => s.replace(HAN_RUN, (run) => annotateRun(run));
    for (const m of text.matchAll(ANNOTATED)) {
      out += plainPart(text.slice(last, m.index)) + m[0];
      last = m.index + m[0].length;
    }
    return out + plainPart(text.slice(last));
  };
}

/**
 * Gắn pinyin cho câu có đoạn 【đích】: gắn cho cả câu (để biến điệu đúng theo ngữ cảnh) rồi cắt đoạn đích ra.
 * Trả về { text, target } hoặc { error } khi đoạn đích cắt ngang một từ.
 */
export function annotateMarked(raw, annotate) {
  const m = raw.match(/^([^【】]*)【([^【】]*)】([^【】]*)$/);
  if (!m) return { error: `ví dụ phải có đúng một đoạn 【】: ${raw}` };
  const text = annotate(m[1] + m[2] + m[3]);
  const start = m[1].length;
  const end = start + m[2].length;
  let at = 0;
  let target = '';
  for (const unit of text.matchAll(/([㐀-鿿々]+)\{[^{}]*\}|[^]/g)) {
    const length = unit[1] ? unit[1].length : 1;
    const inside = at >= start && at + length <= end;
    const overlaps = at < end && at + length > start;
    if (overlaps && !inside) {
      // Đoạn đích cắt ngang từ ghép (vd 今【年】): gắn pinyin riêng từng phần.
      const t = annotate(m[2]);
      return { text: annotate(m[1]) + t + annotate(m[3]), target: t };
    }
    if (inside) target += unit[0];
    at += length;
  }
  return { text, target };
}

/** Bỏ pinyin, giữ chữ. */
export const stripPinyin = (text) => text.replace(ANNOTATED, '$1');
/** Chỉ lấy pinyin của các chữ có chú thích. */
export const pinyinOnly = (text) => [...text.matchAll(ANNOTATED)].map((m) => m[2]).join('');

/** Chữ Hán chưa có pinyin, hoặc cú pháp { } sai, trong một đoạn đã gắn pinyin. */
export function annotationErrors(text) {
  const errors = [];
  for (const m of text.matchAll(ANNOTATED)) {
    pinyinErrors(m[2], [...m[1]].length).forEach((e) => errors.push(`${m[1]}: ${e}`));
  }
  const rest = text.replace(ANNOTATED, ' ');
  if (/[{}]/.test(rest)) errors.push(`dấu { } sai cú pháp: ${text}`);
  const bareHan = rest.match(HAN_RUN);
  if (bareHan) errors.push(`chữ Hán chưa có pinyin: ${bareHan.join(', ')}`);
  if (KANA.test(text)) errors.push(`có kana (chữ Nhật): ${text}`);
  for (const c of text) if (NOT_SIMPLIFIED.has(c)) errors.push(`chữ phồn thể hoặc chữ Nhật: ${c}`);
  return errors;
}

// ---------- Từ vựng ----------

const ZH_POS = ['n', 'v', 'adj', 'adv', 'pron', 'num', 'mw', 'part', 'prep', 'conj', 'intj'];
/** Từ loại ít từ gộp thành một nhóm để câu trắc nghiệm luôn đủ đáp án nhiễu cùng nhóm. */
export const posGroup = (pos) => (['part', 'prep', 'conj', 'intj'].includes(pos) ? 'func' : pos);

function parseExample(marked, translation) {
  const matches = [...marked.matchAll(/【([^【】]*)】/g)];
  if (matches.length !== 1 || (marked.match(/[【】]/g) ?? []).length !== 2) {
    throw new Error(`ví dụ phải có đúng một đoạn 【】: ${marked}`);
  }
  return { raw: marked, translation: translation.trim() };
}

/**
 * Từ HSK, mỗi dòng 10 trường (cùng định dạng từ BJT):
 *   chữ Hán|pinyin|từ loại|Hán Việt|nghĩa Việt|nghĩa Anh|ví dụ 1|dịch 1|ví dụ 2|dịch 2   (【】 đánh dấu đoạn chứa từ)
 * Ví dụ viết chữ Hán thuần; pinyin được gắn khi đóng gói.
 */
export function parseZhLine(line) {
  const f = line.split('|').map((s) => s.trim());
  if (f.length !== 10 && f.length !== 8) throw new Error(`cần 10 trường (hoặc 8 nếu chỉ có một ví dụ), có ${f.length}`);
  const [word, kana, pos, hanViet, meaningVi, meaningEn, ex1, tr1, ex2, tr2] = f;
  return {
    id: `z:${word}:${kana.replace(/\s+/g, '')}`, word, kana, pos, ...(hanViet ? { hanViet } : {}), meaningVi, meaningEn,
    examples: ex2 ? [parseExample(ex1, tr1), parseExample(ex2, tr2)] : [parseExample(ex1, tr1)],
  };
}

const VIETNAMESE = /[àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđ]/i;

/** Gắn pinyin vào ví dụ và kiểm tra từ; trả về từ hoàn chỉnh (examples có text, translation, target) và lỗi, cảnh báo. */
export function finishZhWord(w, annotate) {
  const errors = [];
  const warnings = [];
  for (const key of ['word', 'kana', 'pos', 'meaningVi', 'meaningEn']) if (!w[key]) errors.push(`thiếu ${key}`);
  if (!ZH_POS.includes(w.pos)) errors.push(`từ loại lạ: ${w.pos}`);
  const hanzi = [...w.word];
  if (!hanzi.every((c) => HAN.test(c))) errors.push('từ chỉ gồm chữ Hán');
  pinyinErrors(w.kana, hanzi.length).forEach((e) => errors.push(e));
  const syllables = (w.hanViet ?? '').split(/\s+/).filter(Boolean).length;
  if (!w.hanViet) errors.push('thiếu Hán Việt');
  else if (syllables !== hanzi.length) errors.push(`Hán Việt có ${syllables} âm nhưng từ có ${hanzi.length} chữ`);
  if (w.hanViet && w.hanViet !== w.hanViet.toLocaleUpperCase('vi')) errors.push('Hán Việt phải viết hoa');
  if (!VIETNAMESE.test(w.meaningVi.normalize('NFC')) && !/^[A-Za-z0-9 ,/()-]+$/.test(w.meaningVi)) errors.push('nghĩa Việt lạ');
  const examples = w.examples.map((e) => {
    const marked = annotateMarked(e.raw, annotate);
    if (marked.error) {
      errors.push(marked.error);
      return { text: '', translation: e.translation, target: '' };
    }
    const { text, target } = marked;
    annotationErrors(text).forEach((m) => errors.push(`ví dụ: ${m}`));
    if (!stripPinyin(target).includes(w.word)) errors.push(`ví dụ không chứa từ: "${stripPinyin(target)}"`);
    // Cách đọc của từ trong ví dụ phải trùng pinyin của từ; khác thanh do biến điệu (不, 一) chỉ là cảnh báo.
    const spoken = pinyinOnly(target);
    const norm = (s) => s.toLowerCase().replace(/['·\s]/g, '');
    if (!bare(norm(spoken)).includes(bare(norm(w.kana)))) {
      errors.push(`cách đọc "${spoken}" không khớp pinyin ${w.kana}`);
    } else if (!norm(spoken).includes(norm(w.kana))) {
      warnings.push(`${w.id}: ví dụ đọc "${spoken}", từ ghi "${w.kana}" (biến điệu hoặc nhầm thanh?)`);
    }
    return { text, translation: e.translation, target };
  });
  if (examples.some((e) => !e.translation || !VIETNAMESE.test(e.translation.normalize('NFC')))) errors.push('bản dịch phải là tiếng Việt');
  return { word: { id: w.id, word: w.word, kana: w.kana, pos: w.pos, ...(w.hanViet ? { hanViet: w.hanViet } : {}), meaningVi: w.meaningVi, meaningEn: w.meaningEn, examples }, errors, warnings };
}

// ---------- Câu hỏi ----------

const blanks = (text) => (text.match(/_{3,}|＿{3,}/g) ?? []).length;

/** Câu luyện tiếng Trung đã gắn pinyin (cùng định dạng câu BJT). */
export function checkZhQuestion(q) {
  const errors = [];
  const where = q.id;
  if (!Array.isArray(q.options) || q.options.length !== 4 || q.options.some((o) => !o?.trim())) {
    errors.push(`${where}: cần đúng 4 đáp án`);
  } else if (new Set(q.options.map((o) => stripPinyin(o).trim().toLowerCase())).size !== 4) {
    errors.push(`${where}: đáp án trùng`);
  }
  if (blanks(`${q.context ?? ''} ${q.prompt ?? ''}`) > 1) errors.push(`${where}: nhiều hơn một chỗ trống`);
  if (!VIETNAMESE.test((q.explanation ?? '').normalize('NFC'))) errors.push(`${where}: giải thích phải bằng tiếng Việt`);
  for (const key of ['prompt', 'note', 'structure']) if (!q[key]?.trim()) errors.push(`${where}: thiếu ${key}`);
  if (q.listening && !/[：:]/.test(q.context ?? '')) errors.push(`${where}: hội thoại cần tên người nói`);
  for (const text of [q.prompt, q.context ?? '', ...(q.options ?? []), q.explanation, q.note, q.structure]) {
    annotationErrors(text ?? '').forEach((e) => errors.push(`${where}: ${e}`));
  }
  return errors;
}

/** Từ khóa JSON không gắn pinyin: mã, tiêu đề và chú thích vẽ bằng chữ thường, chữ đưa cho bộ đọc. */
const PLAIN_KEYS = new Set(['id', 'topicId', 'type', 'title', 'caption', 'say', 'kind', 'tag']);
/** Khối hình vẽ bằng chữ thường (không có pinyin phía trên chữ). */
const PLAIN_BLOCKS = new Set(['timeline', 'bars', 'parts', 'places', 'transform']);

/** Gắn pinyin cho mọi chuỗi có chữ Hán trong sổ tay, trừ khóa và khối hình vẽ ở trên. */
export function annotateGuide(node, annotate, key = '', plain = false) {
  if (typeof node === 'string') return plain || PLAIN_KEYS.has(key) ? node : annotate(node);
  if (Array.isArray(node)) return node.map((x) => annotateGuide(x, annotate, key, plain));
  if (node && typeof node === 'object') {
    const skip = plain || PLAIN_BLOCKS.has(node.type);
    return Object.fromEntries(Object.entries(node).map(([k, v]) => [k, annotateGuide(v, annotate, k, skip)]));
  }
  return node;
}
