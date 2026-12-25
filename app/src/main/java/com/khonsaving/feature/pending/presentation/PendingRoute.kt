package com.khonsaving.feature.pending.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonToastState
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.format.messageRes

@Composable
internal fun PendingRoute(
    close: () -> Unit,
    openScan: () -> Unit,
    messages: KhonToastState,
    model: PendingViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current
    LaunchedEffect(model, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effect.collect { effect ->
                when (effect) {
                    is PendingEffect.Posted -> messages.show(
                        resources.getString(R.string.pending_toast_posted, formatVnd(effect.amountVnd)),
                        KhonToastTone.Success,
                    )
                    PendingEffect.AlreadyHandled ->
                        messages.show(resources.getString(R.string.pending_toast_already), KhonToastTone.Info)
                    PendingEffect.Incomplete ->
                        messages.show(resources.getString(R.string.pending_toast_incomplete), KhonToastTone.Warning)
                    is PendingEffect.Failed ->
                        messages.show(resources.getString(effect.error.messageRes()), KhonToastTone.Danger)
                }
            }
        }
    }
    PendingScreen(state, model::onIntent, close, openScan)
}
