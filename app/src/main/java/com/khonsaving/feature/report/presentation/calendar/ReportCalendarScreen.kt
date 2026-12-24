package com.khonsaving.feature.report.presentation.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonHeaderType
import com.khonsaving.core.ui.component.KhonSkeleton
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.ReportCalendarDay
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.feature.report.presentation.component.ReportMessage
import com.khonsaving.feature.report.presentation.component.ReportPeriodSwitcher
import com.khonsaving.feature.report.presentation.compactAmount
import com.khonsaving.feature.report.presentation.dayAndMonth
import com.khonsaving.feature.report.presentation.monthTitle
import com.khonsaving.feature.report.presentation.weekdayIndex
import com.khonsaving.feature.report.presentation.weekdayName
import java.math.BigInteger
import java.util.Calendar
import java.util.Locale

private val CardShape = RoundedCornerShape(20.dp)

@Composable
internal fun ReportCalendarScreen(
    state: ReportCalendarState,
    close: () -> Unit,
    openRecord: (String) -> Unit,
    onIntent: (ReportCalendarIntent) -> Unit,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        KhonHeader(
            label = stringResource(R.string.report_calendar_title),
            type = KhonHeaderType.Medium,
            leftIcon = KhonHeaderIconAction(KhonGlyph.Back, stringResource(R.string.navigation_back), close),
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ReportPeriodSwitcher(
                title = if (state.monthStart.isEmpty()) "" else monthTitle(state.monthStart),
                onPrevious = { onIntent(ReportCalendarIntent.Previous) },
                onNext = { onIntent(ReportCalendarIntent.Next) },
            )
            when {
                state.failed -> ReportMessage(
                    title = stringResource(R.string.entry_error_storage),
                    description = null,
                    action = stringResource(R.string.entry_retry),
                    onAction = { onIntent(ReportCalendarIntent.Retry) },
                    glyph = KhonGlyph.Calendar,
                )
                state.loading && state.monthStart.isEmpty() -> KhonSkeleton(Modifier.fillMaxWidth(), height = 300.dp, cornerRadius = 20.dp)
                else -> {
                    MonthGrid(state) { onIntent(ReportCalendarIntent.SelectDay(it)) }
                    state.selectedDate?.let { SelectedDay(it, state.selectedRecords, openRecord) }
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(state: ReportCalendarState, select: (String) -> Unit) {
    val colors = LocalKhonColors.current
    val year = state.monthStart.substring(0, 4).toInt()
    val month = state.monthStart.substring(5, 7).toInt()
    val leading = weekdayIndex(state.monthStart)
    val length = ledgerCalendar().apply { clear(); set(year, month - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = ledgerCalendar().ledgerDate()
    val byDate = state.days.associateBy { it.date }
    val cells = List(leading) { null } + (1..length).map { it }
    Surface(Modifier.fillMaxWidth(), shape = CardShape, color = colors.surface, shadowElevation = 4.dp) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth()) {
                stringArrayResource(R.array.report_weekdays_short).forEach {
                    KhonText(
                        it, Modifier.weight(1f).padding(bottom = 4.dp), style = KhonType.LabelS,
                        tone = KhonTextTone.Secondary, textAlign = TextAlign.Center,
                    )
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(7) { column ->
                        val day = week.getOrNull(column)
                        if (day == null) {
                            Box(Modifier.weight(1f).height(52.dp))
                        } else {
                            val date = "%04d-%02d-%02d".format(Locale.ROOT, year, month, day)
                            DayCell(
                                day = day, spent = byDate[date], today = date == today,
                                selected = date == state.selectedDate, modifier = Modifier.weight(1f),
                            ) { select(date) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: Int,
    spent: ReportCalendarDay?,
    today: Boolean,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = LocalKhonColors.current
    val container = when (spent?.level) {
        1 -> colors.soft
        2 -> colors.accent
        3 -> colors.primary
        else -> Color.Transparent
    }
    val content = if (spent != null && spent.level >= 2) colors.onPrimary else colors.text
    val border = when {
        selected -> BorderStroke(2.dp, colors.text)
        today -> BorderStroke(2.dp, colors.primary)
        else -> null
    }
    val description = spent?.let { stringResource(R.string.report_day_description, day, formatVnd(it.spent)) }
        ?: day.toString()
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.height(52.dp).clip(shape).background(container)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        KhonText(day.toString(), style = KhonType.BodyMStrong, color = content, maxLines = 1)
        if (spent != null) KhonText(compactAmount(spent.spent), style = KhonType.Caption, color = content, maxLines = 1)
    }
}

@Composable
private fun SelectedDay(date: String, records: List<HistoryRecord>, openRecord: (String) -> Unit) {
    val colors = LocalKhonColors.current
    val spent = records.filter { it.transaction.kind == EntryKind.EXPENSE }
        .fold(BigInteger.ZERO) { total, record -> total + BigInteger.valueOf(record.transaction.amountVnd) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        KhonText(
            stringResource(R.string.report_day_title, weekdayName(date), dayAndMonth(date)),
            Modifier.weight(1f), style = KhonType.LabelS, tone = KhonTextTone.Secondary,
        )
        if (spent.signum() > 0) {
            KhonText(stringResource(R.string.history_spent, formatVnd(spent)), style = KhonType.LabelS, tone = KhonTextTone.Secondary)
        }
    }
    if (records.isEmpty()) {
        KhonText(stringResource(R.string.report_day_empty), style = KhonType.BodyM, tone = KhonTextTone.Secondary)
        return
    }
    Surface(Modifier.fillMaxWidth(), shape = CardShape, color = colors.surface, shadowElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            records.forEach { record ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { openRecord(record.transaction.id) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryIcon(record.categoryIcon, record.categoryColor, 40.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        KhonText(record.categoryName, style = KhonType.BodyMStrong, maxLines = 1)
                        val minute = record.transaction.minuteOfDay
                        KhonText(
                            "%02d:%02d".format(Locale.ROOT, minute / 60, minute % 60),
                            style = KhonType.LabelS, tone = KhonTextTone.Secondary,
                        )
                    }
                    val income = record.transaction.kind == EntryKind.INCOME
                    KhonText(
                        stringResource(
                            if (income) R.string.report_amount_income else R.string.report_amount_expense,
                            formatVnd(record.transaction.amountVnd),
                        ),
                        style = KhonType.BodyMStrong,
                        tone = if (income) KhonTextTone.Income else KhonTextTone.Primary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
