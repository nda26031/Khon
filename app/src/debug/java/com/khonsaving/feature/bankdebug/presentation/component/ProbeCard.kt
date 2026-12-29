package com.khonsaving.feature.bankdebug.presentation.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.khonsaving.feature.bank.presentation.bankLogoOf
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
internal fun ProbeCard(row: Probe, open: (() -> Unit)? = null) {
    val colors = LocalKhonColors.current
    Surface(shape = MaterialTheme.shapes.medium, color = colors.surface) {
        Row(
            Modifier.fillMaxWidth().then(if (open == null) Modifier else Modifier.clickable(onClick = open))
                .padding(KhonSpacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
        ) {
            bankLogoOf(row.app.id)?.let { Image(painterResource(it), null, Modifier.size(40.dp)) }
            Column(Modifier.weight(1f)) {
                KhonText(row.app.label, style = KhonType.TitleS)
                KhonText(
                    when {
                        row.installed -> stringResource(R.string.lab_installed, row.version)
                        row.app.candidatePackages.isEmpty() -> stringResource(R.string.lab_no_pkg)
                        else -> stringResource(R.string.lab_missing)
                    },
                    style = KhonType.LabelS,
                    color = if (row.installed) colors.primary else colors.secondaryText,
                )
                val name = row.installedPackage ?: row.app.candidatePackages.firstOrNull()
                if (name != null) KhonText(name, style = KhonType.Caption, tone = KhonTextTone.Secondary)
            }
            if (open != null) {
                Column(horizontalAlignment = Alignment.End) {
                    if (row.supportsLink) KhonText(stringResource(R.string.lab_link), style = KhonType.LabelS, color = colors.primary)
                    if (row.installed) KhonText(stringResource(R.string.lab_checked, row.results.size, row.checks.size), style = KhonType.LabelS)
                }
            }
        }
    }
}

private val fields = mapOf(
    Check.Bank to Sample.bank, Check.Account to Sample.account,
    Check.Amount to Sample.amount.toString(), Check.Memo to Sample.memo,
)

private fun Check.label() = when (this) {
    Check.Direct -> R.string.lab_check_direct
    Check.Link -> R.string.lab_check_link
    Check.Bank -> R.string.lab_bank
    Check.Account -> R.string.lab_account
    Check.Amount -> R.string.lab_amount
    Check.Memo -> R.string.lab_memo
}

@Composable
internal fun ProbeDetail(row: Probe, busy: Boolean, message: Int?, send: (Action) -> Unit) {
    val colors = LocalKhonColors.current
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(bottom = KhonSpacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(KhonSpacing.Medium),
    ) {
        ProbeCard(row)
        KhonText(stringResource(R.string.lab_safety), color = colors.warning, style = KhonType.BodyMStrong)
        if (row.installed) {
            KhonButton(stringResource(R.string.lab_direct), { send(Action.Open) }, Modifier.fillMaxWidth(), enabled = !busy)
            if (row.supportsLink) {
                KhonButton(stringResource(R.string.lab_link), { send(Action.Confirm(true)) }, Modifier.fillMaxWidth(),
                    KhonButtonStyle.Secondary, !busy)
            }
        } else {
            KhonButton(stringResource(R.string.lab_store), { send(Action.Play) }, Modifier.fillMaxWidth())
        }
        if (message != null) KhonText(stringResource(message), tone = KhonTextTone.Brand)
        KhonText(stringResource(R.string.lab_sample), style = KhonType.TitleM)
        Column(Modifier.fillMaxWidth().background(colors.surface, MaterialTheme.shapes.medium).padding(KhonSpacing.Medium)) {
            fields.forEach { (field, value) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        KhonText(stringResource(field.label()), style = KhonType.LabelS, tone = KhonTextTone.Secondary)
                        KhonText(value, style = KhonType.BodyMStrong)
                    }
                    TextButton({ send(Action.Copy(field)) }, enabled = !busy) { KhonText(stringResource(R.string.lab_copy), tone = KhonTextTone.Brand) }
                }
            }
        }
        if (row.installed) {
            KhonText(stringResource(R.string.lab_results), style = KhonType.TitleM)
            KhonText(stringResource(R.string.lab_hint), tone = KhonTextTone.Secondary)
            row.checks.forEach { check ->
                if (check in fields && row.results[Check.Link] != Verdict.Pass) return@forEach
                KhonText(stringResource(check.label()), style = KhonType.BodyMStrong)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(KhonSpacing.Small)) {
                    Verdict.entries.forEach { verdict ->
                        val label = when (verdict) {
                            Verdict.Unknown -> R.string.lab_unknown
                            Verdict.Pass -> R.string.lab_pass
                            Verdict.Fail -> R.string.lab_fail
                        }
                        FilterChip(
                            selected = (row.results[check] ?: Verdict.Unknown) == verdict,
                            onClick = { send(Action.Mark(check, verdict)) },
                            enabled = !busy,
                            label = { KhonText(stringResource(label), style = KhonType.LabelS) },
                        )
                    }
                }
            }
        }
    }
}
