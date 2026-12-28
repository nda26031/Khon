package com.khonsaving.domain.bank.repository

import com.khonsaving.core.result.AppResult

/** Sao chép một mục thông tin thanh toán để người dùng dán vào app ngân hàng. */
internal interface PaymentClipboard {
    /** Nội dung được đánh dấu nhạy cảm để hệ thống ẩn khỏi bản xem trước clipboard khi có thể. */
    suspend fun copy(label: String, text: String): AppResult<Unit>
}
