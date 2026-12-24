package com.khonsaving.domain.ledger.repository

import com.khonsaving.domain.ledger.model.EntryKind
import kotlinx.coroutines.flow.Flow

/**
 * Danh mục hiển thị trong màn quản lý, kể cả danh mục đang ẩn.
 * [transactionCount] chỉ đếm khoản chưa xoá; [used] là "đã từng được dùng" (kể cả khoản đã xoá
 * hay bản nháp đang giữ), nên chỉ danh mục `used == false` mới xoá được.
 */
internal data class ManagedCategory(
    val id: String,
    val kind: EntryKind,
    val name: String,
    val iconKey: String,
    val colorKey: String,
    val hidden: Boolean,
    val transactionCount: Int,
    val used: Boolean,
) {
    /** Danh mục mặc định "Chưa phân loại" làm nơi dự phòng nên không được ẩn hay xoá. */
    val protected: Boolean get() = id == kind.fallbackCategoryId()
}

internal fun EntryKind.fallbackCategoryId() = when (this) {
    EntryKind.EXPENSE -> "expense-other"
    EntryKind.INCOME -> "income-other"
}

internal enum class CategoryResult { Done, InvalidName, Duplicate, NotFound, InUse, Protected }

internal interface CategoryRepository {
    val categories: Flow<List<ManagedCategory>>

    suspend fun add(kind: EntryKind, name: String): CategoryResult
    suspend fun rename(id: String, name: String): CategoryResult
    suspend fun setHidden(id: String, hidden: Boolean): CategoryResult
    suspend fun delete(id: String): CategoryResult
}
