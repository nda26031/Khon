package com.khonsaving.feature.report.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.khonsaving.R
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.khonCategoryColor
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.ReportBar
import com.khonsaving.domain.ledger.model.ReportCategory
import com.khonsaving.domain.ledger.model.ReportPeriod
import com.khonsaving.domain.ledger.model.ReportSummary
import com.khonsaving.feature.report.presentation.barLabel
import com.khonsaving.feature.report.presentation.compactAmount
import com.khonsaving.feature.report.presentation.dayAndMonth
import com.khonsaving.feature.report.presentation.dayOfMonth
import com.khonsaving.feature.report.presentation.money
import com.khonsaving.feature.report.presentation.monthOfYear
import com.khonsaving.feature.report.presentation.weekdayName
import java.math.BigInteger

private val CardShape = RoundedCornerShape(20.dp)
private val ChartHeight = 104.dp

@Composable
internal fun ReportPeriodTabs(selected: ReportPeriod, onSelect: (ReportPeriod) -> Unit) {
    val colors = LocalKhonColors.current
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(colors.soft).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReportPeriod.entries.forEach { period ->
            val active = period == selected
            Box(
                Modifier.weight(1f).height(40.dp).clip(CircleShape)
                    .background(if (active) colors.primary else Color.Transparent)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(period) }),
                contentAlignment = Alignment.Center,
            ) {
                KhonText(
                    stringResource(
                        when (period) {
                            ReportPeriod.Week -> R.string.report_period_week
                            ReportPeriod.Month -> R.string.report_period_month
                            ReportPeriod.Year -> R.string.report_period_year
                        },
                    ),
                    style = KhonType.BodyMStrong,
                    color = if (active) colors.onPrimary else colors.primary,
                )
            }
        }
    }
}

@Composable
internal fun ReportPeriodSwitcher(title: String, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SwitcherButton(KhonGlyph.Back, stringResource(R.string.report_previous), onPrevious)
        KhonText(title, Modifier.weight(1f), style = KhonType.LabelS, textAlign = TextAlign.Center, maxLines = 1)
        SwitcherButton(KhonGlyph.Chevron, stringResource(R.string.report_next), onNext)
    }
}

@Composable
private fun SwitcherButton(glyph: KhonGlyph, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(width = KhonSpacing.TouchTarget, height = 40.dp).clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        KhonIcon(glyph, description, size = 18.dp)
    }
}

@Composable
internal fun ReportSummaryCard(summary: ReportSummary) {
    val colors = LocalKhonColors.current
    Surface(Modifier.fillMaxWidth(), shape = CardShape, color = colors.surface, shadowElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            KhonText(summaryCaption(summary), style = KhonType.LabelS, tone = KhonTextTone.Secondary)
            val spent = money(summary.spent)
            KhonText(
                spent,
                style = if (spent.length > 14) KhonType.DisplayL.copy(fontSize = 28.sp, lineHeight = 36.sp) else KhonType.DisplayL,
                maxLines = 1,
            )
            summaryNote(summary)?.let { (text, tone) -> KhonText(text, style = KhonType.LabelS, tone = tone) }
            ReportBars(summary)
        }
    }
}

@Composable
private fun summaryCaption(summary: ReportSummary): String = when (summary.period) {
    ReportPeriod.Week -> stringResource(if (summary.asOfDate != null) R.string.report_spent_week else R.string.report_spent_week_past)
    else -> stringResource(R.string.report_spent_income, formatVnd(summary.income))
}

@Composable
private fun summaryNote(summary: ReportSummary): Pair<String, KhonTextTone>? = when (summary.period) {
    ReportPeriod.Week -> {
        val asOf = summary.asOfDate
        (if (asOf != null) stringResource(R.string.report_as_of, weekdayName(asOf), dayAndMonth(asOf))
        else stringResource(R.string.report_whole_week)) to KhonTextTone.Brand
    }
    ReportPeriod.Month -> {
        val comparison = summary.comparison
        if (comparison == null) {
            stringResource(R.string.report_no_previous) to KhonTextTone.Secondary
        } else {
            val range = stringResource(
                R.string.report_compare_range,
                dayOfMonth(comparison.from), dayOfMonth(comparison.through), monthOfYear(comparison.from),
            )
            val difference = summary.spent - comparison.previousSpent
            when {
                difference.signum() < 0 -> stringResource(R.string.report_less, formatVnd(difference.abs()), range) to KhonTextTone.Income
                difference.signum() > 0 -> stringResource(R.string.report_more, formatVnd(difference), range) to KhonTextTone.Danger
                else -> stringResource(R.string.report_same, range) to KhonTextTone.Secondary
            }
        }
    }
    ReportPeriod.Year -> summary.monthlyAverage?.let {
        stringResource(R.string.report_average, formatVnd(it)) to KhonTextTone.Brand
    }
}

@Composable
private fun ReportBars(summary: ReportSummary) {
    val colors = LocalKhonColors.current
    val max = summary.bars.maxOf { it.amount }
    val showValues = summary.period != ReportPeriod.Year
    val barWidth = if (summary.period == ReportPeriod.Year) 20.dp else 28.dp
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        summary.bars.forEach { bar ->
            val label = barLabel(summary.period, bar.unit)
            val description = stringResource(R.string.report_bar_description, label, formatVnd(bar.amount))
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = description },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (showValues && (bar.amount.signum() > 0 || bar.highlighted)) {
                    KhonText(
                        compactAmount(bar.amount), style = KhonType.Caption,
                        tone = if (bar.highlighted) KhonTextTone.Primary else KhonTextTone.Secondary, maxLines = 1,
                    )
                }
                Box(
                    Modifier.size(barWidth, barHeight(bar, max))
                        .alpha(if (bar.highlighted) 1f else 0.35f)
                        .background(colors.primary, RoundedCornerShape(6.dp, 6.dp, 2.dp, 2.dp)),
                )
                KhonText(label, style = KhonType.Caption, tone = KhonTextTone.Secondary, maxLines = 1)
            }
        }
    }
}

private fun barHeight(bar: ReportBar, max: BigInteger): Dp {
    if (max.signum() == 0 || bar.amount.signum() == 0) return 3.dp
    val fraction = bar.amount.toDouble() / max.toDouble()
    return maxOf(3.dp, ChartHeight * fraction.toFloat())
}

@Composable
internal fun ReportCategories(summary: ReportSummary) {
    val colors = LocalKhonColors.current
    KhonText(stringResource(R.string.report_by_category), style = KhonType.TitleS, modifier = Modifier.padding(top = 4.dp))
    if (summary.categories.isEmpty()) {
        KhonText(stringResource(R.string.report_no_expense), style = KhonType.BodyM, tone = KhonTextTone.Secondary)
        return
    }
    Surface(Modifier.fillMaxWidth(), shape = CardShape, color = colors.surface, shadowElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            summary.categories.forEach { ReportCategoryRow(it) }
        }
    }
}

@Composable
private fun ReportCategoryRow(category: ReportCategory) {
    val colors = LocalKhonColors.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryIcon(category.icon, category.color, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            KhonText(category.name, style = KhonType.BodyMStrong, maxLines = 1)
            KhonText(stringResource(R.string.report_percent, category.percent), style = KhonType.LabelS, tone = KhonTextTone.Secondary)
        }
        KhonText(money(category.amount), style = KhonType.BodyMStrong, maxLines = 1, modifier = Modifier.widthIn(max = 150.dp))
    }
    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(colors.soft)) {
        Box(
            Modifier.fillMaxWidth((category.percent / 100f).coerceIn(0.02f, 1f)).height(6.dp)
                .background(khonCategoryColor(category.color, colors.primary), RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
internal fun ReportMessage(
    title: String,
    description: String?,
    action: String?,
    onAction: () -> Unit,
    glyph: KhonGlyph = KhonGlyph.Chart,
) {
    Column(
        Modifier.fillMaxWidth().padding(top = 56.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KhonIcon(glyph, null, tint = LocalKhonColors.current.secondaryText, size = 48.dp)
        KhonText(title, style = KhonType.TitleS, textAlign = TextAlign.Center)
        if (description != null) {
            KhonText(description, style = KhonType.BodyM, tone = KhonTextTone.Secondary, textAlign = TextAlign.Center)
        }
        if (action != null) KhonButton(action, onAction, Modifier.widthIn(min = 200.dp, max = 260.dp))
    }
}
