package com.nestcat.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [EntryEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun entryDao(): EntryDao

    companion object {
        /** v2 → v3:增加图层 JSON / 缩略图列,并把 imagePath 放宽为可空;老数据保留 */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN layersJson TEXT")
                db.execSQL("ALTER TABLE entries ADD COLUMN previewPath TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS entries_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dateKey TEXT NOT NULL,
                        title TEXT,
                        imagePath TEXT,
                        layersJson TEXT,
                        previewPath TEXT,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO entries_new
                        (id, dateKey, title, imagePath, layersJson, previewPath, createdAt, updatedAt)
                    SELECT id, dateKey, title, imagePath, layersJson, previewPath, createdAt, updatedAt
                    FROM entries
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE entries")
                db.execSQL("ALTER TABLE entries_new RENAME TO entries")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "nestcat.db"
            )
                .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build()
    }
}
