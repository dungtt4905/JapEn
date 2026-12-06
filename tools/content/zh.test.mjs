import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  annotateGuide, annotateMarked, annotationErrors, bare, finishZhWord, makeAnnotator, markIndex, parseLexicon, parseZhLine, pinyinErrors,
  pinyinOnly, stripPinyin,
} from './zh.mjs';

test('pinyin hợp lệ', () => {
  const ok = [['xuéshēng', 2], ['nǐ', 1], ['māma', 2], ['nǚ\'ér', 2], ['nǎr', 2], ['Běijīng', 2], ['liú', 1], ['duì', 1], ['lüè', 1], ['bú kèqi', 3]];
  for (const [p, n] of ok) assert.deepEqual(pinyinErrors(p, n), [], p);
});

test('pinyin sai bị bắt', () => {
  assert.notDeepEqual(pinyinErrors('xuesheng', 5), []);
  assert.notDeepEqual(pinyinErrors('xuésheng', 1), [], 'quá nhiều âm tiết');
  assert.notDeepEqual(pinyinErrors('xúeshēng', 2), [], 'dấu đặt sai nguyên âm (xué)');
  assert.notDeepEqual(pinyinErrors('hǎao', 1), [], 'a và o không cùng âm tiết hợp lệ');
  assert.notDeepEqual(pinyinErrors('lìu', 1), [], 'iu đặt dấu ở u: liù');
  assert.notDeepEqual(pinyinErrors('qwe', 1), []);
  assert.notDeepEqual(pinyinErrors('nǐ', 2), [], 'thiếu âm tiết');
});

test('vị trí dấu thanh', () => {
  assert.equal(markIndex('hao'), 1);
  assert.equal(markIndex('liu'), 2);
  assert.equal(markIndex('gui'), 2);
  assert.equal(markIndex('zhou'), 2);
  assert.equal(markIndex('xue'), 2);
  assert.equal(bare('nǚ'), 'nü');
});

const lexicon = parseLexicon([
  '你\tnǐ', '好\thǎo', '学生\txuésheng', '我\twǒ', '是\tshì', '不\tbù', '一\tyī', '个\tgè', '点\tdiǎn', '儿\tr', '起\tqǐ',
  '来\tlái', '一月\tyīyuè', '月\tyuè', '第\tdì', '号\thào', '他\ttā',
].join('\n'), 'test', []);
const annotate = makeAnnotator(lexicon, () => {});

test('gắn pinyin theo từ dài nhất', () => {
  assert.equal(annotate('我是学生'), '我{wǒ}是{shì}学生{xuésheng}');
  assert.equal(stripPinyin(annotate('我是学生')), '我是学生');
  assert.equal(pinyinOnly(annotate('你好')), 'nǐhǎo');
  assert.equal(annotate('Chữ 好 nghĩa là tốt'), 'Chữ 好{hǎo} nghĩa là tốt');
});

test('biến điệu 不 và 一', () => {
  assert.equal(annotate('不是'), '不{bú}是{shì}');
  assert.equal(annotate('不好'), '不{bù}好{hǎo}');
  assert.equal(annotate('一个'), '一{yí}个{gè}');
  assert.equal(annotate('一起'), '一{yì}起{qǐ}');
  assert.equal(annotate('一月'), '一月{yīyuè}');
  assert.equal(annotate('第一'), '第{dì}一{yī}');
  assert.equal(annotate('一号'), '一{yī}号{hào}');
  assert.equal(annotate('一点'), '一{yī}点{diǎn}');
});

test('chữ đã có pinyin được giữ nguyên', () => {
  assert.equal(annotate('一{yī}个'), '一{yī}个{gè}');
});

test('chữ lạ được báo', () => {
  const unknown = [];
  makeAnnotator(lexicon, (c) => unknown.push(c))('我龙');
  assert.deepEqual(unknown, ['龙']);
});

test('lỗi chú thích', () => {
  assert.deepEqual(annotationErrors('我{wǒ}是{shì}'), []);
  assert.notDeepEqual(annotationErrors('我{wǒ}是'), []);
  assert.notDeepEqual(annotationErrors('学{xúe}'), [], 'dấu thanh đặt sai nguyên âm');
});

test('từ HSK', () => {
  const line = '学生|xuésheng|n|HỌC SINH|học sinh|student|我是【学生】。|Tôi là học sinh.|他不是【学生】。|Anh ấy không phải học sinh.';
  const { errors } = finishZhWord(parseZhLine(line), annotate);
  assert.deepEqual(errors, []);
  const bad = finishZhWord(parseZhLine(line.replace('HỌC SINH', 'HỌC')), annotate);
  assert.ok(bad.errors.some((e) => e.includes('Hán Việt')));
});

test('khối hình vẽ và khóa mã không gắn pinyin', () => {
  const out = annotateGuide(
    { id: '好', title: '好', blocks: [{ type: 'text', body: '好' }, { type: 'parts', items: [{ text: '好' }] }] },
    annotate,
  );
  assert.equal(out.id, '好');
  assert.equal(out.title, '好');
  assert.equal(out.blocks[0].body, '好{hǎo}');
  assert.equal(out.blocks[1].items[0].text, '好');
});

test('đoạn đích lấy từ câu đã gắn pinyin', () => {
  const ok = annotateMarked('他【不】是学生', annotate);
  assert.equal(ok.text, '他{tā}不{bú}是{shì}学生{xuésheng}');
  assert.equal(ok.target, '不{bú}');
  assert.ok(annotateMarked('我是【学】生', annotate).error, 'cắt ngang từ 学生');
});
