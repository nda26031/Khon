package com.khonsaving.feature.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.KhonTextAction
import com.khonsaving.core.ui.format.dateAndTime
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.feature.home.presentation.component.HomeEntryButton
import com.khonsaving.feature.home.presentation.component.HomeShortcut
import com.khonsaving.feature.home.presentation.component.HomeSubtotal
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
internal fun HomeScreen(state: HomeState, onIntent: (HomeIntent) -> Unit) {
    val calendar = ledgerCalendar(state.dateMillis)
    val overview = state.overview
    val colors = LocalKhonColors.current
    val month = calendar.get(Calendar.MONTH) + 1
    val year = calendar.get(Calendar.YEAR)
    val date = SimpleDateFormat("EEEE, dd/MM", Locale.forLanguageTag("vi-VN")).apply {
        timeZone = calendar.timeZone
    }.format(calendar.time)
    var hidden by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.home_brand), style = KhonType.TitleL, color = colors.primary)
                Text(date, style = KhonType.Caption, color = colors.secondaryText)
            }
            Surface(color = colors.surface, shape = CircleShape, shadowElevation = 2.dp) {
                Text(stringResource(R.string.home_month, month, year), Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = KhonType.LabelS)
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(Brush.horizontalGradient(listOf(colors.hero, colors.heroEnd)))
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(stringResource(R.string.home_balance, month), color = Color.White, style = KhonType.LabelS)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (hidden) "••••••" else stringResource(R.string.entry_money_display, formatVnd(overview.balance)),
                    Modifier.weight(1f), color = Color.White, style = KhonType.DisplayL,
                )
                IconButton(onClick = { hidden = !hidden }) {
                    KhonIcon(
                        if (hidden) KhonGlyph.EyeOff else KhonGlyph.Eye,
                        stringResource(if (hidden) R.string.home_show_amounts else R.string.home_hide_amounts),
                        tint = Color.White,
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.4f))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                HomeSubtotal(R.string.home_today, if (hidden) "••••" else formatVnd(overview.todaySpent), Modifier.weight(1f))
                HomeSubtotal(R.string.home_monthly_spent, if (hidden) "••••" else formatVnd(overview.monthSpent), Modifier.weight(1f), month)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeEntryButton(EntryKind.INCOME, Modifier.weight(1f)) { onIntent(HomeIntent.OpenEntry(EntryKind.INCOME)) }
            HomeEntryButton(EntryKind.EXPENSE, Modifier.weight(1f)) { onIntent(HomeIntent.OpenEntry(EntryKind.EXPENSE)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeShortcut(R.string.home_my_qr, KhonGlyph.Qr, Modifier.weight(1f)) { onIntent(HomeIntent.OpenShortcut) }
            HomeShortcut(R.string.home_pending, KhonGlyph.Clock, Modifier.weight(1f)) { onIntent(HomeIntent.OpenShortcut) }
            HomeShortcut(R.string.entry_category, KhonGlyph.Grid, Modifier.weight(1f)) { onIntent(HomeIntent.OpenShortcut) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_recent), Modifier.weight(1f), style = KhonType.TitleS, color = colors.text)
            KhonTextAction(stringResource(R.string.home_view_all), onClick = { onIntent(HomeIntent.OpenHistory) })
        }
        Surface(color = colors.surface, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                if (state.failed) {
                    KhonInlineError(stringResource(R.string.entry_error_storage))
                    KhonTextAction(stringResource(R.string.entry_retry), onClick = { onIntent(HomeIntent.Retry) })
                } else if (overview.recent.isEmpty()) {
                    Text(
                        stringResource(R.string.home_recent_empty), Modifier.padding(vertical = 16.dp),
                        style = KhonType.BodyM, color = colors.secondaryText,
                    )
                } else {
                    overview.recent.forEach { record ->
                        val transaction = record.transaction
                        val sign = if (transaction.kind == EntryKind.INCOME) "+" else "−"
                        KhonListRow(
                            title = record.categoryName,
                            subtitle = dateAndTime(transaction.transactionDate, transaction.minuteOfDay),
                            value = if (hidden) "••••" else stringResource(R.string.entry_signed_money, sign, formatVnd(transaction.amountVnd)),
                            valueColor = if (sign == "+") colors.income else colors.text,
                            icon = { CategoryIcon(record.categoryIcon, record.categoryColor, 36.dp) },
                        )
                    }
                }
            }
        }
    }
}
