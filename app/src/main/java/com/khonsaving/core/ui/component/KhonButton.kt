package com.khonsaving.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

internal enum class KhonButtonStyle { Primary, Accent, Secondary, Outline, Danger }

@Composable
internal fun KhonButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: KhonButtonStyle = KhonButtonStyle.Primary,
    enabled: Boolean = true,
) {
    val colors = LocalKhonColors.current
    val (container, content) = when (style) {
        KhonButtonStyle.Primary -> colors.primary to colors.onPrimary
        KhonButtonStyle.Accent -> colors.accent to colors.onAccent
        KhonButtonStyle.Secondary -> colors.soft to colors.primary
        KhonButtonStyle.Outline -> Color.Transparent to colors.text
        KhonButtonStyle.Danger -> colors.dangerSoft to colors.danger
    }
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.4f),
        enabled = enabled,
        color = container,
        contentColor = content,
        shape = CircleShape,
        border = if (style == KhonButtonStyle.Outline) BorderStroke(1.dp, colors.border) else null,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 52.dp)
                .padding(PaddingValues(horizontal = KhonSpacing.ExtraLarge, vertical = 8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = KhonType.LabelL, textAlign = TextAlign.Center)
        }
    }
}
