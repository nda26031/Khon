package com.khonsaving.domain.qr.model

/**
 * Các trường đọc được từ một mã VietQR chuyển khoản vào tài khoản (chuẩn NAPAS 247).
 * Chỉ chứa những gì mã thực sự có: trường thiếu là `null`, không bao giờ được điền thay hay suy đoán.
 * Số tài khoản giữ dạng chuỗi để không mất số 0 đầu; không ghi vào nhật ký hay lưu xuống máy.
 */
internal data class VietQrPayment(
    /** Mã BIN 6 số của ngân hàng nhận. */
    val bankBin: String,
    /** Số tài khoản nhận, dạng chuỗi. */
    val accountNumber: String,
    /** Số tiền (đồng) nếu mã có sẵn; mã tĩnh thường không có. */
    val amountVnd: Long?,
    /** Nội dung chuyển khoản (trường 62/08) nếu có. */
    val note: String?,
    /** Tên người nhận do mã tự khai (trường 59); chưa được xác minh, chỉ để người dùng đối chiếu. */
    val declaredName: String?,
    /** `true` với mã động (có thể dùng một lần), `false` với mã tĩnh. */
    val isDynamic: Boolean,
) {
    /** Tên ngân hàng theo danh mục có sẵn; `null` khi BIN không có trong danh mục. */
    val bankName: String? get() = ReceivingBankCatalog.nameOf(bankBin)
}

/** Lý do mã bị coi là hỏng: đọc được là mã EMV nhưng cấu trúc hoặc số liệu không toàn vẹn. */
internal enum class DamagedReason {
    /** Mã quá dài so với giới hạn của chuẩn. */
    TooLong,

    /** Cấu trúc trường-độ dài-giá trị bị cắt hoặc sai. */
    Structure,

    /** Có trường xuất hiện hai lần ở cùng cấp. */
    DuplicateField,

    /** Thiếu trường bắt buộc của chuẩn. */
    MissingField,

    /** Mã kiểm tra CRC không khớp nội dung: mã bị sửa hoặc chụp sai. */
    Checksum,

    /** Số tiền không phải số hợp lệ hoặc nằm ngoài giới hạn của Khôn. */
    Amount,

    /** BIN hoặc số tài khoản sai định dạng. */
    Account,
}

/** Lý do mã đọc được nhưng Khôn chưa hỗ trợ. */
internal enum class UnsupportedReason {
    /** Không phải mã thanh toán EMV (ví dụ đường dẫn, văn bản, mã sản phẩm). */
    NotPaymentCode,

    /** Mã thanh toán EMV nhưng không phải chuyển khoản VietQR (ví dụ mã cửa hàng của ví khác). */
    NotVietQr,

    /** Chuyển tới số thẻ, chưa hỗ trợ. */
    CardTransfer,

    /** Loại dịch vụ chuyển khoản khác với chuyển vào tài khoản. */
    UnknownService,

    /** Tiền tệ khác đồng Việt Nam. */
    Currency,

    /** Quốc gia khác Việt Nam. */
    Country,
}

/** Kết quả phân tích một chuỗi QR. Luôn trả một trong ba nhánh, không ném ngoại lệ. */
internal sealed interface QrParseResult {
    data class Valid(val payment: VietQrPayment) : QrParseResult
    data class Damaged(val reason: DamagedReason) : QrParseResult
    data class Unsupported(val reason: UnsupportedReason) : QrParseResult
}
