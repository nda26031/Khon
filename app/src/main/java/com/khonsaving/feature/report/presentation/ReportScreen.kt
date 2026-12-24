package com.khonsaving.feature.report.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonHeaderType
import com.khonsaving.core.ui.component.KhonSkeleton
import com.khonsaving.core.ui.component.KhonSkeletonListRow
import com.khonsaving.feature.report.presentation.component.ReportCategories
import com.khonsaving.feature.report.presentation.component.ReportMessage
import com.khonsaving.feature.report.presentation.component.ReportPeriodSwitcher
import com.khonsaving.feature.report.presentation.component.ReportPeriodTabs
import com.khonsaving.feature.report.presentation.component.ReportSummaryCard

@Composable
internal fun ReportScreen(state: ReportState, onIntent: (ReportIntent) -> Unit) {
    val summary = state.summary?.takeIf { it.period == state.period }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        KhonHeader(
            label = stringResource(R.string.destination_report),
            type = KhonHeaderType.Large,
            rightIcon = KhonHeaderIconAction(KhonGlyph.Calendar, stringResource(R.string.report_open_calendar)) {
                onIntent(ReportIntent.OpenCalendar)
            },
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReportPeriodTabs(state.period) { onIntent(ReportIntent.SelectPeriod(it)) }
            ReportPeriodSwitcher(
                title = summary?.let { periodTitle(it) }.orEmpty(),
                onPrevious = { onIntent(ReportIntent.Previous) },
                onNext = { onIntent(ReportIntent.Next) },
            )
            when {
                state.failed -> ReportMessage(
                    title = stringResource(R.string.entry_error_storage),
                    description = null,
                    action = stringResource(R.string.entry_retry),
                    onAction = { onIntent(ReportIntent.Retry) },
                )
                summary == null -> ReportLoading()
                !summary.hasData -> ReportMessage(
                    title = stringResource(R.string.report_empty_title),
                    description = stringResource(R.string.report_empty_hint),
                    action = stringResource(R.string.report_empty_action),
                    onAction = { onIntent(ReportIntent.AddEntry) },
                )
                else -> {
                    ReportSummaryCard(summary)
                    ReportCategories(summary)
                }
            }
        }
    }
}

@Composable
private fun ReportLoading() {
    val label = stringResource(R.string.loading_content)
    KhonSkeleton(Modifier.fillMaxWidth(), height = 230.dp, cornerRadius = 20.dp)
    repeat(2) { KhonSkeletonListRow(label) }
}
