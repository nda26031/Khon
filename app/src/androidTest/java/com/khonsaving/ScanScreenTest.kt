package com.khonsaving

import androidx.compose.ui.test.assertIsDisplayed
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
import com.khonsaving.domain.qr.model.DamagedReason
import com.khonsaving.domain.qr.model.UnsupportedReason
import com.khonsaving.domain.qr.model.VietQrPayment
import com.khonsaving.feature.scan.presentation.ScanCameraAccess
import com.khonsaving.feature.scan.presentation.ScanDetected
import com.khonsaving.feature.scan.presentation.ScanIntent
import com.khonsaving.feature.scan.presentation.ScanPhase
import com.khonsaving.feature.scan.presentation.ScanProblem
import com.khonsaving.feature.scan.presentation.ScanScreen
import com.khonsaving.feature.scan.presentation.ScanState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Màn 13 và 14: dựng từ trạng thái có sẵn, không mở camera thật và không đụng dữ liệu máy. */
@RunWith(AndroidJUnit4::class)
class ScanScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<ScanIntent>()
    private var closes = 0
    private var torches = 0
    private var allows = 0
    private var picks = 0
    private var manuals = 0

    private val payment = VietQrPayment(
        bankBin = "970422", accountNumber = "0123456789", amountVnd = 80_000, note = "Tien an trua",
        declaredName = "NGUYEN VAN A", isDynamic = true,
    )

    private fun show(
        state: ScanState = ScanState(),
        access: ScanCameraAccess = ScanCameraAccess.Granted,
        torch: Boolean = false,
        hasTorch: Boolean = false,
    ) = compose.setContent {
        KhonTheme {
            ScanScreen(
                state = state, access = access, torch = torch, hasTorch = hasTorch,
                onIntent = { intents += it }, onClose = { closes++ }, onToggleTorch = { torches++ },
                onAllowCamera = { allows++ }, onPickImage = { picks++ }, onManualEntry = { manuals++ },
            )
        }
    }

    private fun detected(p: VietQrPayment = payment) = ScanState(ScanPhase.Detected(ScanDetected(p, "id-1")))
    private fun problem(p: ScanProblem) = ScanState(ScanPhase.Problem(p))

    @Test
    fun viewfinderShowsTheInstructionAndOnlyReadsTheCode() {
        show()
        compose.onNodeWithText("Đặt mã QR vào trong khung").assertIsDisplayed()
        compose.onNodeWithText("Khôn chỉ đọc mã, không chuyển tiền thay bạn.").assertIsDisplayed()
        compose.onNodeWithText("Chọn ảnh").assertIsDisplayed()
        compose.onNodeWithText("Ghi tay").assertIsDisplayed()
    }

    @Test
    fun viewfinderActionsReachTheirCallbacks() {
        show()
        compose.onNodeWithContentDescription("Đóng màn quét").performClick()
        compose.onNodeWithText("Chọn ảnh").performClick()
        compose.onNodeWithText("Ghi tay").performClick()
        assertEquals(listOf(1, 1, 1), listOf(closes, picks, manuals))
    }

    @Test
    fun theTorchButtonOnlyAppearsWhenTheCameraHasAFlash() {
        show(hasTorch = false)
        compose.onNodeWithContentDescription("Bật đèn pin").assertDoesNotExist()
    }

    @Test
    fun theTorchButtonTogglesAndNamesTheNextState() {
        show(hasTorch = true, torch = true)
        compose.onNodeWithContentDescription("Tắt đèn pin").performClick()
        assertEquals(1, torches)
    }

    @Test
    fun deniedCameraStillOffersImageAndManualEntryAndCanAskAgain() {
        show(access = ScanCameraAccess.CanAsk)
        compose.onNodeWithText("Cần quyền camera để quét").assertIsDisplayed()
        compose.onNodeWithText("Bạn vẫn có thể chọn ảnh mã QR hoặc ghi khoản bằng tay.").assertIsDisplayed()
        compose.onNodeWithText("Cấp quyền camera").performClick()
        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.onNodeWithText("Ghi tay").performClick()
        compose.onNodeWithText("Đặt mã QR vào trong khung").assertDoesNotExist()
        assertEquals(listOf(1, 1, 1), listOf(allows, picks, manuals))
    }

    @Test
    fun permanentlyDeniedCameraPointsToTheSystemSettings() {
        show(access = ScanCameraAccess.NeedsSettings)
        compose.onNodeWithText("Cấp quyền camera").assertDoesNotExist()
        compose.onNodeWithText("Mở cài đặt quyền").performClick()
        assertEquals(1, allows)
    }

    @Test
    fun aMachineWithoutACameraSkipsThePermissionButtonButKeepsTheFallbacks() {
        show(access = ScanCameraAccess.Unavailable)
        compose.onNodeWithText("Máy này chưa mở được camera").assertIsDisplayed()
        compose.onNodeWithText("Mở cài đặt quyền").assertDoesNotExist()
        compose.onNodeWithText("Cấp quyền camera").assertDoesNotExist()
        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.onNodeWithText("Ghi tay").performClick()
        assertEquals(listOf(1, 1), listOf(picks, manuals))
    }

    @Test
    fun theBlockedScreenCanGoBack() {
        show(access = ScanCameraAccess.CanAsk)
        compose.onNodeWithContentDescription("Quay lại").performClick()
        assertEquals(1, closes)
    }

    @Test
    fun aReadCodeShowsEveryFieldTheCodeHasAndMarksTheNameUnverified() {
        show(detected())
        compose.onNodeWithText("Đã đọc mã QR").assertIsDisplayed()
        compose.onNodeWithText("MBBank").assertIsDisplayed()
        compose.onNodeWithText("0123456789").assertIsDisplayed()
        compose.onNodeWithText("80.000", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Tien an trua").assertIsDisplayed()
        compose.onNodeWithText("NGUYEN VAN A").assertIsDisplayed()
        compose.onNodeWithText("Tên người nhận (do mã khai, chưa xác minh)").assertIsDisplayed()
    }

    @Test
    fun missingFieldsAreSaidToBeMissingInsteadOfBeingFilledIn() {
        show(detected(payment.copy(bankBin = "999999", amountVnd = null, note = null, declaredName = null)))
        compose.onNodeWithText("Ngân hàng mã 999999").assertIsDisplayed()
        compose.onNodeWithText("Chưa có trong mã, bạn nhập sau").assertIsDisplayed()
        compose.onNodeWithText("Mã không có nội dung").assertIsDisplayed()
        compose.onNodeWithText("Mã không ghi tên").assertIsDisplayed()
    }

    @Test
    fun saveAndRescanSendTheirIntents() {
        show(detected())
        compose.onNodeWithText("Lưu vào khoản chờ").performClick()
        compose.onNodeWithText("Quét lại").performClick()
        assertEquals(listOf(ScanIntent.Save, ScanIntent.Dismiss), intents)
    }

    @Test
    fun whileSavingBothButtonsAreDisabled() {
        show(detected().copy(saving = true))
        compose.onNodeWithText("Lưu vào khoản chờ").assertIsNotEnabled()
        compose.onNodeWithText("Quét lại").assertIsNotEnabled()
    }

    @Test
    fun aSaveErrorIsShownInTheSheet() {
        show(detected().copy(saveError = AppError.Storage()))
        compose.onNodeWithText("Lưu vào khoản chờ").assertIsDisplayed()
        compose.onNodeWithText("Không thể xử lý dữ liệu", substring = true).assertIsDisplayed()
    }

    @Test
    fun aDamagedCodeSaysItIsDamagedAndOffersTheWayOut() {
        show(problem(ScanProblem.Damaged(DamagedReason.Checksum)))
        compose.onNodeWithText("Mã QR bị hỏng").assertIsDisplayed()
        compose.onNodeWithText("Nội dung mã không khớp mã kiểm tra", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Quét lại").performClick()
        compose.onNodeWithText("Chọn ảnh khác").performClick()
        // "Ghi tay" cũng nằm ở khung ngắm phía sau; nút của bảng lỗi nằm trên cùng.
        compose.onAllNodesWithText("Ghi tay").onLast().performClick()
        assertEquals(listOf(ScanIntent.Dismiss), intents)
        assertEquals(listOf(1, 1), listOf(picks, manuals))
    }

    @Test
    fun anUnsupportedCodeSaysItIsNotSupportedNotDamaged() {
        show(problem(ScanProblem.Unsupported(UnsupportedReason.NotVietQr)))
        compose.onNodeWithText("Khôn chưa hỗ trợ mã này").assertIsDisplayed()
        compose.onNodeWithText("Đây là mã thanh toán của hệ thống khác", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Mã QR bị hỏng").assertDoesNotExist()
    }

    @Test
    fun imageProblemsHaveTheirOwnTitles() {
        show(problem(ScanProblem.NoCodeInImage))
        compose.onNodeWithText("Không thấy mã QR trong ảnh").assertIsDisplayed()
    }

    @Test
    fun anUnreadableImageSaysSo() {
        show(problem(ScanProblem.ImageUnreadable))
        compose.onNodeWithText("Không đọc được ảnh").assertIsDisplayed()
    }

    @Test
    fun readingAnImageShowsProgress() {
        show(ScanState(ScanPhase.ReadingImage))
        compose.onNodeWithText("Đang đọc ảnh…").assertIsDisplayed()
    }

    @Test
    fun severalCodesInAnImageListEachOneAndLetTheUserPick() {
        val other = payment.copy(bankBin = "970436", accountNumber = "9999888877", amountVnd = null)
        show(ScanState(ScanPhase.Choosing(listOf(payment, other))))
        compose.onNodeWithText("Ảnh có nhiều mã QR").assertIsDisplayed()
        compose.onNodeWithText("0123456789").assertIsDisplayed()
        compose.onNodeWithText("9999888877").assertIsDisplayed()
        compose.onNodeWithText("9999888877").performClick()
        assertEquals(listOf(ScanIntent.Choose(1)), intents)
    }

    @Test
    fun aChoiceCanBeAbandonedToScanAgain() {
        show(ScanState(ScanPhase.Choosing(listOf(payment, payment.copy(accountNumber = "5555555555")))))
        compose.onNodeWithText("Quét lại").performClick()
        assertEquals(listOf(ScanIntent.Dismiss), intents)
    }

    @Test
    fun severalCodesInTheFrameShowAReminderToPutOnlyOneInTheFrame() {
        show(ScanState(crowded = true))
        compose.onNodeWithText("Có nhiều mã QR trong khung. Hãy đưa chỉ một mã vào khung.").assertIsDisplayed()
    }

    @Test
    fun theReminderIsHiddenWhenTheFrameIsNotCrowded() {
        show(ScanState(crowded = false))
        compose.onNodeWithText("Có nhiều mã QR trong khung", substring = true).assertDoesNotExist()
    }
}
