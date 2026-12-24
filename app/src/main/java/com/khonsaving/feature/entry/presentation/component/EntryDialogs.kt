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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.khonsaving.core.ui.component.CategoryIcon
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryCategorySheet(
    state: EntryState,
    dismiss: () -> Unit,
    select: (EntryCategory) -> Unit,
    add: (String) -> Unit,
) {
    val colors = LocalKhonColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    val categories = state.categories.filter { it.kind == state.entry.kind && it.name.contains(query.trim(), ignoreCase = true) }
    val title = if (state.entry.kind == EntryKind.INCOME) R.string.entry_category_income
        else R.string.entry_category_expense
    val cells: List<EntryCategory?> = categories + listOf(null)

    ModalBottomSheet(
        onDismissRequest = { if (!state.busy) dismiss() },
        containerColor = colors.page,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier.fillMaxWidth()
                .height((LocalConfiguration.current.screenHeightDp * 0.61f).dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(title), color = colors.text, style = KhonType.TitleM)
            cells.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { category ->
                        Surface(
                            onClick = { if (category == null) adding = true else select(category) },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f).semantics {
                                if (category != null) selected = category.id == state.entry.categoryId
                            },
                            color = colors.page,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                CategoryIcon(category?.iconKey, category?.colorKey, 56.dp, category?.id == state.entry.categoryId)
                                Text(
                                    category?.name ?: stringResource(R.string.entry_category_new),
                                    style = KhonType.Caption, color = colors.text, textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (categories.isEmpty() && query.isNotBlank()) {
                Text(stringResource(R.string.entry_category_empty), color = colors.secondaryText, style = KhonType.BodyM)
            }
            KhonTextField(
                query, { query = it }, stringResource(R.string.entry_category_search),
                placeholder = stringResource(R.string.entry_category_placeholder),
            )
        }
    }

    if (adding) {
        AlertDialog(
            onDismissRequest = { if (!state.busy) adding = false },
            title = { Text(stringResource(R.string.entry_category_new)) },
            text = {
                Column {
                    KhonTextField(
                        name, { name = it }, stringResource(R.string.entry_category_name),
                        errorMessage = if (state.error == EntryError.CategoryName)
                            stringResource(R.string.entry_error_category_name) else null,
                    )
                    if (state.error == EntryError.Storage) EntryErrorText(EntryError.Storage)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { add(name) },
                    enabled = !state.busy && name.trim().length in 1..MAX_CATEGORY_LENGTH,
                ) { Text(stringResource(R.string.entry_apply)) }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text(stringResource(R.string.entry_cancel)) } },
            containerColor = colors.surface,
        )
    }
}

@Composable
internal fun EntryDetailsDialog(
    details: EntryDetails,
    onIntent: (EntryIntent) -> Unit,
) {
    val colors = LocalKhonColors.current
    val tooLong = details.note.length > MAX_NOTE_LENGTH
    AlertDialog(
        onDismissRequest = { onIntent(EntryIntent.DismissDetails) },
        title = { Text(stringResource(R.string.entry_details)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                KhonListRow(
                    title = stringResource(R.string.entry_date),
                    subtitle = details.date.split('-').asReversed().joinToString("/"),
                    onClick = { onIntent(EntryIntent.PickDate) },
                    icon = { KhonIcon(KhonGlyph.Calendar, null, tint = colors.primary, size = 20.dp) },
                )
                KhonListRow(
                    title = stringResource(R.string.entry_time),
                    subtitle = String.format(Locale.ROOT, "%02d:%02d", details.minuteOfDay / 60, details.minuteOfDay % 60),
                    onClick = { onIntent(EntryIntent.PickTime) },
                    icon = { KhonIcon(KhonGlyph.Clock, null, tint = colors.primary, size = 20.dp) },
                )
                KhonTextField(
                    details.note, { onIntent(EntryIntent.ChangeNote(it)) }, stringResource(R.string.entry_note),
                    errorMessage = if (tooLong) stringResource(R.string.entry_error_note) else null,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onIntent(EntryIntent.ApplyDetails) }, enabled = !tooLong) {
                Text(stringResource(R.string.entry_apply))
            }
        },
        dismissButton = { TextButton(onClick = { onIntent(EntryIntent.DismissDetails) }) { Text(stringResource(R.string.entry_cancel)) } },
        containerColor = colors.surface,
    )
}
