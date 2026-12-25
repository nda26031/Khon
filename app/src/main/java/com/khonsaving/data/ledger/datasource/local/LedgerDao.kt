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

/** Khoản chờ kèm tên danh mục (có thể chưa chọn danh mục). */
internal data class PendingRecord(
    @Embedded val draft: LedgerDraft,
    @ColumnInfo(name = "categoryName") val categoryName: String?,
    @ColumnInfo(name = "categoryKind") val categoryKind: String?,
    @ColumnInfo(name = "categoryHidden") val categoryHidden: Boolean,
)

/** Danh mục kèm số khoản chưa xoá và cờ đã từng được dùng, cho màn quản lý danh mục. */
internal data class LedgerCategoryUsage(
    @Embedded val category: LedgerCategory,
    @ColumnInfo(name = "transactionCount") val transactionCount: Int,
    @ColumnInfo(name = "used") val used: Boolean,
)

@Dao
internal interface LedgerDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<LedgerCategory>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategory(category: LedgerCategory): Long

    @Query("SELECT * FROM categories WHERE hiddenAt IS NULL ORDER BY rowid")
    fun visibleCategories(): Flow<List<LedgerCategory>>

    @Query("""
        SELECT c.*,
            (SELECT COUNT(*) FROM transactions t WHERE t.categoryId = c.id AND t.deletedAt IS NULL) AS transactionCount,
            (EXISTS (SELECT 1 FROM transactions t WHERE t.categoryId = c.id)
                OR EXISTS (SELECT 1 FROM drafts d WHERE d.categoryId = c.id)) AS used
        FROM categories c
        ORDER BY c.rowid
    """)
    fun managedCategories(): Flow<List<LedgerCategoryUsage>>

    @Query("SELECT * FROM categories WHERE kind = :kind AND nameKey = :nameKey")
    suspend fun categoryByName(kind: String, nameKey: String): LedgerCategory?

    @Query("UPDATE categories SET name = :name, nameKey = :nameKey, updatedAt = :now WHERE id = :id")
    suspend fun renameCategory(id: String, name: String, nameKey: String, now: Long): Int

    @Query("UPDATE categories SET hiddenAt = :hiddenAt, updatedAt = :now WHERE id = :id")
    suspend fun setCategoryHidden(id: String, hiddenAt: Long?, now: Long): Int

    /** Chỉ xoá khi chưa từng có khoản hay bản nháp nào tham chiếu; điều kiện nằm trong câu lệnh để xoá nguyên tử. */
    @Query("""
        DELETE FROM categories WHERE id = :id
        AND NOT EXISTS (SELECT 1 FROM transactions t WHERE t.categoryId = :id)
        AND NOT EXISTS (SELECT 1 FROM drafts d WHERE d.categoryId = :id)
    """)
    suspend fun deleteUnusedCategory(id: String): Int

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
        SELECT t.*, c.name AS categoryName, c.iconKey AS categoryIcon, c.colorKey AS categoryColor
        FROM transactions t JOIN categories c ON c.id = t.categoryId
        WHERE t.deletedAt IS NULL
        ORDER BY t.transactionDate DESC, t.minuteOfDay DESC, t.createdAt DESC, t.id DESC
    """)
    fun history(): Flow<List<LedgerRecord>>

    @Query("""
        SELECT * FROM categories c
        WHERE c.hiddenAt IS NULL OR EXISTS (
            SELECT 1 FROM transactions t WHERE t.categoryId = c.id AND t.deletedAt IS NULL
        )
        ORDER BY c.rowid
    """)
    fun historyCategories(): Flow<List<LedgerCategory>>

    @Query("""
        SELECT t.*, c.name AS categoryName, c.iconKey AS categoryIcon, c.colorKey AS categoryColor
        FROM transactions t JOIN categories c ON c.id = t.categoryId
        WHERE t.id = :id AND t.deletedAt IS NULL
    """)
    fun historyRecord(id: String): Flow<LedgerRecord?>

    @Query("""
        UPDATE transactions
        SET kind = :kind, amountVnd = :amount, transactionDate = :date, minuteOfDay = :minute,
            categoryId = :categoryId, note = :note, updatedAt = :updatedAt
        WHERE id = :id AND deletedAt IS NULL AND updatedAt = :expectedUpdatedAt
    """)
    suspend fun updateHistoryRecord(
        id: String, kind: String, amount: Long, date: String, minute: Int, categoryId: String,
        note: String, updatedAt: Long, expectedUpdatedAt: Long,
    ): Int

    @Query("UPDATE transactions SET deletedAt = :token, updatedAt = :token WHERE id = :id AND deletedAt IS NULL")
    suspend fun deleteHistoryRecord(id: String, token: Long): Int

    @Query("""
        UPDATE transactions SET deletedAt = NULL, updatedAt = :updatedAt
        WHERE id = :id AND deletedAt = :token AND updatedAt = :token
    """)
    suspend fun restoreHistoryRecord(id: String, token: Long, updatedAt: Long): Int

    @Query("""
        SELECT * FROM transactions
        WHERE deletedAt IS NULL AND transactionDate >= :start AND transactionDate < :end
    """)
    fun postedBetween(start: String, end: String): Flow<List<LedgerTransaction>>

    @Query("""
        SELECT t.*, c.name AS categoryName, c.iconKey AS categoryIcon, c.colorKey AS categoryColor
        FROM transactions t JOIN categories c ON c.id = t.categoryId
        WHERE t.deletedAt IS NULL AND t.transactionDate >= :start AND t.transactionDate < :end
        ORDER BY t.transactionDate DESC, t.minuteOfDay DESC, t.createdAt DESC, t.id DESC
    """)
    fun recordsBetween(start: String, end: String): Flow<List<LedgerRecord>>

    @Query("SELECT * FROM drafts WHERE id = :id")
    suspend fun draft(id: String): LedgerDraft?

    @Query("""
        SELECT d.*, c.name AS categoryName, c.kind AS categoryKind, (c.hiddenAt IS NOT NULL) AS categoryHidden
        FROM drafts d LEFT JOIN categories c ON c.id = d.categoryId
        WHERE d.state = 'PENDING'
        ORDER BY d.createdAt DESC, d.id DESC
    """)
    fun pending(): Flow<List<PendingRecord>>

    /** Một khoản chờ theo ID ở mọi trạng thái, kèm thông tin danh mục để kiểm tra bằng cùng quy tắc với giao diện. */
    @Query("""
        SELECT d.*, c.name AS categoryName, c.kind AS categoryKind, (c.hiddenAt IS NOT NULL) AS categoryHidden
        FROM drafts d LEFT JOIN categories c ON c.id = d.categoryId
        WHERE d.id = :id
    """)
    suspend fun pendingRecord(id: String): PendingRecord?

    /** Chỉ sửa khi còn đang chờ; giữ nguyên ID, nguồn và thời điểm tạo. */
    @Query("""
        UPDATE drafts SET kind = :kind, amountVnd = :amount, transactionDate = :date, minuteOfDay = :minute,
            categoryId = :categoryId, note = :note, updatedAt = :now
        WHERE id = :id AND state = 'PENDING'
    """)
    suspend fun updatePending(
        id: String, kind: String, amount: Long, date: String, minute: Int, categoryId: String, note: String, now: Long,
    ): Int

    /** Chỉ huỷ khi còn đang chờ: dòng trả về là 1 cho đúng lần huỷ đầu tiên. */
    @Query("""
        UPDATE drafts SET state = 'CANCELLED', manualSlot = NULL, updatedAt = :now
        WHERE id = :id AND state = 'PENDING'
    """)
    suspend fun cancelPending(id: String, now: Long): Int

    @Query("SELECT COUNT(*) FROM drafts WHERE state = 'PENDING'")
    fun pendingCount(): Flow<Int>

    /** Lưu lặp cùng ID bị bỏ qua (trả -1), nên không ghi đè bản đầu hay tạo bản thứ hai. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDraftIfAbsent(draft: LedgerDraft): Long

    /** Chỉ đổi khi còn đang chờ: dòng trả về là 1 cho đúng lần xác nhận đầu tiên. */
    @Query("""
        UPDATE drafts SET state = 'POSTED', manualSlot = NULL, linkedTransactionId = :id, updatedAt = :now
        WHERE id = :id AND state = 'PENDING'
    """)
    suspend fun markPendingPosted(id: String, now: Long): Int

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
