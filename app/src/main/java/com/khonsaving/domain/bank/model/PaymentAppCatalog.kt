package com.khonsaving.domain.bank.model

/**
 * Danh mục ngân hàng và ví có sẵn trong app, dùng được khi không có mạng.
 * Danh mục rộng hơn nhóm app thử đầu tiên; có trong danh mục không có nghĩa là đã kiểm chứng tích hợp.
 * Chủ yếu là các ngân hàng và ví phổ biến mà danh sách VietQR đánh dấu hỗ trợ cả chuyển (transferSupported)
 * lẫn nhận (lookupSupported). ZaloPay và Viettel Pay chỉ hỗ trợ một chiều theo VietQR nhưng được thêm
 * theo yêu cầu của chủ dự án, vì người dùng hay trả bằng hai ví này.
 * Mức "Chỉ mở app" tạm theo Figma, chờ F09 thay bằng bằng chứng khả năng đã kiểm chứng.
 * App có thể tự điền (không phải "Chỉ mở app") luôn xếp lên đầu; trong mỗi nhóm giữ nguyên thứ tự khai báo.
 */
internal object PaymentAppCatalog {
    const val VERSION = 1

    val apps: List<PaymentApp> = declared().sortedBy { it.openAppOnly }

    private fun declared(): List<PaymentApp> = listOf(
        entry("MB", "MB Bank", "MB", openAppOnly = false),
        entry("BIDV", "BIDV", "BIDV", openAppOnly = false),
        entry("VCB", "Vietcombank", "VCB", openAppOnly = false),
        entry("CTG", "VietinBank", "CTG"),
        entry("MOMO", "MoMo", "MoMo"),
        entry("ZALOPAY", "ZaloPay", "ZP"),
        entry("VIETTELPAY", "Viettel Pay", "VP"),
        entry("TCB", "Techcombank", "TCB", openAppOnly = false),
        entry("ACB", "ACB", "ACB"),
        entry("VIB", "VIB", "VIB"),
        entry("VPB", "VPBank", "VPB"),
        entry("TPB", "TPBank", "TPB"),
        entry("STB", "Sacombank", "STB"),
        entry("HDB", "HDBank", "HDB"),
        entry("MSB", "MSB", "MSB"),
        entry("OCB", "OCB", "OCB"),
        entry("SHB", "SHB", "SHB"),
        entry("SSB", "SeABank", "SSB"),
        entry("LPB", "LPBank", "LPB"),
        entry("AGR", "Agribank", "AGR"),
    )

    private val byId = apps.associateBy { it.id }

    fun find(id: String): PaymentApp? = byId[id]

    private fun entry(id: String, label: String, initials: String, openAppOnly: Boolean = true) =
        PaymentApp(id = id, label = label, initials = initials, openAppOnly = openAppOnly)
}
