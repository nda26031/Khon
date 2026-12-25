package com.khonsaving

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.model.ledgerDate
import com.khonsaving.domain.ledger.model.minuteOfDay
import com.khonsaving.domain.ledger.repository.PostResult
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {
    // Cờ giới thiệu phải có trước khi Activity khởi chạy, nên quy tắc này chạy trước.
    @get:Rule(order = 0)
    val onboarding = OnboardingRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var database: LedgerDatabase
    private lateinit var history: HistoryRepositoryImpl
    private val fixtureId = UUID.randomUUID().toString()
    private val note = "Mẫu cà phê F11 kiểm thử"
    private val editedNote = "$note đã sửa"

    @Before
    fun seedExpense() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val path = File(context.noBackupFilesDir, "khon-ledger.db").absolutePath
        database = Room.databaseBuilder(context, LedgerDatabase::class.java, path).build()
        history = HistoryRepositoryImpl(database)
        val manual = ManualEntryRepositoryImpl(database)
        manual.seedCategories()
        // Chỉ xoá các khoản mẫu còn sót lại từ những lần chạy F11 bị gián đoạn.
        val fixtureNotes = setOf(note, editedNote, "Mẫu cà phê F11", "Mẫu cà phê F11 đã sửa")
        history.records().first().ok().filter { it.transaction.amountVnd == 57_312L && it.note in fixtureNotes }
            .forEach { history.delete(it.transaction.id) }
        val today = ledgerCalendar()
        val entry = ManualEntry(
            fixtureId, EntryKind.EXPENSE, 57_312, "expense-food", today.ledgerDate(), today.minuteOfDay(), note,
        )
        assertTrue(manual.post(entry).ok() is PostResult.Saved)
    }

    @After
    fun cleanFixture() = runBlocking {
        if (::database.isInitialized) {
            try {
                history.delete(fixtureId)
            } finally {
                database.close()
            }
        }
    }

    @Test
    fun findsSavedExpenseByAmountAndNoteThenEditsDeletesAndUndoesIt() {
        val today = ledgerCalendar()
        val headerDate = SimpleDateFormat("EEEE, dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).apply {
            timeZone = today.timeZone
        }.format(today.time)
            // Trang chủ viết hoa từng chữ của thứ ("Thứ Năm") theo Figma.
            .split(" ").joinToString(" ") { word -> word.replaceFirstChar { it.titlecase() } }
        compose.onNodeWithContentDescription("Khôn.").assertIsDisplayed()
        compose.onNodeWithText(headerDate).assertIsDisplayed()
        // Mở Lịch sử bằng menu dưới: khoản mẫu được ghi qua một kết nối Room riêng nên Trang chủ không thấy
        // thay đổi này và ẩn "Xem tất cả" khi sổ trống. Nút đó đã có test riêng ở HomeScreenTest.
        compose.onNodeWithContentDescription("Lịch sử").performClick()
        waitFor("Lịch sử")
        search("5731")
        waitFor("Không tìm thấy khoản nào")
        search("mau ca phe f11")
        waitFor("−57.312đ")
        compose.onNodeWithContentDescription("Tìm ghi chú, số tiền").performImeAction()
        compose.onNodeWithContentDescription("Bộ lọc").performClick()
        tap("Tháng này")
        waitFor("Xem 1 khoản")
        tap("Xem 1 khoản")
        search("57.312 đ")
        waitFor("−57.312đ")
        compose.onNodeWithContentDescription("Tìm ghi chú, số tiền").performImeAction()
        tap("−57.312đ")
        waitFor(note)

        tap("Sửa khoản")
        waitFor("Lưu thay đổi")
        tap("Ngày và ghi chú")
        compose.onNodeWithContentDescription("Ghi chú").performTextReplacement(editedNote)
        tap("Áp dụng")
        tap("Lưu thay đổi")
        waitFor(editedNote)

        tap("Xoá khoản")
        waitFor("Xoá 57.312đ")
        tap("Xoá 57.312đ")
        waitFor("Hoàn tác")
        tap("Hoàn tác")
        waitFor("Lịch sử")
        compose.onNodeWithText("−57.312đ").assertIsDisplayed()

        tap("−57.312đ")
        waitFor("Xoá khoản")
        tap("Xoá khoản")
        waitFor("Xoá 57.312đ")
        tap("Xoá 57.312đ")
        waitFor("Hoàn tác")
        compose.onNodeWithContentDescription("Quay lại").performClick()
        waitFor("Không tìm thấy khoản nào")
    }

    @Test
    fun tappingARecentRowOnHomeOpensThatTransactionsDetail() {
        // Đi vòng qua Lịch sử rồi về Trang chủ để Trang chủ đọc lại sổ sau khi khoản mẫu được ghi.
        compose.onNodeWithContentDescription("Lịch sử").performClick()
        waitFor("Lịch sử")
        compose.onNodeWithContentDescription("Trang chủ").performClick()
        waitFor("−57.312đ")
        tap("−57.312đ")
        waitFor(note)
        waitFor("Sửa khoản")
    }

    private fun search(query: String) =
        compose.onNodeWithContentDescription("Tìm ghi chú, số tiền").performTextReplacement(query)

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun waitFor(text: String) {
        compose.waitUntil(7_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
