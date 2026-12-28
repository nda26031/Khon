package com.khonsaving.feature.scan.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.fold
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.minuteOfDay
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingSaveResult
import com.khonsaving.domain.qr.model.QrParseResult
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.domain.qr.repository.QrImageReader
import com.khonsaving.domain.qr.usecase.QrSelection
import com.khonsaving.domain.qr.usecase.VietQrParser
import com.khonsaving.domain.qr.usecase.selectQr
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
internal class ScanViewModel @Inject constructor(
    private val images: QrImageReader,
    private val pending: PendingRepository,
) : MviViewModel<ScanState, ScanIntent, ScanEffect>(ScanState()) {

    override fun onIntent(intent: ScanIntent) {
        when (intent) {
            // Mỗi lượt quét chỉ nhận một kết quả: sau khi đã có kết quả, các khung hình sau của camera bị bỏ qua.
            is ScanIntent.CodesSeen -> if (state.value.phase is ScanPhase.Scanning) handleFrame(intent.raws)
            is ScanIntent.ImagePicked -> readImage(intent.uri)
            is ScanIntent.Choose -> choose(intent.index)
            ScanIntent.Dismiss -> dismiss()
            ScanIntent.Save -> save()
        }
    }

    /** Một khung hình camera: chỉ nhận khi có đúng một mã đáng xét trong khung; nhiều mã VietQR thì nhắc đưa một mã vào khung. */
    private fun handleFrame(raws: List<String>) {
        when (val selection = selectQr(raws)) {
            QrSelection.NoCode -> if (state.value.crowded) setState { copy(crowded = false) }
            is QrSelection.One -> handle(selection.raw)
            is QrSelection.Several -> if (!state.value.crowded) setState { copy(crowded = true) }
        }
    }

    private fun handle(raw: String) {
        val next = when (val parsed = VietQrParser.parse(raw)) {
            is QrParseResult.Valid ->
                ScanPhase.Detected(ScanDetected(parsed.payment, pendingId = UUID.randomUUID().toString()))
            is QrParseResult.Damaged -> ScanPhase.Problem(ScanProblem.Damaged(parsed.reason))
            is QrParseResult.Unsupported -> ScanPhase.Problem(ScanProblem.Unsupported(parsed.reason))
        }
        setState { copy(phase = next, saving = false, saveError = null, crowded = false) }
    }

    private fun choose(index: Int) {
        val choices = (state.value.phase as? ScanPhase.Choosing)?.choices ?: return
        val payment = choices.getOrNull(index) ?: return
        setState {
            copy(phase = ScanPhase.Detected(ScanDetected(payment, pendingId = UUID.randomUUID().toString())), saveError = null)
        }
    }

    private fun readImage(uri: String) {
        val phase = state.value.phase
        if (phase !is ScanPhase.Scanning && phase !is ScanPhase.Problem) return
        setState { copy(phase = ScanPhase.ReadingImage) }
        viewModelScope.launch {
            when (val result = images.read(uri)) {
                is QrImageReadResult.Found -> when (val selection = selectQr(result.codes)) {
                    QrSelection.NoCode -> setState { copy(phase = ScanPhase.Problem(ScanProblem.NoCodeInImage)) }
                    is QrSelection.One -> handle(selection.raw)
                    is QrSelection.Several -> setState { copy(phase = ScanPhase.Choosing(selection.choices)) }
                }
                QrImageReadResult.NoCode -> setState { copy(phase = ScanPhase.Problem(ScanProblem.NoCodeInImage)) }
                QrImageReadResult.Unreadable -> setState { copy(phase = ScanPhase.Problem(ScanProblem.ImageUnreadable)) }
            }
        }
    }

    private fun dismiss() {
        val current = state.value
        if (current.saving || current.phase is ScanPhase.ReadingImage || current.phase is ScanPhase.Scanning) return
        setState { copy(phase = ScanPhase.Scanning, saveError = null, crowded = false) }
    }

    private fun save() {
        val current = state.value
        val detected = (current.phase as? ScanPhase.Detected)?.result ?: return
        if (current.saving) return
        setState { copy(saving = true, saveError = null) }
        viewModelScope.launch {
            val now = ledgerCalendar()
            val payment = detected.payment
            // Chỉ lưu những gì mã có. Danh mục để trống cho người dùng chọn khi xác nhận; không lưu số tài khoản.
            val item = NewPending(
                id = detected.pendingId,
                source = PendingSource.QR,
                kind = EntryKind.EXPENSE,
                amountVnd = payment.amountVnd,
                date = now.ledgerDate(),
                minuteOfDay = now.minuteOfDay(),
                categoryId = null,
                title = payment.declaredName ?: payment.note.orEmpty(),
            )
            pending.save(item).fold(
                onSuccess = { result ->
                    // Phân biệt kết quả nghiệp vụ: chỉ khoản đang chờ mới đưa người dùng tới danh sách khoản chờ.
                    when (result) {
                        is PendingSaveResult.Created -> {
                            setState { copy(saving = false) }
                            sendEffect(ScanEffect.OpenPending(alreadyWaiting = false))
                        }
                        is PendingSaveResult.AlreadyPending -> {
                            setState { copy(saving = false) }
                            sendEffect(ScanEffect.OpenPending(alreadyWaiting = true))
                        }
                        PendingSaveResult.AlreadyHandled -> {
                            setState { copy(phase = ScanPhase.Scanning, saving = false, saveError = null) }
                            sendEffect(ScanEffect.AlreadyHandled)
                        }
                    }
                },
                onFailure = { error -> setState { copy(saving = false, saveError = error) } },
            )
        }
    }
}
