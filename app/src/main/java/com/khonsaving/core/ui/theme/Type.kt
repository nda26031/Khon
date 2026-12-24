package com.khonsaving.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.khonsaving.R

private val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
)

internal object KhonType {
    val DisplayXL = style(44, 52, FontWeight.Bold)
    val DisplayL = style(34, 42, FontWeight.Bold)
    val TitleL = style(24, 32, FontWeight.Bold)
    val TitleM = style(18, 26, FontWeight.SemiBold)
    val TitleS = style(16, 22, FontWeight.SemiBold)
    val BodyL = style(16, 24)
    val BodyM = style(14, 20)
    val BodyMStrong = style(14, 20, FontWeight.SemiBold)
    val LabelL = style(15, 20, FontWeight.SemiBold)
    val LabelS = style(12, 16, FontWeight.Medium)
    val Caption = style(11, 15)

    private fun style(size: Int, height: Int, weight: FontWeight = FontWeight.Normal) =
        TextStyle(
            fontFamily = BeVietnamPro,
            fontWeight = weight,
            fontSize = size.sp,
            lineHeight = height.sp,
        )
}

internal val KhonTypography = Typography(
    displayLarge = KhonType.DisplayXL,
    displayMedium = KhonType.DisplayL,
    displaySmall = KhonType.DisplayL,
    headlineLarge = KhonType.DisplayL,
    headlineMedium = KhonType.TitleL,
    headlineSmall = KhonType.TitleL,
    titleLarge = KhonType.TitleL,
    titleMedium = KhonType.TitleM,
    titleSmall = KhonType.TitleS,
    bodyLarge = KhonType.BodyL,
    bodyMedium = KhonType.BodyM,
    bodySmall = KhonType.Caption,
    labelLarge = KhonType.LabelL,
    labelMedium = KhonType.LabelS,
    labelSmall = KhonType.Caption,
)
