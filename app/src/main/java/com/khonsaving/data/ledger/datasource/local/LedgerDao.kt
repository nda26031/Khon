package com.khonsaving.data.ledger.datasource.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.khonsaving.data.ledger.datasource.local.entity.LedgerCategory
import com.khonsaving.data.ledger.datasource.local.entity.LedgerDraft
import com.khonsaving.data.ledger.datasource.local.entity.LedgerTransaction
import kotlinx.coroutines.flow.Flow

internal data class LedgerRecord(
    @Embedded val transaction: LedgerTransaction,
    @ColumnInfo(name = "categoryName") val categoryName: String,
    @ColumnInfo(name = "categoryIcon") val categoryIcon: String,
    @ColumnInfo(name = "categoryColor") val categoryColor: String,
)

@Dao
internal interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<LedgerCategory>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: LedgerCategory): Long

    @Query("SELECT * FROM categories WHERE hiddenAt IS NULL ORDER BY rowid")
    fun visibleCategories(): Flow<List<LedgerCategory>>

    @Query("SELECT EXISTS (SELECT 1 FROM categories)")
    suspend fun hasCategories(): Boolean

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun category(id: String): LedgerCategory?

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun transaction(id: String): LedgerTransaction?

    @Insert
    suspend fun insertTransaction(transaction: LedgerTransaction)

    @Query("UPDATE transactions SET deletedAt = :now, updatedAt = :now WHERE id = :id AND origin = 'MANUAL' AND deletedAt IS NULL")
    suspend fun undoManualTransaction(id: String, now: Long): Int

    @Query("""
        SELECT t.*, c.name AS categoryName, c.iconKey AS categoryIcon, c.colorKey AS categoryColor
        FROM transactions t JOIN categories c ON c.id = t.categoryId
        WHERE t.deletedAt IS NULL
        ORDER BY t.transactionDate DESC, t.minuteOfDay DESC, t.createdAt DESC, t.id DESC
        LIMIT :limit
    """)
    fun recent(limit: Int): Flow<List<LedgerRecord>>

    @Query("""
        SELECT * FROM transactions
        WHERE deletedAt IS NULL AND transactionDate >= :start AND transactionDate < :end
    """)
    fun postedBetween(start: String, end: String): Flow<List<LedgerTransaction>>

    @Query("SELECT * FROM drafts WHERE id = :id")
    suspend fun draft(id: String): LedgerDraft?

    @Query("SELECT * FROM drafts WHERE manualSlot = :kind")
    suspend fun manualDraft(kind: String): LedgerDraft?

    @Insert
    suspend fun insertDraft(draft: LedgerDraft)

    @Query("""
        UPDATE drafts SET state = 'CANCELLED', manualSlot = NULL, amountVnd = NULL,
        transactionDate = NULL, minuteOfDay = NULL, categoryId = NULL, note = NULL, updatedAt = :now
        WHERE id = :id AND origin = 'MANUAL' AND state = 'DRAFT'
    """)
    suspend fun cancelDraft(id: String, now: Long): Int

    @Query("DELETE FROM drafts WHERE id = :id AND origin = 'MANUAL' AND state = 'DRAFT'")
    suspend fun discardDraft(id: String): Int

    @Query("""
        UPDATE drafts SET state = 'POSTED', manualSlot = NULL, linkedTransactionId = :id, updatedAt = :now
        WHERE id = :id AND origin = 'MANUAL' AND state = 'DRAFT'
    """)
    suspend fun markDraftPosted(id: String, now: Long)
}
