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
    fun noAppIsMarkedAsAutofillUntilItWasTestedOnARealDevice() {
        // URD: không gắn nhãn "điền sẵn" cho app chưa thử. Khi có app đạt mức A, test này phải sửa kèm bằng chứng.
        assertTrue(PaymentAppCatalog.apps.none { it.autofillVerified })
        assertTrue(PaymentAppCatalog.apps.none { it.handoff == HandoffSupport.Autofill })
        assertTrue(PaymentAppCatalog.apps.all { it.openAppOnly })
    }

    @Test
    fun appsThatCanAutofillComeFirstAndEveryoneElseKeepsTheDeclaredOrder() {
        val sorted = listOf(
            PaymentApp("A", "A", "A"),
            PaymentApp("B", "B", "B", autofillVerified = true),
            PaymentApp("C", "C", "C"),
        ).sortedBy { it.openAppOnly }
        assertEquals(listOf("B", "A", "C"), sorted.map { it.id })
        // Chưa app nào đạt mức A nên danh mục giữ nguyên thứ tự khai báo.
        assertEquals(listOf("MB", "BIDV", "VCB", "CTG", "MOMO"), PaymentAppCatalog.apps.take(5).map { it.id })
    }

    @Test
    fun theHandoffLevelFollowsWhatWeKnowAboutTheApp() {
        assertEquals(HandoffSupport.OpenAndCopy, PaymentAppCatalog.find("MB")!!.handoff)
        assertEquals(HandoffSupport.CopyOnly, PaymentAppCatalog.find("STB")!!.handoff)
        assertEquals(HandoffSupport.Autofill, PaymentApp("A", "A", "A", packages = listOf("a.b"), autofillVerified = true).handoff)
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
        assertEquals(setOf("STB", "SHB", "LPB"), copyOnly)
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
