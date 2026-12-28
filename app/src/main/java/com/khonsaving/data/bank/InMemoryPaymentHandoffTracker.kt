package com.khonsaving.data.bank

import com.khonsaving.domain.bank.repository.PaymentHandoff
import com.khonsaving.domain.bank.repository.PaymentHandoffTracker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class InMemoryPaymentHandoffTracker : PaymentHandoffTracker {
    private val state = MutableStateFlow<PaymentHandoff?>(null)
    override val current: StateFlow<PaymentHandoff?> = state.asStateFlow()

    override fun begin(handoff: PaymentHandoff) {
        state.value = handoff
    }

    override fun clear(pendingId: String) {
        state.value = state.value?.takeUnless { it.pendingId == pendingId }
    }
}
