package com.funnylanguage.app.data.study

import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.EnWordEntity
import com.funnylanguage.app.data.settings.SettingsRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.ChunkedSentence
import com.funnylanguage.app.domain.ContentType
import com.funnylanguage.app.domain.Furigana
import com.funnylanguage.app.domain.ScrambleSource
import com.funnylanguage.app.domain.SentenceChunks
import com.funnylanguage.app.domain.SpeechLanguage
import kotlin.random.Random
import kotlinx.coroutines.flow.first

/** Nguồn câu của trò xếp câu: ưu tiên câu của từ và mẫu ngữ pháp đã học. */
class ScrambleRepository(
    private val db: AppDatabase,
    private val settings: SettingsRepository,
) {
    private val content = db.contentDao()
    private val progress = db.progressDao()

    /** Câu đã cắt cụm, đã xáo: câu của mục đang học trước, thiếu thì thêm câu của mục chưa học cùng cấp. */
    suspend fun sentences(area: Area, random: Random = Random.Default): List<ChunkedSentence> {
        val sources = when (area) {
            Area.JA -> japanese()
            Area.BJT -> business()
            Area.LOGI -> english(content.logiWords())
            Area.ZH -> content.zhWords().flatMap { word ->
                word.examples.map { ScrambleSource(word.id, it.text, it.translation, it.target, SpeechLanguage.ZH) }
            }
            else -> english(content.enWords())
        }
        val started = buildSet {
            for (type in sourceTypes(area)) progress.allProgress(type).forEach { add(it.itemId) }
        }
        val usable = sources.filter(::fits).map(SentenceChunks::split).filter { it.chunks.size >= SentenceChunks.MIN_CHUNKS }
        val (learned, fresh) = usable.partition { it.source.itemId in started }
        val queue = learned.shuffled(random).toMutableList()
        if (queue.size < ENOUGH) queue += fresh.shuffled(random).take(ENOUGH * 2 - queue.size)
        return queue
    }

    private fun sourceTypes(area: Area) =
        when (area) {
            Area.JA -> listOf(ContentType.JA_WORD, ContentType.N2_PATTERN)
            Area.BJT -> listOf(ContentType.BJT_WORD)
            Area.LOGI -> listOf(ContentType.LOGI_WORD)
            Area.ZH -> listOf(ContentType.ZH_WORD)
            else -> listOf(ContentType.EN_WORD)
        }

    private suspend fun japanese(): List<ScrambleSource> {
        val level = settings.settings.first().studyLevel
        val words = content.jaWords().filter { it.level == level }.flatMap { word ->
            word.examples.map { ScrambleSource(word.id, it.text, it.translation, it.target, SpeechLanguage.JA) }
        }
        val patterns = content.patterns().filter { it.level == level }.flatMap { pattern ->
            pattern.examples.map { ScrambleSource(pattern.id, it.text, it.translation, it.target, SpeechLanguage.JA) }
        }
        return words + patterns
    }

    private suspend fun business(): List<ScrambleSource> = content.bjtWords().flatMap { word ->
        word.examples.map { ScrambleSource(word.id, it.text, it.translation, it.target, SpeechLanguage.JA) }
    }

    private fun english(words: List<EnWordEntity>): List<ScrambleSource> = words.flatMap { word ->
        word.examples.map { ScrambleSource(word.id, it.text, it.translation, it.target, SpeechLanguage.EN) }
    }

    /** Bỏ câu quá ngắn (không đủ cụm) hoặc quá dài (khó đọc trên điện thoại). */
    private fun fits(source: ScrambleSource): Boolean {
        if ('\n' in source.text) return false
        return if (source.language == SpeechLanguage.JA) {
            Furigana.plain(source.text).length in 7..40
        } else {
            source.text.split(' ').count { it.isNotBlank() } in 5..18
        }
    }

    private companion object {
        /** Ít hơn chừng này câu đã học thì trộn thêm câu mới cho đủ chơi. */
        const val ENOUGH = 40
    }
}
