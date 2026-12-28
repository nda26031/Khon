package com.khonsaving

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingEdit
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.repository.PendingCancelResult
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingSaveResult
import com.khonsaving.domain.ledger.repository.PendingUpdateResult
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** F07: mỗi lượt quét một kết quả, báo đúng loại lỗi, và lưu thành khoản chờ chỉ với những gì mã có. */
@RunWith(AndroidJUnit4::class)
class ScanViewModelTest {
    private class FakeReader(var result: QrImageReadResult = QrImageReadResult.NoCode) : QrImageReader {
        val reads = mutableListOf<String>()
        override suspend fun read(uri: String): QrImageReadResult {
            reads += uri
            return result
        }
    }

    private class FakePending : PendingRepository {
        val saved = mutableListOf<NewPending>()
        var gate: CompletableDeferred<Unit>? = null
        /** `null` nghĩa là lưu thành công như một khoản mới. */
        var result: AppResult<PendingSaveResult>? = null
        override val pending: Flow<AppResult<List<PendingItem>>> = emptyFlow()
        override suspend fun save(item: NewPending): AppResult<PendingSaveResult> {
            saved += item
            gate?.await()
            return result ?: AppResult.Success(
                PendingSaveResult.Created(
                    PendingItem(
                        item.id, item.source, item.kind, item.amountVnd, item.date, item.minuteOfDay,
                        item.categoryId, null, title = item.title,
                    ),
                ),
            )
        }
        override suspend fun confirm(id: String): AppResult<PendingConfirmResult> = error("không dùng")
        override suspend fun update(id: String, edit: PendingEdit): AppResult<PendingUpdateResult> = error("không dùng")
        override suspend fun cancel(id: String): AppResult<PendingCancelResult> = error("không dùng")
    }

    private val reader = FakeReader()
    private val pending = FakePending()
    private fun model() = ScanViewModel(reader, pending)

    private suspend fun ScanViewModel.await(predicate: (ScanState) -> Boolean): ScanState =
        withTimeout(5_000) { state.first(predicate) }

    private fun ScanViewModel.detected() = (state.value.phase as ScanPhase.Detected).result

    @Test
    fun aValidCodeIsReadOnceAndLaterFramesAreIgnored() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload(amount = "80000"))))
        val first = model.detected()
        assertEquals("0123456789", first.payment.accountNumber)
        assertEquals(80_000L, first.payment.amountVnd)

        // Camera còn gửi thêm khung hình khác trước khi giao diện kịp dừng: bị bỏ qua.
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload(amount = "99000"))))
        assertEquals(first, model.detected())
    }

    @Test
    fun aTamperedCodeIsReportedAsDamagedAndNothingIsSaved() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.tampered(VietQrTestCodes.payload()))))
        assertEquals(ScanPhase.Problem(ScanProblem.Damaged(DamagedReason.Checksum)), model.state.value.phase)
        assertTrue(pending.saved.isEmpty())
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
    fun dismissReturnsToScanningAndAcceptsANewCode() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf("hello")))
        model.onIntent(ScanIntent.Dismiss)
        assertEquals(ScanPhase.Scanning, model.state.value.phase)

        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload())))
        assertTrue(model.state.value.phase is ScanPhase.Detected)
    }

    @Test
    fun anImageWithACodeGoesThroughTheSameParser() = runBlocking {
        reader.result = QrImageReadResult.Found(listOf(VietQrTestCodes.payload(amount = "50000")))
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        model.await { it.phase is ScanPhase.Detected }
        assertEquals(50_000L, model.detected().payment.amountVnd)
        assertEquals(listOf("content://image/1"), reader.reads)
    }

    @Test
    fun anImageWithoutACodeOrWithABrokenFileHasItsOwnMessage() = runBlocking<Unit> {
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        model.await { it.phase == ScanPhase.Problem(ScanProblem.NoCodeInImage) }

        reader.result = QrImageReadResult.Unreadable
        model.onIntent(ScanIntent.ImagePicked("content://image/2"))
        model.await { it.phase == ScanPhase.Problem(ScanProblem.ImageUnreadable) }
    }

    @Test
    fun pickingAnImageIsIgnoredOnceACodeIsAlreadyRead() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload())))
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        assertTrue(model.state.value.phase is ScanPhase.Detected)
        assertTrue(reader.reads.isEmpty())
    }

    @Test
    fun saveCreatesAQrPendingWithOnlyWhatTheCodeHas() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload(amount = "80000", name = "NGUYEN VAN A"))))
        val detected = model.detected()

        model.onIntent(ScanIntent.Save)
        assertEquals(ScanEffect.OpenPending(alreadyWaiting = false), withTimeout(5_000) { model.effect.first() })

        val saved = pending.saved.single()
        assertEquals(detected.pendingId, saved.id)
        assertEquals(PendingSource.QR, saved.source)
        assertEquals(EntryKind.EXPENSE, saved.kind)
        assertEquals(80_000L, saved.amountVnd)
        assertEquals("NGUYEN VAN A", saved.title)
        // Danh mục để người dùng chọn lúc xác nhận; số tài khoản không được lưu trong khoản chờ.
        assertNull(saved.categoryId)
        assertNotNull(saved.date)
        assertNotNull(saved.minuteOfDay)
    }

    @Test
    fun aCodeWithoutAmountOrNameSavesNoAmountAndFallsBackToTheNote() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload(amount = null, name = null, note = "ck tien nha", initiation = "11"))))
        model.onIntent(ScanIntent.Save)
        withTimeout(5_000) { model.effect.first() }
        val saved = pending.saved.single()
        assertNull(saved.amountVnd)
        assertEquals("ck tien nha", saved.title)
    }

    @Test
    fun aCodeWithNeitherNameNorNoteSavesAnEmptyTitleInsteadOfInventingOne() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload(name = null, note = null))))
        model.onIntent(ScanIntent.Save)
        withTimeout(5_000) { model.effect.first() }
        assertEquals("", pending.saved.single().title)
    }

    @Test
    fun savingTwiceWhileTheFirstIsRunningWritesOnce() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        pending.gate = gate
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload())))

        model.onIntent(ScanIntent.Save)
        model.onIntent(ScanIntent.Save)
        model.await { it.saving }
        // Đóng bảng khi đang lưu cũng bị chặn, để không bỏ dở giữa chừng.
        model.onIntent(ScanIntent.Dismiss)
        assertTrue(model.state.value.phase is ScanPhase.Detected)

        gate.complete(Unit)
        withTimeout(5_000) { model.effect.first() }
        assertEquals(1, pending.saved.size)
    }

    @Test
    fun aFailedSaveKeepsTheResultAndCanBeRetried() = runBlocking {
        pending.result = AppResult.Failure(AppError.Storage(RuntimeException("disk")))
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload())))
        model.onIntent(ScanIntent.Save)

        val failed = model.await { !it.saving && it.saveError != null }
        assertTrue(failed.phase is ScanPhase.Detected)
        assertNull(withTimeoutOrNull(300) { model.effect.first() })

        pending.result = null
        model.onIntent(ScanIntent.Save)
        assertEquals(ScanEffect.OpenPending(alreadyWaiting = false), withTimeout(5_000) { model.effect.first() })
        // Cùng một ID dành sẵn cho cả hai lần lưu, nên lưu lại không tạo hai khoản.
        assertEquals(1, pending.saved.map { it.id }.toSet().size)
    }

    private val first = VietQrTestCodes.payload(amount = "80000", note = "Mon A", name = "NGUOI A", account = "1111111111")
    private val second = VietQrTestCodes.payload(amount = "50000", note = "Mon B", name = "NGUOI B", account = "2222222222")

    @Test
    fun twoValidCodesInTheFrameAskForOneAndKeepScanning() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first, second)))
        assertEquals(ScanPhase.Scanning, model.state.value.phase)
        assertTrue(model.state.value.crowded)
    }

    @Test
    fun theReminderClearsWhenTheFrameHasOneCodeOrNone() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first, second)))
        model.onIntent(ScanIntent.CodesSeen(emptyList()))
        assertTrue(!model.state.value.crowded)

        model.onIntent(ScanIntent.CodesSeen(listOf(first, second)))
        model.onIntent(ScanIntent.CodesSeen(listOf(second)))
        assertTrue(!model.state.value.crowded)
        assertEquals("2222222222", model.detected().payment.accountNumber)
    }

    @Test
    fun emptyFramesChangeNothing() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(emptyList()))
        assertEquals(ScanState(), model.state.value)
    }

    @Test
    fun oneValidPaymentCodeNextToAProductCodeIsUsed() {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf("8934673123456", first)))
        assertEquals("1111111111", model.detected().payment.accountNumber)
    }

    @Test
    fun anImageWithTwoValidCodesAsksTheUserToChooseAndSavesNothingUntilThen() = runBlocking<Unit> {
        reader.result = QrImageReadResult.Found(listOf(first, second))
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        val choosing = model.await { it.phase is ScanPhase.Choosing }.phase as ScanPhase.Choosing
        assertEquals(listOf("1111111111", "2222222222"), choosing.choices.map { it.accountNumber })
        assertTrue(pending.saved.isEmpty())

        model.onIntent(ScanIntent.Choose(1))
        assertEquals("2222222222", model.detected().payment.accountNumber)
        assertEquals(50_000L, model.detected().payment.amountVnd)
    }

    @Test
    fun anImageWithOneValidCodeAndAnotherCodeUsesTheValidOne() = runBlocking<Unit> {
        reader.result = QrImageReadResult.Found(listOf("https://example.com/promo", first))
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        model.await { it.phase is ScanPhase.Detected }
        assertEquals("1111111111", model.detected().payment.accountNumber)
    }

    @Test
    fun dismissingTheChoiceGoesBackToScanning() = runBlocking<Unit> {
        reader.result = QrImageReadResult.Found(listOf(first, second))
        val model = model()
        model.onIntent(ScanIntent.ImagePicked("content://image/1"))
        model.await { it.phase is ScanPhase.Choosing }
        model.onIntent(ScanIntent.Dismiss)
        assertEquals(ScanPhase.Scanning, model.state.value.phase)
    }

    @Test
    fun aChoiceOutsideTheListOrOutsideTheChoosingStepIsIgnored() = runBlocking<Unit> {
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
    fun aKnownPendingOpensTheListAndSaysItWasAlreadyThere() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first)))
        val id = model.detected().pendingId
        pending.result = AppResult.Success(
            PendingSaveResult.AlreadyPending(
                PendingItem(id, PendingSource.QR, EntryKind.EXPENSE, 80_000, "2026-12-25", 600, null, null, title = "NGUOI A"),
            ),
        )
        model.onIntent(ScanIntent.Save)
        assertEquals(ScanEffect.OpenPending(alreadyWaiting = true), withTimeout(5_000) { model.effect.first() })
    }

    @Test
    fun aCodeAlreadyPostedOrCancelledDoesNotOpenThePendingList() = runBlocking {
        val model = model()
        model.onIntent(ScanIntent.CodesSeen(listOf(first)))
        pending.result = AppResult.Success(PendingSaveResult.AlreadyHandled)
        model.onIntent(ScanIntent.Save)

        assertEquals(ScanEffect.AlreadyHandled, withTimeout(5_000) { model.effect.first() })
        // Quay lại quét thay vì giả vờ như có khoản mới trong danh sách chờ.
        val state = model.await { !it.saving }
        assertEquals(ScanPhase.Scanning, state.phase)
    }
}
