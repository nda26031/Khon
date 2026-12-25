package com.khonsaving

import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.result.AppResult
import com.khonsaving.data.bank.repository.PaymentAppRepositoryImpl
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.CategoryRepositoryImpl
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.LedgerRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.data.ledger.repository.ReportRepositoryImpl
import com.khonsaving.domain.bank.model.PaymentAppSettings
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Khi Room hỏng, mọi repository phải trả `Failure(Storage)` chứ không ném ngoại lệ lên ViewModel. */
@RunWith(AndroidJUnit4::class)
class RepositoryFailureTest {
    private lateinit var database: LedgerDatabase
    private val entry = ManualEntry("failing", EntryKind.EXPENSE, 50_000, "expense-food", "2025-01-01", 600, "Mẫu")

    /** Mô phỏng ổ lưu trữ hỏng (đầy bộ nhớ, tệp lỗi): mọi lần mở cơ sở dữ liệu đều ném lỗi SQLite. */
    private class BrokenOpenHelper : SupportSQLiteOpenHelper {
        override val databaseName: String? = null
        override fun setWriteAheadLoggingEnabled(enabled: Boolean) = Unit
        override val writableDatabase: SupportSQLiteDatabase get() = throw SQLiteException("disk I/O error")
        override val readableDatabase: SupportSQLiteDatabase get() = throw SQLiteException("disk I/O error")
        override fun close() = Unit
    }

    @Before
    fun openABrokenDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java)
            .openHelperFactory { BrokenOpenHelper() }
            .build()
    }

    @After
    fun close() = database.close()

    @Test
    fun manualEntrySuspendCallsReturnFailure() = runBlocking {
        val repository = ManualEntryRepositoryImpl(database)
        assertTrue(repository.seedCategories() is AppResult.Failure)
        assertTrue(repository.currentDraft(EntryKind.EXPENSE) is AppResult.Failure)
        assertTrue(repository.loadDraft("x") is AppResult.Failure)
        assertTrue(repository.keepDraft(entry, replace = false) is AppResult.Failure)
        assertTrue(repository.discardDraft("x") is AppResult.Failure)
        assertTrue(repository.addCategory(EntryKind.EXPENSE, "Mới") is AppResult.Failure)
        assertTrue(repository.existingResult("x") is AppResult.Failure)
        assertTrue(repository.post(entry) is AppResult.Failure)
        assertTrue(repository.undo("x") is AppResult.Failure)
    }

    @Test
    fun historyCallsReturnFailure() = runBlocking {
        val repository = HistoryRepositoryImpl(database)
        assertTrue(repository.update(entry, 1L) is AppResult.Failure)
        assertTrue(repository.delete("x") is AppResult.Failure)
        assertTrue(repository.undoDelete("x", 1L) is AppResult.Failure)
    }

    @Test
    fun categoryCallsReturnFailure() = runBlocking {
        val repository = CategoryRepositoryImpl(database)
        assertTrue(repository.add(EntryKind.EXPENSE, "Mới") is AppResult.Failure)
        assertTrue(repository.rename("expense-food", "Ăn ngoài") is AppResult.Failure)
        assertTrue(repository.setHidden("expense-food", true) is AppResult.Failure)
        assertTrue(repository.delete("expense-food") is AppResult.Failure)
    }

    @Test
    fun paymentAppCallsReturnFailure() = runBlocking {
        val repository = PaymentAppRepositoryImpl(database)
        assertTrue(repository.save(PaymentAppSettings()) is AppResult.Failure)
    }

    @Test
    fun observedFlowsEmitAFailureInsteadOfThrowing() = runBlocking {
        assertTrue(HistoryRepositoryImpl(database).records().first() is AppResult.Failure)
        assertTrue(HistoryRepositoryImpl(database).categories().first() is AppResult.Failure)
        assertTrue(HistoryRepositoryImpl(database).record("x").first() is AppResult.Failure)
        assertTrue(LedgerRepositoryImpl(database).recent(4).first() is AppResult.Failure)
        assertTrue(LedgerRepositoryImpl(database).postedBetween("2025-01-01", "2025-02-01").first() is AppResult.Failure)
        assertTrue(ReportRepositoryImpl(database).records("2025-01-01", "2025-02-01").first() is AppResult.Failure)
        assertTrue(ManualEntryRepositoryImpl(database).categories.first() is AppResult.Failure)
        assertTrue(CategoryRepositoryImpl(database).categories.first() is AppResult.Failure)
        assertTrue(PaymentAppRepositoryImpl(database).observe().first() is AppResult.Failure)
    }
}
