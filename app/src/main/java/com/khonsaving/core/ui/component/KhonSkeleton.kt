package com.khonsaving.core.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.LocalKhonColors

/** Khối giữ chỗ nhấp nháy khi dữ liệu đang tải. */
@Composable
internal fun KhonSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    cornerRadius: Dp = 8.dp,
) {
    val transition = rememberInfiniteTransition(label = "khonSkeleton")
    val alpha = transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "khonSkeletonAlpha",
    )
    Box(
        modifier = modifier
            .height(height)
            .alpha(alpha.value)
            .background(LocalKhonColors.current.border, RoundedCornerShape(cornerRadius)),
    )
}

@Composable
internal fun KhonSkeletonCircle(size: Dp, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "khonSkeletonCircle")
    val alpha = transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "khonSkeletonCircleAlpha",
    )
    Box(
        modifier = modifier
            .size(size)
            .alpha(alpha.value)
            .background(LocalKhonColors.current.border, CircleShape),
    )
}

/** Skeleton mô phỏng một dòng danh sách: icon tròn, hai dòng chữ và giá trị. */
@Composable
internal fun KhonSkeletonListRow(
    loadingDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalKhonColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(16.dp))
            .padding(KhonSpacing.Large)
            .semantics { contentDescription = loadingDescription },
        horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KhonSkeletonCircle(40.dp, Modifier.clearAndSetSemantics {})
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KhonSpacing.Small)) {
            KhonSkeleton(Modifier.fillMaxWidth(0.6f), height = 14.dp)
            KhonSkeleton(Modifier.fillMaxWidth(0.35f), height = 12.dp)
        }
        KhonSkeleton(Modifier.size(width = 56.dp, height = 14.dp))
    }
}
