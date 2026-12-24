package com.khonsaving.feature.report.presentation.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun ReportCalendarRoute(
    close: () -> Unit,
    openRecord: (String) -> Unit,
    model: ReportCalendarViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    ReportCalendarScreen(state, close, openRecord, model::onIntent)
}
