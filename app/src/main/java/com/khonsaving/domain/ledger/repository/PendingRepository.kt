package com.khonsaving.domain.ledger.repository

import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingEdit
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingProblem
import kotlinx.coroutines.flow.Flow

/** Kết quả nghiệp vụ của việc lưu một khoản chờ; lỗi lưu trữ nằm ở nhánh Failure của AppResult. */
internal sealed interface PendingSaveResult {
    /** Khoản mới được tạo đúng như đã gửi. */
    data class Created(val item: PendingItem) : PendingSaveResult

    /**
     * ID này đã có khoản đang chờ: giữ nguyên bản đã lưu, không ghi đè. [item] là số liệu thật đang được lưu
     * (có thể khác số vừa gửi), để luồng mở ứng dụng ngân hàng hiện đúng số tiền đã lưu.
     */
    data class AlreadyPending(val item: PendingItem) : PendingSaveResult

    /** ID này đã được ghi vào sổ hoặc đã huỷ: không tạo lại khoản chờ. */
    data object AlreadyHandled : PendingSaveResult
}

/** Kết quả nghiệp vụ của việc xác nhận một khoản chờ. */
internal sealed interface PendingConfirmResult {
    /** Đã ghi một giao dịch mới có cùng ID với khoản chờ. */
    data class Posted(val transactionId: String) : PendingConfirmResult

    /** Khoản đã được ghi, đã huỷ hoặc không còn; giữ nguyên kết quả cũ, không ghi thêm. */
    data object AlreadyHandled : PendingConfirmResult

    /** Còn thiếu hoặc sai: chưa ghi, khoản vẫn chờ. [problems] là các trường cần sửa. */
    data class Incomplete(val problems: Set<PendingProblem>) : PendingConfirmResult
}

/** Kết quả nghiệp vụ của việc sửa một khoản chờ. */
internal sealed interface PendingUpdateResult {
    /** Đã cập nhật đúng khoản đó, giữ nguyên ID và nguồn; khoản vẫn chờ xác nhận. */
    data object Updated : PendingUpdateResult

    /** Khoản đã được ghi, đã huỷ hoặc không còn: không sửa gì. */
    data object AlreadyHandled : PendingUpdateResult

    /** Dữ liệu mới vẫn chưa hợp lệ; không lưu gì. */
    data class Invalid(val problems: Set<PendingProblem>) : PendingUpdateResult
}

/** Kết quả nghiệp vụ của việc huỷ một khoản chờ. */
internal enum class PendingCancelResult {
    /** Khoản bỏ khỏi danh sách chờ; không có giao dịch nào được ghi nên báo cáo giữ nguyên. */
    Cancelled,

    /** Khoản đã được ghi, đã huỷ hoặc không còn: không đổi gì, nhất là không động vào giao dịch đã ghi. */
    AlreadyHandled,
}

internal interface PendingRepository {
    /** Các khoản đang chờ, mới nhất trước; đọc lại từ Room nên còn nguyên sau khi đóng và mở app. */
    val pending: Flow<AppResult<List<PendingItem>>>

    /** Lưu khoản chờ; lưu lại cùng ID thì giữ bản đầu và báo rõ đã có sẵn. */
    suspend fun save(item: NewPending): AppResult<PendingSaveResult>

    /** Ghi khoản chờ thành giao dịch đúng một lần; gọi lặp hay gọi đồng thời vẫn chỉ một giao dịch. */
    suspend fun confirm(id: String): AppResult<PendingConfirmResult>

    /** Bổ sung hoặc sửa thông tin của một khoản đang chờ, giữ nguyên ID và nguồn. */
    suspend fun update(id: String, edit: PendingEdit): AppResult<PendingUpdateResult>

    /** Huỷ khoản đang chờ: bỏ khỏi danh sách chờ, không ghi giao dịch và không đổi báo cáo. */
    suspend fun cancel(id: String): AppResult<PendingCancelResult>
}
