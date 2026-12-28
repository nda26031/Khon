package com.khonsaving

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import android.Manifest
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppShellTest {
    // Cờ giới thiệu phải có trước khi Activity khởi chạy, nên quy tắc này chạy trước.
    @get:Rule(order = 0)
    val onboarding = OnboardingRule()

    // Cấp sẵn quyền camera để màn quét vào thẳng khung ngắm, không hiện hộp thoại hệ thống chặn test.
    @get:Rule(order = 1)
    val camera: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun tabsSelectTheirDestinationAndRestoreAfterRecreation() {
        tab("Trang chủ").assertIsSelected()
        openTab("Báo cáo")
        openTab("Cài đặt")
        openTab("Lịch sử")

        compose.activityRule.scenario.recreate()

        tab("Lịch sử").assertIsSelected()
        compose.onNodeWithText("Lịch sử").assertIsDisplayed()
    }

    @Test
    fun backFromScanReturnsToTheOriginatingTab() {
        openTab("Báo cáo")
        tab("Quét QR").performClick()
        compose.onNodeWithText("Đặt mã QR vào trong khung").assertIsDisplayed()

        pressBack()

        tab("Báo cáo").assertIsSelected()
        compose.onNodeWithText("Báo cáo").assertIsDisplayed()
    }

    private fun tab(label: String) = compose.onNodeWithContentDescription(label)

    private fun openTab(label: String) {
        tab(label).performClick()
        tab(label).assertIsSelected()
        compose.onNodeWithText(label).assertIsDisplayed()
    }
}
