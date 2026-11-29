# Kế hoạch giao diện "rừng và chim"

Theo tên Kotori và logo chú chim. Giữ nguyên bố cục, luồng học và hai màu khu học (hồng cho tiếng Nhật,
xanh ngọc cho tiếng Anh). Hình vẽ bằng Canvas hoặc vector trong app, không thêm ảnh hay thư viện.

## Đợt 1: nền tảng

- Bảng màu rừng: sáng là nền xanh lá nhạt, tối là rừng đêm; màu phụ là màu vỏ cây.
- Đầu màn hình chính: khung cảnh rừng (ngày ở chế độ sáng, đêm ở chế độ tối), chim đậu trên cành,
  lời chào theo giờ và lời khen khi xong hết việc hôm nay.
- Chim xuất hiện khi chúc mừng: tổng kết phiên, hết giờ đọc/nghe, mốc chuỗi ngày.

## Đợt 2: thói quen thành cây

- Chuỗi ngày hiện bằng cây lớn dần thay cho ngọn lửa: hạt giống (0 ngày), mầm (từ 1), cây non (từ 7),
  cây lớn (từ 30). Đứt chuỗi thì cây về hạt giống.
- Lịch tháng dùng hình lá cho ngày xong đủ và xong một phần.

## Đợt 3: chi tiết

- Đồng hồ đọc/nghe: vòng đếm ngược nằm trong tổ chim.
- Chim nhỏ đi dọc thanh tiến độ của phiên học.
- Lời nhắc học và nhắc cuối ngày viết theo giọng chú chim.

## Đợt A–D: cả app một khu rừng (duyệt ngày 29/11/2026)

Yêu cầu: không quá dày đặc, vẫn rõ chủ đề, chuyển động nhẹ, mỗi khu học có chim và cảnh riêng.

- Chim (`ui/Birds.kt`): Kotori (nhân vật chính), chim vành khuyên mejiro (khu Nhật), chim cổ đỏ robin (khu Anh),
  cú mèo (Cài đặt, Nguồn). Tư thế: đậu, ngủ, vui, nghiêng đầu, bay.
- Cảnh (`ui/Scenes.kt`, `ui/Landscape.kt`): rừng thông; Nhật có Phú Sĩ, torii, tre, anh đào; Anh có đồi, sồi,
  hàng rào, suối. Cảnh nằm sau nội dung; khi đang học thì mờ hơn và không có lá rơi.
- Chuyển động: chim nhún và chớp mắt, cánh hoa hoặc lá rơi (ban đêm là đom đóm), lá bung khi trả lời đúng.
  Tắt hiệu ứng chuyển động trong cài đặt máy thì mọi hình đứng yên.
- A: màn chính (nền rừng, chim trên banner và thẻ, nút biển gỗ). B: trang hai khu học (banner, cây tiến độ,
  cột lịch ôn thành cây). C: phiên học (flashcard khung gỗ, chim phản ứng, đàn chim ở tổng kết, tổ chim).
  D: Thói quen, Cài đặt, Nguồn, màn chờ.
- Khác kế hoạch đã trình: tiêu đề trang dùng chim thay cho dây leo; hộp thoại nhỏ (sửa nghĩa, báo lỗi, chọn giờ)
  chỉ theo bảng màu.
