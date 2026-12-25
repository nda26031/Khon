package com.khonsaving.feature.history.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.fold
import com.khonsaving.core.result.map
import com.khonsaving.domain.ledger.repository.HistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@HiltViewModel
internal class HistoryDetailViewModel @Inject constructor(
    private val repository: HistoryRepository,
    private val savedState: SavedStateHandle,
) : MviViewModel<HistoryDetailState, HistoryDetailIntent, HistoryDetailEffect>(
    HistoryDetailState(deletionToken = savedState["history.deletionToken"]),
) {
    private val id = requireNotNull(savedState.get<String>("id"))
    private var observer: Job? = null

    init { observe() }

    override fun onIntent(intent: HistoryDetailIntent) {
        when (intent) {
            HistoryDetailIntent.Close, HistoryDetailIntent.FinishDelete -> close()
            HistoryDetailIntent.Edit -> {
                if (state.value.busy || state.value.deletionToken != null) return
                state.value.record?.let { record ->
                    viewModelScope.launch { sendEffect(HistoryDetailEffect.Edit(id, record.transaction.kind)) }
                }
            }
            HistoryDetailIntent.RequestDelete -> if (!state.value.busy) setState { copy(confirmDelete = true, undoRejected = false) }
            HistoryDetailIntent.CancelDelete -> if (!state.value.busy) setState { copy(confirmDelete = false) }
            HistoryDetailIntent.Delete -> operation {
                repository.delete(id).map { token ->
                    savedState["history.deletionToken"] = token
                    setState { copy(confirmDelete = false, deletionToken = token) }
                }
            }
            HistoryDetailIntent.Undo -> {
                val token = state.value.deletionToken ?: return
                operation {
                    repository.undoDelete(id, token).map { restored ->
                        savedState["history.deletionToken"] = null
                        if (restored) {
                            setState { copy(deletionToken = null) }
                            sendEffect(HistoryDetailEffect.Close)
                        } else {
                            // Không còn khôi phục được: bỏ mã cũ và để luồng quan sát hiện đúng trạng thái thật.
                            setState { copy(deletionToken = null, undoRejected = true) }
                        }
                    }
                }
            }
            HistoryDetailIntent.Retry -> observe()
        }
    }

    private fun observe() {
        observer?.cancel()
        setState { copy(loading = true, failed = false) }
        observer = viewModelScope.launch {
            repository.record(id).collect { result ->
                result.fold(
                    onSuccess = { item -> setState { copy(record = item, loading = false) } },
                    onFailure = { setState { copy(loading = false, failed = true) } },
                )
            }
        }
    }

    private fun close() {
        if (state.value.busy) return
        viewModelScope.launch { sendEffect(HistoryDetailEffect.Close) }
    }

    private fun operation(action: suspend () -> AppResult<*>) {
        if (state.value.busy) return
        setState { copy(busy = true, failed = false) }
        viewModelScope.launch {
            if (action() is AppResult.Failure) setState { copy(failed = true) }
            setState { copy(busy = false) }
        }
    }
}
