package com.khonsaving.feature.bankdebug.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.khonsaving.R
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.getOrNull
import com.khonsaving.core.result.safeCall
import com.khonsaving.domain.bank.repository.LaunchResult
import com.khonsaving.domain.bank.repository.PaymentAppLauncher
import com.khonsaving.domain.bank.repository.PaymentClipboard
import com.khonsaving.feature.bankdebug.Check
import com.khonsaving.feature.bankdebug.Sample
import com.khonsaving.feature.bankdebug.data.BankProbeStore
import com.khonsaving.feature.bankdebug.presentation.BankDebugIntent as Action
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
internal class BankDebugViewModel @Inject constructor(
    private val saved: SavedStateHandle,
    private val store: BankProbeStore,
    private val launcher: PaymentAppLauncher,
    private val clipboard: PaymentClipboard,
) : MviViewModel<BankDebugState, Action, BankDebugEffect>(
    BankDebugState(selectedId = saved["app"]),
) {
    override fun onIntent(intent: Action) {
        val current = state.value
        val row = current.selected
        when (intent) {
            Action.Refresh -> work {
                val rows = store.scan()
                setState { copy(rows = rows, confirmLink = confirmLink && rows.any { it.app.id == selectedId && it.installed }) }
            }
            is Action.Select -> {
                saved["app"] = intent.id
                setState { copy(selectedId = intent.id, confirmLink = false, message = null) }
            }
            is Action.Search -> setState { copy(query = intent.text) }
            Action.ToggleInstalled -> setState { copy(installedOnly = !installedOnly) }
            is Action.Confirm -> setState { copy(confirmLink = intent.visible) }
            Action.Open, Action.Link -> {
                if (row == null || !row.installed || current.busy) return
                if (intent == Action.Link && !current.confirmLink) return
                setState { copy(confirmLink = false) }
                work {
                    val result = if (intent == Action.Open) {
                        launcher.open(row.app)
                    } else {
                        val url = Sample.link(row.app) ?: return@work
                        if (row.app.id in launcher.installedAppIds(listOf(row.app)).getOrNull().orEmpty()) {
                            launcher.openLink(url)
                        } else AppResult.Success(LaunchResult.NotInstalled)
                    }
                    val status = when (result.getOrNull()) {
                        is LaunchResult.Opened -> R.string.lab_sent
                        LaunchResult.LinkDispatched -> R.string.lab_dispatched
                        LaunchResult.NotInstalled -> R.string.lab_unavailable
                        else -> R.string.lab_error
                    }
                    setState { if (selectedId == row.app.id) copy(message = status) else this }
                }
            }
            Action.Play -> if (row != null) {
                val pkg = row.app.candidatePackages.firstOrNull()
                val url = if (pkg != null) "https://play.google.com/store/apps/details?id=$pkg"
                    else "https://play.google.com/store/search?c=apps&q=" + android.net.Uri.encode(row.app.label)
                viewModelScope.launch { sendEffect(BankDebugEffect.Store(url)) }
            }
            is Action.Copy -> work {
                val text = when (intent.field) {
                    Check.Bank -> Sample.bank
                    Check.Account -> Sample.account
                    Check.Amount -> Sample.amount.toString()
                    Check.Memo -> Sample.memo
                    else -> return@work
                }
                val ok = clipboard.copy("Khôn Debug", text) is AppResult.Success
                sendEffect(BankDebugEffect.Notify(if (ok) R.string.lab_copied else R.string.lab_error))
            }
            is Action.Mark -> if (row != null) work {
                val updated = row.mark(intent.check, intent.verdict, System.currentTimeMillis())
                if (updated == row) return@work
                check(store.save(updated))
                setState { copy(rows = rows.map { if (it.key == updated.key) updated else it }) }
            }
            Action.Export -> if (current.rows.isNotEmpty()) viewModelScope.launch { sendEffect(BankDebugEffect.PickFile) }
            is Action.Write -> viewModelScope.launch {
                val result = safeCall {
                    store.export(intent.uri, current.rows.ifEmpty { store.scan() })
                }
                sendEffect(BankDebugEffect.Notify(if (result is AppResult.Success) R.string.lab_exported else R.string.lab_error))
            }
        }
    }

    private fun work(block: suspend () -> Unit) {
        if (state.value.busy) return
        setState { copy(busy = true) }
        viewModelScope.launch {
            try {
                if (safeCall { block() } is AppResult.Failure) sendEffect(BankDebugEffect.Notify(R.string.lab_error))
            } finally {
                setState { copy(busy = false) }
            }
        }
    }
}
