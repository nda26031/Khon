package com.khonsaving

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.di.LedgerDatabaseFile
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.MIGRATION_1_2
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.data.ledger.repository.PendingRepositoryImpl
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.minuteOfDay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * F06 mốc đầu, đầu cuối: lưu khoản chờ 80.000đ, đóng và mở lại app, xác nhận đúng một lần dù bấm lặp.
 * Tổng chi giữ ở 150.000đ cho tới khi xác nhận rồi lên 230.000đ.
 */
@RunWith(AndroidJUnit4::class)
class PendingFlowTest {
    @get:Rule(order = 0)
    val onboarding = OnboardingRule()

    // Sổ phải có dữ liệu trước khi Activity khởi chạy nên Activity được mở thủ công bên dưới.
    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before
    fun seedTheAcceptanceSet() = runBlocking {
        // Chỉ chạy trên sổ thử do KhonTestRunner đặt, không bao giờ đụng sổ thật của người dùng.
        assertNotEquals(LedgerDatabaseFile.DEFAULT_NAME, LedgerDatabaseFile.name)
        val database = openDatabase()
        try {
            database.clearAllTables()
            val entries = ManualEntryRepositoryImpl(database)
            entries.seedCategories().ok()
            val now = ledgerCalendar()
            val date = now.ledgerDate()
            val minute = now.minuteOfDay()
            entries.post(ManualEntry("flow-salary", EntryKind.INCOME, 2_000_000, "income-other", date, minute, "Lương")).ok()
            entries.post(ManualEntry("flow-food", EntryKind.EXPENSE, 50_000, "expense-food", date, minute, "Ăn uống")).ok()
            entries.post(ManualEntry("flow-move", EntryKind.EXPENSE, 100_000, "expense-travel", date, minute, "Đi lại")).ok()
            PendingRepositoryImpl(database).save(
                NewPending("flow-pending", PendingSource.QR, EntryKind.EXPENSE, 80_000, date, minute, "expense-other", "CAFE ABC"),
            ).ok()
        } finally {
            database.close()
        }
    }

    @After
    fun cleanUp() {
        scenario?.close()
        runBlocking {
            val database = openDatabase()
            try {
                database.clearAllTables()
            } finally {
                database.close()
            }
        }
    }

    private fun openDatabase() = Room.databaseBuilder(context, LedgerDatabase::class.java, LedgerDatabaseFile.path(context))
        .addMigrations(MIGRATION_1_2)
        .build()

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun relaunch() {
        scenario?.close()
        launch()
    }

    private fun waitFor(text: String) =
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun waitForDescription(text: String) =
        compose.waitUntil(10_000) { compose.onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty() }

    private fun waitGone(text: String) =
        compose.waitUntil(10_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty() }

    @Test
    fun aSavedPendingSurvivesRelaunchAndIsConfirmedExactlyOnceEvenWhenTappedRepeatedly() {
        launch()

        // Trước khi xác nhận: tổng chi 150.000đ (hôm nay và tháng này) và huy hiệu báo một khoản chờ.
        waitFor("150.000đ")
        compose.onAllNodesWithText("150.000đ").assertCountEquals(2)
        waitForDescription("1 khoản đang chờ")
        compose.onAllNodesWithText("−80.000đ").assertCountEquals(0)

        // Đóng hẳn rồi mở lại app: khoản chờ vẫn còn và chưa tính vào tổng.
        relaunch()
        waitFor("150.000đ")
        compose.onAllNodesWithText("150.000đ").assertCountEquals(2)
        waitForDescription("1 khoản đang chờ")

        compose.onNodeWithText("Khoản chờ").performClick()
        waitFor("CAFE ABC")
        compose.onNodeWithText("Khoản chờ không tính vào báo cáo.").assertExists()
        compose.onNodeWithText("CAFE ABC").performClick()
        waitFor("Ghi khoản này vào sổ?")

        // Bấm lặp liên tiếp: chỉ cú bấm đầu có hiệu lực, các cú sau không còn nút hoặc bị khoá.
        repeat(5) { runCatching { compose.onNodeWithText("Đã trả, ghi vào sổ").performClick() } }
        waitFor("Không còn khoản nào chờ")

        // Về Trang chủ: tổng lên 230.000đ, huy hiệu biến mất và chỉ có đúng một dòng 80.000đ.
        compose.onNodeWithContentDescription("Quay lại").performClick()
        waitFor("230.000đ")
        compose.onAllNodesWithText("230.000đ").assertCountEquals(2)
        waitGone("150.000đ")
        compose.onAllNodesWithContentDescription("1 khoản đang chờ").assertCountEquals(0)
        compose.onAllNodesWithText("−80.000đ").assertCountEquals(1)

        // Mở lại app lần nữa: kết quả giữ nguyên, không ghi thêm.
        relaunch()
        waitFor("230.000đ")
        compose.onAllNodesWithText("230.000đ").assertCountEquals(2)
        compose.onAllNodesWithText("−80.000đ").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("1 khoản đang chờ").assertCountEquals(0)
        compose.onNodeWithText("Khoản chờ").performClick()
        waitFor("Không còn khoản nào chờ")
        assertEquals(0, compose.onAllNodesWithText("CAFE ABC").fetchSemanticsNodes().size)
        compose.onNodeWithContentDescription("Quay lại").performClick()
        waitFor("230.000đ")
    }
}
