package com.khonsaving.domain.bank.model

import java.net.URLEncoder

/**
 * Tạo liên kết `dl.vietqr.io/pay` theo tài liệu deeplink của VietQR (vietqr.io/deeplink). Máy chủ đó, do Casso vận hành,
 * mở app ngân hàng và điền sẵn thông tin. Đổi lại số tài khoản, số tiền và nội dung đi qua máy chủ của họ; chủ dự án
 * đã đồng ý đánh đổi này ngày 28/12/2026. Chưa thử điền sẵn trên app thật: xem docs/bank-capabilities.md.
 */
internal object VietQrDeeplink {
    /**
     * Tham số `url` là bắt buộc theo tài liệu (thiếu thì máy chủ chuyển hướng đi, không mở app). Khôn chưa có địa chỉ web
     * để quay lại nên dùng đúng giá trị mẫu của tài liệu.
     */
    private const val RETURN_URL = "https://www.vietqr.io/deeplink"

    /** Liên kết điền sẵn cho [app]; `null` khi app không có mã VietQR, ngân hàng nhận lạ hoặc thiếu số tiền. */
    fun payLink(app: PaymentApp, accountNumber: String, bankBin: String, amountVnd: Long, content: String): String? {
        val appId = app.vietQrAppId ?: return null
        val bankCode = bankCodeOf(bankBin) ?: return null
        val account = accountNumber.trim()
        if (account.isEmpty() || amountVnd <= 0) return null
        val note = content.trim()
        // Giữ nguyên "@" trong `ba` và `url`, các giá trị còn lại mã hoá thường (dấu cách thành "+").
        return buildString {
            append("https://dl.vietqr.io/pay?app=").append(appId)
            append("&am=").append(amountVnd)
            if (note.isNotEmpty()) append("&tn=").append(encode(note))
            append("&ba=").append(encode(account)).append('@').append(bankCode)
            append("&url=").append(RETURN_URL)
        }
    }

    fun bankCodeOf(bin: String): String? = codes[bin]

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    /** Mã ngân hàng viết thường theo danh sách công khai của VietQR.io (tải ngày 25/12/2026). */
    private val codes: Map<String, String> = mapOf(
        "168999" to "cubhcm",
        "422589" to "cimb",
        "458761" to "hsbc",
        "533948" to "citibank",
        "546034" to "cake",
        "546035" to "ubank",
        "555666" to "bidc",
        "668888" to "kbank",
        "796500" to "dbs",
        "801011" to "nhb hn",
        "963326" to "tnex",
        "963388" to "timo",
        "963666" to "bnp hcm",
        "963668" to "bnp hn",
        "963669" to "icbc",
        "963686" to "esun",
        "963688" to "bochk",
        "970400" to "sgicb",
        "970403" to "stb",
        "970405" to "vba",
        "970406" to "vikki",
        "970407" to "tcb",
        "970408" to "gpb",
        "970409" to "bab",
        "970410" to "scvn",
        "970412" to "pvcb",
        "970414" to "mbv",
        "970415" to "icb",
        "970416" to "acb",
        "970418" to "bidv",
        "970419" to "ncb",
        "970421" to "vrb",
        "970422" to "mb",
        "970423" to "tpb",
        "970424" to "shbvn",
        "970425" to "abb",
        "970426" to "msb",
        "970427" to "vab",
        "970428" to "nab",
        "970429" to "scb",
        "970430" to "pgb",
        "970431" to "eib",
        "970432" to "vpb",
        "970433" to "vietbank",
        "970434" to "ivb",
        "970436" to "vcb",
        "970437" to "hdb",
        "970438" to "bvb",
        "970439" to "pbvn",
        "970440" to "seab",
        "970441" to "vib",
        "970442" to "hlbvn",
        "970443" to "shb",
        "970444" to "cbb",
        "970446" to "coopbank",
        "970448" to "ocb",
        "970449" to "lpb",
        "970452" to "klb",
        "970454" to "vccb",
        "970455" to "ibk - hn",
        "970456" to "ibk - hcm",
        "970457" to "wvn",
        "970458" to "uob",
        "970462" to "kbhn",
        "970463" to "kbhcm",
        "970465" to "bsp",
        "970466" to "kebhanahcm",
        "970467" to "kebhanahn",
        "971005" to "vtlmoney",
        "971011" to "vnptmoney",
        "971022" to "vicasso",
        "971025" to "momo",
        "971032" to "mvas",
        "971101" to "zalopay",
        "971133" to "pvdb",
        "977777" to "mafc",
        "999888" to "vbsp",
    )
}
