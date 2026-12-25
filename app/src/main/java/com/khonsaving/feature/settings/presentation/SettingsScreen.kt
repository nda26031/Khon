package com.khonsaving.feature.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderType
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.theme.LocalKhonColors

/**
 * Tab Cài đặt. Hiện mới có lối vào Ngân hàng sử dụng (F02); phần còn lại thuộc F15.
 */
@Composable
internal fun SettingsScreen(openBanks: () -> Unit) {
    val colors = LocalKhonColors.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KhonHeader(label = stringResource(R.string.destination_settings), type = KhonHeaderType.Large)
        Surface(Modifier.fillMaxWidth(), color = colors.surface, shape = RoundedCornerShape(20.dp), shadowElevation = 3.dp) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                KhonListRow(
                    title = stringResource(R.string.bank_title),
                    subtitle = stringResource(R.string.settings_banks_subtitle),
                    onClick = openBanks,
                    icon = { KhonIcon(KhonGlyph.Bank, null, tint = colors.primary, size = 24.dp) },
                )
            }
        }
    }
}
