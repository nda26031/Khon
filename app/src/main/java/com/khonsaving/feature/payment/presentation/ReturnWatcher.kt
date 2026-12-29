package com.khonsaving.feature.payment.presentation

import com.khonsaving.domain.bank.repository.PaymentHandoffTracker

/**
 * Nhận ra lúc người dùng quay lại Khôn sau khi rời sang app ngân hàng. Chỉ tính là "quay lại" khi Khôn đã thật sự
 * dừng rồi chạy lại trong lúc có khoản đang bàn giao; vừa bấm mở app mà Khôn còn ở phía trước thì chưa hỏi.
 *
 * Dừng có thể được báo trễ vài trăm mili giây sau khi bộ theo dõi ghi nhận bàn giao, nên một lần dừng xảy ra
 * ngay trước thời điểm mở vẫn được coi là của bàn giao này; dừng cũ hơn thế thì bỏ qua.
 */
internal class ReturnWatcher(
    private val tracker: PaymentHandoffTracker,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private var stoppedAtMillis: Long? = null

    fun onStopped() {
        stoppedAtMillis = now()
    }

    /** `true` khi nên hiện màn "Bạn đã trả chưa?" cho khoản đang bàn giao. */
    fun onStarted(): Boolean {
        val stop = stoppedAtMillis ?: return false
        stoppedAtMillis = null
        val handoff = tracker.current.value ?: return false
        return stop >= handoff.openedAtMillis - STOP_REPORT_SLACK_MILLIS
    }

    private companion object {
        const val STOP_REPORT_SLACK_MILLIS = 2_000L
    }
}
