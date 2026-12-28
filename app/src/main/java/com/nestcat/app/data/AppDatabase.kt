package com.nestcat.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        EntryEntity::class,
        CustomStickerEntity::class,
        CustomPaperEntity::class,
        SyncTombstoneEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun entryDao(): EntryDao
    abstract fun customStickerDao(): CustomStickerDao
    abstract fun customPaperDao(): CustomPaperDao
    abstract fun syncTombstoneDao(): SyncTombstoneDao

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

        /** v3 → v4:entries 加 syncId;新增自定义表情 / 自定义稿纸 / 同步墓碑三张表 */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE entries ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_stickers (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        filePath TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_papers (
                        id TEXT NOT NULL PRIMARY KEY,
                        label TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        imagePath TEXT,
                        baseType TEXT,
                        bgColor INTEGER NOT NULL,
                        lineColor INTEGER NOT NULL,
                        gapDp INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sync_tombstones (
                        syncId TEXT NOT NULL PRIMARY KEY,
                        kind TEXT NOT NULL,
                        deletedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "nestcat.db"
            )
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration()
                .build()
    }
}
