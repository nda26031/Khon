package com.khonsaving.domain.ledger.repository

import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.ManualEntry
import kotlinx.coroutines.flow.Flow

internal interface HistoryRepository {
    fun records(): Flow<List<HistoryRecord>>
    fun categories(): Flow<List<EntryCategory>>
    fun record(id: String): Flow<HistoryRecord?>
    suspend fun update(entry: ManualEntry, expectedUpdatedAt: Long): HistoryUpdate
    suspend fun delete(id: String): Long?
    suspend fun undoDelete(id: String, deletionToken: Long)
}

internal enum class HistoryUpdate { Saved, InvalidFields, InvalidCategory, Changed }
