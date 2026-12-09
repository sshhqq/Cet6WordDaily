package com.cet6.worddaily.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StudyRecord::class],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun studyRecordDao(): StudyRecordDao

    companion object {
        private const val DB_NAME = "cet6_word_daily.db"

        /**
         * v1 → v2：新增四级词库，学习记录加 bank 列，主键改为 (bank, wordId)。
         * 旧记录全部是六级词库的，迁移时 bank 填 'CET6'，标记不丢失。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `study_records_new` (" +
                        "`bank` TEXT NOT NULL, `wordId` INTEGER NOT NULL, " +
                        "`date` TEXT NOT NULL, `status` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, PRIMARY KEY(`bank`, `wordId`))"
                )
                db.execSQL(
                    "INSERT INTO `study_records_new` (`bank`, `wordId`, `date`, `status`, `updatedAt`) " +
                        "SELECT 'CET6', `wordId`, `date`, `status`, `updatedAt` FROM `study_records`"
                )
                db.execSQL("DROP TABLE `study_records`")
                db.execSQL("ALTER TABLE `study_records_new` RENAME TO `study_records`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_study_records_date` " +
                        "ON `study_records` (`date`)"
                )
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
