package com.khonsaving.core.presentation.mvi

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MviViewModelTest {
    @Test
    fun reducesStateAndDeliversBufferedEffectOnce() = runBlocking {
        val model = TestViewModel()
        model.onIntent(3)
        model.publish("closed")

        assertEquals(3, model.state.value)
        assertEquals("closed", model.effect.first())
        assertNull(withTimeoutOrNull(30) { model.effect.first() })
    }

    @Test
    fun loadingStaysActiveUntilAllWorkCompletesOrIsCancelled() = runBlocking {
        val model = TestViewModel()
        val firstStarted = CompletableDeferred<Unit>()
        val secondStarted = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val first = launch {
            model.track {
                firstStarted.complete(Unit)
                release.await()
            }
        }
        val second = launch {
            model.track {
                secondStarted.complete(Unit)
                release.await()
            }
        }
        firstStarted.await()
        secondStarted.await()
        assertTrue(model.isLoading.value)

        first.cancelAndJoin()
        assertTrue(model.isLoading.value)
        release.complete(Unit)
        second.join()
        assertFalse(model.isLoading.value)
    }

    private class TestViewModel : MviViewModel<Int, Int, String>(0) {
        override fun onIntent(intent: Int) = setState { this + intent }
        suspend fun publish(value: String) = sendEffect(value)
        suspend fun track(block: suspend () -> Unit) = withLoading(block)
    }
}
