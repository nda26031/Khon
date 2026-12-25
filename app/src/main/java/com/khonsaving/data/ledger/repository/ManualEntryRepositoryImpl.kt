package com.khonsaving.data.ledger.repository

import androidx.room.withTransaction
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.asResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.seedDefaultCategories
import com.khonsaving.data.ledger.datasource.local.newCategory
import com.khonsaving.data.ledger.datasource.local.validCategoryName
import com.khonsaving.data.ledger.datasource.local.entity.LedgerDraft
import com.khonsaving.data.ledger.datasource.local.entity.LedgerTransaction
import com.khonsaving.data.ledger.mapper.toEntryCategory
import com.khonsaving.data.ledger.mapper.toManualEntry
import com.khonsaving.data.ledger.mapper.toPostResult
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.hasValidFields
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.AddCategoryResult
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.repository.KeepDraftResult
import com.khonsaving.domain.ledger.repository.ManualEntryRepository
import com.khonsaving.domain.ledger.repository.PostResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ManualEntryRepositoryImpl(
    private val database: LedgerDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : ManualEntryRepository {
    private val dao = database.ledgerDao()

    override val categories: Flow<AppResult<List<EntryCategory>>> = dao.visibleCategories().map { items ->
        items.map { it.toEntryCategory() }
    }.asResult()

    override suspend fun seedCategories(): AppResult<Unit> = safeCall {
        database.seedDefaultCategories(clock())
        Unit
    }

    override suspend fun currentDraft(kind: EntryKind): AppResult<String?> = safeCall { dao.manualDraft(kind.name)?.id }

    override suspend fun loadDraft(id: String): AppResult<ManualEntry?> = safeCall {
        dao.draft(id)?.takeIf { it.state == "DRAFT" && it.origin == "MANUAL" }?.toManualEntry()
    }

    override suspend fun keepDraft(entry: ManualEntry, replace: Boolean): AppResult<KeepDraftResult> = safeCall { database.withTransaction {
        if (existing(entry.id) != null) return@withTransaction KeepDraftResult.Closed
        val now = clock()
        val previous = dao.draft(entry.id)
        val previousInSlot = dao.manualDraft(entry.kind.name)
        if (previousInSlot != null && previousInSlot.id != entry.id) {
            if (!replace) return@withTransaction KeepDraftResult.Occupied
            dao.cancelDraft(previousInSlot.id, now)
        }
        dao.discardDraft(entry.id)
        dao.insertDraft(
            LedgerDraft(
                id = entry.id,
                origin = "MANUAL",
                state = "DRAFT",
                manualSlot = entry.kind.name,
                kind = entry.kind.name,
                amountVnd = entry.amountVnd,
                transactionDate = entry.date,
                minuteOfDay = entry.minuteOfDay,
                categoryId = dao.category(entry.categoryId)?.id,
                note = entry.note,
                createdAt = previous?.createdAt ?: now,
                updatedAt = now,
            ),
        )
        KeepDraftResult.Kept
    } }

    override suspend fun discardDraft(id: String): AppResult<Unit> = safeCall {
        database.withTransaction {
            if (existing(id) != null) return@withTransaction
            val now = clock()
            if (dao.cancelDraft(id, now) == 0) {
                dao.insertDraft(LedgerDraft(id, "MANUAL", "CANCELLED", null, null, null, null, null, null, null, now, now))
            }
        }
    }

    // Tên sai và tên trùng là kết quả nghiệp vụ riêng; lỗi lưu trữ nằm ở nhánh Failure.
    override suspend fun addCategory(kind: EntryKind, input: String): AppResult<AddCategoryResult> = safeCall {
        val name = validCategoryName(input) ?: return@safeCall AddCategoryResult.InvalidName
        val category = newCategory(kind, name, clock())
        if (dao.insertCategory(category) == -1L) AddCategoryResult.Duplicate
        else AddCategoryResult.Added(category.toEntryCategory())
    }

    override suspend fun existingResult(id: String): AppResult<PostResult?> = safeCall { existing(id) }

    // Bản thô dùng trong giao dịch Room; bản công khai ở trên bọc lỗi thành AppResult.
    private suspend fun existing(id: String): PostResult? {
        val existing = dao.transaction(id) ?: return if (dao.draft(id)?.state == "CANCELLED") {
            PostResult.Discarded
        } else {
            null
        }
        if (existing.deletedAt != null) return PostResult.AlreadyUndone
        return existing.toPostResult(requireNotNull(dao.category(existing.categoryId)).name)
    }

    override suspend fun post(entry: ManualEntry): AppResult<PostResult> = safeCall { database.withTransaction {
        existing(entry.id)?.let { return@withTransaction it }
        val now = clock()
        if (!entry.hasValidFields(ledgerCalendar(now).ledgerDate())) {
            return@withTransaction PostResult.InvalidFields
        }
        val category = dao.category(entry.categoryId)
        if (category == null || category.hiddenAt != null || category.kind != entry.kind.name) {
            return@withTransaction PostResult.InvalidCategory
        }
        val transaction = LedgerTransaction(
            entry.id, entry.kind.name, entry.amountVnd, entry.date, entry.minuteOfDay,
            category.id, entry.note, "MANUAL", now, now,
        )
        dao.insertTransaction(transaction)
        dao.markDraftPosted(entry.id, now)
        transaction.toPostResult(category.name)
    } }

    override suspend fun undo(id: String): AppResult<Unit> = safeCall {
        dao.undoManualTransaction(id, clock())
        Unit
    }
}
