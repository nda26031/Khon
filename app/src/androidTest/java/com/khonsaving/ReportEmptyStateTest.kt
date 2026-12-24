package com.khonsaving

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.domain.ledger.model.ReportPeriod
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.usecase.buildReport
import com.khonsaving.feature.report.presentation.ReportIntent
import com.khonsaving.feature.report.presentation.ReportScreen
import com.khonsaving.feature.report.presentation.ReportState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Trạng thái rỗng của Báo cáo: chỉ kỳ hiện tại mới có lời mời và nút Ghi khoản. */
@RunWith(AndroidJUnit4::class)
class ReportEmptyStateTest {
    @get:Rule
    val compose = createComposeRule()

    private fun emptyState(period: ReportPeriod, offset: Int) =
        ReportState(period, offset, buildReport(period, offset, ledgerCalendar(), emptyList()), loading = false)

    /** Hiển thị màn Báo cáo với một state đổi được, để lần lượt thử nhiều kỳ trong cùng một test. */
    private fun show(initial: ReportState, onIntent: (ReportIntent) -> Unit = {}) = mutableStateOf(initial).also { state ->
        compose.setContent { KhonTheme { ReportScreen(state.value, onIntent) } }
    }

    @Test
    fun emptyCurrentWeekMonthAndYearOfferToRecordAnEntry() {
        val intents = mutableListOf<ReportIntent>()
        val state = show(emptyState(ReportPeriod.Week, 0)) { intents += it }
        for (period in ReportPeriod.entries) {
            state.value = emptyState(period, 0)
            compose.onNodeWithText("Kỳ này chưa có khoản nào").assertIsDisplayed()
            compose.onNodeWithText("Ghi một khoản để xem xu hướng và danh mục.").assertIsDisplayed()
            compose.onNodeWithText("Ghi khoản").performClick()
        }
        assertEquals(ReportPeriod.entries.map { ReportIntent.AddEntry }, intents)
    }

    @Test
    fun emptyPastOrFuturePeriodHasNoRecordButtonOrInvitation() {
        val state = show(emptyState(ReportPeriod.Week, -1))
        for (period in ReportPeriod.entries) {
            for (offset in listOf(-1, -3, 1)) {
                state.value = emptyState(period, offset)
                compose.onNodeWithText("Kỳ này chưa có khoản nào").assertIsDisplayed()
                compose.onAllNodesWithText("Ghi khoản").assertCountEquals(0)
                compose.onAllNodesWithText("Ghi một khoản để xem xu hướng và danh mục.").assertCountEquals(0)
            }
        }
    }
}
