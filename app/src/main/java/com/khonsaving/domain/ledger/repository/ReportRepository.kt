package com.khonsaving.domain.ledger.repository

import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.HistoryRecord
import kotlinx.coroutines.flow.Flow

internal interface ReportRepository {
    /** Các khoản đã ghi sổ, chưa xoá, có `start <= date < endExclusive`, mới nhất trước. */
    fun records(start: String, endExclusive: String): Flow<AppResult<List<HistoryRecord>>>
}
