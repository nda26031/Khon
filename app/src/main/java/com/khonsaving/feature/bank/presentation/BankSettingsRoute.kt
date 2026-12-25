package com.khonsaving.feature.bank.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.khonsaving.R
import com.khonsaving.core.ui.component.KhonGlyph
import com.khonsaving.core.ui.component.KhonHeader
import com.khonsaving.core.ui.component.KhonHeaderIconAction
import com.khonsaving.core.ui.component.KhonHeaderTextAction
import com.khonsaving.core.ui.component.KhonText
import com.khonsaving.core.ui.component.KhonTextTone
import com.khonsaving.core.ui.component.KhonToastState
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.format.messageRes
import com.khonsaving.core.ui.theme.KhonType
import com.khonsaving.feature.bank.presentation.component.AppPickerSheet
import com.khonsaving.feature.bank.presentation.component.BankSelection

/** Đổi lựa chọn ngân hàng sau này (màn 32 và 33). Thoát bằng nút lùi thì bỏ thay đổi, bấm Xong mới lưu. */
@Composable
internal fun BankSettingsRoute(
    close: () -> Unit,
    messages: KhonToastState,
    model: BankViewModel = hiltViewModel(),
) {
    val state by model.state.collectAsStateWithLifecycle()
    val currentClose by rememberUpdatedState(close)
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current
    val savedMessage = stringResource(R.string.bank_saved)
    LaunchedEffect(model, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.effect.collect { effect ->
                when (effect) {
                    BankEffect.Saved -> {
                        messages.show(savedMessage, KhonToastTone.Success)
                        currentClose()
                    }
                    is BankEffect.Failed ->
                        messages.show(resources.getString(effect.error.messageRes()), KhonToastTone.Danger)
                }
            }
        }
    }
    // Đang tìm thì Back trước hết đóng tìm kiếm, như nút X trên thanh đầu.
    BackHandler {
        when {
            state.searching -> model.onIntent(BankIntent.ClearQuery)
            // Đang lưu thì chưa đóng màn.
            state.saving -> Unit
            else -> close()
        }
    }
    BankSettingsScreen(state, model::onIntent, close)
}

@Composable
internal fun BankSettingsScreen(state: BankState, onIntent: (BankIntent) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        KhonHeader(
            label = stringResource(R.string.bank_title),
            leftIcon = if (state.searching) {
                KhonHeaderIconAction(KhonGlyph.Close, stringResource(R.string.bank_close_search)) { onIntent(BankIntent.ClearQuery) }
            } else {
                KhonHeaderIconAction(KhonGlyph.Back, stringResource(R.string.navigation_back)) {
                    if (!state.saving) onBack()
                }
            },
            rightAction = KhonHeaderTextAction(stringResource(R.string.bank_done)) { onIntent(BankIntent.Save) },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KhonText(stringResource(R.string.bank_hint), style = KhonType.BodyM, tone = KhonTextTone.Secondary)
            BankSelection(state, onIntent, grouped = true)
        }
    }
    AppPickerSheet(state, onIntent)
}
