package com.khonsaving.feature.category.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonBottomSheet
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.repository.ManagedCategory
import com.khonsaving.feature.category.presentation.CategoryIntent
import com.khonsaving.feature.category.presentation.CategoryState

/** Bảng thao tác cho một danh mục: đổi tên, ẩn hoặc hiện lại, và xoá khi chưa từng có giao dịch. */
@Composable
internal fun CategoryActionsSheet(state: CategoryState, onIntent: (CategoryIntent) -> Unit) {
    val colors = LocalKhonColors.current
    // Giữ danh mục cuối cùng để nội dung không biến mất giữa chừng lúc sheet đang trượt xuống.
    var shown by remember { mutableStateOf<ManagedCategory?>(null) }
    state.category(state.selectedId)?.let { shown = it }
    val category = shown
    KhonBottomSheet(
        visible = state.selectedId != null,
        onDismissRequest = { if (!state.busy) onIntent(CategoryIntent.DismissActions) },
        title = category?.name,
    ) {
        if (category != null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                KhonListRow(
                    title = stringResource(R.string.category_rename),
                    onClick = { onIntent(CategoryIntent.OpenRename(category.id)) },
                    showChevron = false,
                    icon = { KhonIcon(KhonGlyph.Edit, null, tint = colors.primary, size = 20.dp) },
                )
                if (!category.protected) {
                    KhonListRow(
                        title = stringResource(if (category.hidden) R.string.category_show else R.string.category_hide),
                        onClick = { if (!state.busy) onIntent(CategoryIntent.SetHidden(category.id, !category.hidden)) },
                        showChevron = false,
                        icon = {
                            KhonIcon(if (category.hidden) KhonGlyph.Eye else KhonGlyph.EyeOff, null, tint = colors.primary, size = 20.dp)
                        },
                    )
                    if (!category.used) {
                        KhonListRow(
                            title = stringResource(R.string.category_delete),
                            onClick = { onIntent(CategoryIntent.RequestDelete(category.id)) },
                            showChevron = false,
                            icon = { KhonIcon(KhonGlyph.Trash, null, tint = colors.danger, size = 20.dp) },
                        )
                    }
                }
                val note = when {
                    category.protected -> R.string.category_protected_note
                    category.used -> R.string.category_in_use_note
                    else -> null
                }
                if (note != null) {
                    KhonText(
                        stringResource(note), Modifier.padding(top = 8.dp),
                        style = KhonType.Caption, tone = KhonTextTone.Secondary,
                    )
                }
            }
        }
    }
}
