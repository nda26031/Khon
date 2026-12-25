package com.khonsaving.domain.ledger.repository

import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.ManualEntry
import kotlinx.coroutines.flow.Flow

internal interface HistoryRepository {
    fun records(): Flow<AppResult<List<HistoryRecord>>>
    fun categories(): Flow<AppResult<List<EntryCategory>>>
    fun record(id: String): Flow<AppResult<HistoryRecord?>>

    // AppResult.Failure là lỗi hạ tầng; kết quả nghiệp vụ (đã đổi, sai trường...) nằm trong HistoryUpdate.
    suspend fun update(entry: ManualEntry, expectedUpdatedAt: Long): AppResult<HistoryUpdate>

    /** Trả mã xoá để hoàn tác, hoặc `null` khi khoản không còn để xoá. */
    suspend fun delete(id: String): AppResult<Long?>
    /** `true` khi đã khôi phục; `false` khi khoản đã thay đổi sau lúc xoá (mã xoá không còn khớp). */
    suspend fun undoDelete(id: String, deletionToken: Long): AppResult<Boolean>
}

internal enum class HistoryUpdate { Saved, InvalidFields, InvalidCategory, Changed }
