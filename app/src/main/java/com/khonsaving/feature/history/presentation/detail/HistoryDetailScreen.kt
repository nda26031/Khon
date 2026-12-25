package com.khonsaving.feature.history.presentation.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.khonsaving.R
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.KhonSkeleton
import com.khonsaving.core.ui.component.KhonSkeletonListRow
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.feature.history.presentation.component.displayHistoryDate
import com.khonsaving.feature.history.presentation.component.historyTime

@Composable
internal fun HistoryDetailScreen(state: HistoryDetailState, onIntent: (HistoryDetailIntent) -> Unit) {
    val colors = LocalKhonColors.current
    val record = state.record
    val active = record != null && state.deletionToken == null
    Column(Modifier.fillMaxSize().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        KhonHeader(
            label = stringResource(R.string.history_detail),
            leftIcon = KhonHeaderIconAction(KhonGlyph.Back, stringResource(R.string.navigation_back)) { onIntent(HistoryDetailIntent.Close) },
            rightIcon = if (active) KhonHeaderIconAction(KhonGlyph.Edit, stringResource(R.string.history_edit)) {
                onIntent(HistoryDetailIntent.Edit)
            } else null,
        )
        if (state.undoRejected) KhonInlineError(stringResource(R.string.history_undo_changed))
        if (state.failed) {
            KhonInlineError(stringResource(R.string.entry_error_storage))
            if (state.deletionToken != null) {
                KhonButton(stringResource(R.string.entry_undo), { onIntent(HistoryDetailIntent.Undo) })
            } else if (record == null) {
                KhonButton(stringResource(R.string.entry_retry), { onIntent(HistoryDetailIntent.Retry) })
            }
        }
        if (state.loading) {
            val loadingLabel = stringResource(R.string.loading_content)
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KhonSkeleton(Modifier.fillMaxWidth().height(200.dp), cornerRadius = 20.dp)
                KhonSkeletonListRow(loadingLabel)
                KhonSkeletonListRow(loadingLabel)
                KhonSkeletonListRow(loadingLabel)
            }
        } else if (record != null && active) {
            val item = record.transaction
            val income = item.kind == EntryKind.INCOME
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(Modifier.fillMaxWidth(), color = colors.surface, shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
                    ) {
                        CategoryIcon(record.categoryIcon, record.categoryColor, 64.dp)
                        KhonText(
                            stringResource(R.string.entry_signed_money, if (income) "+" else "−", formatVnd(item.amountVnd)),
                            style = KhonType.DisplayL,
                        )
                        KhonText(
                            stringResource(if (income) R.string.history_detail_income else R.string.history_detail_expense, record.categoryName),
                            style = KhonType.BodyM, tone = KhonTextTone.Secondary,
                        )
                    }
                }
                Surface(Modifier.fillMaxWidth(), color = colors.surface, shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp) {
                    Column(Modifier.padding(horizontal = 14.dp)) {
                        DetailRow(
                            stringResource(R.string.history_detail_time),
                            "${displayHistoryDate(item.transactionDate)} · ${historyTime(item.minuteOfDay)}",
                            KhonGlyph.Calendar,
                        )
                        DetailRow(stringResource(R.string.entry_note), record.note.ifBlank { stringResource(R.string.history_no_note) }, KhonGlyph.Edit)
                        DetailRow(
                            stringResource(R.string.history_origin),
                            stringResource(when (record.origin) {
                                "MANUAL" -> R.string.history_origin_manual
                                "QR" -> R.string.history_origin_qr
                                "NOTIFICATION" -> R.string.history_origin_notification
                                else -> R.string.history_origin_unknown
                            }),
                            if (record.origin == "QR") KhonGlyph.Qr else KhonGlyph.Grid,
                        )
                    }
                }
            }
            KhonButton(stringResource(R.string.history_edit), { onIntent(HistoryDetailIntent.Edit) }, style = KhonButtonStyle.Secondary, enabled = !state.busy)
            KhonButton(stringResource(R.string.history_delete), { onIntent(HistoryDetailIntent.RequestDelete) }, style = KhonButtonStyle.Danger, enabled = !state.busy)
            if (state.confirmDelete) {
                Dialog(onDismissRequest = { onIntent(HistoryDetailIntent.CancelDelete) }) {
                    Surface(color = colors.surface, shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            KhonText(
                                stringResource(if (income) R.string.history_delete_income_prompt else R.string.history_delete_expense_prompt),
                                style = KhonType.TitleM,
                            )
                            KhonText(stringResource(R.string.history_delete_confirmation), tone = KhonTextTone.Secondary, style = KhonType.BodyM)
                            if (state.failed) KhonInlineError(stringResource(R.string.entry_error_storage))
                            KhonButton(
                                stringResource(R.string.history_delete_amount, formatVnd(item.amountVnd)),
                                { onIntent(HistoryDetailIntent.Delete) }, style = KhonButtonStyle.Danger, enabled = !state.busy,
                            )
                            KhonButton(
                                stringResource(R.string.history_keep_record), { onIntent(HistoryDetailIntent.CancelDelete) },
                                style = KhonButtonStyle.Outline, enabled = !state.busy,
                            )
                        }
                    }
                }
            }
        } else if (!state.failed) {
            Spacer(Modifier.padding(top = 32.dp))
            KhonText(
                stringResource(if (state.deletionToken == null) R.string.history_missing_record else R.string.history_deleted),
                Modifier.align(Alignment.CenterHorizontally), style = KhonType.BodyM, tone = KhonTextTone.Secondary,
            )
        }
    }
}

@Composable
private fun DetailRow(title: String, subtitle: String, glyph: KhonGlyph) {
    val colors = LocalKhonColors.current
    KhonListRow(
        title = title, subtitle = subtitle,
        icon = { KhonIcon(glyph, null, tint = colors.primary, size = 20.dp) },
    )
}
