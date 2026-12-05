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
