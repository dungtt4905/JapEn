// Sửa tay cho prepare-part5.mjs, đã rà toàn bộ 300 câu.

/** Đáp án cho những câu PDF để trống cột đáp án (cả đề 5 và vài câu đề 9, 10), và câu PDF ghi sai. */
export const ANSWERS = {
  'p5-t5-q1': 'C',
  'p5-t5-q2': 'D',
  'p5-t5-q3': 'D',
  'p5-t5-q4': 'A',
  'p5-t5-q5': 'C',
  'p5-t5-q6': 'C',
  'p5-t5-q7': 'D',
  'p5-t5-q8': 'A',
  'p5-t5-q9': 'B',
  'p5-t5-q10': 'B',
  'p5-t5-q11': 'C',
  'p5-t5-q12': 'C',
  'p5-t5-q13': 'D',
  'p5-t5-q14': 'D',
  'p5-t5-q15': 'B',
  'p5-t5-q16': 'C',
  'p5-t5-q17': 'D',
  'p5-t5-q18': 'A',
  'p5-t5-q19': 'C',
  'p5-t5-q20': 'A',
  'p5-t5-q21': 'D',
  'p5-t5-q22': 'C',
  'p5-t5-q23': 'B',
  'p5-t5-q24': 'A',
  'p5-t5-q25': 'B',
  'p5-t5-q26': 'A',
  'p5-t5-q27': 'B',
  'p5-t5-q28': 'B',
  'p5-t5-q29': 'B',
  'p5-t5-q30': 'C',
  'p5-t9-q9': 'B',
  'p5-t9-q25': 'C',
  'p5-t9-q26': 'D',
  'p5-t9-q28': 'C',
  'p5-t9-q29': 'B',
  'p5-t9-q30': 'D',
  'p5-t10-q30': 'B',
  'p5-t4-q13': 'C',
  'p5-t9-q12': 'B',
};

/** Ghi chú thêm vào đầu phần giải thích của câu PDF ghi sai đáp án. */
export const NOTES = {
  'p5-t4-q13': 'PDF ghi đáp án B (careful) nhưng chỗ này cần trạng từ bổ nghĩa cho "selected": C (carefully).',
  'p5-t9-q12': 'PDF ghi đáp án A (they) ở cột đáp án, còn phần giải thích ghi B (who). Đúng là B.',
};

/** Câu bị cụt hoặc lỗi chữ trong PDF. */
export const FIXES = {
  'p5-t3-q8': { prompt: "The melody is so _____ that the composer has simplified parts of it for live performances." },
  'p5-t3-q9': { prompt: "The test group found the illustrations in the appliance users' guide to be highly _____." },
  'p5-t6-q11': { prompt: "_____ of the employees have placed their order for a new standing desk." },
  'p5-t7-q3': { prompt: "For a _____ time, Marco Bank is offering first-time customers a $100 bonus when they open an account." },
  'p5-t7-q28': { prompt: "_____ the CEO and the CFO are authorized to sign checks over $10,000." },
  'p5-t8-q5': { prompt: "As of October 1, Ms. Givens will be planning our department's travel _____." },
  'p5-t8-q7': { prompt: "Join us for dinner on Friday _____ Mr. Yi's promotion to Vice President of Marketing." },
  'p5-t8-q21': { prompt: "Wyckshire Mobile's unlimited talk, text and data plan is priced _____ at £50.00 per month." },
  'p5-t9-q4': { prompt: "For questions about your hotel reservation, please telephone _____ booking department at 555-0109." },
  'p5-t9-q16': { prompt: "The Lanaiya 7 laptop _____ its debut at the annual Delbar Tech Summit." },
};

/** Thay chữ trong phần giải thích bị lỗi sẵn từ PDF: [đoạn sai, đoạn đúng]. */
export const REPLACE = {
  'p5-t8-q30': [[' Từ mới:', '\nTừ vựng:']],
  'p5-t9-q27': [['HÔNG BÁO', 'THÔNG BÁO'], ['gây bất', 'gây bất ngờ.']],
};
