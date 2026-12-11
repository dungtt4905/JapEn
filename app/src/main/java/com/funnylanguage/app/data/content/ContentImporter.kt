package com.funnylanguage.app.data.content

import androidx.room3.withWriteTransaction
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.db.ContentMetaEntity

enum class ImportResult { IMPORTED, UP_TO_DATE }

/** Nạp nội dung bằng upsert theo ID trong một giao dịch; không đụng tới bảng tiến độ. */
class ContentImporter(private val db: AppDatabase, source: ContentSource) {
    private val parser = ContentParser(source)

    suspend fun importIfNewer(): ImportResult {
        val manifest = parser.manifest()
        val dao = db.contentDao()
        if (manifest.version <= (dao.contentVersion() ?: 0)) return ImportResult.UP_TO_DATE
        // Đọc và kiểm tra toàn bộ trước khi ghi, để file lỗi không làm hỏng nội dung đang có.
        val bundle = parser.parse(manifest)
        db.withWriteTransaction {
            dao.retireJaWords()
            dao.retireEnWords()
            dao.retirePatterns()
            dao.retireGrammarQuestions()
            dao.retireToeicTopics()
            dao.retireToeicQuestions()
            dao.retireKanji()
            dao.upsertJaWords(bundle.jaWords)
            dao.upsertEnWords(bundle.enWords)
            dao.upsertPatterns(bundle.patterns)
            dao.upsertGrammarQuestions(bundle.grammarQuestions)
            dao.upsertToeicTopics(bundle.toeicTopics)
            dao.upsertToeicQuestions(bundle.toeicQuestions)
            dao.upsertKanji(bundle.kanji)
            dao.setMeta(ContentMetaEntity(version = bundle.version))
        }
        return ImportResult.IMPORTED
    }
}
