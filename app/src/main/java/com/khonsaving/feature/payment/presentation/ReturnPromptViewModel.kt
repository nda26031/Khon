package com.khonsaving.feature.payment.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.domain.bank.repository.PaymentHandoffTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

internal sealed interface ReturnPromptIntent {
    /** Khôn không còn ở phía trước (sang app khác, khoá màn hình...). */
    data object Stopped : ReturnPromptIntent

    /** Khôn hiện lại ở phía trước. */
    data object Started : ReturnPromptIntent
}

internal sealed interface ReturnPromptEffect {
    /** Người dùng vừa quay lại từ app ngân hàng: mở màn "Bạn đã trả chưa?". */
    data object ShowReturn : ReturnPromptEffect
}

/** Gắn với Activity (không với từng màn) để nhận ra việc quay lại dù đang ở màn nào. */
@HiltViewModel
internal class ReturnPromptViewModel @Inject constructor(
    tracker: PaymentHandoffTracker,
) : MviViewModel<Unit, ReturnPromptIntent, ReturnPromptEffect>(Unit) {
    private val watcher = ReturnWatcher(tracker)

    override fun onIntent(intent: ReturnPromptIntent) {
        when (intent) {
            ReturnPromptIntent.Stopped -> watcher.onStopped()
            ReturnPromptIntent.Started -> if (watcher.onStarted()) viewModelScope.launch { sendEffect(ReturnPromptEffect.ShowReturn) }
        }
    }
}

/**
 * Theo dõi vòng đời của Activity: khi Khôn dừng rồi chạy lại trong lúc có khoản đang bàn giao thì gọi [onShowReturn].
 * Tách khỏi AppShell để kiểm thử được bằng cách đẩy Activity qua các trạng thái vòng đời.
 */
@Composable
internal fun ReturnPromptEffect(
    onShowReturn: () -> Unit,
    model: ReturnPromptViewModel = hiltViewModel(),
) {
    val show by rememberUpdatedState(onShowReturn)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { model.onIntent(ReturnPromptIntent.Stopped) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { model.onIntent(ReturnPromptIntent.Started) }
    LaunchedEffect(model) { model.effect.collect { show() } }
}
