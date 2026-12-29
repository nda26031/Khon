package com.khonsaving.feature.payment.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.fold
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.VietQrDeeplink
import com.khonsaving.domain.bank.repository.LaunchResult
import com.khonsaving.domain.bank.repository.PaymentAppLauncher
import com.khonsaving.domain.bank.repository.PaymentAppRepository
import com.khonsaving.domain.bank.repository.PaymentClipboard
import com.khonsaving.domain.bank.repository.HandoffVia
import com.khonsaving.domain.bank.repository.PaymentHandoff
import com.khonsaving.domain.bank.repository.PaymentHandoffTracker
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingEdit
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.model.appendAmount
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.minuteOfDay
import com.khonsaving.domain.ledger.repository.AddCategoryResult
import com.khonsaving.domain.ledger.repository.ManualEntryRepository
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingSaveResult
import com.khonsaving.domain.ledger.repository.PendingUpdateResult
import com.khonsaving.domain.qr.model.VietQrPayment
import com.khonsaving.domain.qr.repository.QrPaymentSession
import com.khonsaving.feature.entry.presentation.EntryDetails
import com.khonsaving.feature.entry.presentation.EntryError
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Màn Thanh toán QR: cho kiểm tra và sửa thông tin đọc từ mã rồi lưu thành khoản chờ trước khi đi tiếp sang
 * app ngân hàng. Số tài khoản chỉ nằm trong [QrPaymentSession] (bộ nhớ), không bao giờ vào khoản chờ.
 */
@HiltViewModel
internal class PaymentViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val session: QrPaymentSession,
    private val ledger: ManualEntryRepository,
    private val pending: PendingRepository,
    private val paymentApps: PaymentAppRepository,
    private val launcher: PaymentAppLauncher,
    private val clipboard: PaymentClipboard,
    private val handoffTracker: PaymentHandoffTracker,
) : MviViewModel<PaymentState, PaymentIntent, PaymentEffect>(PaymentState()) {
    private val id = requireNotNull(savedState.get<String>("id"))
    private var payment: VietQrPayment? = null

    init {
        start()
    }

    override fun onIntent(intent: PaymentIntent) {
        when (intent) {
            PaymentIntent.Close -> close()
            is PaymentIntent.EnterDigits -> enterDigits(intent.digits)
            PaymentIntent.Backspace -> if (!state.value.saving) setState { copy(amountVnd = amountVnd / 10, error = amountErrorCleared()) }
            PaymentIntent.OpenCategories -> if (!state.value.saving) setState { copy(sheet = PaymentSheet.Categories) }
            PaymentIntent.DismissSheet -> when {
                state.value.saving -> Unit
                // Khoản đã lưu rồi: đóng bảng bàn giao nghĩa là xong, giữ khoản ở Khoản chờ.
                state.value.sheet == PaymentSheet.Handoff -> finishHandoff()
                else -> setState { copy(sheet = PaymentSheet.None, error = categoryErrorCleared()) }
            }
            is PaymentIntent.ChooseCategory -> setState { copy(categoryId = intent.id, sheet = PaymentSheet.None, error = categoryErrorCleared()) }
            is PaymentIntent.AddCategory -> addCategory(intent.name)
            PaymentIntent.OpenDetails -> if (!state.value.saving) {
                setState { copy(details = EntryDetails(date, minuteOfDay, note)) }
            }
            PaymentIntent.DismissDetails -> setState { copy(details = null) }
            PaymentIntent.PickDate -> state.value.details?.let { emit(PaymentEffect.ShowDatePicker(it.date)) }
            PaymentIntent.PickTime -> state.value.details?.let { emit(PaymentEffect.ShowTimePicker(it.minuteOfDay)) }
            is PaymentIntent.ChangeDate -> setState { copy(details = details?.copy(date = intent.date)) }
            is PaymentIntent.ChangeTime -> setState { copy(details = details?.copy(minuteOfDay = intent.minuteOfDay)) }
            is PaymentIntent.ChangeNote -> setState { copy(details = details?.copy(note = intent.note)) }
            PaymentIntent.ApplyDetails -> setState {
                val edited = details
                if (edited == null) this else copy(date = edited.date, minuteOfDay = edited.minuteOfDay, note = edited.note, details = null)
            }
            PaymentIntent.Transfer -> transfer()
            PaymentIntent.OpenApps -> if (!state.value.saving && !state.value.loading) {
                setState { copy(sheet = PaymentSheet.Apps) }
                // Người dùng có thể vừa cài app xong nên đọc lại mỗi lần mở bảng.
                refreshInstalled(state.value.apps)
            }
            is PaymentIntent.ChooseApp -> chooseApp(intent.appId)
            PaymentIntent.ChooseOtherApp -> save(PaymentNext.CopyAndOpen)
            PaymentIntent.Later -> save(PaymentNext.Later)
            is PaymentIntent.CopyItem -> copyItem(intent.field)
            PaymentIntent.OpenBankApp -> openBankApp(viaLink = true)
            PaymentIntent.OpenBankAppDirect -> openBankApp(viaLink = false)
            PaymentIntent.KeepSavedAmount -> resolveConflict(update = false)
            PaymentIntent.UpdateSavedAmount -> resolveConflict(update = true)
            PaymentIntent.ChangeApp -> changeApp()
            PaymentIntent.FinishHandoff -> finishHandoff()
        }
    }

    /** `sendEffect` là hàm treo; gói lại để gọi được từ mọi nơi trong ViewModel. */
    private fun emit(effect: PaymentEffect) {
        viewModelScope.launch { sendEffect(effect) }
    }

    private fun PaymentState.amountErrorCleared() =
        error.takeUnless { it == EntryError.AmountRequired || it == EntryError.AmountLimit }

    private fun PaymentState.categoryErrorCleared() =
        error.takeUnless { it == EntryError.CategoryName || it == EntryError.CategoryDuplicate }

    private fun start() {
        val found = session.get(id)
        if (found == null) {
            emit(PaymentEffect.SessionLost)
            return
        }
        payment = found
        val now = ledgerCalendar()
        setState {
            copy(
                recipient = PaymentRecipient(found.declaredName, found.bankName, found.bankBin, found.accountNumber),
                // Mã có sẵn số tiền thì điền sẵn và vẫn cho sửa; mã tĩnh để người dùng tự nhập.
                amountVnd = found.amountVnd ?: 0,
                // Nội dung chuyển khoản giữ riêng; ghi chú cá nhân bắt đầu trống.
                transferContent = found.note.orEmpty(),
                date = now.ledgerDate(),
                minuteOfDay = now.minuteOfDay(),
            )
        }
        viewModelScope.launch {
            ledger.seedCategories().fold(
                onSuccess = { setState { copy(loading = false) } },
                onFailure = { error -> setState { copy(loading = false, error = EntryError.Storage, failure = error) } },
            )
        }
        viewModelScope.launch {
            ledger.categories.collect { result ->
                result.fold(
                    onSuccess = { categories -> setState { copy(categories = categories) } },
                    onFailure = { error -> setState { copy(error = EntryError.Storage, failure = error) } },
                )
            }
        }
        viewModelScope.launch {
            paymentApps.observe().collect { result ->
                result.fold(
                    onSuccess = { settings ->
                        val enabled = settings.apps.filter { settings.selection.isEnabled(it.id) }
                        refreshInstalled(enabled)
                        setState {
                            // Giữ lựa chọn riêng của lần này nếu app đó vẫn còn bật; không thì quay về mặc định.
                            val keep = selectedAppId?.takeIf { chosen -> enabled.any { it.id == chosen } }
                            copy(apps = enabled, selectedAppId = keep ?: settings.selection.defaultId?.takeIf { d -> enabled.any { it.id == d } })
                        }
                    },
                    // Không đọc được cài đặt thì vẫn cho "App khác" và "Để sau", nên không chặn cả màn.
                    onFailure = { setState { copy(apps = emptyList(), selectedAppId = null) } },
                )
            }
        }
    }

    private fun close() {
        val current = state.value
        if (current.saving) return
        when {
            current.details != null -> setState { copy(details = null) }
            current.sheet == PaymentSheet.Handoff -> finishHandoff()
            current.sheet != PaymentSheet.None -> setState { copy(sheet = PaymentSheet.None, error = categoryErrorCleared()) }
            else -> {
                // Thoát mà chưa lưu: bỏ phiên, số tài khoản không còn ở đâu cả.
                session.close(id)
                emit(PaymentEffect.Close)
            }
        }
    }

    private fun enterDigits(digits: String) {
        if (state.value.saving) return
        val next = appendAmount(state.value.amountVnd, digits)
        if (next == null) setState { copy(error = EntryError.AmountLimit) } else setState { copy(amountVnd = next, error = amountErrorCleared()) }
    }

    private fun addCategory(name: String) {
        if (state.value.saving) return
        viewModelScope.launch {
            ledger.addCategory(EntryKind.EXPENSE, name).fold(
                onSuccess = { result ->
                    when (result) {
                        is AddCategoryResult.Added ->
                            setState { copy(categoryId = result.category.id, sheet = PaymentSheet.None, error = null, failure = null) }
                        AddCategoryResult.InvalidName -> setState { copy(error = EntryError.CategoryName) }
                        AddCategoryResult.Duplicate -> setState { copy(error = EntryError.CategoryDuplicate) }
                    }
                },
                onFailure = { error -> setState { copy(error = EntryError.Storage, failure = error) } },
            )
        }
    }

    private fun transfer() {
        val current = state.value
        if (!current.canTransfer) return
        val app = current.selectedApp
        // Chưa có app nào được chọn thì để người dùng chọn trước, không tự đoán app thay họ.
        if (app == null) setState { copy(sheet = PaymentSheet.Apps) } else save(PaymentNext.OpenApp(app.id))
    }

    private fun chooseApp(appId: String) {
        val current = state.value
        if (current.saving || current.apps.none { it.id == appId }) return
        // Chọn app trong bảng là đi tiếp luôn; việc kiểm tra số tiền nằm chung trong save().
        setState { copy(selectedAppId = appId) }
        save(PaymentNext.OpenApp(appId))
    }

    private fun save(next: PaymentNext) {
        val current = state.value
        val paid = payment ?: return
        if (current.saving || current.loading) return
        // Một cửa kiểm tra cho "Chuyển khoản", chọn app và "App khác"; chỉ "Để sau" được thiếu số tiền.
        if (current.amountInvalid) {
            setState { copy(sheet = PaymentSheet.None) }
            return
        }
        if (next !is PaymentNext.Later && current.amountVnd <= 0) {
            setState { copy(sheet = PaymentSheet.None, error = EntryError.AmountRequired) }
            return
        }
        setState { copy(saving = true, sheet = PaymentSheet.None, error = null, failure = null) }
        viewModelScope.launch {
            // Chỉ lưu những gì cần cho khoản chờ. Số tiền 0 thì để trống cho người dùng bổ sung sau ("Để sau").
            val item = NewPending(
                id = id,
                source = PendingSource.QR,
                kind = EntryKind.EXPENSE,
                amountVnd = current.amountVnd.takeIf { it > 0 },
                date = current.date,
                minuteOfDay = current.minuteOfDay,
                categoryId = current.categoryId,
                title = titleOf(current, paid),
            )
            pending.save(item).fold(
                onSuccess = { result ->
                    when (result) {
                        is PendingSaveResult.Created -> done(next, current, result.item.amountVnd, alreadyWaiting = false)
                        // Khoản đã có từ trước: số tiền đang lưu mới là số bàn giao. Nếu người dùng vừa nhập số khác
                        // thì hỏi họ, không âm thầm bỏ số vừa nhập.
                        is PendingSaveResult.AlreadyPending -> {
                            val saved = result.item.amountVnd
                            if (current.amountVnd > 0 && saved != current.amountVnd) {
                                setState { copy(saving = false, amountConflict = AmountConflict(saved, current.amountVnd, next)) }
                            } else {
                                done(next, current, saved, alreadyWaiting = true)
                            }
                        }
                        PendingSaveResult.AlreadyHandled -> {
                            emit(PaymentEffect.AlreadyHandled)
                            session.close(id)
                            setState { copy(saving = false) }
                        }
                    }
                },
                onFailure = { error -> setState { copy(saving = false, error = EntryError.Storage, failure = error) } },
            )
        }
    }

    /** Khoản chờ đã nằm trong danh sách; "Để sau" xong việc, còn lại chuyển sang bước bàn giao cho app ngân hàng. */
    /** Tiêu đề ưu tiên ghi chú cá nhân, rồi tới nội dung chuyển khoản, rồi tên người nhận tự khai. */
    private fun titleOf(current: PaymentState, paid: VietQrPayment): String =
        current.note.trim().ifEmpty { current.transferContent.trim() }.ifEmpty { paid.declaredName.orEmpty() }

    /** Người dùng chọn giữ khoản cũ hay cập nhật khoản chờ theo số vừa nhập; chỉ sau đó mới bàn giao tiếp. */
    private fun resolveConflict(update: Boolean) {
        val conflict = state.value.amountConflict ?: return
        val current = state.value
        val paid = payment ?: return
        setState { copy(amountConflict = null, saving = true) }
        if (!update) {
            done(conflict.next, current, conflict.savedVnd, alreadyWaiting = true)
            return
        }
        viewModelScope.launch {
            val edit = PendingEdit(
                kind = EntryKind.EXPENSE,
                amountVnd = conflict.enteredVnd,
                date = current.date,
                minuteOfDay = current.minuteOfDay,
                categoryId = current.categoryId,
                title = titleOf(current, paid),
            )
            pending.update(id, edit).fold(
                onSuccess = { result ->
                    when (result) {
                        PendingUpdateResult.Updated -> done(conflict.next, current, conflict.enteredVnd, alreadyWaiting = true)
                        PendingUpdateResult.AlreadyHandled -> {
                            emit(PaymentEffect.AlreadyHandled)
                            session.close(id)
                            setState { copy(saving = false) }
                        }
                        // Dữ liệu mới chưa hợp lệ (ví dụ danh mục đã ẩn): không lưu gì, khoản cũ vẫn nguyên.
                        is PendingUpdateResult.Invalid -> setState { copy(saving = false, error = EntryError.Fields) }
                    }
                },
                onFailure = { error -> setState { copy(saving = false, error = EntryError.Storage, failure = error) } },
            )
        }
    }

    private fun done(next: PaymentNext, current: PaymentState, savedAmount: Long?, alreadyWaiting: Boolean) {
        if (next == PaymentNext.Later) {
            emit(PaymentEffect.Saved(alreadyWaiting))
            session.close(id)
            setState { copy(saving = false) }
            return
        }
        val recipient = current.recipient ?: return
        val app = (next as? PaymentNext.OpenApp)?.let { open -> current.apps.find { it.id == open.appId } }
        // Phiên vẫn mở: số tài khoản còn cần để chép, và chỉ bị xoá khi người dùng xong bàn giao.
        setState {
            copy(
                saving = false,
                sheet = PaymentSheet.Handoff,
                handoff = HandoffState(
                    app = app,
                    items = handoffItems(recipient, savedAmount ?: current.amountVnd, current.transferContent),
                    alreadyWaiting = alreadyWaiting,
                    autofillLink = app?.let {
                        VietQrDeeplink.payLink(it, recipient.accountNumber, recipient.bankBin, savedAmount ?: current.amountVnd, current.transferContent)
                    },
                ),
            )
        }
    }

    private fun refreshInstalled(apps: List<PaymentApp>) {
        viewModelScope.launch {
            launcher.installedAppIds(apps).fold(
                onSuccess = { ids -> setState { copy(installedIds = ids) } },
                // Không đọc được thì coi như chưa biết; không báo "chưa cài" sai cho người dùng.
                onFailure = { setState { copy(installedIds = null) } },
            )
        }
    }

    private fun copyItem(field: HandoffField) {
        val handoff = state.value.handoff ?: return
        val item = handoff.items.find { it.field == field } ?: return
        viewModelScope.launch {
            clipboard.copy(item.field.name, item.copyText).fold(
                onSuccess = {
                    setState {
                        val now = this.handoff
                        copy(handoff = now?.copy(copied = now.copied + field, problem = now.problem.takeUnless { it == HandoffProblem.CopyFailed }))
                    }
                },
                onFailure = { setState { copy(handoff = this.handoff?.copy(problem = HandoffProblem.CopyFailed)) } },
            )
        }
    }

    private fun openBankApp(viaLink: Boolean) {
        val handoff = state.value.handoff ?: return
        val app = handoff.app ?: return
        if (handoff.opening) return
        setState { copy(handoff = this.handoff?.copy(opening = true, problem = null)) }
        viewModelScope.launch {
            val link = if (viaLink) handoff.autofillLink else null
            // Mức A: kiểm tra app có trên máy trước, vì trang của VietQR chỉ báo "không mở được" sau vài giây.
            val installed = if (link == null) {
                true
            } else {
                launcher.installedAppIds(listOf(app)).fold(onSuccess = { app.id in it }, onFailure = { true })
            }
            val opening = when {
                !installed -> AppResult.Success(LaunchResult.NotInstalled)
                link != null -> launcher.openLink(link)
                else -> launcher.open(app)
            }
            opening.fold(
                onSuccess = { result ->
                    when (result) {
                        // Mở thẳng app: chỉ báo cho F10 biết người dùng đã rời Khôn; chưa phải bằng chứng tiền đã chuyển.
                        is LaunchResult.Opened, LaunchResult.LinkDispatched -> if (link == null) {
                            handoffTracker.begin(PaymentHandoff(id, app.id, System.currentTimeMillis(), HandoffVia.App))
                            setState { copy(handoff = this.handoff?.copy(opening = false, opened = true)) }
                        } else {
                            // Mới giao liên kết cho trình duyệt: chưa biết app ngân hàng đã mở hay chưa, nên chưa coi là "đã mở".
                            handoffTracker.begin(PaymentHandoff(id, app.id, System.currentTimeMillis(), HandoffVia.Link))
                            setState { copy(handoff = this.handoff?.copy(opening = false, linkSent = true)) }
                        }
                        LaunchResult.NotInstalled -> {
                            setState {
                                copy(
                                    installedIds = installedIds?.minus(app.id),
                                    handoff = this.handoff?.copy(opening = false, problem = HandoffProblem.NotInstalled),
                                )
                            }
                        }
                        LaunchResult.Failed ->
                            setState { copy(handoff = this.handoff?.copy(opening = false, problem = HandoffProblem.OpenFailed)) }
                    }
                },
                onFailure = {
                    setState { copy(handoff = this.handoff?.copy(opening = false, problem = HandoffProblem.OpenFailed)) }
                },
            )
        }
    }

    /** Đổi app sau khi đã lưu: quay lại bảng chọn app, khoản chờ không bị tạo thêm vì cùng một ID. */
    private fun changeApp() {
        if (state.value.handoff == null) return
        setState { copy(handoff = null, sheet = PaymentSheet.Apps) }
        refreshInstalled(state.value.apps)
    }

    private fun finishHandoff() {
        val handoff = state.value.handoff ?: return
        session.close(id)
        // Người dùng chọn xem Khoản chờ nghĩa là "để sau": đừng hỏi "Bạn đã trả chưa?" ở lần quay lại tiếp theo.
        handoffTracker.clear(id)
        emit(PaymentEffect.Saved(handoff.alreadyWaiting))
        setState { copy(handoff = null, sheet = PaymentSheet.None) }
    }
}
