# Kế hoạch khu tiếng Trung (HSK1)

Khu mới `Area.ZH` cho người mới hoàn toàn. Mô hình giống khu Logistics: sổ tay có lịch đọc, quiz cuối bài, câu luyện mở dần theo bài đã đọc.

## Lộ trình (27 bài, 6 nhóm)
1. Phát âm: pinyin, bốn thanh, thanh mẫu, vận mẫu, biến điệu.
2. Chữ Hán: giản thể và Hán Việt, nét, bộ thủ.
3. Ngữ pháp: 10 bài (是, 吗/呢, 很, 不/没, lượng từ, thời gian, 有/在, 想/会/能, 了, 的).
4. Hội thoại: 7 bài (chào, giới thiệu, gia đình, mua sắm, giờ giấc, ăn uống, thời tiết).
5. Ôn và thi thử.

## Nội dung hiện có
- 149 từ HSK1 (`content-src/zh/words-001..006.txt`), 2 ví dụ mỗi từ.
- 81 câu quiz cuối bài (`review-001.txt`), 96 câu luyện (`questions-001.txt`, 22 câu nghe).
- Sổ tay `guide.json`. Mục `unlock` ánh xạ chủ điểm → bài cần đọc xong.

## Cách làm
- Chỉ viết chữ Hán thường; `tools/content/zh.mjs` gắn pinyin từ bảng từ (các file words + `lexicon.tsv`), kiểm tra dấu thanh, số âm tiết, biến điệu 不/一/3+3.
- Chữ chưa có trong bảng sẽ báo lỗi khi build: thêm vào `lexicon.tsv`.
- Dữ liệu dùng lại bảng `ja_word`, `toeic_*`, không đổi schema.

## Chưa làm / cần người xem
- Âm Hán Việt và nghĩa do Claude soạn, chưa được người bản ngữ hoặc giáo viên thẩm định. Một số chữ hiếm (喂, 她, 爸, 很, 吃, 喝, 这, 呢, 没) cần kiểm tra.
- Chưa có khối `sounds` và `tones` (vẽ đường thanh điệu, bấm nghe) trong sổ tay: hiện dùng bảng `formula`.
- Chưa có theme riêng (Scene.CHINA, cờ, màu); khu dùng giao diện chung.
- Cấu trúc đề HSK1 ghi theo hiểu biết chung, cần đối chiếu thông báo chính thức mới nhất.
- Nội dung HSK2 trở lên chưa có.

## Cập nhật theo giáo trình New HSK Course 1 (HSK 3.0 cấp 1)
- Tham khảo (không chép nguyên văn): `docs/tham-dinh/hsk-course-1.md`, `hsk-course-1-workbook.md`, `tong-hop-tu-vung.md`. Bảng từ cuối sách bị OCR mất dòng, chỉ đọc được khoảng 200 từ.
- Từ vựng: 149 → 283 từ (words-007..009), thêm các từ trong sách còn thiếu và từ chức năng. Câu ví dụ tự soạn.
- Ngữ pháp: thêm nhóm "Ngữ pháp theo giáo trình" 9 bài (số và tiền, câu vị ngữ danh từ, liên động, 吧/别/比, phó từ, phương vị, chính phản, 可以/一下/hai tân ngữ, 了/太…了), kèm 27 câu quiz và 24 câu luyện.
- Còn thiếu so với sách: khoảng 160 từ trong tệp tổng hợp (440 từ), chưa có hội thoại theo từng bài của sách, chưa có bài tập kiểu workbook (nghe điền thanh mẫu, vận mẫu).

## Việc còn lại (ghi ngày 2026-12-06)
- HSK 2 (cấp 2): chưa bắt đầu. Cần chốt dùng chuẩn HSK 2.0 (150 từ cấp 2) hay HSK 3.0 (cấp 2 của giáo trình tiếp theo) trước khi soạn.
- Cấp 1 còn thiếu: khoảng 160 từ trong `tong-hop-tu-vung.md`, hội thoại theo bài của sách, bài tập kiểu workbook, ngữ pháp tách động từ.
- Chưa có theme riêng, khối `sounds`/`tones` trong sổ tay.
- Nội dung do Claude soạn, chưa thẩm định lần hai sau các đợt bổ sung (words-007..009, 9 bài ngữ pháp mới).
- Bản đã cài trên máy: 2.10 (cấp 1, 283 từ, 36 bài).

## HSK 4 (bản 2.15, ghi ngày 2026-12-06)
- Từ vựng: 459 từ mới (`words-h4-001..003.txt`, cấp lưu `Z4`). Bảng HSK 4 bạn cung cấp có ~530 từ đã nằm ở HSK 2/3 nên giữ ở cấp cũ (ID `chữ:pinyin` không được trùng); bỏ 干, 着 (zháo), 重 (chóng) vì lệch cách đọc với bảng từ sẵn có, và 4 hậu tố (感, 性, 者, 之).
- Ngữ pháp: 11 bài (`zh4-g-*`, 4 nhóm `h4gram1..4`) kèm 41 câu quiz và 54 câu luyện. Bảng ngữ pháp nguồn có vài lỗi (nhầm 山东/同学, 恨/很, chú giải lệch ở 仍然/是否) nên viết lại, không chép nguyên.
- Nghĩa Việt lấy từ bảng nguồn (đã sửa chỗ sai như 不便); Hán Việt, nghĩa Anh do Claude soạn, chưa thẩm định. Hai giáo trình 4a/4b là ảnh scan, chưa dùng được (không có OCR).

## HSK 5 (bản 2.16, ghi ngày 2026-12-06)
- Từ vựng: 953 từ mới (`words-h5-001..006.txt`, cấp lưu `Z5`) từ bảng ~1.070 từ bạn cung cấp; bỏ các từ đã có ở HSK 1–4 và 2 mục lỗi định dạng (差（一）点儿, 打（介）). Một số mục có chú thích trong ngoặc được sửa thành từ thật (怪, 签, 工艺品, 一下儿).
- Ngữ pháp: 10 bài (`zh5-g-*`, 4 nhóm `h5gram1..4`), 38 câu quiz và 47 câu luyện. Bảng nguồn có vài chỗ lệch ví dụ/chú giải nên viết lại.
- Bảng pinyin (`lexicon.tsv`) thêm ~350 chữ lẻ cho HSK 4–5; chữ đa âm (蒙, 藏, 载, 散…) lấy theo cách đọc trong từ chứa nó, cần người xem lại.
- Hai giáo trình HSK-5A/5B là văn bản đọc được nhưng chưa dùng để soạn bài hội thoại/đọc hiểu.
- Hán Việt và nghĩa Anh do Claude soạn, chưa thẩm định.

## HSK 6 (bản 2.17, ghi ngày 2026-12-06)
- Từ vựng: 1.347 từ mới (`words-h6-001..007.txt`, cấp lưu `Z6`) từ bảng 1.800 từ bạn cung cấp; bỏ từ đã có ở HSK 1–5 và 7 từ một chữ đa âm trùng bảng pinyin (服, 划, 结, 求, 撒, 识, 中) vì bảng pinyin chỉ giữ một cách đọc cho mỗi chữ.
- Ngữ pháp: 9 bài (`zh6-g-*`, 4 nhóm `h6gram1..4`), 36 câu quiz và 40 câu luyện; ví dụ viết mới, bảng nguồn có lỗi chính tả (尚末, 愈发愈) nên đã sửa.
- Bảng pinyin thêm ~90 chữ lẻ; một số chữ đa âm lấy theo cách đọc phổ biến, cần người xem lại.
- Hán Việt và nghĩa Anh do Claude soạn, chưa thẩm định. Hai giáo trình HSK-6A/6B là bản scan, chưa dùng.
