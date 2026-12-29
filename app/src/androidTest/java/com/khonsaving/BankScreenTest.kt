package com.khonsaving

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.ui.theme.KhonTheme
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentSelection
import com.khonsaving.domain.bank.repository.InstalledApp
import com.khonsaving.feature.bank.presentation.AppPickerState
import com.khonsaving.feature.bank.presentation.BankIntent
import com.khonsaving.feature.bank.presentation.BankSettingsScreen
import com.khonsaving.feature.bank.presentation.BankState
import com.khonsaving.feature.onboarding.presentation.BankSetupScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Kiểm tra màn Ngân hàng sử dụng (02, 32, 33) bằng trạng thái dựng sẵn, không đụng dữ liệu máy. */
@RunWith(AndroidJUnit4::class)
class BankScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val intents = mutableListOf<BankIntent>()
    private var backs = 0

    private val loaded = BankState(
        loading = false,
        selection = PaymentSelection(setOf("MB", "BIDV", "MOMO"), "MB"),
    )

    /** Màn tự gửi [BankIntent.RefreshInstalled] khi hiện; tách riêng để các test khác chỉ đếm thao tác của người dùng. */
    private var refreshes = 0

    private fun record(intent: BankIntent) {
        if (intent == BankIntent.RefreshInstalled) refreshes++ else intents += intent
    }

    private fun showSettings(state: BankState) = compose.setContent {
        KhonTheme { BankSettingsScreen(state, ::record, { backs++ }) }
    }

    private fun showSetup(state: BankState) = compose.setContent {
        KhonTheme { BankSetupScreen(state, ::record, { backs++ }, { backs += 10 }) }
    }

    @Test
    fun theListAsksToReadTheInstalledAppsWhenItAppears() {
        showSettings(loaded)
        compose.waitForIdle()
        assertEquals(1, refreshes)
    }

    @Test
    fun settingsGroupsActiveBanksAboveTheOthersWithOneDefaultTag() {
        showSettings(loaded)

        compose.onNodeWithText("Đang dùng").assertIsDisplayed()
        compose.onNodeWithText("Ngân hàng khác").assertIsDisplayed()
        compose.onAllNodesWithText("Mặc định").assertCountEquals(1)
        compose.onNodeWithText("Vietcombank").assertIsDisplayed()
        // Nhãn "Chỉ mở app" theo từng app: MoMo có (đang dùng) và VietinBank có; MB, BIDV, Vietcombank không có.
        compose.onNodeWithText("MoMo").assertIsDisplayed()
        compose.onNodeWithText("VietinBank").assertIsDisplayed()
        compose.onNodeWithContentDescription("Sử dụng MB Bank").assertIsDisplayed()
    }

    @Test
    fun eachBankSaysWhatItSupportsAndWhetherItIsInstalledAndAMissingAppCannotBeTurnedOn() {
        // Trên máy chỉ có MB Bank và VietinBank.
        showSettings(BankState(loading = false, installedIds = setOf("MB", "CTG")))

        // Autofill đã cài: MB, VietinBank. Autofill chưa cài: BIDV, ACB, OCB.
        compose.onAllNodesWithText("Autofill").assertCountEquals(2)
        compose.onAllNodesWithText("Autofill, chưa cài app").assertCountEquals(3)
        compose.onAllNodesWithText("Chỉ mở app, chưa cài app").onFirst().assertExists()
        // Sacombank, SHB, LPBank, PGBank, VietABank, Timo, CAKE chưa có tên gói nên không dò được: chỉ ghi là chỉ sao chép.
        compose.onAllNodesWithText("Chỉ sao chép").assertCountEquals(7)

        compose.onNodeWithContentDescription("Sử dụng MB Bank").assertIsEnabled()
        compose.onNodeWithContentDescription("Sử dụng VietinBank").assertIsEnabled()
        compose.onNodeWithContentDescription("Sử dụng BIDV").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Sử dụng Vietcombank").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Sử dụng Sacombank").assertIsEnabled()

        compose.onNodeWithContentDescription("Sử dụng BIDV").performClick()
        assertEquals(emptyList<BankIntent>(), intents)
    }

    @Test
    fun anEnabledBankThatIsNoLongerInstalledStaysSwitchedOnSoItCanBeTurnedOff() {
        showSettings(
            BankState(loading = false, installedIds = setOf("MB"), selection = PaymentSelection(setOf("CTG", "MB"), "MB")),
        )

        compose.onNodeWithContentDescription("Sử dụng VietinBank").assertIsEnabled().performClick()
        assertEquals(listOf<BankIntent>(BankIntent.Toggle("CTG", false)), intents)
        // VietinBank, BIDV, ACB, OCB đều chưa cài.
        compose.onAllNodesWithText("Autofill, chưa cài app").assertCountEquals(4)
    }

    @Test
    fun whenTheInstalledAppsAreNotKnownNothingIsBlockedAndNoAppIsCalledMissing() {
        showSettings(BankState(loading = false))

        compose.onAllNodesWithText("Autofill, chưa cài app").assertCountEquals(0)
        compose.onAllNodesWithText("Chỉ mở app, chưa cài app").assertCountEquals(0)
        compose.onNodeWithContentDescription("Sử dụng BIDV").assertIsEnabled()
    }

    @Test
    fun withNothingEnabledOnlyTheBankListShowsWithoutTheActiveGroup() {
        showSettings(BankState(loading = false))

        compose.onAllNodesWithText("Đang dùng").assertCountEquals(0)
        compose.onAllNodesWithText("Ngân hàng khác").assertCountEquals(0)
        compose.onAllNodesWithText("Mặc định").assertCountEquals(0)
        compose.onNodeWithText("MB Bank").assertIsDisplayed()
    }

    @Test
    fun togglingARowAndTappingANameSendIntents() {
        showSettings(loaded)

        compose.onNodeWithContentDescription("Sử dụng Vietcombank").performClick()
        compose.onNodeWithText("BIDV").performClick()

        assertEquals(listOf(BankIntent.Toggle("VCB", true), BankIntent.MakeDefault("BIDV")), intents)
    }

    @Test
    fun theHeaderBacksOutSavesWithDoneAndClosesSearch() {
        showSettings(loaded)
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithText("Xong").performClick()
        assertEquals(1, backs)
        assertEquals(listOf<BankIntent>(BankIntent.Save), intents)
    }

    @Test
    fun whileSearchingTheLeftIconClosesTheSearchInsteadOfLeaving() {
        showSettings(loaded.copy(query = "vi"))

        compose.onAllNodesWithText("Quay lại").assertCountEquals(0)
        compose.onNodeWithContentDescription("Đóng tìm kiếm").performClick()

        assertEquals(listOf<BankIntent>(BankIntent.ClearQuery), intents)
        assertEquals(0, backs)
    }

    @Test
    fun searchShowsMatchesIgnoringCaseAndOffersAnotherAppOnTheDevice() {
        showSettings(loaded.copy(query = "VI"))

        compose.onNodeWithText("Kết quả").assertIsDisplayed()
        compose.onNodeWithText("Vietcombank").assertIsDisplayed()
        compose.onNodeWithText("VietinBank").assertIsDisplayed()
        compose.onAllNodesWithText("MB Bank").assertCountEquals(0)
        compose.onNodeWithText("Không thấy ngân hàng của bạn?").assertIsDisplayed()
        compose.onNodeWithText("App khác trên máy").assertIsDisplayed()

        compose.onNodeWithContentDescription("Sử dụng App khác trên máy").performClick()
        assertEquals(listOf<BankIntent>(BankIntent.OpenPicker), intents)
    }

    @Test
    fun searchWithNoMatchStillOffersAnotherApp() {
        showSettings(loaded.copy(query = "zzz"))

        compose.onNodeWithText("Không có ngân hàng nào khớp từ khoá.").assertIsDisplayed()
        compose.onNodeWithText("App khác trên máy").assertIsDisplayed()
    }

    @Test
    fun aReadFailureShowsTheErrorAndRetrySendsAnIntent() {
        showSettings(BankState(loading = false, loadError = AppError.Storage(RuntimeException("disk"))))

        compose.onAllNodesWithText("MB Bank").assertCountEquals(0)
        compose.onNodeWithText("Thử lại").performClick()
        assertEquals(listOf<BankIntent>(BankIntent.Retry), intents)
    }

    @Test
    fun thePickerListsAppsNotAddedYetAndPickingOneSendsIt() {
        val taken = PaymentApp.custom("com.example.taken", "Ví Đã Thêm")
        val picker = AppPickerState(
            loading = false,
            installed = listOf(InstalledApp("com.example.pay", "Ví Mẫu"), InstalledApp("com.example.taken", "Ví Đã Thêm")),
        )
        showSettings(loaded.copy(customApps = listOf(taken), picker = picker))

        compose.onNodeWithText("Chọn app khác").assertIsDisplayed()
        compose.onNodeWithText("Ví Mẫu").assertIsDisplayed()
        // Đã thêm rồi thì không mời thêm lần nữa.
        compose.onAllNodesWithText("Ví Đã Thêm").assertCountEquals(1)
        compose.onNodeWithText("Ví Mẫu").performClick()

        assertEquals(listOf<BankIntent>(BankIntent.PickInstalled(InstalledApp("com.example.pay", "Ví Mẫu"))), intents)
    }

    @Test
    fun thePickerFiltersByNameAndSaysWhenNothingIsLeft() {
        val picker = AppPickerState(
            loading = false,
            query = "xyz",
            installed = listOf(InstalledApp("com.example.pay", "Ví Mẫu")),
        )
        showSettings(loaded.copy(picker = picker))

        compose.onNodeWithText("Không tìm thấy app nào để thêm.").assertIsDisplayed()
    }

    @Test
    fun setupShowsTheOnboardingCopyAndSkipsOrSaves() {
        showSetup(BankState(loading = false))

        compose.onNodeWithText("Thiết lập").assertIsDisplayed()
        compose.onNodeWithText("Bạn hay trả bằng ngân hàng nào?").assertIsDisplayed()
        compose.onNodeWithText("MB Bank").assertIsDisplayed()
        compose.onNodeWithText("Bỏ qua").performClick()
        compose.onNodeWithText("Lưu và vào sổ").performClick()
        compose.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf<BankIntent>(BankIntent.Save), intents)
        assertEquals(11, backs)
    }

    @Test
    fun setupDisablesSaveWhileSavingOrWhenTheSavedSelectionCouldNotBeRead() {
        showSetup(BankState(loading = false, saving = true))
        compose.onNodeWithText("Lưu và vào sổ").assertIsNotEnabled()
    }

    @Test
    fun setupDisablesSaveAfterAReadFailure() {
        showSetup(BankState(loading = false, loadError = AppError.Storage(RuntimeException("disk"))))
        compose.onNodeWithText("Lưu và vào sổ").assertIsNotEnabled()
        compose.onNodeWithText("Bỏ qua").assertIsDisplayed()
    }
}
