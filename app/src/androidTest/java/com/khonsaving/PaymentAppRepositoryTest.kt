package com.khonsaving

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.bank.repository.PaymentAppRepositoryImpl
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentAppSettings
import com.khonsaving.domain.bank.model.PaymentSelection
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaymentAppRepositoryTest {
    private lateinit var database: LedgerDatabase
    private lateinit var repository: PaymentAppRepositoryImpl

    @Before
    fun open() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
        repository = PaymentAppRepositoryImpl(database) { 1_770_000_000_000L }
    }

    @After
    fun close() = database.close()

    private suspend fun read() = repository.observe().first().ok()

    private suspend fun save(settings: PaymentAppSettings) = repository.save(settings).ok()

    @Test
    fun startsWithNothingEnabledAndNoDefault() = runBlocking {
        val settings = read()

        assertTrue(settings.customApps.isEmpty())
        assertTrue(settings.selection.enabled.isEmpty())
        assertNull(settings.selection.defaultId)
    }

    @Test
    fun savedSelectionIsReadBackWithItsDefault() = runBlocking {
        save(PaymentAppSettings(selection = PaymentSelection(setOf("MB", "BIDV"), "BIDV")))

        val selection = read().selection
        assertEquals(setOf("MB", "BIDV"), selection.enabled)
        assertEquals("BIDV", selection.defaultId)
    }

    @Test
    fun savingReplacesThePreviousSelection() = runBlocking {
        save(PaymentAppSettings(selection = PaymentSelection(setOf("MB"), "MB")))
        save(PaymentAppSettings(selection = PaymentSelection(setOf("VCB"), "VCB")))

        val selection = read().selection
        assertEquals(setOf("VCB"), selection.enabled)
        assertEquals("VCB", selection.defaultId)
        assertEquals(1, database.paymentAppDao().observeAll().first().size)
    }

    @Test
    fun aMissingOrDisabledDefaultIsRepairedOnSave() = runBlocking {
        save(PaymentAppSettings(selection = PaymentSelection(setOf("VCB", "MB"), "ACB")))
        assertEquals("MB", read().selection.defaultId)

        save(PaymentAppSettings(selection = PaymentSelection(setOf("VCB", "MB"), null)))
        assertEquals("MB", read().selection.defaultId)
    }

    @Test
    fun unknownIdsAreNotStored() = runBlocking {
        save(PaymentAppSettings(selection = PaymentSelection(setOf("MB", "KHONG-CO"), "KHONG-CO")))

        val selection = read().selection
        assertEquals(setOf("MB"), selection.enabled)
        assertEquals("MB", selection.defaultId)
    }

    @Test
    fun appsAddedFromTheDeviceRoundTripIncludingDisabledOnes() = runBlocking {
        val pay = PaymentApp.custom("com.example.pay", "Ví Mẫu")
        val spare = PaymentApp.custom("com.example.spare", "Ví Dự Phòng")
        save(
            PaymentAppSettings(
                customApps = listOf(pay, spare),
                selection = PaymentSelection(setOf(pay.id, "MB"), pay.id),
            ),
        )

        val settings = read()
        assertEquals(listOf(pay.id, spare.id), settings.customApps.map { it.id })
        assertEquals("Ví Mẫu", settings.customApps[0].label)
        assertEquals("com.example.spare", settings.customApps[1].packageName)
        assertEquals(setOf(pay.id, "MB"), settings.selection.enabled)
        assertEquals(pay.id, settings.selection.defaultId)
        assertFalse(spare.id in settings.selection.enabled)
    }

    @Test
    fun clearingTheSelectionKeepsTheAppsAddedFromTheDevice() = runBlocking {
        val pay = PaymentApp.custom("com.example.pay", "Ví Mẫu")
        save(PaymentAppSettings(listOf(pay), PaymentSelection(setOf(pay.id, "MB"), "MB")))
        save(PaymentAppSettings(listOf(pay), PaymentSelection()))

        val settings = read()
        assertEquals(listOf(pay.id), settings.customApps.map { it.id })
        assertTrue(settings.selection.enabled.isEmpty())
        assertNull(settings.selection.defaultId)
    }

    @Test
    fun observingEmitsAgainAfterASave() = runBlocking {
        val emissions = mutableListOf<PaymentAppSettings>()
        val job = launch { repository.observe().take(2).collect { emissions += it.ok() } }

        // Phát đầu tiên là sổ trống; chờ nó xong rồi mới lưu để thứ tự không đổi.
        withTimeout(5_000) { while (emissions.isEmpty()) kotlinx.coroutines.delay(20) }
        save(PaymentAppSettings(selection = PaymentSelection(setOf("MB"), "MB")))
        withTimeout(5_000) { job.join() }

        assertTrue(emissions[0].selection.enabled.isEmpty())
        assertEquals("MB", emissions[1].selection.defaultId)
    }

    @Test
    fun theTableStoresNoBalanceOrAccountNumber() {
        val columns = mutableListOf<String>()
        database.openHelper.readableDatabase.query("PRAGMA table_info(selected_payment_apps)").use { cursor ->
            while (cursor.moveToNext()) columns += cursor.getString(cursor.getColumnIndexOrThrow("name"))
        }

        assertTrue(columns.isNotEmpty())
        assertTrue(columns.none { it.contains("balance", true) || it.contains("account", true) || it.contains("iban", true) })
    }
}
