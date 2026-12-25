package com.khonsaving

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.khonsaving.data.onboarding.OnboardingRepositoryImpl
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Đặt cờ "đã xem giới thiệu" trước khi Activity khởi chạy, để các test cũ vào thẳng Trang chủ.
 * Phải đứng trước quy tắc tạo Activity (`@get:Rule(order = 0)`), vì cờ được đọc lúc AppShell dựng.
 */
class OnboardingRule(private val completed: Boolean = true) : TestWatcher() {
    override fun starting(description: Description) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(OnboardingRepositoryImpl.PREFERENCES_FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(OnboardingRepositoryImpl.KEY_COMPLETED, completed)
            .commit()
    }
}
