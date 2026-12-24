package com.khonsaving.domain.ledger.usecase

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.PostedTransaction
import com.khonsaving.domain.ledger.model.ReportPeriod
import com.khonsaving.domain.ledger.model.ledgerCalendar
import java.math.BigInteger
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildReportTest {
    // Thứ Năm 17/12/2026, cùng "hôm nay" với các màn báo cáo trong Figma.
    private val today = day(2026, 12, 17)

    private val records = listOf(
        expense("a", "2026-12-14", 165_000, "food"),
        expense("b", "2026-12-15", 222_000, "shop"),
        expense("c", "2026-12-16", 363_000, "shop"),
        income("d", "2026-12-16", 300_000),
        expense("e", "2026-11-05", 1_000_000, "shop"),
        expense("f", "2026-11-17", 780_000, "food"),
        expense("g", "2026-11-18", 500_000, "food"), // sau 17/11: nằm ngoài đoạn so sánh
        expense("h", "2026-07-01", 2_100_000, "shop"),
    )

    @Test
    fun weekCoversMondayToSundayAndHighlightsToday() {
        val report = buildReport(ReportPeriod.Week, 0, today, records)
        assertEquals("2026-12-14", report.range.start)
        assertEquals("2026-12-20", report.range.lastDay)
        assertEquals(BigInteger.valueOf(750_000), report.spent)
        assertEquals(listOf(165_000L, 222_000L, 363_000L, 0L, 0L, 0L, 0L), report.bars.map { it.amount.toLong() })
        assertEquals(3, report.bars.indexOfFirst { it.highlighted })
        assertEquals("2026-12-17", report.asOfDate)
        assertTrue(report.hasData)
    }

    @Test
    fun pastWeekHighlightsItsBusiestDayAndHasNoAsOfDate() {
        val report = buildReport(ReportPeriod.Week, -1, today, records + expense("w", "2026-12-08", 9_000, "food"))
        assertEquals("2026-12-07", report.range.start)
        assertEquals(1, report.bars.indexOfFirst { it.highlighted })
        assertNull(report.asOfDate)
    }

    @Test
    fun monthSumsSpendingAndIncomeAndComparesTheSameDaysOfLastMonth() {
        val report = buildReport(ReportPeriod.Month, 0, today, records)
        assertEquals(BigInteger.valueOf(750_000), report.spent)
        assertEquals(BigInteger.valueOf(300_000), report.income)
        val comparison = report.comparison!!
        assertEquals("2026-11-01", comparison.from)
        assertEquals("2026-11-17", comparison.through)
        assertEquals(BigInteger.valueOf(1_780_000), comparison.previousSpent)
        assertEquals(listOf(7, 8, 9, 10, 11, 12), report.bars.map { it.unit })
        assertEquals(2_100_000L, report.bars.first().amount.toLong())
        assertEquals(1_000_000L + 780_000 + 500_000, report.bars[4].amount.toLong())
        assertTrue(report.bars.last().highlighted)
    }

    @Test
    fun pastMonthComparesWholeMonthsAndOmitsAZeroPreviousPeriod() {
        val november = buildReport(ReportPeriod.Month, -1, today, records)
        assertEquals("2026-11-30", november.comparison?.through ?: "2026-11-30")
        assertNull(november.comparison) // Tháng 10 không có khoản chi
        val december = buildReport(ReportPeriod.Month, 0, today, records.filterNot { it.transaction.transactionDate.startsWith("2026-11") })
        assertNull(december.comparison)
    }

    @Test
    fun categoriesAreSortedByAmountWithRoundedPercentages() {
        val report = buildReport(ReportPeriod.Month, 0, today, records)
        assertEquals(listOf("shop", "food"), report.categories.map { it.id })
        assertEquals(listOf(585_000L, 165_000L), report.categories.map { it.amount.toLong() })
        assertEquals(listOf(78, 22), report.categories.map { it.percent })
    }

    @Test
    fun yearHasTwelveMonthsAndAveragesOverElapsedMonths() {
        val report = buildReport(ReportPeriod.Year, 0, today, records)
        assertEquals("2026-01-01", report.range.start)
        assertEquals(12, report.bars.size)
        assertEquals(11, report.bars.indexOfFirst { it.highlighted })
        assertEquals(BigInteger.valueOf(2_100_000), report.bars[6].amount)
        val total = BigInteger.valueOf(750_000 + 2_100_000 + 1_000_000 + 780_000 + 500_000)
        assertEquals(total, report.spent)
        assertEquals(total.divide(BigInteger.valueOf(12)), report.monthlyAverage)
        val lastYear = buildReport(ReportPeriod.Year, -1, today, records + expense("y", "2025-02-02", 12_000_000, "food"))
        assertEquals(BigInteger.valueOf(1_000_000), lastYear.monthlyAverage)
        assertEquals(1, lastYear.bars.indexOfFirst { it.highlighted })
    }

    @Test
    fun emptyPeriodHasNoDataEvenWhenOtherMonthsDo() {
        val january = buildReport(ReportPeriod.Month, 1, today, records)
        assertFalse(january.hasData)
        assertEquals(BigInteger.ZERO, january.spent)
        assertTrue(january.categories.isEmpty())
        assertEquals("2027-01-01", january.range.start)
        assertEquals(6, january.bars.size)
    }

    @Test
    fun incomeOnlyPeriodHasDataButNoCategories() {
        val report = buildReport(ReportPeriod.Month, 0, today, listOf(income("i", "2026-12-02", 5_000_000)))
        assertTrue(report.hasData)
        assertTrue(report.categories.isEmpty())
        assertEquals(BigInteger.valueOf(5_000_000), report.income)
    }

    @Test
    fun windowForMonthReachesFiveMonthsBack() {
        val window = reportWindow(ReportPeriod.Month, reportAnchor(ReportPeriod.Month, today, 0))
        assertEquals("2026-07-01", window.start)
        assertEquals("2027-01-01", window.endExclusive)
        assertEquals("2026-01-01", reportWindow(ReportPeriod.Year, reportAnchor(ReportPeriod.Year, today, 0)).start)
    }

    @Test
    fun weekCrossesMonthAndYearBoundaries() {
        val range = reportRange(ReportPeriod.Week, reportAnchor(ReportPeriod.Week, day(2027, 1, 1), 0))
        assertEquals("2026-12-28", range.start)
        assertEquals("2027-01-03", range.lastDay)
        assertEquals("2027-01-04", range.endExclusive)
    }

    @Test
    fun calendarLevelsGrowWithSpendingAndSkipDaysWithoutExpenses() {
        val days = buildCalendar(records.filter { it.transaction.transactionDate.startsWith("2026-12") })
        assertEquals(listOf("2026-12-14", "2026-12-15", "2026-12-16"), days.map { it.date })
        assertEquals(listOf(1, 2, 3), days.map { it.level })
        assertTrue(buildCalendar(listOf(income("i", "2026-12-02", 1))).isEmpty())
    }

    private fun day(year: Int, month: Int, dayOfMonth: Int): Calendar =
        ledgerCalendar().apply { clear(); set(year, month - 1, dayOfMonth, 12, 0, 0) }

    private fun expense(id: String, date: String, amount: Long, category: String) = record(id, date, amount, category, EntryKind.EXPENSE)

    private fun income(id: String, date: String, amount: Long) = record(id, date, amount, "salary", EntryKind.INCOME)

    private fun record(id: String, date: String, amount: Long, category: String, kind: EntryKind) = HistoryRecord(
        PostedTransaction(id, kind, amount, date, 600), category, category, "bag", category, "", "MANUAL", 1,
    )
}
