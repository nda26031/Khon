package com.khonsaving

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.ui.component.KhonToastTone
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.data.bank.InMemoryPaymentHandoffTracker
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.data.ledger.repository.PendingRepositoryImpl
import com.khonsaving.domain.bank.repository.PaymentHandoff
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.feature.payment.presentation.PaymentReturnContent
import com.khonsaving.feature.payment.presentation.PaymentReturnViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Màn "Bạn đã trả chưa?" nối với kho dữ liệu thật: mỗi lựa chọn đi đúng nơi và đúng thông báo. */
@RunWith(AndroidJUnit4::class)
class PaymentReturnRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: LedgerDatabase
    private lateinit var pending: PendingRepositoryImpl
    private val tracker = InMemoryPaymentHandoffTracker()
    private var finishes = 0
    private var pendingOpens = 0
    private val messages = mutableListOf<Pair<String, KhonToastTone>>()

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
        pending = PendingRepositoryImpl(database) { 1_770_000_000_000L }
        runBlocking { ManualEntryRepositoryImpl(database).seedCategories().ok() }
    }

    @After
    fun close() = database.close()

    private fun savePending(category: String? = "expense-other") = runBlocking {
        pending.save(NewPending("p1", PendingSource.QR, EntryKind.EXPENSE, 80_000, "2026-02-02", 580, category, "CAFE ABC")).ok()
        tracker.begin(PaymentHandoff("p1", "MB", 1_000))
    }

    private fun show() {
        // Tạo ViewModel ngoài composable (đúng quy ước), rồi truyền vào route.
        val model = PaymentReturnViewModel(pending, tracker)
        compose.setContent {
            KhonTheme {
                PaymentReturnContent(
                    finish = { finishes++ },
                    openPending = { pendingOpens++ },
                    showMessage = { text, tone -> messages += text to tone },
                    model = model,
                )
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("80.000đ").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun transactionCount() = runBlocking { HistoryRepositoryImpl(database).records().first().ok().size }

    @Test
    fun confirmingWritesOneTransactionThenTellsYouAndLeavesTheFlow() {
        savePending()
        show()
        compose.onNodeWithText("Đã trả, ghi vào sổ").performClick()
        compose.waitUntil(5_000) { finishes == 1 }
        assertEquals(listOf("Đã ghi 80.000đ vào sổ." to KhonToastTone.Success), messages)
        assertEquals(1, transactionCount())
        assertEquals(0, pendingOpens)
        assertNull(tracker.current.value)
    }

    @Test
    fun laterOpensThePendingListAndWritesNothing() {
        savePending()
        show()
        compose.onNodeWithText("Để sau").performClick()
        compose.waitUntil(5_000) { pendingOpens == 1 }
        assertEquals(0, finishes)
        assertEquals(0, transactionCount())
        assertEquals(1, runBlocking { pending.pending.first().ok().size })
        assertNull(tracker.current.value)
    }

    @Test
    fun cancellingNeedsAConfirmationThenLeavesTheFlowWithoutWriting() {
        savePending()
        show()
        compose.onNodeWithText("Huỷ khoản chờ").performClick()
        compose.onNodeWithText("Huỷ khoản chờ này?").assertExists()
        // Chưa xác nhận thì chưa có gì xảy ra.
        assertEquals(0, finishes)
        compose.onAllNodesWithText("Huỷ khoản chờ").onLast().performClick()
        compose.waitUntil(5_000) { finishes == 1 }
        assertEquals(listOf("Đã huỷ khoản chờ. Báo cáo không thay đổi." to KhonToastTone.Info), messages)
        assertEquals(0, transactionCount())
        assertEquals(0, runBlocking { pending.pending.first().ok().size })
    }

    @Test
    fun anIncompletePendingCannotBeConfirmedAndStaysForLater() {
        savePending(category = null)
        show()
        compose.onNodeWithText("Cần bổ sung hoặc sửa: Danh mục.").assertExists()
        compose.onNodeWithText("Đã trả, ghi vào sổ").performClick()
        compose.waitForIdle()
        assertEquals(0, finishes)
        assertEquals(0, transactionCount())
        compose.onNodeWithText("Để sau").performClick()
        compose.waitUntil(5_000) { pendingOpens == 1 }
        assertEquals(1, runBlocking { pending.pending.first().ok().size })
    }

    @Test
    fun withNothingHandedOverTheScreenJustClosesItself() {
        val model = PaymentReturnViewModel(pending, tracker)
        compose.setContent {
            KhonTheme {
                PaymentReturnContent(
                    finish = { finishes++ },
                    openPending = { pendingOpens++ },
                    showMessage = { text, tone -> messages += text to tone },
                    model = model,
                )
            }
        }
        compose.waitUntil(5_000) { finishes == 1 }
        assertEquals(0, pendingOpens)
        assertEquals(emptyList<Pair<String, KhonToastTone>>(), messages)
    }
}
