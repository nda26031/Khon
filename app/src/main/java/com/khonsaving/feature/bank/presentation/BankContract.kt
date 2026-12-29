package com.khonsaving.feature.bank.presentation

import com.khonsaving.core.result.AppError
import com.khonsaving.core.text.searchKey
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.domain.bank.model.PaymentSelection
import com.khonsaving.domain.bank.repository.InstalledApp

/** Bảng chọn app khác trên máy; `null` trong [BankState.picker] nghĩa là đang đóng. */
internal data class AppPickerState(
    val loading: Boolean = true,
    val error: AppError? = null,
    val installed: List<InstalledApp> = emptyList(),
    val query: String = "",
)

/**
 * Bản nháp lựa chọn ngân hàng. Mọi thay đổi nằm ở đây cho tới khi bấm lưu; thoát ra thì bỏ bản nháp.
 */
internal data class BankState(
    val loading: Boolean = true,
    /** Lỗi khi đọc lựa chọn đã lưu; `null` nghĩa là đọc được. */
    val loadError: AppError? = null,
    val customApps: List<PaymentApp> = emptyList(),
    val selection: PaymentSelection = PaymentSelection(),
    val query: String = "",
    val saving: Boolean = false,
    val picker: AppPickerState? = null,
    /** Mã các app trong danh sách đã cài trên máy; `null` là chưa biết (đang đọc hoặc đọc lỗi) nên không chặn gì. */
    val installedIds: Set<String>? = null,
) {
    val apps: List<PaymentApp> get() = PaymentAppCatalog.apps + customApps
    val order: List<String> get() = apps.map { it.id }
    val searching: Boolean get() = query.isNotBlank()

    /**
     * Chỉ bật được app đã cài trên máy. App không biết tên gói (chỉ sao chép) và app người dùng chọn từ máy không thể
     * "chưa cài" nên luôn bật được; chưa biết trạng thái cài đặt thì không chặn.
     */
    fun canEnable(app: PaymentApp): Boolean {
        val installed = installedIds ?: return true
        return app.isCustom || app.candidatePackages.isEmpty() || app.id in installed
    }

    /** App khớp từ khoá, không phân biệt hoa thường và dấu. */
    val matches: List<PaymentApp>
        get() {
            val key = query.searchKey()
            return apps.filter { key in it.label.searchKey() || key in it.initials.searchKey() }
        }

    val active: List<PaymentApp> get() = apps.filter { selection.isEnabled(it.id) }
    val others: List<PaymentApp> get() = apps.filterNot { selection.isEnabled(it.id) }
}

internal sealed interface BankIntent {
    data class Toggle(val id: String, val on: Boolean) : BankIntent
    data class MakeDefault(val id: String) : BankIntent
    data class ChangeQuery(val query: String) : BankIntent
    data object ClearQuery : BankIntent
    data object OpenPicker : BankIntent
    data object ClosePicker : BankIntent
    data class ChangePickerQuery(val query: String) : BankIntent
    data class PickInstalled(val app: InstalledApp) : BankIntent
    data object Save : BankIntent
    data object Retry : BankIntent
    /** Đọc lại app đã cài, gọi khi quay lại màn (người dùng có thể vừa cài app xong). */
    data object RefreshInstalled : BankIntent
}

internal sealed interface BankEffect {
    data object Saved : BankEffect
    data class Failed(val error: AppError) : BankEffect
}
