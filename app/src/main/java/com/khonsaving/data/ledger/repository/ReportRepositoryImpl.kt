package com.khonsaving.data.ledger.repository

import com.khonsaving.core.result.asResult
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.domain.ledger.repository.ReportRepository
import kotlinx.coroutines.flow.map

internal class ReportRepositoryImpl(database: LedgerDatabase) : ReportRepository {
    private val dao = database.ledgerDao()

    override fun records(start: String, endExclusive: String) =
        dao.recordsBetween(start, endExclusive).map { rows -> rows.map { it.toHistoryRecord() } }.asResult()
}
