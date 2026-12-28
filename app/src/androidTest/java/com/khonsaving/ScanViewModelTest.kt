package com.khonsaving

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.data.qr.InMemoryQrPaymentSession
import com.khonsaving.domain.qr.model.DamagedReason
import com.khonsaving.domain.qr.model.UnsupportedReason
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.domain.qr.repository.QrImageReader
import com.khonsaving.feature.scan.presentation.ScanEffect
import com.khonsaving.feature.scan.presentation.ScanIntent
import com.khonsaving.feature.scan.presentation.ScanPhase
import com.khonsaving.feature.scan.presentation.ScanProblem
import com.khonsaving.feature.scan.presentation.ScanState
import com.khonsaving.feature.scan.presentation.ScanViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * F07 và F08: mỗi lượt quét một kết quả, báo đúng loại lỗi, và mã VietQR hợp lệ được giữ trong phiên bộ nhớ
 * rồi mở màn Thanh toán QR; ở bước quét chưa có khoản chờ nào được lưu.
 */
@RunWith(AndroidJUnit4::class)
class ScanViewModelTest {
    private class FakeReader(var result: QrImageReadResult = QrImageReadResult.NoCode) : QrImageReader {
        val reads = mutableListOf<String>()
        override suspend fun read(uri: String): QrImageReadResult {
            reads += uri
            return result
        }
    }

    private val reader = FakeReader()
    private val session = InMemoryQrPaymentSession()
    private fun model() = ScanViewModel(reader, session)

    private suspend fun ScanViewModel.await(predicate: (ScanState) -> Boolean): ScanState =
        withTimeout(5_000) { state.first(predicate) }

    /** ID phiên của lần mở màn Thanh toán kế tiếp. */
    private suspend fun ScanViewModel.openedSession(): String =
        (withTimeout(5_000) { effect.first() } as ScanEffect.OpenPayment).sessionId

    private suspend fun ScanViewModel.noEffect(): Boolean = withTimeoutOrNull(400) { effect.first() } == null

    private val first = VietQrTestCodes.payload(amount = "80000", note = "Mon A", name = "NGUOI A", account = "1111111111")
    private val second = VietQrTestCodes.payload(amount = "50000", note = "Mon B", name = "NGUOI B", account = "2222222222")

    @Test
    fun aValidCodeOpensThePaymentScreenWithEveryFieldTheCodeHas() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload(amount = "80000", name = "NGUYEN VAN A", note = "Tien an"))))
        val id = model.openedSession()
        val payment = session.get(id)!!
        assertEquals("0123456789", payment.accountNumber)
        assertEquals(80_000L, payment.amountVnd)
        assertEquals("NGUYEN VAN A", payment.declaredName)
        assertEquals("Tien an", payment.note)
        assertEquals(ScanPhase.Opening, model.state.value.phase)
    }

    @Test
    fun laterFramesOfTheSameCodeDoNotOpenASecondPaymentScreen() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first)))
        val id = model.openedSession()

        // Camera còn gửi thêm khung hình trước khi giao diện kịp dừng: bị bỏ qua.
        model.onIntent(ScanIntent.CodesSeen(listOf(second)))
        model.onIntent(ScanIntent.CodesSeen(listOf(first)))
        assertTrue(model.noEffect())
        assertEquals("1111111111", session.get(id)!!.accountNumber)
    }

    @Test
    fun comingBackToTheScanScreenAllowsTheNextCodeAndReplacesTheOldSession() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first)))
        val oldId = model.openedSession()

        model.onIntent(ScanIntent.Resume)
        assertEquals(ScanPhase.Scanning, model.state.value.phase)

        model.onIntent(ScanIntent.CodesSeen(listOf(second)))
        val newId = model.openedSession()
        assertNotEquals(oldId, newId)
        assertEquals("2222222222", session.get(newId)!!.accountNumber)
        assertNull(session.get(oldId))
    }

    @Test
    fun resumeWhileScanningChangesNothing() {
        val model = model()
        model.onIntent(ScanIntent.Resume)
        assertEquals(ScanState(), model.state.value)
    }

    @Test
    fun aTamperedCodeIsReportedAsDamagedAndNoPaymentScreenOpens() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.tampered(VietQrTestCodes.payload()))))
        assertEquals(ScanPhase.Problem(ScanProblem.Damaged(DamagedReason.Checksum)), model.state.value.phase)
        assertTrue(model.noEffect())
    }

    @Test
    fun aCodeFromAnotherSystemIsReportedAsUnsupported() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf("https://example.com/pay?id=1")))
        assertEquals(ScanPhase.Problem(ScanProblem.Unsupported(UnsupportedReason.NotPaymentCode)), model.state.value.phase)
        model.onIntent(ScanIntent.Dismiss)
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload(service = "QRIBFTTC"))))
        assertEquals(ScanPhase.Problem(ScanProblem.Unsupported(UnsupportedReason.CardTransfer)), model.state.value.phase)
    }

    @Test
    fun dismissReturnsToScanningAndAcceptsANewCode() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf("hello")))
        model.onIntent(ScanIntent.Dismiss)
        assertEquals(ScanPhase.Scanning, model.state.value.phase)

        model.onIntent(ScanIntent.CodesSeen(listOf(first)))
        assertEquals("1111111111", session.get(model.openedSession())!!.accountNumber)
    }

    @Test
    fun dismissIsIgnoredWhileScanningOrOpening() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.Dismiss)
        assertEquals(ScanPhase.Scanning, model.state.value.phase)
        model.onIntent(ScanIntent.CodesSeen(listOf(first)))
        model.openedSession()
        model.onIntent(ScanIntent.Dismiss)
        assertEquals(ScanPhase.Opening, model.state.value.phase)
    }

    @Test
    fun twoValidCodesInTheFrameAskForOneAndKeepScanning() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first, second)))
        assertEquals(ScanPhase.Scanning, model.state.value.phase)
        assertTrue(model.state.value.crowded)
        assertTrue(model.noEffect())
    }

    @Test
    fun theReminderClearsWhenTheFrameHasOneCodeOrNone() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first, second)))
        model.onIntent(ScanIntent.CodesSeen(emptyList()))
        assertTrue(!model.state.value.crowded)

        model.onIntent(ScanIntent.CodesSeen(listOf(first, second)))
        model.onIntent(ScanIntent.CodesSeen(listOf(second)))
        assertTrue(!model.state.value.crowded)
        assertEquals("2222222222", session.get(model.openedSession())!!.accountNumber)
    }

    @Test
    fun emptyFramesChangeNothing() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(emptyList()))
        assertEquals(ScanState(), model.state.value)
    }

    @Test
    fun oneValidPaymentCodeNextToAProductCodeIsUsed() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf("8934673123456", first)))
        assertEquals("1111111111", session.get(model.openedSession())!!.accountNumber)
    }

    @Test
    fun anImageWithOneValidCodeOpensThePaymentScreen() = runBlocking {
        reader.result = QrImageReadResult.Found(listOf(VietQrTestCodes.payload(amount = "50000")))
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        assertEquals(50_000L, session.get(model.openedSession())!!.amountVnd)
        assertEquals(listOf("content://image/1"), reader.reads)
    }

    @Test
    fun anImageWithoutACodeOrThatCannotBeReadSaysSoAndKeepsTheWayOut() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        assertEquals(ScanPhase.Problem(ScanProblem.NoCodeInImage), model.await { it.phase is ScanPhase.Problem }.phase)

        reader.result = QrImageReadResult.Unreadable
        model.onIntent(ScanIntent.ImagePicked("content://image/2"))
        assertEquals(ScanPhase.Problem(ScanProblem.ImageUnreadable), model.await { it.phase == ScanPhase.Problem(ScanProblem.ImageUnreadable) }.phase)
    }

    @Test
    fun anImageWithTwoValidCodesAsksTheUserToChooseBeforeOpeningAnything() = runBlocking {
        reader.result = QrImageReadResult.Found(listOf(first, second))
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        val choosing = model.await { it.phase is ScanPhase.Choosing }.phase as ScanPhase.Choosing
        assertEquals(listOf("1111111111", "2222222222"), choosing.choices.map { it.accountNumber })
        assertTrue(model.noEffect())

        model.onIntent(ScanIntent.Choose(1))
        val payment = session.get(model.openedSession())!!
        assertEquals("2222222222", payment.accountNumber)
        assertEquals(50_000L, payment.amountVnd)
    }

    @Test
    fun anImageWithOneValidCodeAndAnotherCodeUsesTheValidOne() = runBlocking {
        reader.result = QrImageReadResult.Found(listOf("https://example.com/promo", first))
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        assertEquals("1111111111", session.get(model.openedSession())!!.accountNumber)
    }

    @Test
    fun dismissingTheChoiceGoesBackToScanning() = runBlocking {
        reader.result = QrImageReadResult.Found(listOf(first, second))
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        model.await { it.phase is ScanPhase.Choosing }
        model.onIntent(ScanIntent.Dismiss)
        assertEquals(ScanPhase.Scanning, model.state.value.phase)
    }

    @Test
    fun aChoiceOutsideTheListOrOutsideTheChoosingStepIsIgnored() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.Choose(0))
        assertEquals(ScanPhase.Scanning, model.state.value.phase)

        reader.result = QrImageReadResult.Found(listOf(first, second))
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        model.await { it.phase is ScanPhase.Choosing }
        model.onIntent(ScanIntent.Choose(5))
        assertTrue(model.state.value.phase is ScanPhase.Choosing)
    }

    @Test
    fun pickingAnImageIsOnlyAllowedWhileScanningOrOnAProblem() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first)))
        model.openedSession()
        model.onIntent(ScanIntent.ImagePicked("content://image/9"))
        assertTrue(reader.reads.isEmpty())
    }
}
