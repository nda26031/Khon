package com.khonsaving.data.bank

import com.khonsaving.domain.bank.repository.PaymentHandoff
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InMemoryPaymentHandoffTrackerTest {
    private val first = PaymentHandoff("p1", "MB", 1_000)
    private val second = PaymentHandoff("p2", "BIDV", 2_000)

    @Test
    fun startsEmptyAndKeepsTheLatestHandoff() {
        val tracker = InMemoryPaymentHandoffTracker()
        assertNull(tracker.current.value)
        tracker.begin(first)
        tracker.begin(second)
        assertEquals(second, tracker.current.value)
    }

    @Test
    fun clearingOnlyRemovesTheMatchingPendingItem() {
        val tracker = InMemoryPaymentHandoffTracker()
        tracker.begin(second)
        tracker.clear("p1")
        assertEquals(second, tracker.current.value)
        tracker.clear("p2")
        assertNull(tracker.current.value)
    }

    @Test
    fun theRecordHoldsNoPaymentDataByConstruction() {
        // Chỉ bốn trường: mã khoản chờ, mã app, thời điểm mở và kênh mở (app hay liên kết, không phải dữ liệu thanh toán). Thêm trường nhạy cảm phải làm test này đỏ.
        assertEquals(listOf("appId", "openedAtMillis", "pendingId", "via"), PaymentHandoff::class.java.declaredFields.map { it.name }.filterNot { it.startsWith("$") }.sorted())
    }
}
