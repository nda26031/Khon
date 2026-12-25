package com.khonsaving.feature.history.presentation.detail

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.HistoryRecord

internal data class HistoryDetailState(
    val record: HistoryRecord? = null,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val failed: Boolean = false,
    val confirmDelete: Boolean = false,
    val deletionToken: Long? = null,
    /** Hoàn tác bị từ chối vì khoản đã đổi sau lúc xoá; màn đã tải lại trạng thái hiện tại. */
    val undoRejected: Boolean = false,
)

internal sealed interface HistoryDetailIntent {
    data object Close : HistoryDetailIntent
    data object Edit : HistoryDetailIntent
    data object RequestDelete : HistoryDetailIntent
    data object CancelDelete : HistoryDetailIntent
    data object Delete : HistoryDetailIntent
    data object Undo : HistoryDetailIntent
    data object FinishDelete : HistoryDetailIntent
    data object Retry : HistoryDetailIntent
}

internal sealed interface HistoryDetailEffect {
    data object Close : HistoryDetailEffect
    data class Edit(val id: String, val kind: EntryKind) : HistoryDetailEffect
}
