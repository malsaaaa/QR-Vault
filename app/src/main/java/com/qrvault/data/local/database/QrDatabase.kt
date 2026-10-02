package com.qrvault.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [QrItem::class],
    version = 2,
    exportSchema = false,
)
abstract class QrDatabase : RoomDatabase() {

    abstract fun qrItemDao(): QrItemDao

    companion object {
        /** Adds the launcher bank selection; existing rows default to "NONE". */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE qr_items ADD COLUMN bankApp TEXT NOT NULL DEFAULT 'NONE'")
            }
        }
    }
}