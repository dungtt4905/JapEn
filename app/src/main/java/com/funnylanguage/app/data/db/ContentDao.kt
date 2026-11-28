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

    @Query("UPDATE ja_word SET retired = 1") suspend fun retireJaWords()
    @Query("UPDATE en_word SET retired = 1") suspend fun retireEnWords()
    @Query("UPDATE grammar_pattern SET retired = 1") suspend fun retirePatterns()
    @Query("UPDATE grammar_question SET retired = 1") suspend fun retireGrammarQuestions()
    @Query("UPDATE toeic_topic SET retired = 1") suspend fun retireToeicTopics()
    @Query("UPDATE toeic_question SET retired = 1") suspend fun retireToeicQuestions()

    @Query("SELECT * FROM ja_word WHERE id = :id")
    suspend fun jaWord(id: String): JaWordEntity?

    @Query("SELECT * FROM ja_word WHERE retired = 0 ORDER BY sortOrder")
    suspend fun jaWords(): List<JaWordEntity>

    @Query("SELECT * FROM en_word WHERE retired = 0 ORDER BY sortOrder")
    suspend fun enWords(): List<EnWordEntity>

    @Query("SELECT * FROM grammar_pattern WHERE retired = 0 ORDER BY sortOrder")
    suspend fun patterns(): List<GrammarPatternEntity>

    @Query("SELECT * FROM grammar_question WHERE retired = 0 ORDER BY id")
    suspend fun grammarQuestions(): List<GrammarQuestionEntity>

    @Query("SELECT * FROM toeic_topic WHERE retired = 0 ORDER BY sortOrder")
    suspend fun toeicTopics(): List<ToeicTopicEntity>

    @Query("SELECT * FROM toeic_question WHERE retired = 0 ORDER BY sortOrder")
    suspend fun toeicQuestions(): List<ToeicQuestionEntity>

    @Query("SELECT COUNT(*) FROM ja_word WHERE retired = 0") suspend fun jaWordCount(): Int
    @Query("SELECT COUNT(*) FROM en_word WHERE retired = 0") suspend fun enWordCount(): Int
    @Query("SELECT COUNT(*) FROM grammar_pattern WHERE retired = 0") suspend fun patternCount(): Int
    @Query("SELECT COUNT(*) FROM toeic_question WHERE retired = 0") suspend fun toeicQuestionCount(): Int
}
