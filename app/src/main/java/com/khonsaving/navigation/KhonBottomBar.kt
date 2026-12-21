package com.khonsaving.navigation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.ui.theme.KhonSpacing
import com.khonsaving.ui.theme.KhonTheme
import com.khonsaving.ui.theme.KhonThemeMode
import com.khonsaving.ui.theme.LocalKhonColors

private val ScanSize = 64.dp
private val NotchTop = ScanSize / 2
private val BarBody = 52.dp

@Composable
internal fun KhonBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onScan: () -> Unit,
) {
    val colors = LocalKhonColors.current
    val navigationInsets = WindowInsets.navigationBars
    Box(Modifier.fillMaxWidth()) {
        Canvas(Modifier.matchParentSize()) {
            val left = navigationInsets.getLeft(this, layoutDirection)
            val right = navigationInsets.getRight(this, layoutDirection)
            val center = (size.width + left - right) / 2
            val top = NotchTop.toPx()
            fun dx(offset: Int) = center + offset.dp.toPx()
            fun dy(offset: Int) = top + offset.dp.toPx()
            // Figma component 8:344. Keep the notch centered as the bar width changes.
            val surface = Path().apply {
                moveTo(0f, top)
                lineTo(dx(-54), top)
                cubicTo(dx(-38), top, dx(-37), dy(8), dx(-32), dy(17))
                cubicTo(dx(-25), dy(31), dx(-13), dy(38), center, dy(38))
                cubicTo(dx(13), dy(38), dx(25), dy(31), dx(32), dy(17))
                cubicTo(dx(37), dy(8), dx(38), top, dx(54), top)
                lineTo(size.width, top)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(surface, colors.surface)
        }

        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(navigationInsets.only(
                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                ))
                .height(NotchTop + BarBody),
        ) {
            val centerSpace = (maxWidth - KhonSpacing.TouchTarget * 4)
                .coerceIn(ScanSize, 78.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .offset(y = NotchTop - 2.dp)
                    .padding(horizontal = if (maxWidth >= 280.dp) KhonSpacing.ExtraSmall else 0.dp)
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { tab ->
                    if (tab == MainTab.History) {
                        Box(Modifier.size(width = centerSpace, height = KhonSpacing.TouchTarget))
                    }
                    val selected = tab == selectedTab
                    Box(
                        Modifier
                            .weight(1f)
                            .height(KhonSpacing.TouchTarget)
                            .selectable(selected = selected, role = Role.Tab) { onSelectTab(tab) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(tab.icon),
                            contentDescription = stringResource(tab.label),
                            tint = if (selected) colors.primary else colors.secondaryText,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .size(ScanSize)
                    .clip(CircleShape)
                    .background(colors.primary)
                    .clickable(role = Role.Button, onClick = onScan),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_nav_scan),
                    contentDescription = stringResource(R.string.destination_scan),
                    tint = colors.onPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

@Preview(name = "Sáng", widthDp = 390, heightDp = 110)
@Composable
private fun LightBottomBarPreview() {
    KhonTheme(mode = KhonThemeMode.Light) {
        Box(Modifier.fillMaxSize().background(LocalKhonColors.current.page)) {
            KhonBottomBar(MainTab.Home, {}, {})
        }
    }
}

@Preview(name = "Tối", widthDp = 390, heightDp = 110)
@Composable
private fun DarkBottomBarPreview() {
    KhonTheme(mode = KhonThemeMode.Dark) {
        Box(Modifier.fillMaxSize().background(LocalKhonColors.current.page)) {
            KhonBottomBar(MainTab.Home, {}, {})
        }
    }
}
