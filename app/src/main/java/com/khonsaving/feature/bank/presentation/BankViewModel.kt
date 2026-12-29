package com.khonsaving.feature.bank.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.fold
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentAppSettings
import com.khonsaving.domain.bank.repository.PaymentAppLauncher
import com.khonsaving.domain.bank.repository.InstalledAppsProvider
import com.khonsaving.domain.bank.repository.PaymentAppRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
internal class BankViewModel @Inject constructor(
    private val repository: PaymentAppRepository,
    private val installedApps: InstalledAppsProvider,
    private val launcher: PaymentAppLauncher,
) : MviViewModel<BankState, BankIntent, BankEffect>(BankState()) {
    init {
        load()
    }

    override fun onIntent(intent: BankIntent) {
        // Đang lưu thì khoá mọi thao tác đổi lựa chọn, để bản đã lưu khớp đúng với bản đang hiển thị.
        if (state.value.saving && intent.editsSelection()) return
        when (intent) {
            is BankIntent.Toggle -> {
                val app = state.value.apps.find { it.id == intent.id }
                // App chưa cài không bật được; tắt thì luôn được (app đã bật rồi gỡ khỏi máy vẫn tắt được).
                if (app != null && intent.on && !state.value.canEnable(app)) return
                setState { copy(selection = selection.toggled(intent.id, intent.on, order)) }
            }
            is BankIntent.MakeDefault -> setState { copy(selection = selection.withDefault(intent.id)) }
            is BankIntent.ChangeQuery -> setState { copy(query = intent.query) }
            BankIntent.ClearQuery -> setState { copy(query = "") }
            BankIntent.OpenPicker -> openPicker()
            BankIntent.ClosePicker -> setState { copy(picker = null) }
            is BankIntent.ChangePickerQuery -> setState { copy(picker = picker?.copy(query = intent.query)) }
            is BankIntent.PickInstalled -> pick(intent.app.packageName, intent.app.label)
            BankIntent.Save -> save()
            BankIntent.Retry -> load()
            BankIntent.RefreshInstalled -> refreshInstalled()
        }
    }

    private fun refreshInstalled() {
        val apps = state.value.apps
        viewModelScope.launch {
            launcher.installedAppIds(apps).fold(
                onSuccess = { ids -> setState { copy(installedIds = ids) } },
                // Không đọc được thì coi như chưa biết, không chặn người dùng bật app.
                onFailure = { setState { copy(installedIds = null) } },
            )
        }
    }

    private fun load() {
        refreshInstalled()
        setState { copy(loading = true, loadError = null) }
        viewModelScope.launch {
            // Chỉ lấy lần đầu làm bản nháp; các lần đổi sau trong cơ sở dữ liệu không được ghi đè lựa chọn đang sửa.
            repository.observe().first().fold(
                onSuccess = { saved ->
                    setState { copy(loading = false, customApps = saved.customApps, selection = saved.selection) }
                },
                onFailure = { setState { copy(loading = false, loadError = it) } },
            )
        }
    }

    private fun openPicker() {
        setState { copy(picker = AppPickerState()) }
        viewModelScope.launch {
            installedApps.launchableApps().fold(
                onSuccess = { list -> setState { copy(picker = picker?.copy(loading = false, installed = list)) } },
                onFailure = { error -> setState { copy(picker = picker?.copy(loading = false, error = error)) } },
            )
        }
    }

    /** App thêm từ máy được bật ngay; nếu đã có trong danh sách thì chỉ bật lại, không thêm trùng. */
    private fun pick(packageName: String, label: String) {
        val app = PaymentApp.custom(packageName, label)
        setState {
            val added = if (customApps.any { it.id == app.id }) customApps else customApps + app
            val next = copy(customApps = added)
            next.copy(
                selection = selection.toggled(app.id, true, next.order),
                picker = null,
            )
        }
    }

    private fun save() {
        val current = state.value
        if (current.saving || current.loading || current.loadError != null) return
        setState { copy(saving = true) }
        viewModelScope.launch {
            val result = repository.save(PaymentAppSettings(current.customApps, current.selection))
            setState { copy(saving = false) }
            result.fold(
                onSuccess = { sendEffect(BankEffect.Saved) },
                onFailure = { sendEffect(BankEffect.Failed(it)) },
            )
        }
    }
}

/** Các thao tác làm đổi bản nháp lựa chọn (kể cả mở bảng chọn app để thêm app mới). */
private fun BankIntent.editsSelection(): Boolean =
    this is BankIntent.Toggle || this is BankIntent.MakeDefault ||
        this is BankIntent.OpenPicker || this is BankIntent.PickInstalled
