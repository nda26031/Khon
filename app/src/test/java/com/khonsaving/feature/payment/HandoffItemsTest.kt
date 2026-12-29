package com.khonsaving.feature.payment

import com.khonsaving.feature.payment.presentation.HandoffField
import com.khonsaving.feature.payment.presentation.PaymentRecipient
import com.khonsaving.feature.payment.presentation.handoffItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HandoffItemsTest {
    private val recipient = PaymentRecipient("TRAN MINH ANH", "VietinBank", "970415", "10203344556")

    @Test
    fun displayIsReadableButTheCopiedTextIsRaw() {
        val items = handoffItems(recipient, 95_000, "DH4821").associateBy { it.field }

        assertEquals("1020 3344 556", items.getValue(HandoffField.Account).display)
        assertEquals("10203344556", items.getValue(HandoffField.Account).copyText)
        assertEquals("95.000đ", items.getValue(HandoffField.Amount).display)
        assertEquals("95000", items.getValue(HandoffField.Amount).copyText)
        assertEquals("VietinBank", items.getValue(HandoffField.Bank).copyText)
        assertEquals("DH4821", items.getValue(HandoffField.Content).copyText)
    }

    @Test
    fun anUnknownBankFallsBackToItsBin() {
        val items = handoffItems(recipient.copy(bankName = null), 1_000, "").associateBy { it.field }
        assertEquals("970415", items.getValue(HandoffField.Bank).copyText)
    }

    @Test
    fun blankContentHasNoRowAndContentIsOnlyTrimmed() {
        assertNull(handoffItems(recipient, 1_000, "   ").find { it.field == HandoffField.Content })
        assertEquals("DH 4821", handoffItems(recipient, 1_000, "  DH 4821 ").first { it.field == HandoffField.Content }.copyText)
    }

    @Test
    fun theItemsComeInTheOrderOfTheFigmaSheet() {
        assertEquals(
            listOf(HandoffField.Bank, HandoffField.Account, HandoffField.Amount, HandoffField.Content),
            handoffItems(recipient, 1_000, "x").map { it.field },
        )
    }
}
