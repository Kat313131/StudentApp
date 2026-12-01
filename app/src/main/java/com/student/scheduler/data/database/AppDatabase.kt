package com.student.scheduler.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Room database for the app: 6 tables total (Subject, Lesson, Task, Tag, User —
 * main entities — plus the TaskTagCrossRef junction table), covering both
 * the required 1-to-many and many-to-many relations.
 *
 * v2: добавлены учётные записи (users) и владелец задания (tasks.userId).
 */
@Database(
    entities = [
        SubjectEntity::class,
        LessonEntity::class,
        TaskEntity::class,
        TagEntity::class,
        TaskTagCrossRef::class,
        UserEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun subjectDao(): SubjectDao
    abstract fun lessonDao(): LessonDao
    abstract fun taskDao(): TaskDao
    abstract fun tagDao(): TagDao
    abstract fun userDao(): UserDao

    companion object {

        /** v1 -> v2: существующие данные сохраняются, старые задания получают userId = 0 («ничьи»). */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `users` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`login` TEXT NOT NULL, " +
                        "`displayName` TEXT NOT NULL, " +
                        "`passwordHash` TEXT NOT NULL, " +
                        "`salt` TEXT NOT NULL, " +
                        "`role` TEXT NOT NULL, " +
                        "`createdAtMillis` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_users_login` ON `users` (`login`)")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `userId` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_userId` ON `tasks` (`userId`)")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Returns the singleton database instance, creating it (and seeding
         * it with demo data on first launch) if needed. [scope] is used to
         * run the one-off seed insert in the background right after the
         * database file is created.
         */
        fun getInstance(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "student.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // First-ever launch: populate with demo subjects/lessons/tasks
                            // so the UI is never empty out of the box.
                            scope.launch {
                                INSTANCE?.let { DatabaseSeeder.seed(it) }
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
