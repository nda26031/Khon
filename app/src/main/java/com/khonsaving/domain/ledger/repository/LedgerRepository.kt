package com.khonsaving.domain.ledger.repository

import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.PostedTransaction
import com.khonsaving.domain.ledger.model.RecentTransaction
import kotlinx.coroutines.flow.Flow

internal interface LedgerRepository {
    fun recent(limit: Int): Flow<AppResult<List<RecentTransaction>>>
    fun postedBetween(start: String, end: String): Flow<AppResult<List<PostedTransaction>>>

    /** Số khoản đang chờ xác nhận; đếm riêng, không nằm trong các tổng thu chi. */
    fun pendingCount(): Flow<AppResult<Int>>
}
