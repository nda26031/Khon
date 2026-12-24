package com.khonsaving.feature.report.presentation.calendar

import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.ReportCalendarDay

internal data class ReportCalendarState(
    /** 0 là tháng hiện tại; số âm là các tháng trước. */
    val offset: Int = 0,
    /** Ngày đầu của tháng đang xem, dạng `YYYY-MM-DD`. */
    val monthStart: String = "",
    val days: List<ReportCalendarDay> = emptyList(),
    val selectedDate: String? = null,
    /** Mọi khoản trong [selectedDate], mới nhất trước. */
    val selectedRecords: List<HistoryRecord> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false,
)

internal sealed interface ReportCalendarIntent {
    data object Previous : ReportCalendarIntent
    data object Next : ReportCalendarIntent
    data class SelectDay(val date: String) : ReportCalendarIntent
    data object Retry : ReportCalendarIntent
}
