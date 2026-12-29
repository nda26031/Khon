package com.khonsaving.feature.payment.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonBanner
import com.khonsaving.core.ui.component.KhonBannerTone
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonSkeleton
import com.khonsaving.core.ui.component.KhonStatusTag
import com.khonsaving.core.ui.component.KhonStatusTone
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.domain.bank.repository.HandoffVia
import com.khonsaving.feature.pending.presentation.CancelPendingDialog
import com.khonsaving.feature.pending.presentation.problemLabels

/** Màn 18 "Bạn đã trả chưa?": hỏi chứ không tự ghi, vì Khôn không biết ngân hàng đã chuyển tiền hay chưa. */
@Composable
internal fun PaymentReturnScreen(state: PaymentReturnState, onIntent: (PaymentReturnIntent) -> Unit) {
    // Back, nút X và "Để sau" cùng một nghĩa: giữ khoản ở danh sách chờ.
    BackHandler(enabled = !state.busy) { onIntent(PaymentReturnIntent.Later) }
    Column(Modifier.fillMaxSize()) {
        KhonHeader(
            label = stringResource(R.string.payment_return_title),
            leftIcon = KhonHeaderIconAction(KhonGlyph.Close, stringResource(R.string.entry_close)) {
                if (!state.busy) onIntent(PaymentReturnIntent.Later)
            },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = KhonSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                state.loadError != null -> KhonInlineError(stringResource(state.loadError.messageRes()))
                state.item == null -> LoadingCard()
                else -> {
                    ReturnCard(state)
                    if (!state.ready) {
                        KhonBanner(
                            stringResource(
                                R.string.pending_sheet_fix_hint,
                                problemLabels(androidx.compose.ui.platform.LocalResources.current, state.problems),
                            ),
                            KhonBannerTone.Warning,
                        )
                    }
                }
            }
            KhonBanner(stringResource(R.string.payment_return_banner), KhonBannerTone.Info)
        }
        Column(
            Modifier.fillMaxWidth().padding(vertical = KhonSpacing.Medium),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KhonButton(
                stringResource(R.string.pending_sheet_confirm),
                { onIntent(PaymentReturnIntent.Confirm) },
                Modifier.fillMaxWidth(),
                enabled = state.ready && !state.busy,
            )
            KhonButton(
                stringResource(R.string.pending_sheet_later),
                { onIntent(PaymentReturnIntent.Later) },
                Modifier.fillMaxWidth(),
                style = KhonButtonStyle.Secondary,
                enabled = !state.busy,
            )
            KhonButton(
                stringResource(R.string.pending_cancel_confirm),
                { onIntent(PaymentReturnIntent.AskCancel) },
                Modifier.fillMaxWidth(),
                style = KhonButtonStyle.Danger,
                enabled = state.item != null && !state.busy,
            )
        }
    }
    if (state.askCancel) {
        CancelPendingDialog(
            busy = state.busy,
            onConfirm = { onIntent(PaymentReturnIntent.ConfirmCancel) },
            onDismiss = { onIntent(PaymentReturnIntent.DismissCancel) },
        )
    }
}

@Composable
private fun ReturnCard(state: PaymentReturnState) {
    val item = state.item ?: return
    val colors = LocalKhonColors.current
    Surface(Modifier.fillMaxWidth(), color = colors.surface, shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KhonStatusTag(stringResource(R.string.payment_return_tag), KhonStatusTone.Warning)
            KhonText(
                item.amountVnd?.let { stringResource(R.string.pending_money, formatVnd(it)) }
                    ?: stringResource(R.string.pending_unknown_amount),
                style = KhonType.DisplayL,
                textAlign = TextAlign.Center,
            )
            KhonText(
                returnSubtitle(state),
                style = KhonType.BodyM,
                tone = KhonTextTone.Secondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Tên khoản (người nhận hoặc nội dung) và app đã mở. Khoản chờ không lưu ngân hàng nhận nên không ghi ngân hàng nhận. */
@Composable
private fun returnSubtitle(state: PaymentReturnState): String {
    val item = state.item ?: return ""
    val appLabel = state.appId?.let { PaymentAppCatalog.find(it)?.label }
    val via = appLabel?.let {
        stringResource(
            if (state.via == HandoffVia.Link) R.string.payment_return_via_link else R.string.payment_return_via_app,
            it,
        )
    }
    val title = item.title.ifBlank { null }
    return listOfNotNull(title, via).joinToString(" · ").ifBlank { stringResource(R.string.pending_untitled) }
}

@Composable
private fun LoadingCard() {
    val colors = LocalKhonColors.current
    Surface(Modifier.fillMaxWidth(), color = colors.surface, shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KhonSkeleton(Modifier.fillMaxWidth(0.5f), height = 20.dp, cornerRadius = 999.dp)
            KhonSkeleton(Modifier.fillMaxWidth(0.6f), height = 40.dp)
            KhonSkeleton(Modifier.fillMaxWidth(0.4f), height = 16.dp)
        }
    }
}
