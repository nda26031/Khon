package com.khonsaving.feature.bankdebug

import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.VietQrDeeplink

internal object Sample {
    const val bank = "BIDV"
    const val bin = "970418"
    const val account = "0000000000"
    const val amount = 10000L
    const val memo = "KHON TEST"
    fun link(app: PaymentApp) = VietQrDeeplink.payLink(app, account, bin, amount, memo)
}

internal enum class Check { Direct, Link, Bank, Account, Amount, Memo }
internal enum class Verdict { Unknown, Pass, Fail }
internal data class Probe(
    val app: PaymentApp,
    val installedPackage: String? = null,
    val version: String = "",
    val results: Map<Check, Verdict> = emptyMap(),
    val updated: Long = 0,
) {
    val installed get() = installedPackage != null
    val supportsLink get() = Sample.link(app) != null
    val checks get() = if (supportsLink) Check.entries.toList() else listOf(Check.Direct)
    val autofill get() = supportsLink && checks.filter { it != Check.Direct }.all { results[it] == Verdict.Pass }
    val key get() = listOf(app.id, installedPackage, version, app.vietQrAppId).joinToString("|")
    fun mark(check: Check, verdict: Verdict, time: Long): Probe {
        if (!installed || check !in checks) return this
        val next = results.toMutableMap()
        if (check == Check.Link && verdict != Verdict.Pass) next.keys.retainAll(setOf(Check.Direct))
        if (check != Check.Direct && check != Check.Link && next[Check.Link] != Verdict.Pass) return this
        if (verdict == Verdict.Unknown) next.remove(check) else next[check] = verdict
        return copy(results = next, updated = if (next.isEmpty()) 0 else time)
    }
}
