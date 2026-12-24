package com.khonsaving.feature.category.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.domain.ledger.repository.CategoryRepository
import com.khonsaving.domain.ledger.repository.CategoryResult
import com.khonsaving.domain.ledger.repository.ManagedCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class CategoryViewModel @Inject constructor(
    private val repository: CategoryRepository,
) : MviViewModel<CategoryState, CategoryIntent, CategoryEffect>(CategoryState()) {
    private val reload = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            reload.flatMapLatest {
                repository.categories.map<List<ManagedCategory>, List<ManagedCategory>?> { it }.catch { emit(null) }
            }.collect { list ->
                setState {
                    if (list == null) copy(loading = false, failed = true)
                    else copy(categories = list, loading = false, failed = false)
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
            is CategoryIntent.ChangeName -> setState { copy(editor = editor?.copy(name = intent.name, error = null)) }
            CategoryIntent.DismissEditor -> if (!state.value.busy) setState { copy(editor = null) }
            CategoryIntent.ConfirmEditor -> confirmEditor()
            is CategoryIntent.OpenActions -> setState { copy(selectedId = intent.id) }
            CategoryIntent.DismissActions -> setState { copy(selectedId = null) }
            is CategoryIntent.SetHidden -> setHidden(intent.id, intent.hidden)
            is CategoryIntent.RequestDelete -> setState { copy(confirmDeleteId = intent.id, selectedId = null, deleteFailed = false) }
            CategoryIntent.CancelDelete -> if (!state.value.busy) setState { copy(confirmDeleteId = null, deleteFailed = false) }
            CategoryIntent.ConfirmDelete -> confirmDelete()
            CategoryIntent.Retry -> {
                setState { copy(loading = true, failed = false) }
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
            val result = runCatching {
                if (editor.id == null) repository.add(current.kind, editor.name) else repository.rename(editor.id, editor.name)
            }
            setState {
                val outcome = result.getOrNull()
                when {
                    outcome == CategoryResult.Done -> copy(editor = null, busy = false)
                    outcome == null -> copy(editor = this.editor?.copy(error = CategoryError.Storage), busy = false)
                    // Trùng tên, tên sai hoặc danh mục đã biến mất đều báo chung ở ô nhập tên.
                    else -> copy(editor = this.editor?.copy(error = CategoryError.Name), busy = false)
                }
            }
        }
    }

    private fun setHidden(id: String, hidden: Boolean) {
        val current = state.value
        val category = current.category(id) ?: return
        if (current.busy) return
        viewModelScope.launch {
            setState { copy(busy = true) }
            val result = runCatching { repository.setHidden(id, hidden) }.getOrNull()
            setState { copy(busy = false, selectedId = null) }
            if (result == CategoryResult.Done) {
                sendEffect(CategoryEffect.Notify(if (hidden) CategoryNotice.Hidden else CategoryNotice.Shown, category.name))
            }
        }
    }

    private fun confirmDelete() {
        val current = state.value
        val id = current.confirmDeleteId ?: return
        val category = current.category(id)
        if (current.busy) return
        viewModelScope.launch {
            setState { copy(busy = true) }
            val result = runCatching { repository.delete(id) }.getOrNull()
            // Danh mục vừa có khoản mới (InUse) hoặc lỗi lưu trữ: giữ hộp xác nhận và báo lỗi.
            if (result == CategoryResult.Done || result == CategoryResult.NotFound) {
                setState { copy(busy = false, confirmDeleteId = null) }
                if (result == CategoryResult.Done && category != null) {
                    sendEffect(CategoryEffect.Notify(CategoryNotice.Deleted, category.name))
                }
            } else {
                setState { copy(busy = false, deleteFailed = true) }
            }
        }
    }
}
