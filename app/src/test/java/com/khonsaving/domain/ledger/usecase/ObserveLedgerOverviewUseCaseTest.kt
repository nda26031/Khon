package com.khonsaving.domain.ledger.usecase

import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.PostedTransaction
import com.khonsaving.domain.ledger.model.RecentTransaction
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.repository.LedgerRepository
import java.math.BigInteger
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveLedgerOverviewUseCaseTest {
    private fun <T> AppResult<T>.ok(): T = (this as AppResult.Success).value

    private val currentExpense = PostedTransaction("one", EntryKind.EXPENSE, 50_000, "2025-12-31", 500)
    private val earlierExpense = PostedTransaction("two", EntryKind.EXPENSE, 25_000, "2025-12-30", 500)
    private val income = PostedTransaction("three", EntryKind.INCOME, 100_000, "2025-12-31", 500)
    private val novemberExpense = PostedTransaction("four", EntryKind.EXPENSE, 400_000, "2025-11-15", 500)
    private val novemberIncome = PostedTransaction("five", EntryKind.INCOME, 1_000_000, "2025-11-02", 500)
    private val recent = listOf(RecentTransaction(currentExpense, "Ăn uống", "food", "food"))

    /** Kho giả lọc theo khoảng ngày `[start, end)` như truy vấn thật. */
    private val repository = object : LedgerRepository {
        private val all = listOf(currentExpense, earlierExpense, income, novemberExpense, novemberIncome)

        override fun recent(limit: Int) = flowOf<AppResult<List<RecentTransaction>>>(AppResult.Success(recent)).also { assertEquals(4, limit) }

        override fun postedBetween(start: String, end: String) = flowOf<AppResult<List<PostedTransaction>>>(
            AppResult.Success(all.filter { it.transactionDate >= start && it.transactionDate < end }),
        )

        override fun pendingCount() = flowOf<AppResult<Int>>(AppResult.Success(3))
    }

    @Test
    fun keepsTheCalendarMonthAndOnlyCountsTodaysExpensesInTheDailyTotal() = runBlocking {
        val today = ledgerCalendar().apply { set(2025, Calendar.DECEMBER, 31) }

        val overview = ObserveLedgerOverviewUseCase(repository)(today).first().ok()

        assertEquals(BigInteger.valueOf(25_000), overview.balance)
        assertEquals(BigInteger.valueOf(50_000), overview.todaySpent)
        assertEquals(BigInteger.valueOf(75_000), overview.monthSpent)
        assertEquals(recent, overview.recent)
        // Số khoản chờ đi cùng tổng quan, không làm đổi số dư hay chi tiêu.
        assertEquals(3, overview.pendingCount)
    }

    @Test
    fun viewingAnotherMonthChangesBalanceAndMonthlySpendingButNotTodaysSpending() = runBlocking {
        val today = ledgerCalendar().apply { set(2025, Calendar.DECEMBER, 31) }
        val november = ledgerCalendar().apply { set(2025, Calendar.NOVEMBER, 1) }

        val overview = ObserveLedgerOverviewUseCase(repository)(today, november).first().ok()

        assertEquals(BigInteger.valueOf(600_000), overview.balance)
        assertEquals(BigInteger.valueOf(400_000), overview.monthSpent)
        // "Hôm nay" vẫn là chi tiêu của ngày thực 31/12, không phải của tháng 11.
        assertEquals(BigInteger.valueOf(50_000), overview.todaySpent)
    }

    @Test
    fun monthWithoutTransactionsIsZeroButTodayStaysReal() = runBlocking {
        val today = ledgerCalendar().apply { set(2025, Calendar.DECEMBER, 31) }
        val october = ledgerCalendar().apply { set(2025, Calendar.OCTOBER, 1) }

        val overview = ObserveLedgerOverviewUseCase(repository)(today, october).first().ok()

        assertEquals(BigInteger.ZERO, overview.balance)
        assertEquals(BigInteger.ZERO, overview.monthSpent)
        assertEquals(BigInteger.valueOf(50_000), overview.todaySpent)
    }

    @Test
    fun anyFailingSourceTurnsTheWholeOverviewIntoAFailureInsteadOfPartialNumbers() = runBlocking {
        val today = ledgerCalendar().apply { set(2025, Calendar.DECEMBER, 31) }
        val storage = AppError.Storage()
        val failing = object : LedgerRepository {
            override fun recent(limit: Int) = flowOf<AppResult<List<RecentTransaction>>>(AppResult.Success(recent))
            override fun postedBetween(start: String, end: String) =
                flowOf<AppResult<List<PostedTransaction>>>(AppResult.Failure(storage))
            override fun pendingCount() = flowOf<AppResult<Int>>(AppResult.Success(0))
        }

        val result = ObserveLedgerOverviewUseCase(failing)(today).first()

        assertTrue(result is AppResult.Failure)
        assertEquals(storage, (result as AppResult.Failure).error)
    }

    @Test
    fun aFailingPendingCountAlsoFailsTheOverview() = runBlocking {
        val today = ledgerCalendar().apply { set(2025, Calendar.DECEMBER, 31) }
        val storage = AppError.Storage()
        val failing = object : LedgerRepository {
            override fun recent(limit: Int) = flowOf<AppResult<List<RecentTransaction>>>(AppResult.Success(recent))
            override fun postedBetween(start: String, end: String) =
                flowOf<AppResult<List<PostedTransaction>>>(AppResult.Success(emptyList()))
            override fun pendingCount() = flowOf<AppResult<Int>>(AppResult.Failure(storage))
        }

        val result = ObserveLedgerOverviewUseCase(failing)(today).first()

        assertEquals(storage, (result as AppResult.Failure).error)
    }
}
