package com.khonsaving.feature.pending.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonBanner
import com.khonsaving.core.ui.component.KhonBannerTone
import com.khonsaving.core.ui.component.KhonBottomSheet
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonChip
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonSkeletonListRow
import com.khonsaving.core.ui.component.KhonStatusTag
import com.khonsaving.core.ui.component.KhonStatusTone
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.dateAndTime
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingSource

/** Màn 19 và 20: hộp khoản chờ. Khoản chờ chưa tính vào báo cáo cho tới khi được ghi vào sổ. */
@Composable
internal fun PendingScreen(
    state: PendingState,
    onIntent: (PendingIntent) -> Unit,
    onBack: () -> Unit,
    onScan: () -> Unit,
) {
    val empty = !state.loading && state.loadError == null && state.items.isEmpty()
    Column(Modifier.fillMaxSize()) {
        KhonHeader(
            label = stringResource(R.string.pending_title),
            leftIcon = KhonHeaderIconAction(KhonGlyph.Back, stringResource(R.string.navigation_back), onBack),
        )
        when {
            state.loading -> {
                val label = stringResource(R.string.loading_content)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) { KhonSkeletonListRow(label) }
                }
            }
            state.loadError != null -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KhonInlineError(stringResource(state.loadError.messageRes()))
                KhonButton(stringResource(R.string.entry_retry), { onIntent(PendingIntent.Retry) }, style = KhonButtonStyle.Outline)
            }
            empty -> EmptyPending(Modifier.weight(1f), onScan)
            else -> PendingList(state, onIntent, Modifier.weight(1f))
        }
    }
    PendingSheet(state, onIntent)
}

@Composable
private fun PendingList(state: PendingState, onIntent: (PendingIntent) -> Unit, modifier: Modifier) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KhonChip(
                stringResource(R.string.pending_filter_all, state.items.size),
                state.filter == PendingFilter.All,
                { onIntent(PendingIntent.SelectFilter(PendingFilter.All)) },
            )
            KhonChip(
                stringResource(R.string.pending_filter_qr),
                state.filter == PendingFilter.Qr,
                { onIntent(PendingIntent.SelectFilter(PendingFilter.Qr)) },
            )
            KhonChip(
                stringResource(R.string.pending_filter_notification),
                state.filter == PendingFilter.Notification,
                { onIntent(PendingIntent.SelectFilter(PendingFilter.Notification)) },
            )
        }
        if (state.visible.isEmpty()) {
            KhonText(stringResource(R.string.pending_filter_empty), style = KhonType.BodyM, tone = KhonTextTone.Secondary)
        }
        state.visible.forEach { item -> PendingCard(item) { onIntent(PendingIntent.Open(item.id)) } }
        KhonBanner(stringResource(R.string.pending_banner), KhonBannerTone.Info)
    }
}

@Composable
private fun PendingCard(item: PendingItem, onClick: () -> Unit) {
    val colors = LocalKhonColors.current
    Surface(Modifier.fillMaxWidth(), color = colors.surface, shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp) {
        Column(
            Modifier.clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).background(colors.soft, CircleShape), contentAlignment = Alignment.Center) {
                    KhonIcon(
                        if (item.source == PendingSource.QR) KhonGlyph.Qr else KhonGlyph.Bell,
                        null,
                        tint = colors.primary,
                        size = 20.dp,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    KhonText(
                        item.title.ifBlank { stringResource(R.string.pending_untitled) },
                        style = KhonType.BodyMStrong,
                        maxLines = 1,
                    )
                    KhonText(pendingSubtitle(item), style = KhonType.LabelS, tone = KhonTextTone.Secondary, maxLines = 1)
                }
                KhonText(
                    item.amountVnd?.let { stringResource(R.string.pending_money, formatVnd(it)) }
                        ?: stringResource(R.string.pending_unknown_amount),
                    style = KhonType.BodyMStrong,
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (item.complete) {
                    KhonStatusTag(stringResource(R.string.pending_status_waiting), KhonStatusTone.Warning)
                } else {
                    KhonStatusTag(stringResource(R.string.pending_status_incomplete), KhonStatusTone.Neutral)
                }
                KhonText(stringResource(R.string.pending_open), style = KhonType.BodyMStrong, tone = KhonTextTone.Brand)
            }
        }
    }
}

@Composable
private fun pendingSubtitle(item: PendingItem): String {
    val source = stringResource(if (item.source == PendingSource.QR) R.string.pending_source_qr else R.string.pending_source_notification)
    val date = item.date
    val minute = item.minuteOfDay
    return if (date != null && minute != null) {
        stringResource(R.string.pending_source_when, source, dateAndTime(date, minute))
    } else {
        source
    }
}

@Composable
private fun EmptyPending(modifier: Modifier, onScan: () -> Unit) {
    val colors = LocalKhonColors.current
    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(top = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(96.dp).background(colors.soft, RoundedCornerShape(32.dp)), contentAlignment = Alignment.Center) {
                KhonIcon(KhonGlyph.Clock, null, tint = colors.primary, size = 40.dp)
            }
            KhonText(stringResource(R.string.pending_empty_title), style = KhonType.TitleL, textAlign = TextAlign.Center)
            KhonText(
                stringResource(R.string.pending_empty_body),
                style = KhonType.BodyL,
                tone = KhonTextTone.Secondary,
                textAlign = TextAlign.Center,
            )
        }
        KhonButton(stringResource(R.string.pending_empty_action), onScan, Modifier.fillMaxWidth().padding(vertical = 16.dp))
    }
}

@Composable
private fun PendingSheet(state: PendingState, onIntent: (PendingIntent) -> Unit) {
    // Giữ khoản vừa mở để nội dung không trống đi giữa chừng lúc bảng đang trượt xuống.
    var shown by remember { mutableStateOf<PendingItem?>(null) }
    state.selected?.let { shown = it }
    KhonBottomSheet(
        visible = state.selected != null,
        onDismissRequest = { onIntent(PendingIntent.Dismiss) },
        title = stringResource(R.string.pending_sheet_title),
    ) {
        shown?.let { item ->
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val missing = stringResource(R.string.pending_sheet_missing)
                SheetRow(
                    stringResource(R.string.pending_sheet_amount),
                    item.amountVnd?.let { stringResource(R.string.pending_money, formatVnd(it)) } ?: missing,
                )
                SheetRow(
                    stringResource(R.string.pending_sheet_kind),
                    when (item.kind) {
                        EntryKind.EXPENSE -> stringResource(R.string.entry_expense)
                        EntryKind.INCOME -> stringResource(R.string.entry_income)
                        null -> missing
                    },
                )
                SheetRow(stringResource(R.string.pending_sheet_category), item.categoryName ?: missing)
                SheetRow(
                    stringResource(R.string.pending_sheet_time),
                    if (item.date != null && item.minuteOfDay != null) dateAndTime(item.date, item.minuteOfDay) else missing,
                )
                if (item.title.isNotBlank()) SheetRow(stringResource(R.string.pending_sheet_note), item.title)
                if (!item.complete) {
                    KhonText(stringResource(R.string.pending_sheet_incomplete_hint), style = KhonType.LabelS, tone = KhonTextTone.Warning)
                }
                KhonButton(
                    stringResource(R.string.pending_sheet_confirm),
                    { onIntent(PendingIntent.Confirm) },
                    Modifier.fillMaxWidth(),
                    enabled = item.complete && !state.busy,
                )
                KhonButton(
                    stringResource(R.string.pending_sheet_later),
                    { onIntent(PendingIntent.Dismiss) },
                    Modifier.fillMaxWidth(),
                    style = KhonButtonStyle.Outline,
                    enabled = !state.busy,
                )
            }
        }
    }
}

@Composable
private fun SheetRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        KhonText(label, style = KhonType.BodyM, tone = KhonTextTone.Secondary)
        KhonText(value, modifier = Modifier.weight(1f).padding(start = 16.dp), style = KhonType.BodyMStrong, textAlign = TextAlign.End)
    }
}
