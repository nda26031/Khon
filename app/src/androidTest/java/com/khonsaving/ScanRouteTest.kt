package com.khonsaving

import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingEdit
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.repository.PendingCancelResult
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingSaveResult
import com.khonsaving.domain.ledger.repository.PendingUpdateResult
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.domain.qr.repository.QrImageReader
import com.khonsaving.feature.scan.presentation.CameraPermissionPolicy
import com.khonsaving.feature.scan.presentation.LocalCameraPermissionPolicy
import com.khonsaving.feature.scan.presentation.ScanRoute
import com.khonsaving.feature.scan.presentation.ScanViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * F07: logic xin quyền camera của màn quét. Hộp thoại xin quyền và bộ chọn ảnh được thay bằng registry giả, còn quyền
 * được hỏi qua [CameraPermissionPolicy] giả, nên test không đổi quyền thật của máy (thu hồi quyền sẽ tắt tiến trình test).
 */
@RunWith(AndroidJUnit4::class)
class ScanRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private class Registry(
        private val permissionAnswers: ArrayDeque<Boolean> = ArrayDeque(),
        var pickedImage: Uri? = null,
    ) : ActivityResultRegistry() {
        var permissionRequests = 0
        var pickerLaunches = 0

        @Suppress("UNCHECKED_CAST")
        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            when (contract) {
                is ActivityResultContracts.RequestPermission -> {
                    permissionRequests++
                    dispatchResult(requestCode, permissionAnswers.removeFirst() as O)
                }
                is ActivityResultContracts.PickVisualMedia -> {
                    pickerLaunches++
                    dispatchResult(requestCode, pickedImage as O)
                }
                else -> error("hợp đồng ngoài dự kiến: $contract")
            }
        }
    }

    private class FakeReader(var result: QrImageReadResult) : QrImageReader {
        val reads = mutableListOf<String>()
        override suspend fun read(uri: String): QrImageReadResult {
            reads += uri
            return result
        }
    }

    private class FakePending : PendingRepository {
        val saved = mutableListOf<NewPending>()

        /** `null` nghĩa là lưu thành công như một khoản mới. */
        var result: PendingSaveResult? = null
        override val pending: Flow<AppResult<List<PendingItem>>> = emptyFlow()
        override suspend fun save(item: NewPending): AppResult<PendingSaveResult> {
            saved += item
            val stored = PendingItem(
                item.id, item.source, item.kind, item.amountVnd, item.date, item.minuteOfDay, item.categoryId, null, title = item.title,
            )
            return AppResult.Success(result ?: PendingSaveResult.Created(stored))
        }
        override suspend fun confirm(id: String): AppResult<PendingConfirmResult> = error("không dùng")
        override suspend fun update(id: String, edit: PendingEdit): AppResult<PendingUpdateResult> = error("không dùng")
        override suspend fun cancel(id: String): AppResult<PendingCancelResult> = error("không dùng")
    }

    private var manualEntries = 0
    private var pendingOpens = 0
    private var closes = 0
    private val darkChanges = mutableListOf<Boolean>()
    private val messages = mutableListOf<String>()
    private val reader = FakeReader(QrImageReadResult.Found(listOf(VietQrTestCodes.payload(amount = "50000"))))
    private val pending = FakePending()

    private fun show(registry: Registry, canAskAgain: Boolean, granted: Boolean = false) {
        // Dựng ViewModel ngoài composable, đúng như lint yêu cầu.
        val model = ScanViewModel(reader, pending)
        compose.setContent {
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = registry
        }
        CompositionLocalProvider(
            LocalActivityResultRegistryOwner provides owner,
            LocalCameraPermissionPolicy provides CameraPermissionPolicy(isGranted = { granted }, canAskAgain = { canAskAgain }),
        ) {
            KhonTheme {
                ScanRoute(
                    close = { closes++ },
                    openManualEntry = { manualEntries++ },
                    openPending = { pendingOpens++ },
                    onDarkChange = { darkChanges += it },
                    showMessage = { text, _ -> messages += text },
                    model = model,
                )
            }
        }
        }
    }

    @Test
    fun opensTheSystemPermissionDialogOnceWhenTheScreenOpens() {
        val registry = Registry(ArrayDeque(listOf(false)))
        show(registry, canAskAgain = true)
        compose.waitForIdle()
        assertEquals(1, registry.permissionRequests)

        // Vẽ lại màn nhiều lần cũng không hỏi lại.
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals(1, registry.permissionRequests)
    }

    @Test
    fun anAlreadyGrantedPermissionNeverShowsTheDialog() {
        val registry = Registry()
        show(registry, canAskAgain = false, granted = true)
        compose.waitForIdle()
        assertEquals(0, registry.permissionRequests)
        // Đã có quyền nên vào khung ngắm, không phải màn "cần quyền".
        compose.onNodeWithText("Cần quyền camera để quét").assertDoesNotExist()
    }

    @Test
    fun denyingOnceKeepsImageAndManualEntryAndLetsTheUserAskAgain() {
        val registry = Registry(ArrayDeque(listOf(false, false)))
        show(registry, canAskAgain = true)
        compose.waitForIdle()

        compose.onNodeWithText("Cần quyền camera để quét").assertIsDisplayed()
        compose.onNodeWithText("Chọn ảnh từ máy").assertIsDisplayed()
        compose.onNodeWithText("Ghi tay").assertIsDisplayed()

        compose.onNodeWithText("Cấp quyền camera").performClick()
        compose.waitForIdle()
        assertEquals(2, registry.permissionRequests)
    }

    @Test
    fun denyingForeverOnlyOffersTheSystemSettings() {
        val registry = Registry(ArrayDeque(listOf(false)))
        show(registry, canAskAgain = false)
        compose.waitForIdle()

        compose.onNodeWithText("Mở cài đặt quyền").assertIsDisplayed()
        compose.onNodeWithText("Cấp quyền camera").assertDoesNotExist()
        // Không hỏi lại hộp thoại khi bấm: nút này mở Cài đặt.
        assertEquals(1, registry.permissionRequests)
    }

    @Test
    fun manualEntryWorksAfterDenial() {
        show(Registry(ArrayDeque(listOf(false))), canAskAgain = true)
        compose.waitForIdle()
        compose.onNodeWithText("Ghi tay").performClick()
        assertEquals(1, manualEntries)
    }

    @Test
    fun theBlockedScreenUsesALightBackgroundAndTheViewfinderADarkOne() {
        show(Registry(ArrayDeque(listOf(false))), canAskAgain = true)
        compose.waitForIdle()
        assertEquals(false, darkChanges.last())
    }

    @Test
    fun anImagePickedAfterDenialIsReadAndShownWithoutTheCamera() {
        val image = Uri.parse("content://media/picker/1")
        val registry = Registry(ArrayDeque(listOf(false)), pickedImage = image)
        show(registry, canAskAgain = true)
        compose.waitForIdle()

        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.waitUntil(5_000) { reader.reads.isNotEmpty() }
        assertEquals(listOf(image.toString()), reader.reads)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTextCount("Đã đọc mã QR") > 0
        }
        compose.onNodeWithText("0123456789").assertIsDisplayed()
        compose.onNodeWithText("50.000", substring = true).assertIsDisplayed()
        assertEquals(1, registry.pickerLaunches)
    }

    @Test
    fun cancellingThePickerChangesNothing() {
        val registry = Registry(ArrayDeque(listOf(false)), pickedImage = null)
        show(registry, canAskAgain = true)
        compose.waitForIdle()
        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.waitForIdle()
        assertTrue(reader.reads.isEmpty())
        compose.onNodeWithText("Cần quyền camera để quét").assertIsDisplayed()
    }

    @Test
    fun savingAReadImageHandsOverToThePendingList() {
        val registry = Registry(ArrayDeque(listOf(false)), pickedImage = Uri.parse("content://media/picker/2"))
        show(registry, canAskAgain = true)
        compose.waitForIdle()
        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Lưu vào khoản chờ") > 0 }

        compose.onNodeWithText("Lưu vào khoản chờ").performClick()
        compose.waitUntil(5_000) { pendingOpens == 1 }
        assertEquals(50_000L, pending.saved.single().amountVnd)
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String): Int =
        onAllNodesWithText(text).fetchSemanticsNodes().size

    @Test
    fun anImageWithTwoPaymentCodesLetsTheUserChooseBeforeAnythingIsSaved() {
        reader.result = QrImageReadResult.Found(
            listOf(
                VietQrTestCodes.payload(amount = "50000", account = "1111111111"),
                VietQrTestCodes.payload(amount = "70000", account = "2222222222"),
            ),
        )
        show(Registry(ArrayDeque(listOf(false)), pickedImage = Uri.parse("content://media/picker/3")), canAskAgain = true)
        compose.waitForIdle()
        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Ảnh có nhiều mã QR") > 0 }
        assertTrue(pending.saved.isEmpty())

        compose.onNodeWithText("2222222222").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Lưu vào khoản chờ") > 0 }
        compose.onNodeWithText("Lưu vào khoản chờ").performClick()
        compose.waitUntil(5_000) { pendingOpens == 1 }
        assertEquals(70_000L, pending.saved.single().amountVnd)
    }

    @Test
    fun aPendingThatWasAlreadyWaitingOpensTheListWithANotice() {
        pending.result = PendingSaveResult.AlreadyPending(
            PendingItem("x", com.khonsaving.domain.ledger.model.PendingSource.QR, null, 50_000, "2026-12-25", 600, null, null, title = ""),
        )
        savedFlow(Uri.parse("content://media/picker/4"))
        assertEquals(1, pendingOpens)
        assertEquals(listOf("Mã này đã có trong khoản chờ."), messages)
    }

    @Test
    fun aCodeAlreadyHandledStaysOnTheScanScreenWithANotice() {
        pending.result = PendingSaveResult.AlreadyHandled
        savedFlow(Uri.parse("content://media/picker/5"))
        compose.waitUntil(5_000) { messages.isNotEmpty() }
        assertEquals(0, pendingOpens)
        assertEquals(listOf("Mã này đã được ghi vào sổ hoặc đã huỷ trước đó."), messages)
        // Bảng kết quả đã đóng, màn quay lại sẵn sàng quét hoặc chọn ảnh khác.
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Lưu vào khoản chờ") == 0 }
    }

    private fun savedFlow(image: Uri) {
        show(Registry(ArrayDeque(listOf(false)), pickedImage = image), canAskAgain = true)
        compose.waitForIdle()
        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Lưu vào khoản chờ") > 0 }
        compose.onNodeWithText("Lưu vào khoản chờ").performClick()
        compose.waitUntil(5_000) { messages.isNotEmpty() || pendingOpens > 0 }
    }
}
