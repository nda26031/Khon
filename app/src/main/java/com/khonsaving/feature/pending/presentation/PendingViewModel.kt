package com.khonsaving.feature.pending.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.fold
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.MAX_AMOUNT_VND
import com.khonsaving.domain.ledger.model.PendingEdit
import com.khonsaving.domain.ledger.model.PendingProblem
import com.khonsaving.domain.ledger.model.defaultCategoryId
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.minuteOfDay
import com.khonsaving.domain.ledger.model.problems
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.repository.ManualEntryRepository
import com.khonsaving.domain.ledger.repository.PendingCancelResult
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingUpdateResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class PendingViewModel @Inject constructor(
    private val repository: PendingRepository,
    private val entries: ManualEntryRepository,
) : MviViewModel<PendingState, PendingIntent, PendingEffect>(PendingState()) {
    private val reload = MutableStateFlow(0)
    private val categoriesReload = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            reload.flatMapLatest { repository.pending }.collect { result ->
                val today = ledgerCalendar().ledgerDate()
                setState {
                    result.fold(
                        onSuccess = { items ->
                            // Khoản đang mở hay đang sửa biến mất (đã ghi, đã huỷ) thì đóng bảng và hộp thoại tương ứng.
                            val stillThere = { id: String? -> id != null && items.any { it.id == id } }
                            copy(
                                items = items, loading = false, loadError = null, today = today,
                                selectedId = selectedId?.takeIf(stillThere),
                                editing = editing?.takeIf { stillThere(it.id) },
                                confirmCancelId = confirmCancelId?.takeIf(stillThere),
                            )
                        },
                        onFailure = { copy(loading = false, loadError = it) },
                    )
                }
            }
        }
        viewModelScope.launch {
            // Mở Khoản chờ trên máy mới trước khi vào Ghi khoản hay Danh mục thì bảng danh mục còn trống, nên phải
            // tạo danh mục mặc định trước khi đọc (cùng cách màn Ghi khoản làm). Lỗi chỉ ảnh hưởng bảng sửa và có Thử lại.
            categoriesReload.flatMapLatest {
                flow {
                    val seeded = entries.seedCategories()
                    if (seeded is AppResult.Failure) emit(AppResult.Failure(seeded.error)) else emitAll(entries.categories)
                }
            }.collect { result ->
                setState {
                    result.fold(
                        onSuccess = { list -> copy(categories = list, categoriesError = null, editing = editing?.withDefaultCategory(list)) },
                        onFailure = { copy(categoriesError = it) },
                    )
                }
            }
        }
    }

    override fun onIntent(intent: PendingIntent) {
        val busy = state.value.busy
        when (intent) {
            is PendingIntent.SelectFilter -> setState { copy(filter = intent.filter) }
            is PendingIntent.Open -> if (!busy) setState { copy(selectedId = intent.id) }
            PendingIntent.Dismiss -> if (!busy) setState { copy(selectedId = null, editing = null) }
            PendingIntent.Confirm -> confirm()
            PendingIntent.StartEdit -> if (!busy) startEdit()
            is PendingIntent.EditKind -> editKind(intent)
            is PendingIntent.EditAmount -> editAmount(intent.text)
            is PendingIntent.EditCategory -> setState { copy(editing = editing?.copy(categoryId = intent.id, problems = editing.problems - PendingProblem.Category)) }
            PendingIntent.SaveEdit -> saveEdit()
            PendingIntent.CloseEdit -> if (!busy) setState { copy(editing = null) }
            PendingIntent.AskCancel -> if (!busy && state.value.selected != null) setState { copy(confirmCancelId = selectedId) }
            PendingIntent.ConfirmCancel -> cancel()
            PendingIntent.DismissCancel -> if (!busy) setState { copy(confirmCancelId = null) }
            PendingIntent.RetryCategories -> {
                setState { copy(categoriesError = null) }
                categoriesReload.update { it + 1 }
            }
            PendingIntent.Retry -> {
                setState { copy(loading = true, loadError = null) }
                reload.update { it + 1 }
            }
        }
    }

    /** Mở bảng sửa với giá trị hiện có; trường thiếu được gợi ý sẵn để người dùng chỉ cần bổ sung phần còn lại. */
    private fun startEdit() {
        val current = state.value
        val item = current.selected ?: return
        val problems = item.problems(current.today)
        val kind = item.kind ?: EntryKind.EXPENSE
        val categoryId = item.categoryId.takeIf { PendingProblem.Category !in problems }
            ?: kind.defaultCategoryId().takeIf { id -> current.categories.any { it.id == id } }
        val now = ledgerCalendar()
        val timeOk = PendingProblem.Time !in problems
        setState {
            copy(
                editing = PendingEditState(
                    id = item.id,
                    kind = kind,
                    amount = item.amountVnd?.takeIf { it > 0 && PendingProblem.Amount !in problems }?.toString().orEmpty(),
                    categoryId = categoryId,
                    // Thời gian thiếu hoặc sai (ví dụ ở tương lai) được thay bằng thời điểm hiện tại.
                    date = if (timeOk) item.date.orEmpty() else now.ledgerDate(),
                    minuteOfDay = if (timeOk) item.minuteOfDay ?: 0 else now.minuteOfDay(),
                    title = item.title,
                ),
            )
        }
    }

    private fun editKind(intent: PendingIntent.EditKind) = setState {
        val edit = editing ?: return@setState this
        // Đổi loại thì danh mục đã chọn của loại kia không còn hợp lệ: chuyển về mục mặc định của loại mới.
        val keep = categories.firstOrNull { it.id == edit.categoryId }?.takeIf { it.kind == intent.kind }?.id
        val fallback = intent.kind.defaultCategoryId().takeIf { id -> categories.any { it.id == id } }
        copy(editing = edit.copy(kind = intent.kind, categoryId = keep ?: fallback, problems = edit.problems - PendingProblem.Category))
    }

    /**
     * Không cắt cụt hay bỏ dấu của giá trị người dùng dán vào: cắt âm thầm sẽ biến 1.000.000.000.000đ thành
     * 100.000.000.000đ, một giá trị vẫn hợp lệ và ghi sai tiền; bỏ dấu trừ sẽ biến -5.000đ thành 5.000đ. Ô nhập giữ
     * đúng chữ đã gõ (chỉ giữ chữ số và dấu trừ), báo lỗi ngay và chặn Lưu cho tới khi người dùng sửa.
     */
    private fun editAmount(text: String) = setState {
        val typed = text.filter { it in '0'..'9' || it == '-' }.take(MAX_AMOUNT_CHARS_KEPT)
        val raw = if ('-' in typed) typed else typed.trimStart('0')
        val digits = raw.filter { it in '0'..'9' }.trimStart('0')
        val issue = when {
            '-' in raw -> PendingAmountIssue.Negative
            digits.length > MAX_AMOUNT_VND.toString().length || (digits.toLongOrNull() ?: 0) > MAX_AMOUNT_VND -> PendingAmountIssue.TooLarge
            else -> null
        }
        copy(editing = editing?.copy(amount = raw, amountIssue = issue, problems = editing.problems - PendingProblem.Amount))
    }

    private fun saveEdit() {
        val current = state.value
        val edit = current.editing ?: return
        if (current.busy) return
        val amount = edit.amount.filter { it in '0'..'9' }.toLongOrNull()
        val issue = edit.amountIssue ?: if (amount == null || amount <= 0) PendingAmountIssue.NotPositive else null
        val local = buildSet {
            if (issue != null) add(PendingProblem.Amount)
            if (edit.categoryId == null) add(PendingProblem.Category)
        }
        if (local.isNotEmpty()) {
            setState { copy(editing = editing?.copy(problems = local, amountIssue = issue)) }
            return
        }
        setState { copy(busy = true) }
        viewModelScope.launch {
            val result = repository.update(
                edit.id,
                PendingEdit(edit.kind, amount!!, edit.date, edit.minuteOfDay, edit.categoryId!!, edit.title),
            )
            setState { copy(busy = false) }
            result.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        PendingUpdateResult.Updated -> {
                            // Quay lại bảng xem để xác nhận ngay hoặc để sau.
                            setState { copy(editing = null) }
                            sendEffect(PendingEffect.Updated)
                        }
                        PendingUpdateResult.AlreadyHandled -> {
                            setState { copy(editing = null, selectedId = null) }
                            sendEffect(PendingEffect.AlreadyHandled)
                        }
                        is PendingUpdateResult.Invalid -> setState { copy(editing = editing?.copy(problems = outcome.problems)) }
                    }
                },
                onFailure = { sendEffect(PendingEffect.Failed(it)) },
            )
        }
    }

    /** Danh mục đến sau khi bảng sửa đã mở (máy mới): gợi ý mục mặc định nếu chưa chọn gì. */
    private fun PendingEditState.withDefaultCategory(list: List<EntryCategory>): PendingEditState {
        if (categoryId != null) return this
        val default = kind.defaultCategoryId().takeIf { id -> list.any { it.id == id } } ?: return this
        return copy(categoryId = default)
    }

    private fun confirm() {
        val current = state.value
        val item = current.selected ?: return
        // Lớp đầu chống ghi lặp: đang ghi thì bỏ qua. Lớp thứ hai nằm trong giao dịch Room của repository.
        if (current.busy) return
        setState { copy(busy = true) }
        viewModelScope.launch {
            val result = repository.confirm(item.id)
            setState { copy(busy = false) }
            result.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is PendingConfirmResult.Posted -> {
                            setState { copy(selectedId = null) }
                            sendEffect(PendingEffect.Posted(item.amountVnd ?: 0))
                        }
                        PendingConfirmResult.AlreadyHandled -> {
                            setState { copy(selectedId = null) }
                            sendEffect(PendingEffect.AlreadyHandled)
                        }
                        // Còn thiếu hoặc sai: giữ bảng mở để người dùng bấm Sửa ngay.
                        is PendingConfirmResult.Incomplete -> sendEffect(PendingEffect.Incomplete(outcome.problems))
                    }
                },
                onFailure = { sendEffect(PendingEffect.Failed(it)) },
            )
        }
    }

    private fun cancel() {
        val current = state.value
        val id = current.confirmCancelId ?: return
        if (current.busy) return
        setState { copy(busy = true) }
        viewModelScope.launch {
            val result = repository.cancel(id)
            setState { copy(busy = false, confirmCancelId = null, selectedId = null, editing = null) }
            result.fold(
                onSuccess = { outcome ->
                    sendEffect(if (outcome == PendingCancelResult.Cancelled) PendingEffect.Cancelled else PendingEffect.AlreadyHandled)
                },
                onFailure = { sendEffect(PendingEffect.Failed(it)) },
            )
        }
    }
}

/** Số ký tự tối đa giữ lại khi gõ hoặc dán: đủ để báo "quá lớn" hay "âm" mà ô nhập không phình vô hạn. */
private const val MAX_AMOUNT_CHARS_KEPT = 24
