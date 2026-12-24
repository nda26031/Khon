package com.khonsaving.core.ui.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.khonsaving.core.ui.theme.LocalKhonColors

/**
 * Bottom sheet dạng modal. Điều khiển bằng [visible]: `true` để mở, `false` để đóng có animation.
 * [onDismissRequest] được gọi khi người dùng vuốt xuống, chạm ra ngoài hoặc bấm Back;
 * nơi gọi quyết định có đặt [visible] về `false` hay không (ví dụ bỏ qua khi đang xử lý).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KhonBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var present by remember { mutableStateOf(visible) }

    LaunchedEffect(visible) {
        if (visible) {
            present = true
        } else if (present) {
            sheetState.hide()
            present = false
        }
    }

    if (present) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            containerColor = LocalKhonColors.current.page,
            dragHandle = if (showDragHandle) {
                { BottomSheetDefaults.DragHandle() }
            } else {
                null
            },
            content = content,
        )
    }
}
