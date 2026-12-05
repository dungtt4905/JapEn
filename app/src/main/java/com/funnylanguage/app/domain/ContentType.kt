package com.funnylanguage.app.domain

/**
 * Bốn khu học dựng sẵn tách biệt hoàn toàn (tiếng Nhật, tiếng Anh, tiếng Nhật thương mại BJT, Logistics), cùng [CUSTOM] cho các
 * chủ đề người dùng tự import. Chuỗi ngày, thói quen và mức học chỉ áp dụng cho [builtIn].
 */
enum class Area {
    JA, EN, CUSTOM, BJT, LOGI;

    /** Khu học bằng tiếng Nhật: có kana, furigana, giọng đọc tiếng Nhật. */
    val japanese: Boolean get() = this == JA || this == BJT

    companion object {
        val builtIn = listOf(JA, EN, BJT, LOGI)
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

    /** Khu Logistics: thuật ngữ tiếng Anh nghĩa Việt (bảng en_word) và câu luyện theo chủ điểm (bảng toeic_*). */
    LOGI_WORD("l:", Area.LOGI),
    LOGI_QUESTION("lq:", Area.LOGI),

    /** Quiz cuối bài của Sổ tay Logistics: chỉ mở khi đọc bài, sau đó ôn theo lịch riêng. */
    LOGI_REVIEW("lb:", Area.LOGI);

    companion object {
        fun fromIdOrNull(id: String): ContentType? =
            entries.firstOrNull { id.startsWith(it.prefix) && id.length > it.prefix.length }

        fun fromId(id: String): ContentType = requireNotNull(fromIdOrNull(id)) { "ID không hợp lệ: $id" }
    }
}
