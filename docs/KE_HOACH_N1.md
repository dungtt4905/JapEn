# Kế hoạch tích hợp N1 (bản 1.8)

## Quy tắc

- Người dùng chọn một cấp độ tiếng Nhật (N2 hoặc N1) ở lần mở app đầu tiên (người đang dùng cũng được hỏi
  một lần sau khi cập nhật) và đổi được trong Cài đặt.
- Cấp độ quyết định **từ mới, mẫu ngữ pháp mới** và số liệu tiến độ của khu tiếng Nhật.
  Mục đã học ở cấp khác vẫn đến hạn ôn như cũ, nên đổi cấp không mất tiến độ.
- Chỉ tiêu mỗi ngày dùng chung hai cấp: đổi cấp giữa ngày không được thêm lượt từ mới.
- Chuỗi ngày, thói quen, lịch kỹ năng, đồng hồ đọc/nghe giữ nguyên.

## Dữ liệu

Nguồn: `content-src/ja/n1-vocab.xlsx`, `content-src/ja/n1-grammar.xlsx` (sheet đầu của file từ vựng).

- Bỏ dòng không có nghĩa, từ trùng trong N1 (giữ dòng đầu), từ đã có trong N2.
- Chuẩn hóa từ và cách đọc (`スル`, ngoặc, `+N`, cách đọc ghi bằng tiếng Anh).
- Gắn furigana tự động bằng kuromoji, đối chiếu với cột Cách đọc, rà lại các chữ nhiều cách đọc.
- Tự xác định đoạn chứa từ trong câu ví dụ (cho câu điền từ); không xác định được thì để trống.
- Ngữ pháp: gộp mẫu lặp, gộp nhiều đoạn `【】` thành một, bỏ cột Ngữ cảnh (nhãn chủ đề).
- Kết quả chuyển đổi: `content-src/ja/n1-words.json`, `n1-grammar.json` (sửa lỗi nội dung ở hai file này),
  đóng gói bằng `tools/content/build.mjs`.

## Code

1. `JlptLevel`; cột `level` cho `ja_word`, `grammar_pattern`; database 2 → 3 (mặc định N2).
2. Cài đặt `jaLevel`; sao lưu và khôi phục.
3. Lọc từ mới, mẫu mới, tiến độ theo cấp.
4. Màn chọn cấp độ lần đầu, mục đổi cấp trong Cài đặt.
5. Thay các chỗ ghi cứng "N2".

## Hoàn tất

Unit test, test script nội dung, build release 1.8, commit, cài đè lên điện thoại và kiểm tra app mở được.
