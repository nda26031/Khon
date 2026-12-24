package com.khonsaving.domain.ledger.repository

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import kotlinx.coroutines.flow.Flow

internal data class EntryCategory(
    val id: String,
    val kind: EntryKind,
    val name: String,
    val iconKey: String,
    val colorKey: String,
)

internal sealed interface PostResult {
    data class Saved(
        val id: String,
        val kind: EntryKind,
        val amountVnd: Long,
        val transactionDate: String,
        val minuteOfDay: Int,
        val categoryName: String,
    ) : PostResult

    data object InvalidFields : PostResult
    data object InvalidCategory : PostResult
    data object AlreadyUndone : PostResult
    data object Discarded : PostResult
}

internal enum class KeepDraftResult { Kept, Occupied, Closed }

internal interface ManualEntryRepository {
    val categories: Flow<List<EntryCategory>>

    suspend fun seedCategories()
    suspend fun currentDraft(kind: EntryKind): String?
    suspend fun loadDraft(id: String): ManualEntry?
    suspend fun keepDraft(entry: ManualEntry, replace: Boolean): KeepDraftResult
    suspend fun discardDraft(id: String)
    suspend fun addCategory(kind: EntryKind, input: String): EntryCategory?
    suspend fun existingResult(id: String): PostResult?
    suspend fun post(entry: ManualEntry): PostResult
    suspend fun undo(id: String)
}
