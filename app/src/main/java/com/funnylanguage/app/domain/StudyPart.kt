package com.funnylanguage.app.domain

/**
 * Một phần học trong khu, người dùng bật tắt được. [counted] là phần học xong thì được ghi nhật ký, nên tính được
 * vào ngày hoàn thành; đọc bài không ghi.
 */
enum class StudyPart(val counted: Boolean = true) {
    /** Đọc bài theo lịch ở khu học theo sổ tay; tắt thì từ và câu luyện không còn khóa theo bài. */
    LESSON(counted = false),
    VOCAB,
    KANJI,
    GRAMMAR,
    READING,
    LISTENING,

    /** Câu luyện theo chủ điểm; ở khu tiếng Anh là ngữ pháp TOEIC. */
    PRACTICE,
}

/** Các phần có trong khu, theo thứ tự hiển thị. */
val Area.parts: List<StudyPart>
    get() = when (this) {
        Area.JA -> listOf(StudyPart.VOCAB, StudyPart.KANJI, StudyPart.GRAMMAR, StudyPart.READING, StudyPart.LISTENING)
        Area.EN -> listOf(StudyPart.VOCAB, StudyPart.PRACTICE)
        Area.BJT, Area.LOGI, Area.ZH -> listOf(StudyPart.LESSON, StudyPart.VOCAB, StudyPart.PRACTICE)
        Area.CUSTOM -> emptyList()
    }

val N2Skill.part: StudyPart
    get() = when (this) {
        N2Skill.GRAMMAR -> StudyPart.GRAMMAR
        N2Skill.READING -> StudyPart.READING
        N2Skill.LISTENING -> StudyPart.LISTENING
    }

/** Phần đã tắt của từng khu. Không ghi gì nghĩa là bật hết. */
data class StudyParts(val off: Map<Area, Set<StudyPart>> = emptyMap()) {
    /** Phần đang bật. Dữ liệu tắt hết các phần tính ngày thì coi như bật hết, để khu không bị rỗng. */
    fun of(area: Area): List<StudyPart> {
        val on = area.parts.filter { it !in off[area].orEmpty() }
        return if (on.any { it.counted }) on else area.parts
    }

    fun has(area: Area, part: StudyPart): Boolean = part in of(area)

    /** Mỗi khu giữ ít nhất một phần tính ngày. */
    fun canTurnOff(area: Area, part: StudyPart): Boolean = of(area).any { it != part && it.counted }

    /** Bật hoặc tắt một phần; không tắt được phần tính ngày cuối cùng. */
    fun with(area: Area, part: StudyPart, on: Boolean): StudyParts {
        if (part !in area.parts || (!on && !canTurnOff(area, part))) return this
        val next = area.parts.filter { it != part && !has(area, it) }.toSet() + if (on) emptySet() else setOf(part)
        return StudyParts(off + (area to next))
    }

    val n2Skills: Set<N2Skill> get() = N2Skill.entries.filterTo(LinkedHashSet()) { has(Area.JA, it.part) }
}

/** Lựa chọn nhanh khi chọn khu lần đầu, áp cho mọi khu. */
enum class PartPreset(private val keeps: (StudyPart) -> Boolean) {
    VOCAB_ONLY({ it == StudyPart.VOCAB }),
    NO_READING_LISTENING({ it != StudyPart.READING && it != StudyPart.LISTENING }),
    ALL({ true });

    val parts: StudyParts
        get() = StudyParts(Area.builtIn.associateWith { area -> area.parts.filterNot(keeps).toSet() })
}
