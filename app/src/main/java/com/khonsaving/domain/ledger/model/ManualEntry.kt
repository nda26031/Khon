package com.khonsaving.domain.ledger.model

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

internal const val MAX_AMOUNT_VND = 999_999_999_999L
internal const val MAX_NOTE_LENGTH = 200
internal const val MAX_CATEGORY_LENGTH = 30

internal data class ManualEntry(
    val id: String,
    val kind: EntryKind,
    val amountVnd: Long,
    val categoryId: String,
    val date: String,
    val minuteOfDay: Int,
    val note: String,
)

internal fun EntryKind.defaultCategoryId() = when (this) {
    EntryKind.EXPENSE -> "expense-other"
    EntryKind.INCOME -> "income-other"
}

internal fun appendAmount(amount: Long, digits: String): Long? =
    ("$amount$digits").trimStart('0').ifEmpty { "0" }.toLongOrNull()
        ?.takeIf { it in 0..MAX_AMOUNT_VND }

internal fun ledgerCalendar(now: Long = System.currentTimeMillis()): Calendar =
    Calendar.getInstance(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"), Locale.ROOT).apply {
        timeInMillis = now
    }

internal fun ledgerDate(year: Int, month: Int, day: Int): String =
    String.format(Locale.ROOT, "%04d-%02d-%02d", year, month, day)

internal fun Calendar.ledgerDate(): String =
    ledgerDate(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))

internal fun Calendar.minuteOfDay(): Int = get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE)

internal fun ManualEntry.hasValidFields(today: String): Boolean =
    amountVnd in 1..MAX_AMOUNT_VND &&
        note.length <= MAX_NOTE_LENGTH &&
        minuteOfDay in 0 until 24 * 60 &&
        date <= today && isLedgerDate(date)

internal fun isLedgerDate(date: String): Boolean {
    if (!date.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}"))) return false
    val (year, month, day) = date.split('-').map(String::toInt)
    return runCatching {
        ledgerCalendar().apply {
            clear()
            isLenient = false
            set(year, month - 1, day)
        }.timeInMillis
    }.isSuccess
}
