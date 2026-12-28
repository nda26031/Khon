package com.khonsaving.feature.entry.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.result.AppError
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonBottomSheet
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.KhonTextField
import com.khonsaving.feature.entry.presentation.EntryDetails
import com.khonsaving.feature.entry.presentation.EntryError
import com.khonsaving.feature.entry.presentation.EntryErrorText
import com.khonsaving.feature.entry.presentation.EntryIntent
import com.khonsaving.feature.entry.presentation.EntryState
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.model.MAX_CATEGORY_LENGTH
import com.khonsaving.domain.ledger.model.MAX_NOTE_LENGTH
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import java.util.Locale

@Composable
internal fun EntryCategorySheet(
    allCategories: List<EntryCategory>,
    kind: EntryKind,
    selectedId: String?,
    busy: Boolean,
    error: EntryError?,
    failure: AppError?,
    visible: Boolean,
    dismiss: () -> Unit,
    select: (EntryCategory) -> Unit,
    add: (String) -> Unit,
) {
    val colors = LocalKhonColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    val categories = allCategories.filter { it.kind == kind && it.name.contains(query.trim(), ignoreCase = true) }
    val title = if (kind == EntryKind.INCOME) R.string.entry_category_income
        else R.string.entry_category_expense
    val cells: List<EntryCategory?> = categories + listOf(null)

    LaunchedEffect(visible) {
        if (!visible) {
            query = ""
            adding = false
            name = ""
        }
    }

    KhonBottomSheet(
        visible = visible,
        onDismissRequest = { if (!busy) dismiss() },
        title = stringResource(title),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .height((LocalConfiguration.current.screenHeightDp * 0.61f).dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            cells.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { category ->
                        Surface(
                            onClick = { if (category == null) adding = true else select(category) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f).semantics {
                                if (category != null) selected = category.id == selectedId
                            },
                            color = colors.page,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CategoryIcon(category?.iconKey, category?.colorKey, 56.dp, category?.id == selectedId)
                                KhonText(
                                    category?.name ?: stringResource(R.string.entry_category_new),
                                    style = KhonType.Caption, tone = KhonTextTone.Primary, textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (categories.isEmpty() && query.isNotBlank()) {
                KhonText(stringResource(R.string.entry_category_empty), tone = KhonTextTone.Secondary, style = KhonType.BodyM)
            }
            KhonTextField(
                query, { query = it }, stringResource(R.string.entry_category_search),
                placeholder = stringResource(R.string.entry_category_placeholder),
            )
        }
    }

    if (adding) {
        AlertDialog(
            onDismissRequest = { if (!busy) adding = false },
            title = { KhonText(stringResource(R.string.entry_category_new), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) },
            text = {
                Column {
                    KhonTextField(
                        name, { name = it }, stringResource(R.string.entry_category_name),
                        errorMessage = when (error) {
                            EntryError.CategoryName -> stringResource(R.string.entry_error_category_name)
                            EntryError.CategoryDuplicate -> stringResource(R.string.entry_error_category_duplicate)
                            else -> null
                        },
                    )
                    if (error == EntryError.Storage) EntryErrorText(EntryError.Storage, failure)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { add(name) },
                    enabled = !busy && name.trim().length in 1..MAX_CATEGORY_LENGTH,
                ) { KhonText(stringResource(R.string.entry_apply), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { KhonText(stringResource(R.string.entry_cancel), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) } },
            containerColor = colors.surface,
        )
    }
}

@Composable
internal fun EntryDetailsDialog(
    details: EntryDetails,
    onDismiss: () -> Unit,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
    onChangeNote: (String) -> Unit,
    onApply: () -> Unit,
) {
    val colors = LocalKhonColors.current
    val tooLong = details.note.length > MAX_NOTE_LENGTH
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { KhonText(stringResource(R.string.entry_details), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                KhonListRow(
                    title = stringResource(R.string.entry_date),
                    subtitle = details.date.split('-').asReversed().joinToString("/"),
                    onClick = onPickDate,
                    icon = { KhonIcon(KhonGlyph.Calendar, null, tint = colors.primary, size = 20.dp) },
                )
                KhonListRow(
                    title = stringResource(R.string.entry_time),
                    subtitle = String.format(Locale.ROOT, "%02d:%02d", details.minuteOfDay / 60, details.minuteOfDay % 60),
                    onClick = onPickTime,
                    icon = { KhonIcon(KhonGlyph.Clock, null, tint = colors.primary, size = 20.dp) },
                )
                KhonTextField(
                    details.note, onChangeNote, stringResource(R.string.entry_note),
                    errorMessage = if (tooLong) stringResource(R.string.entry_error_note) else null,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onApply, enabled = !tooLong) {
                KhonText(stringResource(R.string.entry_apply), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { KhonText(stringResource(R.string.entry_cancel), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) } },
        containerColor = colors.surface,
    )
}
