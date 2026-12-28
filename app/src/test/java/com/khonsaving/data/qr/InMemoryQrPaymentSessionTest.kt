package com.khonsaving.data.qr

import com.khonsaving.core.ui.format.formatAccount
import com.khonsaving.domain.qr.model.VietQrPayment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InMemoryQrPaymentSessionTest {
    private fun payment(account: String) = VietQrPayment("970422", account, 80_000, "ghi chú", "NGUYEN VAN A", isDynamic = true)

    @Test
    fun anOpenedSessionReturnsTheSamePayment() {
        val session = InMemoryQrPaymentSession()
        val id = session.open(payment("111"))
        assertEquals("111", session.get(id)!!.accountNumber)
    }

    @Test
    fun anUnknownOrClosedSessionIsMissing() {
        val session = InMemoryQrPaymentSession()
        assertNull(session.get("nope"))
        val id = session.open(payment("111"))
        session.close(id)
        assertNull(session.get(id))
        // Đóng hai lần hay đóng ID lạ không gây lỗi.
        session.close(id)
        session.close("nope")
    }

    @Test
    fun everySessionGetsADifferentId() {
        val session = InMemoryQrPaymentSession()
        assertNotEquals(session.open(payment("1")), session.open(payment("2")))
    }

    @Test
    fun openingANewSessionDropsTheOldOne() {
        val session = InMemoryQrPaymentSession()
        val old = session.open(payment("111"))
        val new = session.open(payment("222"))
        assertNull(session.get(old))
        assertEquals("222", session.get(new)!!.accountNumber)
    }

    @Test
    fun accountsAreGroupedInFours() {
        assertEquals("1020 3344 556", formatAccount("10203344556"))
        assertEquals("0123 4567 89", formatAccount("0123456789"))
        assertEquals("123", formatAccount("123"))
        assertEquals("", formatAccount(""))
        assertEquals("AB12 CD34", formatAccount("AB12CD34"))
    }
}
