package com.khonsaving.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khonsaving.core.ui.theme.KhonCategoryColors
import com.khonsaving.core.ui.theme.LocalKhonColors

@Composable
internal fun CategoryIcon(iconKey: String?, colorKey: String?, diameter: Dp, selected: Boolean = false) {
    val colors = LocalKhonColors.current
    val color = khonCategoryColor(colorKey, colors.soft)
    val icon = when (iconKey) {
        "food" -> KhonGlyph.Food
        "car" -> KhonGlyph.Car
        "bag" -> KhonGlyph.Bag
        "bill" -> KhonGlyph.Bill
        "heart" -> KhonGlyph.Heart
        "book" -> KhonGlyph.Book
        "wallet", "star" -> KhonGlyph.Wallet
        "laptop" -> KhonGlyph.Laptop
        "grid" -> KhonGlyph.Grid
        else -> KhonGlyph.Plus
    }
    Surface(
        modifier = Modifier.size(diameter),
        shape = if (colorKey == null) RoundedCornerShape(17.dp) else CircleShape,
        color = color,
        border = if (selected) BorderStroke(2.dp, colors.text) else null,
    ) {
        Box(contentAlignment = Alignment.Center) {
            KhonIcon(
                icon, null,
                tint = if (colorKey == null) colors.primary else Color.White,
                size = if (diameter >= 56.dp) 24.dp else 20.dp,
            )
        }
    }
}

internal fun khonCategoryColor(colorKey: String?, fallback: Color): Color = when (colorKey) {
    "food" -> KhonCategoryColors.Food
    "travel" -> KhonCategoryColors.Transport
    "shopping" -> KhonCategoryColors.Shopping
    "bills" -> KhonCategoryColors.Bills
    "health" -> KhonCategoryColors.Health
    "study" -> KhonCategoryColors.Education
    "income" -> KhonCategoryColors.Income
    "other" -> KhonCategoryColors.Other
    else -> fallback
}
