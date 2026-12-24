package com.khonsaving.feature.category.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonChip
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.KhonSkeletonListRow
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.repository.ManagedCategory
import com.khonsaving.feature.category.presentation.component.CategoryActionsSheet
import com.khonsaving.feature.category.presentation.component.CategoryDeleteDialog
import com.khonsaving.feature.category.presentation.component.CategoryNameDialog

@Composable
internal fun CategoryScreen(state: CategoryState, onIntent: (CategoryIntent) -> Unit) {
    Column(Modifier.fillMaxSize().padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        KhonHeader(
            label = stringResource(R.string.category_title),
            leftIcon = KhonHeaderIconAction(KhonGlyph.Back, stringResource(R.string.navigation_back)) { onIntent(CategoryIntent.Close) },
            rightIcon = KhonHeaderIconAction(KhonGlyph.Plus, stringResource(R.string.category_add)) { onIntent(CategoryIntent.OpenAdd) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KhonChip(stringResource(R.string.entry_expense), state.kind == EntryKind.EXPENSE, { onIntent(CategoryIntent.SelectKind(EntryKind.EXPENSE)) })
            KhonChip(stringResource(R.string.entry_income), state.kind == EntryKind.INCOME, { onIntent(CategoryIntent.SelectKind(EntryKind.INCOME)) })
        }
        when {
            state.loading -> {
                val label = stringResource(R.string.loading_content)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(5) { KhonSkeletonListRow(label) } }
            }
            state.loadError != null -> {
                KhonInlineError(stringResource(state.loadError.messageRes()))
                KhonButton(stringResource(R.string.entry_retry), { onIntent(CategoryIntent.Retry) })
            }
            else -> Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CategoryCard(state.visible, onIntent)
                if (state.hidden.isNotEmpty()) {
                    KhonText(
                        stringResource(R.string.category_hidden_heading),
                        Modifier.padding(top = 6.dp),
                        style = KhonType.LabelS, tone = KhonTextTone.Secondary,
                    )
                    CategoryCard(state.hidden, onIntent)
                }
            }
        }
    }
    CategoryActionsSheet(state, onIntent)
    CategoryNameDialog(state, onIntent)
    CategoryDeleteDialog(state, onIntent)
}

@Composable
private fun CategoryCard(items: List<ManagedCategory>, onIntent: (CategoryIntent) -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = LocalKhonColors.current.surface, shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            items.forEach { category ->
                KhonListRow(
                    title = category.name,
                    subtitle = categorySubtitle(category),
                    onClick = { onIntent(CategoryIntent.OpenActions(category.id)) },
                    icon = { CategoryIcon(category.iconKey, category.colorKey, 40.dp) },
                )
            }
        }
    }
}

@Composable
internal fun categorySubtitle(category: ManagedCategory): String = when {
    category.protected -> stringResource(R.string.category_default)
    category.hidden -> when {
        category.transactionCount > 0 -> stringResource(R.string.category_hidden_count, category.transactionCount)
        category.used -> stringResource(R.string.category_hidden_no_records)
        else -> stringResource(R.string.category_hidden_unused)
    }
    category.transactionCount > 0 -> stringResource(R.string.category_count, category.transactionCount)
    category.used -> stringResource(R.string.category_no_records)
    else -> stringResource(R.string.category_unused)
}
