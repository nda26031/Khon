package com.khonsaving.feature.pending.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.fold
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class PendingViewModel @Inject constructor(
    private val repository: PendingRepository,
) : MviViewModel<PendingState, PendingIntent, PendingEffect>(PendingState()) {
    private val reload = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            reload.flatMapLatest { repository.pending }.collect { result ->
                setState {
                    result.fold(
                        onSuccess = { items ->
                            // Khoản đang mở biến mất (đã ghi hoặc không còn) thì đóng bảng.
                            copy(items = items, loading = false, loadError = null, selectedId = selectedId?.takeIf { id -> items.any { it.id == id } })
                        },
                        onFailure = { copy(loading = false, loadError = it) },
                    )
                }
            }
        }
    }

    override fun onIntent(intent: PendingIntent) {
        when (intent) {
            is PendingIntent.SelectFilter -> setState { copy(filter = intent.filter) }
            is PendingIntent.Open -> if (!state.value.busy) setState { copy(selectedId = intent.id) }
            PendingIntent.Dismiss -> if (!state.value.busy) setState { copy(selectedId = null) }
            PendingIntent.Confirm -> confirm()
            PendingIntent.Retry -> {
                setState { copy(loading = true, loadError = null) }
                reload.update { it + 1 }
            }
        }
    }

    private fun confirm() {
        val current = state.value
        val item = current.selected ?: return
        // Lớp đầu chống ghi lặp: đang ghi thì bỏ qua. Lớp thứ hai nằm trong giao dịch Room của repository.
        if (current.busy) return
        setState { copy(busy = true) }
        viewModelScope.launch {
            val result = repository.confirm(item.id)
            setState { copy(busy = false, selectedId = null) }
            result.fold(
                onSuccess = { outcome ->
                    sendEffect(
                        when (outcome) {
                            is PendingConfirmResult.Posted -> PendingEffect.Posted(item.amountVnd ?: 0)
                            PendingConfirmResult.AlreadyHandled -> PendingEffect.AlreadyHandled
                            PendingConfirmResult.Incomplete -> PendingEffect.Incomplete
                        },
                    )
                },
                onFailure = { sendEffect(PendingEffect.Failed(it)) },
            )
        }
    }
}
