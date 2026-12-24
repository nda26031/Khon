package com.khonsaving.core.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

internal enum class KhonStatusTone { Warning, Success, Danger, Neutral }

@Composable
internal fun KhonStatusTag(
    label: String,
    tone: KhonStatusTone,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKhonColors.current
    val (container, content) = when (tone) {
        KhonStatusTone.Warning -> colors.warningSoft to colors.warning
        KhonStatusTone.Success -> colors.soft to colors.income
        KhonStatusTone.Danger -> colors.dangerSoft to colors.danger
        KhonStatusTone.Neutral -> colors.page to colors.secondaryText
    }
    Surface(modifier = modifier, shape = CircleShape, color = container, contentColor = content) {
        KhonText(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = KhonSpacing.ExtraSmall),
            style = KhonType.LabelS,
            tone = KhonTextTone.Inherit,
        )
    }
}
