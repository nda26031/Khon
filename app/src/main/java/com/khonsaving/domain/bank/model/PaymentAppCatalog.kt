package com.khonsaving.domain.bank.model

/**
 * Danh mục ngân hàng và ví có sẵn trong app, dùng được khi không có mạng.
 * Danh mục rộng hơn nhóm app thử đầu tiên; có trong danh mục không có nghĩa là đã kiểm chứng tích hợp.
 * Mức "Chỉ mở app" tạm theo Figma, chờ F09 thay bằng bằng chứng khả năng đã kiểm chứng.
 */
internal object PaymentAppCatalog {
    const val VERSION = 1

    val apps: List<PaymentApp> = listOf(
        entry("MB", "MB Bank", "MB", openAppOnly = false),
        entry("BIDV", "BIDV", "BIDV", openAppOnly = false),
        entry("VCB", "Vietcombank", "VCB", openAppOnly = false),
        entry("CTG", "VietinBank", "CTG"),
        entry("MOMO", "MoMo", "MoMo"),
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
        entry("EIB", "Eximbank", "EIB"),
        entry("AGR", "Agribank", "AGR"),
        entry("ZALOPAY", "ZaloPay", "Zalo"),
        entry("VIETTELMONEY", "Viettel Money", "VTM"),
        entry("SHOPEEPAY", "ShopeePay", "Shopee"),
    )

    private val byId = apps.associateBy { it.id }

    fun find(id: String): PaymentApp? = byId[id]

    private fun entry(id: String, label: String, initials: String, openAppOnly: Boolean = true) =
        PaymentApp(id = id, label = label, initials = initials, openAppOnly = openAppOnly)
}
