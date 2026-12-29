package com.khonsaving.domain.bank

import com.khonsaving.domain.bank.model.HandoffSupport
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
    fun onlyTheFiveAppsVietQrMarksAsAutofillCanAutofill() {
        // Theo vietqr.io/deeplink (autofill = 1, tra ngày 28/12/2026). Thêm app vào đây phải kèm nguồn như vậy.
        val autofill = PaymentAppCatalog.apps.filter { it.handoff == HandoffSupport.Autofill }
        assertEquals(mapOf("MB" to "mb", "BIDV" to "bidv", "CTG" to "icb", "ACB" to "acb", "OCB" to "ocb"), autofill.associate { it.id to it.vietQrAppId })
        assertTrue(autofill.none { it.openAppOnly })
        assertTrue(PaymentAppCatalog.apps.filter { it !in autofill }.all { it.openAppOnly && it.vietQrAppId == null })
    }

    @Test
    fun appsThatCanAutofillComeFirstAndEveryoneElseKeepsTheDeclaredOrder() {
        val sorted = listOf(
            PaymentApp("A", "A", "A"),
            PaymentApp("B", "B", "B", packages = listOf("b.c"), vietQrAppId = "b"),
            PaymentApp("C", "C", "C"),
        ).sortedBy { it.openAppOnly }
        assertEquals(listOf("B", "A", "C"), sorted.map { it.id })
        // Năm app điền sẵn lên đầu theo thứ tự khai báo, sau đó là phần còn lại.
        assertEquals(listOf("MB", "BIDV", "CTG", "ACB", "OCB", "VCB", "MOMO"), PaymentAppCatalog.apps.take(7).map { it.id })
    }

    @Test
    fun theHandoffLevelFollowsWhatWeKnowAboutTheApp() {
        assertEquals(HandoffSupport.Autofill, PaymentAppCatalog.find("MB")!!.handoff)
        assertEquals(HandoffSupport.OpenAndCopy, PaymentAppCatalog.find("VCB")!!.handoff)
        // Có mã VietQR mà không biết gói nào để mở thì không thể gọi là điền sẵn.
        assertEquals(HandoffSupport.CopyOnly, PaymentApp("A", "A", "A", vietQrAppId = "a").handoff)
        assertEquals(HandoffSupport.CopyOnly, PaymentAppCatalog.find("STB")!!.handoff)
        assertEquals(HandoffSupport.Autofill, PaymentApp("A", "A", "A", packages = listOf("a.b"), vietQrAppId = "a").handoff)
        assertEquals(HandoffSupport.OpenAndCopy, PaymentApp.custom("com.example.pay", "Ví").handoff)
    }

    @Test
    fun candidatePackagesAreWellFormedAndNeverShared() {
        val all = PaymentAppCatalog.apps.flatMap { it.candidatePackages }
        val format = Regex("""[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+""")
        assertTrue(all.all { format.matches(it) })
        assertEquals(all.size, all.toSet().size)
    }

    @Test
    fun banksWithoutAReliablePackageAreCopyOnlyInsteadOfGuessing() {
        val copyOnly = PaymentAppCatalog.apps.filter { it.handoff == HandoffSupport.CopyOnly }.map { it.id }.toSet()
        assertEquals(setOf("STB", "SHB", "LPB", "PGB", "VAB", "TIMO", "CAKE"), copyOnly)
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
