package com.khonsaving.domain.ledger.usecase

import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.errorOrNull
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.LedgerOverview
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.LedgerRepository
import java.math.BigInteger
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class ObserveLedgerOverviewUseCase(private val repository: LedgerRepository) {
    /**
     * Số dư và "đã chi" tính theo [month] (mặc định là tháng của [today]); "Hôm nay" luôn là
     * chi tiêu của ngày thực [today], không đổi theo tháng đang xem.
     */
    operator fun invoke(today: Calendar, month: Calendar = today): Flow<AppResult<LedgerOverview>> {
        val first = (month.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val next = (first.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        return combine(
            repository.postedBetween(first.ledgerDate(), next.ledgerDate()),
            repository.postedBetween(today.ledgerDate(), tomorrow.ledgerDate()),
            repository.recent(4),
            repository.pendingCount(),
        ) { monthResult, todayResult, recentResult, pendingResult ->
            // Một trong bốn nguồn lỗi thì cả tổng quan lỗi, để không hiện số liệu thiếu như thể đầy đủ.
            val failure = monthResult.errorOrNull() ?: todayResult.errorOrNull() ?:
                recentResult.errorOrNull() ?: pendingResult.errorOrNull()
            if (failure != null) return@combine AppResult.Failure(failure)
            val monthRows = (monthResult as AppResult.Success).value
            val todayRows = (todayResult as AppResult.Success).value
            val recent = (recentResult as AppResult.Success).value
            val pending = (pendingResult as AppResult.Success).value
            var balance = BigInteger.ZERO
            var spent = BigInteger.ZERO
            monthRows.forEach { transaction ->
                val amount = BigInteger.valueOf(transaction.amountVnd)
                if (transaction.kind == EntryKind.EXPENSE) {
                    balance -= amount
                    spent += amount
                } else {
                    balance += amount
                }
            }
            val spentToday = todayRows.filter { it.kind == EntryKind.EXPENSE }
                .fold(BigInteger.ZERO) { sum, transaction -> sum + BigInteger.valueOf(transaction.amountVnd) }
            AppResult.Success(LedgerOverview(balance, spentToday, spent, recent, pending))
        }
    }
}
