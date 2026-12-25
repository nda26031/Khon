package com.khonsaving.data.ledger.datasource.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.khonsaving.data.ledger.datasource.local.entity.SelectedPaymentApp
import kotlinx.coroutines.flow.Flow

@Dao
internal interface PaymentAppDao {
    @Query("SELECT * FROM selected_payment_apps ORDER BY rowid")
    fun observeAll(): Flow<List<SelectedPaymentApp>>

    @Query("DELETE FROM selected_payment_apps")
    suspend fun clear()

    @Insert
    suspend fun insertAll(rows: List<SelectedPaymentApp>)
}
