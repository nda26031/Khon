package com.khonsaving.domain.ledger.repository

import com.khonsaving.domain.ledger.model.PostedTransaction
import com.khonsaving.domain.ledger.model.RecentTransaction
import kotlinx.coroutines.flow.Flow

internal interface LedgerRepository {
    fun recent(limit: Int): Flow<List<RecentTransaction>>
    fun postedBetween(start: String, end: String): Flow<List<PostedTransaction>>
}
