package com.khonsaving.feature.onboarding.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.core.ui.component.KhonToastState
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.feature.bank.presentation.BankEffect
import com.khonsaving.feature.bank.presentation.BankViewModel
import kotlinx.coroutines.launch

private enum class OnboardingStep { Welcome, Intro, Banks }

/**
 * Lần mở đầu: chào mừng (01), ba màn giới thiệu (I01 đến I03), rồi chọn ngân hàng (02).
 * Bỏ qua ở bất kỳ bước nào đều dùng ngay được; chỉ khi rời luồng mới đánh dấu đã xem.
 */
@Composable
internal fun OnboardingRoute(
    finish: () -> Unit,
    messages: KhonToastState,
    model: OnboardingViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableStateOf(OnboardingStep.Welcome) }
    val pager = rememberPagerState(pageCount = { introPages.size })
    val scope = rememberCoroutineScope()
    val currentFinish by rememberUpdatedState(finish)
    val complete = {
        model.complete()
        currentFinish()
    }

    // Nút lùi đi ngược từng bước; ở màn chào mừng thì để hệ thống thoát app.
    BackHandler(enabled = step != OnboardingStep.Welcome) {
        when (step) {
            OnboardingStep.Banks -> step = OnboardingStep.Intro
            OnboardingStep.Intro ->
                if (pager.currentPage > 0) scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
                else step = OnboardingStep.Welcome
            OnboardingStep.Welcome -> Unit
        }
    }

    when (step) {
        OnboardingStep.Welcome -> WelcomeScreen(onStart = { step = OnboardingStep.Intro })
        OnboardingStep.Intro -> IntroScreen(
            pager = pager,
            onNext = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            onSkip = { step = OnboardingStep.Banks },
            onFinish = { step = OnboardingStep.Banks },
        )
        OnboardingStep.Banks -> {
            val bank: BankViewModel = hiltViewModel()
            val state by bank.state.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current
            val context = LocalContext.current
            LaunchedEffect(bank, lifecycleOwner) {
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    bank.effect.collect { effect ->
                        when (effect) {
                            BankEffect.Saved -> complete()
                            is BankEffect.Failed ->
                                messages.show(context.getString(effect.error.messageRes()), KhonToastTone.Danger)
                        }
                    }
                }
            }
            BankSetupScreen(
                state = state,
                onIntent = bank::onIntent,
                onBack = { step = OnboardingStep.Intro },
                onSkip = { complete() },
            )
        }
    }
}
