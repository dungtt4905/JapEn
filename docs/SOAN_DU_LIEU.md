# Soạn dữ liệu theo đợt

## Chạy tiếp

1. Xem tiến độ: `node tools/content/next.mjs`
2. Lấy mục cần soạn tiếp: `node tools/content/next.mjs ja 100` hoặc `node tools/content/next.mjs en 100`
3. Thêm file mới, không sửa số thứ tự file cũ:
   - Từ N2: `content-src/ja/words-NNN.txt` (định dạng ở dòng đầu `words-001.txt`, khoảng 50 từ mỗi file)
   - Từ TOEIC: `content-src/en/words-NNN.txt`
   - Ngữ pháp: `content-src/ja/grammar-NNN.json`, `content-src/en/grammar-NNN.json` (đáp án đúng ghi đầu tiên)
   - Câu TOEIC nên viết dạng gọn `content-src/en/grammar-NNN.txt` (xem `parseToeicText` trong `rules.mjs`)
   - Từ bỏ qua: thêm vào `skipped.txt` kèm lý do
   - Từ TOEIC mới cần phiên âm: `node tools/content/prepare-ipa.mjs <en_US.txt>` ghi lại `content-src/en/ipa.tsv`
     (từ không có trong nguồn thì thêm vào `MANUAL` trong script)
4. Tăng `content-src/version.txt`, rồi chạy `node tools/content/build.mjs --jmdict <JMdict_e>`.
   Phải 0 lỗi; đọc các cảnh báo.
5. Xem mẫu 5% ở `docs/mau/`. Chạy `gradlew testDebugUnitTest`.

## Nguồn cần tải để tạo lại danh sách ứng viên (không lưu trong dự án)

- JMdict_e: http://ftp.edrdg.org/pub/Nihongo/JMdict_e.gz
- en_US.txt (phiên âm): https://github.com/open-dict-data/ipa-dict (data/en_US.txt)
- bnc_coca_25k.csv: https://github.com/antdurrant/word.lists (data-raw/list_bnc_coca/)

## Lọc từ

- N2: `prepare-n2.mjs`, sửa tay ở `content-src/sources/n2_fixes.csv`.
- TOEIC: `prepare-toeic.mjs` bỏ 3 nghìn họ từ phổ biến nhất của BNC/COCA (374 từ), còn 2.041 ứng viên.

## Giới hạn chất lượng

Không có lượt rà độc lập. Script kiểm tra cấu trúc, furigana, cách đọc của từ đang học và số âm Hán Việt;
nó không phát hiện được nghĩa sai, âm Hán Việt sai chữ, hay câu hỏi có hơn một đáp án đúng.
Âm Hán Việt của chữ hiếm (ví dụ 丼, 錆, 繰) cần kiểm tra thêm.

## N1 (từ file Excel)

Nguồn: `content-src/ja/n1-vocab.xlsx` (sheet đầu, cột như file import từ vựng tiếng Nhật) và `n1-grammar.xlsx`
(hai sheet như `docs/mau/mau-ngu-phap-n1.xlsx`).

1. Cài công cụ gắn furigana vào một thư mục ngoài dự án (thư mục phải có sẵn `package.json`, nếu không npm
   cài nhầm lên thư mục cha): `npm install kuromoji@0.1.2 --ignore-scripts`
2. `node tools/content/prepare-n1.mjs <thư mục đó> [thư mục báo cáo]` ghi lại `n1-words.json`, `n1-grammar.json`.
3. Furigana sai thì thêm vào `tools/content/n1-fixes.mjs` rồi chạy lại bước 2.
4. Tăng `content-src/version.txt`, chạy `node tools/content/build.mjs`.

ID của từ ghép từ mặt chữ và cách đọc: sửa hai cột đó trong file nguồn sẽ làm mất tiến độ của từ ấy.
