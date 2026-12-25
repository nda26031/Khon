package com.khonsaving

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.ManualEntry
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingEdit
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingProblem
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.repository.AddCategoryResult
import com.khonsaving.domain.ledger.repository.EntryCategory
import com.khonsaving.domain.ledger.repository.KeepDraftResult
import com.khonsaving.domain.ledger.repository.ManualEntryRepository
import com.khonsaving.domain.ledger.repository.PendingCancelResult
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
import com.khonsaving.domain.ledger.repository.PendingSaveResult
import com.khonsaving.domain.ledger.repository.PendingUpdateResult
import com.khonsaving.domain.ledger.repository.PostResult
import com.khonsaving.feature.pending.presentation.PendingAmountIssue
import com.khonsaving.feature.pending.presentation.PendingEffect
import com.khonsaving.feature.pending.presentation.PendingFilter
import com.khonsaving.feature.pending.presentation.PendingIntent
import com.khonsaving.feature.pending.presentation.PendingState
import com.khonsaving.feature.pending.presentation.PendingViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PendingViewModelTest {
    private fun item(
        id: String,
        source: PendingSource = PendingSource.QR,
        complete: Boolean = true,
        amount: Long? = 80_000,
    ) = PendingItem(
        id, source, EntryKind.EXPENSE, amount, "2020-01-01", 580,
        if (complete) "expense-other" else null, if (complete) "Chưa phân loại" else null,
        categoryKind = if (complete) EntryKind.EXPENSE else null, title = "CAFE $id",
    )

    private class FakeRepository(initial: List<PendingItem>) : PendingRepository {
        val items = MutableStateFlow<AppResult<List<PendingItem>>>(AppResult.Success(initial))
        var confirms = 0
        var updates = mutableListOf<Pair<String, PendingEdit>>()
        var cancels = 0
        var gate: CompletableDeferred<Unit>? = null
        var confirmResult: AppResult<PendingConfirmResult> = AppResult.Success(PendingConfirmResult.Posted("x"))
        var updateResult: AppResult<PendingUpdateResult> = AppResult.Success(PendingUpdateResult.Updated)
        var cancelResult: AppResult<PendingCancelResult> = AppResult.Success(PendingCancelResult.Cancelled)
        override val pending: Flow<AppResult<List<PendingItem>>> = items.map { it }
        override suspend fun save(item: NewPending): AppResult<PendingSaveResult> = AppResult.Success(PendingSaveResult.AlreadyHandled)
        override suspend fun confirm(id: String): AppResult<PendingConfirmResult> {
            confirms++
            gate?.await()
            return confirmResult
        }
        override suspend fun update(id: String, edit: PendingEdit): AppResult<PendingUpdateResult> {
            updates += id to edit
            gate?.await()
            return updateResult
        }
        override suspend fun cancel(id: String): AppResult<PendingCancelResult> {
            cancels++
            gate?.await()
            return cancelResult
        }
    }

    /**
     * Mô phỏng máy mới: bảng danh mục trống cho tới khi [seedCategories] chạy. Chỉ [categories] và
     * [seedCategories] được dùng; các hàm khác của màn Ghi khoản không liên quan tới hộp khoản chờ.
     */
    private class FakeEntries : ManualEntryRepository {
        val list = listOf(
            EntryCategory("expense-food", EntryKind.EXPENSE, "Ăn uống", "food", "food"),
            EntryCategory("expense-other", EntryKind.EXPENSE, "Chưa phân loại", "grid", "other"),
            EntryCategory("income-other", EntryKind.INCOME, "Thu nhập khác", "grid", "other"),
        )
        private val store = MutableStateFlow<AppResult<List<EntryCategory>>>(AppResult.Success(emptyList()))
        var seeds = 0
        var seedFailure: AppError? = null
        var seedGate: CompletableDeferred<Unit>? = null
        override val categories: Flow<AppResult<List<EntryCategory>>> = store
        override suspend fun seedCategories(): AppResult<Unit> {
            seeds++
            seedGate?.await()
            seedFailure?.let { return AppResult.Failure(it) }
            store.value = AppResult.Success(list)
            return AppResult.Success(Unit)
        }
        override suspend fun currentDraft(kind: EntryKind): AppResult<String?> = AppResult.Success(null)
        override suspend fun loadDraft(id: String): AppResult<ManualEntry?> = AppResult.Success(null)
        override suspend fun keepDraft(entry: ManualEntry, replace: Boolean): AppResult<KeepDraftResult> = AppResult.Success(KeepDraftResult.Kept)
        override suspend fun discardDraft(id: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun addCategory(kind: EntryKind, input: String): AppResult<AddCategoryResult> = AppResult.Success(AddCategoryResult.InvalidName)
        override suspend fun existingResult(id: String): AppResult<PostResult?> = AppResult.Success(null)
        override suspend fun post(entry: ManualEntry): AppResult<PostResult> = AppResult.Success(PostResult.InvalidFields)
        override suspend fun undo(id: String): AppResult<Unit> = AppResult.Success(Unit)
    }

    private fun model(repository: FakeRepository, entries: FakeEntries = FakeEntries()) = PendingViewModel(repository, entries)

    private suspend fun PendingViewModel.await(predicate: (PendingState) -> Boolean): PendingState =
        withTimeout(5_000) { state.first(predicate) }

    private suspend fun PendingViewModel.ready(): PendingViewModel {
        await { !it.loading && it.categories.isNotEmpty() }
        return this
    }

    @Test
    fun listsThePendingItemsAndFiltersBySource() = runBlocking {
        val model = model(FakeRepository(listOf(item("a"), item("b", PendingSource.NOTIFICATION)))).ready()
        assertEquals(2, model.state.value.visible.size)

        model.onIntent(PendingIntent.SelectFilter(PendingFilter.Qr))
        assertEquals(listOf("a"), model.state.value.visible.map { it.id })
        model.onIntent(PendingIntent.SelectFilter(PendingFilter.Notification))
        assertEquals(listOf("b"), model.state.value.visible.map { it.id })
    }

    @Test
    fun aReadFailureShowsAnErrorAndRetryRecovers() = runBlocking {
        val repository = FakeRepository(emptyList())
        repository.items.value = AppResult.Failure(AppError.Storage(RuntimeException("disk")))
        val model = model(repository)
        assertTrue(model.await { !it.loading }.loadError != null)

        repository.items.value = AppResult.Success(listOf(item("a")))
        model.onIntent(PendingIntent.Retry)

        assertEquals(listOf("a"), model.await { !it.loading && it.loadError == null }.items.map { it.id })
    }

    @Test
    fun openingAndDismissingKeepsTheItemPending() = runBlocking {
        val repository = FakeRepository(listOf(item("a")))
        val model = model(repository).ready()

        model.onIntent(PendingIntent.Open("a"))
        assertEquals("a", model.state.value.selected?.id)
        model.onIntent(PendingIntent.Dismiss)

        assertNull(model.state.value.selected)
        assertEquals(0, repository.confirms)
        assertEquals(1, model.state.value.items.size)
    }

    @Test
    fun confirmWhileASaveIsInFlightIsIgnoredSoOnlyOneCommandIsSent() = runBlocking {
        val repository = FakeRepository(listOf(item("a"))).also { it.gate = CompletableDeferred() }
        val model = model(repository).ready()
        model.onIntent(PendingIntent.Open("a"))

        repeat(5) { model.onIntent(PendingIntent.Confirm) }
        model.await { it.busy }
        // Khi đang ghi, mở lại hay đóng bảng cũng bị bỏ qua.
        model.onIntent(PendingIntent.Dismiss)
        assertEquals("a", model.state.value.selectedId)

        repository.gate!!.complete(Unit)
        assertEquals(PendingEffect.Posted(80_000), withTimeout(5_000) { model.effect.first() })
        assertEquals(1, repository.confirms)
        // Sau khi xong, bấm xác nhận nữa không có khoản nào đang mở nên không gửi lệnh.
        model.onIntent(PendingIntent.Confirm)
        assertNull(withTimeoutOrNull(300) { model.effect.first() })
        assertEquals(1, repository.confirms)
        assertEquals(false, model.state.value.busy)
    }

    @Test
    fun theOutcomesBecomeTheRightEffects() = runBlocking {
        val repository = FakeRepository(listOf(item("a")))
        val model = model(repository).ready()

        repository.confirmResult = AppResult.Success(PendingConfirmResult.AlreadyHandled)
        model.onIntent(PendingIntent.Open("a")); model.onIntent(PendingIntent.Confirm)
        assertEquals(PendingEffect.AlreadyHandled, withTimeout(5_000) { model.effect.first() })

        val problems = setOf(PendingProblem.Amount)
        repository.confirmResult = AppResult.Success(PendingConfirmResult.Incomplete(problems))
        model.onIntent(PendingIntent.Open("a")); model.onIntent(PendingIntent.Confirm)
        assertEquals(PendingEffect.Incomplete(problems), withTimeout(5_000) { model.effect.first() })
        // Còn thiếu thì giữ bảng mở để bấm Sửa ngay.
        assertEquals("a", model.state.value.selectedId)

        val failure = AppError.Storage(RuntimeException("disk"))
        repository.confirmResult = AppResult.Failure(failure)
        model.onIntent(PendingIntent.Confirm)
        assertEquals(PendingEffect.Failed(failure), withTimeout(5_000) { model.effect.first() })
    }

    @Test
    fun theSheetClosesWhenTheOpenedItemLeavesTheList() = runBlocking {
        val repository = FakeRepository(listOf(item("a")))
        val model = model(repository).ready()
        model.onIntent(PendingIntent.Open("a"))

        repository.items.value = AppResult.Success(emptyList())

        assertNull(model.await { it.items.isEmpty() }.selectedId)
    }

    @Test
    fun anItemWithAZeroAmountOrAHiddenCategoryIsNotReadyEvenThoughEveryFieldHasAValue() = runBlocking {
        val zero = item("zero", amount = 0)
        val hidden = item("hidden").copy(categoryHidden = true)
        val model = model(FakeRepository(listOf(zero, hidden, item("ok")))).ready()

        assertEquals(setOf(PendingProblem.Amount), model.state.value.problemsOf(zero))
        assertEquals(setOf(PendingProblem.Category), model.state.value.problemsOf(hidden))
        assertTrue(model.state.value.isReady(item("ok")))
    }

    @Test
    fun editingPrefillsSuggestionsAndSavingSendsTheCompleteEditKeepingTheId() = runBlocking {
        val repository = FakeRepository(listOf(item("a", amount = null, complete = false)))
        val model = model(repository).ready()
        model.onIntent(PendingIntent.Open("a"))
        model.onIntent(PendingIntent.StartEdit)

        val edit = model.state.value.editing!!
        assertEquals("a", edit.id)
        // Thiếu danh mục thì gợi ý sẵn "Chưa phân loại"; số tiền để trống.
        assertEquals("expense-other", edit.categoryId)
        assertEquals("", edit.amount)

        // Chưa nhập số tiền thì không gọi kho dữ liệu và báo đúng trường.
        model.onIntent(PendingIntent.SaveEdit)
        assertEquals(setOf(PendingProblem.Amount), model.state.value.editing!!.problems)
        assertTrue(repository.updates.isEmpty())

        model.onIntent(PendingIntent.EditAmount("0080000"))
        assertEquals("80000", model.state.value.editing!!.amount)
        model.onIntent(PendingIntent.EditCategory("expense-food"))
        model.onIntent(PendingIntent.SaveEdit)

        assertEquals(PendingEffect.Updated, withTimeout(5_000) { model.effect.first() })
        assertEquals(
            listOf("a" to PendingEdit(EntryKind.EXPENSE, 80_000, "2020-01-01", 580, "expense-food", "CAFE a")),
            repository.updates,
        )
        // Sửa xong quay lại bảng xem của đúng khoản đó.
        assertNull(model.state.value.editing)
        assertEquals("a", model.state.value.selectedId)
    }

    @Test
    fun changingTheKindMovesTheCategoryToTheDefaultOfTheNewKind() = runBlocking {
        val model = model(FakeRepository(listOf(item("a")))).ready()
        model.onIntent(PendingIntent.Open("a"))
        model.onIntent(PendingIntent.StartEdit)
        model.onIntent(PendingIntent.EditCategory("expense-food"))

        model.onIntent(PendingIntent.EditKind(EntryKind.INCOME))

        assertEquals(EntryKind.INCOME, model.state.value.editing!!.kind)
        assertEquals("income-other", model.state.value.editing!!.categoryId)
    }

    @Test
    fun aRejectedEditShowsTheProblemsAndKeepsTheEditorOpen() = runBlocking {
        val repository = FakeRepository(listOf(item("a")))
        repository.updateResult = AppResult.Success(PendingUpdateResult.Invalid(setOf(PendingProblem.Time)))
        val model = model(repository).ready()
        model.onIntent(PendingIntent.Open("a"))
        model.onIntent(PendingIntent.StartEdit)

        model.onIntent(PendingIntent.SaveEdit)

        assertEquals(setOf(PendingProblem.Time), model.await { it.editing?.problems?.isNotEmpty() == true && !it.busy }.editing!!.problems)
    }

    @Test
    fun cancelAsksForConfirmationThenCancelsOnceAndClosesEverything() = runBlocking {
        val repository = FakeRepository(listOf(item("a"))).also { it.gate = CompletableDeferred() }
        val model = model(repository).ready()
        model.onIntent(PendingIntent.Open("a"))

        model.onIntent(PendingIntent.AskCancel)
        assertEquals("a", model.state.value.confirmCancelId)
        // Giữ lại thì không huỷ gì.
        model.onIntent(PendingIntent.DismissCancel)
        assertNull(model.state.value.confirmCancelId)
        assertEquals(0, repository.cancels)

        model.onIntent(PendingIntent.AskCancel)
        repeat(4) { model.onIntent(PendingIntent.ConfirmCancel) }
        model.await { it.busy }
        repository.gate!!.complete(Unit)

        assertEquals(PendingEffect.Cancelled, withTimeout(5_000) { model.effect.first() })
        assertEquals(1, repository.cancels)
        assertNull(model.state.value.selectedId)
        assertNull(model.state.value.confirmCancelId)
    }

    private suspend fun PendingViewModel.openEditor(): PendingViewModel {
        onIntent(PendingIntent.Open("a"))
        onIntent(PendingIntent.StartEdit)
        return this
    }

    @Test
    fun pastingThirteenDigitsIsNotTruncatedAndBlocksSavingUntilFixed() = runBlocking {
        val repository = FakeRepository(listOf(item("a", amount = null, complete = false)))
        val model = model(repository).ready().openEditor()

        // 1.000.000.000.000đ (13 chữ số): không được cắt về 100.000.000.000đ rồi lưu như một số hợp lệ.
        model.onIntent(PendingIntent.EditAmount("1000000000000"))
        assertEquals("1000000000000", model.state.value.editing!!.amount)
        assertEquals(PendingAmountIssue.TooLarge, model.state.value.editing!!.amountIssue)

        model.onIntent(PendingIntent.SaveEdit)
        assertTrue(repository.updates.isEmpty())
        assertEquals(setOf(PendingProblem.Amount), model.state.value.editing!!.problems)
        assertEquals(PendingAmountIssue.TooLarge, model.state.value.editing!!.amountIssue)

        // Sửa về số hợp lệ thì lỗi biến mất và lưu được.
        model.onIntent(PendingIntent.EditAmount("80000"))
        assertNull(model.state.value.editing!!.amountIssue)
        model.onIntent(PendingIntent.SaveEdit)
        assertEquals(PendingEffect.Updated, withTimeout(5_000) { model.effect.first() })
        assertEquals(80_000L, repository.updates.single().second.amountVnd)
    }

    @Test
    fun aNegativeAmountIsReportedInsteadOfBeingTurnedIntoAPositiveOne() = runBlocking {
        val repository = FakeRepository(listOf(item("a", amount = null, complete = false)))
        val model = model(repository).ready().openEditor()

        model.onIntent(PendingIntent.EditAmount("-5000"))
        // Ô nhập giữ đúng chữ đã gõ, không âm thầm bỏ dấu trừ.
        assertEquals("-5000", model.state.value.editing!!.amount)
        assertEquals(PendingAmountIssue.Negative, model.state.value.editing!!.amountIssue)

        model.onIntent(PendingIntent.SaveEdit)
        assertTrue(repository.updates.isEmpty())
        assertEquals(PendingAmountIssue.Negative, model.state.value.editing!!.amountIssue)
    }

    @Test
    fun theLargestValidAmountIsAcceptedAndOneMoreIsRejected() = runBlocking {
        val repository = FakeRepository(listOf(item("a", amount = null, complete = false)))
        val model = model(repository).ready().openEditor()

        model.onIntent(PendingIntent.EditAmount("999999999999"))
        assertNull(model.state.value.editing!!.amountIssue)
        model.onIntent(PendingIntent.EditAmount("1000000000000"))
        assertEquals(PendingAmountIssue.TooLarge, model.state.value.editing!!.amountIssue)
        // Số quá dài vẫn được báo là quá lớn, không tràn Long.
        model.onIntent(PendingIntent.EditAmount("9".repeat(40)))
        assertEquals(PendingAmountIssue.TooLarge, model.state.value.editing!!.amountIssue)

        model.onIntent(PendingIntent.EditAmount("999999999999"))
        model.onIntent(PendingIntent.SaveEdit)
        assertEquals(PendingEffect.Updated, withTimeout(5_000) { model.effect.first() })
        assertEquals(999_999_999_999L, repository.updates.single().second.amountVnd)
    }

    @Test
    fun defaultCategoriesAreCreatedBeforeTheyAreReadOnAFreshInstall() = runBlocking {
        val entries = FakeEntries()
        val model = model(FakeRepository(listOf(item("a", amount = null, complete = false))), entries).ready()

        // Bảng danh mục ban đầu trống; màn Khoản chờ tự tạo danh mục mặc định nên bảng sửa có mục để chọn.
        assertEquals(1, entries.seeds)
        assertEquals(entries.list, model.state.value.categories)
        model.onIntent(PendingIntent.Open("a"))
        model.onIntent(PendingIntent.StartEdit)
        assertEquals("expense-other", model.state.value.editing!!.categoryId)
    }

    @Test
    fun aCategoryFailureShowsAnErrorAndRetryRecovers() = runBlocking {
        val entries = FakeEntries().also { it.seedFailure = AppError.Storage(RuntimeException("disk")) }
        val model = model(FakeRepository(listOf(item("a", amount = null, complete = false))), entries)
        model.await { it.categoriesError != null }
        assertTrue(model.state.value.categories.isEmpty())

        entries.seedFailure = null
        model.onIntent(PendingIntent.RetryCategories)

        val recovered = model.await { it.categories.isNotEmpty() }
        assertNull(recovered.categoriesError)
        assertEquals(2, entries.seeds)
    }

    @Test
    fun categoriesArrivingAfterTheEditorOpensPreselectTheDefault() = runBlocking {
        val entries = FakeEntries().also { it.seedGate = CompletableDeferred() }
        val model = model(FakeRepository(listOf(item("a", amount = null, complete = false))), entries)
        model.await { !it.loading }
        model.openEditor()
        assertNull(model.state.value.editing!!.categoryId)

        entries.seedGate!!.complete(Unit)

        assertEquals("expense-other", model.await { it.editing?.categoryId != null }.editing!!.categoryId)
    }
}
