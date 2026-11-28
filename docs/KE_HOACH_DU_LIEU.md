# Kế hoạch bổ sung dữ liệu (lập ngày 28/11/2026)

## Hiện trạng lúc lập kế hoạch (kết quả cuối: xem NGHIEM_THU.md)

| Loại | Hiện có | Mục tiêu | Còn thiếu | Đủ dùng ở mức Bận |
|---|---|---|---|---|
| Từ N2 | 427 | 1.700–1.800 | khoảng 1.350 | khoảng 140 ngày |
| Từ TOEIC | 156 | khoảng 1.500 | khoảng 1.340 | khoảng 75 ngày |
| Câu ngữ pháp TOEIC | 100 | khoảng 1.000 | 900 | khoảng 33 ngày |
| Chủ điểm TOEIC | 14 | khoảng 40 | 26 | |
| Mẫu ngữ pháp N2 | 104 | 180–200 | tạm dừng lúc lập kế hoạch, sau đó soạn tiếp đến 183 | khoảng 52 buổi |

Ứng viên còn lại: N2 1.396 từ, TOEIC 1.873 từ, đủ cho mục tiêu.

## Các đợt

Thứ tự ưu tiên phần hết sớm nhất. Số "token" là ước tính thô phần đầu ra.

| Đợt | Soạn thêm | Sau đợt: N2 / TOEIC / câu | Token |
|---|---|---|---|
| 4 ✓ | 300 câu TOEIC, 100 từ N2 | 527 / 156 / 400 | ~50 nghìn |
| 5 ✓ | 312 từ TOEIC (đổi chỗ với đợt 6) | 527 / 468 / 400 | ~50 nghìn |
| 6 ✓ | 300 từ N2 | 827 / 468 / 400 | ~45 nghìn |
| 7 ✓ | 300 từ N2, 150 câu TOEIC | 1.127 / 468 / 550 | ~60 nghìn |
| 8 ✓ | 350 từ TOEIC | 1.127 / 818 / 550 | ~60 nghìn |
| 9 ✓ | 350 từ N2, 240 câu TOEIC | 1.477 / 818 / 790 | ~70 nghìn |
| 10 ✓ | 350 từ TOEIC | 1.477 / 1.168 / 790 | ~60 nghìn |
| 11 ✓ | 300 từ N2, 210 câu TOEIC | 1.777 / 1.168 / 1.000 | ~70 nghìn |
| 12 ✓ | 344 từ TOEIC, kiểm tra tổng, đóng gói APK | 1.777 / 1.512 / 1.000 | ~60 nghìn |

Tổng khoảng 525 nghìn token.

## Quy ước mỗi đợt

- Chủ điểm TOEIC: mở đủ khoảng 40 chủ điểm, mỗi chủ điểm khoảng 25 câu (14 chủ điểm cũ được bổ sung cho đủ).
- Khoảng 15% câu là dạng Part 6 (đoạn văn có chỗ trống); sau đợt 4 mới có 25/400 câu (khoảng 6%), các đợt sau cần tăng.
- Mỗi đợt: script kiểm tra 0 lỗi, unit test qua, mẫu 5% trong `docs/mau/`.
- Cách chạy tiếp: xem `SOAN_DU_LIEU.md`.
- Số thật sau lọc có thể lệch mục tiêu; nếu thiếu sẽ báo con số và lý do.
- Không có lượt rà độc lập (đã chốt), nên vẫn có thể còn lỗi nghĩa, Hán Việt hoặc câu nhiều đáp án.
