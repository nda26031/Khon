package com.khonsaving.feature.bank.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.text.searchKey
import com.khonsaving.core.ui.component.KhonBottomSheet
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.KhonSearch
import com.khonsaving.core.ui.component.KhonSkeletonListRow
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.feature.bank.presentation.AppPickerState
import com.khonsaving.feature.bank.presentation.BankIntent
import com.khonsaving.feature.bank.presentation.BankState

/** Chọn thêm một app đã cài trên máy (UR-BK-02). Chỉ hỏi app có biểu tượng ở màn hình chính. */
@Composable
internal fun AppPickerSheet(state: BankState, onIntent: (BankIntent) -> Unit) {
    // Giữ trạng thái cuối để nội dung không biến mất giữa chừng lúc sheet đang trượt xuống.
    var shown by remember { mutableStateOf<AppPickerState?>(null) }
    state.picker?.let { shown = it }
    val picker = shown
    KhonBottomSheet(
        visible = state.picker != null,
        onDismissRequest = { onIntent(BankIntent.ClosePicker) },
        title = stringResource(R.string.bank_picker_title),
    ) {
        if (picker != null) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KhonSearch(
                    value = picker.query,
                    onValueChange = { onIntent(BankIntent.ChangePickerQuery(it)) },
                    placeholder = stringResource(R.string.bank_picker_search),
                    label = stringResource(R.string.bank_picker_search),
                    clearDescription = stringResource(R.string.bank_search_clear),
                )
                PickerList(picker, state, onIntent)
            }
        }
    }
}

@Composable
private fun PickerList(picker: AppPickerState, state: BankState, onIntent: (BankIntent) -> Unit) {
    when {
        picker.loading -> {
            val label = stringResource(R.string.loading_content)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(4) { KhonSkeletonListRow(label) } }
        }
        picker.error != null -> KhonInlineError(stringResource(picker.error.messageRes()))
        else -> {
            val key = picker.query.searchKey()
            // App đã có trong danh sách (kể cả đang tắt) không hiện lại, để khỏi thêm trùng.
            val taken = state.customApps.map { it.id }.toSet()
            val items = picker.installed.filter {
                PaymentApp.customId(it.packageName) !in taken && key in it.label.searchKey()
            }
            if (items.isEmpty()) {
                KhonText(
                    stringResource(R.string.bank_picker_empty),
                    Modifier.padding(vertical = 8.dp),
                    style = KhonType.BodyM,
                    tone = KhonTextTone.Secondary,
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(items, key = { it.packageName }) { app ->
                        KhonListRow(
                            title = app.label,
                            onClick = { onIntent(BankIntent.PickInstalled(app)) },
                            showChevron = false,
                        )
                    }
                }
            }
        }
    }
}
