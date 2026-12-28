package com.khonsaving.core.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.khonsaving.R
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import java.text.NumberFormat
import java.util.Locale

private val vietnamese = Locale.forLanguageTag("vi-VN")

internal fun formatVnd(amount: Number): String = NumberFormat.getIntegerInstance(vietnamese).format(amount)

@Composable
internal fun dateAndTime(date: String, minute: Int): String {
    val clock = String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)
    if (date == ledgerCalendar().ledgerDate()) return stringResource(R.string.entry_today_at, clock)
    val calendarDate = date.split('-').asReversed().joinToString("/")
    return stringResource(R.string.entry_date_at, calendarDate, clock)
}

/** Số tài khoản chia nhóm bốn ký tự cho dễ đối chiếu bằng mắt: `10203344556` thành `1020 3344 556`. */
internal fun formatAccount(account: String): String = account.chunked(4).joinToString(" ")
