package com.khonsaving.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.ui.theme.KhonSpacing
import com.khonsaving.ui.theme.KhonType
import com.khonsaving.ui.theme.LocalKhonColors

@Composable
internal fun KhonListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    showChevron: Boolean = onClick != null,
    icon: (@Composable () -> Unit)? = null,
) {
    val colors = LocalKhonColors.current
    val action = if (onClick == null) Modifier else Modifier.clickable(
        role = Role.Button,
        onClick = onClick,
    )
    Row(
        modifier = modifier.fillMaxWidth().then(action).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).background(colors.soft, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (icon == null) {
                KhonIcon(R.drawable.khon_list_icon, null, colors.primary, size = 20.dp)
            } else {
                icon()
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = colors.text, style = KhonType.BodyMStrong)
            if (subtitle != null) {
                Text(subtitle, color = colors.secondaryText, style = KhonType.LabelS)
            }
        }
        if (value != null) {
            Text(
                value,
                modifier = Modifier.widthIn(max = 120.dp),
                color = colors.text,
                style = KhonType.BodyMStrong,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showChevron) {
            KhonIcon(R.drawable.khon_list_chevron, null, colors.secondaryText, size = 16.dp)
        }
    }
}
