package com.khonsaving.data.ledger.repository

import androidx.room.withTransaction
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.asResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.LedgerRecord
import com.khonsaving.data.ledger.mapper.toEntryCategory
import com.khonsaving.data.ledger.mapper.toPostedTransaction
import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.hasValidFields
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.HistoryRepository
import com.khonsaving.domain.ledger.repository.HistoryUpdate
import kotlinx.coroutines.flow.map

internal class HistoryRepositoryImpl(
    private val database: LedgerDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : HistoryRepository {
    private val dao = database.ledgerDao()

    override fun records() = dao.history().map { rows -> rows.map { it.toHistoryRecord() } }.asResult()

    override fun categories() = dao.historyCategories().map { rows -> rows.map { it.toEntryCategory() } }.asResult()

    override fun record(id: String) = dao.historyRecord(id).map { row -> row?.toHistoryRecord() }.asResult()

    override suspend fun update(entry: ManualEntry, expectedUpdatedAt: Long): AppResult<HistoryUpdate> = safeCall { database.withTransaction {
        val existing = dao.transaction(entry.id)
        if (existing == null || existing.deletedAt != null || existing.updatedAt != expectedUpdatedAt) {
            return@withTransaction HistoryUpdate.Changed
        }
        val now = clock()
        if (!entry.hasValidFields(ledgerCalendar(now).ledgerDate())) return@withTransaction HistoryUpdate.InvalidFields
        val category = dao.category(entry.categoryId)
        if (category == null || category.kind != entry.kind.name ||
            (category.hiddenAt != null && category.id != existing.categoryId)
        ) return@withTransaction HistoryUpdate.InvalidCategory
        val changed = dao.updateHistoryRecord(
            entry.id, entry.kind.name, entry.amountVnd, entry.date, entry.minuteOfDay, category.id, entry.note,
            maxOf(now, existing.updatedAt + 1), expectedUpdatedAt,
        )
        if (changed == 1) HistoryUpdate.Saved else HistoryUpdate.Changed
    } }

    override suspend fun delete(id: String): AppResult<Long?> = safeCall { database.withTransaction {
        val existing = dao.transaction(id)?.takeIf { it.deletedAt == null } ?: return@withTransaction null
        val token = maxOf(clock(), existing.updatedAt + 1)
        token.takeIf { dao.deleteHistoryRecord(id, it) == 1 }
    } }

    // Chỉ khôi phục được khi khoản vẫn đúng mã xoá; 0 dòng nghĩa là khoản đã đổi nên báo `false`.
    override suspend fun undoDelete(id: String, deletionToken: Long): AppResult<Boolean> = safeCall {
        dao.restoreHistoryRecord(id, deletionToken, maxOf(clock(), deletionToken + 1)) == 1
    }
}

internal fun LedgerRecord.toHistoryRecord() = HistoryRecord(
    transaction.toPostedTransaction(), transaction.categoryId, categoryName, categoryIcon, categoryColor,
    transaction.note, transaction.origin, transaction.updatedAt,
)
