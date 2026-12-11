package com.funnylanguage.app.data.db

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert

@Dao
interface ContentDao {
    @Query("SELECT version FROM content_meta WHERE id = 0")
    suspend fun contentVersion(): Int?

    @Upsert suspend fun setMeta(meta: ContentMetaEntity)

    @Upsert suspend fun upsertJaWords(items: List<JaWordEntity>)
    @Upsert suspend fun upsertEnWords(items: List<EnWordEntity>)
    @Upsert suspend fun upsertPatterns(items: List<GrammarPatternEntity>)
    @Upsert suspend fun upsertGrammarQuestions(items: List<GrammarQuestionEntity>)
    @Upsert suspend fun upsertToeicTopics(items: List<ToeicTopicEntity>)
    @Upsert suspend fun upsertToeicQuestions(items: List<ToeicQuestionEntity>)
    @Upsert suspend fun upsertKanji(items: List<JaKanjiEntity>)

    @Query("UPDATE ja_word SET retired = 1") suspend fun retireJaWords()
    @Query("UPDATE en_word SET retired = 1") suspend fun retireEnWords()
    @Query("UPDATE grammar_pattern SET retired = 1") suspend fun retirePatterns()
    @Query("UPDATE grammar_question SET retired = 1") suspend fun retireGrammarQuestions()
    @Query("UPDATE toeic_topic SET retired = 1") suspend fun retireToeicTopics()
    @Query("UPDATE toeic_question SET retired = 1") suspend fun retireToeicQuestions()
    @Query("UPDATE ja_kanji SET retired = 1") suspend fun retireKanji()

    @Query("SELECT * FROM ja_kanji WHERE retired = 0 ORDER BY sortOrder")
    suspend fun kanji(): List<JaKanjiEntity>

    @Query("SELECT * FROM ja_word WHERE id = :id")
    suspend fun jaWord(id: String): JaWordEntity?

    // Bảng ja_word chứa cả từ khu Nhật (ID "j:") lẫn khu BJT ("b:"); bảng toeic_* chứa cả TOEIC ("g:") lẫn BJT ("bt:", "bq:").
    @Query("SELECT * FROM ja_word WHERE retired = 0 AND id LIKE 'j:%' ORDER BY sortOrder")
    suspend fun jaWords(): List<JaWordEntity>

    @Query("SELECT * FROM ja_word WHERE retired = 0 AND id LIKE 'b:%' ORDER BY sortOrder")
    suspend fun bjtWords(): List<JaWordEntity>

    // Bảng en_word chứa cả từ khu Anh ("e:") lẫn thuật ngữ Logistics ("l:"); câu Logistics là "lt:", "lq:".
    @Query("SELECT * FROM en_word WHERE retired = 0 AND id LIKE 'e:%' ORDER BY sortOrder")
    suspend fun enWords(): List<EnWordEntity>

    @Query("SELECT * FROM en_word WHERE retired = 0 AND id LIKE 'l:%' ORDER BY sortOrder")
    suspend fun logiWords(): List<EnWordEntity>

    @Query("SELECT * FROM toeic_topic WHERE retired = 0 AND id LIKE 'lt:%' ORDER BY sortOrder")
    suspend fun logiTopics(): List<ToeicTopicEntity>

    @Query("SELECT * FROM toeic_question WHERE retired = 0 AND id LIKE 'lq:%' ORDER BY sortOrder")
    suspend fun logiQuestions(): List<ToeicQuestionEntity>

    // Khu tiếng Trung: từ "z:" ở bảng ja_word (cột kana chứa pinyin), chủ điểm "zt:", câu luyện "zq:", quiz bài "zb:".
    @Query("SELECT * FROM ja_word WHERE retired = 0 AND id LIKE 'z:%' ORDER BY sortOrder")
    suspend fun zhWords(): List<JaWordEntity>

    @Query("SELECT * FROM toeic_topic WHERE retired = 0 AND id LIKE 'zt:%' ORDER BY sortOrder")
    suspend fun zhTopics(): List<ToeicTopicEntity>

    @Query("SELECT * FROM toeic_question WHERE retired = 0 AND id LIKE 'zq:%' ORDER BY sortOrder")
    suspend fun zhQuestions(): List<ToeicQuestionEntity>

    @Query("SELECT * FROM toeic_question WHERE retired = 0 AND id LIKE 'zb:%' ORDER BY sortOrder")
    suspend fun zhReviewQuestions(): List<ToeicQuestionEntity>

    /** Câu quiz cuối bài của Sổ tay Logistics. */
    @Query("SELECT * FROM toeic_question WHERE retired = 0 AND id LIKE 'lb:%' ORDER BY sortOrder")
    suspend fun logiReviewQuestions(): List<ToeicQuestionEntity>

    @Query("SELECT * FROM grammar_pattern WHERE retired = 0 ORDER BY sortOrder")
    suspend fun patterns(): List<GrammarPatternEntity>

    @Query("SELECT * FROM grammar_question WHERE retired = 0 ORDER BY id")
    suspend fun grammarQuestions(): List<GrammarQuestionEntity>

    @Query("SELECT * FROM toeic_topic WHERE retired = 0 AND id LIKE 'g:%' ORDER BY sortOrder")
    suspend fun toeicTopics(): List<ToeicTopicEntity>

    @Query("SELECT * FROM toeic_question WHERE retired = 0 AND id LIKE 'g:%' ORDER BY sortOrder")
    suspend fun toeicQuestions(): List<ToeicQuestionEntity>

    @Query("SELECT * FROM toeic_topic WHERE retired = 0 AND id LIKE 'bt:%' ORDER BY sortOrder")
    suspend fun bjtTopics(): List<ToeicTopicEntity>

    @Query("SELECT * FROM toeic_question WHERE retired = 0 AND id LIKE 'bq:%' ORDER BY sortOrder")
    suspend fun bjtQuestions(): List<ToeicQuestionEntity>

    /** Câu quiz cuối bài của Sổ tay kính ngữ. */
    @Query("SELECT * FROM toeic_question WHERE retired = 0 AND id LIKE 'bb:%' ORDER BY sortOrder")
    suspend fun bjtReviewQuestions(): List<ToeicQuestionEntity>

    @Query("SELECT COUNT(*) FROM ja_word WHERE retired = 0 AND id LIKE 'j:%'") suspend fun jaWordCount(): Int
    @Query("SELECT COUNT(*) FROM en_word WHERE retired = 0 AND id LIKE 'e:%'") suspend fun enWordCount(): Int
    @Query("SELECT COUNT(*) FROM grammar_pattern WHERE retired = 0") suspend fun patternCount(): Int
    @Query("SELECT COUNT(*) FROM toeic_question WHERE retired = 0 AND id LIKE 'g:%'") suspend fun toeicQuestionCount(): Int
}
