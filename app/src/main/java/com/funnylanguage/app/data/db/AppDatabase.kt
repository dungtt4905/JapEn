package com.funnylanguage.app.data.db

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver

/**
 * Cấm migration phá hủy dữ liệu: không bao giờ gọi fallbackToDestructiveMigration.
 * Đổi lược đồ thì tăng version và viết migration.
 */
@Database(
    entities = [
        JaWordEntity::class,
        EnWordEntity::class,
        GrammarPatternEntity::class,
        GrammarQuestionEntity::class,
        ToeicTopicEntity::class,
        ToeicQuestionEntity::class,
        ContentMetaEntity::class,
        JaKanjiEntity::class,
        ItemProgressEntity::class,
        ReviewLogEntity::class,
        MeaningOverrideEntity::class,
        IssueReportEntity::class,
        ActivityLogEntity::class,
        SkillScheduleEntity::class,
        RunningTimerEntity::class,
        WeeklyGoalEntity::class,
        MilestoneShownEntity::class,
        CustomTopicEntity::class,
        CustomWordEntity::class,
        CustomQuestionEntity::class,
        ItemMarkEntity::class,
    ],
    version = 7,
    exportSchema = true,
    // Bản 2 thêm bảng chủ đề tự import; bản 3 thêm cột cho từ và mẫu tiếng Nhật; bản 4 thêm bảng đánh dấu sao;
    // bản 5 thêm cột phiên âm cho từ tiếng Anh; bản 6 thêm cột nghe hiểu cho câu hỏi (khu BJT);
    // bản 7 thêm bảng chữ Hán (phần Chiết tự).
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5), AutoMigration(from = 5, to = 6), AutoMigration(from = 6, to = 7),
    ],
)
@ColumnTypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contentDao(): ContentDao
    abstract fun progressDao(): ProgressDao
    abstract fun habitDao(): HabitDao
    abstract fun backupDao(): BackupDao
    abstract fun customDao(): CustomDao

    companion object {
        const val NAME = "funnylanguage.db"

        fun open(context: Context, name: String = NAME): AppDatabase =
            Room.databaseBuilder<AppDatabase>(context.applicationContext, context.getDatabasePath(name).absolutePath)
                .setDriver(AndroidSQLiteDriver())
                .build()
    }
}
