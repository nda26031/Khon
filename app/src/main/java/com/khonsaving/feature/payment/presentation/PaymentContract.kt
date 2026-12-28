package com.khonsaving.feature.payment.presentation

import com.khonsaving.core.result.AppError
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.defaultCategoryId
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.feature.entry.presentation.EntryDetails
import com.khonsaving.feature.entry.presentation.EntryError

/**
 * Người nhận đọc từ mã. [name] là tên do mã tự khai, chưa được xác minh nên giao diện luôn ghi rõ điều đó;
 * `null` khi mã không có tên và khi đó Khôn không tự điền.
 */
internal data class PaymentRecipient(
    val name: String?,
    /** Tên ngân hàng theo danh mục; `null` khi mã BIN không có trong danh mục. */
    val bankName: String?,
    val bankBin: String,
    val accountNumber: String,
)

/** Bảng đang mở trên màn; tối đa một bảng tại một thời điểm. */
internal enum class PaymentSheet { None, Categories, Apps }

internal data class PaymentState(
    /** Đang đọc phiên thanh toán và danh mục. */
    val loading: Boolean = true,
    val recipient: PaymentRecipient? = null,
    val amountVnd: Long = 0,
    /** Ghi chú cá nhân trong Khôn; không gửi sang ngân hàng. */
    val note: String = "",
    /** Nội dung chuyển khoản đọc từ mã (ví dụ mã đơn hàng); chỉ đọc, phải giữ nguyên khi bàn giao cho ngân hàng. */
    val transferContent: String = "",
    val date: String = "",
    val minuteOfDay: Int = 0,
    val categories: List<EntryCategory> = emptyList(),
    val categoryId: String = EntryKind.EXPENSE.defaultCategoryId(),
    /** Ngân hàng và ví người dùng đã bật ở "Ngân hàng sử dụng". */
    val apps: List<PaymentApp> = emptyList(),
    /** App đang chọn để trả; mặc định lấy từ cài đặt nhưng người dùng đổi riêng cho lần này. */
    val selectedAppId: String? = null,
    val sheet: PaymentSheet = PaymentSheet.None,
    val details: EntryDetails? = null,
    val saving: Boolean = false,
    val error: EntryError? = null,
    val failure: AppError? = null,
) {
    /** Số tiền đang báo lỗi thì số hiển thị chỉ là giá trị cũ, nên không được đi tiếp. */
    val amountInvalid: Boolean get() = error == EntryError.AmountLimit
    val canTransfer: Boolean get() = !loading && !saving && amountVnd > 0 && !amountInvalid
    val selectedApp: PaymentApp? get() = apps.find { it.id == selectedAppId }
}

/** Việc cần làm ngay sau khi đã lưu khoản chờ. */
internal sealed interface PaymentNext {
    /** Chọn "Để sau": chỉ giữ khoản chờ. */
    data object Later : PaymentNext

    /** Đi tiếp sang app [appId] trong "Ngân hàng sử dụng". */
    data class OpenApp(val appId: String) : PaymentNext

    /** Chọn "App khác": sao chép từng mục rồi tự mở app. */
    data object CopyAndOpen : PaymentNext
}

internal sealed interface PaymentIntent {
    data object Close : PaymentIntent
    data class EnterDigits(val digits: String) : PaymentIntent
    data object Backspace : PaymentIntent
    data object OpenCategories : PaymentIntent
    data object DismissSheet : PaymentIntent
    data class ChooseCategory(val id: String) : PaymentIntent
    data class AddCategory(val name: String) : PaymentIntent
    data object OpenDetails : PaymentIntent
    data object DismissDetails : PaymentIntent
    data object PickDate : PaymentIntent
    data object PickTime : PaymentIntent
    data class ChangeDate(val date: String) : PaymentIntent
    data class ChangeTime(val minuteOfDay: Int) : PaymentIntent
    data class ChangeNote(val note: String) : PaymentIntent
    data object ApplyDetails : PaymentIntent

    /** Nút "Chuyển khoản": đi tiếp với app đang chọn, hoặc mở bảng chọn app nếu chưa có. */
    data object Transfer : PaymentIntent

    /** Chạm ô chọn app ở chân màn. */
    data object OpenApps : PaymentIntent
    data class ChooseApp(val appId: String) : PaymentIntent
    data object ChooseOtherApp : PaymentIntent
    data object Later : PaymentIntent
}

internal sealed interface PaymentEffect {
    data object Close : PaymentEffect
    data class ShowDatePicker(val date: String) : PaymentEffect
    data class ShowTimePicker(val minuteOfDay: Int) : PaymentEffect

    /**
     * Khoản chờ đã nằm trong danh sách. [alreadyWaiting] là `true` khi ID này đã có khoản đang chờ từ trước
     * (bấm lặp), nên số liệu hiện ở danh sách chờ là bản đã lưu lần đầu.
     */
    data class Saved(val next: PaymentNext, val alreadyWaiting: Boolean) : PaymentEffect

    /** Mã này đã được ghi vào sổ hoặc đã huỷ trước đó: không tạo lại khoản chờ. */
    data object AlreadyHandled : PaymentEffect

    /** Phiên thanh toán đã mất (Android đóng tiến trình); cần quét lại. */
    data object SessionLost : PaymentEffect
}
