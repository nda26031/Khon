package com.khonsaving

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.feature.pending.presentation.PendingFilter
import com.khonsaving.feature.pending.presentation.PendingIntent
import com.khonsaving.feature.pending.presentation.PendingScreen
import com.khonsaving.feature.pending.presentation.PendingState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Màn 19 và 20: hộp khoản chờ, dựng từ trạng thái có sẵn, không đụng dữ liệu máy. */
@RunWith(AndroidJUnit4::class)
class PendingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<PendingIntent>()
    private var backs = 0
    private var scans = 0

    private val qr = PendingItem(
        "qr", PendingSource.QR, EntryKind.EXPENSE, 95_000, "2020-01-01", 638, "expense-other", "Chưa phân loại", "TRAN MINH ANH",
    )
    private val notification = PendingItem(
        "note", PendingSource.NOTIFICATION, EntryKind.EXPENSE, 45_000, "2020-01-01", 552, null, null, "Trừ tiền MB",
    )

    private fun show(state: PendingState) = compose.setContent {
        KhonTheme { PendingScreen(state, { intents += it }, { backs++ }, { scans++ }) }
    }

    @Test
    fun theListShowsEachItemWithItsStatusAndTheReportNote() {
        show(PendingState(items = listOf(qr, notification), loading = false))

        compose.onNodeWithText("Khoản chờ").assertIsDisplayed()
        compose.onNodeWithText("TRAN MINH ANH").assertIsDisplayed()
        compose.onNodeWithText("95.000đ").assertIsDisplayed()
        compose.onNodeWithText("Chờ xác nhận").assertIsDisplayed()
        compose.onNodeWithText("Trừ tiền MB").assertIsDisplayed()
        compose.onNodeWithText("Thiếu thông tin").assertIsDisplayed()
        compose.onNodeWithText("Khoản chờ không tính vào báo cáo.").assertIsDisplayed()
        compose.onNodeWithText("Tất cả · 2").assertIsDisplayed()
    }

    @Test
    fun tappingACardOpensItAndTheFilterChipsSendIntents() {
        show(PendingState(items = listOf(qr, notification), loading = false))

        compose.onNodeWithText("TRAN MINH ANH").performClick()
        compose.onNodeWithText("QR").performClick()

        assertEquals(listOf(PendingIntent.Open("qr"), PendingIntent.SelectFilter(PendingFilter.Qr)), intents)
    }

    @Test
    fun theSheetOffersConfirmAndLaterForACompleteItem() {
        show(PendingState(items = listOf(qr), loading = false, selectedId = "qr"))

        compose.onNodeWithText("Ghi khoản này vào sổ?").assertIsDisplayed()
        compose.onNodeWithText("Chưa phân loại").assertIsDisplayed()
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsEnabled().performClick()
        compose.onNodeWithText("Để sau").performClick()

        assertEquals(listOf(PendingIntent.Confirm, PendingIntent.Dismiss), intents)
    }

    @Test
    fun theConfirmButtonIsDisabledForAnIncompleteItemAndWhileSaving() {
        show(PendingState(items = listOf(notification), loading = false, selectedId = "note"))
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsNotEnabled()
        compose.onNodeWithText("Khoản này còn thiếu thông tin nên chưa ghi được vào sổ.").assertIsDisplayed()
    }

    @Test
    fun theConfirmButtonIsDisabledWhileASaveIsInFlight() {
        show(PendingState(items = listOf(qr), loading = false, selectedId = "qr", busy = true))
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsNotEnabled()
        compose.onNodeWithText("Để sau").assertIsNotEnabled()
    }

    @Test
    fun theEmptyStateOffersScanning() {
        show(PendingState(loading = false))

        compose.onNodeWithText("Không còn khoản nào chờ").assertIsDisplayed()
        compose.onAllNodesWithText("Khoản chờ không tính vào báo cáo.").assertCountEquals(0)
        compose.onNodeWithText("Quét QR").performClick()
        compose.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(1, scans)
        assertEquals(1, backs)
    }

    @Test
    fun aFilterWithNoMatchSaysSoAndLoadingAndErrorsAreHandled() {
        show(PendingState(items = listOf(qr), loading = false, filter = PendingFilter.Notification))
        compose.onNodeWithText("Không có khoản nào ở mục này.").assertIsDisplayed()
    }

    @Test
    fun aReadFailureOffersRetry() {
        show(PendingState(loading = false, loadError = AppError.Storage(RuntimeException("disk"))))
        compose.onNodeWithText("Thử lại").performClick()
        assertEquals(listOf(PendingIntent.Retry), intents)
    }
}
