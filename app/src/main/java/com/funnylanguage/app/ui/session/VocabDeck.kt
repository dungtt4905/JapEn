package com.funnylanguage.app.ui.session

import com.funnylanguage.app.data.study.CustomRepository
import com.funnylanguage.app.data.study.SessionPlan
import com.funnylanguage.app.data.study.StudyRepository
import com.funnylanguage.app.domain.Area
import com.funnylanguage.app.domain.Word

/** Nguồn từ của một phiên từ vựng: một khu dựng sẵn hoặc một chủ đề tự import. */
interface VocabDeck {
    suspend fun words(): List<Word>
    suspend fun plan(extra: Boolean): SessionPlan
    suspend fun replacement(inSession: Collection<String>): String?
    suspend fun challengeWords(): List<String>

    /** Độ quen của các từ đã gặp; xem [StudyRepository.familiarity]. */
    suspend fun familiarity(): Map<String, Int>

    /** Hôm nay đã thật sự trả lời câu nào chưa; dùng để quyết định phiên rỗng có tính là hoàn thành. */
    suspend fun answeredToday(): Boolean

    /** Ghi nhận học xong phiên. */
    suspend fun complete()
}

class AreaDeck(
    private val study: StudyRepository,
    private val area: Area,
    private val onComplete: suspend () -> Unit = { study.completeVocabSession(area) },
) : VocabDeck {
    override suspend fun words() = study.words(area)
    override suspend fun plan(extra: Boolean) = study.plan(area, extra)
    override suspend fun replacement(inSession: Collection<String>) = study.replacement(area, inSession)
    override suspend fun challengeWords() = study.challengeWords(area)
    override suspend fun familiarity() = study.familiarity(area)
    override suspend fun answeredToday() = study.answeredToday(area)
    override suspend fun complete() = onComplete()
}

/** Chủ đề tự import không tính vào chuỗi ngày hay thói quen nên không ghi gì khi học xong. */
class TopicDeck(private val custom: CustomRepository, private val topicId: String) : VocabDeck {
    override suspend fun words() = custom.words(topicId)
    override suspend fun plan(extra: Boolean) = custom.vocabPlan(topicId, extra)
    override suspend fun replacement(inSession: Collection<String>) = custom.replacement(topicId, inSession)
    override suspend fun challengeWords() = custom.challengeWords(topicId)
    override suspend fun familiarity() = custom.familiarity()
    override suspend fun answeredToday() = false
    override suspend fun complete() = Unit
}
