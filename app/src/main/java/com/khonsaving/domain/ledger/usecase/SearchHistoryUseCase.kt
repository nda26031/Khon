package com.khonsaving.domain.ledger.usecase

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryDay
import com.khonsaving.domain.ledger.model.HistoryRecord
import com.khonsaving.domain.ledger.model.HistoryFilter
import java.math.BigInteger
import java.text.Normalizer
import java.util.Locale

private val plainDigits = Regex("[0-9]+")
private val groupedDigits = Regex("[0-9]{1,3}(?:([., ])[0-9]{3})(?:\\1[0-9]{3})*")
private val marks = Regex("\\p{M}+")
private val currencySuffix = Regex("\\s*(?:vnd|vnđ|đ|₫)$", RegexOption.IGNORE_CASE)

internal fun searchHistory(
    records: List<HistoryRecord>,
    query: String,
    filter: HistoryFilter = HistoryFilter(),
): List<HistoryDay> {
    val term = query.trim().searchableNote()
    val amount = historyAmount(query)
    return records.asSequence()
        .filter { record ->
            val transaction = record.transaction
            (filter.kind == null || filter.kind == transaction.kind) &&
                (filter.fromDate == null || transaction.transactionDate >= filter.fromDate) &&
                (filter.throughDate == null || transaction.transactionDate <= filter.throughDate) &&
                (filter.categoryIds.isEmpty() || record.categoryId in filter.categoryIds) &&
                (term.isEmpty() || record.note.searchableNote().contains(term) || amount == transaction.amountVnd)
        }
        .groupBy { it.transaction.transactionDate }
        .map { (date, day) ->
            val spent = day.fold(BigInteger.ZERO) { total, record ->
                if (record.transaction.kind == EntryKind.EXPENSE) {
                    total + BigInteger.valueOf(record.transaction.amountVnd)
                } else total
            }
            HistoryDay(date, spent, day)
        }
}

internal fun historyAmount(input: String): Long? {
    val normalized = input.trim().replace(currencySuffix, "")
        .replace('\u00A0', ' ').replace('\u202F', ' ')
    val value = if (normalized.firstOrNull() in listOf('+', '−', '-')) normalized.drop(1).trimStart() else normalized
    if (!value.matches(plainDigits) && !value.matches(groupedDigits)) return null
    return value.filter { it in '0'..'9' }.toLongOrNull()
}

private fun String.searchableNote(): String =
    Normalizer.normalize(lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(marks, "").replace('đ', 'd')
