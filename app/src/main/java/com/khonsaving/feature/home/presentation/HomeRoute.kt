package com.khonsaving.feature.home.presentation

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
import kotlinx.coroutines.launch

@Composable
internal fun HomeRoute(
    openEntry: (EntryKind) -> Unit,
    openHistory: () -> Unit,
    openRecord: (String) -> Unit,
    openMyQr: () -> Unit,
    openPending: () -> Unit,
    openCategories: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOpenEntry by rememberUpdatedState(openEntry)
    val currentOpenHistory by rememberUpdatedState(openHistory)
    val currentOpenRecord by rememberUpdatedState(openRecord)
    val currentOpenMyQr by rememberUpdatedState(openMyQr)
    val currentOpenPending by rememberUpdatedState(openPending)
    val currentOpenCategories by rememberUpdatedState(openCategories)

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch { viewModel.observeOverview() }
            viewModel.effect.collect { effect ->
                when (effect) {
                    is HomeEffect.OpenEntry -> currentOpenEntry(effect.kind)
                    HomeEffect.OpenHistory -> currentOpenHistory()
                    is HomeEffect.OpenRecord -> currentOpenRecord(effect.id)
                    HomeEffect.OpenMyQr -> currentOpenMyQr()
                    HomeEffect.OpenPending -> currentOpenPending()
                    HomeEffect.OpenCategories -> currentOpenCategories()
                }
            }
        }
    }
    HomeScreen(state, viewModel::onIntent)
}
