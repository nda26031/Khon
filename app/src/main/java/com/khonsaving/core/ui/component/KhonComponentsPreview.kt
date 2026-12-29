package com.khonsaving.core.ui.component

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khonsaving.navigation.KhonBottomBar
import com.khonsaving.R
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.core.ui.theme.KhonThemeMode
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors

@Preview(name = "Sáng", widthDp = 390, showBackground = true)
@Preview(name = "Tối", widthDp = 390, showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ControlsPreview() = KhonTheme {
    var input by remember { mutableStateOf("Giá trị nhập") }
    PreviewColumn {
        KhonButtonStyle.entries.forEach { style ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KhonButton("Nút hành động", {}, Modifier.weight(1f), style = style)
                KhonButton("Nút hành động", {}, Modifier.weight(1f), style = style, enabled = false)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KhonChip("Lựa chọn", selected = false, onClick = {})
            KhonChip("Lựa chọn", selected = true, onClick = {})
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KhonToggle(true, {}, "Đã bật")
            KhonToggle(false, {}, "Đã tắt")
        }
        KhonTextField(input, { input = it }, "Nhãn trường")
        KhonTextField("", {}, "Nhãn trường", errorMessage = "Kiểm tra lại trường này")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Preview(name = "Sáng", widthDp = 390, showBackground = true)
@Preview(name = "Tối", widthDp = 390, showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun ContentPreview() = KhonTheme {
    PreviewColumn {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KhonGlyph.entries.forEach { KhonIcon(it, contentDescription = null) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KhonLogo(contentDescription = "Khôn")
            Box(Modifier.background(LocalKhonColors.current.hero)) {
                KhonLogo(contentDescription = "Khôn", tone = KhonLogoTone.OnHero)
            }
        }
        KhonListRow("Tiêu đề", subtitle = "Mô tả ngắn", value = "Giá trị", onClick = {})
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KhonStatusTone.entries.forEach { KhonStatusTag("Trạng thái", it) }
        }
        KhonBannerTone.entries.forEach {
            KhonBanner("Nội dung thông báo ngắn, rõ việc cần làm tiếp.", it)
        }
        KhonBankRow("MB", "MB Bank", true, {}, status = stringResource(R.string.design_system_bank_open_only), isDefault = true, logo = R.drawable.bank_mb)
        KhonBankRow("VD", "Ngân hàng ví dụ", false, {})
    }
}

@Preview(name = "Không chọn tab", widthDp = 390)
@Composable
private fun NoSelectedTabPreview() = KhonTheme(mode = KhonThemeMode.Light) {
    Box(Modifier.fillMaxWidth().background(LocalKhonColors.current.page)) {
        KhonBottomBar(null, {}, {})
    }
}

@Composable
private fun PreviewColumn(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(LocalKhonColors.current.page).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Preview(name = "Header · Sáng", widthDp = 390)
@Preview(name = "Header · Tối", widthDp = 390, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Header · Màn hẹp, chữ lớn", widthDp = 320, fontScale = 1.5f)
@Composable
private fun HeadersPreview() = KhonTheme {
    val back = KhonHeaderIconAction(KhonGlyph.Back, "Quay lại") {}
    PreviewColumn {
        KhonHeader(label = "Đăng nhập", type = KhonHeaderType.Small, leftIcon = back)
        KhonHeader(
            label = "Lịch sử",
            type = KhonHeaderType.Large,
            rightIcon = KhonHeaderIconAction(KhonGlyph.Filter, "Bộ lọc") {},
        )
        KhonHeader(
            label = "Chi tiết khoản",
            leftIcon = back,
            rightIcon = KhonHeaderIconAction(KhonGlyph.Edit, "Sửa khoản") {},
        )
        KhonHeader(
            label = "Ngân hàng sử dụng",
            leftIcon = back,
            rightAction = KhonHeaderTextAction("Xong") {},
        )
        KhonHeader(label = "Cài đặt", type = KhonHeaderType.Large)
    }
}

@Preview(name = "Chữ · Sáng", widthDp = 390)
@Preview(name = "Chữ · Tối", widthDp = 390, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Chữ · Màn hẹp, chữ lớn", widthDp = 320, fontScale = 1.5f)
@Composable
private fun TextPreview() = KhonTheme {
    PreviewColumn {
        KhonText("750.000đ", style = KhonType.DisplayXL)
        KhonText("Gần đây", style = KhonType.TitleM)
        KhonText("Số liệu từ các khoản đã ghi", tone = KhonTextTone.Secondary)
        KhonText("Nhập số tiền hợp lệ", style = KhonType.Caption, tone = KhonTextTone.Danger)
        KhonText("Tiền thu", style = KhonType.LabelS, tone = KhonTextTone.Income)
        KhonText("Chờ xác nhận", style = KhonType.LabelS, tone = KhonTextTone.Warning)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KhonTextAction("Xem tất cả", {}, size = KhonTextActionSize.Small)
            KhonTextAction("Xong", {})
        }
        KhonTextAction("Quên mật khẩu?", {})
        KhonTextAction("Đã có tài khoản? Đăng nhập", {})
        KhonTextAction("Xong", {}, enabled = false)
    }
}


@Preview(name = "Phản hồi · Sáng", widthDp = 390, showBackground = true)
@Preview(name = "Phản hồi · Tối", widthDp = 390, showBackground = true, uiMode = UI_MODE_NIGHT_YES)
@Preview(name = "Phản hồi · Màn hẹp, chữ lớn", widthDp = 320, showBackground = true, fontScale = 1.5f)
@Composable
private fun FeedbackPreview() = KhonTheme {
    var query by remember { mutableStateOf("") }
    PreviewColumn {
        KhonToastTone.entries.forEach { KhonToastContent("Đã lưu khoản chi vào sổ.", it) }
        KhonSearch(query, { query = it }, "Tìm ghi chú, số tiền", "Tìm kiếm", "Xoá tìm kiếm")
        KhonSearch("Cà phê", {}, "Tìm ghi chú, số tiền", "Tìm kiếm", "Xoá tìm kiếm")
        KhonSkeletonListRow("Đang tải")
        KhonSkeleton(Modifier.fillMaxWidth(), height = 24.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            KhonLoadingProgress()
            KhonLoadingProgress(progress = 0.6f)
        }
        KhonLoadingBar()
        KhonLoadingBar(progress = 0.6f)
        KhonLoadingDialogContent("Đang xử lý, vui lòng chờ…", progress = 0.6f)
    }
}
