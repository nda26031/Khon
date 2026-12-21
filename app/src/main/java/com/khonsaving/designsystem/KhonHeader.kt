package com.khonsaving.designsystem

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khonsaving.ui.theme.KhonSpacing
import com.khonsaving.ui.theme.KhonType
import com.khonsaving.ui.theme.LocalKhonColors

internal enum class KhonHeaderType { Small, Medium, Large }

internal data class KhonHeaderIconAction(
    val glyph: KhonGlyph,
    val contentDescription: String,
    val onClick: () -> Unit,
)

internal data class KhonHeaderTextAction(
    val label: String,
    val onClick: () -> Unit,
)

/** Place inside the screen's padded content so navigation insets are applied once. */
@Composable
internal fun KhonHeader(
    label: String? = null,
    modifier: Modifier = Modifier,
    type: KhonHeaderType? = null,
    leftIcon: KhonHeaderIconAction? = null,
    rightIcon: KhonHeaderIconAction? = null,
    rightAction: KhonHeaderTextAction? = null,
) {
    if (label.isNullOrBlank() && leftIcon == null && rightIcon == null && rightAction == null) return

    val headerType = type ?: KhonHeaderType.Medium
    val titleStyle = when (headerType) {
        KhonHeaderType.Small -> KhonType.TitleS
        KhonHeaderType.Medium -> KhonType.TitleM
        KhonHeaderType.Large -> KhonType.TitleL
    }
    val colors = LocalKhonColors.current
    val verticalPadding = if (headerType == KhonHeaderType.Small) 0.dp else KhonSpacing.ExtraSmall

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = KhonSpacing.TouchTarget + verticalPadding * 2)
            .padding(vertical = verticalPadding),
        horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leftIcon?.let { HeaderIconButton(it) }
        if (label.isNullOrBlank()) {
            Spacer(Modifier.weight(1f))
        } else {
            Text(
                text = label,
                modifier = Modifier.weight(1f).semantics { heading() },
                color = colors.text,
                style = titleStyle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        rightIcon?.let { HeaderIconButton(it) }
        rightAction?.let { action ->
            Box(
                modifier = Modifier
                    .heightIn(min = KhonSpacing.TouchTarget)
                    .widthIn(min = KhonSpacing.TouchTarget)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = action.onClick)
                    .padding(horizontal = KhonSpacing.Small),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = action.label, color = colors.primary, style = KhonType.LabelL)
            }
        }
    }
}

@Composable
private fun HeaderIconButton(action: KhonHeaderIconAction) {
    Box(
        modifier = Modifier
            .size(KhonSpacing.TouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = action.onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = LocalKhonColors.current.surface,
            shadowElevation = 4.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                KhonIcon(glyph = action.glyph, contentDescription = action.contentDescription)
            }
        }
    }
}
