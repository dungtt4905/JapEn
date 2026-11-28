package com.funnylanguage.app.domain

/** Hai khu học tách biệt hoàn toàn. */
enum class Area { JA, EN }

/** Loại mục có lịch ôn. Tiền tố ID xác định loại và khu; ID không đổi giữa các phiên bản. */
enum class ContentType(val prefix: String, val area: Area) {
    JA_WORD("j:", Area.JA),
    EN_WORD("e:", Area.EN),
    N2_PATTERN("n:", Area.JA),
    TOEIC_QUESTION("g:", Area.EN);

    companion object {
        fun fromIdOrNull(id: String): ContentType? =
            entries.firstOrNull { id.startsWith(it.prefix) && id.length > it.prefix.length }

        fun fromId(id: String): ContentType = requireNotNull(fromIdOrNull(id)) { "ID không hợp lệ: $id" }
    }
}
