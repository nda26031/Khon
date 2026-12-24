package com.khonsaving.feature.home.presentation.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.EntryKind

@Composable
internal fun HomeSubtotal(@StringRes label: Int, amount: String, modifier: Modifier, month: Int? = null) {
    Column(modifier) {
        Text(if (month == null) stringResource(label) else stringResource(label, month), color = Color.White, style = KhonType.Caption)
        Text(stringResource(R.string.home_currency, amount), color = Color.White, style = KhonType.BodyMStrong)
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
            Text(stringResource(if (income) R.string.entry_income else R.string.entry_expense), style = KhonType.LabelL)
        }
    }
}

@Composable
internal fun HomeShortcut(@StringRes label: Int, icon: KhonGlyph, modifier: Modifier, onClick: () -> Unit) {
    val colors = LocalKhonColors.current
    Surface(onClick, modifier, shape = RoundedCornerShape(18.dp), color = colors.surface, shadowElevation = 2.dp) {
        Column(
            Modifier.heightIn(min = 66.dp).padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            KhonIcon(icon, null, tint = colors.primary, size = 22.dp)
            Text(stringResource(label), color = colors.text, style = KhonType.Caption)
        }
    }
}
