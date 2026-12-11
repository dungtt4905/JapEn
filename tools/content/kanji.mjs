// Đọc các file chiết tự trong content-src/ja/kanji/ thành mục cho assets/content/ja/kanji.json.
// Mỗi dòng: chữ|âm Hán Việt|nghĩa|âm On|mẹo ghi nhớ. Dòng "# trang N" đánh dấu trang của PDF để đối chiếu.
// Nội dung chép nguyên văn tài liệu: không tự sửa chính tả hay nghĩa. Ô âm On ghi "0" nghĩa là không có.
import { readdirSync, readFileSync } from 'node:fs';
import { pathToFileURL } from 'node:url';

const DIR = 'content-src/ja/kanji';

/** Số trang và số chữ của từng tài liệu (đếm theo số hàng ở lề trái trang cuối). */
const SOURCES = [
  { key: 'n3', level: 'N2', pages: 20, total: 390 },
  { key: 'n2', level: 'N2', pages: 32, total: 635 },
  { key: 'n1', level: 'N1', pages: 27, total: 530 },
];
const PER_PAGE = 20;

export function readSource(key, errors) {
  const rows = [];
  let page = 0;
  const files = readdirSync(DIR).filter((f) => new RegExp(`^${key}-\\d+\\.txt$`).test(f)).sort();
  for (const file of files) {
    readFileSync(`${DIR}/${file}`, 'utf8').replace(/^﻿/, '').split(/\r?\n/).forEach((line, i) => {
      const where = `${file}:${i + 1}`;
      const mark = line.match(/^# trang (\d+)$/);
      if (mark) {
        if (Number(mark[1]) !== page + 1) errors.push(`${where}: sau trang ${page} phải là trang ${page + 1}`);
        page = Number(mark[1]);
        return;
      }
      if (!line.trim() || line.startsWith('#')) return;
      const fields = line.split('|').map((f) => f.trim());
      if (fields.length !== 5) {
        errors.push(`${where}: cần đúng 5 trường, có ${fields.length}`);
        return;
      }
      const [kanji, hanViet, meaning, on, mnemonic] = fields;
      if ([...kanji].length !== 1 || !/\p{Script=Han}/u.test(kanji)) errors.push(`${where}: "${kanji}" không phải một chữ Hán`);
      if (!hanViet || hanViet !== hanViet.toUpperCase()) errors.push(`${where} ${kanji}: âm Hán Việt phải viết hoa`);
      if (!meaning) errors.push(`${where} ${kanji}: thiếu nghĩa`);
      if (!/^(0|[゠-ヿ、,・/ ]+)$/.test(on)) errors.push(`${where} ${kanji}: âm On "${on}" không phải katakana`);
      rows.push({ kanji, hanViet, meaning, on: on === '0' ? '' : on, mnemonic, page, where });
    });
  }
  return { rows, pages: page };
}

/** Gộp theo cấp: chữ có hai ô (trong một tài liệu hoặc ở cả N3 và N2) thì giữ vị trí đầu và hiện cả hai mẹo. */
export function buildKanji(errors) {
  const byId = new Map();
  for (const { key, level, pages, total } of SOURCES) {
    const source = readSource(key, errors);
    if (source.pages !== pages) errors.push(`Chiết tự ${key}: có ${source.pages}/${pages} trang`);
    if (source.rows.length !== total) errors.push(`Chiết tự ${key}: có ${source.rows.length}/${total} chữ`);
    for (let page = 1; page <= source.pages; page++) {
      const count = source.rows.filter((r) => r.page === page).length;
      if (page < pages && count !== PER_PAGE) errors.push(`Chiết tự ${key} trang ${page}: ${count} chữ, phải đủ ${PER_PAGE}`);
    }
    for (const row of source.rows) {
      const id = `k:${level}:${row.kanji}`;
      const old = byId.get(id);
      if (!old) {
        byId.set(id, {
          id, kanji: row.kanji, hanViet: row.hanViet, meaning: row.meaning, on: row.on,
          mnemonics: row.mnemonic ? [row.mnemonic] : [], level,
        });
      } else if (row.mnemonic && !old.mnemonics.includes(row.mnemonic)) {
        old.mnemonics.push(row.mnemonic);
      }
    }
  }
  return [...byId.values()];
}

// Chạy riêng để kiểm tra trong lúc chép: node tools/content/kanji.mjs
if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const errors = [];
  const items = buildKanji(errors);
  errors.forEach((e) => console.log(`LỖI ${e}`));
  console.log(`${items.length} chữ · ${errors.length} lỗi`);
}
