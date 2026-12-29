package com.khonsaving.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonToastHost
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.component.rememberKhonToastState
import com.khonsaving.feature.bank.presentation.BankSettingsRoute as BankSettingsContent
import com.khonsaving.feature.category.presentation.CategoryRoute as CategoryContent
import com.khonsaving.feature.home.presentation.HomeRoute as HomeContent
import com.khonsaving.feature.entry.presentation.EntryRoute as EntryContent
import com.khonsaving.feature.history.presentation.HistoryRoute as HistoryContent
import com.khonsaving.feature.history.presentation.detail.HistoryDetailRoute as HistoryDetailContent
import com.khonsaving.feature.onboarding.presentation.OnboardingRoute as OnboardingContent
import com.khonsaving.feature.onboarding.presentation.OnboardingViewModel
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.feature.pending.presentation.PendingRoute as PendingContent
import com.khonsaving.feature.scan.presentation.ScanBackdrop
import com.khonsaving.feature.payment.presentation.PaymentReturnContent
import com.khonsaving.feature.payment.presentation.PaymentRoute as PaymentContent
import com.khonsaving.feature.payment.presentation.ReturnPromptEffect
import com.khonsaving.feature.scan.presentation.ScanRoute as ScanContent
import com.khonsaving.feature.report.presentation.ReportRoute as ReportContent
import com.khonsaving.feature.report.presentation.calendar.ReportCalendarRoute as ReportCalendarContent
import com.khonsaving.feature.settings.presentation.SettingsScreen
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.LocalKhonColors
import kotlinx.serialization.Serializable
import kotlinx.coroutines.launch

@Serializable private data object HomeRoute
@Serializable private data object ReportRoute
@Serializable private data object ReportCalendarDestination
@Serializable private data object CategoriesDestination
@Serializable private data object PendingDestination
@Serializable private data class PaymentDestination(val id: String)
@Serializable private data object PaymentReturnDestination
@Serializable private data object BankSettingsDestination
@Serializable private data object OnboardingDestination
@Serializable private data object HistoryRoute
@Serializable private data object SettingsRoute
@Serializable private data object ScanRoute
@Serializable private data class EntryRoute(val kind: String)
@Serializable private data class HistoryDetailDestination(val id: String)
@Serializable private data class EditEntryDestination(val editId: String, val kind: String)

internal enum class MainTab(
    val route: Any,
    @get:StringRes val label: Int,
    @get:DrawableRes val icon: Int,
) {
    Home(HomeRoute, R.string.destination_home, R.drawable.ic_nav_home),
    Report(ReportRoute, R.string.destination_report, R.drawable.ic_nav_report),
    History(HistoryRoute, R.string.destination_history, R.drawable.ic_nav_history),
    Settings(SettingsRoute, R.string.destination_settings, R.drawable.ic_nav_settings),
}

@Composable
internal fun AppShell() {
    val controller = rememberNavController()
    val onboarding: OnboardingViewModel = hiltViewModel()
    // Chỉ chọn màn khởi động một lần; sau khi xong luồng giới thiệu, ta điều hướng thẳng về Trang chủ.
    val startDestination: Any = remember { if (onboarding.completed) HomeRoute else OnboardingDestination }
    val messages = rememberKhonToastState()
    // Nền Scaffold tối khi màn quét đang hiện khung ngắm để vùng thanh hệ thống liền với nền camera.
    var scanDark by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val undoneMessage = stringResource(R.string.entry_undone)
    val myQrMessage = stringResource(R.string.home_my_qr_soon)
    val entry by controller.currentBackStackEntryAsState()
    val currentDestination = entry?.destination
    val selectedTab = MainTab.entries.firstOrNull {
        currentDestination?.hasRoute(it.route::class) == true
    } ?: MainTab.Report.takeIf { currentDestination?.hasRoute(ReportCalendarDestination::class) == true }

    // Quay lại Khôn sau khi rời sang app ngân hàng: hỏi "Bạn đã trả chưa?" ở bất kỳ màn nào đang mở.
    ReturnPromptEffect(onShowReturn = {
        if (controller.currentDestination?.hasRoute(PaymentReturnDestination::class) != true) {
            controller.navigate(PaymentReturnDestination) { launchSingleTop = true }
        }
    })

    val scanning = currentDestination?.hasRoute(ScanRoute::class) == true
    Scaffold(
        containerColor = if (scanning && scanDark) ScanBackdrop else LocalKhonColors.current.page,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { KhonToastHost(messages) },
        bottomBar = {
            if (selectedTab != null) {
                KhonBottomBar(
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        if (tab != selectedTab || currentDestination?.hasRoute(ReportCalendarDestination::class) == true) {
                            controller.navigate(tab.route) {
                                popUpTo(HomeRoute) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onScan = { controller.navigate(ScanRoute) { launchSingleTop = true } },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = controller,
            startDestination = startDestination,
            modifier = Modifier
                .padding(padding)
                .consumeWindowInsets(padding),
            enterTransition = { enterFor() },
            exitTransition = { exitFor() },
            popEnterTransition = { popEnterFor() },
            popExitTransition = { popExitFor() },
        ) {
            // Giới thiệu dùng toàn bộ chiều ngang theo Figma, nên không áp lề chung của các màn khác.
            composable<OnboardingDestination> {
                Box(Modifier.fillMaxSize().background(LocalKhonColors.current.page)) {
                    OnboardingContent(
                        finish = {
                            controller.navigate(HomeRoute) {
                                popUpTo(OnboardingDestination) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        messages = messages,
                    )
                }
            }
            padded<BankSettingsDestination> {
                BankSettingsContent(close = { controller.popBackStack() }, messages = messages)
            }
            padded<HomeRoute> {
                HomeContent(
                    openEntry = { kind -> controller.navigate(EntryRoute(kind.name)) { launchSingleTop = true } },
                    openHistory = {
                        controller.navigate(HistoryRoute) {
                            popUpTo(HomeRoute) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    openRecord = { id -> controller.navigate(HistoryDetailDestination(id)) { launchSingleTop = true } },
                    // QR của tôi chưa có màn đích (F16) nên báo riêng.
                    openMyQr = { scope.launch { messages.show(myQrMessage, KhonToastTone.Info) } },
                    openPending = { controller.navigate(PendingDestination) { launchSingleTop = true } },
                    openCategories = { controller.navigate(CategoriesDestination) { launchSingleTop = true } },
                )
            }
            padded<PendingDestination> {
                PendingContent(
                    close = { controller.popBackStack() },
                    openScan = { controller.navigate(ScanRoute) { launchSingleTop = true } },
                    messages = messages,
                )
            }
            padded<CategoriesDestination> {
                CategoryContent(close = { controller.popBackStack() }, messages = messages)
            }
            padded<EntryRoute> {
                EntryContent(close = { undone ->
                    controller.popBackStack()
                    if (undone) scope.launch { messages.show(undoneMessage, KhonToastTone.Success) }
                })
            }
            padded<ReportRoute> {
                ReportContent(
                    openCalendar = { controller.navigate(ReportCalendarDestination) { launchSingleTop = true } },
                    openEntry = { kind -> controller.navigate(EntryRoute(kind.name)) { launchSingleTop = true } },
                )
            }
            padded<ReportCalendarDestination> {
                ReportCalendarContent(
                    close = { controller.popBackStack() },
                    openRecord = { id -> controller.navigate(HistoryDetailDestination(id)) { launchSingleTop = true } },
                )
            }
            padded<HistoryRoute> {
                HistoryContent(openRecord = { id ->
                    controller.navigate(HistoryDetailDestination(id)) { launchSingleTop = true }
                })
            }
            padded<HistoryDetailDestination> {
                HistoryDetailContent(
                    close = { controller.popBackStack() },
                    edit = { id, kind -> controller.navigate(EditEntryDestination(id, kind.name)) { launchSingleTop = true } },
                    messages = messages,
                )
            }
            padded<EditEntryDestination> {
                EntryContent(close = { controller.popBackStack() })
            }
            padded<SettingsRoute> {
                SettingsScreen(openBanks = { controller.navigate(BankSettingsDestination) { launchSingleTop = true } })
            }
            // Màn quét tự áp nền và lề của nó (nền camera tối tràn viền), nên không dùng `padded`.
            composable<ScanRoute> {
                ScanContent(
                    close = { controller.popBackStack() },
                    openManualEntry = {
                        controller.navigate(EntryRoute(EntryKind.EXPENSE.name)) {
                            popUpTo<ScanRoute> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    // Đẩy màn Thanh toán lên trên màn quét: thoát ra thì quay lại khung ngắm để quét mã khác.
                    openPayment = { id -> controller.navigate(PaymentDestination(id)) { launchSingleTop = true } },
                    onDarkChange = { scanDark = it },
                )
            }
            padded<PaymentReturnDestination> {
                PaymentReturnContent(
                    // Xong (đã ghi, đã huỷ, không còn khoản): đóng cả luồng quét và thanh toán, về Trang chủ.
                    finish = {
                        if (!controller.popBackStack(HomeRoute, inclusive = false)) {
                            controller.navigate(HomeRoute) { launchSingleTop = true }
                        }
                    },
                    // Để sau: giữ khoản ở Khoản chờ; Back từ đó về Trang chủ.
                    openPending = {
                        controller.navigate(PendingDestination) {
                            popUpTo(HomeRoute)
                            launchSingleTop = true
                        }
                    },
                    showMessage = { text, tone -> scope.launch { messages.show(text, tone) } },
                )
            }
            padded<PaymentDestination> {
                PaymentContent(
                    close = { controller.popBackStack() },
                    // Khoản chờ đã lưu: bỏ cả màn Thanh toán lẫn màn quét, tới thẳng danh sách khoản chờ.
                    openPending = {
                        controller.navigate(PendingDestination) {
                            popUpTo<ScanRoute> { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    // Chạy trong phạm vi của AppShell để thông báo vẫn hiện khi màn Thanh toán đã đóng.
                    showMessage = { text, tone -> scope.launch { messages.show(text, tone) } },
                )
            }
        }
    }
}

/** Thời gian trượt giữa hai màn. */
private const val SlideMillis = 320

private fun <T> slideSpec() = tween<T>(durationMillis = SlideMillis, easing = FastOutSlowInEasing)

/** Mỗi màn tự áp lề chung và nền trang, để lề trượt cùng nội dung và màn trên che kín màn dưới. */
private inline fun <reified T : Any> NavGraphBuilder.padded(
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) = composable<T> { entry ->
    Box(
        Modifier
            .fillMaxSize()
            .background(LocalKhonColors.current.page)
            .padding(start = KhonSpacing.Large, top = KhonSpacing.Medium, end = KhonSpacing.Large),
    ) { content(entry) }
}

/** Kiểu chuyển theo loại màn: đổi tab trượt ngang theo thứ tự tab, màn con đẩy từ phải, màn ghi khoản trồi từ dưới. */
private enum class Motion { Tab, Push, Modal }

private fun NavDestination?.motion(): Motion = when {
    this == null -> Motion.Push
    MainTab.entries.any { hasRoute(it.route::class) } -> Motion.Tab
    hasRoute(EntryRoute::class) || hasRoute(ScanRoute::class) -> Motion.Modal
    else -> Motion.Push
}

private fun NavDestination?.tabIndex(): Int =
    MainTab.entries.indexOfFirst { this?.hasRoute(it.route::class) == true }

/** 1 khi tab đích nằm bên phải tab nguồn, -1 khi bên trái. */
private fun tabDirection(from: NavDestination?, to: NavDestination?): Int =
    if (to.tabIndex() >= from.tabIndex()) 1 else -1

private fun bothTabs(from: NavDestination?, to: NavDestination?) =
    from.motion() == Motion.Tab && to.motion() == Motion.Tab

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enterFor(): EnterTransition {
    val from = initialState.destination
    val to = targetState.destination
    return when {
        to.motion() == Motion.Modal -> slideInVertically(slideSpec()) { it }
        bothTabs(from, to) -> {
            val direction = tabDirection(from, to)
            slideInHorizontally(slideSpec()) { it * direction }
        }
        else -> slideInHorizontally(slideSpec()) { it }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exitFor(): ExitTransition {
    val from = initialState.destination
    val to = targetState.destination
    return when {
        // Màn ghi khoản trồi lên che màn cũ, màn cũ đứng yên bên dưới.
        to.motion() == Motion.Modal -> ExitTransition.None
        bothTabs(from, to) -> {
            val direction = tabDirection(from, to)
            slideOutHorizontally(slideSpec()) { -it * direction }
        }
        // Màn cũ lùi nhẹ sang trái cho cảm giác chiều sâu.
        else -> slideOutHorizontally(slideSpec()) { -it / 4 }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnterFor(): EnterTransition {
    // Khi quay lại, initialState là màn đang đóng và targetState là màn hiện ra.
    val from = initialState.destination
    val to = targetState.destination
    return when {
        from.motion() == Motion.Modal -> EnterTransition.None
        bothTabs(from, to) -> {
            val direction = tabDirection(from, to)
            slideInHorizontally(slideSpec()) { it * direction }
        }
        else -> slideInHorizontally(slideSpec()) { -it / 4 }
    }
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExitFor(): ExitTransition {
    val from = initialState.destination
    val to = targetState.destination
    return when {
        from.motion() == Motion.Modal -> slideOutVertically(slideSpec()) { it }
        bothTabs(from, to) -> {
            val direction = tabDirection(from, to)
            slideOutHorizontally(slideSpec()) { -it * direction }
        }
        else -> slideOutHorizontally(slideSpec()) { it }
    }
}
