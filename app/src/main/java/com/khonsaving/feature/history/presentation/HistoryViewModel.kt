package com.khonsaving.feature.history.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.errorOrNull
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryDay
import com.khonsaving.domain.ledger.model.HistoryFilter
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.HistoryRepository
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.usecase.searchHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class HistoryViewModel @Inject constructor(
    private val repository: HistoryRepository,
    private val savedState: SavedStateHandle,
) : MviViewModel<HistoryState, HistoryIntent, HistoryEffect>(restoreHistory(savedState)) {
    private data class Criteria(val query: String, val filter: HistoryFilter, val preview: HistoryFilter?)
    private data class Result(
        val groups: List<HistoryDay>,
        val categories: List<EntryCategory>,
        val previewCount: Int,
    )

    // Lỗi hạ tầng của repository gộp thành một trạng thái để màn hiện "không đọc được" kèm nút thử lại.
    private sealed interface Outcome {
        data object Failed : Outcome
        data class Loaded(val result: Result) : Outcome
    }

    private val criteria = MutableStateFlow(Criteria(state.value.query, state.value.selection.filter, state.value.draft?.filter))
    private val reload = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            reload.flatMapLatest {
                combine(repository.records(), repository.categories(), criteria) { recordsResult, categoriesResult, current ->
                    val failure = recordsResult.errorOrNull() ?: categoriesResult.errorOrNull()
                    if (failure != null) return@combine Outcome.Failed
                    val records = (recordsResult as AppResult.Success).value
                    val categories = (categoriesResult as AppResult.Success).value
                    val groups = searchHistory(records, current.query, current.filter)
                    val previewCount = current.preview?.let { searchHistory(records, current.query, it) }
                        ?.sumOf { it.records.size } ?: 0
                    Outcome.Loaded(Result(groups, categories, previewCount))
                }.flowOn(Dispatchers.Default)
            }.collect { outcome ->
                setState {
                    when (outcome) {
                        Outcome.Failed -> copy(loading = false, failed = true)
                        is Outcome.Loaded -> copy(
                            groups = outcome.result.groups, categories = outcome.result.categories,
                            previewCount = outcome.result.previewCount, loading = false, failed = false,
                        )
                    }
                }
            }
        }
    }

    override fun onIntent(intent: HistoryIntent) {
        when (intent) {
            is HistoryIntent.Search -> change { copy(query = intent.query) }
            is HistoryIntent.SelectKind -> change {
                copy(selection = selection.copy(filter = selection.filter.copy(kind = intent.kind)))
            }
            HistoryIntent.OpenFilters -> change { copy(draft = selection, choosingCategories = false) }
            HistoryIntent.DismissFilters -> change { copy(draft = null, choosingCategories = false) }
            is HistoryIntent.DraftKind -> draft { copy(filter = filter.copy(kind = intent.kind)) }
            is HistoryIntent.ChoosePeriod -> draft { changePeriod(intent.period) }
            HistoryIntent.OpenCategories -> change { copy(choosingCategories = true) }
            HistoryIntent.CloseCategories -> change { copy(choosingCategories = false) }
            is HistoryIntent.SetCategories -> draft { copy(filter = filter.copy(categoryIds = intent.ids)) }
            is HistoryIntent.PickDate -> state.value.draft?.filter?.let { filter ->
                val date = if (intent.field == HistoryDateField.From) filter.fromDate else filter.throughDate
                emitEffect(HistoryEffect.PickDate(intent.field, date ?: ledgerCalendar().ledgerDate()))
            }
            is HistoryIntent.ChooseDate -> draft {
                copy(filter = if (intent.field == HistoryDateField.From) filter.copy(fromDate = intent.date)
                else filter.copy(throughDate = intent.date))
            }
            HistoryIntent.ApplyFilters -> change {
                val next = draft
                if (next == null || next.invalidRange) this else copy(selection = next, draft = null, choosingCategories = false)
            }
            HistoryIntent.ResetFilters -> change { copy(draft = HistorySelection(), choosingCategories = false) }
            HistoryIntent.ClearSearch -> change { copy(query = "", selection = HistorySelection()) }
            HistoryIntent.Retry -> {
                setState { copy(loading = true, failed = false) }
                reload.update { it + 1 }
            }
            is HistoryIntent.OpenRecord -> emitEffect(HistoryEffect.OpenRecord(intent.id))
        }
    }

    private fun draft(update: HistorySelection.() -> HistorySelection) =
        change { copy(draft = draft?.update()) }

    private fun change(update: HistoryState.() -> HistoryState) {
        setState(update)
        val current = state.value
        criteria.value = Criteria(current.query, current.selection.filter, current.draft?.filter)
        savedState["history.query"] = current.query
        savedState["history.period"] = current.selection.period.name
        savedState["history.kind"] = current.selection.filter.kind?.name
        savedState["history.from"] = current.selection.filter.fromDate
        savedState["history.through"] = current.selection.filter.throughDate
        savedState["history.categories"] = ArrayList(current.selection.filter.categoryIds)
    }

    private fun emitEffect(effect: HistoryEffect) = viewModelScope.launch { sendEffect(effect) }
}

private fun HistorySelection.changePeriod(period: HistoryPeriod): HistorySelection {
    val today = ledgerCalendar()
    val start = today.clone() as Calendar
    val end = today.clone() as Calendar
    when (period) {
        HistoryPeriod.All -> return copy(period = period, filter = filter.copy(fromDate = null, throughDate = null))
        HistoryPeriod.Custom -> return copy(period = period, filter = filter.copy(
            fromDate = filter.fromDate ?: today.ledgerDate(), throughDate = filter.throughDate ?: today.ledgerDate(),
        ))
        HistoryPeriod.Month -> {
            start.set(Calendar.DAY_OF_MONTH, 1)
            end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        HistoryPeriod.Week -> {
            val offset = (today.get(Calendar.DAY_OF_WEEK) + 5) % 7
            start.add(Calendar.DAY_OF_MONTH, -offset)
            end.add(Calendar.DAY_OF_MONTH, 6 - offset)
        }
    }
    return copy(period = period, filter = filter.copy(fromDate = start.ledgerDate(), throughDate = end.ledgerDate()))
}

private fun restoreHistory(saved: SavedStateHandle) = HistoryState(
    query = saved.get<String>("history.query").orEmpty(),
    selection = HistorySelection(
        filter = HistoryFilter(
            kind = saved.get<String>("history.kind")?.let(EntryKind::valueOf),
            fromDate = saved["history.from"],
            throughDate = saved["history.through"],
            categoryIds = saved.get<ArrayList<String>>("history.categories")?.toSet().orEmpty(),
        ),
        period = saved.get<String>("history.period")?.let(HistoryPeriod::valueOf) ?: HistoryPeriod.All,
    ),
)
