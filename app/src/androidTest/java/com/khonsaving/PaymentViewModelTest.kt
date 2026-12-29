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
import com.khonsaving.data.bank.InMemoryPaymentHandoffTracker
import com.khonsaving.data.qr.InMemoryQrPaymentSession
import com.khonsaving.domain.bank.repository.HandoffVia
import com.khonsaving.domain.bank.repository.LaunchResult
import com.khonsaving.feature.payment.presentation.AmountConflict
import com.khonsaving.feature.payment.presentation.HandoffField
import com.khonsaving.feature.payment.presentation.HandoffProblem
import com.khonsaving.feature.payment.presentation.HandoffState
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
    private val launcher = FakeLauncher()
    private val clipboard = FakeClipboard()
    private val tracker = InMemoryPaymentHandoffTracker()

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
        return PaymentViewModel(SavedStateHandle(mapOf("id" to id)), session, entries, repo, apps, launcher, clipboard, tracker) to id
    }

    private suspend fun PaymentViewModel.ready(withApps: Boolean = true): PaymentState = withTimeout(5_000) {
        state.first { !it.loading && it.categories.isNotEmpty() && (!withApps || it.apps.isNotEmpty()) }
    }

    /** Chờ tới khi khoản chờ đã lưu và bảng "Sao chép để dán" hiện ra. */
    private suspend fun PaymentViewModel.handedOff(): HandoffState =
        withTimeout(5_000) { state.first { it.handoff != null } }.handoff!!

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
    fun transferSavesOnePendingItemWithoutTheAccountNumberThenOffersTheHandoff() = runBlocking {
        val (model, id) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        val handoff = model.handedOff()
        assertEquals("MB", handoff.app?.id)
        assertEquals(PaymentSheet.Handoff, model.state.value.sheet)

        val item = waiting().single()
        assertEquals(id, item.id)
        assertEquals(PendingSource.QR, item.source)
        assertEquals(EntryKind.EXPENSE, item.kind)
        assertEquals(80_000L, item.amountVnd)
        assertEquals("expense-other", item.categoryId)
        // Tiêu đề lấy từ nội dung chuyển khoản; số tài khoản không nằm ở đâu trong khoản chờ.
        assertEquals("Tien an trua", item.title)
        assertFalse(item.toString().contains("0123456789"))
        // Phiên còn mở để chép số tài khoản, và chỉ đóng khi người dùng xong bàn giao.
        assertNotNull(session.get(id))
    }

    @Test
    fun finishingTheHandoffClosesTheSessionAndReportsTheSavedItem() = runBlocking {
        val (model, id) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        model.onIntent(PaymentIntent.FinishHandoff)
        assertEquals(PaymentEffect.Saved(alreadyWaiting = false), model.next())
        assertNull(session.get(id))
        assertNull(model.state.value.handoff)
        assertEquals(1, waiting().size)
    }

    @Test
    fun leavingTheHandoffWithBackKeepsThePendingItemLikeFinishing() = runBlocking {
        val (model, id) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        model.onIntent(PaymentIntent.Close)
        assertEquals(PaymentEffect.Saved(alreadyWaiting = false), model.next())
        assertNull(session.get(id))
        assertEquals(1, waiting().size)
    }

    @Test
    fun theHandoffItemsCarryTheRawStringsToPasteAndNothingElse() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        val items = model.handedOff().items.associateBy { it.field }
        assertEquals("0123 4567 89", items.getValue(HandoffField.Account).display)
        assertEquals("0123456789", items.getValue(HandoffField.Account).copyText)
        assertEquals("80000", items.getValue(HandoffField.Amount).copyText)
        assertEquals("Tien an trua", items.getValue(HandoffField.Content).copyText)
        assertNotNull(items.getValue(HandoffField.Bank).copyText)
    }

    @Test
    fun withoutTransferContentTheHandoffHasNoContentRow() = runBlocking {
        val (model, _) = model(payment(note = null))
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        assertNull(model.handedOff().items.find { it.field == HandoffField.Content })
    }

    @Test
    fun copyingAnItemPutsTheRawTextOnTheClipboardAndMarksItCopied() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        model.onIntent(PaymentIntent.CopyItem(HandoffField.Account))
        model.onIntent(PaymentIntent.CopyItem(HandoffField.Amount))
        val handoff = withTimeout(5_000) { model.state.first { it.handoff?.copied?.size == 2 } }.handoff!!
        assertEquals(setOf(HandoffField.Account, HandoffField.Amount), handoff.copied)
        assertEquals(listOf("0123456789", "80000"), clipboard.copied.map { it.second })
    }

    @Test
    fun aFailedCopyIsReportedAndTheNextSuccessfulCopyClearsIt() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        clipboard.failing = true
        model.onIntent(PaymentIntent.CopyItem(HandoffField.Account))
        assertEquals(HandoffProblem.CopyFailed, withTimeout(5_000) { model.state.first { it.handoff?.problem != null } }.handoff!!.problem)
        assertTrue(model.state.value.handoff!!.copied.isEmpty())

        clipboard.failing = false
        model.onIntent(PaymentIntent.CopyItem(HandoffField.Account))
        assertNull(withTimeout(5_000) { model.state.first { it.handoff?.copied?.isNotEmpty() == true } }.handoff!!.problem)
    }

    @Test
    fun openingTheAppHandsOverToF10WithoutAnyPaymentData() = runBlocking {
        val (model, id) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        model.onIntent(PaymentIntent.OpenBankAppDirect)
        val handoff = withTimeout(5_000) { model.state.first { it.handoff?.opened == true } }.handoff!!
        assertFalse(handoff.opening)
        assertFalse(handoff.linkSent)
        // Mở thẳng app (không qua VietQR) thì không có liên kết nào rời máy.
        assertEquals(listOf("MB"), launcher.opened)
        assertTrue(launcher.openedLinks.isEmpty())
        assertEquals(HandoffVia.App, tracker.current.value!!.via)

        val tracked = tracker.current.value!!
        assertEquals(id, tracked.pendingId)
        assertEquals("MB", tracked.appId)
        assertFalse(tracked.toString().contains("0123456789"))
        assertFalse(tracked.toString().contains("80000"))
        // Mở app thành công chưa phải là đã chuyển tiền: khoản vẫn là khoản chờ, chưa vào sổ.
        assertEquals(1, waiting().size)
    }

    @Test
    fun anAutofillAppOpensThroughTheVietQrLinkWithTheSavedFields() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        val handoff = model.handedOff()
        val expected = "https://dl.vietqr.io/pay?app=mb&am=80000&tn=Tien+an+trua&ba=0123456789@mb&url=https://www.vietqr.io/deeplink"
        assertEquals(expected, handoff.autofillLink)

        model.onIntent(PaymentIntent.OpenBankApp)
        val sent = withTimeout(5_000) { model.state.first { it.handoff?.linkSent == true } }.handoff!!
        // Mới giao liên kết cho trình duyệt: chưa được coi là app ngân hàng đã mở.
        assertFalse(sent.opened)
        assertTrue(launcher.opened.isEmpty())
        assertEquals(listOf(expected), launcher.openedLinks)
        assertEquals("MB", tracker.current.value!!.appId)
        assertEquals(HandoffVia.Link, tracker.current.value!!.via)
        // Liên kết có số tài khoản nên không được lọt vào dữ liệu bàn giao cho F10.
        assertFalse(tracker.current.value.toString().contains("0123456789"))
        assertEquals(1, waiting().size)
    }

    @Test
    fun anAutofillAppThatIsNotInstalledIsReportedBeforeAnyLinkLeavesTheDevice() = runBlocking {
        launcher.installed = emptySet()
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        model.onIntent(PaymentIntent.OpenBankApp)
        assertEquals(HandoffProblem.NotInstalled, withTimeout(5_000) { model.state.first { it.handoff?.problem != null } }.handoff!!.problem)
        assertTrue(launcher.openedLinks.isEmpty())
        assertNull(tracker.current.value)
        assertEquals(1, waiting().size)
    }

    @Test
    fun aLinkThatCannotBeOpenedIsReportedAsOpenFailed() = runBlocking {
        launcher.openResult = AppResult.Success(LaunchResult.Failed)
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        model.onIntent(PaymentIntent.OpenBankApp)
        assertEquals(HandoffProblem.OpenFailed, withTimeout(5_000) { model.state.first { it.handoff?.problem != null } }.handoff!!.problem)
        assertNull(tracker.current.value)
    }

    @Test
    fun anAppWithoutAVietQrCodeStillOpensWithTheOrdinaryIntent() = runBlocking {
        apps = FakeApps(PaymentAppSettings(selection = PaymentSelection(enabled = setOf("MB", "VCB"), defaultId = "MB")))
        launcher.installed = setOf("MB", "VCB")
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.ChooseApp("VCB"))
        val handoff = model.handedOff()
        assertNull(handoff.autofillLink)
        model.onIntent(PaymentIntent.OpenBankApp)
        withTimeout(5_000) { model.state.first { it.handoff?.opened == true } }
        assertEquals(listOf("VCB"), launcher.opened)
        assertTrue(launcher.openedLinks.isEmpty())
    }

    @Test
    fun anAppThatIsNotInstalledKeepsThePendingItemAndOffersAnotherApp() = runBlocking {
        launcher.openResult = AppResult.Success(LaunchResult.NotInstalled)
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        model.onIntent(PaymentIntent.OpenBankApp)
        val handoff = withTimeout(5_000) { model.state.first { it.handoff?.problem != null } }.handoff!!
        assertEquals(HandoffProblem.NotInstalled, handoff.problem)
        assertFalse(handoff.opened)
        assertNull(tracker.current.value)
        assertEquals(1, waiting().size)
        assertFalse(model.state.value.installedIds.orEmpty().contains("MB"))

        // Đổi sang app khác: không tạo thêm khoản chờ, vẫn bàn giao đúng số tiền đã lưu.
        launcher.openResult = AppResult.Success(LaunchResult.Opened("pkg"))
        model.onIntent(PaymentIntent.ChangeApp)
        assertEquals(PaymentSheet.Apps, model.state.value.sheet)
        assertNull(model.state.value.handoff)
        model.onIntent(PaymentIntent.ChooseApp("BIDV"))
        val again = model.handedOff()
        assertEquals("BIDV", again.app?.id)
        assertTrue(again.alreadyWaiting)
        assertEquals(1, waiting().size)
    }

    @Test
    fun aLaunchThatFailsOrErrorsIsReportedAsOpenFailedAndNothingIsLost() = runBlocking {
        launcher.openResult = AppResult.Success(LaunchResult.Failed)
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
        model.onIntent(PaymentIntent.OpenBankApp)
        assertEquals(HandoffProblem.OpenFailed, withTimeout(5_000) { model.state.first { it.handoff?.problem != null } }.handoff!!.problem)

        launcher.openResult = AppResult.Failure(AppError.Storage())
        model.onIntent(PaymentIntent.OpenBankApp)
        assertEquals(HandoffProblem.OpenFailed, withTimeout(5_000) { model.state.first { it.handoff?.opening == false && it.handoff?.problem != null } }.handoff!!.problem)
        assertNull(tracker.current.value)
        assertEquals(1, waiting().size)
    }

    @Test
    fun theOtherAppHandoffHasNoAppToOpen() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.ChooseOtherApp)
        assertNull(model.handedOff().app)
        model.onIntent(PaymentIntent.OpenBankApp)
        assertTrue(launcher.opened.isEmpty())
        assertNull(tracker.current.value)
    }

    @Test
    fun installedAppsComeFromTheLauncherAndAreReadAgainWhenTheSheetOpens() = runBlocking {
        val (model, _) = model()
        model.ready()
        assertEquals(setOf("MB", "BIDV"), withTimeout(5_000) { model.state.first { it.installedIds != null } }.installedIds)

        launcher.installed = setOf("MB")
        model.onIntent(PaymentIntent.OpenApps)
        assertEquals(setOf("MB"), withTimeout(5_000) { model.state.first { it.installedIds == setOf("MB") } }.installedIds)
    }

    @Test
    fun unreadableInstalledAppsMeanUnknownNotMissing() = runBlocking {
        launcher.installedFails = true
        val (model, _) = model()
        model.ready()
        assertNull(model.state.value.installedIds)
    }

    @Test
    fun theTitleFallsBackToTheDeclaredNameWhenThereIsNoNote() = runBlocking {
        val (model, _) = model(payment(note = null))
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()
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
        model.handedOff()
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
        assertEquals("BIDV", model.handedOff().app?.id)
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
        model.handedOff()
        assertEquals(8_000L, waiting().single().amountVnd)
    }

    @Test
    fun theOtherAppOptionSavesAndAsksToCopyThenOpen() = runBlocking {
        val (model, _) = model()
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.ChooseOtherApp)
        assertNull(model.handedOff().app)
    }

    @Test
    fun laterKeepsThePendingItemEvenWithoutAnAmount() = runBlocking {
        val (model, _) = model(payment(amount = null))
        model.ready()
        model.onIntent(PaymentIntent.OpenApps)
        model.onIntent(PaymentIntent.Later)
        assertEquals(PaymentEffect.Saved(alreadyWaiting = false), model.next())
        val item = waiting().single()
        assertNull(item.amountVnd)
    }

    @Test
    fun tappingTransferManyTimesSavesOneItem() = runBlocking {
        val (model, _) = model()
        model.ready()
        repeat(5) { model.onIntent(PaymentIntent.Transfer) }
        model.handedOff()
        assertTrue(model.noEffect())
        assertEquals(1, waiting().size)
    }

    @Test
    fun aKnownPendingWithAnotherAmountAsksWhichAmountToUseAndKeepingTheOldOneHandsOverTheSavedAmount() = runBlocking {
        val (model, id) = model()
        model.ready()
        pending.save(NewPending(id, PendingSource.QR, EntryKind.EXPENSE, 70_000, "2026-12-25", 600, "expense-food", "Bản đầu"))
        model.onIntent(PaymentIntent.Transfer)
        val asked = withTimeout(5_000) { model.state.first { it.amountConflict != null } }
        assertEquals(AmountConflict(70_000L, 80_000L, PaymentNext.OpenApp("MB")), asked.amountConflict)
        // Chưa đi tiếp: chưa có bảng bàn giao, chưa đổi gì trong sổ chờ.
        assertNull(asked.handoff)
        assertFalse(asked.saving)
        assertEquals(70_000L, waiting().single().amountVnd)

        model.onIntent(PaymentIntent.KeepSavedAmount)
        val handoff = model.handedOff()
        assertTrue(handoff.alreadyWaiting)
        assertEquals("70000", handoff.items.first { it.field == HandoffField.Amount }.copyText)
        assertNull(model.state.value.amountConflict)
        val item = waiting().single()
        assertEquals(70_000L, item.amountVnd)
        assertEquals("Bản đầu", item.title)
    }

    @Test
    fun updatingTheSavedPendingUsesTheAmountJustTyped() = runBlocking {
        val (model, id) = model()
        model.ready()
        pending.save(NewPending(id, PendingSource.QR, EntryKind.EXPENSE, 70_000, "2026-12-25", 600, "expense-food", "Bản đầu"))
        model.onIntent(PaymentIntent.Transfer)
        withTimeout(5_000) { model.state.first { it.amountConflict != null } }

        model.onIntent(PaymentIntent.UpdateSavedAmount)
        val handoff = model.handedOff()
        assertTrue(handoff.alreadyWaiting)
        assertEquals("80000", handoff.items.first { it.field == HandoffField.Amount }.copyText)
        // Vẫn đúng một khoản chờ, nay mang số tiền mới và ID cũ.
        val item = waiting().single()
        assertEquals(id, item.id)
        assertEquals(80_000L, item.amountVnd)
    }

    @Test
    fun theSameAmountOrNoAmountTypedNeverAsks() = runBlocking {
        val (model, id) = model()
        model.ready()
        pending.save(NewPending(id, PendingSource.QR, EntryKind.EXPENSE, 80_000, "2026-12-25", 600, "expense-food", "x"))
        model.onIntent(PaymentIntent.Transfer)
        assertTrue(model.handedOff().alreadyWaiting)
        assertNull(model.state.value.amountConflict)

        // Chưa nhập số tiền nào thì không có gì để xung đột; "Để sau" chỉ giữ khoản cũ.
        val (blank, blankId) = model(payment(amount = null, note = "y"))
        blank.ready()
        pending.save(NewPending(blankId, PendingSource.QR, EntryKind.EXPENSE, 50_000, "2026-12-25", 600, "expense-food", "y"))
        blank.onIntent(PaymentIntent.Later)
        assertEquals(PaymentEffect.Saved(alreadyWaiting = true), blank.next())
        assertNull(blank.state.value.amountConflict)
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

        val model = PaymentViewModel(SavedStateHandle(mapOf("id" to sessionId)), session, entries, pending, apps, launcher, clipboard, tracker)
        model.ready()
        model.onIntent(PaymentIntent.Transfer)
        model.handedOff()

        val item = waiting().single()
        assertEquals(sessionId, item.id)
        assertEquals(120_000L, item.amountVnd)
        assertEquals("Ca phe", item.title)
    }
}
