package com.khonsaving.feature.payment.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.khonsaving.R
import com.khonsaving.core.ui.component.CategoryIcon
import com.khonsaving.core.ui.component.KhonBanner
import com.khonsaving.core.ui.component.KhonBannerTone
import com.khonsaving.core.ui.component.KhonBottomSheet
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonButtonStyle
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonIcon
import com.khonsaving.core.ui.component.KhonKeypad
import com.khonsaving.core.ui.component.KhonListRow
import com.khonsaving.core.ui.component.KhonLoadingDialog
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.dateAndTime
import com.khonsaving.core.ui.format.formatAccount
import com.khonsaving.core.ui.format.formatVnd
import com.khonsaving.core.ui.theme.KhonSpacing
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.bank.model.HandoffSupport
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.feature.bank.presentation.bankLogoOf
import com.khonsaving.feature.entry.presentation.EntryError
import com.khonsaving.feature.entry.presentation.EntryErrorText
import com.khonsaving.feature.entry.presentation.component.EntryCategorySheet
import com.khonsaving.feature.entry.presentation.component.EntryDetailsDialog

/** Chữ phụ trên nền hero theo Figma (`text/on-hero-muted`); theme chưa có token riêng cho màu này. */
private val HeroMuted = Color(0xFFD5EFE5)

/** Màn Thanh toán QR: kiểm tra thông tin đọc từ mã, sửa số tiền, danh mục, ghi chú và thời gian rồi chọn app để trả. */
@Composable
internal fun PaymentScreen(state: PaymentState, onIntent: (PaymentIntent) -> Unit) {
    val colors = LocalKhonColors.current
    val category = state.categories.find { it.id == state.categoryId }
    val amountError = state.error?.takeIf { it == EntryError.AmountRequired || it == EntryError.AmountLimit }
    Column(Modifier.fillMaxSize().padding(bottom = 16.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KhonHeader(
                label = stringResource(R.string.payment_title),
                leftIcon = KhonHeaderIconAction(KhonGlyph.Close, stringResource(R.string.entry_close)) {
                    onIntent(PaymentIntent.Close)
                },
            )
            state.recipient?.let { RecipientCard(it) }
            Column(
                Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                KhonText(
                    stringResource(R.string.entry_money_display, formatVnd(state.amountVnd)),
                    color = if (amountError == null) colors.text else colors.danger,
                    style = if (state.amountVnd >= 100_000_000L) KhonType.DisplayL else KhonType.DisplayXL,
                    textAlign = TextAlign.Center,
                )
                if (amountError != null) EntryErrorText(amountError)
            }
            Surface(shape = RoundedCornerShape(20.dp), color = colors.surface, shadowElevation = 2.dp) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    KhonListRow(
                        title = stringResource(R.string.entry_category),
                        value = category?.name ?: stringResource(R.string.entry_choose_category),
                        onClick = if (state.saving) null else ({ onIntent(PaymentIntent.OpenCategories) }),
                        icon = { CategoryIcon(category?.iconKey, category?.colorKey, 40.dp) },
                    )
                    HorizontalDivider(color = colors.border)
                    if (state.transferContent.isNotBlank()) {
                        KhonListRow(
                            title = stringResource(R.string.payment_transfer_content),
                            value = state.transferContent,
                            onClick = null,
                            showChevron = false,
                            icon = { KhonIcon(KhonGlyph.Wallet, null, tint = colors.primary, size = 20.dp) },
                        )
                        HorizontalDivider(color = colors.border)
                    }
                    KhonListRow(
                        title = stringResource(R.string.entry_note),
                        value = state.note.ifBlank { stringResource(R.string.payment_note_empty) },
                        onClick = if (state.saving) null else ({ onIntent(PaymentIntent.OpenDetails) }),
                        icon = { KhonIcon(KhonGlyph.Edit, null, tint = colors.primary, size = 20.dp) },
                    )
                    HorizontalDivider(color = colors.border)
                    KhonListRow(
                        title = stringResource(R.string.payment_time),
                        value = if (state.date.isEmpty()) "" else dateAndTime(state.date, state.minuteOfDay),
                        onClick = if (state.saving) null else ({ onIntent(PaymentIntent.OpenDetails) }),
                        icon = { KhonIcon(KhonGlyph.Calendar, null, tint = colors.primary, size = 20.dp) },
                    )
                }
            }
            if (state.error == EntryError.Storage) EntryErrorText(EntryError.Storage, state.failure)
        }
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KhonKeypad(
                onDigit = { onIntent(PaymentIntent.EnterDigits(it)) },
                onBackspace = { onIntent(PaymentIntent.Backspace) },
                enabled = !state.saving,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KhonButton(
                    label = state.selectedApp?.let { stringResource(R.string.payment_app_chip, it.initials) }
                        ?: stringResource(R.string.payment_app_chip, stringResource(R.string.payment_pick_app)),
                    onClick = { onIntent(PaymentIntent.OpenApps) },
                    modifier = Modifier.width(104.dp),
                    style = KhonButtonStyle.Secondary,
                    enabled = !state.saving && !state.loading,
                )
                KhonButton(
                    label = stringResource(R.string.payment_transfer),
                    onClick = { onIntent(PaymentIntent.Transfer) },
                    modifier = Modifier.weight(1f),
                    enabled = state.canTransfer,
                )
            }
        }
    }

    EntryCategorySheet(
        allCategories = state.categories,
        kind = EntryKind.EXPENSE,
        selectedId = state.categoryId,
        busy = state.saving,
        error = state.error,
        failure = state.failure,
        visible = state.sheet == PaymentSheet.Categories,
        dismiss = { onIntent(PaymentIntent.DismissSheet) },
        select = { onIntent(PaymentIntent.ChooseCategory(it.id)) },
        add = { onIntent(PaymentIntent.AddCategory(it)) },
    )
    AppsSheet(state, onIntent)
    HandoffSheet(state, onIntent)
    state.details?.let { details ->
        EntryDetailsDialog(
            details = details,
            onDismiss = { onIntent(PaymentIntent.DismissDetails) },
            onPickDate = { onIntent(PaymentIntent.PickDate) },
            onPickTime = { onIntent(PaymentIntent.PickTime) },
            onChangeNote = { onIntent(PaymentIntent.ChangeNote(it)) },
            onApply = { onIntent(PaymentIntent.ApplyDetails) },
        )
    }
    if (state.saving) KhonLoadingDialog(stringResource(R.string.payment_saving))
    state.amountConflict?.let { AmountConflictDialog(it, onIntent) }
}

/**
 * Khoản chờ đã có với số tiền khác số vừa nhập: bắt người dùng chọn, không đóng được bằng chạm ra ngoài
 * để không ai vô tình đi tiếp với số tiền mình không định dùng.
 */
@Composable
private fun AmountConflictDialog(conflict: AmountConflict, onIntent: (PaymentIntent) -> Unit) {
    val saved = conflict.savedVnd?.let { "${formatVnd(it)}đ" } ?: stringResource(R.string.payment_conflict_saved_none)
    Dialog(onDismissRequest = {}) {
        Surface(color = LocalKhonColors.current.surface, shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KhonText(stringResource(R.string.payment_conflict_title), style = KhonType.TitleM)
                KhonText(
                    stringResource(R.string.payment_conflict_body, saved, "${formatVnd(conflict.enteredVnd)}đ"),
                    tone = KhonTextTone.Secondary,
                    style = KhonType.BodyM,
                )
                KhonButton(stringResource(R.string.payment_conflict_update), { onIntent(PaymentIntent.UpdateSavedAmount) })
                KhonButton(
                    stringResource(R.string.payment_conflict_keep),
                    { onIntent(PaymentIntent.KeepSavedAmount) },
                    style = KhonButtonStyle.Outline,
                )
            }
        }
    }
}

/** Thẻ người nhận. Tên do mã tự khai nên luôn ghi "chưa xác minh"; mã không có tên thì không tự điền. */
@Composable
private fun RecipientCard(recipient: PaymentRecipient) {
    val colors = LocalKhonColors.current
    val bank = recipient.bankName ?: stringResource(R.string.payment_bank_unknown, recipient.bankBin)
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(colors.hero, colors.heroEnd)))
            .padding(16.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        KhonText(
            stringResource(R.string.payment_recipient_label),
            style = KhonType.LabelS,
            color = HeroMuted,
        )
        KhonText(
            recipient.name ?: stringResource(R.string.payment_recipient_no_name),
            style = KhonType.TitleM,
            tone = KhonTextTone.OnHero,
        )
        KhonText(
            stringResource(R.string.payment_bank_account, bank, formatAccount(recipient.accountNumber)),
            style = KhonType.BodyM,
            color = HeroMuted,
        )
    }
}

/** Bảng "Trả bằng app nào?" liệt kê các app đã bật ở "Ngân hàng sử dụng". */
@Composable
private fun AppsSheet(state: PaymentState, onIntent: (PaymentIntent) -> Unit) {
    val colors = LocalKhonColors.current
    KhonBottomSheet(
        visible = state.sheet == PaymentSheet.Apps,
        onDismissRequest = { onIntent(PaymentIntent.DismissSheet) },
        title = stringResource(R.string.payment_apps_title),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(bottom = KhonSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
        ) {
            KhonText(
                stringResource(R.string.payment_apps_hint),
                modifier = Modifier.padding(horizontal = KhonSpacing.Large),
                style = KhonType.BodyM,
                tone = KhonTextTone.Secondary,
            )
            if (state.apps.isEmpty()) {
                KhonBanner(stringResource(R.string.payment_apps_none), KhonBannerTone.Info, Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large))
            }
            // Danh sách cuộn riêng để nút "Để sau" luôn nằm trong tầm chạm dù bật nhiều app hay chữ lớn.
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(horizontal = KhonSpacing.Large, vertical = KhonSpacing.ExtraSmall),
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surface, shadowElevation = 2.dp) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        orderedForSheet(state.apps, state.installedIds).forEach { app ->
                            KhonListRow(
                                title = app.label,
                                // Chỉ nói "chưa cài" khi đã đọc được danh sách app trên máy và app đó biết tên gói.
                                subtitle = stringResource(
                                    if (app.candidatePackages.isNotEmpty() && state.installedIds?.contains(app.id) == false) {
                                        R.string.payment_app_not_installed
                                    } else {
                                        handoffLabel(app.handoff)
                                    },
                                ),
                                value = if (app.id == state.selectedAppId) stringResource(R.string.payment_app_selected) else null,
                                onClick = { onIntent(PaymentIntent.ChooseApp(app.id)) },
                                showChevron = false,
                                icon = { AppLogo(app) },
                            )
                            HorizontalDivider(color = colors.border)
                        }
                        KhonListRow(
                            title = stringResource(R.string.payment_app_other),
                            subtitle = stringResource(R.string.payment_app_other_hint),
                            onClick = { onIntent(PaymentIntent.ChooseOtherApp) },
                            showChevron = false,
                            icon = { KhonIcon(KhonGlyph.Wallet, null, tint = colors.primary, size = 20.dp, modifier = Modifier.logoBox()) },
                        )
                    }
                }
            }
            KhonButton(
                label = stringResource(R.string.payment_later),
                onClick = { onIntent(PaymentIntent.Later) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large),
                style = KhonButtonStyle.Secondary,
            )
        }
    }
}

/**
 * App đã cài lên đầu vì chỉ những app này mở được ngay; app chỉ sao chép đứng sau; app chưa cài đứng cuối.
 * Chưa biết danh sách app đã cài thì giữ nguyên thứ tự. Thứ tự trong từng nhóm giữ như khai báo.
 */
internal fun orderedForSheet(apps: List<PaymentApp>, installedIds: Set<String>?): List<PaymentApp> {
    if (installedIds == null) return apps
    return apps.sortedBy { app ->
        when {
            app.id in installedIds -> 0
            app.candidatePackages.isEmpty() -> 1
            else -> 2
        }
    }
}

/** Nhãn theo ba mức của URD; "điền sẵn" chỉ xuất hiện với app đã được kiểm chứng. */
private fun handoffLabel(support: HandoffSupport): Int = when (support) {
    HandoffSupport.Autofill -> R.string.payment_app_autofill
    HandoffSupport.OpenAndCopy -> R.string.payment_app_open_and_copy
    HandoffSupport.CopyOnly -> R.string.payment_app_copy_only
}

/** Bảng "Sao chép để dán": chép từng mục rồi mở app ngân hàng. Khoản chờ đã được lưu trước khi bảng này hiện. */
@Composable
private fun HandoffSheet(state: PaymentState, onIntent: (PaymentIntent) -> Unit) {
    val colors = LocalKhonColors.current
    // Giữ nội dung lần cuối để bảng không trống đi trong lúc trượt xuống.
    var last by remember { mutableStateOf<HandoffState?>(null) }
    state.handoff?.let { last = it }
    val handoff = last ?: return
    val appName = handoff.app?.label.orEmpty()
    KhonBottomSheet(
        visible = state.sheet == PaymentSheet.Handoff,
        onDismissRequest = { onIntent(PaymentIntent.DismissSheet) },
        title = stringResource(R.string.payment_handoff_title),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(bottom = KhonSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
        ) {
            KhonText(
                when {
                    handoff.opened -> stringResource(R.string.payment_handoff_opened, appName)
                    handoff.linkSent -> stringResource(R.string.payment_handoff_link_sent)
                    handoff.app == null -> stringResource(R.string.payment_handoff_hint_other)
                    handoff.autofillLink != null -> stringResource(R.string.payment_handoff_hint_autofill, appName)
                    else -> stringResource(R.string.payment_handoff_hint)
                },
                modifier = Modifier.padding(horizontal = KhonSpacing.Large),
                style = KhonType.BodyM,
                tone = KhonTextTone.Secondary,
            )
            when (handoff.problem) {
                HandoffProblem.NotInstalled ->
                    KhonBanner(stringResource(R.string.payment_handoff_not_installed, appName), KhonBannerTone.Warning, Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large))
                HandoffProblem.OpenFailed ->
                    KhonBanner(stringResource(R.string.payment_handoff_open_failed, appName), KhonBannerTone.Warning, Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large))
                HandoffProblem.CopyFailed ->
                    KhonBanner(stringResource(R.string.payment_handoff_copy_failed), KhonBannerTone.Warning, Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large))
                null -> Unit
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())
                    .padding(horizontal = KhonSpacing.Large, vertical = KhonSpacing.ExtraSmall),
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.surface, shadowElevation = 2.dp) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        handoff.items.forEachIndexed { index, item ->
                            KhonListRow(
                                title = stringResource(handoffFieldLabel(item.field)),
                                subtitle = item.display,
                                value = stringResource(
                                    if (item.field in handoff.copied) R.string.payment_handoff_copied else R.string.payment_handoff_copy,
                                ),
                                onClick = { onIntent(PaymentIntent.CopyItem(item.field)) },
                                showChevron = false,
                                icon = { KhonIcon(handoffFieldGlyph(item.field), null, tint = colors.primary, size = 20.dp, modifier = Modifier.logoBox()) },
                            )
                            if (index < handoff.items.lastIndex) HorizontalDivider(color = colors.border)
                        }
                    }
                }
            }
            val canOpen = handoff.app != null && !handoff.opened
            val sideButton = Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large)
            if (canOpen) {
                KhonButton(
                    label = stringResource(
                        if (handoff.autofillLink != null) R.string.payment_handoff_open_autofill else R.string.payment_handoff_open,
                        appName,
                    ),
                    onClick = { onIntent(PaymentIntent.OpenBankApp) },
                    modifier = sideButton,
                    enabled = !handoff.opening,
                )
            }
            // Đường mở thẳng app, không qua VietQR: cho người dùng không muốn gửi thông tin ra ngoài, hoặc khi liên kết thất bại.
            if (canOpen && handoff.autofillLink != null) {
                KhonButton(
                    label = stringResource(R.string.payment_handoff_open_direct, appName),
                    onClick = { onIntent(PaymentIntent.OpenBankAppDirect) },
                    modifier = sideButton,
                    style = KhonButtonStyle.Outline,
                    enabled = !handoff.opening,
                )
            }
            if (!canOpen || handoff.linkSent) {
                KhonButton(
                    label = stringResource(
                        if (handoff.opened || handoff.linkSent) R.string.payment_handoff_finish else R.string.payment_handoff_finish_other,
                    ),
                    onClick = { onIntent(PaymentIntent.FinishHandoff) },
                    modifier = sideButton,
                    style = if (canOpen) KhonButtonStyle.Outline else KhonButtonStyle.Primary,
                )
            }
            // App không mở được thì cho đổi app; khoản chờ vẫn nằm yên.
            if (handoff.linkSent || handoff.problem == HandoffProblem.NotInstalled || handoff.problem == HandoffProblem.OpenFailed) {
                KhonButton(
                    label = stringResource(R.string.payment_handoff_change_app),
                    onClick = { onIntent(PaymentIntent.ChangeApp) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = KhonSpacing.Large),
                    style = KhonButtonStyle.Secondary,
                )
            }
        }
    }
}

private fun handoffFieldLabel(field: HandoffField): Int = when (field) {
    HandoffField.Bank -> R.string.payment_handoff_field_bank
    HandoffField.Account -> R.string.payment_handoff_field_account
    HandoffField.Amount -> R.string.payment_handoff_field_amount
    HandoffField.Content -> R.string.payment_handoff_field_content
}

private fun handoffFieldGlyph(field: HandoffField): KhonGlyph = when (field) {
    HandoffField.Bank, HandoffField.Account -> KhonGlyph.Bank
    HandoffField.Amount -> KhonGlyph.Wallet
    HandoffField.Content -> KhonGlyph.Edit
}

@Composable
private fun Modifier.logoBox(): Modifier =
    size(40.dp).clip(CircleShape).background(LocalKhonColors.current.soft).padding(10.dp)

@Composable
private fun AppLogo(app: PaymentApp) {
    val colors = LocalKhonColors.current
    val logo = bankLogoOf(app.id)
    if (logo != null) {
        Image(
            painterResource(logo),
            contentDescription = null,
            modifier = Modifier.size(40.dp).clip(CircleShape).border(1.dp, colors.border, CircleShape),
        )
    } else {
        Box(Modifier.size(40.dp).clip(CircleShape).background(colors.soft), contentAlignment = Alignment.Center) {
            KhonText(app.initials, style = KhonType.LabelS, tone = KhonTextTone.Brand)
        }
    }
}
