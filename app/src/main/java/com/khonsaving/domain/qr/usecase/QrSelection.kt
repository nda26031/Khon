package com.khonsaving.domain.qr.usecase

import com.khonsaving.domain.qr.model.QrParseResult
import com.khonsaving.domain.qr.model.VietQrPayment

/** Cách chọn mã khi một khung hình hoặc một ảnh có thể chứa nhiều mã QR. */
internal sealed interface QrSelection {
    /** Không có mã nào. */
    data object NoCode : QrSelection

    /** Chỉ có một mã đáng xét: mã duy nhất, hoặc đúng một mã VietQR hợp lệ giữa nhiều mã. */
    data class One(val raw: String) : QrSelection

    /** Có từ hai mã VietQR hợp lệ khác nhau. Khôn không tự chọn thay người dùng, vì chọn nhầm là chuyển nhầm người nhận. */
    data class Several(val choices: List<VietQrPayment>) : QrSelection
}

/**
 * Quy tắc chọn mã từ các chuỗi QR đọc được cùng lúc:
 * - chuỗi trùng nhau chỉ tính một;
 * - một mã duy nhất thì dùng mã đó, dù hợp lệ hay không, để người dùng biết vì sao mã không dùng được;
 * - nhiều mã mà chỉ một mã VietQR hợp lệ thì dùng mã đó, các mã còn lại (khuyến mãi, mã sản phẩm...) bị bỏ qua;
 * - từ hai mã VietQR hợp lệ khác nhau thì phải để người dùng chọn;
 * - nhiều mã mà không mã nào hợp lệ thì báo lỗi của mã hỏng trước, vì đó là mã người dùng có thể đang định quét.
 */
internal fun selectQr(raws: List<String>): QrSelection {
    val distinct = raws.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (distinct.isEmpty()) return QrSelection.NoCode
    if (distinct.size == 1) return QrSelection.One(distinct.single())
    val parsed = distinct.map { it to VietQrParser.parse(it) }
    // Hai chuỗi khác nhau nhưng cùng một khoản thanh toán chỉ tính một lựa chọn.
    val valid = parsed
        .mapNotNull { (raw, result) -> (result as? QrParseResult.Valid)?.let { raw to it.payment } }
        .distinctBy { it.second }
    return when {
        valid.size >= 2 -> QrSelection.Several(valid.map { it.second })
        valid.size == 1 -> QrSelection.One(valid.single().first)
        else -> QrSelection.One(parsed.firstOrNull { it.second is QrParseResult.Damaged }?.first ?: distinct.first())
    }
}
