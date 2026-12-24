package com.khonsaving.feature.history.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonSkeletonListRow
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonHeaderType
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.domain.ledger.model.HistoryFilter
import com.khonsaving.feature.history.presentation.component.HistoryDayCard
import com.khonsaving.feature.history.presentation.component.HistoryEmpty
import com.khonsaving.feature.history.presentation.component.HistoryFilterSheet
import com.khonsaving.feature.history.presentation.component.HistoryKinds
import com.khonsaving.feature.history.presentation.component.HistorySearchField

@Composable
internal fun HistoryScreen(state: HistoryState, onIntent: (HistoryIntent) -> Unit) {
    val filtered = state.selection.filter != HistoryFilter() || state.query.isNotBlank()
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        KhonHeader(
            label = stringResource(R.string.destination_history),
            type = KhonHeaderType.Large,
            rightIcon = KhonHeaderIconAction(KhonGlyph.Filter, stringResource(R.string.history_filter)) {
                onIntent(HistoryIntent.OpenFilters)
            },
        )
        HistorySearchField(state.query) { onIntent(HistoryIntent.Search(it)) }
        if (state.groups.isNotEmpty() || !filtered || state.loading) {
            HistoryKinds(state.selection.filter.kind) { onIntent(HistoryIntent.SelectKind(it)) }
        }
        when {
            state.failed -> HistoryEmpty(
                title = stringResource(R.string.entry_error_storage),
                action = stringResource(R.string.entry_retry),
                onAction = { onIntent(HistoryIntent.Retry) },
            )
            state.loading -> {
                val loadingLabel = stringResource(R.string.loading_content)
                Column(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(5) { KhonSkeletonListRow(loadingLabel) }
                }
            }
            state.groups.isEmpty() -> HistoryEmpty(
                title = stringResource(if (filtered) R.string.history_no_match else R.string.history_empty),
                description = stringResource(if (filtered) R.string.history_try_search else R.string.history_empty_hint),
                action = if (filtered) stringResource(R.string.history_clear_search) else null,
                onAction = { onIntent(HistoryIntent.ClearSearch) },
            )
            else -> LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (filtered) item {
                    KhonText(
                        stringResource(R.string.history_filtered_totals), Modifier.padding(horizontal = 4.dp),
                        style = KhonType.Caption, tone = KhonTextTone.Secondary,
                    )
                }
                items(state.groups, key = { it.date }) { group ->
                    HistoryDayCard(group) { onIntent(HistoryIntent.OpenRecord(it)) }
                }
            }
        }
    }
    if (state.draft != null) HistoryFilterSheet(state, state.draft, onIntent)
}
