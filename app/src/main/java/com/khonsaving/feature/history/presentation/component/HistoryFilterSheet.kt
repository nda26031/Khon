package com.khonsaving.feature.history.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonBottomSheet
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonChip
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.HistoryFilter
import com.khonsaving.feature.history.presentation.HistoryDateField
import com.khonsaving.feature.history.presentation.HistoryIntent
import com.khonsaving.feature.history.presentation.HistoryPeriod
import com.khonsaving.feature.history.presentation.HistorySelection
import com.khonsaving.feature.history.presentation.HistoryState

@Composable
internal fun HistoryFilterSheet(state: HistoryState, openDraft: HistorySelection?, onIntent: (HistoryIntent) -> Unit) {
    val colors = LocalKhonColors.current
    // Giữ bản nháp cuối để nội dung không biến mất giữa chừng khi sheet đang đóng.
    var lastDraft by remember { mutableStateOf(openDraft) }
    if (openDraft != null) lastDraft = openDraft
    val draft = lastDraft ?: return
    val filter = draft.filter
    KhonBottomSheet(
        visible = openDraft != null,
        onDismissRequest = { onIntent(HistoryIntent.DismissFilters) },
        title = stringResource(R.string.history_filter),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FilterLabel(stringResource(R.string.history_period))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KhonChip(stringResource(R.string.history_month), draft.period == HistoryPeriod.Month, {
                    onIntent(HistoryIntent.ChoosePeriod(HistoryPeriod.Month))
                })
                KhonChip(stringResource(R.string.history_week), draft.period == HistoryPeriod.Week, {
                    onIntent(HistoryIntent.ChoosePeriod(HistoryPeriod.Week))
                })
                KhonChip(stringResource(R.string.history_custom), draft.period == HistoryPeriod.Custom, {
                    onIntent(HistoryIntent.ChoosePeriod(HistoryPeriod.Custom))
                })
            }
            if (draft.period == HistoryPeriod.Custom) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KhonListRow(
                        title = stringResource(R.string.history_from_date), modifier = Modifier.weight(1f),
                        subtitle = filter.fromDate?.let(::displayHistoryDate),
                        onClick = { onIntent(HistoryIntent.PickDate(HistoryDateField.From)) }, showChevron = false,
                        icon = { KhonIcon(KhonGlyph.Calendar, null, tint = colors.primary, size = 20.dp) },
                    )
                    KhonListRow(
                        title = stringResource(R.string.history_through_date), modifier = Modifier.weight(1f),
                        subtitle = filter.throughDate?.let(::displayHistoryDate),
                        onClick = { onIntent(HistoryIntent.PickDate(HistoryDateField.Through)) }, showChevron = false,
                        icon = { KhonIcon(KhonGlyph.Calendar, null, tint = colors.primary, size = 20.dp) },
                    )
                }
                if (draft.invalidRange) KhonInlineError(stringResource(R.string.history_invalid_dates))
            }
            FilterLabel(stringResource(R.string.history_kind))
            HistoryKinds(filter.kind) { onIntent(HistoryIntent.DraftKind(it)) }
            FilterLabel(stringResource(R.string.entry_category))
            Surface(
                Modifier.fillMaxWidth(), color = colors.surface, shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                shadowElevation = 3.dp,
            ) {
                KhonListRow(
                    title = stringResource(R.string.entry_category),
                    modifier = Modifier.padding(horizontal = 14.dp),
                    subtitle = state.categories.filter { it.id in filter.categoryIds }.joinToString { it.name }
                        .ifEmpty { stringResource(R.string.history_all_categories) },
                    subtitleMaxLines = 2,
                    onClick = { onIntent(HistoryIntent.OpenCategories) },
                    icon = { KhonIcon(KhonGlyph.Grid, null, tint = colors.primary, size = 20.dp) },
                )
            }
            KhonButton(
                stringResource(R.string.history_apply, state.previewCount),
                { onIntent(HistoryIntent.ApplyFilters) },
                enabled = !draft.invalidRange,
            )
            KhonButton(stringResource(R.string.history_reset), { onIntent(HistoryIntent.ResetFilters) }, style = KhonButtonStyle.Outline)

        }
    }

    HistoryCategorySheet(
        state = state,
        filter = filter,
        visible = openDraft != null && state.choosingCategories,
        onIntent = onIntent,
    )
}

@Composable
private fun HistoryCategorySheet(
    state: HistoryState,
    filter: HistoryFilter,
    visible: Boolean,
    onIntent: (HistoryIntent) -> Unit,
) {
    // Lựa chọn tạm: chỉ ghi vào bộ lọc khi bấm Xong, đóng bằng X thì bỏ.
    var pending by remember(visible) { mutableStateOf(filter.categoryIds) }
    KhonBottomSheet(
        visible = visible,
        onDismissRequest = { onIntent(HistoryIntent.CloseCategories) },
        title = stringResource(R.string.entry_choose_category),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val categories = state.categories.filter { filter.kind == null || it.kind == filter.kind }
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                categories.forEach { category ->
                    val checked = category.id in pending
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked, { pending = if (checked) pending - category.id else pending + category.id })
                        KhonText(category.name, style = KhonType.BodyM, tone = KhonTextTone.Primary)
                    }
                }
            }
            KhonButton(stringResource(R.string.entry_done), {
                onIntent(HistoryIntent.SetCategories(pending))
                onIntent(HistoryIntent.CloseCategories)
            })
        }
    }
}

@Composable
private fun FilterLabel(text: String) {
    KhonText(text, style = KhonType.LabelS, tone = KhonTextTone.Secondary)
}
