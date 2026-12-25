package com.khonsaving

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.LedgerRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.repository.AddCategoryResult
import com.khonsaving.domain.ledger.repository.KeepDraftResult
import com.khonsaving.domain.ledger.repository.LedgerRepository
import com.khonsaving.domain.ledger.repository.ManualEntryRepository
import com.khonsaving.domain.ledger.repository.PostResult
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LedgerRepositoryTest {
    private lateinit var database: LedgerDatabase
    private lateinit var ledger: LedgerRepository
    private lateinit var entryRepository: ManualEntryRepository

    @Before
    fun open() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
        ledger = LedgerRepositoryImpl(database)
        entryRepository = ManualEntryRepositoryImpl(database) { 1_770_000_000_000L }
    }

    @After
    fun close() = database.close()

    @Test
    fun concurrentSaveCreatesOneRowAndUndoCannotBeReposted() = runBlocking {
        entryRepository.seedCategories()
        entryRepository.seedCategories()
        val first = expense("one")
        entryRepository.keepDraft(first, replace = false)
        val results = List(2) { async { entryRepository.post(first) } }.awaitAll()
        assertTrue(results.all { it.ok() is PostResult.Saved })
        assertEquals(listOf("one"), ledger.recent(10).first().ok().map { it.transaction.id })
        assertEquals(null, entryRepository.currentDraft(EntryKind.EXPENSE).ok())

        val second = first.copy(id = "two", date = "2025-01-02", minuteOfDay = 0)
        assertTrue(entryRepository.post(second).ok() is PostResult.Saved)
        assertEquals(listOf("one"), ledger.postedBetween("2025-01-01", "2025-01-02").first().ok().map { it.id })
        entryRepository.undo(first.id)
        entryRepository.undo(first.id)
        assertEquals(PostResult.AlreadyUndone, entryRepository.post(first).ok())
        assertEquals(listOf("two"), ledger.recent(10).first().ok().map { it.transaction.id })
    }

    @Test
    fun keepingAnotherDraftRequiresExplicitReplacementAndNoDraftCountsInTheLedger() = runBlocking {
        entryRepository.seedCategories()
        val oldExpense = expense("old")
        val newExpense = expense("new")
        val income = expense("income").copy(kind = EntryKind.INCOME, categoryId = "income-other")
        assertEquals(KeepDraftResult.Kept, entryRepository.keepDraft(oldExpense, replace = false).ok())
        assertEquals(KeepDraftResult.Kept, entryRepository.keepDraft(income, replace = false).ok())
        assertEquals(KeepDraftResult.Occupied, entryRepository.keepDraft(newExpense, replace = false).ok())
        assertEquals(oldExpense, entryRepository.loadDraft(oldExpense.id).ok())
        assertTrue(ledger.recent(10).first().ok().isEmpty())
        assertEquals(KeepDraftResult.Kept, entryRepository.keepDraft(newExpense, replace = true).ok())
        assertEquals(newExpense.id, entryRepository.currentDraft(EntryKind.EXPENSE).ok())
        assertEquals(income.id, entryRepository.currentDraft(EntryKind.INCOME).ok())
        assertEquals(PostResult.Discarded, entryRepository.post(oldExpense).ok())

        entryRepository.discardDraft(newExpense.id)
        assertEquals(PostResult.Discarded, entryRepository.post(newExpense).ok())
        assertEquals(PostResult.InvalidCategory, entryRepository.post(expense("wrong-category").copy(categoryId = "income-other")).ok())
        assertTrue(ledger.recent(10).first().ok().isEmpty())
    }

    @Test
    fun undoWithAStaleDeletionTokenIsRejectedInsteadOfReportingSuccess() = runBlocking {
        entryRepository.seedCategories()
        entryRepository.post(expense("gone")).ok()
        val history = HistoryRepositoryImpl(database) { 1_770_000_000_000L }

        val token = requireNotNull(history.delete("gone").ok())
        assertTrue(history.undoDelete("gone", token).ok())
        // Khoản đã được khôi phục; dùng lại mã cũ không còn khôi phục được gì nên phải báo `false`.
        assertEquals(false, history.undoDelete("gone", token).ok())
        // Xoá lần nữa tạo mã mới; mã cũ vẫn bị từ chối, mã mới thì dùng được.
        val second = requireNotNull(history.delete("gone").ok())
        assertEquals(false, history.undoDelete("gone", token).ok())
        assertTrue(history.undoDelete("gone", second).ok())
    }

    @Test
    fun addingACategoryDistinguishesAnInvalidNameFromADuplicate() = runBlocking {
        entryRepository.seedCategories()
        assertEquals(AddCategoryResult.InvalidName, entryRepository.addCategory(EntryKind.EXPENSE, "   ").ok())
        assertEquals(AddCategoryResult.InvalidName, entryRepository.addCategory(EntryKind.EXPENSE, "a".repeat(31)).ok())
        val added = entryRepository.addCategory(EntryKind.EXPENSE, "Thú cưng").ok()
        assertTrue(added is AddCategoryResult.Added)
        assertEquals(AddCategoryResult.Duplicate, entryRepository.addCategory(EntryKind.EXPENSE, "thú cưng").ok())
        // Cùng tên ở loại Thu là danh mục khác nên thêm được.
        assertTrue(entryRepository.addCategory(EntryKind.INCOME, "Thú cưng").ok() is AddCategoryResult.Added)
    }

    private fun expense(id: String) =
        ManualEntry(id, EntryKind.EXPENSE, 50_000, "expense-food", "2025-01-01", 1439, "Mẫu")
}
