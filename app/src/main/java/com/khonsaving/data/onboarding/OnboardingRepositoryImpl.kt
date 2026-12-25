package com.khonsaving.data.onboarding

import android.content.SharedPreferences
import com.khonsaving.domain.bank.repository.OnboardingRepository

internal class OnboardingRepositoryImpl(private val preferences: SharedPreferences) : OnboardingRepository {
    override val completed: Boolean get() = preferences.getBoolean(KEY_COMPLETED, false)

    override fun complete() {
        preferences.edit().putBoolean(KEY_COMPLETED, true).apply()
    }

    companion object {
        /** Tên tệp nằm trong quy tắc loại khỏi sao lưu, vì sổ và lựa chọn ngân hàng không được sao lưu cùng. */
        const val PREFERENCES_FILE = "khon_onboarding"
        const val KEY_COMPLETED = "completed"
    }
}
