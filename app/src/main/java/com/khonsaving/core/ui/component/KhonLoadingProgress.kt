package com.khonsaving.core.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.khonsaving.core.ui.theme.LocalKhonColors

/**
 * Vòng tiến trình. [progress] null nghĩa là chưa biết tiến độ (quay liên tục),
 * ngược lại là giá trị 0f..1f.
 */
@Composable
internal fun KhonLoadingProgress(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    size: Dp = 32.dp,
    contentDescription: String? = null,
) {
    val colors = LocalKhonColors.current
    val sized = modifier
        .size(size)
        .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    if (progress == null) {
        CircularProgressIndicator(
            modifier = sized,
            color = colors.primary,
            trackColor = colors.soft,
            strokeWidth = 3.dp,
            strokeCap = StrokeCap.Round,
        )
    } else {
        CircularProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = sized,
            color = colors.primary,
            trackColor = colors.soft,
            strokeWidth = 3.dp,
            strokeCap = StrokeCap.Round,
        )
    }
}

/** Thanh tiến trình ngang. [progress] null nghĩa là không xác định. */
@Composable
internal fun KhonLoadingBar(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    contentDescription: String? = null,
) {
    val colors = LocalKhonColors.current
    val bar = modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(percent = 50))
        .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
    if (progress == null) {
        LinearProgressIndicator(
            modifier = bar,
            color = colors.primary,
            trackColor = colors.soft,
            strokeCap = StrokeCap.Round,
        )
    } else {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = bar,
            color = colors.primary,
            trackColor = colors.soft,
            strokeCap = StrokeCap.Round,
        )
    }
}
