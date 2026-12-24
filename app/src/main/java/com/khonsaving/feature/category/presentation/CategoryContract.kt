package com.khonsaving.feature.category.presentation

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.repository.ManagedCategory

/** Hộp thoại nhập tên: `id == null` là thêm mới, ngược lại là đổi tên danh mục đó. */
internal data class CategoryEditor(val id: String?, val name: String, val error: CategoryError? = null)

internal enum class CategoryError { Name, Storage }

internal data class CategoryState(
    val kind: EntryKind = EntryKind.EXPENSE,
    val categories: List<ManagedCategory> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
    val editor: CategoryEditor? = null,
    /** Danh mục đang mở bảng thao tác (đổi tên, ẩn/hiện, xoá). */
    val selectedId: String? = null,
    val confirmDeleteId: String? = null,
    val busy: Boolean = false,
    val deleteFailed: Boolean = false,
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
    data class Notify(val notice: CategoryNotice, val name: String) : CategoryEffect
}
