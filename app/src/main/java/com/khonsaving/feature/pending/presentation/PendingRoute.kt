package com.khonsaving.feature.pending.presentation

import android.content.res.Resources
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
import com.khonsaving.domain.ledger.model.PendingProblem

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
                    is PendingEffect.Incomplete -> messages.show(
                        resources.getString(R.string.pending_toast_incomplete, problemLabels(resources, effect.problems)),
                        KhonToastTone.Warning,
                    )
                    PendingEffect.Updated ->
                        messages.show(resources.getString(R.string.pending_toast_updated), KhonToastTone.Success)
                    PendingEffect.Cancelled ->
                        messages.show(resources.getString(R.string.pending_toast_cancelled), KhonToastTone.Info)
                    is PendingEffect.Failed ->
                        messages.show(resources.getString(effect.error.messageRes()), KhonToastTone.Danger)
                }
            }
        }
    }
    PendingScreen(state, model::onIntent, close, openScan)
}

/** Tên các trường cần sửa, nối bằng dấu phẩy, theo thứ tự cố định để câu thông báo ổn định. */
internal fun problemLabels(resources: Resources, problems: Set<PendingProblem>): String =
    PendingProblem.entries.filter { it in problems }.joinToString(", ") { resources.getString(it.labelRes()) }

internal fun PendingProblem.labelRes(): Int = when (this) {
    PendingProblem.Kind -> R.string.pending_problem_kind
    PendingProblem.Amount -> R.string.pending_problem_amount
    PendingProblem.Time -> R.string.pending_problem_time
    PendingProblem.Category -> R.string.pending_problem_category
}
