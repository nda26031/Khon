package com.khonsaving.feature.home.presentation

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.LedgerOverview
import com.khonsaving.domain.ledger.model.ledgerCalendar

internal data class HomeState(
    val dateMillis: Long = ledgerCalendar().timeInMillis,
    val overview: LedgerOverview = LedgerOverview(),
    val failed: Boolean = false,
    /** Đúng khi chưa có lần phát dữ liệu đầu tiên; màn hiện skeleton thay cho số 0. */
    val loading: Boolean = true,
    /** Số khoản đang chờ xác nhận; chưa có nguồn dữ liệu nên luôn bằng 0 cho tới khi làm F06. */
    val pendingCount: Int = 0,
)

internal sealed interface HomeIntent {
    data class OpenEntry(val kind: EntryKind) : HomeIntent
    data object OpenHistory : HomeIntent
    data object OpenShortcut : HomeIntent
    data object Retry : HomeIntent
}

internal sealed interface HomeEffect {
    data class OpenEntry(val kind: EntryKind) : HomeEffect
    data object OpenHistory : HomeEffect
    data object OpenShortcut : HomeEffect
}
