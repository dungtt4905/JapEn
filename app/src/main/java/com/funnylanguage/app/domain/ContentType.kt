package com.funnylanguage.app.domain

/**
 * Năm khu học dựng sẵn tách biệt hoàn toàn (tiếng Nhật, tiếng Anh, tiếng Nhật thương mại BJT, Logistics, tiếng Trung),
 * cùng [CUSTOM] cho các chủ đề người dùng tự import. Chuỗi ngày, thói quen và mức học chỉ áp dụng cho [builtIn].
 */
enum class Area {
    JA, EN, CUSTOM, BJT, LOGI, ZH;

    /** Khu học bằng tiếng Nhật: có kana, furigana, giọng đọc tiếng Nhật. */
    val japanese: Boolean get() = this == JA || this == BJT

    /** Chữ có phần đọc ghi trên đầu (cú pháp 漢字{đọc}): furigana tiếng Nhật hoặc pinyin tiếng Trung. */
    val ruby: Boolean get() = japanese || this == ZH

    /** Giọng đọc của khu. */
    val speech: SpeechLanguage
        get() = when {
            japanese -> SpeechLanguage.JA
            this == ZH -> SpeechLanguage.ZH
            else -> SpeechLanguage.EN
        }

    /** Khu học theo lộ trình sổ tay: có lịch đọc, quiz cuối bài và câu luyện chỉ mở từ bài đã đọc. */
    val guided: Boolean get() = this == BJT || this == LOGI || this == ZH

    companion object {
        val builtIn = listOf(JA, EN, BJT, LOGI, ZH)
    }
}

/** Loại mục có lịch ôn. Tiền tố ID xác định loại và khu; ID không đổi giữa các phiên bản. */
enum class ContentType(val prefix: String, val area: Area) {
    JA_WORD("j:", Area.JA),
    EN_WORD("e:", Area.EN),
    N2_PATTERN("n:", Area.JA),
    TOEIC_QUESTION("g:", Area.EN),
    CUSTOM_WORD("cw:", Area.CUSTOM),
    CUSTOM_QUESTION("cq:", Area.CUSTOM),
    BJT_WORD("b:", Area.BJT),
    BJT_QUESTION("bq:", Area.BJT),

    /** Quiz cuối bài của Sổ tay kính ngữ khu BJT. */
    BJT_REVIEW("bb:", Area.BJT),

    /** Khu Logistics: thuật ngữ tiếng Anh nghĩa Việt (bảng en_word) và câu luyện theo chủ điểm (bảng toeic_*). */
    LOGI_WORD("l:", Area.LOGI),
    LOGI_QUESTION("lq:", Area.LOGI),

    /** Quiz cuối bài của Sổ tay Logistics: chỉ mở khi đọc bài, sau đó ôn theo lịch riêng. */
    LOGI_REVIEW("lb:", Area.LOGI),

    /**
     * Khu tiếng Trung: từ HSK (bảng ja_word, cột kana chứa pinyin có dấu thanh), câu luyện theo chủ điểm
     * (bảng toeic_*) và quiz cuối bài của sổ tay Lộ trình HSK1.
     */
    ZH_WORD("z:", Area.ZH),
    ZH_QUESTION("zq:", Area.ZH),
    ZH_REVIEW("zb:", Area.ZH),

    /** Chữ Hán của phần Chiết tự khu tiếng Nhật (bảng ja_kanji); lịch ôn tách khỏi từ vựng. */
    KANJI("k:", Area.JA);

    companion object {
        /** Loại câu quiz cuối bài của khu học theo lộ trình sổ tay; null với khu khác. */
        fun review(area: Area): ContentType? = when (area) {
            Area.BJT -> BJT_REVIEW
            Area.LOGI -> LOGI_REVIEW
            Area.ZH -> ZH_REVIEW
            else -> null
        }

        fun fromIdOrNull(id: String): ContentType? =
            entries.firstOrNull { id.startsWith(it.prefix) && id.length > it.prefix.length }

        fun fromId(id: String): ContentType = requireNotNull(fromIdOrNull(id)) { "ID không hợp lệ: $id" }
    }
}

/** Tên phần đọc hiện trên chữ Hán: khu tiếng Trung là pinyin, còn lại là furigana. */
val Area.readingLabel: String get() = if (this == Area.ZH) "Pinyin" else "Furigana"
