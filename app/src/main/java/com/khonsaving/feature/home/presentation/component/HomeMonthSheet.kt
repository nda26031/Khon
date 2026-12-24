package com.khonsaving.feature.home.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonBottomSheet
import com.khonsaving.core.ui.component.KhonChip
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextAction
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.feature.home.presentation.HomeMonth

/** Số năm lùi tối đa so với năm hiện tại trong bảng chọn tháng. */
private const val YEARS_BACK = 10

/**
 * Bảng chọn tháng của Trang chủ: đổi năm bằng hai mũi tên, chọn tháng bằng lưới 3 cột.
 * Không cho chọn tháng tương lai. [onSelect] nhận `null` khi người dùng quay về tháng hiện tại
 * (để Trang chủ tự theo ngày thực, kể cả khi sang tháng mới).
 */
@Composable
internal fun HomeMonthSheet(
    visible: Boolean,
    period: HomeMonth,
    current: HomeMonth,
    onSelect: (HomeMonth?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    KhonBottomSheet(visible, onDismissRequest, title = stringResource(R.string.home_pick_month)) {
        // Nội dung sheet chỉ được dựng khi đang mở, nên năm đang xem tự quay về năm của kỳ hiện tại
        // mỗi lần mở lại (không giữ năm đã lật trước đó nếu chưa chọn).
        var year by rememberSaveable(period.year) { mutableIntStateOf(period.year) }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val canGoBack = year > current.year - YEARS_BACK
                val canGoForward = year < current.year
                val ink = LocalKhonColors.current.text
                IconButton(onClick = { year -= 1 }, enabled = canGoBack) {
                    KhonIcon(
                        KhonGlyph.Chevron, stringResource(R.string.home_previous_year),
                        Modifier.rotate(180f), tint = ink.copy(alpha = if (canGoBack) 1f else 0.3f),
                    )
                }
                KhonText(year.toString(), Modifier.weight(1f), style = KhonType.TitleS, textAlign = TextAlign.Center)
                IconButton(onClick = { year += 1 }, enabled = canGoForward) {
                    KhonIcon(
                        KhonGlyph.Chevron, stringResource(R.string.home_next_year),
                        tint = ink.copy(alpha = if (canGoForward) 1f else 0.3f),
                    )
                }
            }
            for (row in 0 until 4) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (column in 0 until 3) {
                        val month = row * 3 + column + 1
                        val option = HomeMonth(year, month)
                        KhonChip(
                            label = stringResource(R.string.home_month_option, month),
                            selected = option == period,
                            onClick = { onSelect(option.takeUnless { it == current }) },
                            modifier = Modifier.weight(1f),
                            enabled = year < current.year || (year == current.year && month <= current.month),
                        )
                    }
                }
            }
            if (period != current) {
                KhonTextAction(stringResource(R.string.home_back_to_current_month), onClick = { onSelect(null) })
            }
        }
    }
}
