package com.khonsaving.domain.bank

import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentAppTest {
    @Test
    fun catalogIsWiderThanTheSixTrialApps() {
        val ids = PaymentAppCatalog.apps.map { it.id }.toSet()

        assertTrue(ids.size > 6)
        assertTrue(ids.containsAll(setOf("MB", "BIDV", "CTG", "ZALOPAY", "VIETTELMONEY", "MOMO")))
    }

    @Test
    fun catalogIdsAreUniqueAndEveryEntryHasADisplayName() {
        val ids = PaymentAppCatalog.apps.map { it.id }

        assertEquals(ids.size, ids.toSet().size)
        assertTrue(PaymentAppCatalog.apps.all { it.label.isNotBlank() && it.initials.isNotBlank() })
        assertTrue(PaymentAppCatalog.apps.none { it.isCustom })
    }

    @Test
    fun findReturnsTheCatalogEntryOrNull() {
        assertEquals("MB Bank", PaymentAppCatalog.find("MB")?.label)
        assertNull(PaymentAppCatalog.find("không-có"))
    }

    @Test
    fun customAppsGetAStableIdFromTheirPackage() {
        val app = PaymentApp.custom("com.example.pay", "  Ví Mẫu ")

        assertEquals("app:com.example.pay", app.id)
        assertEquals("Ví Mẫu", app.label)
        assertEquals("com.example.pay", app.packageName)
        assertTrue(app.isCustom)
        assertTrue(app.openAppOnly)
    }

    @Test
    fun aBlankLabelFallsBackToThePackageName() {
        assertEquals("com.example.pay", PaymentApp.custom("com.example.pay", "  ").label)
    }

    @Test
    fun initialsUseTwoLettersFromTheName() {
        assertEquals("GM", PaymentApp.initialsOf("Google Maps"))
        assertEquals("Ch", PaymentApp.initialsOf("chrome"))
        assertEquals("?", PaymentApp.initialsOf("   "))
    }
}
