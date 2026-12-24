package com.khonsaving.domain.ledger.usecase

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.ReportBar
import com.khonsaving.domain.ledger.model.ReportCalendarDay
import com.khonsaving.domain.ledger.model.ReportCategory
import com.khonsaving.domain.ledger.model.ReportComparison
import com.khonsaving.domain.ledger.model.ReportPeriod
import com.khonsaving.domain.ledger.model.ReportRange
import com.khonsaving.domain.ledger.model.ReportSummary
import com.khonsaving.domain.ledger.model.ledgerDate
import java.math.BigInteger
import java.util.Calendar

private const val TREND_MONTHS = 6

/** Ngày đầu của kỳ chứa [today], dịch đi [offset] kỳ (số âm là quá khứ). */
internal fun reportAnchor(period: ReportPeriod, today: Calendar, offset: Int): Calendar {
    val anchor = (today.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    when (period) {
        ReportPeriod.Week -> {
            anchor.add(Calendar.DAY_OF_MONTH, -((anchor.get(Calendar.DAY_OF_WEEK) + 5) % 7) + 7 * offset)
        }
        ReportPeriod.Month -> {
            anchor.set(Calendar.DAY_OF_MONTH, 1)
            anchor.add(Calendar.MONTH, offset)
        }
        ReportPeriod.Year -> {
            anchor.set(Calendar.DAY_OF_YEAR, 1)
            anchor.add(Calendar.YEAR, offset)
        }
    }
    return anchor
}

internal fun reportRange(period: ReportPeriod, anchor: Calendar): ReportRange {
    val end = (anchor.clone() as Calendar)
    when (period) {
        ReportPeriod.Week -> end.add(Calendar.DAY_OF_MONTH, 7)
        ReportPeriod.Month -> end.add(Calendar.MONTH, 1)
        ReportPeriod.Year -> end.add(Calendar.YEAR, 1)
    }
    val last = (end.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
    return ReportRange(anchor.ledgerDate(), end.ledgerDate(), last.ledgerDate())
}

/** Khoảng ngày cần tải để vẽ [period]: chế độ xem tháng cần thêm năm tháng liền trước. */
internal fun reportWindow(period: ReportPeriod, anchor: Calendar): ReportRange {
    val range = reportRange(period, anchor)
    if (period != ReportPeriod.Month) return range
    val start = (anchor.clone() as Calendar).apply { add(Calendar.MONTH, -(TREND_MONTHS - 1)) }
    return range.copy(start = start.ledgerDate())
}

internal fun buildReport(
    period: ReportPeriod,
    offset: Int,
    today: Calendar,
    records: List<HistoryRecord>,
): ReportSummary {
    val anchor = reportAnchor(period, today, offset)
    val range = reportRange(period, anchor)
    val todayDate = today.ledgerDate()
    val inRange = records.filter { it.transaction.transactionDate >= range.start && it.transaction.transactionDate < range.endExclusive }
    val expenses = inRange.filter { it.transaction.kind == EntryKind.EXPENSE }
    val spent = expenses.sum()
    val income = inRange.filter { it.transaction.kind == EntryKind.INCOME }.sum()
    val current = offset == 0
    val bars = when (period) {
        ReportPeriod.Week -> weekBars(expenses, anchor, if (current) todayDate else null)
        ReportPeriod.Month -> monthBars(records, anchor, TREND_MONTHS)
        ReportPeriod.Year -> yearBars(expenses, anchor, if (current) today.get(Calendar.MONTH) else null)
    }
    return ReportSummary(
        period = period,
        range = range,
        spent = spent,
        income = income,
        bars = bars,
        categories = categories(expenses, spent),
        hasData = inRange.isNotEmpty(),
        comparison = if (period == ReportPeriod.Month) comparison(records, anchor, if (current) today else null, spent) else null,
        asOfDate = if (period == ReportPeriod.Week && current) todayDate else null,
        monthlyAverage = if (period == ReportPeriod.Year) {
            val months = if (current) today.get(Calendar.MONTH) + 1 else 12
            spent.divide(BigInteger.valueOf(months.toLong()))
        } else null,
    )
}

/** Tổng chi theo ngày của một tháng, kèm mức đậm nhạt 0..3 so với ngày chi nhiều nhất. */
internal fun buildCalendar(records: List<HistoryRecord>): List<ReportCalendarDay> {
    val byDate = records.filter { it.transaction.kind == EntryKind.EXPENSE }
        .groupBy { it.transaction.transactionDate }
        .mapValues { (_, day) -> day.sum() }
        .filterValues { it.signum() > 0 }
    val max = byDate.values.maxOrNull() ?: return emptyList()
    return byDate.toSortedMap().map { (date, amount) ->
        val level = when {
            amount == max -> 3
            amount.shiftLeft(1) < max -> 1
            else -> 2
        }
        ReportCalendarDay(date, amount, level)
    }
}

private fun List<HistoryRecord>.sum(): BigInteger =
    fold(BigInteger.ZERO) { total, record -> total + BigInteger.valueOf(record.transaction.amountVnd) }

private fun weekBars(expenses: List<HistoryRecord>, monday: Calendar, today: String?): List<ReportBar> {
    val days = List(7) { index ->
        val date = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, index) }.ledgerDate()
        date to expenses.filter { it.transaction.transactionDate == date }.sum()
    }
    val highlight = today?.let { date -> days.indexOfFirst { it.first == date } } ?: peak(days.map { it.second })
    return days.mapIndexed { index, (_, amount) -> ReportBar(index, amount, index == highlight) }
}

private fun monthBars(records: List<HistoryRecord>, anchor: Calendar, count: Int): List<ReportBar> =
    List(count) { step ->
        val first = (anchor.clone() as Calendar).apply { add(Calendar.MONTH, step - (count - 1)) }
        val next = (first.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        val amount = records.filter {
            it.transaction.kind == EntryKind.EXPENSE &&
                it.transaction.transactionDate >= first.ledgerDate() && it.transaction.transactionDate < next.ledgerDate()
        }.sum()
        ReportBar(first.get(Calendar.MONTH) + 1, amount, step == count - 1)
    }

private fun yearBars(expenses: List<HistoryRecord>, january: Calendar, currentMonth: Int?): List<ReportBar> {
    val totals = List(12) { month ->
        val first = (january.clone() as Calendar).apply { set(Calendar.MONTH, month) }
        val next = (first.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        expenses.filter { it.transaction.transactionDate >= first.ledgerDate() && it.transaction.transactionDate < next.ledgerDate() }.sum()
    }
    val highlight = currentMonth ?: peak(totals)
    return totals.mapIndexed { index, amount -> ReportBar(index + 1, amount, index == highlight) }
}

private fun peak(amounts: List<BigInteger>): Int {
    val max = amounts.maxOrNull() ?: return -1
    return if (max.signum() > 0) amounts.indexOf(max) else -1
}

private fun categories(expenses: List<HistoryRecord>, total: BigInteger): List<ReportCategory> {
    if (total.signum() == 0) return emptyList()
    return expenses.groupBy { it.categoryId }.map { (id, rows) ->
        val amount = rows.sum()
        val percent = amount.multiply(BigInteger.valueOf(100)).add(total.shiftRight(1)).divide(total).toInt()
        ReportCategory(id, rows.first().categoryName, rows.first().categoryIcon, rows.first().categoryColor, amount, percent)
    }.sortedWith(compareByDescending<ReportCategory> { it.amount }.thenBy { it.name })
}

/** Tháng hiện tại: ngày 1..hôm nay so với đúng các ngày đó của tháng trước. Tháng đã qua: cả tháng so với cả tháng. */
private fun comparison(records: List<HistoryRecord>, anchor: Calendar, today: Calendar?, spent: BigInteger): ReportComparison? {
    val previousFirst = (anchor.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
    val length = previousFirst.getActualMaximum(Calendar.DAY_OF_MONTH)
    val lastDay = minOf(today?.get(Calendar.DAY_OF_MONTH) ?: length, length)
    val from = previousFirst.ledgerDate()
    val through = (previousFirst.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, lastDay) }.ledgerDate()
    val previous = records.filter {
        it.transaction.kind == EntryKind.EXPENSE && it.transaction.transactionDate in from..through
    }.sum()
    return previous.takeIf { it.signum() > 0 }?.let { ReportComparison(it, from, through) }
}
