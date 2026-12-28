package com.khonsaving

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.qr.InMemoryQrPaymentSession
import com.khonsaving.data.qr.MlKitQrImageReader
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.feature.scan.presentation.ScanEffect
import com.khonsaving.feature.scan.presentation.ScanIntent
import com.khonsaving.feature.scan.presentation.ScanPhase
import com.khonsaving.feature.scan.presentation.ScanViewModel
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Đọc ảnh bằng ML Kit thật (không giả), với ảnh QR sinh bằng ZXing từ mã VietQR giả. */
@RunWith(AndroidJUnit4::class)
class QrImageReaderTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val reader by lazy { MlKitQrImageReader(context) }
    @Test
    fun readsTheExactVietQrTextFromAnImage() = runBlocking {
        val raw = VietQrTestCodes.payload()
        val uri = VietQrTestCodes.write(VietQrTestCodes.qrBitmap(raw), "qr-valid.png")
        assertEquals(QrImageReadResult.Found(listOf(raw)), reader.read(uri))
    }

    @Test
    fun readsAHugePhotoAfterDownscalingIt() = runBlocking {
        val raw = VietQrTestCodes.payload()
        val small = VietQrTestCodes.qrBitmap(raw, 400)
        // Ảnh 3200 x 3200 vượt giới hạn 2048 nên bộ đọc phải giảm kích thước khi giải mã.
        val large = Bitmap.createScaledBitmap(small, 3200, 3200, false)
        val uri = VietQrTestCodes.write(large, "qr-large.png")
        assertEquals(QrImageReadResult.Found(listOf(raw)), reader.read(uri))
    }

    @Test
    fun anImageWithoutAnyCodeIsNoCode() = runBlocking {
        val blank = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        assertEquals(QrImageReadResult.NoCode, reader.read(VietQrTestCodes.write(blank, "blank.png")))
    }

    @Test
    fun aFileThatIsNotAnImageIsUnreadable() = runBlocking {
        val file = File(context.cacheDir, "not-an-image.png").apply { writeText("xin chao") }
        assertEquals(QrImageReadResult.Unreadable, reader.read(Uri.fromFile(file).toString()))
    }

    @Test
    fun aMissingFileIsUnreadable() = runBlocking {
        val missing = File(context.cacheDir, "does-not-exist.png")
        assertEquals(QrImageReadResult.Unreadable, reader.read(Uri.fromFile(missing).toString()))
    }

    @Test
    fun readsAnyQrTextAndLeavesJudgingItToTheParser() = runBlocking {
        val uri = VietQrTestCodes.write(VietQrTestCodes.qrBitmap("https://example.com/pay?id=1"), "qr-link.png")
        assertEquals(QrImageReadResult.Found(listOf("https://example.com/pay?id=1")), reader.read(uri))
    }

    /** Ghép hai mã cạnh nhau trên một ảnh trắng, như ảnh chụp hai mã thanh toán trên cùng một mặt bàn. */
    private fun sideBySide(left: String, right: String): Bitmap {
        val a = VietQrTestCodes.qrBitmap(left, 600)
        val b = VietQrTestCodes.qrBitmap(right, 600)
        val sheet = Bitmap.createBitmap(1300, 700, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        val canvas = android.graphics.Canvas(sheet)
        canvas.drawBitmap(a, 20f, 50f, null)
        canvas.drawBitmap(b, 680f, 50f, null)
        return sheet
    }

    @Test
    fun readsEveryCodeInAnImageNotJustTheFirst() = runBlocking {
        val first = VietQrTestCodes.payload(account = "1111111111")
        val second = VietQrTestCodes.payload(account = "2222222222")
        val result = reader.read(VietQrTestCodes.write(sideBySide(first, second), "qr-two.png"))
        assertEquals(setOf(first, second), (result as QrImageReadResult.Found).codes.toSet())
    }

    @Test
    fun anImageWithTwoPaymentCodesIsNeverOpenedWithoutTheUsersChoice() = runBlocking {
        val session = InMemoryQrPaymentSession()
        val model = ScanViewModel(reader, session)
        val first = VietQrTestCodes.payload(amount = "80000", account = "1111111111")
        val second = VietQrTestCodes.payload(amount = "50000", account = "2222222222")
        model.onIntent(ScanIntent.ImagePicked(VietQrTestCodes.write(sideBySide(first, second), "qr-two-e2e.png")))
        val choosing = withTimeout(10_000) { model.state.first { it.phase is ScanPhase.Choosing } }.phase as ScanPhase.Choosing
        assertEquals(setOf("1111111111", "2222222222"), choosing.choices.map { it.accountNumber }.toSet())

        val index = choosing.choices.indexOfFirst { it.accountNumber == "2222222222" }
        model.onIntent(ScanIntent.Choose(index))
        val opened = withTimeout(5_000) { model.effect.first() } as ScanEffect.OpenPayment
        assertEquals(50_000L, session.get(opened.sessionId)!!.amountVnd)
    }

    @Test
    fun anImagePickedFromTheGalleryOpensThePaymentScreenWithTheFieldsOfTheCode() = runBlocking {
        val session = InMemoryQrPaymentSession()
        val model = ScanViewModel(reader, session)
        model.onIntent(ScanIntent.ImagePicked(VietQrTestCodes.write(VietQrTestCodes.qrBitmap(VietQrTestCodes.payload(amount = "80000", name = "NGUYEN VAN A")), "qr-e2e.png")))
        val opened = withTimeout(10_000) { model.effect.first() } as ScanEffect.OpenPayment
        val payment = session.get(opened.sessionId)!!
        assertEquals("0123456789", payment.accountNumber)
        assertEquals(80_000L, payment.amountVnd)
        assertEquals("NGUYEN VAN A", payment.declaredName)
    }
}
