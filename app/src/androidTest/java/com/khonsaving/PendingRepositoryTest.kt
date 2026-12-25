package com.khonsaving

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.LedgerRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.data.ledger.repository.PendingRepositoryImpl
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.usecase.ObserveLedgerOverviewUseCase
import java.io.File
import java.math.BigInteger
import java.util.Calendar
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** F06 mốc đầu: lưu khoản chờ, xác nhận đúng một lần, và số liệu giữ đúng theo bộ nghiệm thu mục 4. */
@RunWith(AndroidJUnit4::class)
class PendingRepositoryTest {
    private lateinit var database: LedgerDatabase
    private lateinit var pending: PendingRepositoryImpl
    private lateinit var entries: ManualEntryRepositoryImpl
    private lateinit var ledger: LedgerRepositoryImpl
    private lateinit var history: HistoryRepositoryImpl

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
    }

    @After
    fun close() = database.close()

    private fun qr(id: String = "pending-80k", amount: Long? = 80_000, category: String? = "expense-other") = NewPending(
        id, PendingSource.QR, EntryKind.EXPENSE, amount, today, 580, category, "CAFE ABC",
    )

    /** Bộ số liệu nghiệm thu: lương 2.000.000, ăn uống 50.000, đi lại 100.000. */
    private suspend fun acceptanceSet() {
        entries.post(ManualEntry("salary", EntryKind.INCOME, 2_000_000, "income-other", today, 480, "Lương")).ok()
        entries.post(ManualEntry("food", EntryKind.EXPENSE, 50_000, "expense-food", today, 500, "Ăn uống")).ok()
        entries.post(ManualEntry("move", EntryKind.EXPENSE, 100_000, "expense-travel", today, 520, "Đi lại")).ok()
    }

    private suspend fun spent(): BigInteger {
        val now = ledgerCalendar(clock()).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val overview = ObserveLedgerOverviewUseCase(ledger)(ledgerCalendar(clock()), now).first().ok()
        return overview.monthSpent
    }

    private suspend fun transactionCount() = history.records().first().ok().size

    @Test
    fun aSavedPendingIsListedCountedAndNotPartOfAnyTotal() = runBlocking {
        acceptanceSet()
        assertEquals(BigInteger.valueOf(150_000), spent())

        pending.save(qr()).ok()

        // Khoản chờ chỉ đếm riêng: tổng chi giữ ở 150.000đ và lịch sử vẫn chỉ có ba khoản đã ghi.
        val items = pending.pending.first().ok()
        assertEquals(listOf("pending-80k"), items.map { it.id })
        assertEquals(80_000L, items.single().amountVnd)
        assertTrue(items.single().complete)
        assertEquals(1, ledger.pendingCount().first().ok())
        assertEquals(BigInteger.valueOf(150_000), spent())
        assertEquals(3, transactionCount())
    }

    @Test
    fun confirmPostsExactlyOnceAndMovesTheTotalFrom150kTo230k() = runBlocking {
        acceptanceSet()
        pending.save(qr()).ok()

        val first = pending.confirm("pending-80k").ok()

        assertEquals(PendingConfirmResult.Posted("pending-80k"), first)
        assertEquals(BigInteger.valueOf(230_000), spent())
        assertEquals(0, ledger.pendingCount().first().ok())
        assertEquals(emptyList<Any>(), pending.pending.first().ok())
        assertEquals(4, transactionCount())
        // Khoản ghi mang nguồn QR và dùng đúng ID của khoản chờ.
        val record = history.records().first().ok().single { it.transaction.id == "pending-80k" }
        assertEquals("QR", record.origin)
        assertEquals(80_000L, record.transaction.amountVnd)
    }

    @Test
    fun repeatedConfirmsNeverPostASecondTransaction() = runBlocking {
        acceptanceSet()
        pending.save(qr()).ok()

        repeat(5) { pending.confirm("pending-80k").ok() }

        assertEquals(BigInteger.valueOf(230_000), spent())
        assertEquals(4, transactionCount())
        assertEquals(PendingConfirmResult.AlreadyHandled, pending.confirm("pending-80k").ok())
    }

    @Test
    fun concurrentConfirmsPostExactlyOneTransaction() = runBlocking {
        acceptanceSet()
        pending.save(qr()).ok()

        val results = (1..12).map { async { pending.confirm("pending-80k").ok() } }.awaitAll()

        assertEquals(1, results.count { it is PendingConfirmResult.Posted })
        assertEquals(11, results.count { it == PendingConfirmResult.AlreadyHandled })
        assertEquals(BigInteger.valueOf(230_000), spent())
        assertEquals(4, transactionCount())
    }

    @Test
    fun savingTheSamePendingAgainKeepsASingleEntry() = runBlocking {
        pending.save(qr()).ok()
        pending.save(qr(amount = 99_000)).ok()

        val items = pending.pending.first().ok()
        assertEquals(1, items.size)
        // Bản đầu được giữ, lần lưu lặp không ghi đè.
        assertEquals(80_000L, items.single().amountVnd)
    }

    @Test
    fun aPendingMissingItsCategoryOrAmountStaysPendingAndIsNotPosted() = runBlocking {
        pending.save(qr(id = "no-category", category = null)).ok()
        pending.save(qr(id = "no-amount", amount = null)).ok()

        assertEquals(PendingConfirmResult.Incomplete, pending.confirm("no-category").ok())
        assertEquals(PendingConfirmResult.Incomplete, pending.confirm("no-amount").ok())

        assertEquals(2, ledger.pendingCount().first().ok())
        assertEquals(0, transactionCount())
        assertTrue(pending.pending.first().ok().none { it.complete })
    }

    @Test
    fun aPendingWithACategoryOfTheOtherKindIsNotPosted() = runBlocking {
        pending.save(qr(id = "wrong-kind", category = "income-other")).ok()
        assertEquals(PendingConfirmResult.Incomplete, pending.confirm("wrong-kind").ok())
        assertEquals(1, ledger.pendingCount().first().ok())
        assertEquals(0, transactionCount())
    }

    @Test
    fun confirmingAnUnknownIdChangesNothing() = runBlocking {
        acceptanceSet()
        assertEquals(PendingConfirmResult.AlreadyHandled, pending.confirm("missing").ok())
        assertEquals(3, transactionCount())
    }

    @Test
    fun aDeletedConfirmedTransactionIsNotPostedAgainByALateConfirm() = runBlocking {
        acceptanceSet()
        pending.save(qr()).ok()
        pending.confirm("pending-80k").ok()
        history.delete("pending-80k").ok()
        assertEquals(BigInteger.valueOf(150_000), spent())

        // Xác nhận trễ sau khi đã xoá khoản: giữ kết quả hiện có, không ghi lại.
        assertEquals(PendingConfirmResult.AlreadyHandled, pending.confirm("pending-80k").ok())
        assertEquals(BigInteger.valueOf(150_000), spent())
        assertEquals(3, transactionCount())
    }

    @Test
    fun aPendingSurvivesClosingAndReopeningTheDatabaseAndIsConfirmedOnce() = runBlocking {
        // Dùng tệp thật để mô phỏng đóng hẳn app rồi mở lại: mỗi lần là một kết nối Room mới.
        val name = "pending-reopen-test.db"
        val file = File(context.noBackupFilesDir, name)
        context.deleteDatabase(file.absolutePath)
        fun open() = Room.databaseBuilder(context, LedgerDatabase::class.java, file.absolutePath).build()
        try {
            val first = open()
            ManualEntryRepositoryImpl(first, clock).seedCategories().ok()
            PendingRepositoryImpl(first, clock).save(qr()).ok()
            first.close()

            val second = open()
            val afterReopen = PendingRepositoryImpl(second, clock)
            assertEquals(listOf("pending-80k"), afterReopen.pending.first().ok().map { it.id })
            assertEquals(PendingConfirmResult.Posted("pending-80k"), afterReopen.confirm("pending-80k").ok())
            second.close()

            val third = open()
            val afterSecondReopen = PendingRepositoryImpl(third, clock)
            assertEquals(emptyList<Any>(), afterSecondReopen.pending.first().ok())
            assertEquals(PendingConfirmResult.AlreadyHandled, afterSecondReopen.confirm("pending-80k").ok())
            assertEquals(1, HistoryRepositoryImpl(third).records().first().ok().size)
            third.close()
        } finally {
            File(file.absolutePath).delete()
            File(file.absolutePath + "-wal").delete()
            File(file.absolutePath + "-shm").delete()
        }
    }
}
