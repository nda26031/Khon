package com.khonsaving.feature.report.presentation.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.fold
import com.khonsaving.core.result.map
import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.ReportPeriod
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.ReportRepository
import com.khonsaving.domain.ledger.usecase.buildCalendar
import com.khonsaving.domain.ledger.usecase.reportAnchor
import com.khonsaving.domain.ledger.usecase.reportRange
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class ReportCalendarViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val savedState: SavedStateHandle,
) : MviViewModel<ReportCalendarState, ReportCalendarIntent, Nothing>(
    ReportCalendarState(offset = savedState[OFFSET_KEY] ?: 0, selectedDate = savedState[DATE_KEY]),
) {
    private val offset = MutableStateFlow(state.value.offset)
    private val reload = MutableStateFlow(0)
    private var records: List<HistoryRecord> = emptyList()

    init {
        viewModelScope.launch {
            reload.flatMapLatest {
                offset.flatMapLatest { shown ->
                    val range = reportRange(ReportPeriod.Month, reportAnchor(ReportPeriod.Month, ledgerCalendar(), shown))
                    repository.records(range.start, range.endExclusive)
                        .map { result -> result.map { range.start to it } }
                        .flowOn(Dispatchers.Default)
                }
            }.collect { result ->
                result.fold(
                    onSuccess = { loaded ->
                        records = loaded.second
                        show(loaded.first)
                    },
                    onFailure = { setState { copy(loading = false, failed = true) } },
                )
            }
        }
    }

    override fun onIntent(intent: ReportCalendarIntent) {
        when (intent) {
            ReportCalendarIntent.Previous -> move(state.value.offset - 1)
            ReportCalendarIntent.Next -> move(state.value.offset + 1)
            is ReportCalendarIntent.SelectDay -> {
                savedState[DATE_KEY] = intent.date
                setState { copy(selectedDate = intent.date, selectedRecords = on(intent.date)) }
            }
            ReportCalendarIntent.Retry -> {
                setState { copy(loading = true, failed = false) }
                reload.update { it + 1 }
            }
        }
    }

    private fun move(next: Int) {
        savedState[OFFSET_KEY] = next
        savedState[DATE_KEY] = null
        setState { copy(offset = next, selectedDate = null, selectedRecords = emptyList(), loading = true) }
        offset.value = next
    }

    private fun show(monthStart: String) {
        val days = buildCalendar(records)
        val month = monthStart.substring(0, 7)
        val today = ledgerCalendar().ledgerDate()
        val kept = state.value.selectedDate?.takeIf { it.startsWith(month) }
        // Mặc định chọn ngày chi gần nhất; nếu không có thì hôm nay; không nữa thì mùng 1.
        val selected = kept ?: days.lastOrNull()?.date ?: today.takeIf { it.startsWith(month) } ?: monthStart
        setState {
            copy(
                monthStart = monthStart, days = days, selectedDate = selected,
                selectedRecords = on(selected), loading = false, failed = false,
            )
        }
    }

    private fun on(date: String) = records.filter { it.transaction.transactionDate == date }

    private companion object {
        const val OFFSET_KEY = "report.calendar.offset"
        const val DATE_KEY = "report.calendar.date"
    }
}
