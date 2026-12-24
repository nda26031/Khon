package com.khonsaving.feature.history.presentation

import android.app.DatePickerDialog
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
import com.khonsaving.domain.ledger.model.ledgerDate

@Composable
internal fun HistoryRoute(
    openRecord: (String) -> Unit,
    model: HistoryViewModel = hiltViewModel(),
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val currentOpenRecord by rememberUpdatedState(openRecord)
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(model, context, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effect.collect { effect ->
                when (effect) {
                    is HistoryEffect.OpenRecord -> currentOpenRecord(effect.id)
                    is HistoryEffect.PickDate -> {
                        val (year, month, day) = effect.date.split('-').map(String::toInt)
                        DatePickerDialog(context, { _, y, m, d ->
                            model.onIntent(HistoryIntent.ChooseDate(effect.field, ledgerDate(y, m + 1, d)))
                        }, year, month - 1, day).show()
                    }
                }
            }
        }
    }
    HistoryScreen(state, model::onIntent)
}
