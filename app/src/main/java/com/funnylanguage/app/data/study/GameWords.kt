package com.funnylanguage.app.data.study

import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.Word
import java.time.Clock
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.flow.first

/**
 * Từ cho các trò chơi: [ordered] là từ nên hỏi theo thứ tự ưu tiên ([learned] từ đầu là từ đã có tiến độ),
 * [pool] là nơi lấy từ nhiễu.
 */
data class GameWordSet(val ordered: List<Word>, val pool: List<Word>, val learned: Int)

/** Chọn từ cho trò chơi: từ đến hạn ôn trước, rồi từ đang học, thiếu thì thêm từ mới cùng cấp. */
class GameWords(
    private val db: AppDatabase,
    private val study: StudyRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    private val progress = db.progressDao()

    suspend fun pick(area: Area, enough: Int, random: Random = Random.Default): GameWordSet {
        val type = when (area) {
            Area.JA -> ContentType.JA_WORD
            Area.BJT -> ContentType.BJT_WORD
            Area.LOGI -> ContentType.LOGI_WORD
            Area.ZH -> ContentType.ZH_WORD
            else -> ContentType.EN_WORD
        }
        val all = study.words(area)
        val level = if (area == Area.JA) settings.settings.first().studyLevel else null
        val current = if (level == null) all else all.filter { it.level == level }
        val byId = all.associateBy { it.id }

        val today = LocalDate.now(clock).toEpochDay()
        val due = progress.due(type, today).mapNotNull { byId[it.itemId] }.shuffled(random)
        val started = progress.allProgress(type).mapNotNull { byId[it.itemId] }
        val learning = (started - due.toSet()).shuffled(random)
        val ordered = (due + learning).toMutableList()
        val known = ordered.size
        if (ordered.size < enough) {
            val seen = ordered.map { it.id }.toSet()
            ordered += current.filter { it.id !in seen }.shuffled(random).take(enough - ordered.size)
        }
        return GameWordSet(ordered, current.ifEmpty { all }, known)
    }
}
