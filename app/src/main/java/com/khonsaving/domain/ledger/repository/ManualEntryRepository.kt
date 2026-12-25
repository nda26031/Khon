package com.khonsaving.domain.ledger.repository

import com.khonsaving.core.result.AppResult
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

/** Kết quả thêm danh mục từ màn Ghi khoản; tách rõ để báo đúng điều người dùng cần sửa. */
internal sealed interface AddCategoryResult {
    data class Added(val category: EntryCategory) : AddCategoryResult
    data object InvalidName : AddCategoryResult
    data object Duplicate : AddCategoryResult
}

internal interface ManualEntryRepository {
    val categories: Flow<AppResult<List<EntryCategory>>>

    // AppResult.Failure là lỗi hạ tầng; kết quả nghiệp vụ (PostResult, KeepDraftResult, AddCategoryResult) nằm trong giá trị thành công.
    suspend fun seedCategories(): AppResult<Unit>
    suspend fun currentDraft(kind: EntryKind): AppResult<String?>
    suspend fun loadDraft(id: String): AppResult<ManualEntry?>
    suspend fun keepDraft(entry: ManualEntry, replace: Boolean): AppResult<KeepDraftResult>
    suspend fun discardDraft(id: String): AppResult<Unit>
    suspend fun addCategory(kind: EntryKind, input: String): AppResult<AddCategoryResult>
    suspend fun existingResult(id: String): AppResult<PostResult?>
    suspend fun post(entry: ManualEntry): AppResult<PostResult>
    suspend fun undo(id: String): AppResult<Unit>
}
