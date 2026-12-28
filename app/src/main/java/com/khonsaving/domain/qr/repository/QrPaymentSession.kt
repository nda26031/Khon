package com.khonsaving.domain.qr.repository

import com.khonsaving.domain.qr.model.VietQrPayment

/**
 * Giữ mã QR vừa đọc trong bộ nhớ cho tới khi người dùng xong màn Thanh toán QR.
 * Cố ý không ghi xuống đĩa: số tài khoản nhận không được lưu trong khoản chờ, nhật ký hay cơ sở dữ liệu.
 * Hệ quả: nếu Android đóng tiến trình giữa chừng thì phiên mất và người dùng quét lại.
 */
internal interface QrPaymentSession {
    /** Mở một phiên mới cho [payment] và trả ID dùng làm ID khoản chờ (lưu lặp cùng ID không tạo hai khoản). */
    fun open(payment: VietQrPayment): String

    /** Mã của phiên [id]; `null` khi phiên đã đóng hoặc đã mất cùng tiến trình. */
    fun get(id: String): VietQrPayment?

    /** Bỏ mã khỏi bộ nhớ. */
    fun close(id: String)
}
