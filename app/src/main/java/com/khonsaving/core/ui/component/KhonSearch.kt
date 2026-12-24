package com.khonsaving.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

/**
 * Ô tìm kiếm một dòng, có icon kính lúp và nút xoá khi đã nhập.
 * [label] dùng cho trợ năng, [clearDescription] là mô tả của nút xoá.
 */
@Composable
internal fun KhonSearch(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    clearDescription: String,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
) {
    val colors = LocalKhonColors.current
    var focused by remember { mutableStateOf(false) }
    val outline = if (focused) colors.primary else colors.border
    val stroke = if (focused) 2.dp else 1.dp
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = label },
        textStyle = KhonType.BodyL.copy(color = colors.text),
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke() }),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .background(colors.surface, shape)
                    .border(stroke, outline, shape)
                    .padding(start = KhonSpacing.Large, end = KhonSpacing.Small),
                horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KhonIcon(KhonGlyph.Search, contentDescription = null, tint = colors.secondaryText)
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = colors.secondaryText, style = KhonType.BodyL, maxLines = 1)
                    }
                    innerTextField()
                }
                if (value.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(KhonSpacing.TouchTarget)
                            .clickable(role = Role.Button) { onValueChange("") },
                        contentAlignment = Alignment.Center,
                    ) {
                        KhonIcon(
                            KhonGlyph.Close,
                            contentDescription = clearDescription,
                            tint = colors.secondaryText,
                        )
                    }
                }
            }
        },
    )
}
