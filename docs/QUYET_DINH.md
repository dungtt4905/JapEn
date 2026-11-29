# Quyết định đã chốt (28/11/2026)

Bổ sung cho `spec.md`. Chỗ nào khác đặc tả thì theo file này.

## Chung

- Tên app: Kotori (小鳥, chim nhỏ; trước bản 1.3 là FunnyLanguage). Tên gói giữ nguyên `com.funnylanguage.app`:
  không đổi tên gói sau khi đã cài thật. Tên dự án, tên lớp và file khóa ký cũng giữ tên cũ.
- Máy đích: Redmi Note 14, Android 16.
- "Sao chép để hỏi AI": dùng mục thứ hai trong đặc tả (khung tiếng Việt, yêu cầu giải thích theo dạng câu,
  thêm dòng "Tôi đã chọn" sau khi trả lời, nút "Sao chép hỏi AI"). Bỏ mẫu tiếng Anh.
- Dữ liệu: giai đoạn 2–3 soạn thật các đợt nhỏ (200 từ N2, khoảng 50 từ TOEIC, 40 câu TOEIC, 10 mẫu N2);
  giai đoạn 5 soạn đầy đủ N2 và TOEIC.
- **Bỏ lượt rà thứ hai độc lập** (khác đặc tả, để tiết kiệm hạn mức). Vẫn có script kiểm tra tự động,
  nhưng script không phát hiện được nghĩa, Hán Việt hay furigana sai.
- Danh sách TOEIC/Business: dùng bản 1.2 từ trang gốc.

## Quy tắc học

- Tính chuỗi ngày: hoàn thành một phiên từ vựng, bộ ngữ pháp TOEIC, buổi ngữ pháp N2 hoặc đồng hồ đọc/nghe.
  Thoát giữa chừng không tính.
- Ngày nghỉ bù không cộng vào chuỗi; cứ 5 ngày có học thì thêm 1; đứt chuỗi thì số ngày nghỉ bù về lại 1.
- "Học hết phiên từ vựng của ngày": xong phiên đầu gồm đủ từ mới và mục ôn trong giới hạn.
  Phần ôn vượt giới hạn không chặn. Đổi mức giữa ngày thì tính theo mức mới trừ phần đã học;
  thói quen đã xong vẫn giữ.
- Đổi kỹ năng hôm nay sang kỹ năng khác lượt đang chờ: học xong thì vòng không tiến.
  Mỗi ngày chỉ tính một kỹ năng.
- Giới hạn ôn mức Tùy chỉnh: khu Nhật = 6 × từ mới; khu Anh = 6 × (từ mới + câu ngữ pháp); tối thiểu 20.
  Giới hạn ôn chỉ áp cho phiên từ vựng; câu ngữ pháp TOEIC đến hạn nằm trong số câu mỗi ngày.
- Ngữ pháp N2: mẫu mới làm 2 câu, câu đầu quyết định bậc; mẫu đến hạn làm 1 câu, xoay vòng trong 4 câu;
  luyện ngẫu nhiên không đổi lịch.
- Chuỗi ngày và cột mốc tính theo khu. Lịch tháng: "đủ" = 3/3, "một phần" = 1–2/3,
  "nghỉ bù" = không học gì nhưng có khu dùng ngày nghỉ bù.

## Kỹ thuật

- Tắt sao lưu tự động của Android. Nhập file sao lưu sẽ thay toàn bộ tiến độ sau khi xác nhận.
- Đồng hồ đọc/nghe dùng báo thức chính xác; nhắc học dùng WorkManager (có thể trễ khi máy tiết kiệm pin).
  Nếu app bị "buộc dừng", buổi học được ghi khi mở lại.
- minSdk 26. Test database chạy trên JVM bằng Robolectric (Android 16).

## Chi tiết tự quyết khi làm giai đoạn 2–3 (chưa hỏi, cần người dùng duyệt)

- Thử thách lấy từ yếu của cả khu (từng sai ít nhất 1 lần), sai nhiều nhất trước.
- "Từ hay sai" và "mẫu yếu": sai từ 2 lần. "Chủ điểm yếu" TOEIC: có câu sai, tỷ lệ đúng thấp nhất trước.
- Câu điền từ dùng đáp án ở dạng từ điển, có ghi chú trên màn hình và trong nội dung sao chép.
- "Sửa nghĩa" ẩn trên câu hỏi chưa trả lời (tránh lộ đáp án); câu TOEIC không có trường nghĩa để sửa.
- Mục sai trong buổi ngữ pháp cũng được hỏi lại một lượt; mẫu N2 hỏi lại bằng câu khác.
- Ngày nghỉ bù bị trừ lần lượt theo từng ngày bỏ lỡ; ngày đã bù vẫn hiện trên lịch dù sau đó đứt chuỗi.
- Mức Tùy chỉnh: đồng hồ chọn sẵn thời lượng "Thường".
- Khi một nửa thói quen TOEIC không còn gì để học (chỉ tiêu 0 hoặc hết nội dung) thì được ghi tự động
  lúc hoàn thành nửa còn lại.
- Thông báo hết giờ và đồng hồ làm ở giai đoạn 3; giờ nhắc học và màn Cài đặt ở giai đoạn 4.

## Chốt trong giai đoạn 5

- Ngữ pháp N2 tạm dừng ở 104 mẫu (thấp hơn mục tiêu 180–200 của đặc tả), theo yêu cầu người dùng.
- Ký bản phát hành bằng khóa riêng ở `%USERPROFILE%\FunnyLanguage-keys` (ngoài dự án).
  Cài đặt hằng ngày dùng bản release.

## Chi tiết giai đoạn 4

- Nhắc học mặc định tắt; giờ gợi ý: từ vựng N2 07:30, kỹ năng N2 20:00, TOEIC 12:30.
- Đang đếm giờ đọc/nghe thì không nhắc kỹ năng. Lời nhắc bị trễ sang ngày khác thì bỏ qua.
- File sao lưu (JSON) gồm toàn bộ bảng tiến độ và cài đặt, không gồm nội dung học.
- Khi nhập: đồng hồ đã quá giờ kết thúc không được khôi phục (không biết buổi đó có học hết không).
- Danh sách mục báo lỗi xuất ra CSV.
- WorkManager tự thêm quyền WAKE_LOCK, ACCESS_NETWORK_STATE, FOREGROUND_SERVICE.
  Không có quyền INTERNET nên app không truy cập mạng được.

## Giao diện (bản 1.2, ngày 28/11/2026)

- Bảng màu riêng cố định cho chế độ sáng và tối, không còn lấy màu theo hình nền máy.
- Khu Nhật dùng màu hồng đậm, khu Anh dùng xanh ngọc; kết quả đúng dùng xanh lá, sai dùng đỏ, luôn kèm ký hiệu ✓ ✗.
- Biểu tượng khai báo trong `ui/Icons.kt` (đường vẽ Material, Apache 2.0), không thêm thư viện.
- Nút thao tác của phiên học ghim ở đáy màn hình.
- Chưa kiểm tra giao diện mới khi tăng cỡ chữ.

## Nhắc cuối ngày (ngày 29/11/2026)

- Từ 23:00 đến hết ngày, còn thói quen chưa xong thì cứ 5 phút gửi một thông báo (23:00 … 23:55). Bật sẵn, tắt được trong Cài đặt.
- Không nhắc khi màn hình phiên từ vựng hoặc ngữ pháp đang mở trước mặt, hoặc đồng hồ đọc/nghe đang chạy.
  Đồng hồ tạm dừng, màn hình tổng kết phiên, tắt màn hình hay chuyển sang app khác thì vẫn nhắc.
- Dùng AlarmManager thay vì WorkManager. Trong khung nhắc dùng `setAlarmClock` để giữ đúng nhịp khi máy ngủ,
  nên thanh trạng thái hiện biểu tượng báo thức.
