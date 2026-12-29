package com.khonsaving.domain.bank.repository

import kotlinx.coroutines.flow.StateFlow

/**
 * Khoản chờ vừa được bàn giao sang app ngân hàng. Chỉ giữ mã khoản chờ, mã app và thời điểm mở:
 * tuyệt đối không giữ số tài khoản, số tiền hay nội dung.
 */
internal data class PaymentHandoff(
    val pendingId: String,
    val appId: String,
    val openedAtMillis: Long,
    /** Cách rời Khôn: mở thẳng app, hay chỉ giao liên kết VietQR cho trình duyệt (chưa chắc app đã mở). */
    val via: HandoffVia = HandoffVia.App,
)

internal enum class HandoffVia { App, Link }

/**
 * Cầu nối sang F10 (trở lại sau thanh toán). Việc mở app thành công chỉ nói rằng người dùng đã rời Khôn,
 * không nói tiền đã chuyển; F10 phải hỏi người dùng rồi mới ghi sổ. Trạng thái nằm trong bộ nhớ,
 * nếu tiến trình bị huỷ thì khoản vẫn nằm ở Khoản chờ để xác nhận sau.
 */
internal interface PaymentHandoffTracker {
    val current: StateFlow<PaymentHandoff?>

    fun begin(handoff: PaymentHandoff)

    /** Xoá khi đã xử lý xong khoản [pendingId]; khoản khác đang theo dõi thì không bị đụng tới. */
    fun clear(pendingId: String)
}
