package com.khonsaving.feature.pending.presentation

import com.khonsaving.core.result.AppError
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingProblem
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.model.isReady
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.problems
import com.khonsaving.domain.ledger.repository.EntryCategory

internal enum class PendingFilter { All, Qr, Notification }

/** Vì sao số tiền đang gõ chưa dùng được; hiện ngay lúc gõ hoặc dán thay vì âm thầm sửa giá trị. */
internal enum class PendingAmountIssue { NotPositive, TooLarge, Negative }

/** Bản nháp đang sửa của một khoản chờ; chỉ ghi xuống kho khi bấm Lưu. */
internal data class PendingEditState(
    val id: String,
    val kind: EntryKind,
    /** Chữ số người dùng gõ, rỗng khi chưa nhập. */
    val amount: String,
    val categoryId: String?,
    val date: String,
    val minuteOfDay: Int,
    val title: String,
    /** Trường đang sai sau lần Lưu gần nhất, để hiện lỗi ngay tại trường đó. */
    val problems: Set<PendingProblem> = emptySet(),
    /** Lỗi của số tiền đang gõ, `null` khi chưa có lỗi. Khác với [problems]: cập nhật ngay theo từng lần gõ. */
    val amountIssue: PendingAmountIssue? = null,
)

internal data class PendingState(
    val items: List<PendingItem> = emptyList(),
    val loading: Boolean = true,
    /** Lỗi khi đọc danh sách; `null` nghĩa là đọc được. */
    val loadError: AppError? = null,
    val filter: PendingFilter = PendingFilter.All,
    /** Khoản đang mở bảng xem và ghi. */
    val selectedId: String? = null,
    /** Bản nháp đang sửa; khác `null` thì bảng sửa đang mở. */
    val editing: PendingEditState? = null,
    /** Khoản đang chờ xác nhận huỷ. */
    val confirmCancelId: String? = null,
    /** Danh mục dùng được để chọn khi sửa. */
    val categories: List<EntryCategory> = emptyList(),
    /** Lỗi khi tạo hoặc đọc danh mục; `null` nghĩa là đọc được. Bảng sửa hiện nút Thử lại khi có lỗi. */
    val categoriesError: AppError? = null,
    /** Ngày hôm nay theo giờ Việt Nam, dùng chung quy tắc kiểm tra với kho dữ liệu. */
    val today: String = ledgerCalendar().ledgerDate(),
    /** Đang ghi, sửa hoặc huỷ một khoản: khoá nút để bấm lặp không gửi thêm lệnh. */
    val busy: Boolean = false,
) {
    val visible: List<PendingItem>
        get() = when (filter) {
            PendingFilter.All -> items
            PendingFilter.Qr -> items.filter { it.source == PendingSource.QR }
            PendingFilter.Notification -> items.filter { it.source == PendingSource.NOTIFICATION }
        }
    val selected: PendingItem? get() = items.firstOrNull { it.id == selectedId }
    val toCancel: PendingItem? get() = items.firstOrNull { it.id == confirmCancelId }

    fun problemsOf(item: PendingItem): Set<PendingProblem> = item.problems(today)
    fun isReady(item: PendingItem): Boolean = item.isReady(today)
}

internal sealed interface PendingIntent {
    data class SelectFilter(val filter: PendingFilter) : PendingIntent
    data class Open(val id: String) : PendingIntent

    /** Để sau: đóng bảng, khoản vẫn nằm trong hộp chờ. */
    data object Dismiss : PendingIntent
    data object Confirm : PendingIntent
    data object StartEdit : PendingIntent
    data class EditKind(val kind: EntryKind) : PendingIntent
    data class EditAmount(val text: String) : PendingIntent
    data class EditCategory(val id: String) : PendingIntent
    data object SaveEdit : PendingIntent
    data object CloseEdit : PendingIntent
    data object AskCancel : PendingIntent
    data object ConfirmCancel : PendingIntent
    data object DismissCancel : PendingIntent
    data object Retry : PendingIntent
    data object RetryCategories : PendingIntent
}

internal sealed interface PendingEffect {
    data class Posted(val amountVnd: Long) : PendingEffect
    data object AlreadyHandled : PendingEffect
    data class Incomplete(val problems: Set<PendingProblem>) : PendingEffect
    data object Updated : PendingEffect
    data object Cancelled : PendingEffect
    data class Failed(val error: AppError) : PendingEffect
}
