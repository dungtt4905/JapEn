package com.funnylanguage.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.funnylanguage.app.data.db.AppDatabase
import com.funnylanguage.app.data.study.CustomRepository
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
    private fun createVersion1(name: String) {
        val schema = Json.parseToJsonElement(
            File("schemas/com.funnylanguage.app.data.db.AppDatabase/1.json").readText()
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
        db.version = 1
        db.close()
    }

    @Test
    fun upgradingFromVersion1KeepsProgress() = runBlocking<Unit> {
        createVersion1("old.db")
        val db = AppDatabase.open(context, "old.db")
        val progress = db.progressDao().progress("j:a:a")!!
        assertEquals(3 to 2, progress.level to progress.wrongCount)
        assertEquals(3, db.habitDao().weeklyGoals().single().daysPerWeek)
        val custom = CustomRepository(db, Clock.systemUTC())
        custom.createTopic("N1")
        assertEquals(1, custom.topics().size)
        db.close()
    }
}
