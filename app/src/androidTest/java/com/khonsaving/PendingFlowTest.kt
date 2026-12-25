package com.khonsaving

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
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
    fun seedTheDefaultAcceptanceSet() = seed(pendingAmount = 80_000)

    /** Bộ nghiệm thu: lương 2.000.000, ăn uống 50.000, đi lại 100.000 và một khoản QR chờ (có thể thiếu số tiền). */
    private fun seed(pendingAmount: Long?): Unit = runBlocking {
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
                NewPending("flow-pending", PendingSource.QR, EntryKind.EXPENSE, pendingAmount, date, minute, "expense-other", "CAFE ABC"),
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

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    /** Sổ mới hoàn toàn: chưa có danh mục nào (chưa từng mở Ghi khoản hay Danh mục) và một khoản chờ thiếu tiền và danh mục. */
    private fun seedFreshLedgerWithAnIncompletePending(): Unit = runBlocking {
        assertNotEquals(LedgerDatabaseFile.DEFAULT_NAME, LedgerDatabaseFile.name)
        val database = openDatabase()
        try {
            database.clearAllTables()
            val now = ledgerCalendar()
            PendingRepositoryImpl(database).save(
                NewPending("flow-fresh", PendingSource.QR, EntryKind.EXPENSE, null, now.ledgerDate(), now.minuteOfDay(), null, "CAFE ABC"),
            ).ok()
        } finally {
            database.close()
        }
    }

    @Test
    fun aFreshInstallCanCompleteAPendingMissingItsCategoryWithoutVisitingEntryOrCategoriesFirst() {
        seedFreshLedgerWithAnIncompletePending()
        launch()
        waitForDescription("1 khoản đang chờ")

        tap("Khoản chờ")
        waitFor("CAFE ABC")
        tap("CAFE ABC")
        waitFor("Ghi khoản này vào sổ?")
        tap("Sửa")
        waitFor("Bổ sung khoản chờ")
        // Danh mục mặc định được tạo khi mở Khoản chờ nên bảng sửa có mục để chọn dù sổ vừa mới có.
        waitFor("Chưa phân loại")
        compose.onNodeWithContentDescription("Số tiền (đ)").performTextReplacement("80000")
        tap("Lưu thay đổi")
        waitFor("Ghi khoản này vào sổ?")
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsEnabled()
        repeat(3) { runCatching { compose.onNodeWithText("Đã trả, ghi vào sổ").performClick() } }
        waitFor("Không còn khoản nào chờ")

        compose.onNodeWithContentDescription("Quay lại").performClick()
        waitFor("80.000đ")
        compose.onAllNodesWithText("−80.000đ").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("1 khoản đang chờ").assertCountEquals(0)
    }

    @Test
    fun aPastedAmountOfThirteenDigitsIsReportedAndNeverSavedAsAShorterNumber() {
        seed(pendingAmount = null)
        launch()
        waitForDescription("1 khoản đang chờ")
        tap("Khoản chờ")
        waitFor("CAFE ABC")
        tap("CAFE ABC")
        waitFor("Ghi khoản này vào sổ?")
        tap("Sửa")
        waitFor("Bổ sung khoản chờ")

        compose.onNodeWithContentDescription("Số tiền (đ)").performTextReplacement("1000000000000")
        waitFor("Số tiền tối đa là 999.999.999.999đ. Chỉnh số tiền để tiếp tục.")
        tap("Lưu thay đổi")
        // Vẫn ở bảng sửa và chưa có khoản nào được ghi hay đổi.
        waitFor("Bổ sung khoản chờ")
        compose.onAllNodesWithText("100.000.000.000đ").assertCountEquals(0)

        compose.onNodeWithContentDescription("Số tiền (đ)").performTextReplacement("-5000")
        waitFor("Số tiền không được âm.")
    }

    @Test
    fun aPendingMissingItsAmountIsCompletedThenKeptForLaterSurvivesRelaunchAndIsConfirmedOnce() {
        // Khoản QR thiếu số tiền: bổ sung 80.000đ, bấm "Để sau", đóng hẳn app, mở lại rồi xác nhận.
        seed(pendingAmount = null)
        launch()
        waitFor("150.000đ")
        waitForDescription("1 khoản đang chờ")

        tap("Khoản chờ")
        waitFor("CAFE ABC")
        compose.onNodeWithText("Chưa có đ").assertDoesNotExist()
        tap("CAFE ABC")
        waitFor("Ghi khoản này vào sổ?")
        // Thiếu số tiền nên chưa ghi được: nút xác nhận bị khoá và có nút Sửa.
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsNotEnabled()
        compose.onNodeWithText("Cần bổ sung hoặc sửa: Số tiền.").assertIsDisplayed()

        tap("Sửa")
        waitFor("Bổ sung khoản chờ")
        compose.onNodeWithContentDescription("Số tiền (đ)").performTextReplacement("80000")
        tap("Lưu thay đổi")
        // Lưu xong quay lại bảng xem với số tiền đã bổ sung, nút xác nhận mở khoá.
        waitFor("Ghi khoản này vào sổ?")
        waitFor("80.000đ")
        compose.onNodeWithText("Đã trả, ghi vào sổ").assertIsEnabled()
        // Chưa xác nhận thì tổng chi chưa đổi.
        tap("Để sau")
        waitGone("Ghi khoản này vào sổ?")

        relaunch()
        waitFor("150.000đ")
        compose.onAllNodesWithText("150.000đ").assertCountEquals(2)
        waitForDescription("1 khoản đang chờ")
        tap("Khoản chờ")
        waitFor("CAFE ABC")
        waitFor("80.000đ")
        tap("CAFE ABC")
        waitFor("Ghi khoản này vào sổ?")
        repeat(5) { runCatching { compose.onNodeWithText("Đã trả, ghi vào sổ").performClick() } }
        waitFor("Không còn khoản nào chờ")

        compose.onNodeWithContentDescription("Quay lại").performClick()
        waitFor("230.000đ")
        compose.onAllNodesWithText("230.000đ").assertCountEquals(2)
        compose.onAllNodesWithText("−80.000đ").assertCountEquals(1)
        compose.onAllNodesWithContentDescription("1 khoản đang chờ").assertCountEquals(0)
    }

    @Test
    fun cancellingAPendingRemovesItFromTheListAndKeepsTheTotalAt150k() {
        launch()
        waitFor("150.000đ")
        waitForDescription("1 khoản đang chờ")

        tap("Khoản chờ")
        waitFor("CAFE ABC")
        tap("CAFE ABC")
        waitFor("Ghi khoản này vào sổ?")
        tap("Huỷ khoản")
        waitFor("Huỷ khoản chờ này?")
        tap("Huỷ khoản chờ")
        waitFor("Không còn khoản nào chờ")
        assertEquals(0, compose.onAllNodesWithText("CAFE ABC").fetchSemanticsNodes().size)

        // Về Trang chủ: huỷ không ghi giao dịch nào nên tổng chi vẫn 150.000đ và huy hiệu biến mất.
        compose.onNodeWithContentDescription("Quay lại").performClick()
        waitFor("150.000đ")
        compose.onAllNodesWithText("150.000đ").assertCountEquals(2)
        compose.onAllNodesWithContentDescription("1 khoản đang chờ").assertCountEquals(0)
        compose.onAllNodesWithText("−80.000đ").assertCountEquals(0)

        // Mở lại app: khoản đã huỷ không quay lại và tổng vẫn như cũ.
        relaunch()
        waitFor("150.000đ")
        compose.onAllNodesWithText("150.000đ").assertCountEquals(2)
        compose.onAllNodesWithContentDescription("1 khoản đang chờ").assertCountEquals(0)
        tap("Khoản chờ")
        waitFor("Không còn khoản nào chờ")
    }
}
