# Kế hoạch khu Logistics

Người dùng chọn: thêm khu học Logistics vào app, theo lộ trình 6 mục, làm hết không dừng chờ xác nhận,
có theme riêng gắn với logistics (cho phép vẽ kiểu pixel).

## Cách học khác khu ngôn ngữ

- Ít thuật ngữ mới mỗi ngày, nhiều câu tình huống hơn.
- Có câu tính toán (CBM, trọng lượng tính cước, ROP, EOQ, thuế) và câu sắp xếp quy trình.
- Mọi câu bám một ca xuyên suốt: điện thoại KotoPhone đi từ nhà máy Thâm Quyến đến nhà phân phối Sao Việt ở Hà Nội.
- Ẩn trò chơi "Phố của chim" vì nó dạy từ đời thường, không hợp khu này.
- Nội dung do Claude soạn, chưa có lượt rà độc lập. Thuế suất, thủ tục và số liệu chỉ để minh hoạ; khi làm thật
  phải kiểm tra văn bản hiện hành.

## Quy tắc

- Khu thứ năm `Area.LOGI`, có lịch ôn, lượng học, chuỗi ngày và thói quen riêng (nhắc lúc 21:00).
- Thói quen Logistics xong khi làm cả phiên thuật ngữ lẫn câu luyện trong ngày. Ngày "đủ" chỉ đòi thói quen này
  khi người dùng đã từng học khu Logistics.
- Lượng học mặc định: bận 2 từ/5 câu, thường 3 từ/8 câu, rảnh 6 từ/12 câu.

## Dữ liệu

- Không đổi database: thuật ngữ `l:` (bảng en_word), chủ điểm `lt:topic:` (toeic_topic), câu `lq:` (toeic_question).
- Nguồn trong `content-src/logi/`:
  - `words-NNN.txt`: thuật ngữ|từ loại|nghĩa Việt|nghĩa Anh|đi kèm|đồng nghĩa|ví dụ 1|dịch 1|ví dụ 2|dịch 2.
  - `questions-NNN.txt`: cùng định dạng câu BJT, đáp án đúng ghi đầu.
  - `guide.json`: Sổ tay Logistics.
- Kiểm tra khi đóng gói: không có lựa chọn nào mà đáp án đúng dài hơn hẳn các đáp án sai (đã cân lại 102 câu).

## Nội dung (bản nội dung 35)

| Mục | Thuật ngữ | Chủ điểm câu luyện |
|---|---|---|
| 1. Tổng quan Logistics/SCM | words-001 | tongquan |
| 2. Hoạt động chính | words-002 | hoatdong, tonkho, muahang |
| 3. Vận tải và giao nhận quốc tế | words-003 | phuongthuc, container, giaonhan |
| 4. XNK và thương mại quốc tế | words-004 | quytrinh, incoterms, chungtu, haiquan, thanhtoan |
| 5. Quản trị chuỗi cung ứng | words-005 | hoachdinh, ruiro, nguoc |
| 6. Công nghệ và xu hướng | words-006 | congnghe, xanh, hanhtrinh (ca KotoPhone trọn vẹn) |

Tổng: 187 thuật ngữ, 18 chủ điểm, 153 câu, 27 bài sổ tay.

## Theme cảng biển

- Cảnh `Scene.PORT`, vẽ kiểu pixel trong `ui/Port.kt`: biển, cầu cảng, tàu container, cẩu giàn, chồng container.
- Banner: tàu chạy ngang, cẩu nhấc container, hải âu đậu trên cần cẩu, lời cổ vũ "On time, in full!".
- Chim linh vật mới: hải âu (`BirdKind.GULL`). Hải âu bay ngang thay cho lá rơi.
- Thẻ có chồng container mờ ở góc, biểu tượng đầu thẻ là container nhỏ, thanh trên treo container.
- Bảng màu xanh thép và cam an toàn; tiêu đề dùng chữ đơn cách như phiếu kê hàng, chữ thân giữ nguyên.
- Chế độ Giáng sinh vẫn giữ cảnh cảng, chỉ thêm tuyết, đèn và một cây thông trên cầu cảng.

## Lịch đọc sổ tay

- Mỗi ngày app chọn bài kế tiếp theo thứ tự sổ tay: mức Rảnh 2 bài, các mức khác 1 bài (27 bài ≈ 27 ngày).
- Thẻ "Bài đọc hôm nay" ở đầu khu; cuối mỗi bài có nút "Đã đọc xong" (bấm lại để bỏ đánh dấu).
  Đọc trước bài khác trong sổ tay thì bài đó tính cho hôm nay.
- Màn chính thêm việc "Đọc: <tên bài>" vào Việc hôm nay của khu Logistics. Việc đọc không tính vào thói quen
  và chuỗi ngày, để không làm mất ngày đủ.
- Bài đã đọc lưu trong cài đặt (`guide_read_LOGI`), chưa nằm trong file sao lưu, giống tiến độ trò chơi.

## Quiz cuối bài (bản nội dung 36)

- Mỗi bài sổ tay có 6 câu quiz hỏi đúng nội dung bài (162 câu; bản 45 tăng từ 3 câu mỗi bài và viết lại cho
  khó hơn: tình huống, tính nhiều bước, đáp án nhiễu theo bẫy hay gặp), nguồn `content-src/logi/review-NNN.txt`:
  `@topic|<mã bài>|-|-` rồi các dòng câu như câu luyện. ID `lb:<mã bài bỏ "logi-">-NN`, chủ điểm lấy theo bài,
  câu được gắn vào bài trong sổ tay để nút "xem bài" mở đúng bài.
- Cuối bài: "Đọc xong · làm quiz N câu" đánh dấu đã đọc và mở quiz; "Chỉ đánh dấu đã đọc" để bỏ qua quiz.
  Bài đã đọc có "Làm lại quiz" (chỉ luyện, không đổi lịch) và "Bỏ đánh dấu đã đọc".
- Lần làm quiz đầu tiên đưa câu vào lịch ôn như từ vựng (loại `LOGI_REVIEW`, tách khỏi câu luyện `lq:`):
  sai thì ôn lại sớm, đúng thì giãn dần. Câu đến hạn ôn trong thẻ "Bài đọc hôm nay" (tối đa 20 câu một buổi)
  và hiện ở Việc hôm nay trên màn chính.
- Quiz và ôn quiz không tính vào chỉ tiêu câu luyện, thói quen hay chuỗi ngày.
- Đóng gói cảnh báo khi đáp án đúng dài hơn 1,3 lần mọi đáp án sai (áp cho mọi câu Logistics).

## Câu luyện mở theo bài đọc (bản nội dung 37)

- Mỗi câu luyện `lq:` được gắn với bài cuối cùng chứa kiến thức nó cần, ghi trong mục `questions` của
  `content-src/logi/guide.json` (153 câu, công cụ đóng gói báo lỗi nếu có câu chưa gắn). Câu có thể gắn với bài
  của chủ điểm khác, ví dụ câu "chỉ có một nhà cung cấp" mở sau bài Quản lý nhà cung cấp và rủi ro.
- Câu luyện chỉ lấy câu MỚI từ các bài đã đánh dấu đọc; câu đã làm vẫn ôn theo lịch. Không còn câu nào mở được
  thì thẻ và màn chính nhắc đọc bài tiếp theo; thói quen Logistics vẫn tính xong như khi hết câu.
- Bỏ "(CSCMP)" khỏi câu tổng quan đầu tiên (sổ tay không giải thích CSCMP). Câu lead time chuyển từ chủ điểm
  Tổng quan sang Tồn kho (`lq:tongquan-13` → `lq:tonkho-11`).
