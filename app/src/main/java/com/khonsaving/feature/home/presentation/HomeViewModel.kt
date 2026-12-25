package com.khonsaving.feature.home.presentation

import androidx.lifecycle.viewModelScope
import com.khonsaving.core.presentation.mvi.MviViewModel
import com.khonsaving.core.result.fold
import com.khonsaving.domain.ledger.model.ledgerCalendar
import com.khonsaving.domain.ledger.usecase.ObserveLedgerOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlinx.coroutines.launch

@HiltViewModel
internal class HomeViewModel @Inject constructor(
    private val observeLedgerOverview: ObserveLedgerOverviewUseCase,
) : MviViewModel<HomeState, HomeIntent, HomeEffect>(HomeState()) {
    private val refresh = MutableStateFlow(0)
    private val selectedMonth = MutableStateFlow<HomeMonth?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun observeOverview() {
        // Thử lại hoặc sang ngày mới đều dựng lại luồng với "hôm nay" và "tháng này" mới.
        combine(refresh, ledgerDayChanges(), selectedMonth) { _, _, selected -> selected }.flatMapLatest { selected ->
            val today = ledgerCalendar()
            val dateMillis = today.timeInMillis
            // Chưa chọn tháng thì luôn theo tháng của hôm nay, kể cả khi sang tháng mới.
            val month = selected?.toCalendar() ?: today
            val period = month.toHomeMonth()
            observeLedgerOverview(today, month)
                .map { result ->
                    result.fold(
                        onSuccess = { HomeState(dateMillis, it, period, loading = false, pendingCount = it.pendingCount) },
                        onFailure = { HomeState(dateMillis, period = period, failed = true, loading = false) },
                    )
                }
        }.collect { next -> setState { next } }
    }

    override fun onIntent(intent: HomeIntent) {
        val effect = when (intent) {
            is HomeIntent.OpenEntry -> HomeEffect.OpenEntry(intent.kind)
            HomeIntent.OpenHistory -> HomeEffect.OpenHistory
            is HomeIntent.OpenRecord -> HomeEffect.OpenRecord(intent.id)
            HomeIntent.OpenMyQr -> HomeEffect.OpenMyQr
            HomeIntent.OpenPending -> HomeEffect.OpenPending
            HomeIntent.OpenCategories -> HomeEffect.OpenCategories
            is HomeIntent.SelectMonth -> {
                selectedMonth.value = intent.month
                return
            }
            HomeIntent.Retry -> {
                refresh.update { it + 1 }
                return
            }
        }
        viewModelScope.launch { sendEffect(effect) }
    }
}

/**
 * Phát một giá trị ngay khi bắt đầu rồi phát lại mỗi lần sang ngày mới (giờ Việt Nam), để Trang chủ
 * mở liên tục qua nửa đêm hoặc đầu tháng vẫn tính đúng "Hôm nay" và "Đã chi tháng này".
 * [now] và [wait] truyền vào được để kiểm thử không cần chờ thật.
 */
internal fun ledgerDayChanges(
    now: () -> Calendar = { ledgerCalendar() },
    wait: suspend (Long) -> Unit = { delay(it) },
): Flow<Unit> = flow {
    while (true) {
        val current = now()
        emit(Unit)
        val nextDay = (current.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        wait(nextDay.timeInMillis - current.timeInMillis)
    }
}
