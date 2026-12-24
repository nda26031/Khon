package com.khonsaving.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

private val KeypadRows = listOf(
    listOf("1", "2", "3"),
    listOf("4", "5", "6"),
    listOf("7", "8", "9"),
    listOf("000", "0", null),
)

/**
 * Bàn phím số nhập tiền: ba hàng chữ số, hàng cuối gồm "000", "0" và nút xoá lùi.
 * Đặt ngay phía trên nút hành động ở đáy màn, bên ngoài vùng cuộn, để luôn trong tầm ngón cái.
 * [onDigit] nhận chuỗi "0".."9" hoặc "000"; [onBackspace] xoá chữ số cuối.
 */
@Composable
internal fun KhonKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    backspaceDescription: String = stringResource(R.string.entry_backspace),
) {
    val colors = LocalKhonColors.current
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KeySpacing)) {
        KeypadRows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(KeySpacing)) {
                row.forEach { key ->
                    Surface(
                        onClick = { if (key == null) onBackspace() else onDigit(key) },
                        enabled = enabled,
                        modifier = Modifier.weight(1f),
                        color = colors.surface,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Box(Modifier.heightIn(min = KhonSpacing.TouchTarget), contentAlignment = Alignment.Center) {
                            if (key == null) {
                                KhonIcon(KhonGlyph.Backspace, backspaceDescription, tint = colors.text, size = 22.dp)
                            } else {
                                KhonText(key, tone = KhonTextTone.Primary, style = KhonType.TitleM)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val KeySpacing = 6.dp
