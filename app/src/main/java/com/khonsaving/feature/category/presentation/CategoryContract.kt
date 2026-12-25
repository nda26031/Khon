package com.khonsaving.feature.category.presentation

import com.khonsaving.core.result.AppError
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.repository.ManagedCategory

/** Hộp thoại nhập tên: `id == null` là thêm mới, ngược lại là đổi tên danh mục đó. */
/** Hai lý do khác nhau của tên danh mục bị từ chối, để báo đúng điều cần sửa. */
internal enum class CategoryNameError { Invalid, Duplicate }

internal data class CategoryEditor(
    val id: String?,
    val name: String,
    /** Tên sai hoặc đã trùng: lỗi nghiệp vụ, báo ngay ở ô nhập. */
    val nameError: CategoryNameError? = null,
    /** Lỗi hạ tầng khi lưu (Room, sau này là mạng); giữ hộp thoại để người dùng thử lại. */
    val failure: AppError? = null,
)

internal data class CategoryState(
    val kind: EntryKind = EntryKind.EXPENSE,
    val categories: List<ManagedCategory> = emptyList(),
    val loading: Boolean = true,
    /** Lỗi khi đọc danh sách; `null` nghĩa là đọc được. */
    val loadError: AppError? = null,
    val editor: CategoryEditor? = null,
    /** Danh mục đang mở bảng thao tác (đổi tên, ẩn/hiện, xoá). */
    val selectedId: String? = null,
    val confirmDeleteId: String? = null,
    val busy: Boolean = false,
    /** Danh mục vừa có giao dịch nên không xoá được nữa (lỗi nghiệp vụ). */
    val deleteBlocked: Boolean = false,
    val deleteFailure: AppError? = null,
) {
    val ofKind: List<ManagedCategory> get() = categories.filter { it.kind == kind }
    val visible: List<ManagedCategory> get() = ofKind.filterNot { it.hidden }
    val hidden: List<ManagedCategory> get() = ofKind.filter { it.hidden }
    fun category(id: String?): ManagedCategory? = categories.firstOrNull { it.id == id }
}

internal sealed interface CategoryIntent {
    data class SelectKind(val kind: EntryKind) : CategoryIntent
    data object OpenAdd : CategoryIntent
    data class OpenRename(val id: String) : CategoryIntent
    data class ChangeName(val name: String) : CategoryIntent
    data object ConfirmEditor : CategoryIntent
    data object DismissEditor : CategoryIntent
    data class OpenActions(val id: String) : CategoryIntent
    data object DismissActions : CategoryIntent
    data class SetHidden(val id: String, val hidden: Boolean) : CategoryIntent
    data class RequestDelete(val id: String) : CategoryIntent
    data object ConfirmDelete : CategoryIntent
    data object CancelDelete : CategoryIntent
    data object Retry : CategoryIntent
    data object Close : CategoryIntent
}

internal enum class CategoryNotice { Hidden, Shown, Deleted }

internal sealed interface CategoryEffect {
    data object Close : CategoryEffect
    /** Thao tác nền (ẩn hoặc hiện) thất bại vì lỗi hạ tầng; hiện qua toast. */
    data class Failed(val error: AppError) : CategoryEffect
    data class Notify(val notice: CategoryNotice, val name: String) : CategoryEffect
}
