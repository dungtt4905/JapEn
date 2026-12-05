# Nghiệm thu bản 1.2 (ngày 28/11/2026)

File cài: `dist/FunnyLanguage-1.2.apk` (không đưa vào git). Nội dung phiên bản 31. Ký bằng khóa riêng ngoài dự án.

## Dữ liệu

| Loại | Số thật | Mục tiêu | Kết quả |
|---|---|---|---|
| Từ N2 | 1.777 | 1.700–1.800 | đạt |
| Từ TOEIC | 1.512 | khoảng 1.500 | đạt |
| Câu ngữ pháp TOEIC | 1.000 (175 câu Part 6) | khoảng 1.000 | đạt |
| Chủ điểm TOEIC | 40 | khoảng 40 | đạt |
| Mẫu ngữ pháp N2 | 183 | 180–200 | đạt |

## Tiêu chí nghiệm thu trong đặc tả

| Tiêu chí | Trạng thái |
|---|---|
| Chế độ máy bay | Đạt trên Redmi Note 14: từ vựng, ngữ pháp TOEIC, ngữ pháp N2, đồng hồ đọc. Nghe hiểu chưa thử riêng. APK không xin quyền INTERNET |
| Dữ liệu đạt mục tiêu, script không lỗi | Đạt về số lượng; script 0 lỗi |
| Unit test (ôn, giới hạn ôn, lịch kỹ năng, đếm ngược, chuỗi ngày) | Đạt, 125/125 |
| Cập nhật nội dung, cài đè không mất tiến độ | Có unit test cho nạp nội dung; đã cài đè nhiều lần trên máy nhưng chưa đối chiếu tiến độ qua một lần cài đè |
| Xuất sao lưu, xóa app, cài lại, nhập | Đạt trên máy: xuất, gỡ app, cài lại, nhập; ba màn thống kê giống hệt (8 mục tiến độ, 12 lượt ôn, 3 buổi) |
| Furigana trên màn hình nhỏ và khi tăng cỡ chữ | Tăng cỡ chữ: **người dùng bỏ qua** |
| Hai khu học không trộn dữ liệu | Thiết kế theo ID riêng từng khu, có unit test |
| Màn hình nguồn và giấy phép | Có |
| Nút sao chép | Có unit test; người dùng đã kiểm tra |
| Lịch thói quen khớp nhật ký, qua nửa đêm, sau nhập sao lưu | Có unit test; trên máy khớp sau khi học và sau khi nhập sao lưu. Qua nửa đêm chưa thử trên máy |
| Đếm ngược khi tắt màn hình hoặc đóng app | Đạt: chế độ máy bay, khởi động lại máy, không mở app; thông báo lúc 21:06:19 (hạn 21:06:10), ghi đúng 10 phút đọc |

## Chưa làm so với đặc tả

- Lượt rà thứ hai độc lập cho nghĩa, Hán Việt, furigana và câu nhiều đáp án: người dùng bỏ để tiết kiệm token.
  Mỗi đợt chỉ tự soát chọn lọc, nên dữ liệu có thể còn lỗi. Dùng nút "Báo nghi sai" khi gặp.
- Part 6 mỗi đoạn chỉ có một chỗ trống.

## Kết quả thử trên máy ngày 28/11/2026

Bốn mục (chế độ máy bay, sao lưu và cài lại, nhắc học, khởi động lại) đã đạt. Nhắc học đến đúng giờ đặt (20:55:03) khi app đã thoát về màn hình chính.
Các lần thử đều cắm USB. Chưa thử khi rút cáp lâu và máy tiết kiệm pin, chưa thử vuốt đóng app rồi chờ nhắc học.

## Bản 1.3 (ngày 29/11/2026)

File cài: `dist/Kotori-1.3.apk`. Đổi tên thành Kotori, logo mới, thêm nhắc cuối ngày. Unit test 129/129.

Trên Redmi Note 14: cài đè lên 1.2 thành công, chuỗi ngày và việc đã làm trong ngày vẫn còn; tên và biểu tượng mới
hiện đúng ở trang thông tin app; báo thức nhắc cuối ngày đã đặt lúc 23:00.
Chưa thử trên máy: thông báo thật từ 23:00, nhịp 5 phút khi tắt màn hình, tạm ngưng khi đang học.

## Bản 1.4 (ngày 29/11/2026)

File cài: `dist/Kotori-1.4.apk`. Giao diện rừng và chim, tiếng chim và tiếng lá, nhạc nền từ file trên máy,
nút nổi bật tắt nhanh, một số chỉnh sửa khác (xem `QUYET_DINH.md`). Unit test 140/140. APK không xin quyền INTERNET.

Đã cài `Kotori-1.4.apk` đè lên 1.3 trên Redmi Note 14, app mở được. Đã thấy trên máy (trên các bản dựng trong ngày,
cùng mã nguồn trước khi tăng số phiên bản): cài đè giữ
tiến độ; giao diện sáng và tối ở màn chính; chim ngủ khi tối; nút nổi hiện; sau khi không chạm thì app ngừng vẽ.

Chưa kiểm tra trên máy: nghe tiếng chim và tiếng lá, phát nhạc nền bằng file thật (kể cả tắt màn hình khi đồng hồ
đếm, nhớ vị trí), mở bảng và kéo nút nổi, nút "Dịch", sao chép trên flashcard, thông báo nhắc từ 23:00.

## Bản 1.5 (ngày 29/11/2026)

File cài: `dist/Kotori-1.5.apk`. Nhạc nền: chạm vào tên bài trong Cài đặt để phát bài đó, bài đang phát được đánh dấu;
hết bài vẫn chuyển sang bài tiếp theo như trước. Unit test 140/140.

Đã cài đè lên điện thoại bản dựng release cùng mã nguồn trước khi tăng số phiên bản (còn ghi 1.4).

Chưa cài `Kotori-1.5.apk` lên máy. Chưa kiểm tra trên máy: chọn bài khi nhạc đang bật và đang tắt, tự chuyển bài
khi hết bài.

## Bản 1.6 (ngày 29/11/2026)

File cài: `dist/Kotori-1.6.apk`. File Excel mẫu: `dist/mau-excel/`. Chủ đề tự import từ Excel (xem `QUYET_DINH.md`).

Đã kiểm tra trên máy tính: unit test (gồm nâng database 1 → 2 giữ tiến độ); Excel 16 mở được file mẫu và app đọc
được file Excel lưu lại; đi qua các màn hình chủ đề, import, flashcard, trắc nghiệm, quiz bằng Robolectric.

Đã cài `Kotori-1.6.apk` đè lên bản đang dùng trên điện thoại: app mở được, log không có lỗi thoát.

Chưa kiểm tra trên điện thoại: tiến độ cũ sau khi cài đè (mới kiểm tra bằng unit test), chọn file và tải file mẫu
qua trình chọn file của máy, đọc `.xlsx` bằng bộ đọc XML của Android.

## Bản 1.7 (ngày 30/11/2026)

File cài: `dist/Kotori-1.7.apk`. Màn hình import tự cuộn tới khung xem trước, thông báo và kết quả; thông báo lỗi
chữ đỏ.

Đã kiểm tra trên máy tính: unit test và build bản release.

Đã kiểm tra trên điện thoại (bản dựng cùng mã nguồn, còn mang số 1.6): file sai tên cột hiện lỗi đỏ trong tầm nhìn;
chọn `BJT.xlsx` thì khung xem trước tự hiện (348 mục). Trên bản 1.6 đã nhập được 348 từ từ file này.

Chưa cài `Kotori-1.7.apk` lên điện thoại. Chưa kiểm tra trên điện thoại: tự cuộn tới thông báo "Đã nhập".

## Bản 1.8 (ngày 30/11/2026)

File cài: `dist/Kotori-1.8.apk`. Thêm cấp độ N1 (2.918 từ, 100 mẫu ngữ pháp, 202 câu hỏi), chọn cấp ở lần mở đầu
và đổi trong Cài đặt. Database 2 → 3, nội dung phiên bản 32.

Đã kiểm tra trên máy tính: 164 unit test (gồm nâng database 2 → 3 giữ tiến độ, lọc từ và mẫu theo cấp), test
script nội dung, build bản release; APK ký cùng khóa với 1.7, không xin quyền Internet.

Đã cài đè lên Redmi Note 14 đang dùng 1.7: app mở được, hiện màn chọn cấp độ, log không có lỗi thoát.

Chưa kiểm tra trên điện thoại: tiến độ cũ sau khi chọn cấp (mới kiểm tra bằng unit test), phiên từ vựng và ngữ pháp
N1, hiển thị furigana N1, đổi cấp trong Cài đặt, tốc độ mở khu tiếng Nhật với danh sách từ lớn hơn.

## Bản 1.9 (ngày 30/11/2026)

File cài: `dist/Kotori-1.9.apk`. Theme Momiji cho N1; chọn được giờ bắt đầu nhắc liên tục (mặc định 23:00).

Đã kiểm tra trên máy tính: unit test, build bản release; dựng ảnh khu tiếng Nhật theme Momiji (sáng, tối, thẻ mẫu)
và màn chọn cấp độ.

Đã cài đè lên Redmi Note 14 đang dùng 1.8: app mở được, log không có lỗi thoát, màn chọn cấp độ hiện thẻ N1 theme
lá phong, báo thức nhắc cuối ngày đặt lúc 23:00.

Chưa kiểm tra trên điện thoại: theme N1 ở khu học, phiên học, đồng hồ và màn chính; đổi giờ nhắc trong Cài đặt và
thông báo thật theo giờ đã chọn.

## Bản 2.0 (ngày 01/12/2026)

File cài: `dist/Kotori-2.0.apk`. Thêm giao diện Giáng sinh cạnh Sáng và Tối.

Đã kiểm tra trên máy tính: 168 unit test (gồm lưu và khôi phục lựa chọn Giáng sinh, tương phản chữ), lint không lỗi,
build bản release; APK ký cùng khóa với 1.9, không xin quyền Internet. Dựng ảnh màn chính (rộng 320dp, 393dp, 800dp)
và khu tiếng Nhật; sau lần chỉnh cuối cây ở khối Chủ đề của tôi chưa dựng ảnh lại.

Đã cài đè lên Redmi Note 14: app mở được, log không có lỗi thoát.

Chưa kiểm tra: pháo mừng, màn đang học, Cài đặt và cấp N1 ở giao diện Giáng sinh; độ mượt và pin trên máy thật.

## Bản 2.1 (ngày 02/12/2026)

File cài: `dist/Kotori-2.1.apk`. Đánh dấu sao để ôn dày hơn; sao chép chữ trong phiên học. Database 3 → 4,
sao lưu định dạng 3: cài bản này rồi thì không quay về 2.0 được nếu không xóa dữ liệu.

Đã kiểm tra trên máy tính: 178 unit test (gồm nâng database 3 → 4 giữ tiến độ, lịch ôn mục sao, khôi phục file
sao lưu cũ), lint không lỗi, build bản release; APK ký cùng khóa với 1.9, không xin quyền Internet. Giả lập nhấn
giữ đáp án và câu tiếng Nhật mở hộp sao chép, chạm đáp án vẫn chọn đúng.

Đã cài đè `Kotori-2.1.apk` lên Redmi Note 14 (ngày 02/12/2026): app mở được, log không có lỗi thoát. Người dùng
đã dùng thử tiến độ cũ, đánh dấu sao và sao chép chữ trên máy và xác nhận ổn.

## Bản 2.2 (ngày 03/12/2026)

File cài: `dist/Kotori-2.2.apk`. Phiên âm IPA (giọng Mỹ) cho 1.512 từ TOEIC; nút loa đọc từ và câu ví dụ bằng bộ
đọc văn bản của máy, cho cả tiếng Anh và tiếng Nhật (tiếng Nhật đọc theo furigana). Nội dung phiên bản 33,
database 4 → 5 (thêm cột phiên âm): cài bản này rồi thì không quay về 2.1 được nếu không xóa dữ liệu.

Đã kiểm tra trên máy tính: 181 unit test (gồm nâng database 4 → 5 giữ tiến độ, mọi từ TOEIC có phiên âm, đổi
furigana sang chữ để đọc), build bản release; APK ký cùng khóa với 2.1, không xin quyền Internet. Chưa chạy lint.

Đã cài đè `Kotori-2.2.apk` lên Redmi Note 14 (ngày 03/12/2026): app mở được, log không có lỗi thoát, bộ đọc mặc định
là Google. Người dùng đã dùng thử trên máy và xác nhận ổn.

Còn giới hạn: phiên âm lấy từ ipa-dict, mới sửa tay khoảng 35 từ đọc khác nhau theo từ loại, có thể còn sai trọng
âm; loa ở mặt trước flashcard tiếng Nhật làm lộ cách đọc nếu bấm.

## Bản 2.3 (ngày 04/12/2026)

File cài: `dist/Kotori-2.3.apk`. Sổ tay ngữ pháp tiếng Anh: 80 bài cho đủ 40 chủ điểm TOEIC. Chủ điểm rộng được tách
thành nhiều bài (12 thì, 7 bài câu điều kiện, 4 bài bị động...), có công thức, ví dụ có nút loa, mẹo và bẫy, hình minh
họa (trục thời gian, thanh so sánh, sơ đồ chuyển câu, tô màu thành phần câu, vị trí giới từ). Bấm vào chủ điểm ở
màn quiz ngữ pháp, ở thống kê chủ điểm, hoặc mở thẻ "Sổ tay ngữ pháp" ở khu Tiếng Anh. Câu thuộc chủ điểm nhiều bài
mở đúng bài của nó. Giao diện Giáng sinh đổi từ nền đêm sang ngày tuyết sáng, đèn LED nhiều màu vẫn nhấp nháy.
Nội dung sổ tay đọc thẳng từ assets, không đổi database.

Đã kiểm tra trên máy tính: 185 unit test (gồm mọi chủ điểm có bài, mọi câu của chủ điểm nhiều bài được gắn đúng bài,
hình vẽ có số liệu hợp lệ), build bản release. Chưa chạy lint cho phần giao diện Giáng sinh mới.

Đã cài đè `Kotori-2.3.apk` lên Redmi Note 14 (ngày 04/12/2026): app mở được, log không có lỗi thoát; đã xem sổ tay,
các bài Hiện tại hoàn thành, Bị động, Giới từ nơi chốn, Hòa hợp chủ ngữ, và giao diện Giáng sinh mới. Người dùng
xác nhận ổn.

Còn giới hạn: nội dung bài do Claude soạn, chưa có lượt rà độc lập.

## Bản 2.4 (ngày 05/12/2026)

File cài: `dist/Kotori-2.4.apk`. Phiên từ vựng có nút "Đọc" cạnh Furigana và Dịch: bật thì đọc từ ngay khi lật thẻ
(từ mới và flashcard ôn), mặc định bật, lưu trong cài đặt và bản sao lưu. Thẻ "Đánh dấu sao" ở khu học chỉ còn tóm
tắt (số mục theo loại, số mục đến hạn, số mục chờ hỏi bỏ sao); bấm vào mở màn danh sách riêng có lọc theo loại, ô tìm
(từ 8 mục) và danh sách cuộn lười. Chủ đề tự import dùng cùng màn này. Bỏ thẻ "Lịch ôn" và nút Furigana ở trang khu
tiếng Nhật (vẫn còn trong phiên học và Cài đặt). Icon loa vẽ lại bo tròn, nút loa có nền tròn nhạt. Gồm cả thanh đáy
trang chủ (Thói quen, Cài đặt) và các chỉnh giao diện sau bản 2.3. Không đổi database.

Đã kiểm tra trên máy tính: 185 unit test, build bản release ký cùng khóa. Chưa chạy lint; chưa có test cho màn đánh
dấu sao mới và việc tự đọc.

Đã cài đè `Kotori-2.4.apk` lên máy (ngày 05/12/2026), máy báo đúng phiên bản 2.4. Chưa được người dùng xác nhận.

Còn giới hạn: màn sao của chủ đề có tiêu đề chung "Chủ đề", chưa hiện tên chủ đề; trên máy hẹp (khoảng 360dp) ba nút
ở thanh trên phiên tiếng Nhật có thể chật.

## Bản 2.5 (ngày 05/12/2026)

File cài: `dist/Kotori-2.5.apk`. Thẻ "Trò chơi" ở khu học gom ba trò, có thêm hai trò mới:

- **Hành trình**: bản đồ pixel cuộn dọc qua 5 vùng (Đồng cỏ, Rừng anh đào, Bờ biển, Núi đá, Xứ tuyết). Mỗi chặng 5
  câu xoay vòng nghĩa → từ, từ → nghĩa, kanji → cách đọc; đúng từ 3 câu thì qua, 1–3 sao. Mỗi ngày mở 3 chặng mới,
  chặng cũ chơi lại lấy sao. Cứ 3 chặng nhặt một món cho tổ chim (24 món).
- **Chữ rơi**: nghĩa rơi với tốc độ không đổi, chạm đúng từ trước khi chạm đất, 3 tim, nhân điểm theo chuỗi. Khu
  tiếng Nhật: chọn đúng kanji thì hỏi tiếp cách đọc (sai chỉ mất chuỗi). Nền pixel art; mùa lễ hội là cảnh Giáng sinh.

Từ trả lời sai trong cả hai trò được hẹn ôn vào ngày mai. Tiến độ và kỷ lục lưu trong cài đặt (chưa nằm trong bản sao
lưu). Xoá kỷ lục cũ của trò "Chim vượt rừng" đã gỡ. Không đổi database.

Đã kiểm tra trên máy tính: 213 unit test, build bản release ký cùng khóa. Chưa chạy lint; chưa có test giao diện cho
hai trò mới.

Đã cài đè `Kotori-2.5.apk` lên máy (ngày 05/12/2026), máy báo đúng phiên bản 2.5. Đã chơi thử cả hai trò trên máy
trong lúc làm; chưa được người dùng xác nhận bản cuối.

Còn giới hạn: nền ban đêm (đom đóm) của Chữ rơi chưa xem trên máy; trên màn bản đồ Hành trình, uiautomator không đọc
được giao diện vì hoạt ảnh chạy liên tục.

## Bản 2.6 (ngày 05/12/2026)

File cài: `dist/Kotori-2.6.apk`. Nội dung phiên bản 34.

- **Khu Tiếng Nhật thương mại (BJT)**, mục tiêu J2, tách riêng lịch ôn, lượng học, chuỗi ngày và thói quen: 561 từ
  thương mại (không trùng N2), 201 câu luyện trong 14 chủ điểm (kính ngữ, tình huống công sở, email, đọc hiểu,
  18 câu nghe hiểu đọc bằng giọng máy), sổ tay kính ngữ 15 bài. Thẻ ở màn hình chính ghi "Tiếng Nhật BJT".
- **Phố của chim**: nghe khách nói rồi phục vụ (điền phiếu, trả tiền, chỉ đường), 7 nơi mở dần bằng xu. Khu BJT có
  Quầy lễ tân, Ghi lời nhắn, Đặt văn phòng phẩm, Đặt phòng họp.

Database 5 → 6 (thêm cột `listening` cho câu hỏi). Ngày "đủ" chỉ đòi thói quen BJT khi đã từng học khu BJT.

Đã kiểm tra trên máy tính: 222 unit test, build bản release ký cùng khóa. Chưa chạy lint; chưa có test giao diện cho
khu BJT và Phố của chim.

Đã cài đè `Kotori-2.6.apk` lên máy (ngày 05/12/2026), máy báo đúng phiên bản 2.6. Đã thử trên máy: trang khu BJT,
một câu luyện kính ngữ kèm giải thích và sổ tay, nơi Ghi lời nhắn của Phố của chim; chưa được người dùng xác nhận
bản cuối.

Còn giới hạn: nội dung BJT do Claude soạn, chưa có lượt rà độc lập; câu nghe hiểu chưa nghe thử trên máy; chưa chơi
hết từng nơi của Phố của chim ở khu BJT.
