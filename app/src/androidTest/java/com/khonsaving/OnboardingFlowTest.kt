package com.khonsaving

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.onboarding.OnboardingRepositoryImpl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Lần mở đầu: ba màn giới thiệu, chào mừng, chọn ngân hàng, rồi vào Trang chủ (Figma I01 đến I03, 01, 02). */
@RunWith(AndroidJUnit4::class)
class OnboardingFlowTest {
    @get:Rule(order = 0)
    val onboarding = OnboardingRule(completed = false)

    @get:Rule(order = 0)
    val installed = AllAppsInstalledRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun startClean() = BankTestData.clear(context)

    @After
    fun cleanUp() = BankTestData.clear(context)

    private fun completedFlag() = context
        .getSharedPreferences(OnboardingRepositoryImpl.PREFERENCES_FILE, Context.MODE_PRIVATE)
        .getBoolean(OnboardingRepositoryImpl.KEY_COMPLETED, false)

    @Test
    fun firstRunWalksThroughTheIntroThenTheWelcomeAndSavesTheChosenBanks() {
        waitFor("Quét mã, khỏi gõ tay")
        compose.onNodeWithText("Bỏ qua").assertIsDisplayed()
        tap("Tiếp tục")
        waitFor("Bạn duyệt rồi mới ghi")
        tap("Tiếp tục")
        waitFor("Biết tiền đi đâu")
        // Trang cuối không còn Bỏ qua; nút chính đổi thành Bắt đầu.
        compose.onAllNodesWithText("Bỏ qua").assertCountEquals(0)
        tap("Bắt đầu")

        waitFor(TAGLINE)
        // Màn chào mừng có đủ ba nút và không còn hộp nền phía sau logo.
        compose.onNodeWithText("Khôn.").assertIsDisplayed()
        compose.onNodeWithText("Đăng nhập").assertIsDisplayed()
        compose.onNodeWithText("Tạo tài khoản").assertIsDisplayed()
        tap("Dùng không cần đăng nhập")

        // A13: nói rõ sổ chỉ nằm trên máy rồi mới đi tiếp.
        waitFor("Sổ chỉ nằm trên máy này")
        compose.onNodeWithText("Không gửi dữ liệu đi đâu").assertIsDisplayed()
        tap("Tiếp tục không đăng nhập")

        waitFor("Bạn hay trả bằng ngân hàng nào?")
        compose.onNodeWithContentDescription("Sử dụng MB Bank").performClick()
        compose.onNodeWithContentDescription("Sử dụng BIDV").performClick()
        tap("Lưu và vào sổ")

        waitForHome()
        val rows = BankTestData.rows(context)
        assertEquals(setOf("MB", "BIDV"), rows.filter { it.enabled }.map { it.appId }.toSet())
        assertEquals("MB", rows.single { it.isDefault }.appId)
        assertTrue(completedFlag())
    }

    @Test
    fun loginAndCreateAccountOnlyExplainThatAccountsComeLater() {
        waitFor("Quét mã, khỏi gõ tay")
        tap("Bỏ qua")
        waitFor(TAGLINE)

        tap("Đăng nhập")
        waitFor("Tài khoản sẽ có ở bản sau. Bạn vẫn dùng được ngay không cần đăng nhập.")
        // Vẫn ở màn chào mừng, chưa đánh dấu đã xem phần giới thiệu.
        compose.onNodeWithText("Tạo tài khoản").assertIsDisplayed()
        assertTrue(!completedFlag())

        tap("Tạo tài khoản")
        compose.onNodeWithText("Dùng không cần đăng nhập").assertIsDisplayed()
        assertTrue(!completedFlag())
    }

    @Test
    fun theLocalOnlyStepExplainsTheTradeOffAndOnlyAnnouncesTheLaterFeatures() {
        waitFor("Quét mã, khỏi gõ tay")
        tap("Bỏ qua")
        waitFor("Dùng không cần đăng nhập")
        tap("Dùng không cần đăng nhập")
        waitFor("Sổ chỉ nằm trên máy này")

        compose.onNodeWithText("Dùng không đăng nhập").assertIsDisplayed()
        compose.onNodeWithText("Bạn dùng được ngay, không cần email.").assertIsDisplayed()
        compose.onNodeWithText("Không gửi dữ liệu đi đâu").assertIsDisplayed()
        compose.onNodeWithText("Mất máy là mất sổ").assertIsDisplayed()
        compose.onNodeWithText("Tự sao lưu ra tệp").assertIsDisplayed()
        compose.onNodeWithText("Tạo tài khoản sau cũng được, sổ hiện có vẫn giữ.").assertIsDisplayed()

        // Tạo tài khoản và khôi phục từ tệp chưa có: chỉ báo lại, vẫn ở màn này, chưa đánh dấu đã xem.
        tap("Tạo tài khoản")
        waitFor("Tài khoản sẽ có ở bản sau. Bạn vẫn dùng được ngay không cần đăng nhập.")
        tap("Khôi phục từ tệp sao lưu")
        waitFor("Khôi phục từ tệp sao lưu sẽ có ở bản sau.")
        compose.onNodeWithText("Sổ chỉ nằm trên máy này").assertIsDisplayed()
        assertTrue(!completedFlag())
    }

    @Test
    fun skippingAtEveryStepStillOpensHomeAndStoresNoBank() {
        waitFor("Quét mã, khỏi gõ tay")
        tap("Bỏ qua")
        waitFor("Dùng không cần đăng nhập")
        tap("Dùng không cần đăng nhập")
        continueFromLocalOnly()
        waitFor("Bạn hay trả bằng ngân hàng nào?")
        compose.onNodeWithContentDescription("Sử dụng MB Bank").performClick()
        // Bỏ qua ở bước chọn ngân hàng thì bỏ cả lựa chọn đang sửa dở.
        tap("Bỏ qua")

        waitForHome()
        assertTrue(BankTestData.rows(context).isEmpty())
        assertTrue(completedFlag())
    }

    @Test
    fun backWalksBackThroughTheStepsOneByOne() {
        waitFor("Quét mã, khỏi gõ tay")
        tap("Tiếp tục")
        waitFor("Bạn duyệt rồi mới ghi")
        tap("Tiếp tục")
        waitFor("Biết tiền đi đâu")
        tap("Bắt đầu")
        waitFor("Dùng không cần đăng nhập")
        tap("Dùng không cần đăng nhập")
        continueFromLocalOnly()
        waitFor("Bạn hay trả bằng ngân hàng nào?")

        pressBack()
        waitFor("Sổ chỉ nằm trên máy này")
        pressBack()
        waitFor("Dùng không cần đăng nhập")
        pressBack()
        // Từ màn chào mừng lùi về trang giới thiệu cuối, rồi từng trang một.
        waitFor("Biết tiền đi đâu")
        pressBack()
        waitFor("Bạn duyệt rồi mới ghi")
        pressBack()
        waitFor("Quét mã, khỏi gõ tay")
    }

    @Test
    fun theBackArrowsReturnFromTheBankStepToTheLocalOnlyStepThenTheWelcome() {
        waitFor("Quét mã, khỏi gõ tay")
        tap("Bỏ qua")
        waitFor("Dùng không cần đăng nhập")
        tap("Dùng không cần đăng nhập")
        continueFromLocalOnly()
        waitFor("Bạn hay trả bằng ngân hàng nào?")

        compose.onNodeWithContentDescription("Quay lại").performClick()
        waitFor("Sổ chỉ nằm trên máy này")

        compose.onNodeWithContentDescription("Quay lại").performClick()
        waitFor(TAGLINE)
    }

    @Test
    fun theBankStepKeepsItsDraftWhenGoingBackAndForth() {
        waitFor("Quét mã, khỏi gõ tay")
        tap("Bỏ qua")
        waitFor("Dùng không cần đăng nhập")
        tap("Dùng không cần đăng nhập")
        continueFromLocalOnly()
        waitFor("Bạn hay trả bằng ngân hàng nào?")
        compose.onNodeWithContentDescription("Sử dụng VietinBank").performClick()

        compose.onNodeWithContentDescription("Quay lại").performClick()
        continueFromLocalOnly()
        waitFor("Bạn hay trả bằng ngân hàng nào?")

        // Bản nháp còn nguyên: VietinBank đang bật nên có nhãn Mặc định.
        compose.onAllNodesWithText("Mặc định").assertCountEquals(1)
    }

    private companion object {
        /** Dòng mô tả ở màn chào mừng được ngắt dòng trước "trong máy bạn". */
        const val TAGLINE = "Sổ chi tiêu nằm ngay\ntrong máy bạn."
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    /** Màn A13 nằm giữa Chào mừng và Chọn ngân hàng. */
    private fun continueFromLocalOnly() {
        waitFor("Sổ chỉ nằm trên máy này")
        tap("Tiếp tục không đăng nhập")
    }

    private fun waitFor(text: String) {
        compose.waitUntil(7_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitForHome() {
        compose.waitUntil(7_000) { compose.onAllNodesWithContentDescription("Trang chủ").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Trang chủ").assertIsSelected()
    }
}
