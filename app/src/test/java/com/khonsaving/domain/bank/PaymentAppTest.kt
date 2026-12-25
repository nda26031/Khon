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
        assertTrue(ids.containsAll(setOf("MB", "BIDV", "CTG", "MOMO", "ZALOPAY", "VIETTELPAY")))
        // Các mục đã loại khỏi danh mục không được quay lại.
        assertTrue(ids.intersect(setOf("EIB", "SHOPEEPAY")).isEmpty())
    }

    @Test
    fun appsThatCanAutofillComeFirstAndKeepTheirDeclaredOrder() {
        val apps = PaymentAppCatalog.apps
        val autofill = apps.takeWhile { !it.openAppOnly }

        // Mọi app tự điền được nằm dồn ở đầu; sau đó không còn app tự điền nào xen vào.
        assertEquals(listOf("MB", "BIDV", "VCB", "TCB"), autofill.map { it.id })
        assertTrue(apps.drop(autofill.size).all { it.openAppOnly })
        // Nhóm chỉ mở app giữ thứ tự khai báo.
        assertEquals(listOf("CTG", "MOMO", "ZALOPAY", "VIETTELPAY", "ACB"), apps.drop(autofill.size).take(5).map { it.id })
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
