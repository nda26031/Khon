package com.khonsaving.feature.home.presentation

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.LedgerOverview
import com.khonsaving.domain.ledger.model.ledgerCalendar
import java.util.Calendar

/** Tháng đang xem trên Trang chủ (`month` từ 1 đến 12). */
internal data class HomeMonth(val year: Int, val month: Int)

internal fun Calendar.toHomeMonth() = HomeMonth(get(Calendar.YEAR), get(Calendar.MONTH) + 1)

internal fun HomeMonth.toCalendar(): Calendar = ledgerCalendar().apply { set(year, month - 1, 1) }

internal data class HomeState(
    val dateMillis: Long = ledgerCalendar().timeInMillis,
    val overview: LedgerOverview = LedgerOverview(),
    /** Tháng đang hiển thị: mặc định là tháng của hôm nay, hoặc tháng người dùng đã chọn. */
    val period: HomeMonth = ledgerCalendar().toHomeMonth(),
    val failed: Boolean = false,
    /** Đúng khi chưa có lần phát dữ liệu đầu tiên; màn hiện skeleton thay cho số 0. */
    val loading: Boolean = true,
    /** Số khoản đang chờ xác nhận; chưa có nguồn dữ liệu nên luôn bằng 0 cho tới khi làm F06. */
    val pendingCount: Int = 0,
)

internal sealed interface HomeIntent {
    data class OpenEntry(val kind: EntryKind) : HomeIntent
    data object OpenHistory : HomeIntent
    data class OpenRecord(val id: String) : HomeIntent
    data object OpenMyQr : HomeIntent
    data object OpenPending : HomeIntent
    data object OpenCategories : HomeIntent
    /** Chọn tháng để xem; `null` quay về tháng hiện tại và tự theo ngày thực. */
    data class SelectMonth(val month: HomeMonth?) : HomeIntent
    data object Retry : HomeIntent
}

internal sealed interface HomeEffect {
    data class OpenEntry(val kind: EntryKind) : HomeEffect
    data object OpenHistory : HomeEffect
    data class OpenRecord(val id: String) : HomeEffect
    data object OpenMyQr : HomeEffect
    data object OpenPending : HomeEffect
    data object OpenCategories : HomeEffect
}
