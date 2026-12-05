package com.funnylanguage.app.data.study

import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.RainQuestion
import com.funnylanguage.app.domain.RainQuestions
import kotlin.random.Random

/** Lượt rơi cho trò "Chữ rơi". */
class RainRepository(private val words: GameWords) {
    suspend fun questions(area: Area, random: Random = Random.Default): List<RainQuestion> {
        val set = words.pick(area, ENOUGH, random)
        return RainQuestions.build(set.ordered.take(MAX), set.pool, random)
    }

    private companion object {
        /** Ít hơn chừng này từ đã học thì trộn thêm từ mới cho đủ chơi. */
        const val ENOUGH = 20
        const val MAX = 80
    }
}
