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

## Chỉnh sửa thêm (ngày 29/11/2026)

- Chế độ tối thì chim đi ngủ (chim bay trên banner không hiện). Cú vẫn thức; chim phản ứng với câu trả lời,
  chúc mừng, màn chờ và chim trên nút nổi khi mở bảng cũng thức.
- Nút nổi hình chim trên mọi màn hình (trừ khi đang có hộp thoại): kéo thả để đổi chỗ, bấm để bật tắt
  chế độ tối, nhạc nền, tiếng chim, tiếng chạm. Mờ đi sau 3 giây không dùng; vị trí được ghi nhớ.
- Cây trong khối có năm kiểu mỗi khu, các khối liền nhau dùng kiểu khác nhau.
- Chuyển động chạy 20 khung mỗi giây và đứng yên sau 20 giây không chạm, để đỡ tốn pin.
- Khối của khu Nhật có cây anh đào chìm, khu Anh có cây xanh, ở góc dưới bên phải và nằm sau chữ.
- Giao diện tối có dây đèn (mép trên, banner, chân trang) và đom đóm; không có lá rơi. Đang học chỉ có
  vài bóng đèn mờ, không có đom đóm.
- Flashcard có nút "Sao chép hỏi AI"; chưa lật thẻ thì chỉ sao chép từ, không kèm cách đọc và nghĩa.
- Chạm banner màn chính để đổi sáng tối; Cài đặt có thêm lựa chọn "Theo máy".
- Thẻ khu học dùng cờ Nhật Bản và cờ Liên hiệp Anh.
- Nút "Dịch" trong phiên từ vựng giấu dòng gợi ý tiếng Việt (câu điền từ) cho đến khi trả lời.
  Câu "Chọn nghĩa" và "Chọn từ" vẫn có tiếng Việt vì đó là nội dung câu hỏi.
- Tiếng lá xào xạc khi chạm (không phải vuốt) màn hình, bật sẵn, tắt được; không áp dụng trong hộp thoại.

## Nhạc nền (ngày 29/11/2026)

- Người dùng tự chọn file nhạc trên máy; app không kèm nhạc, không đưa vào git, không cần quyền đọc bộ nhớ.
  Danh sách nhạc không nằm trong file sao lưu. Tắt cho đến khi chọn bài đầu tiên.
- Đồng hồ đọc/nghe đếm thì nhạc không tắt, kể cả khi tắt màn hình (dịch vụ chạy trước, có thông báo).
  Không đếm giờ thì rời app là dừng. Không tự bật nhạc từ nền.
- App khác đang phát thì không chen vào. Bị giành quyền phát hoặc rút tai nghe thì dừng đến khi mở lại app.
- Hết danh sách thì lặp lại. Nhớ bài và vị trí đang phát (ghi khi dừng và mỗi 5 giây).
- Chế độ im lặng không chặn nhạc nền (khác tiếng chim): người dùng đã chủ động bật, chỉnh bằng âm lượng.

## Tiếng chim (ngày 29/11/2026)

- Chạm vào chim, bấm nút chính, mở khu học, trả lời đúng hoặc sai và hoàn thành phiên thì có tiếng chim.
  Bật sẵn, tắt được trong Cài đặt. Máy để im lặng hoặc rung thì không kêu; không giành quyền phát âm.
- Âm được tổng hợp bằng code (`domain/BirdSong.kt`). Đặc tả loại file âm thanh và phát âm bài học;
  phần này chỉ là hiệu ứng, không thêm file.

## Nhắc cuối ngày (ngày 29/11/2026)

- Từ 23:00 đến hết ngày, còn thói quen chưa xong thì cứ 5 phút gửi một thông báo (23:00 … 23:55). Bật sẵn, tắt được trong Cài đặt.
- Không nhắc khi màn hình phiên từ vựng hoặc ngữ pháp đang mở trước mặt, hoặc đồng hồ đọc/nghe đang chạy.
  Đồng hồ tạm dừng, màn hình tổng kết phiên, tắt màn hình hay chuyển sang app khác thì vẫn nhắc.
- Dùng AlarmManager thay vì WorkManager. Trong khung nhắc dùng `setAlarmClock` để giữ đúng nhịp khi máy ngủ,
  nên thanh trạng thái hiện biểu tượng báo thức.

## Chủ đề tự import từ Excel (bản 1.6, ngày 29/11/2026)

- Người dùng tạo chủ đề (ví dụ N1), import từ vựng, quiz hoặc cả hai từ file `.xlsx` (sheet đầu, dòng 1 là tên cột).
  Giao diện theo khu tiếng Anh. Đây là ngoại lệ của yêu cầu "toàn bộ dữ liệu đóng gói trong app" trong đặc tả.
- File từ vựng có ba loại: Tiếng Nhật, Tiếng Anh, Ngôn ngữ khác; chỉ bắt buộc `Từ` và `Nghĩa`.
  Quiz một cấu trúc chung: `Câu hỏi`, `A`–`D`, `Đáp án` bắt buộc. Cột cụ thể: `domain/VocabFormat.kt`.
- Dòng lỗi bị bỏ, các dòng đúng vẫn nhập; xem trước rồi mới ghi. Mỗi câu quiz đúng 4 đáp án.
- Import lại: trùng Từ + Cách đọc (từ vựng) hoặc Câu hỏi + Ngữ cảnh + bộ đáp án (quiz) thì cập nhật và giữ tiến độ.
  Mục không còn trong file được giữ lại; muốn bỏ thì xóa cả chủ đề.
- Mỗi chủ đề có chỉ tiêu riêng (mặc định 10 từ mới, 10 câu mới mỗi ngày). Không tính vào chuỗi ngày,
  thói quen, nhắc học.
- Sao lưu định dạng 2 chứa cả chủ đề. Khôi phục file định dạng 1 giữ nguyên chủ đề đang có.
- Database lên version 2, chỉ thêm bảng. Đọc Excel bằng code riêng (`data/imports/Xlsx.kt`), không thêm thư viện.

## Cấp độ N1 (bản 1.8, ngày 30/11/2026)

- Chọn một cấp (N2 hoặc N1) ở lần mở đầu tiên; người đang dùng được hỏi một lần sau khi cập nhật. Đổi trong Cài đặt.
- Cấp quyết định từ mới, mẫu mới và số liệu tiến độ. Lịch ôn, từ hay sai, thử thách và mẫu yếu gồm mọi cấp đã học.
  Chỉ tiêu mỗi ngày dùng chung: đổi cấp giữa ngày không thêm lượt mới.
- Chuỗi ngày, thói quen, lịch kỹ năng không tách theo cấp.
- Từ N1 trùng ID với từ N2 bị bỏ khỏi N1 (người chỉ học N1 sẽ không gặp các từ này). Từ trùng trong file giữ dòng đầu,
  tính sau khi đã bỏ ký hiệu が/を, ngoặc. Mẫu `～にもまして` có ở cả hai cấp, tiến độ riêng.
- N1 mỗi từ một ví dụ; câu không xác định được đoạn chứa từ thì không có câu điền từ.
- Ngữ pháp N1: mỗi mẫu 2 câu hỏi (một mẫu gộp có 4); cột "Ngữ cảnh" của file nguồn là nhãn chủ đề nên không hiển thị.
- Nội dung N1 giữ nguyên theo file người dùng, chưa rà nghĩa. Furigana câu từ vựng gắn tự động, rà theo danh sách
  cặp chữ - cách đọc, không đọc lại từng câu.

## Theme Momiji cho N1 (ngày 30/11/2026)

- Đang học N1 thì mọi màn hình tiếng Nhật và thẻ tiếng Nhật ở màn chính đổi sang lá phong mùa thu: nền và thẻ màu ấm,
  màu nhấn đỏ cam, banner, cây trong khối, lá rơi. N2 giữ hoa anh đào; khu khác không đổi. Vẽ trong `ui/Momiji.kt`.

## Giờ bắt đầu nhắc cuối ngày (bản 1.9, ngày 30/11/2026)

- Người dùng chọn giờ bắt đầu nhắc liên tục trong Cài đặt (mặc định 23:00, muộn nhất 23:55). Từ giờ đó cứ 5 phút
  nhắc một lần đến hết ngày. Đổi giờ thì lời nhắc đang hiện bị gỡ. Giờ đã chọn nằm trong file sao lưu.

## Giao diện Giáng sinh (ngày 01/12/2026)

- Lựa chọn thứ ba cạnh Sáng và Tối: chọn trong Cài đặt, nút nổi, hoặc chạm banner màn chính (sáng, tối, Giáng sinh).
  Bật thủ công, không tự bật theo ngày. Chọn lại Sáng, Tối hoặc Theo máy thì tắt.
- Áp dụng cho mọi khu, phủ cả Momiji của N1. Bảng màu: xanh đêm #142B45, xanh thông #174E43, đỏ #B93642,
  vàng #E8B957, kem #F3EBDD; đầu thẻ Nhật đỏ, Anh và chủ đề riêng xanh thông, tiến độ vàng.
- Ba lớp: trời có trăng sao; rừng thông tuyết, cabin, quà, người tuyết; tuyết rơi thưa và sao thỉnh thoảng loé.
  Ba khối ở màn chính có dây đèn ở đầu; thân có cảnh tuyết, cây Noel sáng đèn và tuyết rơi, chừa dải đáy để không đè chữ. Xong phiên hoặc đạt mốc thì có pháo mừng.
- Vẽ trong `ui/Christmas.kt` (màu), `ui/ChristmasScene.kt` (cảnh), `ui/ChristmasEffects.kt` (chuyển động).

## Đánh dấu sao và sao chép chữ (ngày 01/12/2026)

- Ngôi sao bo góc ở bên trái thanh đáy màn học (từ, mẫu N2, câu TOEIC, quiz tự import) để ôn dày hơn; không có nút luyện riêng.
  Khoảng cách theo cấp 1 đến 6: bình thường 1, 3, 7, 14, 30, 60 ngày; mục sao 1, 2, 4, 6, 10, 14 ngày.
- Đánh dấu mục đang học thì lịch hẹn xa được kéo về ngày mai, giữ cấp. Bỏ sao giữ ngày hẹn. Mục chưa học chỉ vào danh sách.
- Bài đến hạn vượt giới hạn phiên: mục sao chọn trước, tối đa một nửa (trừ khi không đủ mục khác). TOEIC chung chỉ tiêu
  nên câu sao cũng tối đa một nửa khi còn câu thường hoặc câu mới.
- Đúng khi đang ở cấp 6 thì hỏi có bỏ sao không. Danh sách "Đánh dấu sao" nằm trong từng khu và từng chủ đề.
- Database 3 → 4 (thêm bảng item_mark). Sao lưu định dạng 3; khôi phục file cũ giữ nguyên các sao đang có.
- Trong phiên học, chữ thường bôi đen sao chép được. Chữ Nhật có furigana và nút đáp án thì nhấn giữ để mở hộp sao chép.

## Khu Logistics (bản 2.7, ngày 05/12/2026)

- Khu `Area.LOGI` theo lộ trình 6 mục, kế hoạch chi tiết ở `docs/KE_HOACH_LOGISTICS.md`. Nội dung do Claude soạn, chưa rà độc lập.
- Dùng chung bảng của khu Tiếng Anh với tiền tố `l:`, `lt:topic:`, `lq:`; không đổi database.
- Theme riêng: cảng biển pixel, hải âu, màu xanh thép và cam. Giữ cả khi bật Giáng sinh.
- Ẩn "Phố của chim" trong khu này.
- Lịch đọc sổ tay tự động (ngày 05/12/2026): 1 bài/ngày (Rảnh 2), nút "Đã đọc xong" cuối bài, việc đọc hiện ở màn chính
  nhưng không tính vào thói quen. Chi tiết ở `docs/KE_HOACH_LOGISTICS.md`.
- Quiz cuối bài Sổ tay Logistics (ngày 05/12/2026): 3 câu mỗi bài, tiền tố `lb:` với lịch ôn riêng như từ vựng,
  không tính vào chỉ tiêu câu luyện và thói quen. Chi tiết ở `docs/KE_HOACH_LOGISTICS.md`.
  Bản nội dung 45 (ngày 11/12/2026): người dùng thấy quiz ít và dễ, tăng lên 6 câu mỗi bài và làm câu khó hơn.
- Câu luyện Logistics mở theo bài đọc (ngày 05/12/2026): câu mới chỉ lấy từ bài đã đánh dấu đọc, câu đã làm vẫn ôn
  theo lịch. Bộ TOEIC và BJT không đổi.
- Khu BJT học theo sổ tay (ngày 11/12/2026, bản nội dung 46; thay câu "BJT không đổi" ở trên): bài → flashcard → quiz.
  Từ mới chỉ lấy từ bài đã đọc (bài đọc gần nhất đứng trước), câu luyện chỉ mở theo bài đã đọc, mỗi bài có 6 câu quiz
  cuối bài (tiền tố `bb:`). Thêm 3 bài cho Từ vựng trong câu, Đọc hiểu, Nghe hiểu (tổng 18 bài). Từ và câu đã học vẫn
  ôn theo lịch. Bài của từng từ ghi ở `content-src/bjt/lesson-words.txt`, quiz ở `content-src/bjt/review-001.txt`, bài
  của câu luyện ở mục `questions` trong `content-src/bjt/guide.json` (chủ điểm chỉ có một bài thì build tự gắn).
- Chống đoán đáp án (ngày 11/12/2026, bản nội dung 47): người dùng đoán được đáp án dù chưa hiểu.
  Trả lời đúng có nút "Mình đoán thôi": câu đó tính như sai và được hỏi lại. Đáp án nhiễu của quiz từ vựng lấy từ
  các từ đã gặp trước (tuần này, rồi cũ hơn), để đáp án đúng không phải từ duy nhất trông quen. Ngữ pháp và câu
  luyện có đáp án viết sẵn nên không tự đổi (dễ thành hai đáp án đúng). Đáp án sai của quiz cuối bài viết theo
  nguyên tắc chỉ lệch một chi tiết; build cảnh báo khi đáp án đúng hay dài nhất hoặc từ tuyệt đối dồn vào đáp án sai.
- Chọn chủ đề học (ngày 05/12/2026): lần mở app đầu tiên hỏi muốn học khu nào (ít nhất một); người đang dùng được hỏi
  một lần, khu đã từng học được chọn sẵn. Khu không chọn bị ẩn khỏi màn chính, không tính vào thói quen, chuỗi ngày,
  cột mốc, lời nhắc và nhắc cuối ngày; tiến độ vẫn giữ. Thêm/bớt trong Cài đặt → "Chủ đề đang học". Lịch thói quen
  tính lại theo các khu đang chọn, kể cả những ngày đã qua. Cấp độ JLPT chỉ hỏi khi có chọn tiếng Nhật. Lưu ở khóa
  `areas` của DataStore và trong bản sao lưu (bản sao lưu cũ không có thì giữ lựa chọn hiện tại).

## Khu tiếng Trung (HSK1)
- Dùng lại bảng `ja_word` (kana = pinyin, hanViet = âm Hán Việt) và cú pháp `漢字{cách đọc}` cho pinyin; không đổi schema.
- Pinyin gắn tự động và kiểm tra bằng công cụ, không gõ tay; ghi theo cách đọc thực tế (biến điệu).
- Đọc chữ bằng giọng zh-CN đọc thẳng chữ Hán, không đọc pinyin.
- Từ chức năng (trợ từ, giới từ, liên từ, thán từ) gộp một nhóm khi chọn đáp án nhiễu vì mỗi loại quá ít từ.
- Nội dung do Claude soạn, chưa có người thẩm định: xem docs/KE_HOACH_TIENG_TRUNG.md.

## Chiết tự tiếng Nhật (bản 2.20, ngày 11/12/2026)
- Nguồn: 3 file PDF chiết tự (bản scan) trong `docs/chiet_tu_tieng_nhat/`, không đưa vào git. File N3 và N2 vào cấp N2
  (995 chữ), file N1 vào cấp N1 (530 chữ). Chép tay vào `content-src/ja/kanji/`, đóng gói bằng `tools/content/kanji.mjs`.
- **Mẹo ghi nhớ giữ nguyên văn**, kể cả lỗi chính tả, dấu và ngoặc trống. Không sửa, không rút gọn, không gom chỗ nghi
  sai. Chữ lặp trong cùng một cấp gộp làm một và hiện cả hai mẹo. Dữ liệu khác cũng theo tài liệu; On ghi `0` hiện là
  "không có". Ba ô nghĩa bị cắt trong bản scan được viết đủ: 軒, 曽, 適.
- Học bằng thẻ lật và quiz hai chiều; mẹo hiện sau khi trả lời, không dùng làm đề vì nhiều mẹo chứa đáp án. Lịch ôn
  1, 3, 7, 14, 30, 60 ngày như từ vựng, có đánh dấu sao. Chữ mới mỗi ngày 3/6/10 (Bận/Thường/Rảnh).
- Không tính vào thói quen và chuỗi ngày.
- Bản chép đã soát lại cột mẹo bằng mắt một lượt, nhưng chưa có người thứ hai đối chiếu.
