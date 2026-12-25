package com.khonsaving.data.ledger.datasource.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.khonsaving.data.ledger.datasource.local.entity.LedgerCategory
import com.khonsaving.data.ledger.datasource.local.entity.LedgerDraft
import com.khonsaving.data.ledger.datasource.local.entity.LedgerTransaction
import com.khonsaving.data.ledger.datasource.local.entity.SelectedPaymentApp

@Database(
    entities = [LedgerCategory::class, LedgerTransaction::class, LedgerDraft::class, SelectedPaymentApp::class],
    version = 2,
    exportSchema = true,
)
internal abstract class LedgerDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao
    abstract fun paymentAppDao(): PaymentAppDao
}
