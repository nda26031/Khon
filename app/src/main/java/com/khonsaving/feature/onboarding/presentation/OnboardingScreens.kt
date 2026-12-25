package com.khonsaving.feature.onboarding.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonBanner
import com.khonsaving.core.ui.component.KhonBannerTone
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonHeaderTextAction
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.KhonLogo
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.feature.bank.presentation.BankIntent
import com.khonsaving.feature.bank.presentation.BankState
import com.khonsaving.feature.bank.presentation.component.AppPickerSheet
import com.khonsaving.feature.bank.presentation.component.BankSelection

internal data class IntroPage(
    @get:DrawableRes val image: Int,
    @get:StringRes val title: Int,
    @get:StringRes val body: Int,
)

internal val introPages = listOf(
    IntroPage(R.drawable.intro_scan_qr, R.string.intro_scan_title, R.string.intro_scan_body),
    IntroPage(R.drawable.intro_notification, R.string.intro_notification_title, R.string.intro_notification_body),
    IntroPage(R.drawable.intro_report, R.string.intro_report_title, R.string.intro_report_body),
)

/**
 * Màn 01, đứng sau ba màn giới thiệu. Logo và tên app nằm giữa phía trên, ba nút ở chân màn.
 * Đăng nhập và Tạo tài khoản thuộc Phase sau nên chỉ báo lại; lối dùng ngay đi tiếp tới chọn ngân hàng.
 */
@Composable
internal fun WelcomeScreen(onLogin: () -> Unit, onRegister: () -> Unit, onStart: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            KhonLogo(null, Modifier.size(72.dp))
            KhonText(
                stringResource(R.string.welcome_brand),
                style = KhonType.DisplayXL,
                tone = KhonTextTone.Primary,
                textAlign = TextAlign.Center,
            )
            KhonText(
                stringResource(R.string.welcome_tagline),
                style = KhonType.TitleM,
                tone = KhonTextTone.Secondary,
                textAlign = TextAlign.Center,
            )
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Thứ tự theo Figma: lối dùng ngay không cần tài khoản nổi bật nhất, rồi tới đăng nhập và tạo tài khoản.
            KhonButton(stringResource(R.string.welcome_start), onStart, Modifier.fillMaxWidth())
            KhonButton(
                stringResource(R.string.welcome_login),
                onLogin,
                Modifier.fillMaxWidth(),
                style = KhonButtonStyle.Secondary,
            )
            KhonButton(
                stringResource(R.string.welcome_register),
                onRegister,
                Modifier.fillMaxWidth(),
                style = KhonButtonStyle.Outline,
            )
        }
    }
}

/**
 * A13: nói rõ sổ chỉ nằm trên máy này trước khi đi tiếp. Tạo tài khoản và khôi phục từ tệp thuộc Phase sau
 * nên chỉ báo lại; "Tiếp tục không đăng nhập" đi tới chọn ngân hàng.
 */
@Composable
internal fun LocalOnlyScreen(onBack: () -> Unit, onContinue: () -> Unit, onRegister: () -> Unit, onRestore: () -> Unit) {
    val colors = LocalKhonColors.current
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        KhonHeader(
            label = stringResource(R.string.local_title),
            leftIcon = KhonHeaderIconAction(KhonGlyph.Back, stringResource(R.string.navigation_back), onBack),
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KhonLogo(null, Modifier.size(56.dp))
            KhonText(stringResource(R.string.local_heading), style = KhonType.TitleL)
            KhonText(stringResource(R.string.local_subheading), style = KhonType.BodyL, tone = KhonTextTone.Secondary)
            Surface(
                Modifier.fillMaxWidth(),
                color = colors.surface,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 3.dp,
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    LocalPoint(KhonGlyph.Shield, R.string.local_point_private_title, R.string.local_point_private_body)
                    LocalPoint(KhonGlyph.Warning, R.string.local_point_loss_title, R.string.local_point_loss_body)
                    LocalPoint(KhonGlyph.Upload, R.string.local_point_backup_title, R.string.local_point_backup_body)
                }
            }
            KhonBanner(stringResource(R.string.local_note), KhonBannerTone.Info)
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            KhonButton(stringResource(R.string.local_continue), onContinue, Modifier.fillMaxWidth())
            KhonButton(
                stringResource(R.string.welcome_register),
                onRegister,
                Modifier.fillMaxWidth(),
                style = KhonButtonStyle.Outline,
            )
            KhonText(
                stringResource(R.string.local_restore),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onRestore)
                    .wrapContentHeight(Alignment.CenterVertically),
                style = KhonType.LabelL,
                tone = KhonTextTone.Brand,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun LocalPoint(glyph: KhonGlyph, @StringRes title: Int, @StringRes body: Int) {
    KhonListRow(
        title = stringResource(title),
        subtitle = stringResource(body),
        icon = { KhonIcon(glyph, null, tint = LocalKhonColors.current.primary, size = 20.dp) },
    )
}

/** Ba màn giới thiệu I01 đến I03: vuốt hoặc bấm Tiếp tục; Bỏ qua nhảy tới màn chào mừng. */
@Composable
internal fun IntroScreen(
    pager: PagerState,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit,
) {
    val last = pager.currentPage == introPages.lastIndex
    Column(Modifier.fillMaxSize()) {
        // Giữ chỗ thanh đầu ở trang cuối để bố cục không nhảy khi Bỏ qua biến mất.
        Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 24.dp), contentAlignment = Alignment.CenterEnd) {
            if (!last) {
                KhonHeader(rightAction = KhonHeaderTextAction(stringResource(R.string.onboarding_skip), onSkip))
            }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { index -> IntroPageContent(introPages[index]) }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PageDots(current = pager.currentPage, count = introPages.size)
            KhonButton(
                stringResource(if (last) R.string.onboarding_begin else R.string.onboarding_next),
                if (last) onFinish else onNext,
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun IntroPageContent(page: IntroPage) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Image(
            painterResource(page.image),
            contentDescription = null,
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(28.dp)),
            contentScale = ContentScale.Crop,
        )
        KhonText(stringResource(page.title), style = KhonType.TitleL, textAlign = TextAlign.Center)
        KhonText(
            stringResource(page.body),
            style = KhonType.BodyL,
            tone = KhonTextTone.Secondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PageDots(current: Int, count: Int) {
    val colors = LocalKhonColors.current
    val description = stringResource(R.string.onboarding_page, current + 1, count)
    Row(
        Modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(count) { index ->
            Box(
                Modifier
                    .height(8.dp)
                    .width(if (index == current) 22.dp else 8.dp)
                    .background(colors.primary, RoundedCornerShape(4.dp)),
            )
        }
    }
}

/** Màn 02: chọn ngân hàng hay dùng, đặt mặc định, hoặc bỏ qua. */
@Composable
internal fun BankSetupScreen(
    state: BankState,
    onIntent: (BankIntent) -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        KhonHeader(
            label = stringResource(R.string.setup_title),
            // Đang lưu thì chưa cho quay lại hay bỏ qua, để không rời màn khi bản lưu chưa xong.
            leftIcon = KhonHeaderIconAction(KhonGlyph.Back, stringResource(R.string.navigation_back)) {
                if (!state.saving) onBack()
            },
            rightAction = KhonHeaderTextAction(stringResource(R.string.onboarding_skip)) {
                if (!state.saving) onSkip()
            },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KhonText(stringResource(R.string.setup_heading), style = KhonType.TitleL)
            KhonText(stringResource(R.string.bank_hint), style = KhonType.BodyM, tone = KhonTextTone.Secondary)
            BankSelection(state, onIntent, grouped = false)
        }
        KhonButton(
            stringResource(R.string.setup_save),
            { onIntent(BankIntent.Save) },
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            style = KhonButtonStyle.Primary,
            enabled = !state.saving && !state.loading && state.loadError == null,
        )
    }
    AppPickerSheet(state, onIntent)
}
