package com.khonsaving.feature.history.presentation.detail

import androidx.activity.compose.BackHandler
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.R
import com.khonsaving.domain.ledger.model.EntryKind

@Composable
internal fun HistoryDetailRoute(
    close: () -> Unit,
    edit: (String, EntryKind) -> Unit,
    messages: SnackbarHostState,
    model: HistoryDetailViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    val currentClose by rememberUpdatedState(close)
    val currentEdit by rememberUpdatedState(edit)
    val lifecycleOwner = LocalLifecycleOwner.current
    val deleted = stringResource(R.string.history_deleted)
    val undo = stringResource(R.string.entry_undo)
    LaunchedEffect(model, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effect.collect { effect ->
                when (effect) {
                    HistoryDetailEffect.Close -> currentClose()
                    is HistoryDetailEffect.Edit -> currentEdit(effect.id, effect.kind)
                }
            }
        }
    }
    LaunchedEffect(state.deletionToken) {
        if (state.deletionToken != null) {
            val result = messages.showSnackbar(deleted, actionLabel = undo, withDismissAction = true)
            model.onIntent(if (result == SnackbarResult.ActionPerformed) HistoryDetailIntent.Undo else HistoryDetailIntent.FinishDelete)
        }
    }
    BackHandler { model.onIntent(HistoryDetailIntent.Close) }
    HistoryDetailScreen(state, model::onIntent)
}
