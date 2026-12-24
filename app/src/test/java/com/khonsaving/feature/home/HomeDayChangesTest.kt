package com.khonsaving.feature.home

import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.feature.home.presentation.ledgerDayChanges
import java.util.Calendar
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeDayChangesTest {
    /** Đồng hồ giả: `wait` chỉ đẩy giờ tiến lên, không chờ thật. */
    private class FakeClock(start: Long) {
        var millis = start
        val waits = mutableListOf<Long>()
        val now: () -> Calendar = { ledgerCalendar(millis) }
        val wait: suspend (Long) -> Unit = { waits += it; millis += it }
    }

    private fun millisOf(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ledgerCalendar(0).apply { set(year, month - 1, day, hour, minute, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis

    @Test
    fun emitsAgainExactlyAtNextMidnightAndMovesToTheNewDay() = runBlocking {
        val clock = FakeClock(millisOf(2026, 12, 24, 23, 30))
        val days = mutableListOf<String>()
        // Lúc nhận mỗi lần phát, đồng hồ giả đang ở đúng ngày của lần phát đó.
        ledgerDayChanges(clock.now, clock.wait).take(3).collect { days += clock.now().ledgerDate() }

        // 24/12 23:30 → chờ 30 phút tới 25/12 → chờ tiếp 24 giờ tới 26/12.
        assertEquals(listOf(30 * 60_000L, 24 * 3_600_000L), clock.waits)
        assertEquals(listOf("2026-12-24", "2026-12-25", "2026-12-26"), days)
    }

    @Test
    fun crossesMonthEnd() = runBlocking {
        val clock = FakeClock(millisOf(2026, 12, 31, 12, 0))
        ledgerDayChanges(clock.now, clock.wait).take(2).toList()
        assertEquals("2027-01-01", clock.now().ledgerDate())
    }
}
