package com.khonsaving.domain.ledger.usecase

import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.LedgerOverview
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.repository.LedgerRepository
import java.math.BigInteger
import java.util.Calendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class ObserveLedgerOverviewUseCase(private val repository: LedgerRepository) {
    operator fun invoke(today: Calendar): Flow<LedgerOverview> {
        val date = today.ledgerDate()
        val first = (today.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val next = (first.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        return combine(
            repository.postedBetween(first.ledgerDate(), next.ledgerDate()),
            repository.recent(4),
        ) { month, recent ->
            var balance = BigInteger.ZERO
            var spent = BigInteger.ZERO
            var spentToday = BigInteger.ZERO
            month.forEach { transaction ->
                val amount = BigInteger.valueOf(transaction.amountVnd)
                if (transaction.kind == EntryKind.EXPENSE) {
                    balance -= amount
                    spent += amount
                    if (transaction.transactionDate == date) spentToday += amount
                } else {
                    balance += amount
                }
            }
            LedgerOverview(balance, spentToday, spent, recent)
        }
    }
}
