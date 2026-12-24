package com.khonsaving.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

@Composable
internal fun KhonBankRow(
    initials: String,
    name: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    openAppOnly: Boolean = false,
    isDefault: Boolean = false,
    onMakeDefault: (() -> Unit)? = null,
) {
    val colors = LocalKhonColors.current
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 60.dp),
        horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val defaultAction = if (checked && !isDefault && onMakeDefault != null) {
            Modifier.clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.design_system_make_default_bank),
                onClick = onMakeDefault,
            )
        } else {
            Modifier
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 60.dp)
                .then(defaultAction)
                .padding(vertical = KhonSpacing.Small),
            horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp).background(colors.soft, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials, color = colors.primary, style = KhonType.LabelS, maxLines = 1)
            }
            Column(Modifier.weight(1f)) {
                Text(name, color = colors.text, style = KhonType.BodyL, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (openAppOnly) {
                    Text(
                        stringResource(R.string.design_system_bank_open_only),
                        color = colors.secondaryText,
                        style = KhonType.LabelS,
                    )
                }
            }
        }
        if (isDefault) {
            KhonStatusTag(stringResource(R.string.design_system_bank_default), KhonStatusTone.Success)
        }
        KhonToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = stringResource(R.string.design_system_bank_toggle, name),
        )
    }
}
