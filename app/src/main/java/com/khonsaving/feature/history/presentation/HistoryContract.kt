package com.khonsaving.feature.history.presentation

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryDay
import com.khonsaving.domain.ledger.model.HistoryFilter
import com.khonsaving.domain.ledger.repository.EntryCategory

internal enum class HistoryPeriod { All, Month, Week, Custom }
internal enum class HistoryDateField { From, Through }

internal data class HistorySelection(
    val filter: HistoryFilter = HistoryFilter(),
    val period: HistoryPeriod = HistoryPeriod.All,
) {
    val invalidRange: Boolean
        get() = filter.fromDate != null && filter.throughDate != null && filter.fromDate > filter.throughDate
}

internal data class HistoryState(
    val query: String = "",
    val selection: HistorySelection = HistorySelection(),
    val draft: HistorySelection? = null,
    val choosingCategories: Boolean = false,
    val groups: List<HistoryDay> = emptyList(),
    val categories: List<EntryCategory> = emptyList(),
    val previewCount: Int = 0,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

internal sealed interface HistoryIntent {
    data class Search(val query: String) : HistoryIntent
    data class SelectKind(val kind: EntryKind?) : HistoryIntent
    data class DraftKind(val kind: EntryKind?) : HistoryIntent
    data class ChoosePeriod(val period: HistoryPeriod) : HistoryIntent
    data class ChooseDate(val field: HistoryDateField, val date: String) : HistoryIntent
    data class PickDate(val field: HistoryDateField) : HistoryIntent
    data class SetCategories(val ids: Set<String>) : HistoryIntent
    data class OpenRecord(val id: String) : HistoryIntent
    data object OpenFilters : HistoryIntent
    data object DismissFilters : HistoryIntent
    data object OpenCategories : HistoryIntent
    data object CloseCategories : HistoryIntent
    data object ApplyFilters : HistoryIntent
    data object ResetFilters : HistoryIntent
    data object ClearSearch : HistoryIntent
    data object Retry : HistoryIntent
}

internal sealed interface HistoryEffect {
    data class PickDate(val field: HistoryDateField, val date: String) : HistoryEffect
    data class OpenRecord(val id: String) : HistoryEffect
}
