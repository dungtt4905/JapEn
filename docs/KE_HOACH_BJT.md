# Kế hoạch khu Tiếng Nhật thương mại (BJT, mục tiêu J2)

Người dùng chọn: khu học riêng, mục tiêu J2 (420–529 điểm), làm hết các đợt không dừng chờ xác nhận.

## Quy tắc

- Khu thứ ba `Area.BJT`, tách hẳn khỏi khu Tiếng Nhật: lịch ôn, lượng học mỗi ngày, chuỗi ngày, thói quen riêng.
- Khung giống khu Tiếng Anh: thẻ từ vựng + bộ câu luyện theo chủ điểm (kính ngữ, tình huống, đọc hiểu, nghe hiểu)
  + sổ tay kính ngữ + trò chơi.
- Thói quen BJT xong khi làm cả từ vựng lẫn câu luyện trong ngày. Ngày "đủ" chỉ đòi thói quen BJT khi người dùng
  đã từng học khu BJT, để người không học BJT không bị mất ngày đủ.
- Câu nghe hiểu: đoạn hội thoại được đọc bằng giọng máy, chữ ẩn đến khi trả lời.
- Không có danh sách chính thức của BJT: nội dung do Claude soạn, chưa có lượt rà độc lập.
- Từ đã có trong danh sách N2 không đưa vào khu BJT (đã học ở khu Tiếng Nhật). Từ trùng N1 vẫn giữ.

## Dữ liệu

- Dùng chung bảng nội dung, phân biệt bằng tiền tố ID: từ `b:` (bảng ja_word), chủ điểm `bt:topic:` và câu `bq:`
  (bảng toeic_topic, toeic_question). Database 5 → 6 chỉ thêm cột `listening` cho câu hỏi.
- Nguồn: `content-src/bjt/words-NNN.txt` (cùng định dạng từ N2), `content-src/bjt/questions-NNN.txt`
  (định dạng ở dòng đầu file 001). Đóng gói bằng `tools/content/build.mjs`.

## Các đợt

1. Hạ tầng khu: Area, loại nội dung, thói quen, cài đặt, sao lưu, trang chủ, trang khu, trò chơi.
2. Từ vựng thương mại (khoảng 600 từ, không trùng N2).
3. Kính ngữ: câu luyện và sổ tay kính ngữ.
4. Tình huống: điện thoại, tiếp khách, họp, nhờ vả/từ chối/xin lỗi, email, báo cáo – liên lạc, phép tắc.
5. Đọc hiểu (email, thông báo, bảng số liệu) và nghe hiểu (hội thoại công sở).
6. Phố của chim cho khu BJT: các nơi trong văn phòng.

## Hoàn tất

Unit test, kiểm tra nội dung 0 lỗi, build release, cài đè lên máy, chơi thử khu mới.

## Đã làm (nội dung bản 34)

- 561 từ thương mại (`words-001..011`), không trùng N2.
- 201 câu luyện trong 14 chủ điểm: kính ngữ (76 câu), tình huống và từ vựng trong câu (94), đọc hiểu (13),
  nghe hiểu (18).
- Sổ tay kính ngữ: `content-src/bjt/guide.json`, 15 bài trong 11 nhóm; build.mjs kiểm tra chủ điểm, mã bài
  và cú pháp furigana rồi chép sang assets.
- Phố của chim khu BJT: Quầy lễ tân, Ghi lời nhắn, Đặt văn phòng phẩm, Đặt phòng họp; Chỉ đường, Vé công tác
  và Khách sạn dùng chung nội dung với khu Tiếng Nhật.
