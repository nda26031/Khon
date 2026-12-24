package com.khonsaving.data.ledger.mapper

import com.khonsaving.data.ledger.datasource.local.LedgerRecord
import com.khonsaving.data.ledger.datasource.local.entity.LedgerCategory
import com.khonsaving.data.ledger.datasource.local.entity.LedgerDraft
import com.khonsaving.data.ledger.datasource.local.entity.LedgerTransaction
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.PostedTransaction
import com.khonsaving.domain.ledger.model.RecentTransaction
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.repository.PostResult

internal fun LedgerCategory.toEntryCategory() =
    EntryCategory(id, EntryKind.valueOf(kind), name, iconKey, colorKey)

internal fun LedgerDraft.toManualEntry() = ManualEntry(
    id, EntryKind.valueOf(requireNotNull(kind)), amountVnd ?: 0,
    categoryId.orEmpty(), requireNotNull(transactionDate), requireNotNull(minuteOfDay), note.orEmpty(),
)

internal fun LedgerTransaction.toPostResult(categoryName: String) =
    PostResult.Saved(id, EntryKind.valueOf(kind), amountVnd, transactionDate, minuteOfDay, categoryName)

internal fun LedgerTransaction.toPostedTransaction() =
    PostedTransaction(id, EntryKind.valueOf(kind), amountVnd, transactionDate, minuteOfDay)

internal fun LedgerRecord.toRecentTransaction() =
    RecentTransaction(transaction.toPostedTransaction(), categoryName, categoryIcon, categoryColor)
