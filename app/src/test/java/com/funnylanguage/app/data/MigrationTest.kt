package com.funnylanguage.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.progress.ProgressRepository
import com.funnylanguage.app.data.study.CustomRepository
import com.funnylanguage.app.domain.JlptLevel
import java.io.File
import java.time.Clock
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Cài đè bản mới lên bản 1.5 phải giữ nguyên tiến độ. */
@RunWith(RobolectricTestRunner::class)
class MigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Dựng database đúng như bản 1.5 tạo ra, theo lược đồ đã xuất. */
    private fun create(version: Int, name: String, extra: SQLiteDatabase.() -> Unit = {}) {
        val schema = Json.parseToJsonElement(
            File("schemas/com.funnylanguage.app.data.db.AppDatabase/$version.json").readText()
        ).jsonObject.getValue("database").jsonObject
        val file = context.getDatabasePath(name)
        file.parentFile!!.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content
        schema.getValue("entities").jsonArray.map { it.jsonObject }.forEach { entity ->
            val table = entity.text("tableName")
            db.execSQL(entity.text("createSql").replace("\${TABLE_NAME}", table))
            entity["indices"]?.jsonArray?.forEach {
                db.execSQL(it.jsonObject.text("createSql").replace("\${TABLE_NAME}", table))
            }
        }
        schema.getValue("setupQueries").jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
        db.execSQL(
            "INSERT INTO item_progress VALUES ('j:a:a', 'JA', 'JA_WORD', 'LEARNING', 3, 100, 2, 90, 95)"
        )
        db.execSQL("INSERT INTO weekly_goal VALUES ('TOEIC', 3)")
        db.extra()
        db.version = version
        db.close()
    }

    @Test
    fun upgradingFromVersion1KeepsProgress() = runBlocking<Unit> {
        create(1, "old.db")
        val db = AppDatabase.open(context, "old.db")
        val progress = db.progressDao().progress("j:a:a")!!
        assertEquals(3 to 2, progress.level to progress.wrongCount)
        assertEquals(3, db.habitDao().weeklyGoals().single().daysPerWeek)
        val custom = CustomRepository(db, Clock.systemUTC())
        custom.createTopic("N1")
        assertEquals(1, custom.topics().size)
        db.close()
    }

    /** Bản 2.0 → bản có đánh dấu sao: thêm bảng, tiến độ giữ nguyên. */
    @Test
    fun upgradingFromVersion3AddsStarsAndKeepsProgress() = runBlocking<Unit> {
        create(3, "v3.db")
        val db = AppDatabase.open(context, "v3.db")
        assertEquals(3, db.progressDao().progress("j:a:a")!!.level)
        ProgressRepository(db, Clock.systemUTC()).setStarred("j:a:a", true)
        assertEquals("j:a:a", db.progressDao().mark("j:a:a")?.itemId)
        db.close()
    }

    /** Bản 2.1 → bản có phiên âm: từ tiếng Anh cũ chưa có phiên âm, tiến độ giữ nguyên. */
    @Test
    fun upgradingFromVersion4AddsIpaColumn() = runBlocking<Unit> {
        create(4, "v4.db") {
            execSQL("INSERT INTO en_word VALUES ('e:a', 'a', 'n', 'nghĩa', 'en', '[]', '[]', '[]', '[]', 0, 0)")
        }
        val db = AppDatabase.open(context, "v4.db")
        assertEquals(null, db.contentDao().enWords().single().ipa)
        assertEquals(3, db.progressDao().progress("j:a:a")!!.level)
        db.close()
    }

    /** Bản 1.7 → 1.8:từ và mẫu đang có là N2, tiến độ giữ nguyên. */
    @Test
    fun upgradingFromVersion2MarksExistingContentAsN2() = runBlocking<Unit> {
        create(2, "v2.db") {
            execSQL("INSERT INTO ja_word VALUES ('j:a:a', 'a', 'a', 'n', NULL, 'nghĩa', 'en', '[]', 0, 0)")
            execSQL("INSERT INTO grammar_pattern VALUES ('n:a', 'a', 'nghĩa', 'N', '', '[]', '[]', 0, 0)")
        }
        val db = AppDatabase.open(context, "v2.db")
        val word = db.contentDao().jaWords().single()
        assertEquals(JlptLevel.N2, word.level)
        assertEquals(emptyList<String>(), word.synonyms + word.collocations)
        assertEquals(JlptLevel.N2, db.contentDao().patterns().single().level)
        assertEquals(3, db.progressDao().progress("j:a:a")!!.level)
        db.close()
    }
}
