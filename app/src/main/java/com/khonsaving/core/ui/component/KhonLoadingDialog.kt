package com.khonsaving.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

/**
 * Hộp thoại chặn thao tác trong lúc xử lý. Mặc định không đóng khi chạm ngoài hay bấm Back;
 * truyền [onDismissRequest] để cho phép huỷ.
 */
@Composable
internal fun KhonLoadingDialog(
    message: String,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    onDismissRequest: (() -> Unit)? = null,
) {
    val cancellable = onDismissRequest != null
    Dialog(
        onDismissRequest = { onDismissRequest?.invoke() },
        properties = DialogProperties(
            dismissOnBackPress = cancellable,
            dismissOnClickOutside = cancellable,
        ),
    ) {
        KhonLoadingDialogContent(message, modifier, progress)
    }
}

@Composable
internal fun KhonLoadingDialogContent(
    message: String,
    modifier: Modifier = Modifier,
    progress: Float? = null,
) {
    val colors = LocalKhonColors.current
    Column(
        modifier = modifier
            .widthIn(min = 160.dp, max = 280.dp)
            .background(colors.surface, RoundedCornerShape(20.dp))
            .padding(KhonSpacing.ExtraLarge)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KhonSpacing.Large),
    ) {
        KhonLoadingProgress(progress = progress, size = 40.dp)
        Text(
            message,
            color = colors.text,
            style = KhonType.BodyM,
            textAlign = TextAlign.Center,
        )
    }
}
