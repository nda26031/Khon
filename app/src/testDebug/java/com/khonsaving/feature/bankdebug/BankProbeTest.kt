package com.khonsaving.feature.bankdebug

import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.feature.bankdebug.data.csv
import org.junit.Assert.*
import org.junit.Test

class BankProbeTest {
    private val mb = Probe(requireNotNull(PaymentAppCatalog.find("MB")), "com.mbmobile", "1.0")

    @Test fun installedOrDispatchedIsNotProofOfAutofill() {
        assertNotNull(Sample.link(mb.app))
        assertFalse(mb.autofill)
        assertEquals(mb, mb.mark(Check.Bank, Verdict.Pass, 1))
        assertFalse(mb.mark(Check.Link, Verdict.Pass, 1).autofill)
    }

    @Test fun allFourFieldsRequiredAndResetOnFailedRedirect() {
        val full = mb.checks.fold(mb) { row, field -> row.mark(field, Verdict.Pass, 1) }
        assertTrue(full.autofill)
        assertFalse(full.mark(Check.Memo, Verdict.Fail, 2).autofill)
        val failed = full.mark(Check.Link, Verdict.Fail, 3)
        assertEquals(mapOf(Check.Link to Verdict.Fail, Check.Direct to Verdict.Pass), failed.results)
        assertFalse(failed.autofill)
    }

    @Test fun noLinkOrPackageDoesNotAllowUnsupportedClaims() {
        val wallet = Probe(requireNotNull(PaymentAppCatalog.find("MOMO")), "wallet")
        assertEquals(listOf(Check.Direct), wallet.checks)
        assertEquals(wallet, wallet.mark(Check.Link, Verdict.Pass, 1))
        val absent = Probe(mb.app)
        assertEquals(absent, absent.mark(Check.Direct, Verdict.Pass, 1))
        assertNotEquals(mb.key, mb.copy(version = "2.0").key)
    }

    @Test fun exportContainsNoFixtureOrDeepLinkAndEscapesExternalVersion() {
        val text = csv(listOf(mb.copy(version = "=1,\"2\"")), "SM-A235F", "14")
        assertTrue(text.contains("'=1,\"\"2\"\""))
        assertFalse(text.contains(Sample.account))
        assertFalse(text.contains(Sample.memo))
        assertFalse(text.contains("https://"))
        assertTrue(text.contains("Unknown"))
    }
}
