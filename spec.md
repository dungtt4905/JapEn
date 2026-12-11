# Đặc tả app Android học N2 và TOEIC

## Mục tiêu và công nghệ

App học cá nhân trên điện thoại Android cho một người dùng, học mỗi ngày vài phút, đủ dữ liệu dùng thực tế.

- Người học: đã đạt TOEIC 920, cần từ vựng nâng cao và hiểu chắc ngữ pháp. Dự định thi JLPT N2 giữa hoặc cuối năm 2027.
- Bận rộn: ưu tiên phiên ngắn, giữ thói quen, tránh nhàm chán.
- Offline hoàn toàn: không khai báo quyền INTERNET, không gọi API AI, không tài khoản.

| Phần | Lựa chọn |
| --- | --- |
| Ngôn ngữ, giao diện | Kotlin, Jetpack Compose, Material 3, sáng và tối |
| Cơ sở dữ liệu | Room 3.0 (package `androidx.room3`), kiểm tra bản ổn định mới nhất |
| Cài đặt | DataStore |
| Nhắc học | WorkManager và thông báo cục bộ (xin quyền thông báo) |
| Ngôn ngữ giao diện | Tiếng Việt |

**Không làm:** file âm thanh và phát âm, bài nghe, chép bài đọc từ giáo trình, hỏi đáp AI, đăng nhập, đồng bộ đám mây, bản máy tính.

## Màn hình và tính năng

Tiếng Nhật và tiếng Anh là hai khu tách biệt hoàn toàn: phiên học, lịch ôn, mức học, chuỗi ngày, thống kê không trộn nhau.

### Trang chủ

Hai thẻ khu học. Mỗi thẻ hiện chuỗi ngày, số mục cần ôn, số từ mới, việc hôm nay và dấu đã học.

### Trang khu học

- Nút bắt đầu phiên từ vựng; khi xong chỉ tiêu thì có "Học thêm".
- Chọn lượng học mỗi ngày.
- Khu Nhật: thẻ kỹ năng hôm nay và 3 lượt tiếp theo.
- Tiến độ: đang học, nhớ chắc, đã biết, chưa học.
- Lịch ôn ngày mai và 7 ngày tới; từ hay sai; chủ điểm ngữ pháp yếu; mục đã báo nghi sai.

### Phiên từ vựng (cả hai khu)

1. Từ mới hiện dạng flashcard. Nút "Biết rồi" loại từ đó và thay bằng từ khác, không tính vào chỉ tiêu.
2. Câu hỏi của từ mới trộn ngẫu nhiên với mục ôn. Mục ôn xen flashcard (tự chấm Nhớ / Chưa nhớ) và trắc nghiệm 4 đáp án.
3. Đổi dạng câu: chọn nghĩa, chọn từ, điền vào câu; khu Nhật thêm chọn cách đọc; khu Anh thêm chọn từ đồng nghĩa. Đáp án nhiễu cùng từ loại, không trùng nghĩa với đáp án đúng.
4. Sau mỗi câu hiện đầy đủ chi tiết từ.
5. Cuối phiên có "Thử thách": tối đa 5 từ yếu nhất, tính combo, chạy khi có ít nhất 3 từ.

Thẻ từ Nhật: từ, kana, âm Hán Việt (từ có kanji), nghĩa Việt và Anh, ví dụ kèm furigana và bản dịch. Thẻ từ Anh: từ, từ loại, nghĩa Việt và Anh, từ đi kèm, đồng nghĩa, họ từ, ví dụ kèm bản dịch.

Mọi thẻ có "Sửa nghĩa" và "Báo nghi sai".

### Furigana

Áp dụng cho mọi câu tiếng Nhật: ví dụ, câu hỏi, đáp án, bài học ngữ pháp. Có nút bật/tắt, nhớ lựa chọn. Câu hỏi cách đọc không được lộ đáp án. Viết composable ruby riêng, tự xuống dòng đúng.

### Sao chép câu hỏi để hỏi AI

Mọi thẻ trắc nghiệm có nút "Sao chép để hỏi AI": từ vựng hai khu, ngữ pháp N2, ngữ pháp TOEIC, Thử thách và câu làm lại. Nút dùng được trước và sau khi trả lời. Bấm xong hiện "Đã sao chép"; người dùng tự dán vào app AI chat. App không gọi AI và không cần mạng.

Mẫu nội dung:

```text
Choose the right answer for the Japanese question below and explain in Tiếng Việt.

{ngữ cảnh hoặc hội thoại, nếu có}
{câu hỏi}
1. {đáp án 1}
2. {đáp án 2}
3. {đáp án 3}
4. {đáp án 4}
```

- Khu Anh thay "Japanese" bằng "English".
- Văn bản thuần: bỏ furigana và dấu `{ }`, giữ xuống dòng và chỗ trống.
- Đáp án theo đúng thứ tự đang hiển thị. Không kèm đáp án đúng, giải thích hay lựa chọn của người dùng.
- Câu không có sẵn lời hỏi thì tự thêm yêu cầu, ví dụ "Chọn nghĩa đúng của từ: 曖昧" hoặc "Chọn cách đọc đúng".
- Câu điền từ có bản dịch gợi ý thì chép kèm dòng gợi ý.

### Ngữ pháp TOEIC

Câu kiểu Part 5/6. Trả lời xong hiện ngay đúng/sai, giải thích ngắn, cấu trúc liên quan và lưu ý. Không hỏi người học lý do chọn đáp án.

### Sao chép để hỏi AI

Mọi thẻ trắc nghiệm (từ vựng, ngữ pháp N2, ngữ pháp TOEIC, Thử thách) có nút "Sao chép hỏi AI". Nút chỉ ghi vào clipboard và báo "Đã sao chép"; app không gọi AI và không cần mạng.

- Nội dung là văn bản thuần: bỏ furigana và ký hiệu `{}`, đáp án đánh số đúng thứ tự trên màn hình.
- Không gửi đáp án của app, để AI tự giải và giúp phát hiện câu sai.
- Trước khi trả lời thì bỏ dòng "Tôi đã chọn". Sau khi trả lời thì thêm dòng đó.
- Câu điền từ gửi kèm bản dịch gợi ý nếu màn hình có hiện.

Khung chung:

```text
Hãy chọn đáp án đúng cho câu {ngôn ngữ} dưới đây và giải thích bằng tiếng Việt.
Dạng câu: {tên dạng}
{yêu cầu giải thích theo dạng}
Nếu có hơn một đáp án đúng hoặc đề có lỗi, hãy nói rõ.

Câu hỏi: {câu hoặc từ}
Gợi ý: {bản dịch, nếu có}
1. {đáp án 1}
2. {đáp án 2}
3. {đáp án 3}
4. {đáp án 4}

Tôi đã chọn: {số}. Nếu sai, chỉ ra tôi nhầm ở đâu.
```

| Dạng câu | Yêu cầu giải thích chèn vào khung |
| --- | --- |
| Chọn nghĩa, chọn từ (Nhật, Anh) | Giải nghĩa từng lựa chọn, sắc thái khác nhau, cho 1 ví dụ với đáp án đúng. |
| Chọn cách đọc (Nhật) | Nêu cách đọc đúng, âm Hán Việt, âm on/kun và bẫy trường âm, âm ngắt, âm đục. |
| Điền từ vào câu (Nhật, Anh) | Dịch câu, giải thích vì sao từng từ hợp hoặc không hợp, nêu cụm từ hay đi cùng. |
| Từ đồng nghĩa (Anh) | So sánh sắc thái, ngữ cảnh và từ đi kèm của các lựa chọn. |
| Ngữ pháp N2 | Dịch câu; với từng mẫu nêu nghĩa, cách nối và lý do đúng hoặc sai. |
| Ngữ pháp TOEIC | Chỉ ra dấu hiệu trong câu, cấu trúc áp dụng, lý do loại từng đáp án và bẫy thường gặp. |

### Kỹ năng N2

- **Ngữ pháp:** học mẫu mới (nghĩa, cách nối, lưu ý, phân biệt mẫu gần nghĩa, ví dụ), rồi làm câu hỏi và ôn mẫu đến hạn.
- **Đọc hiểu và nghe hiểu:** chỉ là buổi học tính giờ. Thẻ hôm nay có tên kỹ năng, ba lựa chọn thời lượng (Bận / Thường / Rảnh) và nút "Bắt đầu học". Bấm là đồng hồ đếm ngược. Người dùng học bằng giáo trình hoặc app nghe của mình.
- Không có mục lục giáo trình, số trang, nhập số câu đúng hay nút xác nhận riêng.

### Cài đặt

Giờ nhắc học, furigana, xuất và nhập file sao lưu, ghi nguồn dữ liệu và giấy phép, xuất danh sách mục báo lỗi.

## Quy tắc học

Các con số dưới đây là hành vi bắt buộc, phải có unit test.

### Lượng mỗi ngày (chọn riêng từng khu, mặc định Bận)

| Mức | Từ N2 mới | Từ TOEIC mới | Câu ngữ pháp TOEIC | Giới hạn ôn mỗi phiên |
| --- | --- | --- | --- | --- |
| Bận | 3 | 2 | 3 | 20 |
| Thường | 7 | 3 | 5 | 45 |
| Rảnh | 15 | 5 | 10 | 90 |
| Tùy chỉnh | người dùng đặt | người dùng đặt | người dùng đặt | 6 × tổng mục mới, tối thiểu 20 |

Để học hết khoảng 1.700 từ N2 trước giữa 2027 cần khoảng 8 từ mới mỗi ngày. App hiện ngày dự kiến học hết theo mức đang chọn.

### Ôn ngắt quãng

- Mỗi mục có bậc 0–6; khoảng cách theo bậc: 0, 1, 3, 7, 14, 30, 60 ngày.
- Đúng: bậc tăng 1 (tối đa 6), hạn ôn = hôm nay + khoảng cách của bậc mới.
- Sai: nếu bậc lớn hơn 1 thì về 1, ngược lại về 0; hạn ôn = hôm nay + max(1, khoảng cách bậc); tăng số lần sai.
- Mục sai được hỏi lại một lượt cuối phiên; lượt làm lại và Thử thách không đổi lịch ôn.
- Mục mới chỉ được ghi nhận sau câu trắc nghiệm đầu tiên, không phải khi xem flashcard.
- Mục quá hạn lâu nhất ôn trước; phần vượt giới hạn để phiên sau.
- Nhớ chắc = bậc từ 4 trở lên.

### Bật tắt phần học

- Mỗi khu có các phần bật tắt được: tiếng Nhật (từ vựng, chiết tự, ngữ pháp, đọc hiểu, nghe hiểu), TOEIC (từ vựng, ngữ pháp), BJT, Logistics và tiếng Trung (bài đọc, từ vựng, câu luyện). Mặc định bật hết.
- Chỉnh ở Cài đặt, ở màn chọn khu lần đầu (có ba lựa chọn nhanh) và nút "Tùy chỉnh khu này" trong khu.
- Phần đã tắt không hiện trong khu và việc hôm nay, không nhắc, không tính vào ngày hoàn thành. Tiến độ được giữ.
- Mỗi khu giữ ít nhất một phần tính ngày (khác bài đọc, vì đọc bài không ghi nhật ký).
- Chiết tự đang bật là bài bắt buộc trong ngày như từ vựng: có thói quen, giờ nhắc, mục tiêu tuần và thống kê riêng. Chỉ tính từ ngày cập nhật (hoặc ngày bật lại); hôm nào không còn chữ mới hay chữ đến hạn thì coi như xong.
- Vòng kỹ năng N2 bỏ qua kỹ năng đã tắt; tắt cả ba thì không còn thói quen kỹ năng.
- Tắt bài đọc thì từ và câu luyện không khóa theo bài.
- Ngày cũ trong lịch thói quen được tính theo cài đặt đang dùng.
- Trò chơi không bị ảnh hưởng.

### Lịch kỹ năng N2

- Vòng cố định: Ngữ pháp → Đọc → Ngữ pháp → Nghe.
- Mỗi ngày một kỹ năng, bên cạnh từ vựng. Chỉ sang lượt kế khi hoàn thành; bỏ ngày thì lịch đợi.
- Buổi ngữ pháp: 2 mẫu mới và tối đa 8 mẫu đến hạn. Hết cả hai thì luyện lại 5 mẫu ngẫu nhiên.
- Có nút đổi lượt hôm nay sang kỹ năng khác.

### Đồng hồ đọc và nghe

- Thời lượng: Bận 10 phút, Thường 20 phút, Rảnh 30 phút; chỉnh được trong Cài đặt.
- Chọn sẵn theo mức học đang dùng của khu Nhật; đổi cho hôm nay không đổi lượng từ vựng.
- Màn hình đếm ngược có tạm dừng, tiếp tục và hủy.
- Đồng hồ vẫn đúng khi tắt màn hình, chuyển sang app khác hoặc app bị đóng: lưu thời điểm kết thúc, không đếm bằng vòng lặp.
- Hết giờ: rung và gửi thông báo, tự đánh dấu hoàn thành, tính chuỗi ngày, chuyển lượt kỹ năng.
- Hủy giữa chừng thì không tính.

### Ngữ pháp TOEIC

Số câu mỗi ngày theo bảng trên, câu đến hạn ưu tiên trước. Thống kê đúng/sai theo chủ điểm.

### Chuỗi ngày (riêng từng khu)

- Hoàn thành ít nhất một hoạt động học trong ngày thì tính 1 ngày.
- Bắt đầu với 1 ngày nghỉ bù; mỗi 5 ngày chuỗi được thêm 1, tối đa 2. Ngày bỏ lỡ tự trừ ngày nghỉ bù; thiếu thì chuỗi tính lại từ 1.
- Ngày tính theo giờ địa phương.

### Theo dõi thói quen

Một màn hình "Thói quen" mở từ trang chủ, dữ liệu tự ghi từ hoạt động học, không phải tích tay.

| Thói quen | Tính là xong trong ngày khi |
| --- | --- |
| Từ vựng N2 | học hết phiên từ vựng của ngày |
| Kỹ năng N2 | xong buổi ngữ pháp, hoặc hết giờ đọc/nghe |
| TOEIC | học hết phiên từ vựng và ngữ pháp của ngày |

- Việc hôm nay: danh sách ba thói quen kèm trạng thái, bấm vào để học ngay.
- Lịch tháng dạng ô màu: xong đủ, xong một phần, ngày nghỉ bù, bỏ trống. Chạm một ngày để xem đã học gì.
- Thống kê tuần và tháng: tỷ lệ hoàn thành từng thói quen, chuỗi hiện tại, chuỗi dài nhất, tổng phút đọc và nghe.
- Mục tiêu tuần: người dùng đặt số ngày cho từng thói quen, mặc định 5 trên 7; tuần bắt đầu từ thứ Hai.
- Nhắc học: mỗi thói quen có giờ nhắc riêng, bật/tắt được; đã xong thì không nhắc.
- Cột mốc 7, 30, 100 ngày: hiện lời chúc mừng một lần.
- Lỡ ngày thì hiển thị nhẹ nhàng, không trách móc; gợi ý mức Bận để quay lại.
- Chuỗi ngày và ngày nghỉ bù vẫn theo quy tắc ở mục trên.

## Dữ liệu

Toàn bộ dữ liệu phải soạn xong và đóng gói trong app trước khi phát hành.

### Mục tiêu số lượng

| Nội dung | Mục tiêu | Trường bắt buộc mỗi mục |
| --- | --- | --- |
| Từ N2 | 1.700–1.800 | từ, kana, từ loại, Hán Việt (nếu có kanji), nghĩa Việt, nghĩa Anh, 2 ví dụ có furigana và bản dịch |
| Từ TOEIC nâng cao | khoảng 1.500 | từ, từ loại, nghĩa Việt, nghĩa Anh, từ đi kèm, đồng nghĩa, họ từ, 2 ví dụ và bản dịch |
| Ngữ pháp N2 | 180–200 mẫu | mẫu, nghĩa, cách nối, lưu ý, mẫu dễ nhầm, 3 ví dụ, 4 câu hỏi |
| Ngữ pháp TOEIC | khoảng 40 chủ điểm, 1.000 câu | chủ điểm, cấu trúc; mỗi câu có 4 đáp án, giải thích, lưu ý |

Số lượng là ước tính. Nếu sau lọc trùng và bỏ từ quá cơ bản mà thấp hơn, báo con số thật và lý do.

### Nguồn

- N2: [JLPT\_Vocabulary](https://github.com/Bluskyo/JLPT_Vocabulary), lấy từ tanos.co.uk của Jonathan Waller (CC BY). Chỉ có từ và cách đọc, cần lọc dòng rác và trùng. JLPT không công bố danh sách chính thức.
- TOEIC: [TOEIC Service List](https://newgeneralservicelist.com/toeic-service-list) và [Business Service List](https://newgeneralservicelist.com/business-service-list) của Browne và Culligan (CC BY-SA 4.0). Bản sao dạng dữ liệu có trong [antdurrant/word.lists](https://github.com/antdurrant/word.lists). Lọc nhóm từ cơ bản.
- Nghĩa Anh và cách đọc tiếng Nhật: đối chiếu JMdict (EDRDG, CC BY-SA).
- Nghĩa Việt, Hán Việt, ví dụ, ngữ pháp, câu hỏi: Claude Code soạn theo đợt. Không chép từ sách hay đề thi có bản quyền.

### Định dạng

- File JSON trong `assets/content/`, chia theo loại, kèm số phiên bản nội dung.
- ID ổn định, không đổi giữa các phiên bản: `j:`, `e:`, `n:`, `g:` kèm khóa duy nhất.
- Furigana ghi dạng `漢字{かんじ}`, ví dụ `部屋{へや}の電気{でんき}`.
- Bảng nội dung tách khỏi bảng tiến độ (lịch ôn, sửa nghĩa, báo lỗi, chuỗi ngày, buổi đọc và nghe đã học, đồng hồ đang chạy, nhật ký thói quen, mục tiêu tuần).
- Cập nhật nội dung bằng upsert theo ID. Cấm migration phá hủy dữ liệu.

### Soạn và kiểm tra

1. Làm đợt thử 200 từ N2, người dùng duyệt định dạng và chất lượng rồi mới làm hàng loạt.
2. Soạn theo đợt, lưu tiến trình để dừng và chạy tiếp được (việc này tốn nhiều hạn mức Claude).
3. Script kiểm tra: thiếu trường, trùng, ví dụ không chứa từ (tính cả dạng chia), đáp án trùng hoặc thiếu, furigana sai cú pháp.
4. Lượt rà thứ hai độc lập cho nghĩa, Hán Việt, furigana (chú ý số đếm, 何, 日) và câu hỏi có hơn một đáp án đúng.
5. Mỗi đợt xuất mẫu ngẫu nhiên 5% để người dùng xem.

## Lộ trình

1. Khung dự án, lược đồ database, nạp JSON, quy tắc ôn tập kèm unit test.
2. Đợt thử 200 từ N2; hai khu học, phiên từ vựng, furigana.
3. Ngữ pháp TOEIC, kỹ năng N2, đồng hồ đọc và nghe, chuỗi ngày, theo dõi thói quen, thống kê.
4. Thông báo, sao lưu và khôi phục, cài đặt.
5. Soạn đủ dữ liệu, kiểm tra, đóng gói APK.

## Tiêu chí nghiệm thu

- [ ] Bật chế độ máy bay, mọi tính năng vẫn chạy.
- [ ] Dữ liệu đạt mục tiêu số lượng; script kiểm tra không còn lỗi.
- [ ] Unit test cho ôn ngắt quãng, giới hạn ôn, lịch kỹ năng, đồng hồ đếm ngược, chuỗi ngày đều qua.
- [ ] Cập nhật nội dung và cài đè bản mới không mất tiến độ.
- [ ] Xuất sao lưu, xóa app, cài lại, nhập sao lưu: tiến độ khôi phục đủ.
- [ ] Furigana hiển thị đúng trên màn hình nhỏ và khi tăng cỡ chữ.
- [ ] Hai khu học không trộn dữ liệu.
- [ ] Có màn hình ghi nguồn và giấy phép.

* [ ] Nút sao chép cho đúng nội dung ở mọi dạng câu, không còn ký hiệu furigana và không lộ đáp án của app.

- [ ] Nút sao chép cho đúng mẫu với mọi dạng câu trắc nghiệm, có unit test, không lộ đáp án và không còn ký hiệu furigana.

* [ ] Lịch thói quen và tỷ lệ hoàn thành khớp với nhật ký học, kể cả khi qua nửa đêm và sau khi nhập sao lưu.

- [ ] Tắt màn hình hoặc đóng app khi đang đếm ngược: hết giờ vẫn có thông báo và buổi học được ghi đúng một lần.
