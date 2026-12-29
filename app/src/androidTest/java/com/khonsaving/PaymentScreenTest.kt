package com.khonsaving

import androidx.compose.ui.test.assertCountEquals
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
import com.khonsaving.feature.payment.presentation.AmountConflict
import com.khonsaving.feature.payment.presentation.HandoffField
import com.khonsaving.feature.payment.presentation.HandoffItem
import com.khonsaving.feature.payment.presentation.HandoffProblem
import com.khonsaving.feature.payment.presentation.HandoffState
import com.khonsaving.feature.payment.presentation.PaymentIntent
import com.khonsaving.feature.payment.presentation.PaymentNext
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
        transferContent = "DH4821",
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
    fun theTransferContentOfTheCodeIsShownSeparatelyFromThePersonalNote() {
        show()
        compose.onNodeWithText("Nội dung chuyển khoản").assertIsDisplayed()
        compose.onNodeWithText("DH4821").assertIsDisplayed()
        compose.onNodeWithText("Tien com trua").assertIsDisplayed()
        // Hàng nội dung chuyển khoản chỉ đọc, bấm vào không mở gì.
        compose.onNodeWithText("DH4821").performClick()
        assertEquals(emptyList<PaymentIntent>(), intents)
    }

    @Test
    fun withoutTransferContentOnlyTheNoteRowIsShown() {
        show(base.copy(transferContent = ""))
        compose.onNodeWithText("Nội dung chuyển khoản").assertDoesNotExist()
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
        compose.onNodeWithText("Khôn lưu khoản chờ trước khi mở app bạn chọn.").assertIsDisplayed()
        compose.onNodeWithText("MB Bank").assertIsDisplayed()
        compose.onNodeWithText("Đang chọn").assertIsDisplayed()
        // Chưa kiểm chứng app nào nên không app nào được hứa là "điền sẵn"; app biết tên gói là mức B.
        compose.onAllNodesWithText("Mở app, bạn tự dán").onFirst().assertIsDisplayed()
        compose.onNodeWithText("Điền sẵn thông tin").assertDoesNotExist()
        compose.onNodeWithText("BIDV").assertIsDisplayed()
        compose.onNodeWithText("App khác").assertIsDisplayed()
        compose.onNodeWithText("Sao chép rồi tự mở").assertIsDisplayed()
        compose.onNodeWithText("Để sau, giữ khoản chờ").assertIsDisplayed()
    }

    @Test
    fun aVerifiedAppShowsAutofillAndTheListScrollsSoLaterStaysReachable() {
        val many = (1..14).map { mb.copy(id = "APP$it", label = "Ngân hàng $it", vietQrAppId = null) }
        show(base.copy(sheet = PaymentSheet.Apps, apps = listOf(mb.copy(vietQrAppId = "mb")) + many, selectedAppId = "MB"))
        compose.onNodeWithText("Điền sẵn qua VietQR").assertIsDisplayed()
        compose.onAllNodesWithText("Mở app, bạn tự dán").onFirst().assertIsDisplayed()
        // Nhiều app thì nút "Để sau" vẫn hiện, không bị đẩy ra ngoài vùng chạm.
        compose.onNodeWithText("Để sau, giữ khoản chờ").assertIsDisplayed().performClick()
        assertEquals(listOf(PaymentIntent.Later), intents)
    }

    @Test
    fun anAppWithoutAKnownPackageOnlyOffersCopying() {
        val unknown = mb.copy(id = "STB", label = "Sacombank", packages = emptyList())
        show(base.copy(sheet = PaymentSheet.Apps, apps = listOf(unknown), selectedAppId = null))
        compose.onNodeWithText("Chỉ sao chép, bạn tự mở app").assertIsDisplayed()
    }

    @Test
    fun anAppMissingFromTheDeviceSaysSoOnlyOnceTheInstalledListIsKnown() {
        show(base.copy(sheet = PaymentSheet.Apps, apps = listOf(mb, bidv), installedIds = setOf("MB")))
        compose.onNodeWithText("Chưa cài trên máy này").assertIsDisplayed()
    }

    @Test
    fun anUnknownInstalledListNeverClaimsAnAppIsMissing() {
        show(base.copy(sheet = PaymentSheet.Apps, apps = listOf(mb, bidv), installedIds = null))
        compose.onNodeWithText("Chưa cài trên máy này").assertDoesNotExist()
    }

    private val handoffItems = listOf(
        HandoffItem(HandoffField.Bank, "VietinBank", "VietinBank"),
        HandoffItem(HandoffField.Account, "1020 3344 556", "10203344556"),
        HandoffItem(HandoffField.Amount, "95.000đ", "95000"),
        HandoffItem(HandoffField.Content, "Thanh toan don 77", "Thanh toan don 77"),
    )

    private fun handoff(handoff: HandoffState) = base.copy(sheet = PaymentSheet.Handoff, handoff = handoff)

    @Test
    fun theHandoffSheetListsEveryItemWithACopyButton() {
        show(handoff(HandoffState(app = mb, items = handoffItems)))
        compose.onNodeWithText("Sao chép để dán").assertIsDisplayed()
        compose.onNodeWithText("Ngân hàng nhận").assertIsDisplayed()
        compose.onNodeWithText("1020 3344 556").assertIsDisplayed()
        compose.onNodeWithText("95.000đ").assertIsDisplayed()
        compose.onNodeWithText("Thanh toan don 77").assertIsDisplayed()
        compose.onAllNodesWithText("Chép").assertCountEquals(4)
        compose.onNodeWithText("Mở MB Bank").assertIsDisplayed()
    }

    @Test
    fun copiedItemsShowDoneAndEachRowSendsItsOwnField() {
        show(handoff(HandoffState(app = mb, items = handoffItems, copied = setOf(HandoffField.Account))))
        compose.onAllNodesWithText("Đã chép").assertCountEquals(1)
        compose.onNodeWithText("95.000đ").performClick()
        compose.onNodeWithText("Mở MB Bank").performClick()
        assertEquals(listOf(PaymentIntent.CopyItem(HandoffField.Amount), PaymentIntent.OpenBankApp), intents)
    }

    @Test
    fun afterOpeningTheAppTheSheetSaysTheMoneyIsNotConfirmedAndOffersThePendingList() {
        show(handoff(HandoffState(app = mb, items = handoffItems, opened = true)))
        compose.onNodeWithText("Khôn chưa biết tiền đã chuyển hay chưa", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Mở MB Bank").assertDoesNotExist()
        compose.onNodeWithText("Xem khoản chờ").performClick()
        assertEquals(listOf(PaymentIntent.FinishHandoff), intents)
    }

    @Test
    fun theOtherAppHandoffHasNoOpenButton() {
        show(handoff(HandoffState(app = null, items = handoffItems)))
        compose.onNodeWithText("tự mở app ngân hàng của bạn", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Xong, giữ ở Khoản chờ").performClick()
        assertEquals(listOf(PaymentIntent.FinishHandoff), intents)
    }

    @Test
    fun aMissingAppExplainsAndOffersToChangeAppWhileKeepingTheCopyRows() {
        show(handoff(HandoffState(app = mb, items = handoffItems, problem = HandoffProblem.NotInstalled)))
        compose.onNodeWithText("MB Bank chưa được cài trên máy này", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Chọn app khác").performClick()
        assertEquals(listOf(PaymentIntent.ChangeApp), intents)
        compose.onNodeWithText("1020 3344 556").assertIsDisplayed()
    }

    @Test
    fun anOpenFailureExplainsWhichAppCouldNotBeOpened() {
        show(handoff(HandoffState(app = mb, items = handoffItems, problem = HandoffProblem.OpenFailed)))
        compose.onNodeWithText("Không mở được MB Bank", substring = true).assertIsDisplayed()
    }

    @Test
    fun aCopyFailureOnlyAsksToTryAgain() {
        show(handoff(HandoffState(app = mb, items = handoffItems, problem = HandoffProblem.CopyFailed)))
        compose.onNodeWithText("Không chép được. Hãy thử lại.").assertIsDisplayed()
        compose.onNodeWithText("Chọn app khác").assertDoesNotExist()
    }

    @Test
    fun whileOpeningTheOpenButtonIsOff() {
        show(handoff(HandoffState(app = mb, items = handoffItems, opening = true)))
        compose.onNodeWithText("Mở MB Bank").assertIsNotEnabled()
    }

    private val link = "https://dl.vietqr.io/pay?app=mb&am=95000&ba=10203344556@mb&url=https://www.vietqr.io/deeplink"

    @Test
    fun anAutofillAppOffersTheVietQrLinkAndALineSayingWhereTheDataGoes() {
        show(handoff(HandoffState(app = mb, items = handoffItems, autofillLink = link)))
        compose.onNodeWithText("dl.vietqr.io", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Mở MB Bank và điền sẵn").assertIsDisplayed()
        // Đường mở thẳng app không gửi gì ra ngoài.
        compose.onNodeWithText("Chỉ mở app MB Bank").performClick()
        compose.onNodeWithText("Mở MB Bank và điền sẵn").performClick()
        assertEquals(listOf(PaymentIntent.OpenBankAppDirect, PaymentIntent.OpenBankApp), intents)
    }

    @Test
    fun anAppWithoutAutofillHasNoDirectButton() {
        show(handoff(HandoffState(app = mb, items = handoffItems)))
        compose.onNodeWithText("Chỉ mở app MB Bank").assertDoesNotExist()
    }

    @Test
    fun afterTheLinkIsSentTheSheetDoesNotClaimTheAppOpenedAndKeepsEveryWayOut() {
        show(handoff(HandoffState(app = mb, items = handoffItems, autofillLink = link, linkSent = true)))
        compose.onNodeWithText("Đã mở liên kết VietQR", substring = true).assertIsDisplayed()
        compose.onNodeWithText("sao chép thông tin và mở ứng dụng trực tiếp", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Khôn chưa biết tiền đã chuyển hay chưa", substring = true).assertDoesNotExist()
        // Vẫn mở lại liên kết, mở thẳng app, đổi app hoặc xong được.
        compose.onNodeWithText("Mở MB Bank và điền sẵn").assertIsDisplayed()
        compose.onNodeWithText("Chỉ mở app MB Bank").assertIsDisplayed()
        compose.onNodeWithText("Chọn app khác").performClick()
        compose.onNodeWithText("Xem khoản chờ").performClick()
        assertEquals(listOf(PaymentIntent.ChangeApp, PaymentIntent.FinishHandoff), intents)
    }

    @Test
    fun aChangedPendingAmountAsksWhichOneToUseAndCannotBeDismissedByTappingOutside() {
        show(base.copy(amountConflict = AmountConflict(70_000L, 80_000L, PaymentNext.Later)))
        compose.onNodeWithText("Khoản chờ đã thay đổi").assertIsDisplayed()
        compose.onNodeWithText("Số tiền đã lưu là 70.000đ. Số tiền bạn vừa nhập là 80.000đ.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Bạn muốn dùng số tiền nào?", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Giữ khoản cũ").performClick()
        compose.onNodeWithText("Cập nhật khoản chờ").performClick()
        assertEquals(listOf(PaymentIntent.KeepSavedAmount, PaymentIntent.UpdateSavedAmount), intents)
    }

    @Test
    fun aPendingWithoutAnAmountIsNamedInTheDialog() {
        show(base.copy(amountConflict = AmountConflict(null, 80_000L, PaymentNext.Later)))
        compose.onNodeWithText("Số tiền đã lưu là chưa có.", substring = true).assertIsDisplayed()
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
