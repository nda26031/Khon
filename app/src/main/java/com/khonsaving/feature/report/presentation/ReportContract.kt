package com.khonsaving.feature.report.presentation

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ReportPeriod
import com.khonsaving.domain.ledger.model.ReportSummary

internal data class ReportState(
    val period: ReportPeriod = ReportPeriod.Month,
    /** 0 là kỳ hiện tại; số âm là các kỳ trước. */
    val offset: Int = 0,
    val summary: ReportSummary? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

internal sealed interface ReportIntent {
    data class SelectPeriod(val period: ReportPeriod) : ReportIntent
    data object Previous : ReportIntent
    data object Next : ReportIntent
    data object OpenCalendar : ReportIntent
    data object AddEntry : ReportIntent
    data object Retry : ReportIntent
}

internal sealed interface ReportEffect {
    data object OpenCalendar : ReportEffect
    data class OpenEntry(val kind: EntryKind) : ReportEffect
}
