package com.funnylanguage.app.domain

import java.time.LocalDate

data class SkillState(
    val turnIndex: Int = 0,
    val overrideDay: LocalDate? = null,
    val overrideSkill: N2Skill? = null,
)

data class SkillDay(
    /** Kỹ năng hôm nay (đã học, đã đổi, hoặc đúng lượt). */
    val skill: N2Skill,
    val done: Boolean,
    /** 3 lượt tiếp theo. */
    val upcoming: List<N2Skill>,
)

object SkillRules {
    val CYCLE = listOf(N2Skill.GRAMMAR, N2Skill.READING, N2Skill.GRAMMAR, N2Skill.LISTENING)

    /** Lượt đầu tiên từ [index] trở đi rơi vào kỹ năng đang bật; kỹ năng đã tắt bị bỏ qua. */
    private fun next(index: Int, enabled: Set<N2Skill>): Int {
        val from = Math.floorMod(index, CYCLE.size)
        val found = (from until from + CYCLE.size).firstOrNull { CYCLE[it % CYCLE.size] in enabled } ?: from
        return found % CYCLE.size
    }

    /** 3 lượt kể từ [from]. */
    private fun turns(from: Int, enabled: Set<N2Skill>): List<N2Skill> {
        var index = next(from, enabled)
        return List(3) { CYCLE[index].also { index = next(index + 1, enabled) } }
    }

    /**
     * [doneSkill] là kỹ năng đã hoàn thành trong [today], nếu có. [enabled] là các kỹ năng đang bật; rỗng thì
     * coi như bật hết (khi đó không nơi nào hiện kỹ năng).
     */
    fun day(
        state: SkillState,
        today: LocalDate,
        doneSkill: N2Skill?,
        enabled: Set<N2Skill> = N2Skill.entries.toSet(),
    ): SkillDay {
        val on = enabled.ifEmpty { N2Skill.entries.toSet() }
        val index = next(state.turnIndex, on)
        if (doneSkill != null) return SkillDay(doneSkill, true, turns(index, on))
        val pending = CYCLE[index]
        val override = state.overrideSkill.takeIf { state.overrideDay == today && it in on }
        return if (override != null && override != pending) {
            // Lượt đang chờ vẫn còn nguyên.
            SkillDay(override, false, turns(index, on))
        } else {
            SkillDay(pending, false, turns(index + 1, on))
        }
    }

    /**
     * Chỉ sang lượt kế khi hoàn thành đúng kỹ năng đang chờ, và tối đa một lượt mỗi ngày
     * ([firstOfDay]). Bỏ ngày thì lịch đợi.
     */
    fun complete(
        state: SkillState,
        skill: N2Skill,
        firstOfDay: Boolean,
        enabled: Set<N2Skill> = N2Skill.entries.toSet(),
    ): SkillState {
        val index = next(state.turnIndex, enabled)
        val advance = firstOfDay && skill == CYCLE[index]
        return SkillState(if (advance) (index + 1) % CYCLE.size else state.turnIndex)
    }

    fun override(state: SkillState, today: LocalDate, skill: N2Skill): SkillState =
        state.copy(overrideDay = today, overrideSkill = skill)
}
