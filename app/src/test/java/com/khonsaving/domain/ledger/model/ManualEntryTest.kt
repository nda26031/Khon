package com.khonsaving.domain.ledger.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualEntryTest {
    @Test
    fun keypadAppendsThousandsAndRejectsOverflow() {
        assertEquals(50_000L, appendAmount(50, "000"))
        assertEquals(0L, appendAmount(0, "000"))
        assertEquals(MAX_AMOUNT_VND, appendAmount(999_999_999L, "999"))
        assertNull(appendAmount(MAX_AMOUNT_VND, "0"))
    }

    @Test
    fun validationChecksMoneyDateTimeAndNoteBoundaries() {
        val today = "2026-03-01"
        val entry = ManualEntry("example", EntryKind.EXPENSE, 50_000, "expense-food", "2026-02-28", 1439, "Mẫu")
        assertTrue(entry.hasValidFields(today))
        assertTrue(entry.copy(date = today, minuteOfDay = 0, note = "x".repeat(200)).hasValidFields(today))
        assertFalse(entry.copy(amountVnd = 0).hasValidFields(today))
        assertFalse(entry.copy(amountVnd = MAX_AMOUNT_VND + 1).hasValidFields(today))
        assertFalse(entry.copy(date = "2026-02-30").hasValidFields(today))
        assertFalse(entry.copy(date = "2026-03-02").hasValidFields(today))
        assertFalse(entry.copy(minuteOfDay = 1440).hasValidFields(today))
        assertFalse(entry.copy(note = "x".repeat(201)).hasValidFields(today))
    }
}
