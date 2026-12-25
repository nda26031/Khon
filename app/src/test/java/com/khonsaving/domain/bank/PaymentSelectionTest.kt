package com.khonsaving.domain.bank

import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.domain.bank.model.PaymentSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentSelectionTest {
    private val order = PaymentAppCatalog.apps.map { it.id }

    @Test
    fun enablingTheFirstAppMakesItTheDefault() {
        val selection = PaymentSelection().toggled("VCB", true, order)

        assertEquals(setOf("VCB"), selection.enabled)
        assertEquals("VCB", selection.defaultId)
    }

    @Test
    fun enablingAnotherAppKeepsTheDefault() {
        val selection = PaymentSelection().toggled("VCB", true, order).toggled("MB", true, order)

        assertEquals("VCB", selection.defaultId)
        assertEquals(setOf("VCB", "MB"), selection.enabled)
    }

    @Test
    fun disablingTheDefaultMovesItToTheFirstEnabledAppInCatalogOrder() {
        // Bật theo thứ tự VCB, TCB, MB; tắt mặc định VCB thì MB đứng đầu danh mục nên được chọn, không phải TCB.
        val selection = PaymentSelection()
            .toggled("VCB", true, order)
            .toggled("TCB", true, order)
            .toggled("MB", true, order)
            .toggled("VCB", false, order)

        assertEquals("MB", selection.defaultId)
        assertEquals(setOf("TCB", "MB"), selection.enabled)
    }

    @Test
    fun disablingAnAppThatIsNotTheDefaultKeepsTheDefault() {
        val selection = PaymentSelection().toggled("MB", true, order).toggled("BIDV", true, order).toggled("BIDV", false, order)

        assertEquals("MB", selection.defaultId)
    }

    @Test
    fun disablingEveryAppLeavesNoDefault() {
        val selection = PaymentSelection().toggled("MB", true, order).toggled("MB", false, order)

        assertTrue(selection.enabled.isEmpty())
        assertNull(selection.defaultId)
    }

    @Test
    fun onlyAnEnabledAppCanBecomeTheDefault() {
        val selection = PaymentSelection().toggled("MB", true, order)

        assertEquals("MB", selection.withDefault("BIDV").defaultId)
        assertEquals("BIDV", selection.toggled("BIDV", true, order).withDefault("BIDV").defaultId)
    }

    @Test
    fun togglingToTheSameStateChangesNothing() {
        val selection = PaymentSelection().toggled("MB", true, order)

        assertEquals(selection, selection.toggled("MB", true, order))
        assertEquals(selection, selection.toggled("BIDV", false, order))
    }

    @Test
    fun normalizingRepairsADanglingOrMissingDefault() {
        assertEquals("MB", PaymentSelection(setOf("BIDV", "MB"), "ACB").normalized(order).defaultId)
        assertEquals("BIDV", PaymentSelection(setOf("BIDV")).normalized(order).defaultId)
        assertNull(PaymentSelection(emptySet(), "MB").normalized(order).defaultId)
    }

    @Test
    fun anAppAddedFromTheDeviceTakesPartInTheSameRules() {
        val custom = PaymentApp.custom("com.example.pay", "Ví Mẫu")
        val customOrder = order + custom.id

        val selection = PaymentSelection().toggled(custom.id, true, customOrder).toggled("MB", true, customOrder)
        assertEquals(custom.id, selection.defaultId)
        assertEquals("MB", selection.toggled(custom.id, false, customOrder).defaultId)
    }
}
