package com.khonsaving.feature.onboarding.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.res.stringResource
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonToastState
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.feature.bank.presentation.BankEffect
import com.khonsaving.feature.bank.presentation.BankViewModel
import kotlinx.coroutines.launch

private enum class OnboardingStep { Intro, Welcome, LocalOnly, Banks }

/** Thời gian trượt giữa các bước giới thiệu. */
private const val StepMillis = 320

/**
 * Lần mở đầu: ba màn giới thiệu (I01 đến I03), chào mừng (01), nhắc sổ chỉ nằm trên máy (A13), rồi chọn ngân hàng (02).
 * Bỏ qua ở bất kỳ bước nào đều dùng ngay được; chỉ khi rời luồng mới đánh dấu đã xem.
 */
@Composable
internal fun OnboardingRoute(
    finish: () -> Unit,
    messages: KhonToastState,
    model: OnboardingViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableStateOf(OnboardingStep.Intro) }
    val pager = rememberPagerState(pageCount = { introPages.size })
    val scope = rememberCoroutineScope()
    val currentFinish by rememberUpdatedState(finish)
    val complete = {
        model.complete()
        currentFinish()
    }

    val resources = LocalResources.current
    val accountsLaterMessage = stringResource(R.string.welcome_accounts_later)
    val restoreLaterMessage = stringResource(R.string.local_restore_later)
    // Đăng nhập, tạo tài khoản và khôi phục từ tệp thuộc Phase sau nên chỉ báo lại.
    val accountsLater = { scope.launch { messages.show(accountsLaterMessage, KhonToastTone.Info) }; Unit }
    val restoreLater = { scope.launch { messages.show(restoreLaterMessage, KhonToastTone.Info) }; Unit }
    // Nút lùi đi ngược từng bước; ở trang giới thiệu đầu tiên thì để hệ thống thoát app.
    BackHandler(enabled = step != OnboardingStep.Intro || pager.currentPage > 0) {
        when (step) {
            OnboardingStep.Banks -> step = OnboardingStep.LocalOnly
            OnboardingStep.LocalOnly -> step = OnboardingStep.Welcome
            OnboardingStep.Welcome -> step = OnboardingStep.Intro
            OnboardingStep.Intro -> scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
        }
    }

    // Các bước trượt ngang: tiến thì màn mới đẩy từ phải, lùi thì màn cũ trượt ra phải.
    AnimatedContent(
        targetState = step,
        transitionSpec = {
            val forward = targetState.ordinal > initialState.ordinal
            val slide = if (forward) {
                slideInHorizontally(tween(StepMillis, easing = FastOutSlowInEasing)) { it } togetherWith
                    slideOutHorizontally(tween(StepMillis, easing = FastOutSlowInEasing)) { -it / 4 }
            } else {
                slideInHorizontally(tween(StepMillis, easing = FastOutSlowInEasing)) { -it / 4 } togetherWith
                    slideOutHorizontally(tween(StepMillis, easing = FastOutSlowInEasing)) { it }
            }
            // Màn đang trượt vào (tiến) hoặc đang trượt ra (lùi) luôn nằm trên.
            slide.apply { targetContentZIndex = if (forward) 1f else -1f }
        },
        modifier = Modifier.fillMaxSize().background(LocalKhonColors.current.page),
        label = "onboardingStep",
    ) { current ->
        Box(Modifier.fillMaxSize().background(LocalKhonColors.current.page)) {
            when (current) {
                OnboardingStep.Intro -> IntroScreen(
                    pager = pager,
                    onNext = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    onSkip = { step = OnboardingStep.Welcome },
                    onFinish = { step = OnboardingStep.Welcome },
                )
                OnboardingStep.Welcome -> WelcomeScreen(
                    onLogin = accountsLater,
                    onRegister = accountsLater,
                    onStart = { step = OnboardingStep.LocalOnly },
                )
                OnboardingStep.LocalOnly -> LocalOnlyScreen(
                    onBack = { step = OnboardingStep.Welcome },
                    onContinue = { step = OnboardingStep.Banks },
                    onRegister = accountsLater,
                    onRestore = restoreLater,
                )
                OnboardingStep.Banks -> {
                    val bank: BankViewModel = hiltViewModel()
                    val state by bank.state.collectAsStateWithLifecycle()
                    val lifecycleOwner = LocalLifecycleOwner.current
                    // Đang lưu thì nuốt nút Back, không lùi về màn trước.
                    BackHandler(enabled = state.saving) {}
                    LaunchedEffect(bank, lifecycleOwner) {
                        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                            bank.effect.collect { effect ->
                                when (effect) {
                                    BankEffect.Saved -> complete()
                                    is BankEffect.Failed ->
                                        messages.show(resources.getString(effect.error.messageRes()), KhonToastTone.Danger)
                                }
                            }
                        }
                    }
                    BankSetupScreen(
                        state = state,
                        onIntent = bank::onIntent,
                        onBack = { step = OnboardingStep.LocalOnly },
                        onSkip = { complete() },
                    )
                }
            }
        }
    }
}
