package com.khonsaving.feature.payment.presentation

import com.khonsaving.core.result.AppError
import com.khonsaving.domain.bank.repository.HandoffVia
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingProblem
import com.khonsaving.domain.ledger.model.isReady
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.problems

/**
 * Màn "Bạn đã trả chưa?" hiện khi người dùng quay lại Khôn sau khi rời sang app ngân hàng.
 * Quay lại không phải bằng chứng đã thanh toán: màn này chỉ hỏi, không bao giờ tự ghi.
 */
internal data class PaymentReturnState(
    val loading: Boolean = true,
    /** Khoản chờ vừa bàn giao; `null` khi chưa đọc xong hoặc khoản đã biến mất. */
    val item: PendingItem? = null,
    /** Mã app đã mở, để hiện tên app. */
    val appId: String? = null,
    val via: HandoffVia = HandoffVia.App,
    val loadError: AppError? = null,
    val today: String = ledgerCalendar().ledgerDate(),
    /** Đang ghi hoặc huỷ: khoá nút để bấm lặp không gửi thêm lệnh. */
    val busy: Boolean = false,
    val askCancel: Boolean = false,
) {
    val problems: Set<PendingProblem> get() = item?.problems(today).orEmpty()
    val ready: Boolean get() = item?.isReady(today) == true
}

internal sealed interface PaymentReturnIntent {
    data object Confirm : PaymentReturnIntent
    data object Later : PaymentReturnIntent
    data object AskCancel : PaymentReturnIntent
    data object ConfirmCancel : PaymentReturnIntent
    data object DismissCancel : PaymentReturnIntent
}

internal sealed interface PaymentReturnEffect {
    /** Đã ghi vào sổ đúng một giao dịch. */
    data class Posted(val amountVnd: Long) : PaymentReturnEffect

    /** Giữ khoản ở danh sách chờ; mở Khoản chờ để xử lý sau. */
    data object Later : PaymentReturnEffect
    data object Cancelled : PaymentReturnEffect

    /** Khoản đã được ghi hoặc huỷ ở nơi khác: không ghi thêm. */
    data object AlreadyHandled : PaymentReturnEffect

    /** Không còn khoản nào để hỏi (bộ theo dõi trống hoặc khoản đã biến mất); chỉ đóng màn. */
    data object Gone : PaymentReturnEffect
    data class Incomplete(val problems: Set<PendingProblem>) : PaymentReturnEffect
    data class Failed(val error: AppError) : PaymentReturnEffect
}
