package com.khonsaving

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.ledger.model.EntryKind
import com.khonsaving.domain.ledger.model.NewPending
import com.khonsaving.domain.ledger.model.PendingItem
import com.khonsaving.domain.ledger.model.PendingSource
import com.khonsaving.domain.ledger.repository.PendingConfirmResult
import com.khonsaving.domain.ledger.repository.PendingRepository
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
    private fun item(id: String, source: PendingSource = PendingSource.QR, complete: Boolean = true) = PendingItem(
        id, source, EntryKind.EXPENSE, 80_000, "2026-02-02", 580,
        if (complete) "expense-other" else null, if (complete) "Chưa phân loại" else null, "CAFE $id",
    )

    private class FakeRepository(initial: List<PendingItem>) : PendingRepository {
        val items = MutableStateFlow<AppResult<List<PendingItem>>>(AppResult.Success(initial))
        var confirms = 0
        var gate: CompletableDeferred<Unit>? = null
        var confirmResult: AppResult<PendingConfirmResult> = AppResult.Success(PendingConfirmResult.Posted("x"))
        override val pending: Flow<AppResult<List<PendingItem>>> = items.map { it }
        override suspend fun save(item: NewPending): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun confirm(id: String): AppResult<PendingConfirmResult> {
            confirms++
            gate?.await()
            return confirmResult
        }
    }

    private suspend fun PendingViewModel.await(predicate: (PendingState) -> Boolean): PendingState =
        withTimeout(5_000) { state.first(predicate) }

    @Test
    fun listsThePendingItemsAndFiltersBySource() = runBlocking {
        val model = PendingViewModel(FakeRepository(listOf(item("a"), item("b", PendingSource.NOTIFICATION))))
        val loaded = model.await { !it.loading }
        assertEquals(2, loaded.visible.size)

        model.onIntent(PendingIntent.SelectFilter(PendingFilter.Qr))
        assertEquals(listOf("a"), model.state.value.visible.map { it.id })
        model.onIntent(PendingIntent.SelectFilter(PendingFilter.Notification))
        assertEquals(listOf("b"), model.state.value.visible.map { it.id })
    }

    @Test
    fun aReadFailureShowsAnErrorAndRetryRecovers() = runBlocking {
        val repository = FakeRepository(emptyList())
        repository.items.value = AppResult.Failure(AppError.Storage(RuntimeException("disk")))
        val model = PendingViewModel(repository)
        assertTrue(model.await { !it.loading }.loadError != null)

        repository.items.value = AppResult.Success(listOf(item("a")))
        model.onIntent(PendingIntent.Retry)

        assertEquals(listOf("a"), model.await { !it.loading && it.loadError == null }.items.map { it.id })
    }

    @Test
    fun openingAndDismissingKeepsTheItemPending() = runBlocking {
        val repository = FakeRepository(listOf(item("a")))
        val model = PendingViewModel(repository)
        model.await { !it.loading }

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
        val model = PendingViewModel(repository)
        model.await { !it.loading }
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
        val model = PendingViewModel(repository)
        model.await { !it.loading }

        repository.confirmResult = AppResult.Success(PendingConfirmResult.AlreadyHandled)
        model.onIntent(PendingIntent.Open("a")); model.onIntent(PendingIntent.Confirm)
        assertEquals(PendingEffect.AlreadyHandled, withTimeout(5_000) { model.effect.first() })

        repository.confirmResult = AppResult.Success(PendingConfirmResult.Incomplete)
        model.onIntent(PendingIntent.Open("a")); model.onIntent(PendingIntent.Confirm)
        assertEquals(PendingEffect.Incomplete, withTimeout(5_000) { model.effect.first() })

        val failure = AppError.Storage(RuntimeException("disk"))
        repository.confirmResult = AppResult.Failure(failure)
        model.onIntent(PendingIntent.Open("a")); model.onIntent(PendingIntent.Confirm)
        assertEquals(PendingEffect.Failed(failure), withTimeout(5_000) { model.effect.first() })
    }

    @Test
    fun theSheetClosesWhenTheOpenedItemLeavesTheList() = runBlocking {
        val repository = FakeRepository(listOf(item("a")))
        val model = PendingViewModel(repository)
        model.await { !it.loading }
        model.onIntent(PendingIntent.Open("a"))

        repository.items.value = AppResult.Success(emptyList())

        assertNull(model.await { it.items.isEmpty() }.selectedId)
    }
}
