package com.khonsaving

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.MIGRATION_1_2
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Nâng cấp từ bản chỉ có sổ lên bản có ngân hàng sử dụng không được làm mất khoản đã ghi. */
@RunWith(AndroidJUnit4::class)
class LedgerMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), LedgerDatabase::class.java)

    private val name = "khon-migration-test"

    @Test
    fun migrationFrom1To2KeepsTheLedgerAndAddsAnEmptySelectionTable() {
        helper.createDatabase(name, 1).use { db ->
            db.execSQL("INSERT INTO categories VALUES('c1','EXPENSE','Ăn uống','an uong','food','food',NULL,1,1)")
            db.execSQL("INSERT INTO transactions VALUES('t1','EXPENSE',57312,'2026-12-24',600,'c1','Mẫu giữ nguyên','manual',1,1,NULL)")
        }

        val migrated = helper.runMigrationsAndValidate(name, 2, true, MIGRATION_1_2)

        migrated.query("SELECT amountVnd, note, categoryId FROM transactions").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals(57_312L, cursor.getLong(0))
            assertEquals("Mẫu giữ nguyên", cursor.getString(1))
            assertEquals("c1", cursor.getString(2))
        }
        migrated.query("SELECT name FROM categories").use { cursor ->
            cursor.moveToFirst()
            assertEquals("Ăn uống", cursor.getString(0))
        }
        migrated.query("SELECT COUNT(*) FROM selected_payment_apps").use { cursor ->
            cursor.moveToFirst()
            assertEquals(0, cursor.getInt(0))
        }
        // Bảng mới dùng được ngay sau khi nâng cấp.
        migrated.execSQL("INSERT INTO selected_payment_apps (appId, enabled, isDefault, updatedAt) VALUES('MB',1,1,5)")
        migrated.query("SELECT appId FROM selected_payment_apps").use { cursor ->
            cursor.moveToFirst()
            assertEquals("MB", cursor.getString(0))
        }
        migrated.close()
    }
}
