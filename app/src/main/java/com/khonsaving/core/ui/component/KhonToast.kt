package com.khonsaving.core.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import kotlinx.coroutines.delay

internal enum class KhonToastTone { Success, Info, Warning, Danger }

internal const val KHON_TOAST_DEFAULT_DURATION_MS = 3_000L

/** Thông báo ngắn nổi trên nội dung. Chỉ hiển thị khi [visible]; tự gọi [onDismiss] sau [durationMillis]. */
@Composable
internal fun KhonToast(
    message: String,
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    tone: KhonToastTone = KhonToastTone.Info,
    durationMillis: Long = KHON_TOAST_DEFAULT_DURATION_MS,
) {
    LaunchedEffect(visible, message) {
        if (visible) {
            delay(durationMillis)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        KhonToastContent(message, tone)
    }
}

@Composable
internal fun KhonToastContent(
    message: String,
    tone: KhonToastTone,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKhonColors.current
    val (container, iconColor, glyph) = when (tone) {
        KhonToastTone.Success -> Triple(colors.soft, colors.income, KhonGlyph.Check)
        KhonToastTone.Info -> Triple(colors.soft, colors.primary, KhonGlyph.Info)
        KhonToastTone.Warning -> Triple(colors.warningSoft, colors.warning, KhonGlyph.Warning)
        KhonToastTone.Danger -> Triple(colors.dangerSoft, colors.danger, KhonGlyph.Warning)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(container, RoundedCornerShape(16.dp))
            .padding(horizontal = KhonSpacing.Large, vertical = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KhonIcon(glyph.drawable, contentDescription = null, tint = iconColor, size = 20.dp)
        Text(
            message,
            modifier = Modifier.weight(1f),
            color = colors.text,
            style = KhonType.LabelS,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
