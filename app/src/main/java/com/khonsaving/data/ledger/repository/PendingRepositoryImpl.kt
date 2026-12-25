package com.khonsaving.data.ledger.repository

import androidx.room.withTransaction
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.asResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.entity.LedgerDraft
import com.khonsaving.data.ledger.datasource.local.entity.LedgerTransaction
import com.khonsaving.data.ledger.mapper.toPendingItem
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.hasValidFields
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class PendingRepositoryImpl(
    private val database: LedgerDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : PendingRepository {
    private val dao = database.ledgerDao()

    override val pending: Flow<AppResult<List<PendingItem>>> = dao.pending().map { rows ->
        rows.map { it.toPendingItem() }
    }.asResult()

    override suspend fun save(item: NewPending): AppResult<Unit> = safeCall {
        val now = clock()
        dao.insertDraftIfAbsent(
            LedgerDraft(
                id = item.id,
                origin = item.source.name,
                state = "PENDING",
                manualSlot = null,
                kind = item.kind?.name,
                amountVnd = item.amountVnd,
                transactionDate = item.date,
                minuteOfDay = item.minuteOfDay,
                categoryId = item.categoryId,
                note = item.title,
                createdAt = now,
                updatedAt = now,
            ),
        )
        Unit
    }

    /**
     * Kiểm tra trạng thái, ghi giao dịch và đánh dấu đã ghi nằm trong cùng một giao dịch Room. Chỉ lần đầu
     * thấy khoản còn đang chờ mới ghi; các lần sau (bấm lặp, gọi đồng thời) thấy đã ghi nên giữ nguyên kết quả.
     */
    override suspend fun confirm(id: String): AppResult<PendingConfirmResult> = safeCall { database.withTransaction {
        val draft = dao.draft(id)
        if (draft == null || draft.state != "PENDING") return@withTransaction PendingConfirmResult.AlreadyHandled
        val now = clock()
        val kind = draft.kind?.let { name -> EntryKind.entries.firstOrNull { it.name == name } }
        val category = draft.categoryId?.let { dao.category(it) }
        val entry = if (kind == null || draft.amountVnd == null || draft.transactionDate == null ||
            draft.minuteOfDay == null || category == null
        ) {
            null
        } else {
            ManualEntry(id, kind, draft.amountVnd, category.id, draft.transactionDate, draft.minuteOfDay, draft.note.orEmpty())
        }
        if (entry == null || !entry.hasValidFields(ledgerCalendar(now).ledgerDate()) ||
            category!!.hiddenAt != null || category.kind != entry.kind.name
        ) {
            return@withTransaction PendingConfirmResult.Incomplete
        }
        dao.insertTransaction(
            LedgerTransaction(
                id, entry.kind.name, entry.amountVnd, entry.date, entry.minuteOfDay,
                category.id, entry.note, draft.origin, now, now,
            ),
        )
        dao.markPendingPosted(id, now)
        PendingConfirmResult.Posted(id)
    } }
}
