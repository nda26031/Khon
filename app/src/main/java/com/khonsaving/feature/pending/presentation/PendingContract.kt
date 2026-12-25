package com.khonsaving.feature.pending.presentation

import com.khonsaving.core.result.AppError
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingSource

internal enum class PendingFilter { All, Qr, Notification }

internal data class PendingState(
    val items: List<PendingItem> = emptyList(),
    val loading: Boolean = true,
    /** Lỗi khi đọc danh sách; `null` nghĩa là đọc được. */
    val loadError: AppError? = null,
    val filter: PendingFilter = PendingFilter.All,
    /** Khoản đang mở bảng xem và ghi. */
    val selectedId: String? = null,
    /** Đang ghi một khoản: khoá nút xác nhận để bấm lặp không gửi thêm lệnh. */
    val busy: Boolean = false,
) {
    val visible: List<PendingItem>
        get() = when (filter) {
            PendingFilter.All -> items
            PendingFilter.Qr -> items.filter { it.source == PendingSource.QR }
            PendingFilter.Notification -> items.filter { it.source == PendingSource.NOTIFICATION }
        }
    val selected: PendingItem? get() = items.firstOrNull { it.id == selectedId }
}

internal sealed interface PendingIntent {
    data class SelectFilter(val filter: PendingFilter) : PendingIntent
    data class Open(val id: String) : PendingIntent
    /** Để sau: đóng bảng, khoản vẫn nằm trong hộp chờ. */
    data object Dismiss : PendingIntent
    data object Confirm : PendingIntent
    data object Retry : PendingIntent
}

internal sealed interface PendingEffect {
    data class Posted(val amountVnd: Long) : PendingEffect
    data object AlreadyHandled : PendingEffect
    data object Incomplete : PendingEffect
    data class Failed(val error: AppError) : PendingEffect
}
