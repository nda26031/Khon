package com.khonsaving.feature.entry.presentation

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.core.ui.component.showKhonDatePicker
import com.khonsaving.core.ui.component.showKhonTimePicker
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate

@Composable
internal fun EntryRoute(
    close: (showUndoMessage: Boolean) -> Unit,
    viewModel: EntryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentClose by rememberUpdatedState(close)
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    LaunchedEffect(viewModel, lifecycleOwner, context) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collect { effect ->
                when (effect) {
                    EntryEffect.Close -> currentClose(false)
                    EntryEffect.Undone -> currentClose(true)
                    is EntryEffect.ShowDatePicker ->
                        showKhonDatePicker(context, effect.date) { viewModel.onIntent(EntryIntent.ChangeDate(it)) }
                    is EntryEffect.ShowTimePicker ->
                        showKhonTimePicker(context, effect.minuteOfDay) { viewModel.onIntent(EntryIntent.ChangeTime(it)) }
                }
            }
        }
    }

    BackHandler { viewModel.onIntent(EntryIntent.Close) }
    EntryScreen(state, viewModel::onIntent)
}
