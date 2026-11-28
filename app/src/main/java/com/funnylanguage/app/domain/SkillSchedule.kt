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

    private fun turn(index: Int) = CYCLE[Math.floorMod(index, CYCLE.size)]

    private fun turns(from: Int) = (from until from + 3).map(::turn)

    /** [doneSkill] là kỹ năng đã hoàn thành trong [today], nếu có. */
    fun day(state: SkillState, today: LocalDate, doneSkill: N2Skill?): SkillDay {
        if (doneSkill != null) return SkillDay(doneSkill, true, turns(state.turnIndex))
        val pending = turn(state.turnIndex)
        val override = state.overrideSkill.takeIf { state.overrideDay == today }
        return if (override != null && override != pending) {
            // Lượt đang chờ vẫn còn nguyên.
            SkillDay(override, false, turns(state.turnIndex))
        } else {
            SkillDay(pending, false, turns(state.turnIndex + 1))
        }
    }

    /**
     * Chỉ sang lượt kế khi hoàn thành đúng kỹ năng đang chờ, và tối đa một lượt mỗi ngày
     * ([firstOfDay]). Bỏ ngày thì lịch đợi.
     */
    fun complete(state: SkillState, skill: N2Skill, firstOfDay: Boolean): SkillState {
        val advance = firstOfDay && skill == turn(state.turnIndex)
        return SkillState(if (advance) (state.turnIndex + 1) % CYCLE.size else state.turnIndex)
    }

    fun override(state: SkillState, today: LocalDate, skill: N2Skill): SkillState =
        state.copy(overrideDay = today, overrideSkill = skill)
}
