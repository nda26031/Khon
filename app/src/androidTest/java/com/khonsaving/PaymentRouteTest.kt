package com.khonsaving

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.data.ledger.repository.PendingRepositoryImpl
import com.khonsaving.data.bank.InMemoryPaymentHandoffTracker
import com.khonsaving.data.qr.InMemoryQrPaymentSession
import com.khonsaving.domain.bank.model.PaymentAppSettings
import com.khonsaving.domain.bank.model.PaymentSelection
import com.khonsaving.domain.bank.repository.PaymentAppRepository
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.qr.model.QrParseResult
import com.khonsaving.domain.qr.usecase.VietQrParser
import com.khonsaving.feature.payment.presentation.PaymentRoute
import com.khonsaving.feature.payment.presentation.PaymentViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F08: Route chuyển kết quả của ViewModel thành điều hướng và thông báo, và nói thật rằng chưa mở app ngân hàng. */
@RunWith(AndroidJUnit4::class)
class PaymentRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: LedgerDatabase
    private lateinit var pending: PendingRepositoryImpl
    private val session = InMemoryQrPaymentSession()
    private val launcher = FakeLauncher()
    private val clipboard = FakeClipboard()
    private val tracker = InMemoryPaymentHandoffTracker()
    private val closes = mutableListOf<Unit>()
    private val pendingOpens = mutableListOf<Unit>()
    private val messages = mutableListOf<String>()

    private val apps = object : PaymentAppRepository {
        override fun observe() = flowOf(
            AppResult.Success(PaymentAppSettings(selection = PaymentSelection(setOf("MB"), "MB"))),
        )
        override suspend fun save(settings: PaymentAppSettings): AppResult<Unit> = AppResult.Success(Unit)
    }

    @Before
    fun open() {
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
        pending = PendingRepositoryImpl(database)
    }

    @After
    fun close() = database.close()

    private fun show(id: String?): String {
        val payment = (VietQrParser.parse(VietQrTestCodes.payload(amount = "80000")) as QrParseResult.Valid).payment
        val sessionId = id ?: session.open(payment)
        val model = PaymentViewModel(
            SavedStateHandle(mapOf("id" to sessionId)), session, ManualEntryRepositoryImpl(database), pending, apps, launcher, clipboard, tracker,
        )
        compose.setContent {
            KhonTheme {
                PaymentRoute(
                    close = { closes += Unit },
                    openPending = { pendingOpens += Unit },
                    showMessage = { text, _ -> messages += text },
                    viewModel = model,
                )
            }
        }
        return sessionId
    }

    @Test
    fun transferSavesThenOffersTheHandoffAndOnlyLeavesWhenTheUserIsDone() {
        show(null)
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Chuyển khoản") > 0 }
        compose.onNodeWithText("Chuyển khoản").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Sao chép để dán") > 0 }
        // Bảng bàn giao hiện ra, chưa rời màn và khoản chờ đã nằm trong sổ chờ.
        assertTrue(pendingOpens.isEmpty())
        assertEquals(1, runBlocking { (pending.pending.first() as AppResult.Success).value.size })

        compose.onNodeWithText("Mở MB Bank và điền sẵn").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Xem khoản chờ") > 0 }
        // MB là app điền sẵn nên đi qua liên kết VietQR, không qua intent mở app.
        assertEquals(1, launcher.openedLinks.size)
        compose.onNodeWithText("Xem khoản chờ").performClick()
        compose.waitUntil(5_000) { pendingOpens.isNotEmpty() }
        assertEquals(listOf("Đã lưu vào khoản chờ."), messages)
    }

    @Test
    fun anAppThatIsNotInstalledShowsTheProblemAndKeepsTheUserInTheHandoff() {
        launcher.openResult = AppResult.Success(com.khonsaving.domain.bank.repository.LaunchResult.NotInstalled)
        show(null)
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Chuyển khoản") > 0 }
        compose.onNodeWithText("Chuyển khoản").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Mở MB Bank và điền sẵn") > 0 }
        compose.onNodeWithText("Mở MB Bank và điền sẵn").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Chọn app khác") > 0 }
        compose.onNodeWithText("MB Bank chưa được cài trên máy này", substring = true).assertExists()
        assertTrue(pendingOpens.isEmpty())
        assertEquals(1, runBlocking { (pending.pending.first() as AppResult.Success).value.size })
    }

    @Test
    fun laterSaysTheItemIsInThePendingList() {
        show(null)
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("MB ▾") > 0 }
        compose.onNodeWithText("MB ▾").performClick()
        compose.onNodeWithText("Để sau, giữ khoản chờ").performClick()
        compose.waitUntil(5_000) { pendingOpens.isNotEmpty() }
        assertEquals(listOf("Đã lưu vào khoản chờ."), messages)
    }

    @Test
    fun aCodeAlreadyWaitingSaysSoWhenLater() {
        val id = session.open((VietQrParser.parse(VietQrTestCodes.payload()) as QrParseResult.Valid).payment)
        runBlocking { pending.save(NewPending(id, PendingSource.QR, EntryKind.EXPENSE, 80_000, "2026-12-25", 600, null, "x")) }
        show(id)
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("MB ▾") > 0 }
        compose.onNodeWithText("MB ▾").performClick()
        compose.onNodeWithText("Để sau, giữ khoản chờ").performClick()
        compose.waitUntil(5_000) { pendingOpens.isNotEmpty() }
        assertEquals(listOf("Mã này đã có trong khoản chờ."), messages)
    }

    @Test
    fun aCodeWaitingWithAnotherAmountAsksFirstAndKeepingTheOldOneThenFinishes() {
        val id = session.open((VietQrParser.parse(VietQrTestCodes.payload()) as QrParseResult.Valid).payment)
        runBlocking { pending.save(NewPending(id, PendingSource.QR, EntryKind.EXPENSE, 10_000, "2026-12-25", 600, null, "x")) }
        show(id)
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("MB ▾") > 0 }
        compose.onNodeWithText("MB ▾").performClick()
        compose.onNodeWithText("Để sau, giữ khoản chờ").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithTextCount("Khoản chờ đã thay đổi") > 0 }
        // Chưa rời màn khi người dùng chưa chọn.
        assertTrue(pendingOpens.isEmpty())
        compose.onNodeWithText("Giữ khoản cũ").performClick()
        compose.waitUntil(5_000) { pendingOpens.isNotEmpty() }
        assertEquals(10_000L, runBlocking { (pending.pending.first() as AppResult.Success).value.single().amountVnd })
    }

    @Test
    fun aLostSessionClosesTheScreenWithANotice() {
        show("khong-co-phien")
        compose.waitUntil(5_000) { closes.isNotEmpty() }
        assertEquals(listOf("Phiên thanh toán đã hết. Hãy quét lại mã."), messages)
        assertTrue(pendingOpens.isEmpty())
    }

    private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithTextCount(text: String): Int =
        onAllNodesWithText(text).fetchSemanticsNodes().size
}
