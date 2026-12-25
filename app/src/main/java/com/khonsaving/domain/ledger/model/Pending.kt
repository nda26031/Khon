package com.khonsaving.domain.ledger.model

/** Nguồn tạo ra khoản chờ: quét QR hoặc đọc thông báo ngân hàng. */
internal enum class PendingSource { QR, NOTIFICATION }

/**
 * Khoản đang chờ người dùng xác nhận. Chưa là giao dịch nên không tính vào tổng thu, chi hay báo cáo.
 * Các trường có thể thiếu vì khoản tạo từ QR hoặc thông báo chưa chắc đủ thông tin.
 */
internal data class PendingItem(
    val id: String,
    val source: PendingSource,
    val kind: EntryKind?,
    val amountVnd: Long?,
    val date: String?,
    val minuteOfDay: Int?,
    val categoryId: String?,
    val categoryName: String?,
    /** Tên người nhận hoặc nội dung ngắn để nhận ra khoản; rỗng khi nguồn không có. */
    val title: String,
) {
    /** Đủ loại, số tiền, thời gian và danh mục để ghi vào sổ ngay, không cần bổ sung. */
    val complete: Boolean
        get() = kind != null && amountVnd != null && date != null && minuteOfDay != null && categoryId != null
}

/** Dữ liệu để lưu một khoản chờ mới; [id] do nơi gọi sinh trước để lưu lặp không tạo hai khoản. */
internal data class NewPending(
    val id: String,
    val source: PendingSource,
    val kind: EntryKind?,
    val amountVnd: Long?,
    val date: String?,
    val minuteOfDay: Int?,
    val categoryId: String?,
    val title: String,
)
