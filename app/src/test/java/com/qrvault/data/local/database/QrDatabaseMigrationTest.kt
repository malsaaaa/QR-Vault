package com.qrvault.data.local.database

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.qrvault.util.BankApp
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class QrDatabaseMigrationTest {

    @Test
    fun `migration 1 to 2 keeps rows and defaults bank to NONE`() {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(ApplicationProvider.getApplicationContext())
                .name(null) // in-memory
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE qr_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                                "name TEXT NOT NULL, provider TEXT NOT NULL, description TEXT, " +
                                "imagePath TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)",
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build(),
        )
        val db = helper.writableDatabase
        db.execSQL("INSERT INTO qr_items (name, provider, description, imagePath, createdAt, updatedAt) VALUES ('Old QR','Maybank',NULL,'img.jpg',1,2)")

        QrDatabase.MIGRATION_1_2.migrate(db)

        db.query("SELECT name, provider, imagePath, bankApp FROM qr_items").use {
            it.moveToFirst()
            assertEquals("Old QR", it.getString(0))
            assertEquals("Maybank", it.getString(1))
            assertEquals("img.jpg", it.getString(2))
            assertEquals(BankApp.NONE, BankApp.fromKey(it.getString(3)))
        }
        helper.close()
    }
}
