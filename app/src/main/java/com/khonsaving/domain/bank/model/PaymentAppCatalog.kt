package com.khonsaving.domain.bank.model

/**
 * Danh mục ngân hàng và ví có sẵn trong app, dùng được khi không có mạng.
 * Danh mục rộng hơn nhóm app thử đầu tiên; có trong danh mục không có nghĩa là đã kiểm chứng tích hợp.
 * Chủ yếu là các ngân hàng và ví phổ biến mà danh sách VietQR đánh dấu hỗ trợ cả chuyển (transferSupported)
 * lẫn nhận (lookupSupported). ZaloPay và Viettel Pay chỉ hỗ trợ một chiều theo VietQR nhưng được thêm
 * theo yêu cầu của chủ dự án, vì người dùng hay trả bằng hai ví này.
 * Tên gói là ứng viên đã đối chiếu có trên Google Play (ngày 28/12/2026) nhưng chưa thử trên máy thật.
 * Sacombank, SHB, LPBank, PGBank, VietABank, Timo và CAKE chưa tìm được tên gói đáng tin (thử vài tên đoán đều 404
 * trên Google Play ngày 29/12/2026) nên để rỗng, app chỉ hỗ trợ sao chép. PGBank, VietABank, Timo và CAKE được thêm
 * theo yêu cầu của chủ dự án; theo VietQR cả bốn đều hỗ trợ chuyển, riêng Timo không hỗ trợ tra cứu tài khoản.
 * Năm app mà VietQR đánh dấu autofill (MB, BIDV, VietinBank, ACB, OCB) có mã app để mở qua dl.vietqr.io (mức A); chủ dự án tự thử
 * từng app trên máy thật. Xem docs/bank-capabilities.md.
 */
internal object PaymentAppCatalog {
    const val VERSION = 1

    val apps: List<PaymentApp> = declared().sortedBy { it.openAppOnly }

    private fun declared(): List<PaymentApp> = listOf(
        entry("MB", "MB Bank", "MB", "com.mbmobile", vietQrAppId = "mb"),
        entry("BIDV", "BIDV", "BIDV", "com.vnpay.bidv", vietQrAppId = "bidv"),
        entry("VCB", "Vietcombank", "VCB", "com.VCB"),
        entry("CTG", "VietinBank", "CTG", "com.vietinbank.ipay", vietQrAppId = "icb"),
        entry("MOMO", "MoMo", "MoMo", "com.mservice.momotransfer"),
        entry("ZALOPAY", "ZaloPay", "ZP", "vn.com.vng.zalopay"),
        entry("VIETTELPAY", "Viettel Pay", "VP", "com.bplus.vtpay"),
        entry("TCB", "Techcombank", "TCB", "vn.com.techcombank.bb.app"),
        entry("ACB", "ACB", "ACB", "mobile.acb.com.vn", vietQrAppId = "acb"),
        entry("VIB", "VIB", "VIB", "com.vib.myvib2"),
        entry("VPB", "VPBank", "VPB", "com.vnpay.vpbankonline"),
        entry("TPB", "TPBank", "TPB", "com.tpb.mb.gprsandroid"),
        entry("STB", "Sacombank", "STB"),
        entry("HDB", "HDBank", "HDB", "com.vnpay.hdbank"),
        entry("MSB", "MSB", "MSB", "vn.com.msb.smartBanking"),
        entry("OCB", "OCB", "OCB", "vn.com.ocb.awe", vietQrAppId = "ocb"),
        entry("SHB", "SHB", "SHB"),
        entry("SSB", "SeABank", "SSB", "vn.com.seabank.mb1"),
        entry("LPB", "LPBank", "LPB"),
        entry("AGR", "Agribank", "AGR", "com.vnpay.Agribank3g"),
        entry("PGB", "PGBank", "PGB"),
        entry("VAB", "VietABank", "VAB"),
        entry("TIMO", "Timo", "TIMO"),
        entry("CAKE", "CAKE by VPBank", "CAKE"),
    )

    private val byId = apps.associateBy { it.id }

    fun find(id: String): PaymentApp? = byId[id]

    private fun entry(id: String, label: String, initials: String, vararg packages: String, vietQrAppId: String? = null) =
        PaymentApp(id = id, label = label, initials = initials, packages = packages.toList(), vietQrAppId = vietQrAppId)
}
