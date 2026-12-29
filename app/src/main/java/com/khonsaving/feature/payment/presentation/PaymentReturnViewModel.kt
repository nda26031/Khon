package com.khonsaving.feature.payment.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.fold
import com.khonsaving.domain.bank.repository.PaymentHandoff
import com.khonsaving.domain.bank.repository.PaymentHandoffTracker
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.PendingCancelResult
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
internal class PaymentReturnViewModel @Inject constructor(
    private val pending: PendingRepository,
    private val tracker: PaymentHandoffTracker,
) : MviViewModel<PaymentReturnState, PaymentReturnIntent, PaymentReturnEffect>(PaymentReturnState()) {
    /** Bản chụp lúc mở màn: dù bộ theo dõi bị xoá sau đó, màn vẫn biết đang hỏi về khoản nào. */
    private val handoff: PaymentHandoff? = tracker.current.value

    /** Đã xử lý xong một lựa chọn của người dùng: sau đó khoản biến mất khỏi danh sách là điều đương nhiên, không phải "Gone". */
    private var finished = false

    init {
        val handoff = handoff
        if (handoff == null) {
            viewModelScope.launch { sendEffect(PaymentReturnEffect.Gone) }
        } else {
            setState { copy(appId = handoff.appId, via = handoff.via) }
            viewModelScope.launch {
                pending.pending.collect { result ->
                    val today = ledgerCalendar().ledgerDate()
                    result.fold(
                        onSuccess = { items ->
                            val item = items.firstOrNull { it.id == handoff.pendingId }
                            if (item == null) {
                                if (!finished) {
                                    finished = true
                                    tracker.clear(handoff.pendingId)
                                    sendEffect(PaymentReturnEffect.Gone)
                                }
                            } else {
                                setState { copy(loading = false, item = item, loadError = null, today = today) }
                            }
                        },
                        onFailure = { setState { copy(loading = false, loadError = it) } },
                    )
                }
            }
        }
    }

    override fun onIntent(intent: PaymentReturnIntent) {
        when (intent) {
            PaymentReturnIntent.Confirm -> confirm()
            PaymentReturnIntent.Later -> later()
            PaymentReturnIntent.AskCancel -> if (!state.value.busy && state.value.item != null) setState { copy(askCancel = true) }
            PaymentReturnIntent.ConfirmCancel -> cancel()
            PaymentReturnIntent.DismissCancel -> if (!state.value.busy) setState { copy(askCancel = false) }
        }
    }

    private fun later() {
        val handoff = handoff ?: return
        if (state.value.busy || finished) return
        finished = true
        tracker.clear(handoff.pendingId)
        viewModelScope.launch { sendEffect(PaymentReturnEffect.Later) }
    }

    private fun confirm() {
        val handoff = handoff ?: return
        val current = state.value
        val item = current.item ?: return
        // Lớp đầu chống ghi lặp: đang ghi hoặc đã chốt thì bỏ qua. Lớp thứ hai nằm trong giao dịch Room của repository.
        if (current.busy || finished || !current.ready) return
        setState { copy(busy = true) }
        viewModelScope.launch {
            val result = pending.confirm(handoff.pendingId)
            setState { copy(busy = false) }
            result.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is PendingConfirmResult.Posted -> {
                            finished = true
                            tracker.clear(handoff.pendingId)
                            sendEffect(PaymentReturnEffect.Posted(item.amountVnd ?: 0))
                        }
                        PendingConfirmResult.AlreadyHandled -> {
                            finished = true
                            tracker.clear(handoff.pendingId)
                            sendEffect(PaymentReturnEffect.AlreadyHandled)
                        }
                        // Còn thiếu hoặc sai: giữ màn mở, nút ghi đã khoá theo quy tắc chung.
                        is PendingConfirmResult.Incomplete -> sendEffect(PaymentReturnEffect.Incomplete(outcome.problems))
                    }
                },
                onFailure = { sendEffect(PaymentReturnEffect.Failed(it)) },
            )
        }
    }

    private fun cancel() {
        val handoff = handoff ?: return
        val current = state.value
        if (!current.askCancel || current.busy || finished) return
        setState { copy(busy = true) }
        viewModelScope.launch {
            val result = pending.cancel(handoff.pendingId)
            setState { copy(busy = false, askCancel = false) }
            result.fold(
                onSuccess = { outcome ->
                    finished = true
                    tracker.clear(handoff.pendingId)
                    sendEffect(if (outcome == PendingCancelResult.Cancelled) PaymentReturnEffect.Cancelled else PaymentReturnEffect.AlreadyHandled)
                },
                onFailure = { sendEffect(PaymentReturnEffect.Failed(it)) },
            )
        }
    }
}
