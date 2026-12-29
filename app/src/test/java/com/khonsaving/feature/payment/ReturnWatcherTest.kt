package com.khonsaving.feature.payment

import com.khonsaving.data.bank.InMemoryPaymentHandoffTracker
import com.khonsaving.domain.bank.repository.PaymentHandoff
import com.khonsaving.feature.payment.presentation.ReturnWatcher
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReturnWatcherTest {
    private val tracker = InMemoryPaymentHandoffTracker()
    private var clock = 10_000L
    private val watcher = ReturnWatcher(tracker) { clock }

    private fun handoff(openedAt: Long = clock) = PaymentHandoff("p1", "MB", openedAt)

    @Test
    fun startingWithoutEverStoppingNeverAsks() {
        tracker.begin(handoff())
        assertFalse(watcher.onStarted())
    }

    @Test
    fun leavingAndComingBackWhileAHandoffIsOpenAsksOnce() {
        tracker.begin(handoff())
        clock += 500
        watcher.onStopped()
        clock += 30_000
        assertTrue(watcher.onStarted())
        // Một lần rời chỉ hỏi một lần: chạy lại tiếp mà không dừng thì không hỏi nữa.
        assertFalse(watcher.onStarted())
    }

    @Test
    fun comingBackWithNothingHandedOverNeverAsks() {
        watcher.onStopped()
        assertFalse(watcher.onStarted())
    }

    @Test
    fun aHandoffResolvedWhileAwayIsNotAskedAbout() {
        tracker.begin(handoff())
        watcher.onStopped()
        tracker.clear("p1")
        assertFalse(watcher.onStarted())
    }

    @Test
    fun aStopReportedJustBeforeTheHandoffWasRecordedStillCounts() {
        // Hệ thống báo dừng trễ vài trăm mili giây: bộ theo dõi đã ghi bàn giao trước khi nhận được tín hiệu dừng.
        watcher.onStopped()
        clock += 1_500
        tracker.begin(handoff())
        assertTrue(watcher.onStarted())
    }

    @Test
    fun anOlderStopThanTheHandoffDoesNotCount() {
        watcher.onStopped()
        clock += 60_000
        tracker.begin(handoff())
        assertFalse(watcher.onStarted())
    }

    @Test
    fun everyNewLeaveAsksAgainWhileTheHandoffStaysOpen() {
        tracker.begin(handoff())
        watcher.onStopped()
        assertTrue(watcher.onStarted())
        clock += 1_000
        watcher.onStopped()
        assertTrue(watcher.onStarted())
    }
}
