package com.khonsaving

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Đổi lựa chọn ngân hàng sau này từ tab Cài đặt (Figma 32, 33). */
@RunWith(AndroidJUnit4::class)
class BankSettingsFlowTest {
    @get:Rule(order = 0)
    val onboarding = OnboardingRule()

    @get:Rule(order = 0)
    val installed = AllAppsInstalledRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun startClean() = BankTestData.clear(context)

    @After
    fun cleanUp() = BankTestData.clear(context)

    @Test
    fun changeBanksFromSettingsAndSeeThemAgainNextTime() {
        openBankSettings()
        compose.onNodeWithContentDescription("Sử dụng Vietcombank").performClick()
        compose.onNodeWithContentDescription("Sử dụng MB Bank").performClick()
        // Vietcombank bật trước nên là mặc định; chạm tên MB Bank để đổi mặc định.
        compose.onNodeWithText("MB Bank").performClick()
        tap("Xong")

        waitFor("Đã lưu ngân hàng sử dụng.")
        waitFor("Chọn ngân hàng, ví để mở khi thanh toán QR")
        val rows = BankTestData.rows(context)
        assertEquals(setOf("MB", "VCB"), rows.map { it.appId }.toSet())
        assertEquals("MB", rows.single { it.isDefault }.appId)

        openBankSettings()
        waitFor("Đang dùng")
        compose.onAllNodesWithText("Mặc định").assertCountEquals(1)
    }

    @Test
    fun leavingWithTheBackArrowDiscardsTheEdits() {
        openBankSettings()
        compose.onNodeWithContentDescription("Sử dụng MB Bank").performClick()

        compose.onNodeWithContentDescription("Quay lại").performClick()

        waitFor("Chọn ngân hàng, ví để mở khi thanh toán QR")
        assertTrue(BankTestData.rows(context).isEmpty())
    }

    @Test
    fun theSystemBackButtonClosesSearchFirstThenLeaves() {
        openBankSettings()
        compose.onNodeWithContentDescription("Tìm ngân hàng theo tên").performTextReplacement("vietin")
        waitFor("Kết quả")
        compose.onAllNodesWithText("MB Bank").assertCountEquals(0)

        // Bàn phím đang mở sẽ nhận phím Back trước; đóng nó đi để Back tới được màn hình.
        closeSoftKeyboard()
        pressBack()
        waitFor("MB Bank")

        pressBack()
        waitFor("Chọn ngân hàng, ví để mở khi thanh toán QR")
    }

    @Test
    fun anAppFoundBySearchCanBeEnabledAndSaved() {
        openBankSettings()
        compose.onNodeWithContentDescription("Tìm ngân hàng theo tên").performTextReplacement("tpb")
        waitFor("Kết quả")
        compose.onNodeWithContentDescription("Sử dụng TPBank").performClick()
        compose.onNodeWithContentDescription("Đóng tìm kiếm").performClick()
        tap("Xong")
        waitFor("Đã lưu ngân hàng sử dụng.")

        assertEquals(listOf("TPB"), BankTestData.rows(context).filter { it.isDefault }.map { it.appId })
    }

    private fun openBankSettings() {
        compose.onNodeWithContentDescription("Cài đặt").performClick()
        compose.onNodeWithContentDescription("Cài đặt").assertIsSelected()
        waitFor("Chọn ngân hàng, ví để mở khi thanh toán QR")
        tap("Ngân hàng sử dụng")
        waitFor("Bật ngân hàng bạn dùng. Chạm tên để đặt làm mặc định khi quét QR.")
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun waitFor(text: String) {
        compose.waitUntil(7_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
