package com.khonsaving.domain.bank.model

/**
 * Lựa chọn ngân hàng đang dùng. Bất biến: nếu có app đang bật thì có đúng một mặc định và mặc định luôn đang bật;
 * nếu không bật app nào thì không có mặc định.
 */
internal data class PaymentSelection(
    val enabled: Set<String> = emptySet(),
    val defaultId: String? = null,
) {
    fun isEnabled(id: String): Boolean = id in enabled

    /**
     * Bật hoặc tắt một app. Tắt app mặc định thì chuyển mặc định sang app đang bật đầu tiên theo [order];
     * bật app đầu tiên thì app đó thành mặc định.
     */
    fun toggled(id: String, on: Boolean, order: List<String>): PaymentSelection {
        if (on == (id in enabled)) return this
        return PaymentSelection(if (on) enabled + id else enabled - id, defaultId).normalized(order)
    }

    /** Chỉ app đang bật mới đặt làm mặc định được. */
    fun withDefault(id: String): PaymentSelection = if (id in enabled) copy(defaultId = id) else this

    fun normalized(order: List<String>): PaymentSelection {
        if (enabled.isEmpty()) return PaymentSelection()
        val keep = defaultId?.takeIf { it in enabled }
        return copy(defaultId = keep ?: order.firstOrNull { it in enabled } ?: enabled.first())
    }
}

/** Danh sách app người dùng thêm từ máy cùng lựa chọn bật/mặc định. */
internal data class PaymentAppSettings(
    val customApps: List<PaymentApp> = emptyList(),
    val selection: PaymentSelection = PaymentSelection(),
) {
    val apps: List<PaymentApp> get() = PaymentAppCatalog.apps + customApps
    val order: List<String> get() = apps.map { it.id }
}
