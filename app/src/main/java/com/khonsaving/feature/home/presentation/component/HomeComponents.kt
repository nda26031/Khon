package com.khonsaving.feature.home.presentation.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonSkeleton
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.EntryKind

/** [amount] là chuỗi đã định dạng đầy đủ (có "đ" khi hiện số, chỉ dấu chấm khi ẩn). */
@Composable
internal fun HomeSubtotal(
    @StringRes label: Int,
    amount: String,
    modifier: Modifier,
    month: Int? = null,
    loading: Boolean = false,
) {
    Column(modifier) {
        KhonText(if (month == null) stringResource(label) else stringResource(label, month), tone = KhonTextTone.OnHero, style = KhonType.Caption)
        if (loading) {
            KhonSkeleton(Modifier.padding(top = 4.dp).width(72.dp), height = 14.dp)
        } else {
            KhonText(amount, tone = KhonTextTone.OnHero, style = KhonType.BodyMStrong)
        }
    }
}

@Composable
internal fun HomeEntryButton(kind: EntryKind, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalKhonColors.current
    val income = kind == EntryKind.INCOME
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = if (income) colors.soft else colors.primary,
        contentColor = if (income) colors.primary else colors.onPrimary,
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            Modifier.heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KhonIcon(
                if (income) KhonGlyph.Down else KhonGlyph.Up, null,
                tint = if (income) colors.primary else colors.onPrimary, size = 20.dp,
            )
            KhonText(stringResource(if (income) R.string.entry_income else R.string.entry_expense), style = KhonType.LabelL, tone = KhonTextTone.Inherit)
        }
    }
}

@Composable
internal fun HomeShortcut(
    @StringRes label: Int,
    icon: KhonGlyph,
    modifier: Modifier,
    badge: Int = 0,
    onClick: () -> Unit,
) {
    val colors = LocalKhonColors.current
    Surface(onClick, modifier, shape = RoundedCornerShape(16.dp), color = colors.surface, shadowElevation = 2.dp) {
        Box {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 66.dp).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
                KhonIcon(icon, null, tint = colors.primary, size = 22.dp)
                KhonText(stringResource(label), tone = KhonTextTone.Primary, style = KhonType.Caption)
            }
            if (badge > 0) {
                val description = pluralStringResource(R.plurals.home_pending_badge, badge, badge)
                Box(
                    Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 10.dp)
                        .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                        .background(colors.danger, CircleShape)
                        .semantics { contentDescription = description },
                    contentAlignment = Alignment.Center,
                ) {
                    KhonText(
                        if (badge > 99) "99+" else badge.toString(),
                        Modifier.padding(horizontal = 5.dp),
                        style = KhonType.Caption, tone = KhonTextTone.OnHero,
                    )
                }
            }
        }
    }
}

/** Thẻ trạng thái sổ trống: hướng người dùng ghi khoản đầu tiên hoặc quét QR. */
@Composable
internal fun HomeEmptyCard(modifier: Modifier = Modifier) {
    val colors = LocalKhonColors.current
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = colors.surface) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KhonIcon(KhonGlyph.Wallet, null, tint = colors.primary, size = 32.dp)
            KhonText(stringResource(R.string.home_empty_title), style = KhonType.TitleS)
            KhonText(
                stringResource(R.string.home_empty_hint),
                style = KhonType.BodyM, tone = KhonTextTone.Secondary, textAlign = TextAlign.Center,
            )
        }
    }
}
