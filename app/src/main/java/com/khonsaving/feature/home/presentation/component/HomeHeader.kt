package com.khonsaving.feature.home.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonLogo
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.core.ui.theme.LocalKhonDarkTheme
import com.khonsaving.domain.ledger.model.ledgerCalendar
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
internal fun HomeHeader(dateMillis: Long) {
    val date = remember(dateMillis) {
        val calendar = ledgerCalendar(dateMillis)
        SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).apply {
            timeZone = calendar.timeZone
        }.format(calendar.time)
            // Figma viết hoa từng chữ của thứ: "Thứ Năm", "Chủ Nhật".
            .split(" ").joinToString(" ") { word -> word.replaceFirstChar { it.titlecase() } }
    }
    val colors = LocalKhonColors.current
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        KhonLogo(stringResource(R.string.home_brand), Modifier.size(48.dp))
        Surface(
            color = colors.surface, shape = CircleShape,
            shadowElevation = if (LocalKhonDarkTheme.current) 0.dp else 4.dp,
        ) {
            KhonText(
                date, Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                style = KhonType.LabelS, tone = KhonTextTone.Primary,
            )
        }
    }
}
