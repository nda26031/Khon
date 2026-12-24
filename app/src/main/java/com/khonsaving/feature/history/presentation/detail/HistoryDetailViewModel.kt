package com.khonsaving.feature.history.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.domain.ledger.repository.HistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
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
            HistoryDetailIntent.RequestDelete -> if (!state.value.busy) setState { copy(confirmDelete = true) }
            HistoryDetailIntent.CancelDelete -> if (!state.value.busy) setState { copy(confirmDelete = false) }
            HistoryDetailIntent.Delete -> operation {
                val token = repository.delete(id)
                savedState["history.deletionToken"] = token
                setState { copy(confirmDelete = false, deletionToken = token) }
            }
            HistoryDetailIntent.Undo -> {
                val token = state.value.deletionToken ?: return
                operation {
                    repository.undoDelete(id, token)
                    savedState["history.deletionToken"] = null
                    setState { copy(deletionToken = null) }
                    sendEffect(HistoryDetailEffect.Close)
                }
            }
            HistoryDetailIntent.Retry -> observe()
        }
    }

    private fun observe() {
        observer?.cancel()
        setState { copy(loading = true, failed = false) }
        observer = viewModelScope.launch {
            repository.record(id)
                .catch { setState { copy(loading = false, failed = true) } }
                .collect { item -> setState { copy(record = item, loading = false) } }
        }
    }

    private fun close() {
        if (state.value.busy) return
        viewModelScope.launch { sendEffect(HistoryDetailEffect.Close) }
    }

    private fun operation(action: suspend () -> Unit) {
        if (state.value.busy) return
        setState { copy(busy = true, failed = false) }
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                setState { copy(failed = true) }
            } finally {
                setState { copy(busy = false) }
            }
        }
    }
}
