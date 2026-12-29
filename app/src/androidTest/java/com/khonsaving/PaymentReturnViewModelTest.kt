package com.khonsaving

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.data.bank.InMemoryPaymentHandoffTracker
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.LedgerRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.data.ledger.repository.PendingRepositoryImpl
import com.khonsaving.domain.bank.repository.HandoffVia
import com.khonsaving.domain.bank.repository.PaymentHandoff
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingEdit
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.repository.PendingCancelResult
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingSaveResult
import com.khonsaving.domain.ledger.repository.PendingUpdateResult
import com.khonsaving.domain.ledger.usecase.ObserveLedgerOverviewUseCase
import com.khonsaving.feature.payment.presentation.PaymentReturnEffect
import com.khonsaving.feature.payment.presentation.PaymentReturnIntent
import com.khonsaving.feature.payment.presentation.PaymentReturnViewModel
import java.math.BigInteger
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** F10: quay lại từ app ngân hàng chỉ hỏi; ghi sổ chỉ xảy ra khi người dùng xác nhận, và đúng một lần. */
@RunWith(AndroidJUnit4::class)
class PaymentReturnViewModelTest {
    private lateinit var database: LedgerDatabase
    private lateinit var pending: PendingRepositoryImpl
    private lateinit var entries: ManualEntryRepositoryImpl
    private lateinit var ledger: LedgerRepositoryImpl
    private lateinit var history: HistoryRepositoryImpl
    private val tracker = InMemoryPaymentHandoffTracker()

    // 02/02/2026 09:40 giờ Việt Nam.
    private val clock = { 1_770_000_000_000L }
    private val today = "2026-02-02"
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun open() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
        pending = PendingRepositoryImpl(database, clock)
        entries = ManualEntryRepositoryImpl(database, clock)
        ledger = LedgerRepositoryImpl(database)
        history = HistoryRepositoryImpl(database)
        entries.seedCategories().ok()
        entries.post(ManualEntry("salary", EntryKind.INCOME, 2_000_000, "income-other", today, 480, "Lương")).ok()
        entries.post(ManualEntry("food", EntryKind.EXPENSE, 50_000, "expense-food", today, 500, "Ăn uống")).ok()
        entries.post(ManualEntry("move", EntryKind.EXPENSE, 100_000, "expense-travel", today, 520, "Đi lại")).ok()
        Unit
    }

    @After
    fun close() = database.close()

    private suspend fun spent(): BigInteger {
        val month = ledgerCalendar(clock()).apply { set(Calendar.DAY_OF_MONTH, 1) }
        return ObserveLedgerOverviewUseCase(ledger)(ledgerCalendar(clock()), month).first().ok().monthSpent
    }

    private suspend fun transactionCount() = history.records().first().ok().size

    private suspend fun savePending(id: String = "p1", amount: Long? = 80_000, category: String? = "expense-other") {
        pending.save(NewPending(id, PendingSource.QR, EntryKind.EXPENSE, amount, today, 580, category, "CAFE ABC")).ok()
    }

    private fun handoff(id: String = "p1", via: HandoffVia = HandoffVia.App) =
        tracker.begin(PaymentHandoff(id, "MB", 1_000, via))

    private fun model(repository: PendingRepository = pending) = PaymentReturnViewModel(repository, tracker)

    private suspend fun PaymentReturnViewModel.loaded() = withTimeout(5_000) { state.first { !it.loading } }

    private suspend fun PaymentReturnViewModel.next() = withTimeout(5_000) { effect.first() }

    @Test
    fun comingBackShowsTheSavedPendingAndWritesNothingOnItsOwn() = runBlocking {
        savePending()
        handoff(via = HandoffVia.Link)
        val model = model()
        val loaded = model.loaded()
        assertEquals(80_000L, loaded.item?.amountVnd)
        assertEquals("MB", loaded.appId)
        assertEquals(HandoffVia.Link, loaded.via)
        assertTrue(loaded.ready)
        // Chỉ quay lại thôi thì sổ chưa đổi và khoản chờ vẫn còn.
        assertEquals(BigInteger.valueOf(150_000), spent())
        assertEquals(3, transactionCount())
        assertEquals("p1", tracker.current.value?.pendingId)
    }

    @Test
    fun confirmingPostsExactlyOneTransactionEvenWhenTappedRepeatedly() = runBlocking {
        savePending()
        handoff()
        val model = model()
        model.loaded()
        repeat(5) { model.onIntent(PaymentReturnIntent.Confirm) }
        assertEquals(PaymentReturnEffect.Posted(80_000), model.next())
        // Tổng chi lên đúng 230.000đ và chỉ có thêm một giao dịch, dù bấm lặp.
        assertEquals(BigInteger.valueOf(230_000), spent())
        assertEquals(4, transactionCount())
        assertNull(tracker.current.value)
        assertTrue(pending.pending.first().ok().isEmpty())
        // Bấm thêm sau khi xong cũng không ghi thêm và không phát thêm tác dụng.
        model.onIntent(PaymentReturnIntent.Confirm)
        assertNull(withTimeoutOrNull(400) { model.effect.first() })
        assertEquals(4, transactionCount())
    }

    @Test
    fun laterKeepsThePendingAndStopsAskingAboutIt() = runBlocking {
        savePending()
        handoff()
        val model = model()
        model.loaded()
        model.onIntent(PaymentReturnIntent.Later)
        assertEquals(PaymentReturnEffect.Later, model.next())
        assertNull(tracker.current.value)
        assertEquals(1, pending.pending.first().ok().size)
        assertEquals(BigInteger.valueOf(150_000), spent())
        assertEquals(3, transactionCount())
    }

    @Test
    fun cancellingAsksFirstThenDropsThePendingWithoutTouchingTheLedger() = runBlocking {
        savePending()
        handoff()
        val model = model()
        model.loaded()
        model.onIntent(PaymentReturnIntent.AskCancel)
        assertTrue(model.state.value.askCancel)
        model.onIntent(PaymentReturnIntent.DismissCancel)
        assertFalse(model.state.value.askCancel)
        assertEquals(1, pending.pending.first().ok().size)

        model.onIntent(PaymentReturnIntent.AskCancel)
        model.onIntent(PaymentReturnIntent.ConfirmCancel)
        assertEquals(PaymentReturnEffect.Cancelled, model.next())
        assertTrue(pending.pending.first().ok().isEmpty())
        assertEquals(BigInteger.valueOf(150_000), spent())
        assertEquals(3, transactionCount())
        assertNull(tracker.current.value)
    }

    @Test
    fun confirmingWithoutHavingAskedToCancelDoesNothing() = runBlocking {
        savePending()
        handoff()
        val model = model()
        model.loaded()
        model.onIntent(PaymentReturnIntent.ConfirmCancel)
        assertNull(withTimeoutOrNull(400) { model.effect.first() })
        assertEquals(1, pending.pending.first().ok().size)
    }

    @Test
    fun anIncompletePendingCannotBeConfirmedFromTheReturnScreen() = runBlocking {
        savePending(category = null)
        handoff()
        val model = model()
        val loaded = model.loaded()
        assertFalse(loaded.ready)
        assertTrue(loaded.problems.isNotEmpty())
        model.onIntent(PaymentReturnIntent.Confirm)
        assertNull(withTimeoutOrNull(400) { model.effect.first() })
        assertEquals(3, transactionCount())
        assertEquals(BigInteger.valueOf(150_000), spent())
        // Vẫn để sau được, khoản nằm lại ở Khoản chờ để bổ sung.
        model.onIntent(PaymentReturnIntent.Later)
        assertEquals(PaymentReturnEffect.Later, model.next())
        assertEquals(1, pending.pending.first().ok().size)
    }

    @Test
    fun aPendingAlreadyPostedElsewhereClosesTheScreenWithoutAskingOrPostingAgain() = runBlocking {
        savePending()
        pending.confirm("p1").ok()
        handoff()
        val model = model()
        assertEquals(PaymentReturnEffect.Gone, model.next())
        assertNull(tracker.current.value)
        assertEquals(BigInteger.valueOf(230_000), spent())
        assertEquals(4, transactionCount())
    }

    @Test
    fun withNothingHandedOverThereIsNothingToAsk() = runBlocking {
        savePending()
        val model = model()
        assertEquals(PaymentReturnEffect.Gone, model.next())
        assertEquals(1, pending.pending.first().ok().size)
    }

    @Test
    fun aReadFailureIsShownAndLaterStillWorks() = runBlocking {
        handoff()
        val failing = object : PendingRepository {
            override val pending: Flow<AppResult<List<PendingItem>>> = flowOf(AppResult.Failure(AppError.Storage()))
            override suspend fun save(item: NewPending): AppResult<PendingSaveResult> = AppResult.Success(PendingSaveResult.AlreadyHandled)
            override suspend fun confirm(id: String): AppResult<PendingConfirmResult> = AppResult.Success(PendingConfirmResult.AlreadyHandled)
            override suspend fun update(id: String, edit: PendingEdit): AppResult<PendingUpdateResult> = AppResult.Success(PendingUpdateResult.AlreadyHandled)
            override suspend fun cancel(id: String): AppResult<PendingCancelResult> = AppResult.Success(PendingCancelResult.AlreadyHandled)
        }
        val model = model(failing)
        val loaded = model.loaded()
        assertTrue(loaded.loadError is AppError.Storage)
        assertNull(loaded.item)
        // Không đọc được khoản thì không cho ghi, chỉ cho để sau.
        model.onIntent(PaymentReturnIntent.Confirm)
        assertNull(withTimeoutOrNull(400) { model.effect.first() })
        model.onIntent(PaymentReturnIntent.Later)
        assertEquals(PaymentReturnEffect.Later, model.next())
    }
}
