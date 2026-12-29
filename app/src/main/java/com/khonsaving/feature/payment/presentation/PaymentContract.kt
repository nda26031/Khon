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
internal enum class PaymentSheet { None, Categories, Apps, Handoff }

/** Mục thông tin có thể sao chép để dán vào app ngân hàng. */
internal enum class HandoffField { Bank, Account, Amount, Content }

/**
 * Một dòng của bảng "Sao chép để dán". [display] là chữ hiển thị (số tài khoản chia nhóm), còn [copyText] là
 * đúng chuỗi cần dán vào app ngân hàng (số tài khoản và số tiền chỉ gồm chữ số).
 */
internal data class HandoffItem(val field: HandoffField, val display: String, val copyText: String)

internal enum class HandoffProblem {
    /** Máy không có app đã chọn. */
    NotInstalled,

    /** Có app nhưng hệ thống không mở được. */
    OpenFailed,

    /** Không sao chép được vào clipboard. */
    CopyFailed,
}

/**
 * Trạng thái bàn giao sau khi khoản chờ đã được lưu. Mọi lỗi ở đây chỉ nói chuyện của app ngân hàng; khoản chờ
 * đã nằm trong danh sách nên không bao giờ mất.
 */
internal data class HandoffState(
    /** App đã chọn; `null` khi chọn "App khác" và người dùng tự mở app. */
    val app: PaymentApp?,
    val items: List<HandoffItem>,
    val copied: Set<HandoffField> = emptySet(),
    val opening: Boolean = false,
    /** Đã yêu cầu mở app. Chưa phải bằng chứng đã chuyển tiền. */
    val opened: Boolean = false,
    val problem: HandoffProblem? = null,
    /** ID này đã có khoản chờ từ trước nên số liệu ở danh sách chờ là bản đã lưu lần đầu. */
    val alreadyWaiting: Boolean = false,
    /** Đã giao liên kết VietQR cho trình duyệt; chưa chắc app ngân hàng đã mở nên vẫn cho mở thẳng app hay đổi app. */
    val linkSent: Boolean = false,
    /**
     * Liên kết `dl.vietqr.io` điền sẵn cho app đã chọn; `null` khi app chỉ mở được (mức B/C). Chứa số tài khoản nên chỉ
     * nằm trong bộ nhớ như [items] và biến mất cùng bảng này.
     */
    val autofillLink: String? = null,
)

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
    /** Mã các app đã có trên máy; `null` khi chưa biết (chưa đọc xong hoặc đọc lỗi), khi đó không báo "chưa cài". */
    val installedIds: Set<String>? = null,
    val handoff: HandoffState? = null,
    /** Hộp thoại hỏi dùng số tiền đã lưu hay số vừa nhập; khác `null` thì chưa đi tiếp. */
    val amountConflict: AmountConflict? = null,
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

/**
 * Khoản chờ cùng ID đã có sẵn với số tiền khác số người dùng vừa nhập: phải hỏi, không tự chọn thay họ.
 * [savedVnd] là số tiền đang lưu (`null` nếu khoản chưa có số tiền).
 */
internal data class AmountConflict(val savedVnd: Long?, val enteredVnd: Long, val next: PaymentNext)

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

    /** Bảng "Sao chép để dán": chép một mục. */
    data class CopyItem(val field: HandoffField) : PaymentIntent

    /** Mở app ngân hàng đã chọn. */
    data object OpenBankApp : PaymentIntent

    /** Quay lại bảng chọn app để đổi app; khoản chờ đã lưu vẫn giữ. */
    data object ChangeApp : PaymentIntent

    /** Xong bàn giao: giữ khoản ở Khoản chờ và rời màn. */
    data object FinishHandoff : PaymentIntent
    data object KeepSavedAmount : PaymentIntent
    data object UpdateSavedAmount : PaymentIntent
    /** Mở thẳng app, không đi qua VietQR (không gửi thông tin ra ngoài). */
    data object OpenBankAppDirect : PaymentIntent
}

internal sealed interface PaymentEffect {
    data object Close : PaymentEffect
    data class ShowDatePicker(val date: String) : PaymentEffect
    data class ShowTimePicker(val minuteOfDay: Int) : PaymentEffect

    /**
     * Xong việc ở màn này và khoản chờ đã nằm trong danh sách. [alreadyWaiting] là `true` khi ID này đã có khoản
     * đang chờ từ trước (bấm lặp), nên số liệu hiện ở danh sách chờ là bản đã lưu lần đầu.
     */
    data class Saved(val alreadyWaiting: Boolean) : PaymentEffect

    /** Mã này đã được ghi vào sổ hoặc đã huỷ trước đó: không tạo lại khoản chờ. */
    data object AlreadyHandled : PaymentEffect

    /** Phiên thanh toán đã mất (Android đóng tiến trình); cần quét lại. */
    data object SessionLost : PaymentEffect
}
