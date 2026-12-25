package com.khonsaving.domain.ledger.model

import java.math.BigInteger

internal data class LedgerOverview(
    val balance: BigInteger = BigInteger.ZERO,
    val todaySpent: BigInteger = BigInteger.ZERO,
    val monthSpent: BigInteger = BigInteger.ZERO,
    val recent: List<RecentTransaction> = emptyList(),
    /** Số khoản đang chờ xác nhận; không tính vào số dư hay chi tiêu. */
    val pendingCount: Int = 0,
)
