package com.khonsaving.data.ledger.repository

import com.khonsaving.core.result.asResult
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.mapper.toPostedTransaction
import com.khonsaving.data.ledger.mapper.toRecentTransaction
import com.khonsaving.domain.ledger.repository.LedgerRepository
import kotlinx.coroutines.flow.map

internal class LedgerRepositoryImpl(database: LedgerDatabase) : LedgerRepository {
    private val dao = database.ledgerDao()

    override fun recent(limit: Int) = dao.recent(limit).map { rows ->
        rows.map { it.toRecentTransaction() }
    }.asResult()

    override fun postedBetween(start: String, end: String) = dao.postedBetween(start, end).map { rows ->
        rows.map { it.toPostedTransaction() }
    }.asResult()

    override fun pendingCount() = dao.pendingCount().asResult()
}
