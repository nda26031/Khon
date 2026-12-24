package com.khonsaving

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.result.AppResult
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.repository.CategoryRepositoryImpl
import com.khonsaving.data.ledger.repository.HistoryRepositoryImpl
import com.khonsaving.data.ledger.repository.ManualEntryRepositoryImpl
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.repository.CategoryRepository
import com.khonsaving.domain.ledger.repository.CategoryResult
import com.khonsaving.domain.ledger.repository.ManagedCategory
import com.khonsaving.domain.ledger.repository.ManualEntryRepository
import com.khonsaving.domain.ledger.repository.PostResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryRepositoryTest {
    private lateinit var database: LedgerDatabase
    private lateinit var categories: CategoryRepository
    private lateinit var entries: ManualEntryRepository
    private val clock = { 1_770_000_000_000L }

    @Before
    fun open() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
        categories = CategoryRepositoryImpl(database, clock)
        entries = ManualEntryRepositoryImpl(database, clock)
        entries.seedCategories()
    }

    @After
    fun close() = database.close()

    private suspend fun CategoryRepository.addOk(kind: EntryKind, name: String) = add(kind, name).ok()
    private suspend fun CategoryRepository.renameOk(id: String, name: String) = rename(id, name).ok()
    private suspend fun CategoryRepository.hideOk(id: String, hidden: Boolean) = setHidden(id, hidden).ok()
    private suspend fun CategoryRepository.deleteOk(id: String) = delete(id).ok()

    /** Các thao tác trên Room thật không được phép thất bại ở đây, nên lấy thẳng giá trị thành công. */
    private fun <T> AppResult<T>.ok(): T = (this as AppResult.Success).value

    private suspend fun all(): List<ManagedCategory> = categories.categories.first().ok()
    private suspend fun byName(name: String, kind: EntryKind = EntryKind.EXPENSE) =
        all().firstOrNull { it.name == name && it.kind == kind }
    private suspend fun suggested() = entries.categories.first().map { it.id }

    private fun expense(id: String, categoryId: String) =
        ManualEntry(id, EntryKind.EXPENSE, 50_000, categoryId, "2025-01-01", 600, "Mẫu")

    @Test
    fun addsACategoryWithDefaultIconAndColorAndRejectsDuplicatesIncludingHiddenOnes() = runBlocking {
        assertEquals(CategoryResult.Done, categories.addOk(EntryKind.EXPENSE, "  Cà phê  "))
        val added = byName("Cà phê")
        assertNotNull(added)
        assertEquals("grid", added!!.iconKey)
        assertEquals("other", added.colorKey)
        assertFalse(added.hidden)
        assertEquals(0, added.transactionCount)
        assertFalse(added.used)

        // Trùng không phân biệt hoa thường; cùng tên khác loại thì hợp lệ.
        assertEquals(CategoryResult.Duplicate, categories.addOk(EntryKind.EXPENSE, "CÀ PHÊ"))
        assertEquals(CategoryResult.Done, categories.addOk(EntryKind.INCOME, "Cà phê"))
        assertEquals(CategoryResult.InvalidName, categories.addOk(EntryKind.EXPENSE, "   "))
        assertEquals(CategoryResult.InvalidName, categories.addOk(EntryKind.EXPENSE, "x".repeat(31)))

        categories.hideOk(added.id, true)
        assertEquals(CategoryResult.Duplicate, categories.addOk(EntryKind.EXPENSE, "Cà phê"))
    }

    @Test
    fun renameKeepsTransactionsLinkedAndRejectsAnotherCategorysName() = runBlocking {
        assertTrue(entries.post(expense("one", "expense-food")) is PostResult.Saved)

        assertEquals(CategoryResult.Done, categories.renameOk("expense-food", "Ăn ngoài"))
        val renamed = all().first { it.id == "expense-food" }
        assertEquals("Ăn ngoài", renamed.name)
        assertEquals(1, renamed.transactionCount)
        // Khoản đã ghi hiện theo tên mới vì vẫn trỏ về cùng id danh mục.
        val record = HistoryRepositoryImpl(database).records().first().single()
        assertEquals("Ăn ngoài", record.categoryName)

        assertEquals(CategoryResult.Duplicate, categories.renameOk("expense-food", "đi lại"))
        assertEquals(CategoryResult.InvalidName, categories.renameOk("expense-food", ""))
        // Đặt lại đúng tên của chính nó (khác hoa thường) không bị coi là trùng.
        assertEquals(CategoryResult.Done, categories.renameOk("expense-food", "ĂN NGOÀI"))
        assertEquals(CategoryResult.NotFound, categories.renameOk("missing", "Tên mới"))
    }

    @Test
    fun hiddenCategoryLeavesSuggestionsButOldTransactionsKeepItsName() = runBlocking {
        assertTrue(entries.post(expense("one", "expense-food")) is PostResult.Saved)
        assertTrue("expense-food" in suggested())

        assertEquals(CategoryResult.Done, categories.hideOk("expense-food", true))
        assertFalse("expense-food" in suggested())
        assertTrue(all().first { it.id == "expense-food" }.hidden)
        assertEquals("Ăn uống", HistoryRepositoryImpl(database).records().first().single().categoryName)
        // Khoản mới không được ghi vào danh mục đã ẩn.
        assertEquals(PostResult.InvalidCategory, entries.post(expense("two", "expense-food")))

        assertEquals(CategoryResult.Done, categories.hideOk("expense-food", false))
        assertTrue("expense-food" in suggested())
        assertTrue(entries.post(expense("three", "expense-food")) is PostResult.Saved)
    }

    @Test
    fun defaultFallbackCategoryCannotBeHiddenOrDeletedButCanBeRenamed() = runBlocking {
        assertEquals(CategoryResult.Protected, categories.hideOk("expense-other", true))
        assertEquals(CategoryResult.Protected, categories.deleteOk("income-other"))
        assertTrue(all().first { it.id == "expense-other" }.protected)
        assertFalse(all().first { it.id == "expense-food" }.protected)
        assertEquals(CategoryResult.Done, categories.renameOk("expense-other", "Khác"))
        assertFalse(all().first { it.id == "expense-other" }.hidden)
    }

    @Test
    fun onlyCategoriesThatNeverHadAnyTransactionCanBeDeleted() = runBlocking {
        categories.addOk(EntryKind.EXPENSE, "Tạm")
        val unused = byName("Tạm")!!
        assertFalse(unused.used)
        assertEquals(CategoryResult.Done, categories.deleteOk(unused.id))
        assertNull(byName("Tạm"))
        assertEquals(CategoryResult.NotFound, categories.deleteOk(unused.id))

        // Có khoản đang hiển thị: không xoá được.
        assertTrue(entries.post(expense("one", "expense-travel")) is PostResult.Saved)
        assertTrue(all().first { it.id == "expense-travel" }.used)
        assertEquals(CategoryResult.InUse, categories.deleteOk("expense-travel"))
        assertNotNull(all().firstOrNull { it.id == "expense-travel" })

        // Khoản đã xoá mềm vẫn tính là "đã từng có giao dịch": không đếm nhưng cũng không cho xoá.
        entries.undo("one")
        val afterUndo = all().first { it.id == "expense-travel" }
        assertEquals(0, afterUndo.transactionCount)
        assertTrue(afterUndo.used)
        assertEquals(CategoryResult.InUse, categories.deleteOk("expense-travel"))
    }

    @Test
    fun categoryHeldByAnActiveDraftCannotBeDeletedEither() = runBlocking {
        categories.addOk(EntryKind.EXPENSE, "Đang soạn")
        val target = byName("Đang soạn")!!
        entries.keepDraft(expense("draft", target.id), replace = false)

        assertTrue(all().first { it.id == target.id }.used)
        assertEquals(CategoryResult.InUse, categories.deleteOk(target.id))
        assertNotNull(byName("Đang soạn"))
    }

    @Test
    fun managedListIncludesHiddenCategoriesWithCounts() = runBlocking {
        assertTrue(entries.post(expense("one", "expense-food")) is PostResult.Saved)
        assertTrue(entries.post(expense("two", "expense-food").copy(minuteOfDay = 601)) is PostResult.Saved)
        categories.hideOk("expense-food", true)

        val food = all().first { it.id == "expense-food" }
        assertTrue(food.hidden)
        assertEquals(2, food.transactionCount)
        assertEquals(12, all().size)
    }

    @Test
    fun addingBeforeEverOpeningEntryStillCreatesTheDefaultCategories() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val fresh = Room.inMemoryDatabaseBuilder(context, LedgerDatabase::class.java).build()
        try {
            val repository = CategoryRepositoryImpl(fresh, clock)
            assertEquals(CategoryResult.Done, repository.addOk(EntryKind.EXPENSE, "Mẫu F03 đầu tiên"))
            val names = repository.categories.first().ok().map { it.name }
            // 12 danh mục mặc định cộng một danh mục vừa thêm; Ghi khoản mở sau đó cũng không tạo trùng.
            assertEquals(13, names.size)
            assertTrue("Ăn uống" in names && "Chưa phân loại" in names && "Lương" in names)
            ManualEntryRepositoryImpl(fresh, clock).seedCategories()
            assertEquals(13, repository.categories.first().ok().size)
        } finally {
            fresh.close()
        }
    }
}
