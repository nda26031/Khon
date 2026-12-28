package com.khonsaving.feature.scan.presentation

import com.khonsaving.domain.qr.model.DamagedReason
import com.khonsaving.domain.qr.model.UnsupportedReason
import com.khonsaving.domain.qr.model.VietQrPayment

/** Vì sao lần đọc này chưa dùng được; mỗi loại có lời giải thích và hướng đi tiếp riêng. */
internal sealed interface ScanProblem {
    data class Damaged(val reason: DamagedReason) : ScanProblem
    data class Unsupported(val reason: UnsupportedReason) : ScanProblem

    /** Ảnh mở được nhưng không có mã QR. */
    data object NoCodeInImage : ScanProblem

    /** Không mở hoặc không giải mã được ảnh. */
    data object ImageUnreadable : ScanProblem
}

internal sealed interface ScanPhase {
    /** Đang chờ camera đọc mã; chỉ trong pha này kết quả camera mới được nhận. */
    data object Scanning : ScanPhase

    /** Đang giải mã ảnh người dùng vừa chọn. */
    data object ReadingImage : ScanPhase
    data class Problem(val problem: ScanProblem) : ScanPhase

    /**
     * Đã đọc được mã hợp lệ và đang chuyển sang màn Thanh toán QR. Khung hình camera trong lúc này bị bỏ qua để
     * một mã không mở hai màn Thanh toán; về lại màn quét thì chuyển về [Scanning].
     */
    data object Opening : ScanPhase

    /** Ảnh có từ hai mã VietQR hợp lệ: người dùng chọn một mã. */
    data class Choosing(val choices: List<VietQrPayment>) : ScanPhase
}

internal data class ScanState(
    val phase: ScanPhase = ScanPhase.Scanning,
    /** Có nhiều mã VietQR hợp lệ trong khung ngắm: nhắc người dùng đưa chỉ một mã vào khung. */
    val crowded: Boolean = false,
)

internal sealed interface ScanIntent {
    /** Các mã QR camera thấy trong khung ngắm ở một khung hình; rỗng khi không có mã nào trong khung. */
    data class CodesSeen(val raws: List<String>) : ScanIntent

    /** Chọn một trong các mã khi ảnh có nhiều mã VietQR hợp lệ. */
    data class Choose(val index: Int) : ScanIntent

    /** Người dùng chọn một ảnh để đọc mã. */
    data class ImagePicked(val uri: String) : ScanIntent

    /** Màn quét hiện lại (ví dụ thoát khỏi màn Thanh toán): sẵn sàng quét mã mới. */
    data object Resume : ScanIntent

    /** Đóng bảng kết quả hoặc lỗi và quay lại quét. */
    data object Dismiss : ScanIntent
}

internal sealed interface ScanEffect {
    /** Đã đọc được một mã VietQR hợp lệ: mở màn Thanh toán QR với phiên [sessionId]. */
    data class OpenPayment(val sessionId: String) : ScanEffect
}
