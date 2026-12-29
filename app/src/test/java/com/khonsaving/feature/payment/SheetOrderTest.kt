package com.khonsaving.feature.payment

import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.feature.payment.presentation.orderedForSheet
import org.junit.Assert.assertEquals
import org.junit.Test

class SheetOrderTest {
    private val apps = listOf("MB", "BIDV", "STB", "CTG", "VCB").map { PaymentAppCatalog.find(it)!! }

    @Test
    fun unknownInstalledAppsKeepTheDeclaredOrder() {
        assertEquals(apps.map { it.id }, orderedForSheet(apps, null).map { it.id })
    }

    @Test
    fun installedAppsComeFirstThenCopyOnlyThenNotInstalled() {
        // STB chưa có tên gói nên chỉ sao chép được; MB, BIDV, VCB có gói nhưng chưa cài.
        val ids = orderedForSheet(apps, setOf("CTG")).map { it.id }
        assertEquals(listOf("CTG", "STB", "MB", "BIDV", "VCB"), ids)
    }

    @Test
    fun theOrderInsideEachGroupIsStable() {
        val ids = orderedForSheet(apps, setOf("VCB", "MB")).map { it.id }
        assertEquals(listOf("MB", "VCB", "STB", "BIDV", "CTG"), ids)
    }
}
