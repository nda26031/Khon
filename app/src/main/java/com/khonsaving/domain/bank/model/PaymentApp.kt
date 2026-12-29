package com.khonsaving.domain.bank.model

/**
 * Một ngân hàng hoặc ví mà người dùng có thể mở khi thanh toán QR.
 * Chỉ để chọn app, tuyệt đối không giữ số dư hay số tài khoản.
 */
internal data class PaymentApp(
    val id: String,
    val label: String,
    val initials: String,
    /**
     * Tên gói ứng viên, đã đối chiếu có trên Google Play nhưng chưa được thử trên máy thật.
     * Dùng để nhận biết app đã cài và mở app; rỗng nghĩa là chưa biết gói nào đáng tin.
     */
    val packages: List<String> = emptyList(),
    /**
     * Mã app theo VietQR (cột "Mã app" của vietqr.io/deeplink), chỉ có ở app mà VietQR đánh dấu `autofill = 1`.
     * Có mã này thì Khôn mở app qua `dl.vietqr.io` để điền sẵn; chủ dự án sẽ tự thử từng app trên máy thật.
     */
    val vietQrAppId: String? = null,
    /** Chỉ có ở app người dùng thêm từ máy; mục trong danh mục có sẵn thì rỗng. */
    val packageName: String? = null,
) {
    val isCustom: Boolean get() = packageName != null

    /** Các gói có thể mở: app người dùng thêm có đúng một gói đã biết, app trong danh mục dùng gói ứng viên. */
    val candidatePackages: List<String> get() = packageName?.let(::listOf) ?: packages

    /** Mức hỗ trợ theo URD: A điền sẵn qua VietQR, B mở app rồi tự dán, C chỉ sao chép. */
    val handoff: HandoffSupport
        get() = when {
            vietQrAppId != null && candidatePackages.isNotEmpty() -> HandoffSupport.Autofill
            candidatePackages.isNotEmpty() -> HandoffSupport.OpenAndCopy
            else -> HandoffSupport.CopyOnly
        }

    /** True khi app không được điền sẵn; app chỉ được mở. */
    val openAppOnly: Boolean get() = handoff != HandoffSupport.Autofill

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

/** Mức hỗ trợ bàn giao thông tin thanh toán sang app, theo ba mức A, B, C của URD. */
internal enum class HandoffSupport {
    /** Mức A: app tự điền số tài khoản, số tiền và nội dung khi mở qua liên kết của VietQR. */
    Autofill,

    /** Mức B: Khôn mở app, người dùng dán từng mục đã sao chép. */
    OpenAndCopy,

    /** Mức C: chỉ sao chép; người dùng tự mở app. */
    CopyOnly,
}
