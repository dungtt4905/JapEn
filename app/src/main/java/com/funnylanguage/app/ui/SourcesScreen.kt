package com.funnylanguage.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private data class Source(val title: String, val body: String)

private val SOURCES = listOf(
    Source(
        "Danh sách từ JLPT N2",
        "Jonathan Waller, JLPT Resources (https://www.tanos.co.uk/jlpt/), giấy phép Creative Commons BY. " +
            "Lấy qua bản dữ liệu Bluskyo/JLPT_Vocabulary (https://github.com/Bluskyo/JLPT_Vocabulary), " +
            "đã lọc dòng lỗi và trùng. JLPT không công bố danh sách từ chính thức.",
    ),
    Source(
        "JMdict",
        "This application uses the JMdict/EDICT dictionary file. This file is the property of the " +
            "Electronic Dictionary Research and Development Group (EDRDG), and is used in conformance with " +
            "the Group's licence (CC BY-SA 4.0): https://www.edrdg.org/edrdg/licence.html. " +
            "Dùng để đối chiếu cách đọc và nghĩa tiếng Anh.",
    ),
    Source(
        "TOEIC Service List 1.2",
        "TOEIC Service List by Browne, C. and Culligan, B., licensed under CC BY-SA 4.0. " +
            "https://www.newgeneralservicelist.com/toeic-service-list. Đã chọn lọc từ nâng cao.",
    ),
    Source(
        "Business Service List 1.2",
        "Business Service List by Browne, C. and Culligan, B., licensed under CC BY-SA 4.0. " +
            "https://www.newgeneralservicelist.com/business-service-list. Đã chọn lọc từ nâng cao.",
    ),
    Source(
        "Dữ liệu N1",
        "Từ vựng và ngữ pháp N1 lấy từ file do người dùng cung cấp. Furigana còn thiếu được gắn tự động " +
            "bằng kuromoji (Apache License 2.0, từ điển IPADIC) rồi rà lại, có thể còn sai.",
    ),
    Source(
        "Chiết tự Hán tự",
        "Chữ Hán, âm Hán Việt, nghĩa, âm On và mẹo ghi nhớ chép từ tài liệu \"Hán tự Tanoshii\" của Hinxu Tanoshii " +
            "do người dùng cung cấp, giữ nguyên nội dung. Chỉ dùng cho việc học cá nhân, không thuộc giấy phép " +
            "Creative Commons. Tài liệu là bản scan nên chữ gõ lại có thể còn sai.",
    ),
    Source(
        "Nội dung soạn riêng",
        "Trừ phần N1 và chiết tự: nghĩa tiếng Việt, âm Hán Việt, ví dụ, ngữ pháp và câu hỏi do Claude (Anthropic) soạn, " +
            "chưa được người thứ hai rà soát, có thể còn sai sót. Hãy dùng \"Báo nghi sai\" khi thấy lỗi. " +
            "Không chép từ sách hay đề thi có bản quyền.",
    ),
    Source(
        "Giấy phép dữ liệu",
        "Phần dữ liệu từ vựng phái sinh từ các nguồn CC BY-SA ở trên được chia sẻ theo CC BY-SA 4.0: " +
            "https://creativecommons.org/licenses/by-sa/4.0/",
    ),
    Source(
        "Thư viện phần mềm",
        "AndroidX (Jetpack Compose, Room, DataStore, Navigation, WorkManager) và Kotlin " +
            "(coroutines, serialization): Apache License 2.0, https://www.apache.org/licenses/LICENSE-2.0",
    ),
    Source(
        "Nhãn hiệu",
        "TOEIC là nhãn hiệu của ETS; JLPT do Japan Foundation và JEES tổ chức. " +
            "Ứng dụng không liên kết với và không được các tổ chức này chứng nhận.",
    ),
)

@Composable
fun SourcesScreen(onBack: () -> Unit) {
    AppScreen(title = "Nguồn và giấy phép", onBack = onBack, scene = Scene.GROVE) {
        // App không có quyền mạng nên địa chỉ để người dùng sao chép.
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SOURCES.forEach { source ->
                    SectionCard(source.title) { Text(source.body, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}
