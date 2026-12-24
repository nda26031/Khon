package com.khonsaving.feature.history.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonChip
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryDay
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import java.util.Calendar
import java.util.Locale

@Composable
internal fun HistorySearchField(query: String, change: (String) -> Unit) {
    val colors = LocalKhonColors.current
    val hint = stringResource(R.string.history_search)
    val focus = LocalFocusManager.current
    BasicTextField(
        value = query,
        onValueChange = change,
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
        singleLine = true,
        textStyle = KhonType.BodyM.copy(color = colors.text),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        decorationBox = { input ->
            Surface(
                color = colors.surface, shape = RoundedCornerShape(14.dp),
                shadowElevation = 3.dp,
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 14.dp),
                    Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
                ) {
                    KhonIcon(KhonGlyph.Search, null, tint = colors.secondaryText, size = 20.dp)
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) KhonText(hint, style = KhonType.BodyM, tone = KhonTextTone.Secondary)
                        input()
                    }
                }
            }
        },
    )
}

@Composable
internal fun HistoryKinds(selected: EntryKind?, choose: (EntryKind?) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KhonChip(stringResource(R.string.history_all), selected == null, { choose(null) })
        KhonChip(stringResource(R.string.entry_expense), selected == EntryKind.EXPENSE, { choose(EntryKind.EXPENSE) })
        KhonChip(stringResource(R.string.entry_income), selected == EntryKind.INCOME, { choose(EntryKind.INCOME) })
    }
}

@Composable
internal fun HistoryDayCard(day: HistoryDay, openRecord: (String) -> Unit) {
    val colors = LocalKhonColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            KhonText(historyDayTitle(day.date), style = KhonType.LabelS, tone = KhonTextTone.Secondary)
            KhonText(
                stringResource(R.string.history_spent, formatVnd(day.spent)), style = KhonType.LabelS,
                tone = KhonTextTone.Secondary,
            )
        }
        Surface(
            Modifier.fillMaxWidth(), color = colors.surface, shape = RoundedCornerShape(20.dp),
            shadowElevation = 3.dp,
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                day.records.forEach { record ->
                    val transaction = record.transaction
                    val income = transaction.kind == EntryKind.INCOME
                    KhonListRow(
                        title = record.categoryName,
                        subtitle = historyTime(transaction.minuteOfDay),
                        value = stringResource(
                            R.string.entry_signed_money, if (income) "+" else "−", formatVnd(transaction.amountVnd),
                        ),
                        valueColor = if (income) colors.income else colors.text,
                        onClick = { openRecord(transaction.id) },
                        showChevron = false,
                        icon = { CategoryIcon(record.categoryIcon, record.categoryColor, 40.dp) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun HistoryEmpty(
    title: String,
    description: String? = null,
    action: String? = null,
    onAction: () -> Unit,
) {
    val colors = LocalKhonColors.current
    Column(
        Modifier.fillMaxWidth().padding(top = 70.dp, start = 16.dp, end = 16.dp),
        Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally,
    ) {
        KhonIcon(KhonGlyph.Search, null, tint = colors.secondaryText, size = 40.dp)
        KhonText(title, style = KhonType.TitleM, tone = KhonTextTone.Primary, textAlign = TextAlign.Center)
        if (description != null) {
            KhonText(description, style = KhonType.BodyM, tone = KhonTextTone.Secondary, textAlign = TextAlign.Center)
        }
        if (action != null) {
            KhonButton(action, onAction, Modifier.widthIn(max = 220.dp), style = KhonButtonStyle.Secondary)
        }
    }
}

internal fun historyTime(minute: Int): String = String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60)

internal fun displayHistoryDate(date: String): String = date.split('-').asReversed().joinToString("/")

@Composable
private fun historyDayTitle(date: String): String {
    val day = displayHistoryDate(date).substringBeforeLast('/')
    val today = ledgerCalendar()
    if (date == today.ledgerDate()) return stringResource(R.string.history_today, day)
    val year = today.get(Calendar.YEAR)
    today.add(Calendar.DAY_OF_MONTH, -1)
    if (date == today.ledgerDate()) return stringResource(R.string.history_yesterday, day)
    return if (date.startsWith("$year-")) day else displayHistoryDate(date)
}
