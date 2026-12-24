package com.khonsaving.feature.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonSkeletonListRow
import com.khonsaving.core.ui.component.KhonSkeleton
import com.khonsaving.core.ui.component.KhonTextTone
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
import com.khonsaving.feature.home.presentation.component.HomeEmptyCard
import com.khonsaving.feature.home.presentation.component.HomeEntryButton
import com.khonsaving.feature.home.presentation.component.HomeHeader
import com.khonsaving.feature.home.presentation.component.HomeMonthSheet
import com.khonsaving.feature.home.presentation.component.HomeShortcut
import com.khonsaving.feature.home.presentation.component.HomeSubtotal
import java.math.BigInteger
import java.util.Calendar

@Composable
internal fun HomeScreen(state: HomeState, onIntent: (HomeIntent) -> Unit) {
    val calendar = ledgerCalendar(state.dateMillis)
    val overview = state.overview
    val colors = LocalKhonColors.current
    val current = calendar.toHomeMonth()
    val period = state.period
    val month = period.month
    // Chỉ ghi kèm năm khi đang xem tháng của năm khác, cho gọn như Figma.
    val sameYear = period.year == current.year
    val balanceLabel = if (sameYear) stringResource(R.string.home_balance, month) else stringResource(R.string.home_balance_year, month, period.year)
    val spentLabel = if (sameYear) stringResource(R.string.home_monthly_spent, month) else stringResource(R.string.home_monthly_spent_year, month, period.year)
    val todayLabel = stringResource(R.string.home_today)
    var picking by rememberSaveable { mutableStateOf(false) }
    val loadingText = stringResource(R.string.loading_content)
    var hidden by rememberSaveable { mutableStateOf(false) }
    val unavailable = stringResource(R.string.home_amount_unavailable)
    val unavailableText = stringResource(R.string.home_amount_unavailable_description)
    val subtotal: @Composable (BigInteger) -> String = { amount ->
        when {
            state.failed -> unavailable
            hidden -> "••••"
            else -> stringResource(R.string.home_currency, formatVnd(amount))
        }
    }
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HomeHeader(state.dateMillis)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(Brush.horizontalGradient(listOf(colors.hero, colors.heroEnd)))
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        ) {
            // Chạm dòng này để chọn tháng; vùng chạm cao 48dp nên thẻ cao hơn Figma 16dp.
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(
                        onClickLabel = stringResource(R.string.home_pick_month),
                        role = Role.Button,
                    ) { picking = true },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                KhonText(balanceLabel, tone = KhonTextTone.OnHero, style = KhonType.LabelS)
                KhonIcon(KhonGlyph.Chevron, null, Modifier.rotate(90f), tint = Color.White, size = 16.dp)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (state.loading) {
                    KhonSkeleton(
                        Modifier.weight(1f).padding(vertical = 8.dp).semantics { contentDescription = loadingText },
                        height = 34.dp,
                    )
                } else {
                    // Khi đọc sổ lỗi không được hiện 0đ vì dễ hiểu nhầm là sổ đã hết tiền.
                    KhonText(
                        when {
                            state.failed -> unavailable
                            hidden -> stringResource(R.string.entry_money_display, "••••••")
                            else -> stringResource(R.string.entry_money_display, formatVnd(overview.balance))
                        },
                        Modifier.weight(1f).semantics { if (state.failed) contentDescription = unavailableText },
                        tone = KhonTextTone.OnHero, style = KhonType.DisplayL,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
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
                HomeSubtotal(todayLabel, subtotal(overview.todaySpent), Modifier.weight(1f), state.loading)
                HomeSubtotal(spentLabel, subtotal(overview.monthSpent), Modifier.weight(1f), state.loading)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeEntryButton(EntryKind.INCOME, Modifier.weight(1f)) { onIntent(HomeIntent.OpenEntry(EntryKind.INCOME)) }
            HomeEntryButton(EntryKind.EXPENSE, Modifier.weight(1f)) { onIntent(HomeIntent.OpenEntry(EntryKind.EXPENSE)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HomeShortcut(R.string.home_my_qr, KhonGlyph.Qr, Modifier.weight(1f)) { onIntent(HomeIntent.OpenMyQr) }
            HomeShortcut(R.string.home_pending, KhonGlyph.Clock, Modifier.weight(1f), badge = state.pendingCount) { onIntent(HomeIntent.OpenPending) }
            HomeShortcut(R.string.entry_category, KhonGlyph.Grid, Modifier.weight(1f)) { onIntent(HomeIntent.OpenCategories) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            KhonText(stringResource(R.string.home_recent), Modifier.weight(1f), style = KhonType.TitleS, tone = KhonTextTone.Primary)
            if (overview.recent.isNotEmpty()) {
                KhonTextAction(stringResource(R.string.home_view_all), onClick = { onIntent(HomeIntent.OpenHistory) })
            }
        }
        if (state.loading) {
            repeat(3) { KhonSkeletonListRow(loadingText) }
        } else if (!state.failed && overview.recent.isEmpty()) {
            HomeEmptyCard()
        } else Surface(color = colors.surface, shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                if (state.failed) {
                    KhonInlineError(stringResource(R.string.entry_error_storage))
                    KhonTextAction(stringResource(R.string.entry_retry), onClick = { onIntent(HomeIntent.Retry) })
                } else {
                    overview.recent.forEach { record ->
                        val transaction = record.transaction
                        val sign = if (transaction.kind == EntryKind.INCOME) "+" else "−"
                        KhonListRow(
                            title = record.categoryName,
                            subtitle = dateAndTime(transaction.transactionDate, transaction.minuteOfDay),
                            value = if (hidden) "••••" else stringResource(R.string.entry_signed_money, sign, formatVnd(transaction.amountVnd)),
                            // Khi ẩn số vẫn giữ màu thu/chi để không mất tín hiệu loại khoản (khớp Figma 05).
                            valueColor = if (sign == "+") colors.income else colors.text,
                            icon = { CategoryIcon(record.categoryIcon, record.categoryColor, 36.dp) },
                            // Mở đúng chi tiết theo ID; Figma không có mũi tên ở các dòng này.
                            onClick = { onIntent(HomeIntent.OpenRecord(transaction.id)) },
                            showChevron = false,
                        )
                    }
                }
            }
        }
    }
    HomeMonthSheet(
        visible = picking,
        period = period,
        current = current,
        onSelect = { month ->
            onIntent(HomeIntent.SelectMonth(month))
            picking = false
        },
        onDismissRequest = { picking = false },
    )
}
