package com.khonsaving

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ManualEntryScreenTest {
    // Cờ giới thiệu phải có trước khi Activity khởi chạy, nên quy tắc này chạy trước.
    @get:Rule(order = 0)
    val onboarding = OnboardingRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun expenseValidationThenSaveAndUndo() {
        compose.onNodeWithText("Chi").performClick()
        waitForText("Lưu khoản chi")
        val save = compose.onNodeWithText("Lưu khoản chi")
        save.performClick()
        compose.onNodeWithText("Nhập số tiền lớn hơn 0 để lưu").assertIsDisplayed()
        save.assertIsNotEnabled()
        compose.onNodeWithText("5").performClick()
        compose.onNodeWithText("0").performClick()
        compose.onNodeWithText("000").performClick()
        compose.onNodeWithText("50.000 đ").assertIsDisplayed()
        save.performClick()
        waitForText("Đã lưu khoản chi")
        compose.onNodeWithText("Đã lưu khoản chi").assertIsDisplayed()

        compose.activityRule.scenario.recreate()
        waitForText("Đã lưu khoản chi")
        compose.onNodeWithText("Đã lưu khoản chi").assertIsDisplayed()
        compose.onNodeWithText("Hoàn tác").performClick()
        waitForText("Đã hoàn tác khoản vừa lưu")
        compose.onNodeWithText("Đã hoàn tác khoản vừa lưu").assertIsDisplayed()
    }

    @Test
    fun detailsUseNativeTimePickerAndKeepUnappliedNoteAcrossRecreation() {
        compose.onNodeWithText("Thu").performClick()
        waitForText("Lưu khoản thu")
        if (compose.onAllNodesWithText("Ghi mới").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Ghi mới").performClick()
        }
        compose.onNodeWithText("Ngày và ghi chú").performClick()
        compose.onNodeWithContentDescription("Ghi chú").performTextInput("Mẫu kiểm thử MVI")
        compose.onNodeWithText("Giờ").performClick()
        onView(withId(android.R.id.button2)).perform(click())

        compose.activityRule.scenario.recreate()
        waitForText("Mẫu kiểm thử MVI")
        compose.onNodeWithText("Áp dụng").performClick()
        compose.onNodeWithText("Ngày và ghi chú").assertIsDisplayed()
    }

    private fun waitForText(text: String) {
        compose.waitUntil(5_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
