package com.khonsaving.domain.bank.repository

import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.bank.model.PaymentApp

/** Kết quả mở một app thanh toán; đây là kết quả nghiệp vụ nên nằm trong `Success` của [AppResult]. */
internal sealed interface LaunchResult {
    /** Đã yêu cầu hệ thống mở app qua gói [packageName]. */
    data class Opened(val packageName: String) : LaunchResult

    /**
     * Đã giao liên kết web cho trình duyệt. Chưa phải bằng chứng trình duyệt tới được VietQR hay app ngân hàng đã mở:
     * mất mạng, VietQR không chuyển hướng hay ngân hàng không nhận dữ liệu đều vẫn trả kết quả này.
     */
    data object LinkDispatched : LaunchResult

    /** Máy không có gói nào của app (hoặc không nhìn thấy được). */
    data object NotInstalled : LaunchResult

    /** Có app nhưng hệ thống từ chối hoặc không mở được. */
    data object Failed : LaunchResult
}

/**
 * Nhận biết và mở app ngân hàng hoặc ví. Chỉ mở màn hình chính của app; không đọc gì từ app, không điền gì vào app,
 * nên một lần mở thành công không phải bằng chứng tiền đã chuyển.
 */
internal interface PaymentAppLauncher {
    /** Mã các app trong [apps] đã có trên máy. App chưa biết tên gói không bao giờ nằm trong kết quả. */
    suspend fun installedAppIds(apps: List<PaymentApp>): AppResult<Set<String>>

    suspend fun open(app: PaymentApp): AppResult<LaunchResult>

    /** Mở một liên kết web bằng trình duyệt (dùng cho liên kết điền sẵn của VietQR); không phải bằng chứng tiền đã chuyển. */
    suspend fun openLink(url: String): AppResult<LaunchResult>
}
