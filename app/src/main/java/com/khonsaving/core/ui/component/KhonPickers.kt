package com.khonsaving.core.ui.component

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import java.util.Calendar

/** Hộp chọn ngày theo ngày sổ `yyyy-MM-dd`; không cho chọn ngày ở tương lai. */
internal fun showKhonDatePicker(context: Context, date: String, onPicked: (String) -> Unit) {
    val (year, month, day) = date.split('-').map(String::toInt)
    val today = ledgerCalendar()
    val dialog = DatePickerDialog(
        context,
        { _, y, m, d -> onPicked(ledgerDate(y, m + 1, d)) },
        year, month - 1, day,
    )
    dialog.datePicker.maxDate = Calendar.getInstance().apply {
        clear()
        set(today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
    }.timeInMillis
    dialog.show()
}

/** Hộp chọn giờ dạng 24 giờ; kết quả là số phút tính từ 00:00. */
internal fun showKhonTimePicker(context: Context, minuteOfDay: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, minute -> onPicked(hour * 60 + minute) },
        minuteOfDay / 60, minuteOfDay % 60, true,
    ).show()
}
