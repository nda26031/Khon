package com.khonsaving.domain.ledger.usecase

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
import org.junit.Test

class ObserveLedgerOverviewUseCaseTest {
    @Test
    fun keepsTheCalendarMonthAndOnlyCountsTodaysExpensesInTheDailyTotal() = runBlocking {
        val today = ledgerCalendar().apply { set(2025, Calendar.DECEMBER, 31) }
        val currentExpense = PostedTransaction("one", EntryKind.EXPENSE, 50_000, "2025-12-31", 500)
        val earlierExpense = PostedTransaction("two", EntryKind.EXPENSE, 25_000, "2025-12-30", 500)
        val income = PostedTransaction("three", EntryKind.INCOME, 100_000, "2025-12-31", 500)
        val recent = listOf(RecentTransaction(currentExpense, "Ăn uống", "food", "food"))
        val repository = object : LedgerRepository {
            override fun recent(limit: Int) = flowOf(recent).also { assertEquals(4, limit) }

            override fun postedBetween(start: String, end: String) = flowOf(
                listOf(currentExpense, earlierExpense, income),
            ).also {
                assertEquals("2025-12-01", start)
                assertEquals("2026-01-01", end)
            }
        }

        val overview = ObserveLedgerOverviewUseCase(repository)(today).first()

        assertEquals(BigInteger.valueOf(25_000), overview.balance)
        assertEquals(BigInteger.valueOf(50_000), overview.todaySpent)
        assertEquals(BigInteger.valueOf(75_000), overview.monthSpent)
        assertEquals(recent, overview.recent)
    }
}
