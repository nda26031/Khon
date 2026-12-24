package com.khonsaving.domain.ledger.usecase

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryFilter
import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.PostedTransaction
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchHistoryTest {
    private val records = listOf(
        record("food", 50_000, "Cà phê ở đường Đinh", EntryKind.EXPENSE, "2025-12-17"),
        record("salary", 50_000, "Thưởng", EntryKind.INCOME, "2025-12-17"),
        record("travel", 150_000, "Taxi", EntryKind.EXPENSE, "2025-12-16"),
    )

    @Test
    fun acceptsVietnameseCurrencyFormatsWithoutMatchingPartOfAnAmount() {
        for (query in listOf("50000", "50.000 đ", "50,000 VND", "+50 000", "−50.000₫")) {
            assertEquals(listOf("food", "salary"), ids(query))
        }
        assertEquals(emptyList<String>(), ids("5000"))
        assertNull(historyAmount("50.00"))
        assertNull(historyAmount("+−50.000"))
        assertNull(historyAmount("9.223.372.036.854.775.808"))
    }

    @Test
    fun findsVietnameseNotesWithoutDiacriticsAndIntersectsDateKindAndCategoryFilters() {
        assertEquals(listOf("food"), ids("CA PHE O DUONG DINH"))
        val filter = HistoryFilter(EntryKind.EXPENSE, "2025-12-17", "2025-12-17", setOf("food"))
        assertEquals(listOf("food"), ids("50.000", filter))
        assertEquals(emptyList<String>(), ids("taxi", filter))
        assertEquals(BigInteger.valueOf(50_000), searchHistory(records, "").first().spent)
    }

    private fun ids(query: String, filter: HistoryFilter = HistoryFilter()) =
        searchHistory(records, query, filter).flatMap { day -> day.records.map { it.transaction.id } }

    private fun record(id: String, amount: Long, note: String, kind: EntryKind, date: String) =
        HistoryRecord(PostedTransaction(id, kind, amount, date, 500), id, id, "grid", "other", note, "MANUAL", 1)
}
