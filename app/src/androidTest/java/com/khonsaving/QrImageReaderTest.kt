package com.khonsaving

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.result.fold
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.PendingRepositoryImpl
import com.khonsaving.data.qr.MlKitQrImageReader
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.feature.scan.presentation.ScanEffect
import com.khonsaving.feature.scan.presentation.ScanIntent
import com.khonsaving.feature.scan.presentation.ScanPhase
import com.khonsaving.feature.scan.presentation.ScanViewModel
import androidx.room.Room
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Đọc ảnh bằng ML Kit thật (không giả), với ảnh QR sinh bằng ZXing từ mã VietQR giả. */
@RunWith(AndroidJUnit4::class)
class QrImageReaderTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val reader by lazy { MlKitQrImageReader(context) }
    private lateinit var database: LedgerDatabase

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
    }

    @After
    fun close() = database.close()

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
    fun anImageWithTwoPaymentCodesIsNeverSavedWithoutTheUsersChoice() = runBlocking {
        val repository = PendingRepositoryImpl(database) { System.currentTimeMillis() }
        val model = ScanViewModel(reader, repository)
        val first = VietQrTestCodes.payload(amount = "80000", account = "1111111111")
        val second = VietQrTestCodes.payload(amount = "50000", account = "2222222222")
        model.onIntent(ScanIntent.ImagePicked(VietQrTestCodes.write(sideBySide(first, second), "qr-two-e2e.png")))
        val choosing = withTimeout(10_000) { model.state.first { it.phase is ScanPhase.Choosing } }.phase as ScanPhase.Choosing
        assertEquals(setOf("1111111111", "2222222222"), choosing.choices.map { it.accountNumber }.toSet())
        assertTrue(repository.pending.first().ok().isEmpty())

        val index = choosing.choices.indexOfFirst { it.accountNumber == "2222222222" }
        model.onIntent(ScanIntent.Choose(index))
        model.onIntent(ScanIntent.Save)
        withTimeout(5_000) { model.effect.first() }
        assertEquals(50_000L, repository.pending.first().ok().single().amountVnd)
    }

    @Test
    fun anImagePickedFromTheGalleryBecomesOnePendingItemEvenIfSavedTwice() = runBlocking {
        val repository = PendingRepositoryImpl(database) { System.currentTimeMillis() }
        val model = ScanViewModel(reader, repository)
        val uri = VietQrTestCodes.write(
            VietQrTestCodes.qrBitmap(VietQrTestCodes.payload(amount = "80000", name = "NGUYEN VAN A")),
            "qr-e2e.png",
        )

        model.onIntent(ScanIntent.ImagePicked(uri))
        withTimeout(10_000) { model.state.first { it.phase is ScanPhase.Detected } }

        model.onIntent(ScanIntent.Save)
        assertEquals(ScanEffect.OpenPending(alreadyWaiting = false), withTimeout(5_000) { model.effect.first() })
        // Bấm lưu lần nữa với cùng mã: cùng ID dành sẵn nên không thêm khoản.
        model.onIntent(ScanIntent.Save)
        assertEquals(ScanEffect.OpenPending(alreadyWaiting = true), withTimeout(5_000) { model.effect.first() })

        val items = repository.pending.first().ok()
        val item = items.single()
        assertEquals(PendingSource.QR, item.source)
        assertEquals(80_000L, item.amountVnd)
        assertEquals("NGUYEN VAN A", item.title)
        assertNull(item.categoryId)
        // Khoản mới chưa chọn danh mục nên chưa ghi được vào sổ, đúng như dữ liệu quét thiếu.
        assertTrue(item.categoryName == null)
    }
}
