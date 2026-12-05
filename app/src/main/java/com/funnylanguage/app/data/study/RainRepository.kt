package com.funnylanguage.app.data.study

import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.RainQuestion
import com.funnylanguage.app.domain.RainQuestions
import java.time.Clock
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.flow.first

/** Từ cho trò "Chữ rơi": từ đến hạn ôn trước, rồi từ đang học, thiếu thì thêm từ mới cùng cấp. */
class RainRepository(
    private val db: AppDatabase,
    private val study: StudyRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    private val progress = db.progressDao()

    suspend fun questions(area: Area, random: Random = Random.Default): List<RainQuestion> {
        val type = if (area == Area.JA) ContentType.JA_WORD else ContentType.EN_WORD
        val all = study.words(area)
        val level = if (area == Area.JA) settings.settings.first().studyLevel else null
        val current = if (level == null) all else all.filter { it.level == level }
        val byId = all.associateBy { it.id }

        val today = LocalDate.now(clock).toEpochDay()
        val due = progress.due(type, today).mapNotNull { byId[it.itemId] }.shuffled(random)
        val started = progress.allProgress(type).mapNotNull { byId[it.itemId] }
        val learning = (started - due.toSet()).shuffled(random)
        val ordered = (due + learning).toMutableList()
        if (ordered.size < ENOUGH) {
            val seen = ordered.map { it.id }.toSet()
            ordered += current.filter { it.id !in seen }.shuffled(random).take(ENOUGH - ordered.size)
        }
        return RainQuestions.build(ordered.take(MAX), current.ifEmpty { all }, random)
    }

    private companion object {
        /** Ít hơn chừng này từ đã học thì trộn thêm từ mới cho đủ chơi. */
        const val ENOUGH = 20
        const val MAX = 80
    }
}
