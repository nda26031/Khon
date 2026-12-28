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
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.data.qr.InMemoryQrPaymentSession
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.domain.qr.repository.QrImageReader
import com.khonsaving.feature.scan.presentation.CameraPermissionPolicy
import com.khonsaving.feature.scan.presentation.LocalCameraPermissionPolicy
import com.khonsaving.feature.scan.presentation.ScanRoute
import com.khonsaving.feature.scan.presentation.ScanViewModel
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

    private var manualEntries = 0
    private val opened = mutableListOf<String>()
    private var closes = 0
    private val darkChanges = mutableListOf<Boolean>()
    private val reader = FakeReader(QrImageReadResult.Found(listOf(VietQrTestCodes.payload(amount = "50000"))))
    private val session = InMemoryQrPaymentSession()

    private fun show(registry: Registry, canAskAgain: Boolean, granted: Boolean = false) {
        // Dựng ViewModel ngoài composable, đúng như lint yêu cầu.
        val model = ScanViewModel(reader, session)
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
                    openPayment = { opened += it },
                    onDarkChange = { darkChanges += it },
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
    fun anImagePickedAfterDenialIsReadAndOpensThePaymentScreenWithoutTheCamera() {
        val image = Uri.parse("content://media/picker/1")
        val registry = Registry(ArrayDeque(listOf(false)), pickedImage = image)
        show(registry, canAskAgain = true)
        compose.waitForIdle()

        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.waitUntil(5_000) { reader.reads.isNotEmpty() }
        assertEquals(listOf(image.toString()), reader.reads)
        compose.waitUntil(5_000) { opened.isNotEmpty() }
        // Phiên giữ đúng mã vừa đọc; số tài khoản chỉ nằm trong bộ nhớ của phiên.
        val payment = session.get(opened.single())!!
        assertEquals("0123456789", payment.accountNumber)
        assertEquals(50_000L, payment.amountVnd)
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

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String): Int =
        onAllNodesWithText(text).fetchSemanticsNodes().size

    @Test
    fun anImageWithTwoPaymentCodesLetsTheUserChooseBeforeAnythingOpens() {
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
        assertTrue(opened.isEmpty())

        compose.onNodeWithText("2222222222").performClick()
        compose.waitUntil(5_000) { opened.isNotEmpty() }
        assertEquals(70_000L, session.get(opened.single())!!.amountVnd)
    }

    @Test
    fun aDamagedImageShowsTheProblemSheetAndOpensNothing() {
        reader.result = QrImageReadResult.Found(listOf(VietQrTestCodes.tampered(VietQrTestCodes.payload())))
        show(Registry(ArrayDeque(listOf(false)), pickedImage = Uri.parse("content://media/picker/4")), canAskAgain = true)
        compose.waitForIdle()
        compose.onNodeWithText("Chọn ảnh từ máy").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Mã QR bị hỏng") > 0 }
        assertTrue(opened.isEmpty())
    }
}
