package com.khonsaving.feature.bankdebug.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.feature.bankdebug.Check
import com.khonsaving.feature.bankdebug.Probe
import com.khonsaving.feature.bankdebug.Verdict
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class BankProbeStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val prefs by lazy { context.getSharedPreferences("bank_lab_" + Build.VERSION.SDK_INT, Context.MODE_PRIVATE) }

    @Suppress("DEPRECATION")
    suspend fun scan() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        PaymentAppCatalog.apps.map { app ->
            val info = app.candidatePackages.firstNotNullOfOrNull { name ->
                try {
                    pm.getPackageInfo(name, 0)
                } catch (_: PackageManager.NameNotFoundException) {
                    null
                }
            }
            if (info == null) return@map Probe(app)
            val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
            val row = Probe(app, info.packageName, (info.versionName ?: "—") + " (" + code + ")")
            row.copy(
                updated = prefs.getLong(row.key, 0),
                results = row.checks.mapNotNull { check ->
                    val stored = prefs.getString(row.key + check.name, null)
                    Verdict.entries.find { it.name == stored }?.let { check to it }
                }.toMap(),
            )
        }.sortedByDescending { it.installed }
    }

    suspend fun save(row: Probe) = withContext(Dispatchers.IO) {
        val editor = prefs.edit().putLong(row.key, row.updated)
        row.checks.forEach { editor.putString(row.key + it.name, row.results[it]?.name) }
        editor.commit()
    }

    suspend fun export(uri: Uri, rows: List<Probe>) = withContext(Dispatchers.IO) {
        val report = csv(rows, Build.MODEL, Build.VERSION.RELEASE)
        requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use {
            it.write("\uFEFF")
            it.write(report)
        }
    }
}
