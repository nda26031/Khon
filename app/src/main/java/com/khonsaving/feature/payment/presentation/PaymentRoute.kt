package com.khonsaving.feature.payment.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.component.showKhonDatePicker
import com.khonsaving.core.ui.component.showKhonTimePicker

/**
 * Điểm nối màn Thanh toán QR với hệ thống. Sau khi lưu khoản chờ, bước mở app ngân hàng thuộc F09:
 * ở F08 màn chỉ đưa người dùng tới danh sách khoản chờ và nói rõ điều đó, không giả vờ đã mở app.
 */
@Composable
internal fun PaymentRoute(
    close: () -> Unit,
    openPending: () -> Unit,
    showMessage: (String, KhonToastTone) -> Unit,
    viewModel: PaymentViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentClose by rememberUpdatedState(close)
    val currentOpenPending by rememberUpdatedState(openPending)
    val currentShow by rememberUpdatedState(showMessage)
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val resources = LocalResources.current

    LaunchedEffect(viewModel, lifecycleOwner, context) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collect { effect ->
                when (effect) {
                    PaymentEffect.Close -> currentClose()
                    is PaymentEffect.ShowDatePicker ->
                        showKhonDatePicker(context, effect.date) { viewModel.onIntent(PaymentIntent.ChangeDate(it)) }
                    is PaymentEffect.ShowTimePicker ->
                        showKhonTimePicker(context, effect.minuteOfDay) { viewModel.onIntent(PaymentIntent.ChangeTime(it)) }
                    is PaymentEffect.Saved -> {
                        val message = when {
                            effect.next != PaymentNext.Later -> R.string.payment_toast_saved_handoff
                            effect.alreadyWaiting -> R.string.scan_toast_already_pending
                            else -> R.string.payment_toast_saved
                        }
                        currentShow(resources.getString(message), KhonToastTone.Info)
                        currentOpenPending()
                    }
                    PaymentEffect.AlreadyHandled -> {
                        currentShow(resources.getString(R.string.scan_toast_already_handled), KhonToastTone.Info)
                        currentClose()
                    }
                    PaymentEffect.SessionLost -> {
                        currentShow(resources.getString(R.string.payment_session_lost), KhonToastTone.Info)
                        currentClose()
                    }
                }
            }
        }
    }

    BackHandler { viewModel.onIntent(PaymentIntent.Close) }
    PaymentScreen(state, viewModel::onIntent)
}
