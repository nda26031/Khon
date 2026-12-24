package com.khonsaving.feature.home.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.usecase.ObserveLedgerOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class HomeViewModel @Inject constructor(
    private val observeLedgerOverview: ObserveLedgerOverviewUseCase,
) : MviViewModel<HomeState, HomeIntent, HomeEffect>(HomeState()) {
    private val refresh = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun observeOverview() {
        refresh.flatMapLatest {
            val today = ledgerCalendar()
            val dateMillis = today.timeInMillis
            observeLedgerOverview(today)
                .map { HomeState(dateMillis, it, loading = false) }
                .catch { emit(HomeState(dateMillis, failed = true, loading = false)) }
        }.collect { next -> setState { next } }
    }

    override fun onIntent(intent: HomeIntent) {
        val effect = when (intent) {
            is HomeIntent.OpenEntry -> HomeEffect.OpenEntry(intent.kind)
            HomeIntent.OpenHistory -> HomeEffect.OpenHistory
            HomeIntent.OpenShortcut -> HomeEffect.OpenShortcut
            HomeIntent.Retry -> {
                refresh.update { it + 1 }
                return
            }
        }
        viewModelScope.launch { sendEffect(effect) }
    }
}
