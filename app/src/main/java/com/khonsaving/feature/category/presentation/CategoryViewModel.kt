package com.khonsaving.feature.category.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.fold
import com.khonsaving.domain.ledger.repository.CategoryRepository
import com.khonsaving.domain.ledger.repository.CategoryResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class CategoryViewModel @Inject constructor(
    private val repository: CategoryRepository,
) : MviViewModel<CategoryState, CategoryIntent, CategoryEffect>(CategoryState()) {
    private val reload = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            reload.flatMapLatest { repository.categories }.collect { result ->
                setState {
                    result.fold(
                        onSuccess = { copy(categories = it, loading = false, loadError = null) },
                        onFailure = { copy(loading = false, loadError = it) },
                    )
                }
            }
        }
    }

    override fun onIntent(intent: CategoryIntent) {
        when (intent) {
            is CategoryIntent.SelectKind -> setState { copy(kind = intent.kind) }
            CategoryIntent.OpenAdd -> setState { copy(editor = CategoryEditor(null, "")) }
            is CategoryIntent.OpenRename -> setState {
                copy(editor = CategoryEditor(intent.id, category(intent.id)?.name.orEmpty()), selectedId = null)
            }
            is CategoryIntent.ChangeName -> setState {
                copy(editor = editor?.copy(name = intent.name, nameError = null, failure = null))
            }
            CategoryIntent.DismissEditor -> if (!state.value.busy) setState { copy(editor = null) }
            CategoryIntent.ConfirmEditor -> confirmEditor()
            is CategoryIntent.OpenActions -> setState { copy(selectedId = intent.id) }
            CategoryIntent.DismissActions -> setState { copy(selectedId = null) }
            is CategoryIntent.SetHidden -> setHidden(intent.id, intent.hidden)
            is CategoryIntent.RequestDelete -> setState {
                copy(confirmDeleteId = intent.id, selectedId = null, deleteBlocked = false, deleteFailure = null)
            }
            CategoryIntent.CancelDelete -> if (!state.value.busy) {
                setState { copy(confirmDeleteId = null, deleteBlocked = false, deleteFailure = null) }
            }
            CategoryIntent.ConfirmDelete -> confirmDelete()
            CategoryIntent.Retry -> {
                setState { copy(loading = true, loadError = null) }
                reload.value += 1
            }
            CategoryIntent.Close -> viewModelScope.launch { sendEffect(CategoryEffect.Close) }
        }
    }

    private fun confirmEditor() {
        val current = state.value
        val editor = current.editor ?: return
        if (current.busy) return
        viewModelScope.launch {
            setState { copy(busy = true) }
            val result = if (editor.id == null) repository.add(current.kind, editor.name) else repository.rename(editor.id, editor.name)
            setState {
                result.fold(
                    onSuccess = { outcome ->
                        if (outcome == CategoryResult.Done) copy(editor = null, busy = false)
                        else {
                            // Tên trùng báo riêng; tên sai hoặc danh mục đã biến mất dùng thông báo về độ dài tên.
                            val reason = if (outcome == CategoryResult.Duplicate) CategoryNameError.Duplicate else CategoryNameError.Invalid
                            copy(editor = this.editor?.copy(nameError = reason), busy = false)
                        }
                    },
                    onFailure = { copy(editor = this.editor?.copy(failure = it), busy = false) },
                )
            }
        }
    }

    private fun setHidden(id: String, hidden: Boolean) {
        val current = state.value
        val category = current.category(id) ?: return
        if (current.busy) return
        viewModelScope.launch {
            setState { copy(busy = true) }
            val result = repository.setHidden(id, hidden)
            setState { copy(busy = false, selectedId = null) }
            result.fold(
                onSuccess = { outcome ->
                    if (outcome == CategoryResult.Done) {
                        sendEffect(CategoryEffect.Notify(if (hidden) CategoryNotice.Hidden else CategoryNotice.Shown, category.name))
                    }
                },
                onFailure = { sendEffect(CategoryEffect.Failed(it)) },
            )
        }
    }

    private fun confirmDelete() {
        val current = state.value
        val id = current.confirmDeleteId ?: return
        val category = current.category(id)
        if (current.busy) return
        viewModelScope.launch {
            setState { copy(busy = true) }
            val result: AppResult<CategoryResult> = repository.delete(id)
            val outcome = result.fold({ it }, { null })
            when {
                outcome == CategoryResult.Done || outcome == CategoryResult.NotFound -> {
                    setState { copy(busy = false, confirmDeleteId = null) }
                    if (outcome == CategoryResult.Done && category != null) {
                        sendEffect(CategoryEffect.Notify(CategoryNotice.Deleted, category.name))
                    }
                }
                // Danh mục vừa có khoản mới (InUse) hoặc bị bảo vệ: giữ hộp xác nhận và báo lý do nghiệp vụ.
                outcome != null -> setState { copy(busy = false, deleteBlocked = true) }
                // Lỗi hạ tầng: cũng giữ hộp xác nhận, hiện câu báo lỗi theo loại lỗi.
                else -> setState { copy(busy = false, deleteFailure = (result as AppResult.Failure).error) }
            }
        }
    }
}
