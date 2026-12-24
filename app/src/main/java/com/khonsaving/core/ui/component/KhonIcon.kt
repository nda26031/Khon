package com.khonsaving.core.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.core.ui.theme.LocalKhonDarkTheme

internal enum class KhonGlyph(@get:DrawableRes val drawable: Int) {
    Home(R.drawable.ic_nav_home),
    Chart(R.drawable.ic_nav_report),
    History(R.drawable.ic_khon_history),
    Person(R.drawable.ic_khon_person),
    Scan(R.drawable.ic_khon_scan),
    Qr(R.drawable.ic_khon_qr),
    Clock(R.drawable.ic_khon_clock),
    Grid(R.drawable.ic_khon_grid),
    Wallet(R.drawable.ic_khon_wallet),
    Food(R.drawable.ic_khon_food),
    Bag(R.drawable.ic_khon_bag),
    Car(R.drawable.ic_khon_car),
    Laptop(R.drawable.ic_khon_laptop),
    Bill(R.drawable.ic_khon_bill),
    Heart(R.drawable.ic_khon_heart),
    Book(R.drawable.ic_khon_book),
    Down(R.drawable.ic_khon_down),
    Up(R.drawable.ic_khon_up),
    Transfer(R.drawable.ic_khon_transfer),
    Back(R.drawable.ic_khon_back),
    Close(R.drawable.ic_khon_close),
    Chevron(R.drawable.ic_khon_chevron),
    Expand(R.drawable.ic_khon_expand),
    Check(R.drawable.ic_khon_check),
    Plus(R.drawable.ic_khon_plus),
    Search(R.drawable.ic_khon_search),
    Filter(R.drawable.ic_khon_filter),
    Calendar(R.drawable.ic_khon_calendar),
    Eye(R.drawable.ic_khon_eye),
    EyeOff(R.drawable.ic_khon_eye_off),
    Bell(R.drawable.ic_khon_bell),
    Shield(R.drawable.ic_khon_shield),
    Cloud(R.drawable.ic_khon_cloud),
    Upload(R.drawable.ic_khon_upload),
    Download(R.drawable.ic_khon_download),
    Trash(R.drawable.ic_khon_trash),
    Edit(R.drawable.ic_khon_edit),
    Copy(R.drawable.ic_khon_copy),
    Share(R.drawable.ic_khon_share),
    Image(R.drawable.ic_khon_image),
    Flash(R.drawable.ic_khon_flash),
    Bank(R.drawable.ic_khon_bank),
    Palette(R.drawable.ic_khon_palette),
    Info(R.drawable.ic_khon_info),
    Warning(R.drawable.ic_khon_warning),
    Link(R.drawable.ic_khon_link),
    Backspace(R.drawable.ic_khon_backspace),
}

@Composable
internal fun KhonIcon(
    glyph: KhonGlyph,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalKhonColors.current.text,
    size: Dp = 24.dp,
) {
    KhonIcon(glyph.drawable, contentDescription, tint, modifier, size)
}

@Composable
internal fun KhonIcon(
    @DrawableRes drawable: Int,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Icon(
        painter = painterResource(drawable),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}

internal enum class KhonLogoTone { Color, OnHero }

@Composable
internal fun KhonLogo(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tone: KhonLogoTone = KhonLogoTone.Color,
) {
    // OnHero và Color ở chế độ tối dùng chung bộ hình trắng và xanh bạc hà.
    val drawable = if (tone == KhonLogoTone.OnHero || LocalKhonDarkTheme.current) {
        R.drawable.khon_logo_on_hero
    } else {
        R.drawable.khon_logo_color
    }
    Image(
        painter = painterResource(drawable),
        contentDescription = contentDescription,
        modifier = modifier.size(96.dp),
    )
}
