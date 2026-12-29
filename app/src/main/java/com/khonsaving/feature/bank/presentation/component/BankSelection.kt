package com.khonsaving.feature.bank.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonBankRow
import com.khonsaving.core.ui.component.KhonButton
import com.khonsaving.core.ui.component.KhonInlineError
import com.khonsaving.core.ui.component.KhonSearch
import com.khonsaving.core.ui.component.KhonSkeletonListRow
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.core.ui.theme.LocalKhonColors
import com.khonsaving.domain.bank.model.HandoffSupport
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.feature.bank.presentation.BankIntent
import com.khonsaving.feature.bank.presentation.bankLogoOf
import com.khonsaving.feature.bank.presentation.BankState

/**
 * Ô tìm và danh sách chọn ngân hàng dùng chung cho thiết lập lần đầu (02) và cài đặt (32, 33).
 * [grouped] chia "Đang dùng" và "Ngân hàng khác"; không chia thì hiện một thẻ duy nhất.
 */
@Composable
internal fun BankSelection(
    state: BankState,
    onIntent: (BankIntent) -> Unit,
    grouped: Boolean,
    modifier: Modifier = Modifier,
) {
    // Người dùng có thể vừa cài app ngân hàng xong rồi quay lại nên đọc lại mỗi lần màn hiện lại.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onIntent(BankIntent.RefreshInstalled) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KhonSearch(
            value = state.query,
            onValueChange = { onIntent(BankIntent.ChangeQuery(it)) },
            placeholder = stringResource(R.string.bank_search_placeholder),
            label = stringResource(R.string.bank_search_label),
            clearDescription = stringResource(R.string.bank_search_clear),
        )
        when {
            state.loading -> {
                val label = stringResource(R.string.loading_content)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { repeat(5) { KhonSkeletonListRow(label) } }
            }
            state.loadError != null -> {
                KhonInlineError(stringResource(state.loadError.messageRes()))
                KhonButton(stringResource(R.string.entry_retry), { onIntent(BankIntent.Retry) })
            }
            state.searching -> SearchResults(state, onIntent)
            grouped -> GroupedLists(state, onIntent)
            else -> BankCard(state.apps, state, onIntent)
        }
    }
}

@Composable
private fun GroupedLists(state: BankState, onIntent: (BankIntent) -> Unit) {
    val active = state.active
    if (active.isNotEmpty()) {
        SectionLabel(stringResource(R.string.bank_section_active))
        BankCard(active, state, onIntent)
        SectionLabel(stringResource(R.string.bank_section_other))
    }
    BankCard(state.others, state, onIntent)
}

@Composable
private fun SearchResults(state: BankState, onIntent: (BankIntent) -> Unit) {
    val matches = state.matches
    SectionLabel(stringResource(R.string.bank_section_results))
    if (matches.isEmpty()) {
        KhonText(
            stringResource(R.string.bank_no_results),
            Modifier.padding(vertical = 4.dp),
            style = KhonType.BodyM,
            tone = KhonTextTone.Secondary,
        )
    } else {
        BankCard(matches, state, onIntent)
    }
    SectionLabel(stringResource(R.string.bank_not_found))
    Card {
        // Bật công tắc ở đây mở bảng chọn app; công tắc chỉ bật thật khi người dùng đã chọn một app.
        KhonBankRow(
            initials = "+",
            name = stringResource(R.string.bank_other_app),
            checked = false,
            onCheckedChange = { onIntent(BankIntent.OpenPicker) },
            status = stringResource(R.string.design_system_bank_open_only),
        )
    }
}

@Composable
private fun BankCard(apps: List<PaymentApp>, state: BankState, onIntent: (BankIntent) -> Unit) {
    Card {
        apps.forEach { app ->
            KhonBankRow(
                initials = app.initials,
                name = app.label,
                checked = state.selection.isEnabled(app.id),
                onCheckedChange = { onIntent(BankIntent.Toggle(app.id, it)) },
                status = bankStatus(app, state),
                toggleEnabled = state.selection.isEnabled(app.id) || state.canEnable(app),
                isDefault = state.selection.defaultId == app.id,
                onMakeDefault = { onIntent(BankIntent.MakeDefault(app.id)) },
                logo = bankLogoOf(app.id),
            )
        }
    }
}

/**
 * Dòng mô tả dưới tên: mức hỗ trợ (Autofill hay chỉ mở app) và, khi biết app chưa cài, thêm "chưa cài app".
 * App không biết tên gói thì không dò được nên chỉ ghi là chỉ sao chép.
 */
@Composable
private fun bankStatus(app: PaymentApp, state: BankState): String {
    val missing = !app.isCustom && app.candidatePackages.isNotEmpty() && state.installedIds?.let { app.id !in it } == true
    val autofill = app.handoff == HandoffSupport.Autofill
    return stringResource(
        when {
            app.candidatePackages.isEmpty() -> R.string.bank_status_copy_only
            autofill && missing -> R.string.bank_status_autofill_missing
            missing -> R.string.bank_status_open_only_missing
            autofill -> R.string.bank_status_autofill
            else -> R.string.design_system_bank_open_only
        },
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        color = LocalKhonColors.current.surface,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 3.dp,
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) { content() }
    }
}

@Composable
private fun SectionLabel(text: String) {
    KhonText(text, Modifier.padding(top = 4.dp), style = KhonType.LabelS, tone = KhonTextTone.Secondary)
}
