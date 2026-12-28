package com.khonsaving.feature.scan.presentation

import com.khonsaving.core.result.AppError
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

/** Mã hợp lệ vừa đọc, kèm ID khoản chờ dành sẵn để bấm Lưu lặp không tạo hai khoản. */
internal data class ScanDetected(val payment: VietQrPayment, val pendingId: String)

internal sealed interface ScanPhase {
    /** Đang chờ camera đọc mã; chỉ trong pha này kết quả camera mới được nhận. */
    data object Scanning : ScanPhase

    /** Đang giải mã ảnh người dùng vừa chọn. */
    data object ReadingImage : ScanPhase
    data class Problem(val problem: ScanProblem) : ScanPhase
    data class Detected(val result: ScanDetected) : ScanPhase

    /** Ảnh có từ hai mã VietQR hợp lệ: người dùng chọn một mã. */
    data class Choosing(val choices: List<VietQrPayment>) : ScanPhase
}

internal data class ScanState(
    val phase: ScanPhase = ScanPhase.Scanning,
    val saving: Boolean = false,
    /** Có nhiều mã VietQR hợp lệ trong khung ngắm: nhắc người dùng đưa chỉ một mã vào khung. */
    val crowded: Boolean = false,
    /** Lỗi lưu khoản chờ gần nhất; hiện ngay trong bảng kết quả để thử lại. */
    val saveError: AppError? = null,
)

internal sealed interface ScanIntent {
    /** Các mã QR camera thấy trong khung ngắm ở một khung hình; rỗng khi không có mã nào trong khung. */
    data class CodesSeen(val raws: List<String>) : ScanIntent

    /** Chọn một trong các mã khi ảnh có nhiều mã VietQR hợp lệ. */
    data class Choose(val index: Int) : ScanIntent

    /** Người dùng chọn một ảnh để đọc mã. */
    data class ImagePicked(val uri: String) : ScanIntent

    /** Đóng bảng kết quả hoặc lỗi và quay lại quét. */
    data object Dismiss : ScanIntent

    /** Lưu mã vừa đọc thành khoản chờ. */
    data object Save : ScanIntent
}

internal sealed interface ScanEffect {
    /**
     * Mở danh sách khoản chờ. [alreadyWaiting] là `true` khi khoản này đã nằm sẵn trong danh sách từ trước
     * (bấm lưu lặp hoặc thử lại sau một lần lưu đã thành công), nên không phải khoản mới.
     */
    data class OpenPending(val alreadyWaiting: Boolean) : ScanEffect

    /** Mã này đã được ghi vào sổ hoặc đã huỷ trước đó: không tạo lại khoản chờ và không mở danh sách. */
    data object AlreadyHandled : ScanEffect
}
