package com.khonsaving.feature.report.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.khonsaving.R
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.domain.ledger.model.ReportPeriod
import com.khonsaving.domain.ledger.model.ReportSummary
import com.khonsaving.domain.ledger.model.ledgerCalendar
import java.math.BigInteger
import java.util.Calendar
import java.util.Locale

private val vietnamese = Locale.forLanguageTag("vi-VN")

/** Thứ Hai = 0 … Chủ nhật = 6, tính từ ngày sổ `YYYY-MM-DD`. */
internal fun weekdayIndex(date: String): Int {
    val (year, month, day) = date.split('-').map(String::toInt)
    val calendar = ledgerCalendar().apply { clear(); set(year, month - 1, day) }
    return (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
}

internal fun dayOfMonth(date: String): Int = date.substring(8, 10).toInt()
internal fun monthOfYear(date: String): Int = date.substring(5, 7).toInt()
internal fun yearOf(date: String): Int = date.substring(0, 4).toInt()
internal fun dayAndMonth(date: String): String = "%02d/%02d".format(Locale.ROOT, dayOfMonth(date), monthOfYear(date))

@Composable
internal fun money(amount: BigInteger): String = stringResource(R.string.home_currency, formatVnd(amount))

@Composable
internal fun periodTitle(summary: ReportSummary): String = when (summary.period) {
    ReportPeriod.Week -> stringResource(
        R.string.report_week_title, dayAndMonth(summary.range.start), dayAndMonth(summary.range.lastDay),
    )
    ReportPeriod.Month -> stringResource(R.string.report_month_title, monthOfYear(summary.range.start), yearOf(summary.range.start))
    ReportPeriod.Year -> stringResource(R.string.report_year_title, yearOf(summary.range.start))
}

@Composable
internal fun monthTitle(monthStart: String): String =
    stringResource(R.string.report_month_title, monthOfYear(monthStart), yearOf(monthStart))

/** 0 → "0", 165 000 → "165k", 2 100 000 → "2,1tr". */
@Composable
internal fun compactAmount(amount: BigInteger): String {
    val value = amount.toDouble()
    return when {
        amount.signum() == 0 -> "0"
        value >= 1_000_000 -> stringResource(
            R.string.report_unit_million, String.format(vietnamese, "%.1f", value / 1_000_000).removeSuffix(",0"),
        )
        value >= 1_000 -> stringResource(R.string.report_unit_thousand, (value / 1_000).toLong().toString())
        else -> amount.toString()
    }
}

@Composable
internal fun barLabel(period: ReportPeriod, unit: Int): String = when (period) {
    ReportPeriod.Week -> stringArrayResource(R.array.report_weekdays_short)[unit]
    ReportPeriod.Month -> stringResource(R.string.report_month_short, unit)
    ReportPeriod.Year -> unit.toString()
}

@Composable
internal fun weekdayName(date: String): String = stringArrayResource(R.array.report_weekdays_long)[weekdayIndex(date)]
