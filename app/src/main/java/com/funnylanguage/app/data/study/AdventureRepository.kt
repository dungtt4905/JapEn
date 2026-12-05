package com.funnylanguage.app.data.study

import com.funnylanguage.app.domain.AdventureQuestion
import com.funnylanguage.app.domain.AdventureQuestions
import com.funnylanguage.app.domain.AdventureRules
import com.funnylanguage.app.domain.Area
import kotlin.random.Random

/** Câu hỏi cho một chặng của trò "Hành trình". */
class AdventureRepository(private val words: GameWords) {
    suspend fun stage(area: Area, random: Random = Random.Default): List<AdventureQuestion> {
        val set = words.pick(area, ENOUGH, random)
        // Lấy dư vài từ phòng khi có từ không dựng được câu.
        val candidates = set.ordered.take(AdventureRules.STAGE_SIZE * 3)
        return AdventureQuestions.build(candidates, set.pool, random).take(AdventureRules.STAGE_SIZE)
    }

    private companion object {
        const val ENOUGH = 20
    }
}
