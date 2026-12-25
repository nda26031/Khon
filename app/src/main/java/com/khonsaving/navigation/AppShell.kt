package com.khonsaving.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonToastHost
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.component.rememberKhonToastState
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.feature.bank.presentation.BankSettingsRoute as BankSettingsContent
import com.khonsaving.feature.category.presentation.CategoryRoute as CategoryContent
import com.khonsaving.feature.home.presentation.HomeRoute as HomeContent
import com.khonsaving.feature.entry.presentation.EntryRoute as EntryContent
import com.khonsaving.feature.history.presentation.HistoryRoute as HistoryContent
import com.khonsaving.feature.history.presentation.detail.HistoryDetailRoute as HistoryDetailContent
import com.khonsaving.feature.onboarding.presentation.OnboardingRoute as OnboardingContent
import com.khonsaving.feature.onboarding.presentation.OnboardingViewModel
import com.khonsaving.feature.report.presentation.ReportRoute as ReportContent
import com.khonsaving.feature.report.presentation.calendar.ReportCalendarRoute as ReportCalendarContent
import com.khonsaving.feature.settings.presentation.SettingsScreen
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import kotlinx.serialization.Serializable
import kotlinx.coroutines.launch

@Serializable private data object HomeRoute
@Serializable private data object ReportRoute
@Serializable private data object ReportCalendarDestination
@Serializable private data object CategoriesDestination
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
    val scope = rememberCoroutineScope()
    val undoneMessage = stringResource(R.string.entry_undone)
    val myQrMessage = stringResource(R.string.home_my_qr_soon)
    val pendingMessage = stringResource(R.string.home_pending_soon)
    val entry by controller.currentBackStackEntryAsState()
    val currentDestination = entry?.destination
    val selectedTab = MainTab.entries.firstOrNull {
        currentDestination?.hasRoute(it.route::class) == true
    } ?: MainTab.Report.takeIf { currentDestination?.hasRoute(ReportCalendarDestination::class) == true }
    // Giới thiệu dùng toàn bộ chiều ngang theo Figma, nên không áp lề chung của các màn khác.
    val fullBleed = currentDestination?.hasRoute(OnboardingDestination::class) == true ||
        (currentDestination == null && startDestination == OnboardingDestination)

    Scaffold(
        containerColor = LocalKhonColors.current.page,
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
                .consumeWindowInsets(padding)
                .then(
                    if (fullBleed) Modifier else Modifier.padding(
                        start = KhonSpacing.Large,
                        top = KhonSpacing.Medium,
                        end = KhonSpacing.Large,
                    ),
                ),
        ) {
            composable<OnboardingDestination> {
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
            composable<BankSettingsDestination> {
                BankSettingsContent(close = { controller.popBackStack() }, messages = messages)
            }
            composable<HomeRoute> {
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
                    // QR của tôi và Khoản chờ chưa có màn đích (F16, F06): mỗi lối báo riêng.
                    openMyQr = { scope.launch { messages.show(myQrMessage, KhonToastTone.Info) } },
                    openPending = { scope.launch { messages.show(pendingMessage, KhonToastTone.Info) } },
                    openCategories = { controller.navigate(CategoriesDestination) { launchSingleTop = true } },
                )
            }
            composable<CategoriesDestination> {
                CategoryContent(close = { controller.popBackStack() }, messages = messages)
            }
            composable<EntryRoute> {
                EntryContent(close = { undone ->
                    controller.popBackStack()
                    if (undone) scope.launch { messages.show(undoneMessage, KhonToastTone.Success) }
                })
            }
            composable<ReportRoute> {
                ReportContent(
                    openCalendar = { controller.navigate(ReportCalendarDestination) { launchSingleTop = true } },
                    openEntry = { kind -> controller.navigate(EntryRoute(kind.name)) { launchSingleTop = true } },
                )
            }
            composable<ReportCalendarDestination> {
                ReportCalendarContent(
                    close = { controller.popBackStack() },
                    openRecord = { id -> controller.navigate(HistoryDetailDestination(id)) { launchSingleTop = true } },
                )
            }
            composable<HistoryRoute> {
                HistoryContent(openRecord = { id ->
                    controller.navigate(HistoryDetailDestination(id)) { launchSingleTop = true }
                })
            }
            composable<HistoryDetailDestination> {
                HistoryDetailContent(
                    close = { controller.popBackStack() },
                    edit = { id, kind -> controller.navigate(EditEntryDestination(id, kind.name)) { launchSingleTop = true } },
                    messages = messages,
                )
            }
            composable<EditEntryDestination> {
                EntryContent(close = { controller.popBackStack() })
            }
            composable<SettingsRoute> {
                SettingsScreen(openBanks = { controller.navigate(BankSettingsDestination) { launchSingleTop = true } })
            }
            composable<ScanRoute> {
                Box(Modifier.fillMaxSize()) {
                    DestinationPlaceholder(R.string.destination_scan)
                    TextButton(onClick = { controller.popBackStack() }) {
                        KhonText(stringResource(R.string.navigation_back), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationPlaceholder(@StringRes title: Int) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        KhonText(
            text = stringResource(title),
            style = KhonType.TitleL,
            tone = KhonTextTone.Primary,
        )
    }
}
