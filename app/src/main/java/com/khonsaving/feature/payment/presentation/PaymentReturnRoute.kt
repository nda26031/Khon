package com.khonsaving.feature.payment.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.feature.pending.presentation.problemLabels

/**
 * Nối màn "Bạn đã trả chưa?" với điều hướng.
 *
 * [finish] đóng cả luồng thanh toán về Trang chủ; [openPending] đi tới Khoản chờ khi chọn "Để sau";
 * [showMessage] chạy ở phạm vi của AppShell để thông báo còn hiện sau khi màn này đã đóng.
 */
@Composable
internal fun PaymentReturnContent(
    finish: () -> Unit,
    openPending: () -> Unit,
    showMessage: (String, KhonToastTone) -> Unit,
    model: PaymentReturnViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val finishNow by rememberUpdatedState(finish)
    val openPendingNow by rememberUpdatedState(openPending)
    val showNow by rememberUpdatedState(showMessage)
    LaunchedEffect(model) {
        model.effect.collect { effect ->
            when (effect) {
                is PaymentReturnEffect.Posted -> {
                    showNow(resources.getString(R.string.pending_toast_posted, formatVnd(effect.amountVnd)), KhonToastTone.Success)
                    finishNow()
                }
                PaymentReturnEffect.Later -> openPendingNow()
                PaymentReturnEffect.Cancelled -> {
                    showNow(resources.getString(R.string.pending_toast_cancelled), KhonToastTone.Info)
                    finishNow()
                }
                PaymentReturnEffect.AlreadyHandled -> {
                    showNow(resources.getString(R.string.pending_toast_already), KhonToastTone.Info)
                    finishNow()
                }
                PaymentReturnEffect.Gone -> finishNow()
                is PaymentReturnEffect.Incomplete -> showNow(
                    resources.getString(R.string.pending_toast_incomplete, problemLabels(resources, effect.problems)),
                    KhonToastTone.Warning,
                )
                is PaymentReturnEffect.Failed ->
                    showNow(resources.getString(effect.error.messageRes()), KhonToastTone.Danger)
            }
        }
    }
    PaymentReturnScreen(state, model::onIntent)
}
