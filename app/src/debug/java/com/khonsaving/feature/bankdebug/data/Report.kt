package com.khonsaving.feature.bankdebug.data

import com.khonsaving.feature.bankdebug.Check
import com.khonsaving.feature.bankdebug.Probe
import com.khonsaving.feature.bankdebug.Verdict
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun csv(rows: List<Probe>, model: String, android: String): String = buildString {
    val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT)
    append("App,Package,Installed,Version,Model,Android,Updated,Direct,Link,Bank,Account,Amount,Memo\r\n")
    rows.forEach { row ->
        val cells = listOf(
            row.app.label, row.installedPackage ?: row.app.candidatePackages.joinToString("|"),
            if (row.app.candidatePackages.isEmpty()) "Unknown" else row.installed.toString(),
            row.version, model, android, if (row.updated == 0L) "" else date.format(Date(row.updated)),
        ) + Check.entries.map {
            if (it !in row.checks) "N/A" else (row.results[it] ?: Verdict.Unknown).name
        }
        append(cells.joinToString(",") { value ->
            val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$value" else value
            "\"" + safe.replace("\"", "\"\"") + "\""
        })
        append("\r\n")
    }
}
