package com.funnylanguage.app.data.imports

import com.funnylanguage.app.domain.SheetColumn
import com.funnylanguage.app.domain.SheetColumn.ANSWER
import com.funnylanguage.app.domain.SheetColumn.COLLOCATIONS
import com.funnylanguage.app.domain.SheetColumn.EXAMPLE
import com.funnylanguage.app.domain.SheetColumn.EXAMPLE_VI
import com.funnylanguage.app.domain.SheetColumn.EXPLANATION
import com.funnylanguage.app.domain.SheetColumn.FAMILY
import com.funnylanguage.app.domain.SheetColumn.HAN_VIET
import com.funnylanguage.app.domain.SheetColumn.MEANING
import com.funnylanguage.app.domain.SheetColumn.MEANING_EN
import com.funnylanguage.app.domain.SheetColumn.NOTE
import com.funnylanguage.app.domain.SheetColumn.OPTION_A
import com.funnylanguage.app.domain.SheetColumn.OPTION_B
import com.funnylanguage.app.domain.SheetColumn.OPTION_C
import com.funnylanguage.app.domain.SheetColumn.OPTION_D
import com.funnylanguage.app.domain.SheetColumn.PHONETIC
import com.funnylanguage.app.domain.SheetColumn.POS
import com.funnylanguage.app.domain.SheetColumn.PROMPT
import com.funnylanguage.app.domain.SheetColumn.READING
import com.funnylanguage.app.domain.SheetColumn.STRUCTURE
import com.funnylanguage.app.domain.SheetColumn.SYNONYMS
import com.funnylanguage.app.domain.SheetColumn.TARGET
import com.funnylanguage.app.domain.SheetColumn.WORD
import com.funnylanguage.app.domain.VocabFormat

/** Các dòng ví dụ trong file mẫu. Mỗi loại có 4 từ cùng từ loại để thấy được câu trắc nghiệm tự sinh. */
internal object Samples {
    fun vocab(format: VocabFormat): List<Map<SheetColumn, String>> = when (format) {
        VocabFormat.JAPANESE -> listOf(
            japanese("概念", "がいねん", "KHÁI NIỆM", "khái niệm", "concept", "新{あたら}しい概念{がいねん}を学{まな}ぶ。", "Học khái niệm mới."),
            japanese("傾向", "けいこう", "KHUYNH HƯỚNG", "xu hướng", "tendency", "値上{ねあ}がりの傾向{けいこう}がある。", "Có xu hướng tăng giá."),
            japanese("矛盾", "むじゅん", "MÂU THUẪN", "mâu thuẫn", "contradiction", "彼{かれ}の話{はなし}には矛盾{むじゅん}がある。", "Lời anh ấy có mâu thuẫn."),
            japanese("根拠", "こんきょ", "CĂN CỨ", "căn cứ", "basis", "根拠{こんきょ}のないうわさだ。", "Đó là tin đồn không có căn cứ."),
        )

        VocabFormat.ENGLISH -> listOf(
            english("allocate", "/ˈæləkeɪt/", "phân bổ", "to distribute for a purpose", "We will allocate more time to testing.", "Chúng ta sẽ dành thêm thời gian cho kiểm thử.", "", "assign; apportion", "allocate funds; allocate time", "allocation (n)"),
            english("comply", "/kəmˈplaɪ/", "tuân thủ", "to act according to a rule", "The factory complied with the new rules.", "Nhà máy đã tuân thủ quy định mới.", "complied", "conform; obey", "comply with", "compliance (n)"),
            english("deduct", "/dɪˈdʌkt/", "khấu trừ", "to take away from a total", "Tax is deducted from your salary.", "Thuế được trừ vào lương.", "deducted", "subtract", "deduct tax", "deduction (n)"),
            english("postpone", "/pəˈspəʊn/", "hoãn lại", "to move to a later time", "They had to postpone the meeting.", "Họ phải hoãn cuộc họp.", "", "delay; defer", "postpone a meeting", "postponement (n)"),
        )

        VocabFormat.OTHER -> listOf(
            other("학교", "hakgyo", "trường học", "저는 학교에 가요.", "Tôi đi đến trường."),
            other("친구", "chingu", "bạn bè", "친구를 만나요.", "Tôi gặp bạn."),
            other("음식", "eumsik", "thức ăn", "음식이 맛있어요.", "Thức ăn ngon."),
            other("시간", "sigan", "thời gian", "시간이 없어요.", "Không có thời gian."),
        )
    }

    private fun japanese(
        word: String, reading: String, hanViet: String, meaning: String, english: String,
        example: String, translation: String,
    ) = mapOf(
        WORD to word, MEANING to meaning, READING to reading, HAN_VIET to hanViet, POS to "n",
        MEANING_EN to english, EXAMPLE to example, EXAMPLE_VI to translation,
    )

    private fun english(
        word: String, phonetic: String, meaning: String, english: String, example: String, translation: String,
        target: String, synonyms: String, collocations: String, family: String,
    ) = mapOf(
        WORD to word, MEANING to meaning, PHONETIC to phonetic, POS to "v", MEANING_EN to english,
        EXAMPLE to example, EXAMPLE_VI to translation, TARGET to target, SYNONYMS to synonyms,
        COLLOCATIONS to collocations, FAMILY to family,
    )

    private fun other(word: String, phonetic: String, meaning: String, example: String, translation: String) = mapOf(
        WORD to word, MEANING to meaning, PHONETIC to phonetic, POS to "n", EXAMPLE to example,
        EXAMPLE_VI to translation,
    )

    val quiz: List<Map<SheetColumn, String>> = listOf(
        mapOf(
            PROMPT to "彼{かれ}の発言{はつげん}は誤解{ごかい}を＿＿＿。",
            OPTION_A to "招{まね}いた", OPTION_B to "呼{よ}んだ", OPTION_C to "誘{さそ}った", OPTION_D to "寄{よ}せた",
            ANSWER to "A", EXPLANATION to "誤解を招く: gây hiểu lầm.",
        ),
        mapOf(
            PROMPT to "Ms. Tran _____ for the company since 2019.",
            OPTION_A to "works", OPTION_B to "has worked", OPTION_C to "worked", OPTION_D to "will work",
            ANSWER to "B", EXPLANATION to "since + mốc thời gian dùng hiện tại hoàn thành.",
            NOTE to "for + khoảng thời gian, since + mốc.", STRUCTURE to "S + has/have + V3 + since ...",
        ),
    )
}
