package com.khonsaving.domain.ledger.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Quy tắc "ghi được vào sổ chưa" của khoản chờ, dùng chung cho giao diện và kho dữ liệu. */
class PendingRulesTest {
    private val today = "2026-12-25"

    private val ready = PendingItem(
        id = "p", source = PendingSource.QR, kind = EntryKind.EXPENSE, amountVnd = 80_000,
        date = "2026-12-25", minuteOfDay = 580, categoryId = "expense-other", categoryName = "Chưa phân loại",
        categoryKind = EntryKind.EXPENSE, categoryHidden = false, title = "CAFE ABC",
    )

    @Test
    fun aFullyValidItemIsReady() {
        assertTrue(ready.problems(today).isEmpty())
        assertTrue(ready.isReady(today))
    }

    @Test
    fun aZeroOrOversizedAmountIsAnAmountProblemEvenThoughTheFieldHasAValue() {
        assertEquals(setOf(PendingProblem.Amount), ready.copy(amountVnd = 0).problems(today))
        assertEquals(setOf(PendingProblem.Amount), ready.copy(amountVnd = -5).problems(today))
        assertEquals(setOf(PendingProblem.Amount), ready.copy(amountVnd = MAX_AMOUNT_VND + 1).problems(today))
        assertEquals(setOf(PendingProblem.Amount), ready.copy(amountVnd = null).problems(today))
        assertTrue(ready.copy(amountVnd = MAX_AMOUNT_VND).isReady(today))
    }

    @Test
    fun aMissingFutureOrImpossibleTimeIsATimeProblem() {
        assertEquals(setOf(PendingProblem.Time), ready.copy(date = null).problems(today))
        assertEquals(setOf(PendingProblem.Time), ready.copy(minuteOfDay = null).problems(today))
        assertEquals(setOf(PendingProblem.Time), ready.copy(date = "2026-12-26").problems(today))
        assertEquals(setOf(PendingProblem.Time), ready.copy(date = "2026-02-30").problems(today))
        assertEquals(setOf(PendingProblem.Time), ready.copy(date = "25/12/2026").problems(today))
        assertEquals(setOf(PendingProblem.Time), ready.copy(minuteOfDay = 24 * 60).problems(today))
        assertTrue(ready.copy(minuteOfDay = 0).isReady(today))
    }

    @Test
    fun aMissingHiddenOrWrongKindCategoryIsACategoryProblem() {
        assertEquals(
            setOf(PendingProblem.Category),
            ready.copy(categoryId = null, categoryName = null, categoryKind = null).problems(today),
        )
        assertEquals(setOf(PendingProblem.Category), ready.copy(categoryHidden = true).problems(today))
        assertEquals(setOf(PendingProblem.Category), ready.copy(categoryKind = EntryKind.INCOME).problems(today))
    }

    @Test
    fun aMissingKindIsAKindProblemAndAllProblemsAreReportedTogether() {
        assertEquals(setOf(PendingProblem.Kind), ready.copy(kind = null).problems(today))
        val empty = ready.copy(
            kind = null, amountVnd = null, date = null, minuteOfDay = null,
            categoryId = null, categoryName = null, categoryKind = null,
        )
        assertEquals(PendingProblem.entries.toSet(), empty.problems(today))
    }
}
