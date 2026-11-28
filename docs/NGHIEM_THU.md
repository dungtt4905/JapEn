# Nghiệm thu bản 1.0 (ngày 28/11/2026)

File cài: `dist/FunnyLanguage-1.0.apk` (không đưa vào git). Nội dung phiên bản 30. Ký bằng khóa riêng ngoài dự án.

## Dữ liệu

| Loại | Số thật | Mục tiêu | Kết quả |
|---|---|---|---|
| Từ N2 | 1.777 | 1.700–1.800 | đạt |
| Từ TOEIC | 1.512 | khoảng 1.500 | đạt |
| Câu ngữ pháp TOEIC | 1.000 (175 câu Part 6) | khoảng 1.000 | đạt |
| Chủ điểm TOEIC | 40 | khoảng 40 | đạt |
| Mẫu ngữ pháp N2 | 104 | 180–200 | **chưa đạt**, người dùng quyết định tạm dừng |

## Tiêu chí nghiệm thu trong đặc tả

| Tiêu chí | Trạng thái |
|---|---|
| Chế độ máy bay | **Chưa thử trên máy.** APK không xin quyền INTERNET |
| Dữ liệu đạt mục tiêu, script không lỗi | **Một phần:** thiếu ngữ pháp N2; script 0 lỗi |
| Unit test (ôn, giới hạn ôn, lịch kỹ năng, đếm ngược, chuỗi ngày) | Đạt, 125/125 |
| Cập nhật nội dung, cài đè không mất tiến độ | Có unit test cho nạp nội dung; đã cài đè nhiều lần trên máy nhưng chưa đối chiếu tiến độ thật |
| Xuất sao lưu, xóa app, cài lại, nhập | Có unit test; **chưa thử trên máy** |
| Furigana trên màn hình nhỏ và khi tăng cỡ chữ | Tăng cỡ chữ: **người dùng bỏ qua** |
| Hai khu học không trộn dữ liệu | Thiết kế theo ID riêng từng khu, có unit test |
| Màn hình nguồn và giấy phép | Có |
| Nút sao chép | Có unit test; người dùng đã kiểm tra |
| Lịch thói quen khớp nhật ký, qua nửa đêm, sau nhập sao lưu | Có unit test; chưa thử trên máy |
| Đếm ngược khi tắt màn hình hoặc đóng app | Đã thử một lần (đang cắm USB), có rung. **Chưa thử khởi động lại máy** |

## Chưa làm so với đặc tả

- Lượt rà thứ hai độc lập cho nghĩa, Hán Việt, furigana và câu nhiều đáp án: người dùng bỏ để tiết kiệm token.
  Mỗi đợt chỉ tự soát chọn lọc, nên dữ liệu có thể còn lỗi. Dùng nút "Báo nghi sai" khi gặp.
- Part 6 mỗi đoạn chỉ có một chỗ trống.

## Cách thử các mục còn lại trên điện thoại

1. **Máy bay:** bật chế độ máy bay, mở app, học một phiên từ vựng, làm câu ngữ pháp, chạy đồng hồ.
2. **Sao lưu:** học vài mục. Cài đặt → xuất sao lưu, lưu file vào Tải xuống. Ghi lại số "Đang học" và chuỗi ngày.
   Gỡ app, cài lại APK (MIUI sẽ hỏi xác nhận), nhập sao lưu, so lại các số.
3. **Nhắc học:** đặt giờ nhắc cách hiện tại 2–3 phút cho một thói quen chưa xong, thoát app, chờ thông báo.
4. **Khởi động lại:** chạy đồng hồ 10 phút, khởi động lại máy, đợi hết giờ; kiểm tra có thông báo và chỉ ghi một buổi.

Trên MIUI, nếu thông báo không đến: bật "Tự khởi chạy" và đặt tiết kiệm pin "Không hạn chế" cho app.
