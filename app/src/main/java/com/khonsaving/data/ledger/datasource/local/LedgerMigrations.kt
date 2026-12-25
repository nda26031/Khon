package com.khonsaving.data.ledger.datasource.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** F02: thêm bảng ngân hàng sử dụng. Không đụng tới bảng sổ nên khoản đã ghi giữ nguyên. */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `selected_payment_apps` (" +
                "`appId` TEXT NOT NULL, " +
                "`enabled` INTEGER NOT NULL, " +
                "`isDefault` INTEGER NOT NULL, " +
                "`label` TEXT, " +
                "`packageName` TEXT, " +
                "`updatedAt` INTEGER NOT NULL, " +
                "PRIMARY KEY(`appId`))",
        )
    }
}
