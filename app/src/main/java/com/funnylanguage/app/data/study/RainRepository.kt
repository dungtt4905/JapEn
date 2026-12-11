package com.funnylanguage.app.data.study

import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.GrammarPatternEntity
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.Part5
import com.funnylanguage.app.domain.RainDeck
import com.funnylanguage.app.domain.RainGrammar
import com.funnylanguage.app.domain.RainQuestion
import com.funnylanguage.app.domain.RainQuestions
import com.funnylanguage.app.domain.RainSource
import com.funnylanguage.app.domain.StudyPart
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Lượt rơi cho trò "Chữ rơi": từ vựng, xen câu ngữ pháp ở khu tiếng Nhật và tiếng Anh. */
class RainRepository(
    private val words: GameWords,
    private val db: AppDatabase,
    private val settings: SettingsRepository,
    private val readAsset: (String) -> String,
) {
    private val part5Questions by lazy { Part5.parse(readAsset("en/part5.json")) }

    /** Ván TOEIC Part 5, xếp theo kết quả các lần làm trước. */
    suspend fun part5(): RainDeck {
        val questions = withContext(Dispatchers.IO) { part5Questions }
        return Part5.deck(questions, settings.part5.first())
    }

    suspend fun deck(area: Area): RainDeck = RainDeck(vocabulary(area), grammar(area))

    private suspend fun vocabulary(area: Area): RainSource {
        // Lấy hết: từ đã học, rồi mọi từ chưa học của cấp đang học.
        val set = words.pick(area, Int.MAX_VALUE)
        // Quá ít từ thì không đủ ba từ nhiễu.
        if (RainQuestions.build(set.pool.take(1), set.pool, Random).isEmpty()) return RainSource()
        val items = set.ordered.map { word ->
            { random: Random -> RainQuestions.build(listOf(word), set.pool, random).single() }
        }
        return RainSource(items.take(set.learned), items.drop(set.learned))
    }

    /** Ngữ pháp theo công tắc phần học của khu: tắt phần đó thì chỉ còn từ. */
    private suspend fun grammar(area: Area): RainSource {
        val current = settings.settings.first()
        val content = db.contentDao()
        val progress = db.progressDao()
        return when {
            area == Area.JA && current.parts.has(area, StudyPart.GRAMMAR) -> {
                val questions = content.grammarQuestions().groupBy { it.patternId }
                val started = progress.allProgress(ContentType.N2_PATTERN).mapTo(HashSet()) { it.itemId }
                val (learned, rest) = content.patterns().filter { it.id in questions }.partition { it.id in started }
                // Mẫu chưa học chỉ lấy ở cấp đang học.
                val fresh = rest.filter { it.level == current.studyLevel }
                val items = { pattern: GrammarPatternEntity ->
                    { random: Random ->
                        val q = questions.getValue(pattern.id).random(random)
                        RainGrammar.question(
                            pattern.id, q.prompt, q.options, q.answerIndex, pattern.meaningVi, random,
                            title = pattern.pattern, connection = pattern.connection,
                        )
                    }
                }
                RainSource(learned.map(items), fresh.map(items))
            }
            area == Area.EN && current.parts.has(area, StudyPart.PRACTICE) -> {
                val started = progress.allProgress(ContentType.TOEIC_QUESTION).mapTo(HashSet()) { it.itemId }
                val items = content.toeicQuestions().map { q ->
                    q.id to { random: Random ->
                        RainGrammar.question(q.id, q.prompt, q.options, q.answerIndex, q.explanation, random)
                    }
                }
                val (learned, fresh) = items.partition { it.first in started }
                RainSource(learned.map { it.second }, fresh.map { it.second })
            }
            else -> RainSource()
        }
    }
}
