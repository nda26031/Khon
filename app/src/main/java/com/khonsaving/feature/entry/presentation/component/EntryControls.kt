package com.khonsaving.feature.entry.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

@Composable
internal fun EntryKindSelector(kind: EntryKind, enabled: Boolean, choose: (EntryKind) -> Unit) {
    val colors = LocalKhonColors.current
    Row(
        Modifier.fillMaxWidth().background(colors.soft, CircleShape).padding(4.dp).selectableGroup(),
    ) {
        EntryKind.entries.forEach { option ->
            val selected = option == kind
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (selected) colors.primary else colors.soft)
                    .selectable(selected, enabled = enabled, role = Role.Tab, onClick = { choose(option) }),
                contentAlignment = Alignment.Center,
            ) {
                KhonText(
                    stringResource(if (option == EntryKind.INCOME) R.string.entry_income else R.string.entry_expense),
                    color = if (selected) colors.onPrimary else colors.primary,
                    style = KhonType.LabelL,
                )
            }
        }
    }
}

@Composable
internal fun EntryKeypad(enabled: Boolean, digit: (String) -> Unit, backspace: () -> Unit) {
    val colors = LocalKhonColors.current
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("000", "0", null))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { key ->
                    Surface(
                        onClick = { if (key == null) backspace() else digit(key) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        color = colors.surface,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                            if (key == null) {
                                KhonIcon(KhonGlyph.Backspace, stringResource(R.string.entry_backspace), tint = colors.text, size = 22.dp)
                            } else {
                                KhonText(key, tone = KhonTextTone.Primary, style = KhonType.TitleM)
                            }
                        }
                    }
                }
            }
        }
    }
}
