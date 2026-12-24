package com.khonsaving

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.LedgerOverview
import com.khonsaving.domain.ledger.model.PostedTransaction
import com.khonsaving.domain.ledger.model.RecentTransaction
import com.khonsaving.feature.home.presentation.HomeIntent
import com.khonsaving.feature.home.presentation.HomeScreen
import com.khonsaving.feature.home.presentation.HomeState
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Kiểm tra các trạng thái Trang chủ theo Figma 03/04/05 bằng trạng thái dựng sẵn, không đụng dữ liệu máy. */
@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val recent = listOf(
        RecentTransaction(PostedTransaction("1", EntryKind.INCOME, 300_000, "2026-12-16", 985), "Thu nhập", "wallet", "income"),
        RecentTransaction(PostedTransaction("2", EntryKind.EXPENSE, 95_000, "2026-12-16", 984), "Ăn uống", "food", "food"),
    )
    private val filled = HomeState(
        overview = LedgerOverview(BigInteger.valueOf(-450_000), BigInteger.ZERO, BigInteger.valueOf(750_000), recent),
        loading = false,
        pendingCount = 1,
    )

    private fun show(state: HomeState, onIntent: (HomeIntent) -> Unit = {}) =
        compose.setContent { KhonTheme { HomeScreen(state, onIntent) } }

    @Test
    fun emptyLedgerShowsGuidanceAndHidesViewAll() {
        show(HomeState(loading = false))
        compose.onNodeWithText("Sổ còn trống").assertIsDisplayed()
        compose.onNodeWithText("Ghi khoản đầu tiên bằng nút Chi, hoặc quét một mã QR.").assertIsDisplayed()
        compose.onAllNodesWithText("Xem tất cả").assertCountEquals(0)
    }

    @Test
    fun loadingShowsSkeletonInsteadOfEmptyCard() {
        show(HomeState(loading = true))
        compose.onAllNodesWithText("Sổ còn trống").assertCountEquals(0)
        compose.onAllNodesWithText("Xem tất cả").assertCountEquals(0)
    }

    @Test
    fun filledLedgerShowsRecentAndPendingBadge() {
        var intent: HomeIntent? = null
        show(filled) { intent = it }
        compose.onNodeWithText("Ăn uống").assertIsDisplayed()
        compose.onNodeWithText("+300.000đ").assertIsDisplayed()
        compose.onNodeWithContentDescription("1 khoản đang chờ").assertIsDisplayed()
        compose.onNodeWithText("Xem tất cả").performClick()
        assertEquals(HomeIntent.OpenHistory, intent)
    }

    @Test
    fun hidingAmountsMasksEveryMoneyValueButKeepsCurrencySign() {
        show(filled)
        compose.onNodeWithContentDescription("Ẩn các số tiền trên Trang chủ").performClick()
        compose.onNodeWithText("•••••• đ").assertIsDisplayed()
        compose.onAllNodesWithText("+300.000đ").assertCountEquals(0)
        // Hai số nhỏ ở thẻ tổng quan chỉ còn dấu chấm, không kèm "đ" (Figma 05).
        compose.onAllNodesWithText("••••").assertCountEquals(2 + recent.size)
        compose.onNodeWithContentDescription("Hiện các số tiền trên Trang chủ").assertIsDisplayed()
    }
}
