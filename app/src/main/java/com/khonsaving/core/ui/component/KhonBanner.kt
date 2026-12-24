package com.khonsaving.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

internal enum class KhonBannerTone { Info, Warning, Danger }

@Composable
internal fun KhonBanner(
    message: String,
    tone: KhonBannerTone,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKhonColors.current
    val (container, iconColor, icon) = when (tone) {
        KhonBannerTone.Info -> Triple(colors.soft, colors.primary, R.drawable.khon_banner_info)
        KhonBannerTone.Warning -> Triple(colors.warningSoft, colors.warning, R.drawable.khon_banner_warning)
        KhonBannerTone.Danger -> Triple(colors.dangerSoft, colors.danger, R.drawable.khon_banner_danger)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(container, RoundedCornerShape(16.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
    ) {
        KhonIcon(icon, contentDescription = null, tint = iconColor, size = 20.dp)
        Text(message, modifier = Modifier.weight(1f), color = colors.text, style = KhonType.LabelS)
    }
}
