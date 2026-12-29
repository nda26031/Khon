package com.khonsaving

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.domain.bank.repository.HandoffVia
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.feature.payment.presentation.PaymentReturnIntent
import com.khonsaving.feature.payment.presentation.PaymentReturnScreen
import com.khonsaving.feature.payment.presentation.PaymentReturnState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Màn 18 "Bạn đã trả chưa?": dựng từ trạng thái có sẵn, không đụng dữ liệu máy. */
@RunWith(AndroidJUnit4::class)
class PaymentReturnScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<PaymentReturnIntent>()

    private val ready = PendingItem(
        "p1", PendingSource.QR, EntryKind.EXPENSE, 95_000, "2020-01-01", 638, "expense-other", "Chưa phân loại",
        EntryKind.EXPENSE, false, "TRAN MINH ANH",
    )
    private val incomplete = ready.copy(categoryId = null, categoryName = null, categoryKind = null)

    private fun show(state: PaymentReturnState) = compose.setContent {
        KhonTheme { PaymentReturnScreen(state) { intents += it } }
    }

    @Test
    fun theQuestionTheAmountTheWhoAndTheDisclaimerAreAllShown() {
        show(PaymentReturnState(loading = false, item = ready, appId = "MB"))
        compose.onNodeWithText("Bạn đã trả chưa?").assertIsDisplayed()
        compose.onNodeWithText("Khoản chờ · chưa tính vào sổ").assertIsDisplayed()
        compose.onNodeWithText("95.000đ").assertIsDisplayed()
        compose.onNodeWithText("TRAN MINH ANH · Đã mở MB Bank").assertIsDisplayed()
        compose.onNodeWithText("Khôn không biết ngân hàng đã chuyển tiền hay chưa. Chỉ ghi khi bạn xác nhận.").assertIsDisplayed()
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsEnabled()
        compose.onNodeWithText("Để sau").assertIsEnabled()
        compose.onNodeWithText("Huỷ khoản chờ").assertIsEnabled()
    }

    @Test
    fun aLinkHandoffDoesNotClaimTheAppWasOpened() {
        show(PaymentReturnState(loading = false, item = ready, appId = "MB", via = HandoffVia.Link))
        compose.onNodeWithText("TRAN MINH ANH · Liên kết VietQR · MB Bank").assertIsDisplayed()
        compose.onAllNodesWithText("Đã mở MB Bank", substring = true).assertCountEquals(0)
    }

    @Test
    fun aPendingWithoutATitleOrAppStillHasASubtitle() {
        show(PaymentReturnState(loading = false, item = ready.copy(title = ""), appId = null))
        compose.onNodeWithText("Khoản chờ").assertIsDisplayed()
    }

    @Test
    fun eachButtonSendsItsOwnIntent() {
        show(PaymentReturnState(loading = false, item = ready, appId = "MB"))
        compose.onNodeWithText("Đã trả, ghi vào sổ").performClick()
        compose.onNodeWithText("Để sau").performClick()
        compose.onNodeWithText("Huỷ khoản chờ").performClick()
        compose.onNodeWithContentDescription("Đóng").performClick()
        assertEquals(
            listOf(PaymentReturnIntent.Confirm, PaymentReturnIntent.Later, PaymentReturnIntent.AskCancel, PaymentReturnIntent.Later),
            intents,
        )
    }

    @Test
    fun anIncompletePendingExplainsWhatIsMissingAndCannotBeConfirmed() {
        show(PaymentReturnState(loading = false, item = incomplete, appId = "MB"))
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsNotEnabled()
        compose.onNodeWithText("Cần bổ sung hoặc sửa: Danh mục.").assertIsDisplayed()
        // Vẫn để sau hoặc huỷ được.
        compose.onNodeWithText("Để sau").assertIsEnabled()
        compose.onNodeWithText("Huỷ khoản chờ").assertIsEnabled()
    }

    @Test
    fun whileSavingEveryButtonIsOff() {
        show(PaymentReturnState(loading = false, item = ready, appId = "MB", busy = true))
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsNotEnabled()
        compose.onNodeWithText("Để sau").assertIsNotEnabled()
        compose.onNodeWithText("Huỷ khoản chờ").assertIsNotEnabled()
    }

    @Test
    fun whileLoadingThereIsNothingToConfirmYetButLaterWorks() {
        show(PaymentReturnState())
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsNotEnabled()
        compose.onNodeWithText("Huỷ khoản chờ").assertIsNotEnabled()
        compose.onNodeWithText("Để sau").assertIsEnabled()
        compose.onNodeWithText("Khôn không biết ngân hàng đã chuyển tiền hay chưa", substring = true).assertIsDisplayed()
    }

    @Test
    fun aReadFailureShowsTheErrorAndOnlyAllowsLater() {
        show(PaymentReturnState(loading = false, loadError = AppError.Storage()))
        compose.onNodeWithText("Không thể xử lý dữ liệu", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsNotEnabled()
        compose.onNodeWithText("Để sau").assertIsEnabled()
    }

    @Test
    fun cancellingAsksForConfirmationBeforeAnythingHappens() {
        show(PaymentReturnState(loading = false, item = ready, appId = "MB", askCancel = true))
        compose.onNodeWithText("Huỷ khoản chờ này?").assertIsDisplayed()
        compose.onNodeWithText("Báo cáo không thay đổi", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Giữ lại").performClick()
        compose.onAllNodesWithText("Huỷ khoản chờ").onLast().performClick()
        assertEquals(listOf(PaymentReturnIntent.DismissCancel, PaymentReturnIntent.ConfirmCancel), intents)
    }
}
