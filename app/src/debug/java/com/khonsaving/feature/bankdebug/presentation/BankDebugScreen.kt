package com.khonsaving.feature.bankdebug.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.tooling.preview.Preview
import com.khonsaving.feature.bankdebug.presentation.component.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.khonsaving.R
import com.khonsaving.core.ui.component.*
import com.khonsaving.core.ui.theme.*
import com.khonsaving.feature.bankdebug.*
import com.khonsaving.feature.bankdebug.presentation.BankDebugIntent as Action

@Composable
internal fun BankDebugScreen(state: BankDebugState, send: (Action) -> Unit) {
    val colors = LocalKhonColors.current
    val list = rememberLazyListState()
    val selected = state.selected
    BackHandler(selected != null) { send(Action.Select(null)) }
    Column(
        Modifier.fillMaxSize().background(colors.page).safeDrawingPadding().imePadding()
            .padding(horizontal = KhonSpacing.Large).padding(top = KhonSpacing.Medium),
    ) {
        if (selected != null) {
            TextButton(onClick = { send(Action.Select(null)) }) { KhonText(stringResource(R.string.lab_back)) }
            ProbeDetail(selected, state.busy, state.message, send)
        } else {
            val rows = state.rows.filter {
                (!state.installedOnly || it.installed) &&
                    listOf(it.app.id, it.app.label, *it.app.candidatePackages.toTypedArray()).any { text ->
                        text.contains(state.query.trim(), ignoreCase = true)
                    }
            }
            LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(KhonSpacing.Small)) {
                item {
                    Column(
                        Modifier.fillMaxWidth().background(colors.hero, MaterialTheme.shapes.large).padding(KhonSpacing.Large),
                        verticalArrangement = Arrangement.spacedBy(KhonSpacing.ExtraSmall),
                    ) {
                        KhonText(stringResource(R.string.lab_badge), style = KhonType.LabelS, tone = KhonTextTone.OnHero)
                        KhonText(stringResource(R.string.lab_header), style = KhonType.TitleL, tone = KhonTextTone.OnHero)
                        KhonText(stringResource(R.string.lab_count, state.rows.count { it.installed }, state.rows.size),
                            style = KhonType.TitleS, tone = KhonTextTone.OnHero)
                        KhonText(stringResource(R.string.lab_stats, state.rows.count { it.results[Check.Direct] == Verdict.Pass },
                            state.rows.count { it.autofill }), tone = KhonTextTone.OnHero)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Small)) {
                        KhonButton(stringResource(R.string.lab_refresh), { send(Action.Refresh) }, Modifier.weight(1f), enabled = !state.busy)
                        KhonButton(stringResource(R.string.lab_export), { send(Action.Export) }, Modifier.weight(1f),
                            KhonButtonStyle.Secondary, !state.busy && state.rows.isNotEmpty())
                    }
                }
                item {
                    OutlinedTextField(state.query, { send(Action.Search(it)) }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { KhonText(stringResource(R.string.lab_search)) })
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        KhonText(stringResource(R.string.lab_only), Modifier.weight(1f))
                        Switch(state.installedOnly, { send(Action.ToggleInstalled) })
                    }
                }
                if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if (!state.busy && rows.isEmpty()) item { KhonText(stringResource(R.string.lab_empty)) }
                items(rows, key = { it.app.id }) { row ->
                    ProbeCard(row) { send(Action.Select(row.app.id)) }
                }
                item { Spacer(Modifier.height(KhonSpacing.Large)) }
            }
        }
    }
    if (state.confirmLink && selected != null) {
        AlertDialog(
            onDismissRequest = { send(Action.Confirm(false)) },
            title = { KhonText(stringResource(R.string.lab_consent, selected.app.label), style = KhonType.TitleM) },
            text = { KhonText(stringResource(R.string.lab_info, Sample.bank, Sample.account, Sample.amount, Sample.memo)) },
            confirmButton = { TextButton({ send(Action.Link) }, enabled = !state.busy) { KhonText(stringResource(R.string.lab_link)) } },
            dismissButton = { TextButton({ send(Action.Confirm(false)) }) { KhonText(stringResource(R.string.lab_cancel)) } },
        )
    }
}

@Preview
@Composable
private fun BankLabPreview() {
    KhonTheme { BankDebugScreen(BankDebugState(rows = com.khonsaving.domain.bank.model.PaymentAppCatalog.apps.map { Probe(it) })) {} }
}
