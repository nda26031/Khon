package com.khonsaving

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.feature.entry.presentation.EntryError
import com.khonsaving.feature.payment.presentation.PaymentIntent
import com.khonsaving.feature.payment.presentation.PaymentRecipient
import com.khonsaving.feature.payment.presentation.PaymentScreen
import com.khonsaving.feature.payment.presentation.PaymentSheet
import com.khonsaving.feature.payment.presentation.PaymentState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F08: màn Thanh toán QR dựng đúng thông tin từ state và gửi đúng Intent. */
@RunWith(AndroidJUnit4::class)
class PaymentScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<PaymentIntent>()
    private val mb = PaymentAppCatalog.find("MB")!!
    private val bidv = PaymentAppCatalog.find("BIDV")!!
    private val momo = PaymentAppCatalog.find("MOMO")!!

    private val base = PaymentState(
        loading = false,
        recipient = PaymentRecipient("TRAN MINH ANH", "VietinBank", "970415", "10203344556"),
        amountVnd = 95_000,
        note = "Tien com trua",
        date = "2026-12-28",
        minuteOfDay = 10 * 60 + 38,
        categories = listOf(EntryCategory("expense-food", EntryKind.EXPENSE, "Ăn uống", "food", "food")),
        categoryId = "expense-food",
        apps = listOf(mb, bidv),
        selectedAppId = "MB",
    )

    private fun show(state: PaymentState = base) = compose.setContent {
        KhonTheme { PaymentScreen(state, onIntent = { intents += it }) }
    }

    @Test
    fun showsTheRecipientMarkedUnverifiedWithAGroupedAccountNumber() {
        show()
        compose.onNodeWithText("Người nhận · tên chưa xác minh").assertIsDisplayed()
        compose.onNodeWithText("TRAN MINH ANH").assertIsDisplayed()
        compose.onNodeWithText("VietinBank · 1020 3344 556").assertIsDisplayed()
    }

    @Test
    fun aCodeWithoutANameSaysSoInsteadOfInventingOne() {
        show(base.copy(recipient = base.recipient!!.copy(name = null, bankName = null)))
        compose.onNodeWithText("Mã không có tên người nhận").assertIsDisplayed()
        compose.onNodeWithText("Ngân hàng mã 970415 · 1020 3344 556").assertIsDisplayed()
    }

    @Test
    fun showsTheEditableFieldsOfTheTransfer() {
        show()
        compose.onNodeWithText("95.000 đ").assertIsDisplayed()
        compose.onNodeWithText("Ăn uống").assertIsDisplayed()
        compose.onNodeWithText("Tien com trua").assertIsDisplayed()
        compose.onNodeWithText("MB ▾").assertIsDisplayed()
        compose.onNodeWithText("Chuyển khoản").assertIsEnabled()
    }

    @Test
    fun anEmptyNoteInvitesTheUserToAddOne() {
        show(base.copy(note = ""))
        compose.onNodeWithText("Thêm ghi chú").assertIsDisplayed()
    }

    @Test
    fun transferIsOffWhileTheAmountIsZero() {
        show(base.copy(amountVnd = 0))
        compose.onNodeWithText("0 đ").assertIsDisplayed()
        compose.onNodeWithText("Chuyển khoản").assertIsNotEnabled()
    }

    @Test
    fun theKeypadFeedsDigitsAndBackspaceIntoTheAmount() {
        show()
        compose.onNodeWithText("5").performClick()
        compose.onNodeWithText("000").performClick()
        assertEquals(listOf(PaymentIntent.EnterDigits("5"), PaymentIntent.EnterDigits("000")), intents)
    }

    @Test
    fun theRowsAndButtonsSendTheirIntents() {
        show()
        compose.onNodeWithText("Ăn uống").performClick()
        compose.onNodeWithText("Tien com trua").performClick()
        compose.onNodeWithText("MB ▾").performClick()
        compose.onNodeWithText("Chuyển khoản").performClick()
        assertEquals(
            listOf(PaymentIntent.OpenCategories, PaymentIntent.OpenDetails, PaymentIntent.OpenApps, PaymentIntent.Transfer),
            intents,
        )
    }

    @Test
    fun withoutAChosenAppTheChipSaysToChoose() {
        show(base.copy(apps = emptyList(), selectedAppId = null))
        compose.onNodeWithText("Chọn ▾").assertIsDisplayed()
    }

    @Test
    fun theAppSheetListsTheEnabledAppsAndMarksTheChosenOne() {
        show(base.copy(sheet = PaymentSheet.Apps, apps = listOf(mb, bidv, momo)))
        compose.onNodeWithText("Trả bằng app nào?").assertIsDisplayed()
        compose.onNodeWithText("Danh sách ví dụ, chưa kiểm chứng khả năng từng app.").assertIsDisplayed()
        compose.onNodeWithText("MB Bank").assertIsDisplayed()
        compose.onNodeWithText("Đang chọn").assertIsDisplayed()
        compose.onAllNodesWithText("Điền sẵn thông tin").onFirst().assertIsDisplayed()
        compose.onNodeWithText("BIDV").assertIsDisplayed()
        compose.onNodeWithText("App khác").assertIsDisplayed()
        compose.onNodeWithText("Sao chép rồi tự mở").assertIsDisplayed()
        compose.onNodeWithText("Để sau, giữ khoản chờ").assertIsDisplayed()
    }

    @Test
    fun theAppSheetSendsTheChosenAppTheOtherOptionAndLater() {
        show(base.copy(sheet = PaymentSheet.Apps))
        compose.onNodeWithText("BIDV").performClick()
        compose.onNodeWithText("App khác").performClick()
        compose.onNodeWithText("Để sau, giữ khoản chờ").performClick()
        assertEquals(
            listOf(PaymentIntent.ChooseApp("BIDV"), PaymentIntent.ChooseOtherApp, PaymentIntent.Later),
            intents,
        )
    }

    @Test
    fun anEmptyAppListExplainsWhereToChooseButStillOffersTheOtherWays() {
        show(base.copy(sheet = PaymentSheet.Apps, apps = emptyList(), selectedAppId = null))
        compose.onNodeWithText("Bạn chưa chọn ngân hàng nào ở Cài đặt", substring = true).assertIsDisplayed()
        compose.onNodeWithText("App khác").assertIsDisplayed()
        compose.onNodeWithText("Để sau, giữ khoản chờ").assertIsDisplayed()
    }

    @Test
    fun anAmountErrorIsShownUnderTheAmount() {
        show(base.copy(amountVnd = 0, error = EntryError.AmountRequired))
        compose.onNodeWithText("Nhập số tiền lớn hơn 0 để lưu").assertIsDisplayed()
    }

    @Test
    fun aStorageErrorIsShownAndTheScreenStaysUsable() {
        show(base.copy(error = EntryError.Storage, failure = AppError.Storage()))
        compose.onNodeWithText("Không thể xử lý dữ liệu", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Chuyển khoản").assertIsEnabled()
    }

    @Test
    fun whileSavingTheButtonsAreOffAndTheProgressIsShown() {
        show(base.copy(saving = true))
        compose.onNodeWithText("Đang lưu khoản chờ").assertIsDisplayed()
        compose.onNodeWithText("Chuyển khoản").assertIsNotEnabled()
    }

    @Test
    fun theCloseButtonSendsClose() {
        show()
        compose.onNodeWithContentDescription("Đóng").performClick()
        assertEquals(listOf(PaymentIntent.Close), intents)
    }
}
