package com.khonsaving.feature.home.presentation

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.LedgerOverview
import com.khonsaving.domain.ledger.model.ledgerCalendar

internal data class HomeState(
    val dateMillis: Long = ledgerCalendar().timeInMillis,
    val overview: LedgerOverview = LedgerOverview(),
    val failed: Boolean = false,
)

internal sealed interface HomeIntent {
    data class OpenEntry(val kind: EntryKind) : HomeIntent
    data object OpenHistory : HomeIntent
    data object OpenShortcut : HomeIntent
    data object Retry : HomeIntent
}

internal sealed interface HomeEffect {
    data class OpenEntry(val kind: EntryKind) : HomeEffect
    data object OpenHistory : HomeEffect
    data object OpenShortcut : HomeEffect
}
