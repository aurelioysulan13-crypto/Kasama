package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_meta")
data class KasamaMetaEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Dao
interface KasamaMetaDao {
    @Query("SELECT * FROM app_meta WHERE `key` = :key LIMIT 1")
    fun observeValue(key: String): Flow<KasamaMetaEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: KasamaMetaEntity)
}

@Database(
    entities = [
        KasamaMetaEntity::class,
        SubjectEntity::class,
        ClassSessionEntity::class,
        Task::class,
        HolidayEntity::class,
        StudySessionEntity::class,
        ExamEntity::class,
        NoteEntity::class,
        ExamNoteCrossRef::class,
        StudyCardEntity::class,
        ReviewSessionEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class KasamaDatabase : RoomDatabase() {
    abstract fun metaDao(): KasamaMetaDao
    abstract fun subjectDao(): SubjectDao
    abstract fun classSessionDao(): ClassSessionDao
    abstract fun taskDao(): TaskDao
    abstract fun holidayDao(): HolidayDao
    abstract fun studySessionDao(): StudySessionDao
    abstract fun examDao(): ExamDao
    abstract fun noteDao(): NoteDao
    abstract fun reviewDao(): ReviewDao

    @androidx.room.Transaction
    open suspend fun clearAllUserData(userId: String) {
        if (userId.isBlank()) return
        reviewDao().clearAllCardsForUser(userId)
        reviewDao().clearAllSessionsForUser(userId)
        noteDao().clearAllLinksForUser(userId)
        noteDao().clearAllForUser(userId)
        examDao().clearAllForUser(userId)
        studySessionDao().clearAllForUser(userId)
        taskDao().clearAllForUser(userId)
        classSessionDao().clearAllForUser(userId)
        subjectDao().clearAllForUser(userId)
        holidayDao().clearAllForUser(userId)
    }

    companion object {
        @Volatile
        private var INSTANCE: KasamaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `subjects` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `teacher` TEXT NOT NULL,
                        `room` TEXT NOT NULL,
                        `colorIndex` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `class_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `subjectId` INTEGER NOT NULL,
                        `weekday` INTEGER NOT NULL,
                        `startMinutes` INTEGER NOT NULL,
                        `endMinutes` INTEGER NOT NULL,
                        `room` TEXT NOT NULL,
                        `yearLevel` TEXT NOT NULL,
                        `section` TEXT NOT NULL,
                        `teacher` TEXT NOT NULL,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_class_sessions_subjectId` ON `class_sessions` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_class_sessions_weekday` ON `class_sessions` (`weekday`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `deadline` INTEGER,
                        `priority` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isCompleted` ON `tasks` (`isCompleted`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_deadline` ON `tasks` (`deadline`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `holidays` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `name` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_holidays_dateIso` ON `holidays` (`dateIso`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `taskId` INTEGER,
                        `taskTitleSnapshot` TEXT NOT NULL,
                        `phase` TEXT NOT NULL,
                        `durationMinutes` INTEGER NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL,
                        FOREIGN KEY(`taskId`) REFERENCES `tasks`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_taskId` ON `study_sessions` (`taskId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_sessions_completedAtMillis` ON `study_sessions` (`completedAtMillis`)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `subjectId` INTEGER REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `type` TEXT NOT NULL DEFAULT 'ASSIGNMENT'")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `dueDateIso` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `dueTimeMinutes` INTEGER")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'TO_DO'")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `checklistJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `reminderTiming` TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `completedAt` INTEGER")
                db.execSQL("UPDATE `tasks` SET `status` = 'DONE' WHERE `isCompleted` = 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_subjectId` ON `tasks` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_status` ON `tasks` (`status`)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exams` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subjectId` INTEGER,
                        `dateIso` TEXT NOT NULL,
                        `timeMinutes` INTEGER,
                        `room` TEXT NOT NULL,
                        `type` TEXT NOT NULL DEFAULT 'MIDTERM',
                        `coverageJson` TEXT NOT NULL DEFAULT '[]',
                        `weightPercent` REAL,
                        `status` TEXT NOT NULL DEFAULT 'UPCOMING',
                        `score` REAL,
                        `total` REAL,
                        `createdAt` INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exams_subjectId` ON `exams` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exams_dateIso` ON `exams` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exams_status` ON `exams` (`status`)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subjectId` INTEGER,
                        `content` TEXT NOT NULL,
                        `pinned` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL DEFAULT 0,
                        `updatedAt` INTEGER NOT NULL DEFAULT 0,
                        `tagsJson` TEXT NOT NULL DEFAULT '[]',
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_subjectId` ON `notes` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_pinned` ON `notes` (`pinned`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updatedAt` ON `notes` (`updatedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exam_note_links` (
                        `examId` INTEGER NOT NULL,
                        `noteId` INTEGER NOT NULL,
                        PRIMARY KEY(`examId`, `noteId`),
                        FOREIGN KEY(`examId`) REFERENCES `exams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_note_links_examId` ON `exam_note_links` (`examId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_exam_note_links_noteId` ON `exam_note_links` (`noteId`)")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `exams` ADD COLUMN `readinessPercent` INTEGER")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `study_cards` (
                        `cardKey` TEXT NOT NULL PRIMARY KEY,
                        `noteId` INTEGER,
                        `subjectId` INTEGER,
                        `question` TEXT NOT NULL,
                        `answer` TEXT NOT NULL,
                        `strength` INTEGER NOT NULL DEFAULT 0,
                        `isCustom` INTEGER NOT NULL DEFAULT 0,
                        `wrongOptionsJson` TEXT NOT NULL DEFAULT '[]',
                        `updatedAt` INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`subjectId`) REFERENCES `subjects`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_cards_noteId` ON `study_cards` (`noteId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_cards_subjectId` ON `study_cards` (`subjectId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_study_cards_strength` ON `study_cards` (`strength`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `review_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL DEFAULT 0,
                        `setTitle` TEXT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `score` INTEGER NOT NULL,
                        `total` INTEGER NOT NULL,
                        `durationSeconds` INTEGER NOT NULL,
                        `examId` INTEGER,
                        FOREIGN KEY(`examId`) REFERENCES `exams`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_sessions_dateIso` ON `review_sessions` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_sessions_examId` ON `review_sessions` (`examId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_sessions_completedAtMillis` ON `review_sessions` (`completedAtMillis`)")
            }
        }

        fun getInstance(context: Context): KasamaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KasamaDatabase::class.java,
                    "kasama_database"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

typealias AppDatabase = KasamaDatabase
