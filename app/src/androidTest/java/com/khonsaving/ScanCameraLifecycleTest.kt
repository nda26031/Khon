package com.khonsaving

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Vòng đời camera trên máy thật: thoát màn quét ngay khi camera chưa kịp sẵn sàng rồi mở lại nhiều lần,
 * callback cũ không được phá camera của màn quét mới.
 */
@RunWith(AndroidJUnit4::class)
class ScanCameraLifecycleTest {
    @get:Rule(order = 0)
    val onboarding = OnboardingRule()

    @get:Rule(order = 1)
    val camera: GrantPermissionRule = GrantPermissionRule.grant(Manifest.permission.CAMERA)

    @get:Rule(order = 2)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun tab(label: String) = compose.onNodeWithContentDescription(label)

    @Test
    fun leavingBeforeTheCameraIsReadyDoesNotBreakTheNextScan() {
        repeat(5) {
            tab("Quét QR").performClick()
            compose.onNodeWithText("Đặt mã QR vào trong khung").assertIsDisplayed()
            // Thoát ngay: lúc này ProcessCameraProvider có thể còn đang khởi tạo bất đồng bộ.
            pressBack()
            tab("Trang chủ").assertIsSelected()
        }

        tab("Quét QR").performClick()
        compose.onNodeWithText("Đặt mã QR vào trong khung").assertIsDisplayed()
        // Đợi camera ghép xong. Nếu callback cũ gỡ mất camera hay ghép lỗi, màn sẽ rơi sang "chưa mở được camera".
        Thread.sleep(2_500)
        compose.waitForIdle()
        compose.onNodeWithText("Máy này chưa mở được camera").assertDoesNotExist()
        compose.onNodeWithText("Đặt mã QR vào trong khung").assertIsDisplayed()
    }

    @Test
    fun reopeningAfterRecreationStillShowsTheViewfinder() {
        tab("Quét QR").performClick()
        compose.onNodeWithText("Đặt mã QR vào trong khung").assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("Đặt mã QR vào trong khung").assertIsDisplayed()
        Thread.sleep(1_500)
        compose.onNodeWithText("Máy này chưa mở được camera").assertDoesNotExist()
    }
}
