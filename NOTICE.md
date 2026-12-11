# Nguồn dữ liệu và giấy phép

Giấy phép dưới đây áp dụng cho **dữ liệu** trong `app/src/main/assets/content/` và `content-src/`.

## Nguồn

- **Danh sách từ JLPT N2:** Jonathan Waller, JLPT Resources (https://www.tanos.co.uk/jlpt/), giấy phép Creative Commons BY.
  Lấy qua bản dữ liệu Bluskyo/JLPT_Vocabulary (https://github.com/Bluskyo/JLPT_Vocabulary), đã lọc dòng lỗi và trùng.
  JLPT không công bố danh sách từ chính thức.
- **JMdict:** This project uses the JMdict/EDICT dictionary file. This file is the property of the
  Electronic Dictionary Research and Development Group (EDRDG), and is used in conformance with the Group's
  licence (CC BY-SA 4.0): https://www.edrdg.org/edrdg/licence.html. Dùng để đối chiếu cách đọc và nghĩa tiếng Anh.
- **TOEIC Service List 1.2** by Browne, C. and Culligan, B., licensed under CC BY-SA 4.0.
  https://www.newgeneralservicelist.com/toeic-service-list. Đã chọn lọc từ nâng cao.
- **Business Service List 1.2** by Browne, C. and Culligan, B., licensed under CC BY-SA 4.0.
  https://www.newgeneralservicelist.com/business-service-list. Đã chọn lọc từ nâng cao.
- **Phiên âm IPA tiếng Anh:** ipa-dict (https://github.com/open-dict-data/ipa-dict, `data/en_US.txt`),
  Copyright (c) 2016 dohliam, MIT License. Đã đổi ký hiệu sang dạng từ điển (l, r, ɚ, ʌ) và sửa tay một số từ
  theo từ loại (`tools/content/prepare-ipa.mjs`); có thể còn sai trọng âm ở từ có hai cách đọc.
- **BNC/COCA word list** (bản dữ liệu trong https://github.com/antdurrant/word.lists): chỉ dùng để loại các từ quá phổ biến.

## Nội dung soạn riêng

Trừ phần N1 và Chiết tự: nghĩa tiếng Việt, âm Hán Việt, ví dụ, ngữ pháp và câu hỏi do Claude (Anthropic) soạn, chưa được
người thứ hai rà soát, có thể còn sai sót. Không chép từ sách hay đề thi có bản quyền.

## Dữ liệu N1

Từ vựng và ngữ pháp N1 (`content-src/ja/n1-*`, `assets/content/ja/*-n1.json`) lấy từ file Excel do chủ dự án cung cấp.
Giấy phép Creative Commons ở dưới không áp dụng cho phần này.
Furigana còn thiếu được gắn tự động bằng kuromoji (Apache License 2.0, từ điển IPADIC) rồi rà lại.

## Dữ liệu chiết tự

Phần Chiết tự (`content-src/ja/kanji/`, `assets/content/ja/kanji.json`) chép từ tài liệu chiết tự N3, N2, N1 của
Hinxu Tanoshii do chủ dự án cung cấp. Mẹo ghi nhớ giữ nguyên văn. Giấy phép Creative Commons ở dưới không áp dụng
cho phần này; muốn chia sẻ app ra ngoài thì cần được tác giả tài liệu đồng ý.

## Giấy phép dữ liệu

Phần dữ liệu từ vựng phái sinh từ các nguồn CC BY-SA ở trên được chia sẻ theo
CC BY-SA 4.0: https://creativecommons.org/licenses/by-sa/4.0/

## Thư viện và biểu tượng

AndroidX (Jetpack Compose, Room, DataStore, Navigation, WorkManager), Kotlin và các đường vẽ biểu tượng Material
trong `ui/Icons.kt`: Apache License 2.0, https://www.apache.org/licenses/LICENSE-2.0

## Nhãn hiệu

TOEIC là nhãn hiệu của ETS; JLPT do Japan Foundation và JEES tổ chức.
Dự án không liên kết với và không được các tổ chức này chứng nhận.
