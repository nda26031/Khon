package com.khonsaving.feature.bankdebug.presentation

import android.net.Uri
import com.khonsaving.feature.bankdebug.Check
import com.khonsaving.feature.bankdebug.Probe
import com.khonsaving.feature.bankdebug.Verdict

internal data class BankDebugState(
    val rows: List<Probe> = emptyList(),
    val selectedId: String? = null,
    val query: String = "",
    val installedOnly: Boolean = false,
    val busy: Boolean = false,
    val confirmLink: Boolean = false,
    val message: Int? = null,
) {
    val selected get() = rows.find { it.app.id == selectedId }
}

internal sealed interface BankDebugIntent {
    data object Refresh : BankDebugIntent
    data class Select(val id: String?) : BankDebugIntent
    data class Search(val text: String) : BankDebugIntent
    data object ToggleInstalled : BankDebugIntent
    data object Open : BankDebugIntent
    data object Play : BankDebugIntent
    data class Confirm(val visible: Boolean) : BankDebugIntent
    data object Link : BankDebugIntent
    data class Copy(val field: Check) : BankDebugIntent
    data class Mark(val check: Check, val verdict: Verdict) : BankDebugIntent
    data object Export : BankDebugIntent
    data class Write(val uri: Uri) : BankDebugIntent
}

internal sealed interface BankDebugEffect {
    data class Store(val url: String) : BankDebugEffect
    data object PickFile : BankDebugEffect
    data class Notify(val message: Int) : BankDebugEffect
}
