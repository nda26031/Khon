package com.khonsaving.feature.report.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.fold
import com.khonsaving.core.result.map
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ReportPeriod
import com.khonsaving.domain.ledger.model.ReportSummary
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.repository.ReportRepository
import com.khonsaving.domain.ledger.usecase.buildReport
import com.khonsaving.domain.ledger.usecase.reportAnchor
import com.khonsaving.domain.ledger.usecase.reportWindow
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
internal class ReportViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val savedState: SavedStateHandle,
) : MviViewModel<ReportState, ReportIntent, ReportEffect>(
    ReportState(
        period = savedState.get<String>(PERIOD_KEY)?.let(ReportPeriod::valueOf) ?: ReportPeriod.Month,
        offset = savedState[OFFSET_KEY] ?: 0,
    ),
) {
    private data class Selection(val period: ReportPeriod, val offset: Int)

    private val selection = MutableStateFlow(Selection(state.value.period, state.value.offset))
    private val reload = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            reload.flatMapLatest {
                selection.flatMapLatest { chosen ->
                    val window = reportWindow(chosen.period, reportAnchor(chosen.period, ledgerCalendar(), chosen.offset))
                    repository.records(window.start, window.endExclusive)
                        .map { result ->
                            result.map { records -> buildReport(chosen.period, chosen.offset, ledgerCalendar(), records) }
                        }
                        .flowOn(Dispatchers.Default)
                }
            }.collect { result ->
                setState {
                    result.fold(
                        onSuccess = { copy(summary = it, loading = false, failed = false) },
                        onFailure = { copy(loading = false, failed = true) },
                    )
                }
            }
        }
    }

    override fun onIntent(intent: ReportIntent) {
        when (intent) {
            is ReportIntent.SelectPeriod -> choose(intent.period, 0)
            ReportIntent.Previous -> choose(state.value.period, state.value.offset - 1)
            ReportIntent.Next -> choose(state.value.period, state.value.offset + 1)
            ReportIntent.OpenCalendar -> viewModelScope.launch { sendEffect(ReportEffect.OpenCalendar) }
            ReportIntent.AddEntry -> viewModelScope.launch { sendEffect(ReportEffect.OpenEntry(EntryKind.EXPENSE)) }
            ReportIntent.Retry -> {
                setState { copy(loading = true, failed = false) }
                reload.update { it + 1 }
            }
        }
    }

    private fun choose(period: ReportPeriod, offset: Int) {
        if (period == state.value.period && offset == state.value.offset) return
        setState { copy(period = period, offset = offset, failed = false) }
        selection.value = Selection(period, offset)
        savedState[PERIOD_KEY] = period.name
        savedState[OFFSET_KEY] = offset
    }

    private companion object {
        const val PERIOD_KEY = "report.period"
        const val OFFSET_KEY = "report.offset"
    }
}
