package com.khonsaving.feature.scan.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonBanner
import com.khonsaving.core.ui.component.KhonBannerTone
import com.khonsaving.core.ui.component.KhonBottomSheet
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonLoadingDialog
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.qr.model.DamagedReason
import com.khonsaving.domain.qr.model.UnsupportedReason
import com.khonsaving.domain.qr.model.VietQrPayment

/** Nền tối của màn camera, theo Figma 13. */
internal val ScanBackdrop = Color(0xFF121414)
private val ScanOverlayButton = Color(0x24FFFFFF)
private val ScanMutedText = Color(0xFFD5EFE5)

/** Tình trạng quyền và khả năng dùng camera. */
internal enum class ScanCameraAccess {
    /** Chưa biết: đang chờ hộp thoại xin quyền. */
    Waiting,
    Granted,

    /** Đã từ chối nhưng hệ thống còn cho hỏi lại. */
    CanAsk,

    /** Đã từ chối hẳn: chỉ còn cách mở cài đặt. */
    NeedsSettings,

    /** Máy không có hoặc không mở được camera. */
    Unavailable,
}

/** Màn nền tối chỉ khi đang hiện khung ngắm; màn "chưa có quyền" dùng nền trang sáng như Figma 14. */
internal fun ScanCameraAccess.dark(): Boolean = this == ScanCameraAccess.Waiting || this == ScanCameraAccess.Granted

@Composable
internal fun ScanScreen(
    state: ScanState,
    access: ScanCameraAccess,
    torch: Boolean,
    hasTorch: Boolean,
    onIntent: (ScanIntent) -> Unit,
    onClose: () -> Unit,
    onToggleTorch: () -> Unit,
    onAllowCamera: () -> Unit,
    onPickImage: () -> Unit,
    onManualEntry: () -> Unit,
    modifier: Modifier = Modifier,
    camera: @Composable (frame: NormalizedRect?) -> Unit = {},
) {
    Box(modifier.fillMaxSize()) {
        if (access.dark()) {
            Viewfinder(
                access = access,
                crowded = state.crowded,
                torch = torch,
                hasTorch = hasTorch,
                onClose = onClose,
                onToggleTorch = onToggleTorch,
                onPickImage = onPickImage,
                onManualEntry = onManualEntry,
                camera = camera,
            )
        } else {
            BlockedContent(
                access = access,
                onClose = onClose,
                onAllowCamera = onAllowCamera,
                onPickImage = onPickImage,
                onManualEntry = onManualEntry,
            )
        }
        ScanSheets(state = state, onIntent = onIntent, onPickImage = onPickImage, onManualEntry = onManualEntry)
        if (state.phase is ScanPhase.ReadingImage) KhonLoadingDialog(message = stringResource(R.string.scan_reading_image))
    }
}

@Composable
private fun Viewfinder(
    access: ScanCameraAccess,
    crowded: Boolean,
    torch: Boolean,
    hasTorch: Boolean,
    onClose: () -> Unit,
    onToggleTorch: () -> Unit,
    onPickImage: () -> Unit,
    onManualEntry: () -> Unit,
    camera: @Composable (frame: NormalizedRect?) -> Unit,
) {
    // Đo khung ngắm so với vùng camera để biết mã nào nằm trong khung (xem QrFrameGeometry).
    var areaBounds by remember { mutableStateOf<Rect?>(null) }
    var frameBounds by remember { mutableStateOf<Rect?>(null) }
    val frame = remember(areaBounds, frameBounds) {
        val area = areaBounds
        val target = frameBounds
        if (area == null || target == null || area.width <= 0f || area.height <= 0f) {
            null
        } else {
            NormalizedRect(
                (target.left - area.left) / area.width,
                (target.top - area.top) / area.height,
                (target.right - area.left) / area.width,
                (target.bottom - area.top) / area.height,
            )
        }
    }
    Box(Modifier.fillMaxSize().background(ScanBackdrop).onGloballyPositioned { areaBounds = it.boundsInRoot() }) {
        if (access == ScanCameraAccess.Granted) {
            camera(frame)
            // Phủ mờ nhẹ để chữ trắng luôn đọc được trên bất kỳ hình camera nào.
            Box(Modifier.fillMaxSize().background(Color(0x59121414)))
        }
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = KhonSpacing.ExtraLarge),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleButton(KhonGlyph.Close, stringResource(R.string.scan_close), KhonSpacing.TouchTarget, onClose)
                if (hasTorch) {
                    CircleButton(
                        KhonGlyph.Flash,
                        stringResource(if (torch) R.string.scan_torch_off else R.string.scan_torch_on),
                        KhonSpacing.TouchTarget,
                        onToggleTorch,
                    )
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = KhonSpacing.ExtraLarge).padding(top = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Image(
                    painterResource(R.drawable.khon_scan_frame),
                    contentDescription = null,
                    modifier = Modifier.size(260.dp).onGloballyPositioned { frameBounds = it.boundsInRoot() },
                )
                KhonText(
                    stringResource(R.string.scan_instruction),
                    style = KhonType.TitleS,
                    tone = KhonTextTone.OnHero,
                    textAlign = TextAlign.Center,
                )
                KhonText(
                    stringResource(R.string.scan_disclaimer),
                    style = KhonType.BodyM,
                    color = ScanMutedText,
                    textAlign = TextAlign.Center,
                )
                if (crowded) KhonBanner(stringResource(R.string.scan_crowded), KhonBannerTone.Warning, Modifier.fillMaxWidth())
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.ExtraLarge, vertical = KhonSpacing.DoubleExtraLarge),
                horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top,
            ) {
                BottomAction(KhonGlyph.Image, stringResource(R.string.scan_pick_image), onPickImage)
                BottomAction(KhonGlyph.Edit, stringResource(R.string.scan_manual), onManualEntry)
            }
        }
    }
}

@Composable
private fun CircleButton(glyph: KhonGlyph, description: String, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(ScanOverlayButton).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        KhonIcon(glyph, contentDescription = description, tint = Color.White, size = 22.dp)
    }
}

@Composable
private fun BottomAction(glyph: KhonGlyph, label: String, onClick: () -> Unit) {
    Column(
        Modifier.width(100.dp).clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KhonSpacing.Small),
    ) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(ScanOverlayButton), contentAlignment = Alignment.Center) {
            KhonIcon(glyph, contentDescription = null, tint = Color.White, size = 22.dp)
        }
        KhonText(label, style = KhonType.LabelS, tone = KhonTextTone.OnHero, textAlign = TextAlign.Center)
    }
}

/** Màn "chưa có quyền camera" (Figma 14): vẫn cho chọn ảnh hoặc ghi tay. */
@Composable
private fun BlockedContent(
    access: ScanCameraAccess,
    onClose: () -> Unit,
    onAllowCamera: () -> Unit,
    onPickImage: () -> Unit,
    onManualEntry: () -> Unit,
) {
    val colors = LocalKhonColors.current
    val unavailable = access == ScanCameraAccess.Unavailable
    Column(Modifier.fillMaxSize().background(colors.page).padding(horizontal = KhonSpacing.Large)) {
        KhonHeader(
            label = stringResource(R.string.scan_title),
            leftIcon = KhonHeaderIconAction(KhonGlyph.Back, stringResource(R.string.navigation_back), onClose),
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = KhonSpacing.Small).padding(top = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier.size(96.dp).clip(RoundedCornerShape(32.dp)).background(colors.soft),
                contentAlignment = Alignment.Center,
            ) {
                KhonIcon(KhonGlyph.Scan, contentDescription = null, tint = colors.primary, size = 40.dp)
            }
            KhonText(
                stringResource(if (unavailable) R.string.scan_unavailable_title else R.string.scan_blocked_title),
                style = KhonType.TitleL,
                textAlign = TextAlign.Center,
            )
            KhonText(
                stringResource(R.string.scan_blocked_body),
                style = KhonType.BodyL,
                tone = KhonTextTone.Secondary,
                textAlign = TextAlign.Center,
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Small, vertical = KhonSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!unavailable) {
                KhonButton(
                    label = stringResource(
                        if (access == ScanCameraAccess.CanAsk) R.string.scan_blocked_ask else R.string.scan_blocked_settings,
                    ),
                    onClick = onAllowCamera,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            KhonButton(
                label = stringResource(R.string.scan_blocked_pick),
                onClick = onPickImage,
                modifier = Modifier.fillMaxWidth(),
                style = if (unavailable) KhonButtonStyle.Primary else KhonButtonStyle.Secondary,
            )
            KhonButton(
                label = stringResource(R.string.scan_manual),
                onClick = onManualEntry,
                modifier = Modifier.fillMaxWidth(),
                style = KhonButtonStyle.Outline,
            )
        }
    }
}

/** Bảng kết quả hoặc lỗi hiện trên màn quét; nội dung cuối được giữ lại để bảng đóng mượt thay vì trống đột ngột. */
@Composable
private fun ScanSheets(
    state: ScanState,
    onIntent: (ScanIntent) -> Unit,
    onPickImage: () -> Unit,
    onManualEntry: () -> Unit,
) {
    val detected = (state.phase as? ScanPhase.Detected)?.result
    val problem = (state.phase as? ScanPhase.Problem)?.problem
    val choices = (state.phase as? ScanPhase.Choosing)?.choices
    var lastDetected by remember { mutableStateOf(detected) }
    var lastProblem by remember { mutableStateOf(problem) }
    var lastChoices by remember { mutableStateOf(choices) }
    if (detected != null) lastDetected = detected
    if (problem != null) lastProblem = problem
    if (choices != null) lastChoices = choices

    KhonBottomSheet(
        visible = detected != null,
        onDismissRequest = { onIntent(ScanIntent.Dismiss) },
        title = stringResource(R.string.scan_detected_title),
    ) {
        lastDetected?.let { DetectedContent(it, state, onIntent) }
    }
    KhonBottomSheet(
        visible = choices != null,
        onDismissRequest = { onIntent(ScanIntent.Dismiss) },
        title = stringResource(R.string.scan_choose_title),
    ) {
        lastChoices?.let { ChoiceContent(it, onIntent) }
    }
    KhonBottomSheet(
        visible = problem != null,
        onDismissRequest = { onIntent(ScanIntent.Dismiss) },
        title = lastProblem?.let { stringResource(it.titleRes()) },
    ) {
        lastProblem?.let { ProblemContent(it, onIntent, onPickImage, onManualEntry) }
    }
}

/** Ảnh có nhiều mã VietQR hợp lệ: liệt kê để người dùng tự chọn, không đoán thay. */
@Composable
private fun ChoiceContent(choices: List<VietQrPayment>, onIntent: (ScanIntent) -> Unit) {
    val colors = LocalKhonColors.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large).padding(bottom = KhonSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
    ) {
        KhonText(stringResource(R.string.scan_choose_body), style = KhonType.BodyM, tone = KhonTextTone.Secondary)
        choices.forEachIndexed { index, payment ->
            Column(
                Modifier.fillMaxWidth().clip(shape).background(colors.surface).border(1.dp, colors.border, shape)
                    .clickable(role = Role.Button) { onIntent(ScanIntent.Choose(index)) }
                    .padding(KhonSpacing.Large),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                KhonText(
                    payment.bankName ?: stringResource(R.string.scan_bank_unknown, payment.bankBin),
                    style = KhonType.BodyMStrong,
                )
                KhonText(payment.accountNumber, style = KhonType.BodyM, tone = KhonTextTone.Secondary)
                KhonText(
                    payment.amountVnd?.let { stringResource(R.string.pending_money, formatVnd(it)) }
                        ?: stringResource(R.string.scan_amount_missing),
                    style = KhonType.BodyM,
                    tone = if (payment.amountVnd == null) KhonTextTone.Secondary else KhonTextTone.Primary,
                )
            }
        }
        KhonButton(
            label = stringResource(R.string.scan_rescan),
            onClick = { onIntent(ScanIntent.Dismiss) },
            modifier = Modifier.fillMaxWidth(),
            style = KhonButtonStyle.Outline,
        )
    }
}

@Composable
private fun DetectedContent(result: ScanDetected, state: ScanState, onIntent: (ScanIntent) -> Unit) {
    val payment = result.payment
    Column(
        Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large).padding(bottom = KhonSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
    ) {
        ScanField(
            stringResource(R.string.scan_field_bank),
            payment.bankName ?: stringResource(R.string.scan_bank_unknown, payment.bankBin),
        )
        ScanField(stringResource(R.string.scan_field_account), payment.accountNumber)
        ScanField(
            stringResource(R.string.scan_field_amount),
            payment.amountVnd?.let { stringResource(R.string.pending_money, formatVnd(it)) }
                ?: stringResource(R.string.scan_amount_missing),
            muted = payment.amountVnd == null,
        )
        ScanField(
            stringResource(R.string.scan_field_note),
            payment.note ?: stringResource(R.string.scan_note_missing),
            muted = payment.note == null,
        )
        ScanField(
            stringResource(R.string.scan_field_name),
            payment.declaredName ?: stringResource(R.string.scan_name_missing),
            muted = payment.declaredName == null,
        )
        KhonBanner(stringResource(R.string.scan_detected_notice), KhonBannerTone.Info, Modifier.fillMaxWidth())
        state.saveError?.let { KhonBanner(stringResource(it.messageRes()), KhonBannerTone.Danger, Modifier.fillMaxWidth()) }
        Spacer(Modifier.height(KhonSpacing.ExtraSmall))
        KhonButton(
            label = stringResource(R.string.scan_save),
            onClick = { onIntent(ScanIntent.Save) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.saving,
        )
        KhonButton(
            label = stringResource(R.string.scan_rescan),
            onClick = { onIntent(ScanIntent.Dismiss) },
            modifier = Modifier.fillMaxWidth(),
            style = KhonButtonStyle.Outline,
            enabled = !state.saving,
        )
    }
}

@Composable
private fun ScanField(label: String, value: String, muted: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        KhonText(label, style = KhonType.LabelS, tone = KhonTextTone.Secondary)
        KhonText(
            value,
            style = KhonType.BodyL,
            tone = if (muted) KhonTextTone.Secondary else KhonTextTone.Primary,
        )
    }
}

@Composable
private fun ProblemContent(
    problem: ScanProblem,
    onIntent: (ScanIntent) -> Unit,
    onPickImage: () -> Unit,
    onManualEntry: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large).padding(bottom = KhonSpacing.Large),
        verticalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
    ) {
        KhonBanner(
            stringResource(problem.messageRes()),
            if (problem is ScanProblem.Unsupported) KhonBannerTone.Warning else KhonBannerTone.Danger,
            Modifier.fillMaxWidth(),
        )
        KhonButton(
            label = stringResource(R.string.scan_rescan),
            onClick = { onIntent(ScanIntent.Dismiss) },
            modifier = Modifier.fillMaxWidth(),
        )
        KhonButton(
            label = stringResource(R.string.scan_pick_other),
            onClick = onPickImage,
            modifier = Modifier.fillMaxWidth(),
            style = KhonButtonStyle.Secondary,
        )
        KhonButton(
            label = stringResource(R.string.scan_manual),
            onClick = onManualEntry,
            modifier = Modifier.fillMaxWidth(),
            style = KhonButtonStyle.Outline,
        )
    }
}

private fun ScanProblem.titleRes(): Int = when (this) {
    is ScanProblem.Damaged -> R.string.scan_damaged_title
    is ScanProblem.Unsupported -> R.string.scan_unsupported_title
    ScanProblem.NoCodeInImage -> R.string.scan_no_code_title
    ScanProblem.ImageUnreadable -> R.string.scan_image_unreadable_title
}

private fun ScanProblem.messageRes(): Int = when (this) {
    is ScanProblem.Damaged -> when (reason) {
        DamagedReason.Checksum -> R.string.scan_damaged_checksum
        DamagedReason.Structure, DamagedReason.DuplicateField, DamagedReason.TooLong -> R.string.scan_damaged_structure
        DamagedReason.MissingField -> R.string.scan_damaged_missing
        DamagedReason.Amount -> R.string.scan_damaged_amount
        DamagedReason.Account -> R.string.scan_damaged_account
    }
    is ScanProblem.Unsupported -> when (reason) {
        UnsupportedReason.NotPaymentCode -> R.string.scan_unsupported_not_payment
        UnsupportedReason.NotVietQr -> R.string.scan_unsupported_not_vietqr
        UnsupportedReason.CardTransfer -> R.string.scan_unsupported_card
        UnsupportedReason.UnknownService -> R.string.scan_unsupported_service
        UnsupportedReason.Currency -> R.string.scan_unsupported_currency
        UnsupportedReason.Country -> R.string.scan_unsupported_country
    }
    ScanProblem.NoCodeInImage -> R.string.scan_no_code_body
    ScanProblem.ImageUnreadable -> R.string.scan_image_unreadable_body
}
