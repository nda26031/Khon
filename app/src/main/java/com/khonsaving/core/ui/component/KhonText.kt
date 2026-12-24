package com.khonsaving.core.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

internal enum class KhonTextTone { Primary, Secondary, Brand, OnHero, Income, Danger, Warning, Inherit }

@Composable
internal fun KhonText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = KhonType.BodyM,
    tone: KhonTextTone = KhonTextTone.Primary,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    color: Color = Color.Unspecified,
) {
    val colors = LocalKhonColors.current
    val toneColor = when (tone) {
        KhonTextTone.Primary -> colors.text
        KhonTextTone.Secondary -> colors.secondaryText
        KhonTextTone.Brand -> colors.primary
        KhonTextTone.OnHero -> Color.White
        KhonTextTone.Income -> colors.income
        KhonTextTone.Danger -> colors.danger
        KhonTextTone.Warning -> colors.warning
        KhonTextTone.Inherit -> Color.Unspecified
    }
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = if (color == Color.Unspecified) toneColor else color,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
    )
}

internal enum class KhonTextActionSize { Small, Large }

@Composable
internal fun KhonTextAction(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: KhonTextActionSize = KhonTextActionSize.Large,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .heightIn(min = KhonSpacing.TouchTarget)
            .widthIn(min = KhonSpacing.TouchTarget)
            .clip(RoundedCornerShape(percent = 50))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = KhonSpacing.Small, vertical = KhonSpacing.ExtraSmall),
        contentAlignment = Alignment.Center,
    ) {
        KhonText(
            text = text,
            style = when (size) {
                KhonTextActionSize.Small -> KhonType.LabelS
                KhonTextActionSize.Large -> KhonType.LabelL
            },
            tone = if (enabled) KhonTextTone.Brand else KhonTextTone.Secondary,
            textAlign = TextAlign.Center,
        )
    }
}
