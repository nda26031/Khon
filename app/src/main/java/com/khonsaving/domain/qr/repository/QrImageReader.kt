package com.khonsaving.domain.qr.repository

/** Kết quả đọc mã QR từ một ảnh người dùng chọn. Chỉ lấy chuỗi thô; việc kiểm tra mã thuộc về bộ đọc VietQR. */
internal sealed interface QrImageReadResult {
    /** Tìm thấy ít nhất một mã QR; [codes] là nội dung chưa qua kiểm tra của mọi mã trong ảnh. */
    data class Found(val codes: List<String>) : QrImageReadResult

    /** Ảnh mở được nhưng không có mã QR nào. */
    data object NoCode : QrImageReadResult

    /** Không mở hoặc không giải mã được ảnh (tệp hỏng, không còn quyền đọc, quá lớn). */
    data object Unreadable : QrImageReadResult
}

internal interface QrImageReader {
    /** Đọc mã QR trong ảnh [uri]. Không bao giờ ném ngoại lệ ra ngoài, trừ khi coroutine bị huỷ. */
    suspend fun read(uri: String): QrImageReadResult
}
