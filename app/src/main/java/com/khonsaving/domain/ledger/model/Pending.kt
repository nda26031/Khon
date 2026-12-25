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
    /** Loại của danh mục đã chọn; `null` khi chưa chọn hoặc danh mục không còn. */
    val categoryKind: EntryKind? = null,
    /** Danh mục đã chọn đang bị ẩn nên không dùng được cho khoản mới. */
    val categoryHidden: Boolean = false,
    /** Tên người nhận hoặc nội dung ngắn để nhận ra khoản; rỗng khi nguồn không có. */
    val title: String,
)

/** Trường cần người dùng bổ sung hoặc sửa trước khi khoản chờ ghi được vào sổ. */
internal enum class PendingProblem { Kind, Amount, Time, Category }

/**
 * Quy tắc duy nhất cho "ghi được vào sổ chưa": giao diện dùng để khoá nút và chỉ ra trường cần sửa, kho dữ
 * liệu dùng lại đúng quy tắc này lúc xác nhận. Một khoản `0đ`, ngày ở tương lai hay danh mục đã ẩn hoặc sai loại
 * đều không hợp lệ, dù trường đó có giá trị.
 */
internal fun PendingItem.problems(today: String): Set<PendingProblem> = buildSet {
    if (kind == null) add(PendingProblem.Kind)
    if (amountVnd == null || amountVnd !in 1..MAX_AMOUNT_VND) add(PendingProblem.Amount)
    if (date == null || minuteOfDay == null || minuteOfDay !in 0 until 24 * 60 || date > today || !isLedgerDate(date)) {
        add(PendingProblem.Time)
    }
    if (categoryId == null || categoryKind == null || categoryHidden || (kind != null && categoryKind != kind)) {
        add(PendingProblem.Category)
    }
}

internal fun PendingItem.isReady(today: String): Boolean = problems(today).isEmpty()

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

/** Thông tin đầy đủ người dùng bổ sung khi sửa khoản chờ; ID và nguồn của khoản được giữ nguyên. */
internal data class PendingEdit(
    val kind: EntryKind,
    val amountVnd: Long,
    val date: String,
    val minuteOfDay: Int,
    val categoryId: String,
    val title: String,
)
