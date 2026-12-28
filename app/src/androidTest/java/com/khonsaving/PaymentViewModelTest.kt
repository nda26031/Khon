package com.khonsaving

import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.data.ledger.repository.PendingRepositoryImpl
import com.khonsaving.data.qr.InMemoryQrPaymentSession
import com.khonsaving.domain.bank.model.PaymentAppSettings
import com.khonsaving.domain.bank.model.PaymentSelection
import com.khonsaving.domain.bank.repository.PaymentAppRepository
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingSaveResult
import com.khonsaving.domain.qr.model.QrParseResult
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.domain.qr.repository.QrImageReader
import com.khonsaving.domain.qr.model.VietQrPayment
import com.khonsaving.domain.qr.usecase.VietQrParser
import com.khonsaving.feature.entry.presentation.EntryError
import com.khonsaving.feature.payment.presentation.PaymentEffect
import com.khonsaving.feature.payment.presentation.PaymentIntent
import com.khonsaving.feature.payment.presentation.PaymentNext
import com.khonsaving.feature.payment.presentation.PaymentSheet
import com.khonsaving.feature.payment.presentation.PaymentState
import com.khonsaving.feature.payment.presentation.PaymentViewModel
import com.khonsaving.feature.scan.presentation.ScanEffect
import com.khonsaving.feature.scan.presentation.ScanIntent
import com.khonsaving.feature.scan.presentation.ScanViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** F08: màn Thanh toán QR đọc phiên, cho sửa, và lưu khoản chờ đúng một lần trước khi đi tiếp sang app. */
@RunWith(AndroidJUnit4::class)
class PaymentViewModelTest {
    private class FakeApps(settings: PaymentAppSettings) : PaymentAppRepository {
        val flow = MutableStateFlow<AppResult<PaymentAppSettings>>(AppResult.Success(settings))
        override fun observe() = flow
        override suspend fun save(settings: PaymentAppSettings): AppResult<Unit> = AppResult.Success(Unit)
    }

    /** Ghi thất bại như khi ổ lưu trữ lỗi; mọi thao tác khác đi qua kho dữ liệu thật. */
    private class FailingSave(private val real: PendingRepository) : PendingRepository by real {
        override suspend fun save(item: NewPending): AppResult<PendingSaveResult> = AppResult.Failure(AppError.Storage())
    }

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: LedgerDatabase
    private lateinit var entries: ManualEntryRepositoryImpl
    private lateinit var pending: PendingRepositoryImpl
    private val session = InMemoryQrPaymentSession()
    private val bankSettings = PaymentAppSettings(
        selection = PaymentSelection(enabled = setOf("MB", "BIDV"), defaultId = "MB"),
    )
    private var apps = FakeApps(bankSettings)

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
        entries = ManualEntryRepositoryImpl(database)
        pending = PendingRepositoryImpl(database)
    }

    @After
    fun close() = database.close()

    private fun payment(
        amount: String? = "80000",
        note: String? = "Tien an trua",
        name: String? = "NGUYEN VAN A",
        account: String = "0123456789",
    ): VietQrPayment =
        (VietQrParser.parse(VietQrTestCodes.payload(amount = amount, note = note, name = name, account = account)) as QrParseResult.Valid).payment

    private fun model(payment: VietQrPayment? = payment(), repo: PendingRepository = pending): Pair<PaymentViewModel, String> {
        val id = if (payment != null) session.open(payment) else "no-such-session"
        return PaymentViewModel(SavedStateHandle(mapOf("id" to id)), session, entries, repo, apps) to id
    }

    private suspend fun PaymentViewModel.ready(withApps: Boolean = true): PaymentState = withTimeout(5_000) {
        state.first { !it.loading && it.categories.isNotEmpty() && (!withApps || it.apps.isNotEmpty()) }
    }

    private suspend fun PaymentViewModel.next(): PaymentEffect = withTimeout(5_000) { effect.first() }
    private suspend fun PaymentViewModel.noEffect() = withTimeoutOrNull(400) { effect.first() } == null
    private suspend fun waiting() = pending.pending.first().let { (it as AppResult.Success).value }

    @Test
    fun startsFromTheFieldsOfTheCodeAndTheCurrentTime() = runBlocking {
        val (model, _) = model()
        val state = model.ready()
        val recipient = state.recipient!!
        assertEquals("NGUYEN VAN A", recipient.name)
        assertEquals("0123456789", recipient.accountNumber)
        assertNotNull(recipient.bankName)
        assertEquals(80_000L, state.amountVnd)
        // Nội dung chuyển khoản giữ riêng; ghi chú cá nhân bắt đầu trống.
        assertEquals("Tien an trua", state.transferContent)
        assertEquals("", state.note)
        assertEquals("expense-other", state.categoryId)
        assertTrue(state.date.matches(Regex("""\d{4}-\d{2}-\d{2}""")))
        assertEquals("MB", state.selectedAppId)
        assertEquals(listOf("MB", "BIDV"), state.apps.map { it.id }.sortedBy { listOf("MB", "BIDV").indexOf(it) })
        assertTrue(state.canTransfer)
    }

    @Test
    fun aStaticCodeStartsAtZeroAndTransferIsOffUntilTheAmountIsTyped() = runBlocking {
        val (model, _) = model(payment(amount = null, note = null, name = null))
        val state = model.ready()
        assertEquals(0L, state.amountVnd)
        assertNull(state.recipient!!.name)
        assertFalse(state.canTransfer)

        model.onIntent(PaymentIntent.EnterDigits("9"))
        model.onIntent(PaymentIntent.EnterDigits("5"))
        model.onIntent(PaymentIntent.EnterDigits("000"))
        assertEquals(95_000L, model.state.value.amountVnd)
        assertTrue(model.state.value.canTransfer)

        model.onIntent(PaymentIntent.Backspace)
        assertEquals(9_500L, model.state.value.amountVnd)
    }

    @Test
    fun anAmountPastTheLimitIsRefusedAndKeepsTheOldNumber() = runBlocking {
        val (model, _) = model(payment(amount = null))
        model.ready()
        model.onIntent(PaymentIntent.EnterDigits("9".repeat(12)))
        assertEquals(999_999_999_999L, model.state.value.amountVnd)
        model.onIntent(PaymentIntent.EnterDigits("9"))
        assertEquals(999_999_999_999L, model.state.value.amountVnd)
        assertEquals(EntryError.AmountLimit, model.state.value.error)
        model.onIntent(PaymentIntent.Backspace)
        assertNull(model.state.value.error)
    }

    @Test
    fun transferSavesOnePendingItemWithoutTheAccountNumberThenHandsOver() = runBlocking {
        val (model, id) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        assertEquals(PaymentEffect.Saved(PaymentNext.OpenApp("MB"), alreadyWaiting = false), model.next())

        val item = waiting().single()
        assertEquals(id, item.id)
        assertEquals(PendingSource.QR, item.source)
        assertEquals(EntryKind.EXPENSE, item.kind)
        assertEquals(80_000L, item.amountVnd)
        assertEquals("expense-other", item.categoryId)
        // Tiêu đề lấy từ ghi chú; số tài khoản không nằm ở đâu trong khoản chờ.
        assertEquals("Tien an trua", item.title)
        assertFalse(item.toString().contains("0123456789"))
        // Phiên đã đóng: số tài khoản không còn trong bộ nhớ.
        assertNull(session.get(id))
    }

    @Test
    fun aPersonalNoteDoesNotChangeTheTransferContentOfTheCode() = runBlocking {
        val (model, _) = model(payment(note = "DH4821"))
        model.ready()
        model.onIntent(PaymentIntent.OpenDetails)
        model.onIntent(PaymentIntent.ChangeNote("An toi voi ban"))
        model.onIntent(PaymentIntent.ApplyDetails)
        assertEquals("DH4821", model.state.value.transferContent)
        assertEquals("An toi voi ban", model.state.value.note)

        model.onIntent(PaymentIntent.Transfer)
        model.next()
        assertEquals("An toi voi ban", waiting().single().title)
    }

    @Test
    fun theTitleFallsBackToTheDeclaredNameWhenThereIsNoNote() = runBlocking {
        val (model, _) = model(payment(note = null))
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.next()
        assertEquals("NGUYEN VAN A", waiting().single().title)
    }

    @Test
    fun editedFieldsAreWhatIsSaved() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Backspace)
        model.onIntent(PaymentIntent.EnterDigits("5"))
        model.onIntent(PaymentIntent.OpenDetails)
        model.onIntent(PaymentIntent.ChangeNote("Cafe sang"))
        model.onIntent(PaymentIntent.ChangeTime(7 * 60 + 5))
        model.onIntent(PaymentIntent.ApplyDetails)
        model.onIntent(PaymentIntent.OpenCategories)
        model.onIntent(PaymentIntent.ChooseCategory("expense-food"))
        assertEquals(PaymentSheet.None, model.state.value.sheet)

        model.onIntent(PaymentIntent.Transfer)
        model.next()
        val item = waiting().single()
        // 80.000 bỏ một chữ số còn 8.000, thêm "5" thành 80.005.
        assertEquals(80_005L, item.amountVnd)
        assertEquals("Cafe sang", item.title)
        assertEquals(7 * 60 + 5, item.minuteOfDay)
        assertEquals("expense-food", item.categoryId)
    }

    @Test
    fun cancellingTheDetailsDialogKeepsTheOldValues() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.OpenDetails)
        model.onIntent(PaymentIntent.ChangeNote("khác"))
        model.onIntent(PaymentIntent.DismissDetails)
        assertEquals("", model.state.value.note)
        assertNull(model.state.value.details)
    }

    @Test
    fun transferWithoutAnyAppAsksWhichOneBeforeSavingAnything() = runBlocking {
        apps = FakeApps(PaymentAppSettings())
        val (model, _) = model()
        model.ready(withApps = false)
        model.onIntent(PaymentIntent.Transfer)
        assertEquals(PaymentSheet.Apps, model.state.value.sheet)
        assertTrue(model.noEffect())
        assertTrue(waiting().isEmpty())
    }

    @Test
    fun choosingAnAppInTheSheetSavesAndHandsOverToThatApp() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        assertEquals(PaymentSheet.Apps, model.state.value.sheet)
        model.onIntent(PaymentIntent.ChooseApp("BIDV"))
        assertEquals(PaymentEffect.Saved(PaymentNext.OpenApp("BIDV"), alreadyWaiting = false), model.next())
        assertEquals(1, waiting().size)
    }

    @Test
    fun choosingAnAppNotInTheListIsIgnored() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.ChooseApp("VCB"))
        assertTrue(model.noEffect())
        assertTrue(waiting().isEmpty())
    }

    @Test
    fun choosingAnAppWithoutAnAmountOnlyReportsTheMissingAmount() = runBlocking {
        val (model, _) = model(payment(amount = null))
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.ChooseApp("BIDV"))
        assertEquals(EntryError.AmountRequired, model.state.value.error)
        assertEquals(PaymentSheet.None, model.state.value.sheet)
        assertTrue(waiting().isEmpty())
    }

    @Test
    fun theOtherAppOptionIsRefusedWithoutAnAmountLikeEveryOtherWayToPay() = runBlocking {
        val (model, _) = model(payment(amount = null))
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.ChooseOtherApp)
        assertEquals(EntryError.AmountRequired, model.state.value.error)
        assertEquals(PaymentSheet.None, model.state.value.sheet)
        assertTrue(model.noEffect())
        assertTrue(waiting().isEmpty())
    }

    @Test
    fun anAmountPastTheLimitBlocksEveryWayForwardUntilItIsFixed() = runBlocking {
        val (model, _) = model()
        model.ready()
        // 80.000 nhập thêm 8 chữ số sẽ vượt 999.999.999.999: giữ số cũ và báo lỗi.
        model.onIntent(PaymentIntent.EnterDigits("9".repeat(8)))
        assertEquals(80_000L, model.state.value.amountVnd)
        assertEquals(EntryError.AmountLimit, model.state.value.error)
        assertFalse(model.state.value.canTransfer)

        model.onIntent(PaymentIntent.Transfer)
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.ChooseApp("BIDV"))
        model.onIntent(PaymentIntent.ChooseOtherApp)
        model.onIntent(PaymentIntent.Later)
        assertTrue(model.noEffect())
        assertTrue(waiting().isEmpty())

        // Sửa về số hợp lệ thì đi tiếp được, và lưu đúng số vừa sửa.
        model.onIntent(PaymentIntent.Backspace)
        assertNull(model.state.value.error)
        assertTrue(model.state.value.canTransfer)
        model.onIntent(PaymentIntent.Transfer)
        model.next()
        assertEquals(8_000L, waiting().single().amountVnd)
    }

    @Test
    fun theOtherAppOptionSavesAndAsksToCopyThenOpen() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.ChooseOtherApp)
        assertEquals(PaymentEffect.Saved(PaymentNext.CopyAndOpen, alreadyWaiting = false), model.next())
    }

    @Test
    fun laterKeepsThePendingItemEvenWithoutAnAmount() = runBlocking {
        val (model, _) = model(payment(amount = null))
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.Later)
        assertEquals(PaymentEffect.Saved(PaymentNext.Later, alreadyWaiting = false), model.next())
        val item = waiting().single()
        assertNull(item.amountVnd)
    }

    @Test
    fun tappingTransferManyTimesSavesOneItem() = runBlocking {
        val (model, _) = model()
        model.ready()
        repeat(5) { model.onIntent(PaymentIntent.Transfer) }
        model.next()
        assertTrue(model.noEffect())
        assertEquals(1, waiting().size)
    }

    @Test
    fun aKnownPendingIsKeptAsSavedAndReportedAsAlreadyWaiting() = runBlocking {
        val (model, id) = model()
        model.ready()
        pending.save(NewPending(id, PendingSource.QR, EntryKind.EXPENSE, 70_000, "2026-12-25", 600, "expense-food", "Bản đầu"))
        model.onIntent(PaymentIntent.Transfer)
        assertEquals(PaymentEffect.Saved(PaymentNext.OpenApp("MB"), alreadyWaiting = true), model.next())
        val item = waiting().single()
        assertEquals(70_000L, item.amountVnd)
        assertEquals("Bản đầu", item.title)
    }

    @Test
    fun aCodeAlreadyHandledDoesNotCreateAPendingItemAgain() = runBlocking {
        val (model, id) = model()
        model.ready()
        pending.save(NewPending(id, PendingSource.QR, EntryKind.EXPENSE, 70_000, "2026-12-25", 600, "expense-food", "x"))
        pending.cancel(id)
        model.onIntent(PaymentIntent.Transfer)
        assertEquals(PaymentEffect.AlreadyHandled, model.next())
        assertTrue(waiting().isEmpty())
    }

    @Test
    fun aStorageFailureKeepsTheSessionSoTheUserCanTryAgain() = runBlocking {
        val (model, id) = model(repo = FailingSave(pending))
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        val failed = withTimeout(5_000) { model.state.first { it.error == EntryError.Storage && !it.saving } }
        assertTrue(failed.failure is AppError.Storage)
        assertNotNull(session.get(id))
        assertTrue(model.noEffect())
        // Số tiền người dùng đã nhập vẫn còn nguyên.
        assertEquals(80_000L, failed.amountVnd)
    }

    @Test
    fun aLostSessionAsksToScanAgain() = runBlocking {
        val (model, _) = model(payment = null)
        assertEquals(PaymentEffect.SessionLost, model.next())
    }

    @Test
    fun closingBeforeSavingDropsTheSessionAndSavesNothing() = runBlocking {
        val (model, id) = model()
        model.ready()
        model.onIntent(PaymentIntent.Close)
        assertEquals(PaymentEffect.Close, model.next())
        assertNull(session.get(id))
        assertTrue(waiting().isEmpty())
    }

    @Test
    fun backClosesAnOpenSheetOrDialogBeforeLeavingTheScreen() = runBlocking {
        val (model, id) = model()
        model.ready()
        model.onIntent(PaymentIntent.OpenCategories)
        model.onIntent(PaymentIntent.Close)
        assertEquals(PaymentSheet.None, model.state.value.sheet)
        model.onIntent(PaymentIntent.OpenDetails)
        model.onIntent(PaymentIntent.Close)
        assertNull(model.state.value.details)
        assertTrue(model.noEffect())
        assertNotNull(session.get(id))
    }

    @Test
    fun aNewCategoryIsSelectedAndBadNamesAreReported() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.AddCategory(""))
        assertEquals(EntryError.CategoryName, withTimeout(5_000) { model.state.first { it.error != null } }.error)

        model.onIntent(PaymentIntent.AddCategory("Cafe Quận 1"))
        val added = withTimeout(5_000) { model.state.first { it.categories.any { c -> c.name == "Cafe Quận 1" } && it.error == null } }
        assertEquals("Cafe Quận 1", added.categories.first { it.id == added.categoryId }.name)

        model.onIntent(PaymentIntent.OpenCategories)
        model.onIntent(PaymentIntent.AddCategory("cafe quận 1"))
        assertEquals(EntryError.CategoryDuplicate, withTimeout(5_000) { model.state.first { it.error != null } }.error)
    }

    @Test
    fun anAppTurnedOffInSettingsDisappearsAndFallsBackToTheDefault() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.DismissSheet)
        apps.flow.value = AppResult.Success(
            PaymentAppSettings(selection = PaymentSelection(enabled = setOf("BIDV"), defaultId = "BIDV")),
        )
        val state = withTimeout(5_000) { model.state.first { it.apps.map { app -> app.id } == listOf("BIDV") } }
        assertEquals("BIDV", state.selectedAppId)
    }

    @Test
    fun scanningThenPayingEndsWithOneWaitingItemForTheScannedCode() = runBlocking {
        val reader = object : QrImageReader {
            override suspend fun read(uri: String) = QrImageReadResult.NoCode
        }
        val scan = ScanViewModel(reader, session)
        scan.onIntent(ScanIntent.CodesSeen(listOf(VietQrTestCodes.payload(amount = "120000", note = "Ca phe", name = "TRAN B"))))
        val sessionId = (withTimeout(5_000) { scan.effect.first() } as ScanEffect.OpenPayment).sessionId

        val model = PaymentViewModel(SavedStateHandle(mapOf("id" to sessionId)), session, entries, pending, apps)
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.next()

        val item = waiting().single()
        assertEquals(sessionId, item.id)
        assertEquals(120_000L, item.amountVnd)
        assertEquals("Ca phe", item.title)
    }
}
