package com.khonsaving.domain.bank

import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.domain.bank.model.VietQrDeeplink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VietQrDeeplinkTest {
    private val vietin = PaymentAppCatalog.find("CTG")!!

    @Test
    fun buildsTheDocumentedLinkWithAtSignKeptInTheAccount() {
        val link = VietQrDeeplink.payLink(vietin, "113366668888", "970436", 790_000, "Thanh toan DH123")
        assertEquals(
            "https://dl.vietqr.io/pay?app=icb&am=790000&tn=Thanh+toan+DH123&ba=113366668888@vcb&url=https://www.vietqr.io/deeplink",
            link,
        )
    }

    @Test
    fun theContentIsEncodedAndAnEmptyOneIsLeftOut() {
        val withText = VietQrDeeplink.payLink(vietin, "2000", "970422", 2_000, "Tra tiền & phí")!!
        assertTrue(withText, withText.contains("&tn=Tra+ti%E1%BB%81n+%26+ph%C3%AD&"))
        val empty = VietQrDeeplink.payLink(vietin, "2000", "970422", 2_000, "  ")!!
        assertTrue(empty, !empty.contains("tn="))
    }

    @Test
    fun noLinkWithoutWhatTheServiceNeeds() {
        assertNull(VietQrDeeplink.payLink(vietin, "2000", "970422", 0, "x"))
        assertNull(VietQrDeeplink.payLink(vietin, " ", "970422", 1_000, "x"))
        // BIN lạ: không đoán mã ngân hàng.
        assertNull(VietQrDeeplink.payLink(vietin, "2000", "999999", 1_000, "x"))
        // App không có mã VietQR thì không có liên kết.
        assertNull(VietQrDeeplink.payLink(PaymentAppCatalog.find("VCB")!!, "2000", "970422", 1_000, "x"))
        assertNull(VietQrDeeplink.payLink(PaymentApp.custom("com.example.pay", "Ví"), "2000", "970422", 1_000, "x"))
    }

    @Test
    fun theBanksOfTheCatalogHaveVietQrCodes() {
        assertEquals("icb", VietQrDeeplink.bankCodeOf("970415"))
        assertEquals("mb", VietQrDeeplink.bankCodeOf("970422"))
        assertEquals("tcb", VietQrDeeplink.bankCodeOf("970407"))
    }
}
