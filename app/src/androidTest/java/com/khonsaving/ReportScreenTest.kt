package com.khonsaving

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.data.ledger.repository.ReportRepositoryImpl
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.minuteOfDay
import com.khonsaving.domain.ledger.repository.PostResult
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReportScreenTest {
    // Cờ giới thiệu phải có trước khi Activity khởi chạy, nên quy tắc này chạy trước.
    @get:Rule(order = 0)
    val onboarding = OnboardingRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var database: LedgerDatabase
    private val expenseId = UUID.randomUUID().toString()
    private val incomeId = UUID.randomUUID().toString()

    @Before
    fun seed() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.databaseBuilder(context, LedgerDatabase::class.java, File(context.noBackupFilesDir, "khon-ledger.db").absolutePath).build()
        val manual = ManualEntryRepositoryImpl(database)
        manual.seedCategories()
        val today = ledgerCalendar()
        listOf(
            ManualEntry(expenseId, EntryKind.EXPENSE, 57_312, "expense-food", today.ledgerDate(), today.minuteOfDay(), "Mẫu báo cáo F12"),
            ManualEntry(incomeId, EntryKind.INCOME, 41_000, "income-other", today.ledgerDate(), today.minuteOfDay(), "Mẫu báo cáo F12 thu"),
        ).forEach { assertTrue(manual.post(it).ok() is PostResult.Saved) }
    }

    @After
    fun clean() = runBlocking {
        if (::database.isInitialized) {
            try {
                val history = HistoryRepositoryImpl(database)
                history.delete(expenseId)
                history.delete(incomeId)
            } finally {
                database.close()
            }
        }
    }

    @Test
    fun roomQueryReturnsRecordsInAHalfOpenDateRange() = runBlocking {
        val today = ledgerCalendar().ledgerDate()
        val reports = ReportRepositoryImpl(database)
        val inside = reports.records(today, "9999-12-31").first().ok().map { it.transaction.id }
        assertTrue(expenseId in inside && incomeId in inside)
        assertEquals(emptyList<String>(), reports.records("0001-01-01", today).first().ok().map { it.transaction.id }.filter { it == expenseId || it == incomeId })
    }

    @Test
    fun reportShowsPeriodsTotalsAndCategoriesFromRoom() {
        openReport()
        compose.onNodeWithText("Tháng").assertIsDisplayed()
        compose.onNodeWithText("Chi theo danh mục").performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText("Ăn uống")[0].performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Tuần").performClick()
        compose.onNodeWithText("Đã chi tuần này").assertIsDisplayed()
        compose.onNodeWithText("Chi theo danh mục").performScrollTo().assertIsDisplayed()

        compose.onNodeWithText("Năm").performClick()
        compose.onNode(hasText("mỗi tháng", substring = true)).assertIsDisplayed()
    }

    @Test
    fun navigatingToAnEmptyMonthShowsTheEmptyStateThenBack() {
        openReport()
        compose.onNodeWithText("Tháng").performClick()
        repeat(3) { compose.onNodeWithContentDescription("Kỳ sau").performClick() }
        compose.onNodeWithText("Kỳ này chưa có khoản nào").assertIsDisplayed()
        // Kỳ chưa tới không mời ghi khoản.
        compose.onAllNodesWithText("Ghi khoản").assertCountEquals(0)
        repeat(3) { compose.onNodeWithContentDescription("Kỳ trước").performClick() }
        compose.onNodeWithText("Chi theo danh mục").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun calendarOpensFromReportListsTodayAndReturns() {
        openReport()
        compose.onNodeWithContentDescription("Mở lịch chi tiêu").performClick()
        compose.onNodeWithText("Lịch chi tiêu").assertIsDisplayed()
        compose.onNodeWithContentDescription("Báo cáo").assertIsSelected()
        compose.onAllNodesWithText("Chi ", substring = true)[0].assertIsDisplayed()
        compose.onAllNodesWithText("Ăn uống")[0].performScrollTo().assertIsDisplayed()

        pressBack()

        compose.onNodeWithText("Chi theo danh mục").performScrollTo().assertIsDisplayed()
    }

    private fun openReport() {
        compose.onNodeWithContentDescription("Báo cáo").performClick()
        compose.onNodeWithContentDescription("Báo cáo").assertIsSelected()
    }
}
