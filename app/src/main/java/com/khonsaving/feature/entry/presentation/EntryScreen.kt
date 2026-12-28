package com.khonsaving.feature.entry.presentation

import com.khonsaving.core.result.AppError
import com.khonsaving.core.ui.format.messageRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonLoadingDialog
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.feature.entry.presentation.component.EntryCategorySheet
import com.khonsaving.feature.entry.presentation.component.EntryDetailsDialog
import com.khonsaving.core.ui.component.KhonKeypad
import com.khonsaving.feature.entry.presentation.component.EntryKindSelector
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.repository.PostResult
import com.khonsaving.core.ui.format.dateAndTime
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

@Composable
internal fun EntryScreen(state: EntryState, onIntent: (EntryIntent) -> Unit) {
    val showCategories = state.showCategories
    val entry = state.entry
    val saved = state.saved
    val colors = LocalKhonColors.current

    if (saved != null) {
        SavedEntryScreen(
            saved = saved,
            busy = state.busy,
            error = state.error,
            failure = state.failure,
            retry = { onIntent(EntryIntent.Retry) },
            done = { onIntent(EntryIntent.Close) },
            addAnother = { onIntent(EntryIntent.AddAnother) },
            undo = { onIntent(EntryIntent.Undo) },
        )
        return
    }

    val category = state.categories.find { it.id == entry.categoryId }
    val income = entry.kind == EntryKind.INCOME
    val amountError = when (state.error) {
        EntryError.AmountRequired, EntryError.AmountLimit -> state.error
        else -> null
    }
    Column(Modifier.fillMaxSize().padding(bottom = 8.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KhonHeader(
                label = stringResource(if (state.editing) R.string.history_edit else R.string.entry_title),
                leftIcon = KhonHeaderIconAction(KhonGlyph.Close, stringResource(R.string.entry_close)) {
                    onIntent(EntryIntent.Close)
                },
            )
            EntryKindSelector(entry.kind, !state.busy) {
                onIntent(EntryIntent.ChooseKind(it))
            }
            Column(
                Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                KhonText(
                    stringResource(if (income) R.string.entry_income_amount else R.string.entry_expense_amount),
                    tone = KhonTextTone.Secondary,
                    style = KhonType.LabelS,
                )
                KhonText(
                    stringResource(R.string.entry_money_display, formatVnd(entry.amountVnd)),
                    color = if (amountError == null) colors.text else colors.danger,
                    style = if (entry.amountVnd >= 100_000_000L) KhonType.DisplayL else KhonType.DisplayXL,
                    textAlign = TextAlign.Center,
                )
                if (amountError != null) EntryErrorText(amountError)
            }
            Surface(shape = RoundedCornerShape(20.dp), color = colors.surface, shadowElevation = 2.dp) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    KhonListRow(
                        title = stringResource(R.string.entry_category),
                        subtitle = category?.name ?: stringResource(R.string.entry_choose_category),
                        onClick = if (state.busy) null else ({ onIntent(EntryIntent.OpenCategories) }),
                        icon = { CategoryIcon(category?.iconKey, category?.colorKey, 40.dp) },
                    )
                    if (state.error == EntryError.Category) EntryErrorText(EntryError.Category)
                    HorizontalDivider(color = colors.border)
                    KhonListRow(
                        title = stringResource(R.string.entry_details),
                        subtitle = dateAndTime(entry.date, entry.minuteOfDay) +
                            entry.note.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                        subtitleMaxLines = 2,
                        onClick = if (state.busy) null else ({ onIntent(EntryIntent.OpenDetails) }),
                        icon = { KhonIcon(KhonGlyph.Calendar, null, tint = colors.primary, size = 20.dp) },
                    )
                }
            }
            if (state.error == EntryError.Fields) EntryErrorText(EntryError.Fields)
            if (state.error == EntryError.Changed) EntryErrorText(EntryError.Changed)
        }
        if (state.error == EntryError.Storage) EntryStorageError(state.failure) { onIntent(EntryIntent.Retry) }
        KhonKeypad(
            onDigit = { onIntent(EntryIntent.EnterDigits(it)) },
            onBackspace = { onIntent(EntryIntent.Backspace) },
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
            enabled = !state.busy,
        )
        KhonButton(
            label = stringResource(
                if (state.busy) R.string.entry_processing
                else if (state.editing) R.string.history_save_edit
                else if (income) R.string.entry_save_income else R.string.entry_save_expense,
            ),
            onClick = { onIntent(EntryIntent.Save) },
            enabled = !state.busy && state.draftOffer == null && amountError == null && state.error != EntryError.Changed,
        )
    }

    if (state.busy) KhonLoadingDialog(stringResource(R.string.entry_processing))

    state.draftOffer?.let {
        AlertDialog(
            onDismissRequest = { onIntent(EntryIntent.DismissDraftOffer) },
            title = { KhonText(stringResource(R.string.entry_resume_title), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) },
            text = {
                Column {
                    KhonText(stringResource(R.string.entry_resume_description), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                    if (state.error == EntryError.Storage) EntryErrorText(EntryError.Storage, state.failure)
                }
            },
            confirmButton = {
                TextButton(onClick = { onIntent(EntryIntent.ChooseDraft(resume = true)) }, enabled = !state.busy) {
                    KhonText(stringResource(R.string.entry_resume), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(EntryIntent.ChooseDraft(resume = false)) }, enabled = !state.busy) {
                    KhonText(stringResource(R.string.entry_start_new), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                }
            },
            containerColor = colors.surface,
        )
    }
    EntryCategorySheet(
        allCategories = state.categories,
        kind = entry.kind,
        selectedId = entry.categoryId,
        busy = state.busy,
        error = state.error,
        failure = state.failure,
        visible = showCategories,
        dismiss = { onIntent(EntryIntent.DismissCategories) },
        select = { onIntent(EntryIntent.ChooseCategory(it.id)) },
        add = { onIntent(EntryIntent.AddCategory(it)) },
    )
    state.details?.let { details ->
        EntryDetailsDialog(
            details = details,
            onDismiss = { onIntent(EntryIntent.DismissDetails) },
            onPickDate = { onIntent(EntryIntent.PickDate) },
            onPickTime = { onIntent(EntryIntent.PickTime) },
            onChangeNote = { onIntent(EntryIntent.ChangeNote(it)) },
            onApply = { onIntent(EntryIntent.ApplyDetails) },
        )
    }
    if (state.showExit && !state.draftConflict) {
        AlertDialog(
            onDismissRequest = { onIntent(EntryIntent.DismissExit) },
            title = { KhonText(stringResource(if (state.editing) R.string.history_discard_edit else R.string.entry_exit_title), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) },
            text = {
                Column {
                    KhonText(stringResource(if (state.editing) R.string.history_discard_edit_description else R.string.entry_exit_description), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                    if (state.error == EntryError.Storage) EntryErrorText(EntryError.Storage, state.failure)
                }
            },
            confirmButton = {
                if (!state.editing) {
                    TextButton(onClick = { onIntent(EntryIntent.KeepDraft()) }, enabled = !state.busy) {
                        KhonText(stringResource(R.string.entry_keep), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(EntryIntent.DiscardDraft) }, enabled = !state.busy) {
                    KhonText(stringResource(R.string.entry_discard), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                }
                TextButton(onClick = { onIntent(EntryIntent.DismissExit) }, enabled = !state.busy) {
                    KhonText(stringResource(R.string.entry_continue), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                }
            },
            containerColor = colors.surface,
        )
    }
    if (state.draftConflict) {
        AlertDialog(
            onDismissRequest = { if (!state.busy) onIntent(EntryIntent.CancelReplacement) },
            title = { KhonText(stringResource(R.string.entry_replace_draft), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) },
            text = {
                Column {
                    KhonText(stringResource(R.string.entry_replace_draft_description), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                    if (state.error == EntryError.Storage) EntryErrorText(EntryError.Storage, state.failure)
                }
            },
            confirmButton = {
                TextButton(onClick = { onIntent(EntryIntent.KeepDraft(replace = true)) }, enabled = !state.busy) {
                    KhonText(stringResource(R.string.entry_replace), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(EntryIntent.CancelReplacement) }, enabled = !state.busy) {
                    KhonText(stringResource(R.string.entry_cancel), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
                }
            },
            containerColor = colors.surface,
        )
    }
}

@Composable
private fun SavedEntryScreen(
    saved: PostResult.Saved,
    busy: Boolean,
    error: EntryError?,
    failure: AppError?,
    retry: () -> Unit,
    done: () -> Unit,
    addAnother: () -> Unit,
    undo: () -> Unit,
) {
    val colors = LocalKhonColors.current
    val income = saved.kind == EntryKind.INCOME
    Column(
        Modifier.fillMaxSize().padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.size(64.dp))
            Box(Modifier.size(96.dp).background(colors.accent, CircleShape), contentAlignment = Alignment.Center) {
                KhonIcon(KhonGlyph.Check, null, tint = colors.onAccent, size = 44.dp)
            }
            KhonText(
                stringResource(if (income) R.string.entry_saved_income else R.string.entry_saved_expense),
                style = KhonType.TitleL, tone = KhonTextTone.Primary, textAlign = TextAlign.Center,
            )
            KhonText(
                "${saved.categoryName} · ${dateAndTime(saved.transactionDate, saved.minuteOfDay)}",
                style = KhonType.BodyM, tone = KhonTextTone.Secondary, textAlign = TextAlign.Center,
            )
            KhonText(
                stringResource(R.string.entry_signed_money, if (income) "+" else "−", formatVnd(saved.amountVnd)),
                style = KhonType.DisplayL, tone = KhonTextTone.Primary, textAlign = TextAlign.Center,
            )
        }
        if (error == EntryError.Storage) EntryStorageError(failure, retry)
        KhonButton(stringResource(R.string.entry_done), done, enabled = !busy)
        KhonButton(stringResource(R.string.entry_add_another), addAnother, style = KhonButtonStyle.Outline, enabled = !busy)
        KhonButton(stringResource(R.string.entry_undo), undo, style = KhonButtonStyle.Secondary, enabled = !busy)
    }
}

@Composable
private fun EntryStorageError(failure: AppError?, retry: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { EntryErrorText(EntryError.Storage, failure) }
        TextButton(onClick = retry) { KhonText(stringResource(R.string.entry_retry), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) }
    }
}

@Composable
internal fun EntryErrorText(error: EntryError, failure: AppError? = null) {
    val text = when (error) {
        EntryError.AmountRequired -> R.string.entry_error_amount
        EntryError.AmountLimit -> R.string.entry_error_limit
        EntryError.Fields -> R.string.entry_error_fields
        EntryError.Category -> R.string.entry_error_category
        EntryError.Storage -> failure?.messageRes() ?: R.string.entry_error_storage
        EntryError.CategoryName -> R.string.entry_error_category_name
        EntryError.CategoryDuplicate -> R.string.entry_error_category_duplicate
        EntryError.Changed -> R.string.history_edit_changed
    }
    KhonInlineError(stringResource(text))
}
