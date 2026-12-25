package com.khonsaving.feature.onboarding.presentation

import androidx.lifecycle.ViewModel
import com.khonsaving.domain.bank.repository.OnboardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
internal class OnboardingViewModel @Inject constructor(
    private val repository: OnboardingRepository,
) : ViewModel() {
    /** Giá trị tại thời điểm hỏi; đủ để chọn màn khởi động vì cờ được đọc đồng bộ. */
    val completed: Boolean get() = repository.completed

    fun complete() = repository.complete()
}
