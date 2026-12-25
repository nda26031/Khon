package com.khonsaving.domain.ledger.repository

import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingItem
import kotlinx.coroutines.flow.Flow

/** Kết quả nghiệp vụ của việc xác nhận một khoản chờ; lỗi lưu trữ nằm ở nhánh Failure của AppResult. */
internal sealed interface PendingConfirmResult {
    /** Đã ghi một giao dịch mới có cùng ID với khoản chờ. */
    data class Posted(val transactionId: String) : PendingConfirmResult

    /** Khoản đã được ghi, đã huỷ hoặc không còn; giữ nguyên kết quả cũ, không ghi thêm. */
    data object AlreadyHandled : PendingConfirmResult

    /** Còn thiếu hoặc sai loại, số tiền, thời gian, danh mục: chưa ghi, khoản vẫn chờ. */
    data object Incomplete : PendingConfirmResult
}

internal interface PendingRepository {
    /** Các khoản đang chờ, mới nhất trước; đọc lại từ Room nên còn nguyên sau khi đóng và mở app. */
    val pending: Flow<AppResult<List<PendingItem>>>

    /** Lưu khoản chờ; lưu lại cùng ID thì giữ bản đầu, không tạo bản thứ hai. */
    suspend fun save(item: NewPending): AppResult<Unit>

    /** Ghi khoản chờ thành giao dịch đúng một lần; gọi lặp hay gọi đồng thời vẫn chỉ một giao dịch. */
    suspend fun confirm(id: String): AppResult<PendingConfirmResult>
}
