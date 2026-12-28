package com.khonsaving.feature.scan.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.domain.qr.model.QrParseResult
import com.khonsaving.domain.qr.model.VietQrPayment
import com.khonsaving.domain.qr.repository.QrImageReadResult
import com.khonsaving.domain.qr.repository.QrImageReader
import com.khonsaving.domain.qr.repository.QrPaymentSession
import com.khonsaving.domain.qr.usecase.QrSelection
import com.khonsaving.domain.qr.usecase.VietQrParser
import com.khonsaving.domain.qr.usecase.selectQr
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
internal class ScanViewModel @Inject constructor(
    private val images: QrImageReader,
    private val session: QrPaymentSession,
) : MviViewModel<ScanState, ScanIntent, ScanEffect>(ScanState()) {

    override fun onIntent(intent: ScanIntent) {
        when (intent) {
            // Mỗi lượt quét chỉ nhận một kết quả: sau khi đã có kết quả, các khung hình sau của camera bị bỏ qua.
            is ScanIntent.CodesSeen -> if (state.value.phase is ScanPhase.Scanning) handleFrame(intent.raws)
            is ScanIntent.ImagePicked -> readImage(intent.uri)
            is ScanIntent.Choose -> choose(intent.index)
            ScanIntent.Dismiss -> dismiss()
            ScanIntent.Resume -> if (state.value.phase is ScanPhase.Opening) setState { copy(phase = ScanPhase.Scanning) }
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
            is QrParseResult.Valid -> {
                openPayment(parsed.payment)
                return
            }
            is QrParseResult.Damaged -> ScanPhase.Problem(ScanProblem.Damaged(parsed.reason))
            is QrParseResult.Unsupported -> ScanPhase.Problem(ScanProblem.Unsupported(parsed.reason))
        }
        setState { copy(phase = next, crowded = false) }
    }

    /**
     * Mã hợp lệ: giữ nó trong phiên (bộ nhớ) rồi mở màn Thanh toán QR. Màn quét dừng nhận mã ([ScanPhase.Opening])
     * cho tới khi hiện lại, để camera không mở thêm màn Thanh toán khác cho cùng một mã.
     */
    private fun openPayment(payment: VietQrPayment) {
        val sessionId = session.open(payment)
        setState { copy(phase = ScanPhase.Opening, crowded = false) }
        viewModelScope.launch { sendEffect(ScanEffect.OpenPayment(sessionId)) }
    }

    private fun choose(index: Int) {
        val choices = (state.value.phase as? ScanPhase.Choosing)?.choices ?: return
        val payment = choices.getOrNull(index) ?: return
        openPayment(payment)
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
        if (current.phase is ScanPhase.ReadingImage || current.phase is ScanPhase.Scanning || current.phase is ScanPhase.Opening) return
        setState { copy(phase = ScanPhase.Scanning, crowded = false) }
    }
}
