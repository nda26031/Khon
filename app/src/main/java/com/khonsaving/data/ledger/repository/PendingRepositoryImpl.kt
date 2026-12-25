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
import com.khonsaving.domain.ledger.model.MAX_NOTE_LENGTH
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingEdit
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.problems
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.PendingCancelResult
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingSaveResult
import com.khonsaving.domain.ledger.repository.PendingUpdateResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class PendingRepositoryImpl(
    private val database: LedgerDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : PendingRepository {
    private val dao = database.ledgerDao()

    private fun today(now: Long) = ledgerCalendar(now).ledgerDate()

    override val pending: Flow<AppResult<List<PendingItem>>> = dao.pending().map { rows ->
        rows.map { it.toPendingItem() }
    }.asResult()

    /**
     * Thêm nếu chưa có rồi đọc lại bản đang lưu trong cùng một giao dịch, nên kết quả phản ánh đúng số liệu thật:
     * lưu lặp cùng ID không ghi đè mà báo [PendingSaveResult.AlreadyPending] kèm khoản đang lưu.
     */
    override suspend fun save(item: NewPending): AppResult<PendingSaveResult> = safeCall { database.withTransaction {
        val now = clock()
        val inserted = dao.insertDraftIfAbsent(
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
                note = item.title.take(MAX_NOTE_LENGTH),
                createdAt = now,
                updatedAt = now,
            ),
        )
        val record = checkNotNull(dao.pendingRecord(item.id)) { "Khoản chờ vừa lưu phải đọc lại được" }
        when {
            inserted != -1L -> PendingSaveResult.Created(record.toPendingItem())
            record.draft.state == "PENDING" -> PendingSaveResult.AlreadyPending(record.toPendingItem())
            else -> PendingSaveResult.AlreadyHandled
        }
    } }

    /**
     * Kiểm tra trạng thái, ghi giao dịch và đánh dấu đã ghi nằm trong cùng một giao dịch Room. Chỉ lần đầu
     * thấy khoản còn đang chờ mới ghi; các lần sau (bấm lặp, gọi đồng thời) thấy đã ghi nên giữ nguyên kết quả.
     * Quy tắc "ghi được chưa" là [problems], cùng quy tắc giao diện dùng để khoá nút.
     */
    override suspend fun confirm(id: String): AppResult<PendingConfirmResult> = safeCall { database.withTransaction {
        val record = dao.pendingRecord(id)
        if (record == null || record.draft.state != "PENDING") return@withTransaction PendingConfirmResult.AlreadyHandled
        val now = clock()
        val item = record.toPendingItem()
        val problems = item.problems(today(now))
        if (problems.isNotEmpty()) return@withTransaction PendingConfirmResult.Incomplete(problems)
        // Không có vấn đề nào nghĩa là mọi trường đều có giá trị hợp lệ.
        dao.insertTransaction(
            LedgerTransaction(
                id, item.kind!!.name, item.amountVnd!!, item.date!!, item.minuteOfDay!!,
                item.categoryId!!, item.title, record.draft.origin, now, now,
            ),
        )
        dao.markPendingPosted(id, now)
        PendingConfirmResult.Posted(id)
    } }

    override suspend fun update(id: String, edit: PendingEdit): AppResult<PendingUpdateResult> = safeCall {
        database.withTransaction {
            val record = dao.pendingRecord(id)
            if (record == null || record.draft.state != "PENDING") return@withTransaction PendingUpdateResult.AlreadyHandled
            val now = clock()
            val category = dao.category(edit.categoryId)
            val candidate = record.toPendingItem().copy(
                kind = edit.kind,
                amountVnd = edit.amountVnd,
                date = edit.date,
                minuteOfDay = edit.minuteOfDay,
                categoryId = edit.categoryId,
                categoryName = category?.name,
                categoryKind = category?.kind?.let { name -> EntryKind.entries.firstOrNull { it.name == name } },
                categoryHidden = category?.hiddenAt != null,
            )
            val problems = candidate.problems(today(now))
            if (problems.isNotEmpty()) return@withTransaction PendingUpdateResult.Invalid(problems)
            val changed = dao.updatePending(
                id, edit.kind.name, edit.amountVnd, edit.date, edit.minuteOfDay, edit.categoryId,
                edit.title.take(MAX_NOTE_LENGTH), now,
            )
            if (changed == 1) PendingUpdateResult.Updated else PendingUpdateResult.AlreadyHandled
        }
    }

    override suspend fun cancel(id: String): AppResult<PendingCancelResult> = safeCall {
        if (dao.cancelPending(id, clock()) == 1) PendingCancelResult.Cancelled else PendingCancelResult.AlreadyHandled
    }
}
