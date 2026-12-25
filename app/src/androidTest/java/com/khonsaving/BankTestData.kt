package com.khonsaving

import android.content.Context
import androidx.room.Room
import com.khonsaving.core.di.LedgerDatabaseFile
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.MIGRATION_1_2
import com.khonsaving.data.ledger.datasource.local.entity.SelectedPaymentApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** Đọc và dọn bảng ngân hàng sử dụng trong sổ thử (xem [KhonTestRunner]) qua một kết nối Room riêng. */
internal object BankTestData {
    private fun <T> withDatabase(context: Context, block: suspend (LedgerDatabase) -> T): T {
        val database = Room.databaseBuilder(
            context,
            LedgerDatabase::class.java,
            LedgerDatabaseFile.path(context),
        ).addMigrations(MIGRATION_1_2).build()
        return try {
            runBlocking { block(database) }
        } finally {
            database.close()
        }
    }

    fun rows(context: Context): List<SelectedPaymentApp> =
        withDatabase(context) { it.paymentAppDao().observeAll().first() }

    fun clear(context: Context) = withDatabase(context) { it.paymentAppDao().clear() }
}
