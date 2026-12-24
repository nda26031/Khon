package com.khonsaving.domain.ledger.model

internal data class PostedTransaction(
    val id: String,
    val kind: EntryKind,
    val amountVnd: Long,
    val transactionDate: String,
    val minuteOfDay: Int,
)

internal data class RecentTransaction(
    val transaction: PostedTransaction,
    val categoryName: String,
    val categoryIcon: String,
    val categoryColor: String,
)
