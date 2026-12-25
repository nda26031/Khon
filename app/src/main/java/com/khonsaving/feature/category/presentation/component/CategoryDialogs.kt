package com.khonsaving.feature.category.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextField
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.ledger.model.MAX_CATEGORY_LENGTH
import com.khonsaving.feature.category.presentation.CategoryIntent
import com.khonsaving.feature.category.presentation.CategoryNameError
import com.khonsaving.feature.category.presentation.CategoryState

/** Hộp thoại thêm mới hoặc đổi tên; dùng lại nhãn và quy tắc tên của màn Ghi khoản. */
@Composable
internal fun CategoryNameDialog(state: CategoryState, onIntent: (CategoryIntent) -> Unit) {
    val editor = state.editor ?: return
    val colors = LocalKhonColors.current
    AlertDialog(
        onDismissRequest = { onIntent(CategoryIntent.DismissEditor) },
        title = {
            KhonText(
                stringResource(if (editor.id == null) R.string.entry_category_new else R.string.category_rename_title),
                style = LocalTextStyle.current, tone = KhonTextTone.Inherit,
            )
        },
        text = {
            Column {
                KhonTextField(
                    editor.name, { onIntent(CategoryIntent.ChangeName(it)) }, stringResource(R.string.entry_category_name),
                    errorMessage = when (editor.nameError) {
                        CategoryNameError.Invalid -> stringResource(R.string.category_error_name)
                        CategoryNameError.Duplicate -> stringResource(R.string.category_error_duplicate)
                        null -> null
                    },
                )
                editor.failure?.let { KhonInlineError(stringResource(it.messageRes())) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onIntent(CategoryIntent.ConfirmEditor) },
                enabled = !state.busy && editor.name.trim().length in 1..MAX_CATEGORY_LENGTH,
            ) { KhonText(stringResource(R.string.entry_apply), style = LocalTextStyle.current, tone = KhonTextTone.Inherit) }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(CategoryIntent.DismissEditor) }, enabled = !state.busy) {
                KhonText(stringResource(R.string.entry_cancel), style = LocalTextStyle.current, tone = KhonTextTone.Inherit)
            }
        },
        containerColor = colors.surface,
    )
}

/** Xác nhận xoá; chỉ mở được cho danh mục chưa từng có giao dịch. */
@Composable
internal fun CategoryDeleteDialog(state: CategoryState, onIntent: (CategoryIntent) -> Unit) {
    val category = state.category(state.confirmDeleteId) ?: return
    Dialog(onDismissRequest = { onIntent(CategoryIntent.CancelDelete) }) {
        Surface(color = LocalKhonColors.current.surface, shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KhonText(stringResource(R.string.category_delete_title, category.name), style = KhonType.TitleM)
                KhonText(stringResource(R.string.category_delete_body), tone = KhonTextTone.Secondary, style = KhonType.BodyM)
                if (state.deleteBlocked) KhonInlineError(stringResource(R.string.category_error_delete))
                state.deleteFailure?.let { KhonInlineError(stringResource(it.messageRes())) }
                KhonButton(
                    stringResource(R.string.category_delete), { onIntent(CategoryIntent.ConfirmDelete) },
                    style = KhonButtonStyle.Danger, enabled = !state.busy,
                )
                KhonButton(
                    stringResource(R.string.category_keep), { onIntent(CategoryIntent.CancelDelete) },
                    style = KhonButtonStyle.Outline, enabled = !state.busy,
                )
            }
        }
    }
}
