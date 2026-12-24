package com.khonsaving.feature.report.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.domain.ledger.model.EntryKind

@Composable
internal fun ReportRoute(
    openCalendar: () -> Unit,
    openEntry: (EntryKind) -> Unit,
    model: ReportViewModel = hiltViewModel(),
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOpenCalendar by rememberUpdatedState(openCalendar)
    val currentOpenEntry by rememberUpdatedState(openEntry)
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(model, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effect.collect { effect ->
                when (effect) {
                    ReportEffect.OpenCalendar -> currentOpenCalendar()
                    is ReportEffect.OpenEntry -> currentOpenEntry(effect.kind)
                }
            }
        }
    }
    ReportScreen(state, model::onIntent)
}
