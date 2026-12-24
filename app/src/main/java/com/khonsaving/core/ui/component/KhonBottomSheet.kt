package com.khonsaving.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

/**
 * Bottom sheet dạng modal có tiêu đề và nút đóng (X) ở góc phải.
 * Điều khiển bằng [visible]: `true` để mở, `false` để đóng có animation.
 * Luôn có thanh kéo màu xám ở giữa phía trên.
 * [onDismissRequest] được gọi khi bấm X, vuốt xuống, chạm ra ngoài hoặc bấm Back;
 * nơi gọi quyết định có đặt [visible] về `false` hay không (ví dụ bỏ qua khi đang xử lý).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun KhonBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    closeDescription: String = stringResource(R.string.entry_close),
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
            dragHandle = { KhonSheetHandle() },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = KhonSpacing.Large, end = KhonSpacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (title != null) {
                    KhonText(
                        title,
                        modifier = Modifier.weight(1f),
                        style = KhonType.TitleM,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Box(Modifier.weight(1f))
                }
                Box(
                    Modifier.size(KhonSpacing.TouchTarget).clickable(role = Role.Button, onClick = onDismissRequest),
                    contentAlignment = Alignment.Center,
                ) {
                    KhonIcon(KhonGlyph.Close, contentDescription = closeDescription, tint = LocalKhonColors.current.secondaryText, size = 20.dp)
                }
            }
            content()
        }
    }
}

/** Thanh ngang màu xám ở giữa phía trên sheet, báo hiệu có thể vuốt xuống để đóng. */
@Composable
private fun KhonSheetHandle() {
    Box(
        Modifier
            .padding(vertical = KhonSpacing.Medium)
            .size(width = 40.dp, height = 4.dp)
            .background(LocalKhonColors.current.secondaryText.copy(alpha = 0.5f), RoundedCornerShape(percent = 50)),
    )
}
