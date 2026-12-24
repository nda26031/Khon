package com.khonsaving.core.presentation.mvi

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

internal abstract class MviViewModel<State, Intent, Effect>(initialState: State) : ViewModel() {
    private val mutableState = MutableStateFlow(initialState)
    val state: StateFlow<State> = mutableState.asStateFlow()

    private val effects = Channel<Effect>(Channel.BUFFERED)
    val effect: Flow<Effect> = effects.receiveAsFlow()

    private val loadingLock = Any()
    private var loadingCount = 0
    private val mutableLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = mutableLoading.asStateFlow()

    abstract fun onIntent(intent: Intent)

    protected fun setState(reducer: State.() -> State) {
        mutableState.update(reducer)
    }

    protected suspend fun sendEffect(effect: Effect) {
        effects.send(effect)
    }

    protected suspend fun <T> withLoading(block: suspend () -> T): T {
        synchronized(loadingLock) {
            if (++loadingCount == 1) mutableLoading.value = true
        }
        try {
            return block()
        } finally {
            synchronized(loadingLock) {
                if (--loadingCount == 0) mutableLoading.value = false
            }
        }
    }
}
