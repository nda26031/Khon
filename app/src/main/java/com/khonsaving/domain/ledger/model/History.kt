package com.khonsaving.domain.ledger.model

import java.math.BigInteger

internal data class HistoryFilter(
    val kind: EntryKind? = null,
    val fromDate: String? = null,
    val throughDate: String? = null,
    val categoryIds: Set<String> = emptySet(),
)

internal data class HistoryRecord(
    val transaction: PostedTransaction,
    val categoryId: String,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: String,
    val note: String,
    val origin: String,
    val updatedAt: Long,
)

internal data class HistoryDay(
    val date: String,
    val spent: BigInteger,
    val records: List<HistoryRecord>,
)
