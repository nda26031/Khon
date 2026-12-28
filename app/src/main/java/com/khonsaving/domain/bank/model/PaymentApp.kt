package com.khonsaving.domain.bank.model

/**
 * Một ngân hàng hoặc ví mà người dùng có thể mở khi thanh toán QR.
 * Chỉ để chọn app, tuyệt đối không giữ số dư hay số tài khoản.
 */
internal data class PaymentApp(
    val id: String,
    val label: String,
    val initials: String,
    /** True khi chưa có bằng chứng app điền sẵn được; app chỉ được mở. */
    val openAppOnly: Boolean = true,
    /** Khả năng bàn giao thông tin sang app; chỉ khác [HandoffSupport.Unverified] sau khi đã thử thật (F09). */
    val handoff: HandoffSupport = HandoffSupport.Unverified,
    /** Chỉ có ở app người dùng thêm từ máy; mục trong danh mục có sẵn thì rỗng. */
    val packageName: String? = null,
) {
    val isCustom: Boolean get() = packageName != null

    companion object {
        fun custom(packageName: String, label: String): PaymentApp {
            val name = label.trim().ifEmpty { packageName }
            return PaymentApp(
                id = customId(packageName),
                label = name,
                initials = initialsOf(name),
                packageName = packageName,
            )
        }

        fun customId(packageName: String): String = "app:$packageName"

        /** Hai chữ cái đầu của hai từ đầu, hoặc hai chữ đầu nếu tên chỉ có một từ. */
        fun initialsOf(name: String): String {
            val words = name.trim().split(' ').filter { it.isNotEmpty() }
            return when {
                words.isEmpty() -> "?"
                words.size == 1 -> words[0].take(2).replaceFirstChar { it.uppercase() }
                else -> words.take(2).joinToString("") { it.take(1).uppercase() }
            }
        }
    }
}

/** Mức hỗ trợ bàn giao thông tin thanh toán sang app; mặc định chưa kiểm chứng nên giao diện không hứa điều gì. */
internal enum class HandoffSupport {
    /** Chưa thử trên app thật. */
    Unverified,

    /** App tự điền số tài khoản, số tiền và nội dung. */
    Autofill,

    /** Khôn mở app và dán thông tin từng mục. */
    OpenAndCopy,

    /** Chỉ sao chép thông tin, người dùng tự mở và dán. */
    CopyOnly,
}
