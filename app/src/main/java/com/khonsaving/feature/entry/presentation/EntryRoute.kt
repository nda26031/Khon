package com.khonsaving.feature.entry.presentation

import android.app.DatePickerDialog
import android.app.TimePickerDialog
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
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import java.util.Calendar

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
                    is EntryEffect.ShowDatePicker -> showDatePicker(context, effect.date, viewModel::onIntent)
                    is EntryEffect.ShowTimePicker -> showTimePicker(context, effect.minuteOfDay, viewModel::onIntent)
                }
            }
        }
    }

    BackHandler { viewModel.onIntent(EntryIntent.Close) }
    EntryScreen(state, viewModel::onIntent)
}

private fun showDatePicker(context: Context, date: String, onIntent: (EntryIntent) -> Unit) {
    val (year, month, day) = date.split('-').map(String::toInt)
    val today = ledgerCalendar()
    val dialog = DatePickerDialog(
        context,
        { _, y, m, d -> onIntent(EntryIntent.ChangeDate(ledgerDate(y, m + 1, d))) },
        year, month - 1, day,
    )
    dialog.datePicker.maxDate = Calendar.getInstance().apply {
        clear()
        set(today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
    }.timeInMillis
    dialog.show()
}

private fun showTimePicker(context: Context, minute: Int, onIntent: (EntryIntent) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, minuteOfHour -> onIntent(EntryIntent.ChangeTime(hour * 60 + minuteOfHour)) },
        minute / 60, minute % 60, true,
    ).show()
}
