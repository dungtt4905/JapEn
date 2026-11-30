// Chuyển hai file Excel N1 thành content-src/ja/n1-words.json và n1-grammar.json, gắn furigana bằng kuromoji.
// Dùng: node tools/content/prepare-n1.mjs <thư mục chứa node_modules/kuromoji> [thư mục ghi báo cáo]
// Cài công cụ ở ngoài dự án: npm install kuromoji@0.1.2 --prefix <thư mục>
import { readFileSync, writeFileSync } from 'node:fs';
import { createRequire } from 'node:module';
import { resolve } from 'node:path';
import { FIXES } from './n1-fixes.mjs';
import { annotate, hira, KANJI, plain, spoken } from './n1-text.mjs';
import { readXlsx } from './xlsx.mjs';

const [toolDir, reportDir] = process.argv.slice(2);
if (!toolDir) throw new Error('cần đường dẫn thư mục đã cài kuromoji');
const kuromoji = createRequire(`${resolve(toolDir)}/package.json`)('kuromoji');
const tokenizer = await new Promise((done, fail) => kuromoji
  .builder({ dicPath: `${resolve(toolDir)}/node_modules/kuromoji/dict` })
  .build((e, t) => (e ? fail(e) : done(t))));

const table = (sheet) => {
  const [head, ...rows] = sheet.rows;
  return rows.map((r) => ({ n: r.n, ...Object.fromEntries(head.cells.map((h, i) => [h, r.cells[i] ?? ''])) }));
};
const log = { skipped: [], noTarget: [], unknown: [], reading: [], segments: new Map() };

/** Sửa cách đọc đã rà: [dòng hoặc '*', đoạn sai, đoạn đúng]. */
const fix = (where, text) => FIXES.reduce(
  (t, [at, wrong, right]) => (at === '*' || at === where ? t.replaceAll(wrong, right) : t), text);

/** Mỗi từ của câu: { surface, ruby, basic, pos, sub }. */
function tokenize(text) {
  return tokenizer.tokenize(text).map((t) => {
    const surface = t.surface_form;
    let ruby = surface;
    if (KANJI.test(surface)) {
      const reading = t.reading && t.reading !== '*' ? hira(t.reading) : null;
      const made = reading && annotate(surface, reading);
      if (made) ruby = made.ruby;
      else log.unknown.push(`${surface} :: ${text}`);
    }
    return { surface, ruby, basic: t.basic_form, pos: t.pos, sub: t.pos_detail_1 };
  });
}

// ---------- Từ vựng ----------

const POS = {
  'Danh từ': 'n', 'Cụm danh từ': 'n', 'Động từ': 'v', 'Động từ する': 'v', 'Cụm động từ': 'v',
  'Tính từ đuôi な': 'adj-na', 'Tính từ đuôi い': 'adj-i', 'Phó từ': 'adv', 'Cụm từ': 'cụm từ',
  'Liên từ': 'liên từ', 'Tiền tố': 'tiền tố',
};
const wordPos = (raw, word) => {
  const parts = raw.split(',').map((p) => p.trim());
  const first = parts.find((p) => p === 'Động từ する' || p === 'động từ する') && word.endsWith('する') ? 'Động từ' : parts[0];
  const pos = POS[first];
  if (!pos) throw new Error(`từ loại lạ: ${raw}`);
  return pos;
};

/** Bỏ ký hiệu ghi chú của file nguồn: (が), が/を, スル, +「名詞」, biến thể sau dấu /. */
const tidy = (s) => s
  .split('\n')[0]
  .replace(/スル/g, 'する')
  .replace(/（[^（）]*）|\([^()]*\)/g, '')
  .replace(/\{([^{}\/]*)\/[^{}]*\}/g, '$1')
  .replace(/。。。/g, '～')
  .replace(/「[^」]*」|danh động từ|(?<=[+＋])(年月日|名詞|形容詞|動詞)([\/／](名詞|形容詞|動詞))?/g, '～')
  .replace(/(どうめいし|どうし|けいようし|めいし|すうち|ねんがっぴ)(?=$|[+＋／\/])|(?<=^|[+＋])(どうし|めいし)(?=[+＋])/g, '～')
  .replace(/～([\/／]～)+/g, '～')
  .replace(/[+＋]\s*N(?![A-Za-z])/g, '')
  .replace(/N(?=[+＋])/g, '～')
  .replace(/[①-⑳+＋]/g, '')
  .replace(/\s+/g, '')
  .replace(/^(が\/を|[がを](?=[㐀-鿿々ァ-ヶA-Z]))/, '')
  .split(/[\/／]/)[0];

/** Cột Cách đọc hay chỉ ghi phần kanji: bù phần kana đứng trước và sau của từ. */
function pad(word, reading) {
  const runs = [...word.matchAll(/[㐀-鿿々]+/g)];
  if (!reading || !runs.length) return [reading];
  const lead = hira(word.slice(0, runs[0].index));
  const tail = hira(word.slice(runs.at(-1).index + runs.at(-1)[0].length));
  const base = hira(reading);
  const out = [base];
  if (lead && !base.startsWith(lead)) {
    // Cột Cách đọc có thể đã ghi một phần đoạn kana đứng trước.
    let k = lead.length - 1;
    while (k > 0 && !base.startsWith(lead.slice(k))) k--;
    out.push((k > 0 ? lead.slice(0, k) : lead) + base);
  }
  if (tail) out.push(...out.filter((r) => !r.endsWith(tail)).map((r) => r + tail));
  // Thử bản đã bù đầy đủ trước.
  return out.reverse();
}

/** Trả về { word, kana } khớp nhau để app ghép được furigana. */
function headword(row) {
  let word = tidy(row['Từ']);
  let reading = tidy(row['Cách đọc']);
  // Ví dụ 是正 ghi cách đọc là ぜせいする: từ thật là động từ する.
  if (/[㐀-鿿々]$/.test(word) && reading.endsWith('する')) word += 'する';
  if (!KANJI.test(word)) return { word, kana: word };
  if (/[A-Za-z]/.test(reading)) reading = '';
  for (const candidate of pad(word, reading)) {
    const made = candidate && annotate(word, candidate);
    if (made) return { word, kana: spoken(made.ruby) };
  }
  const guess = spoken(tokenize(word).map((t) => t.ruby).join(''));
  log.reading.push(`${row.n} ${row['Từ']} | ${row['Cách đọc']} → ${word} = ${guess}`);
  return { word, kana: guess };
}

const AUXILIARY = (t) => t.pos === '助動詞' || (t.pos === '助詞' && t.sub === '接続助詞')
  || (t.pos === '動詞' && (t.sub === '非自立' || t.sub === '接尾' || t.basic === 'する' || t.basic === 'できる'));

/** Khoảng [từ đầu, từ cuối] của câu chứa từ đang học, kể cả khi bị chia; null nếu không thấy. */
function findTarget(tokens, word, kana, pos) {
  const core = word.split('⇔')[0].split('～').sort((a, b) => b.length - a.length)[0];
  const forms = [core, core.replace(/^[をがにで]/, '')];
  if (pos === 'adj-na') forms.push(...forms.map((f) => f.replace(/な$/, '')));
  if (core.endsWith('する')) forms.push(core.replace(/^[をがにで]/, '').slice(0, -2));
  const inflects = pos === 'v' || pos === 'adj-i' || /(する|[うくぐすつぬぶむる]|い)$/.test(core);
  const extend = (end) => {
    while (inflects && end + 1 < tokens.length && AUXILIARY(tokens[end + 1])) end++;
    return end;
  };
  const starts = [];
  let at = 0;
  for (const t of tokens) { starts.push(at); at += t.surface.length; }
  const text = tokens.map((t) => t.surface).join('');
  const cover = (from, length) => {
    const first = starts.findLastIndex((s) => s <= from);
    const last = starts.findLastIndex((s) => s < from + length);
    return [first, last];
  };

  // 1. So theo dạng từ điển của từ cuối: bắt được động từ, tính từ và cụm từ bị chia.
  for (const form of new Set(forms)) {
    const want = tokenizer.tokenize(form);
    if (!want.length) continue;
    for (let i = 0; i + want.length <= tokens.length; i++) {
      const same = want.every((w, k) => (k < want.length - 1
        ? tokens[i + k].surface === w.surface_form
        : tokens[i + k].basic === w.basic_form && w.basic_form !== '*'));
      if (same) return [i, extend(i + want.length - 1)];
    }
  }
  // 2. Chuỗi nguyên văn.
  for (const form of new Set(forms)) {
    const from = form ? text.indexOf(form) : -1;
    if (from >= 0) {
      const [first, last] = cover(from, form.length);
      return [first, form.endsWith('する') ? extend(last) : last];
    }
  }
  // 3. Phần không đổi khi chia (bỏ đuôi).
  if (inflects) {
    for (const form of new Set(forms)) {
      const stem = form.endsWith('する') ? form.slice(0, -2) : form.slice(0, -1);
      if (stem.length < 2 && !KANJI.test(stem)) continue;
      const from = stem ? text.indexOf(stem) : -1;
      if (from >= 0) {
        const [first, last] = cover(from, stem.length);
        return [first, extend(last)];
      }
    }
  }
  // 4. Câu viết bằng kana còn từ viết bằng kanji (hoặc ngược lại): so theo cách đọc.
  if (!word.includes('⇔')) {
    const base = hira(kana.split('～').sort((a, b) => b.length - a.length)[0]);
    const sounds = (base.endsWith('な') && pos === 'adj-na' ? [base.slice(0, -1)] : [base])
      .concat(inflects ? [base.endsWith('する') ? base.slice(0, -2) : base.slice(0, -1)] : [])
      .filter((x) => x.length >= 2);
    const said = tokens.map((t) => hira(spoken(t.ruby)));
    for (const sound of sounds) {
      for (let i = 0; i < tokens.length; i++) {
        let heard = '';
        for (let j = i; j < tokens.length; j++) {
          heard += said[j];
          if (heard.startsWith(sound)) return [i, extend(j)];
          if (!sound.startsWith(heard)) break;
        }
      }
    }
  }
  return null;
}

/** Từ đang học xuất hiện nguyên dạng thì dùng đúng cách đọc của cột Cách đọc. */
function preferWordReading(tokens, word, kana) {
  if (!KANJI.test(word)) return tokens;
  for (let i = 0; i < tokens.length; i++) {
    let surface = '';
    for (let j = i; j < tokens.length && surface.length < word.length; j++) {
      surface += tokens[j].surface;
      if (surface !== word) continue;
      const current = tokens.slice(i, j + 1);
      if (spoken(current.map((t) => t.ruby).join('')) !== kana) {
        const merged = { ...current.at(-1), surface, ruby: annotate(word, hira(kana)).ruby };
        return [...tokens.slice(0, i), merged, ...tokens.slice(j + 1)];
      }
    }
  }
  return tokens;
}

const n2 = JSON.parse(readFileSync('app/src/main/assets/content/ja/words.json', 'utf8')).items
  .filter((w) => !w.level || w.level === 'N2');
const taken = new Map(n2.map((w) => [w.id, 'N2']));
const words = [];
for (const row of table(readXlsx('content-src/ja/n1-vocab.xlsx')[0])) {
  if (!row['Nghĩa']) { log.skipped.push(`${row.n} không có nghĩa: ${row['Từ']}`); continue; }
  const { word, kana } = headword(row);
  const id = `j:${word}:${kana}`;
  if (taken.has(id)) { log.skipped.push(`${row.n} trùng ${taken.get(id)}: ${word}`); continue; }
  taken.set(id, `dòng ${row.n}`);
  const pos = wordPos(row['Từ loại'], word);
  const tokens = preferWordReading(tokenize(row['Ví dụ']), word, kana);
  const span = findTarget(tokens, word, kana, pos);
  const where = `v${row.n}`;
  const text = fix(where, tokens.map((t) => t.ruby).join(''));
  const target = span ? fix(where, tokens.slice(span[0], span[1] + 1).map((t) => t.ruby).join('')) : '';
  if (!target || !text.includes(target)) log.noTarget.push(`${row.n} ${word} :: ${row['Ví dụ']}`);
  if (plain(text) !== row['Ví dụ']) throw new Error(`${row.n}: furigana làm đổi câu: ${text}`);
  const list = (s) => [...new Set(s.split(/[、;；]/).map((x) => x.trim()).filter(Boolean))];
  words.push({
    id, row: row.n, word, kana, pos,
    ...(row['Hán Việt'] ? { hanViet: row['Hán Việt'] } : {}),
    meaningVi: row['Nghĩa'], meaningEn: row['Nghĩa Anh'],
    synonyms: list(row['Đồng nghĩa']), collocations: list(row['Từ đi kèm']),
    examples: [{ text, translation: row['Dịch ví dụ'], target: text.includes(target) ? target : '' }],
  });
}

// ---------- Ngữ pháp ----------

/** File nguồn hay gắn một cách đọc cho cả cụm lẫn kana, như 受け継{うけつ}: tách về từng cụm kanji. */
function repair(marked) {
  const mixed = /([㐀-鿿々]+[ぁ-ゖ]+(?:[㐀-鿿々]+[ぁ-ゖ]*)*)\{([ぁ-ゖー]+)\}/g;
  // Và trường hợp cách đọc lặp lại phần đã ghi trước: 取{と}り上{とりあ}.
  const repeated = /([㐀-鿿々]+\{([ぁ-ゖー]+)\}([ぁ-ゖ]+)[㐀-鿿々]+\{)([ぁ-ゖー]+)\}/g;
  return marked
    .replace(mixed, (all, base, reading) => {
      // Cụm có thể dính chữ đứng trước (大きく取り上{とりあ}): thử từ từng chữ kanji.
      for (const { index } of base.matchAll(/[㐀-鿿々]+/g)) {
        const made = annotate(base.slice(index), reading);
        if (made) return base.slice(0, index) + made.ruby;
      }
      return all;
    })
    .replace(repeated, (all, head, first, kana, reading) => (
      reading.startsWith(first + kana) && reading.length > first.length + kana.length
        ? `${head}${reading.slice(first.length + kana.length)}}` : all));
}

/** Thêm furigana cho kanji còn thiếu, giữ nguyên phần đã ghi. */
function complete(where, source) {
  const marked = repair(source);
  if (!KANJI.test(marked.replace(/[㐀-鿿々]+\{[^{}]*\}/g, ''))) return fix(where, marked);
  const units = [];
  for (const m of marked.matchAll(/([㐀-鿿々]+)\{([^{}]*)\}|【|】|[\s\S]/g)) {
    if (m[1]) units.push({ base: m[1], reading: m[2] });
    else if (m[0] === '【' || m[0] === '】') units.push({ mark: m[0] });
    else units.push({ base: m[0] });
  }
  const text = units.map((u) => u.base ?? '').join('');
  // Cách đọc tự động theo vị trí bắt đầu của từng cụm kanji.
  const auto = new Map();
  let at = 0;
  for (const token of tokenize(text)) {
    for (const m of token.ruby.matchAll(/([㐀-鿿々]+)\{([^{}]*)\}|[\s\S]/g)) {
      if (m[1]) auto.set(at, { base: m[1], reading: m[2] });
      at += (m[1] ?? m[0]).length;
    }
  }
  let out = '';
  at = 0;
  for (let i = 0; i < units.length; i++) {
    const u = units[i];
    if (u.mark) { out += u.mark; continue; }
    const found = !u.reading && auto.get(at);
    const covered = found && units.slice(i, i + found.base.length);
    if (found && covered.length === found.base.length && covered.every((c) => c.base && !c.reading)
      && covered.map((c) => c.base).join('') === found.base) {
      out += `${found.base}{${found.reading}}`;
      at += found.base.length;
      i += found.base.length - 1;
      continue;
    }
    out += u.reading ? `${u.base}{${u.reading}}` : u.base;
    at += u.base.length;
  }
  if (out !== source) log.segments.set(where + marked, `${where} ${fix(where, out)}`);
  return fix(where, out);
}

/** Mẫu lặp lại như なり…なり có nhiều đoạn 【】: gộp từ dấu mở đầu đến dấu đóng cuối. */
function example(where, marked, translation) {
  const done = complete(where, marked);
  const first = done.indexOf('【');
  const last = done.lastIndexOf('】');
  if (first < 0 || last < first) throw new Error(`${where}: ví dụ thiếu 【】: ${marked}`);
  const bare = (s) => s.replace(/[【】]/g, '');
  return { text: bare(done), translation, target: bare(done.slice(first, last + 1)) };
}

const [patternSheet, questionSheet] = readXlsx('content-src/ja/n1-grammar.xlsx');
const keyOf = (name) => plain(name).replace(/（(復習|強調)[^）]*）/g, '').replace(/[～\s{}#|]/g, '');
const patterns = new Map();
const byName = new Map();
for (const row of table(patternSheet)) {
  const key = keyOf(row['Mẫu']);
  byName.set(row['Mẫu'], key);
  if (patterns.has(key)) { log.skipped.push(`ngữ pháp dòng ${row.n} gộp vào mẫu đã có: ${row['Mẫu']}`); continue; }
  const where = (k) => `p${row.n}.${k}`;
  patterns.set(key, {
    id: `n:n1:${key}`,
    pattern: complete(where('pattern'), row['Mẫu']),
    meaningVi: row['Nghĩa'],
    connection: complete(where('connection'), row['Cách nối']),
    notes: row['Lưu ý'],
    confusables: [1, 2].filter((i) => row[`Dễ nhầm ${i}`]).map((i) => ({
      pattern: complete(where(`c${i}`), row[`Dễ nhầm ${i}`]), difference: row[`Khác nhau ${i}`],
    })),
    examples: [1, 2, 3].filter((i) => row[`Ví dụ ${i}`])
      .map((i) => example(where(`e${i}`), row[`Ví dụ ${i}`], row[`Dịch ${i}`])),
    questions: [],
  });
}
for (const row of table(questionSheet)) {
  const pattern = patterns.get(byName.get(row['Mẫu']));
  if (!pattern) throw new Error(`câu hỏi dòng ${row.n}: không có mẫu ${row['Mẫu']}`);
  const where = (k) => `q${row.n}.${k}`;
  pattern.questions.push({
    id: `${pattern.id}#${pattern.questions.length + 1}`,
    prompt: complete(where('prompt'), row['Câu hỏi']),
    // Đáp án đúng đứng đầu; app tự xáo khi hỏi.
    options: ['Đúng', 'Sai 1', 'Sai 2', 'Sai 3'].map((k) => complete(where(k), row[k])),
    answerIndex: 0,
    explanation: row['Giải thích'],
  });
}

const itemsJson = (items) => `{"items":[\n${items.map((i) => JSON.stringify(i)).join(',\n')}\n]}\n`;
writeFileSync('content-src/ja/n1-words.json', itemsJson(words));
writeFileSync('content-src/ja/n1-grammar.json', itemsJson([...patterns.values()]));
console.log(`Từ N1: ${words.length} · Mẫu N1: ${patterns.size} · Câu hỏi: ${[...patterns.values()].reduce((s, p) => s + p.questions.length, 0)}`);
console.log(`Bỏ qua: ${log.skipped.length} · Không có đoạn đích: ${log.noTarget.length} · Cách đọc đoán: ${log.reading.length} · Không đọc được: ${log.unknown.length} · Ngữ pháp bổ sung furigana: ${log.segments.size}`);
if (reportDir) {
  const write = (name, lines) => writeFileSync(`${reportDir}/${name}.txt`, `${lines.join('\n')}\n`);
  write('skipped', log.skipped);
  write('no-target', log.noTarget);
  write('reading', log.reading);
  write('unknown', log.unknown);
  write('grammar-added', [...log.segments.values()]);
}
