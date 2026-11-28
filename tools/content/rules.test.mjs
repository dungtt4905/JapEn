// Dữ liệu CHỈ dùng cho test.
import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  checkEnWord, checkJaWord, furiganaErrors, parseEnLine, parseJaLine, plain, reading, validId,
} from './rules.mjs';

const ja = '積む|つむ|v|TÍCH|chất|to pile|荷物{にもつ}を【積{つ}んだ】。|a|経験{けいけん}を【積{つ}む】。|b';
const en = 'comply|v|tuân thủ|obey|comply with|conform|compliance (n)|They 【complied】.|a|We 【comply】.|b';
const has = (errors, text) => assert.ok(errors.some((e) => e.includes(text)), `${errors}`);

test('mục đúng không có lỗi, kể cả dạng chia', () => {
  assert.deepEqual(checkJaWord(parseJaLine(ja)), []);
  assert.deepEqual(checkEnWord(parseEnLine(en)), []);
});

test('thiếu trường hoặc thiếu 【】', () => {
  assert.throws(() => parseJaLine('a|b'));
  assert.throws(() => parseJaLine(ja.replace(/[【】]/g, '')));
  has(checkJaWord(parseJaLine(ja.replace('|chất|', '||'))), 'thiếu meaningVi');
  has(checkEnWord(parseEnLine(en.replace('|conform|', '||'))), 'thiếu synonyms');
});

test('ví dụ không chứa từ', () => {
  has(checkJaWord(parseJaLine(ja.replace('【積{つ}む】', '【読{よ}む】'))), 'không chứa từ');
  has(checkEnWord(parseEnLine(en.replace('【comply】', '【obey】'))), 'không chứa từ');
});

test('cách đọc trong ví dụ phải khớp kana', () => {
  has(checkJaWord(parseJaLine(ja.replace('【積{つ}む】', '【積{せき}む】'))), 'không khớp kana');
});

test('Hán Việt đủ số âm', () => {
  has(checkJaWord(parseJaLine(ja.replace('|TÍCH|', '||'))), 'Hán Việt');
});

test('furigana sai cú pháp', () => {
  assert.deepEqual(furiganaErrors('部屋{へや}の電気{でんき}'), []);
  has(furiganaErrors('部屋の電気{でんき}'), 'chưa có furigana');
  has(furiganaErrors('部屋{へや}の電気{でんき'), 'sai cú pháp');
  has(furiganaErrors('部屋{heya}'), 'không phải hiragana');
  has(furiganaErrors('あ{あ}'), 'sai cú pháp');
});

test('ID không được dính furigana', () => {
  for (const id of ['n:に際して', 'n:に際して#2', 'j:積む:つむ', 'g:topic:tense']) {
    assert.equal(validId(id), true, id);
  }
  assert.equal(validId('n:に際{さい}して'), false);
});

test('bỏ furigana và lấy cách đọc', () => {
  assert.equal(plain('引{ひ}っ掛{か}かる'), '引っ掛かる');
  assert.equal(reading('引{ひ}っ掛{か}かる'), 'ひっかかる');
});
