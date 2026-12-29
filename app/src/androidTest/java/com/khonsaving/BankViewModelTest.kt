package com.khonsaving

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentAppSettings
import com.khonsaving.domain.bank.model.PaymentSelection
import com.khonsaving.domain.bank.repository.InstalledApp
import com.khonsaving.domain.bank.repository.InstalledAppsProvider
import com.khonsaving.domain.bank.repository.PaymentAppRepository
import com.khonsaving.feature.bank.presentation.BankEffect
import com.khonsaving.feature.bank.presentation.BankIntent
import com.khonsaving.feature.bank.presentation.BankState
import com.khonsaving.feature.bank.presentation.BankViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BankViewModelTest {
    private class FakeRepository(
        var stored: AppResult<PaymentAppSettings> = AppResult.Success(PaymentAppSettings()),
        var saveResult: AppResult<Unit> = AppResult.Success(Unit),
    ) : PaymentAppRepository {
        var saved: PaymentAppSettings? = null
        override fun observe(): Flow<AppResult<PaymentAppSettings>> = flowOf(stored)
        override suspend fun save(settings: PaymentAppSettings): AppResult<Unit> {
            if (saveResult is AppResult.Success) saved = settings
            return saveResult
        }
    }

    private class FakeInstalled(
        var result: AppResult<List<InstalledApp>> = AppResult.Success(emptyList()),
    ) : InstalledAppsProvider {
        override suspend fun launchableApps(): AppResult<List<InstalledApp>> = result
    }

    private val storage = AppError.Storage(RuntimeException("disk"))

    /** MB, BIDV và Vietcombank có sẵn trên máy; VietinBank, ACB... thì không. */
    private val launcher = FakeLauncher(installed = setOf("MB", "BIDV", "VCB"))

    private suspend fun BankViewModel.await(predicate: (BankState) -> Boolean): BankState =
        withTimeout(5_000) { state.first(predicate) }

    @Test
    fun loadsTheSavedSelectionAsTheDraft() = runBlocking {
        val saved = PaymentAppSettings(selection = PaymentSelection(setOf("MB", "BIDV"), "BIDV"))
        val model = BankViewModel(FakeRepository(AppResult.Success(saved)), FakeInstalled(), launcher)

        val state = model.await { !it.loading }

        assertEquals(setOf("MB", "BIDV"), state.selection.enabled)
        assertEquals("BIDV", state.selection.defaultId)
        assertNull(state.loadError)
    }

    @Test
    fun aReadFailureShowsAnErrorAndRetryRecovers() = runBlocking {
        val repository = FakeRepository(AppResult.Failure(storage))
        val model = BankViewModel(repository, FakeInstalled(), launcher)
        assertEquals(storage, model.await { !it.loading }.loadError)

        repository.stored = AppResult.Success(PaymentAppSettings(selection = PaymentSelection(setOf("MB"), "MB")))
        model.onIntent(BankIntent.Retry)

        val state = model.await { !it.loading && it.loadError == null }
        assertEquals("MB", state.selection.defaultId)
    }

    @Test
    fun editsStayInTheDraftUntilSave() = runBlocking {
        val repository = FakeRepository()
        val model = BankViewModel(repository, FakeInstalled(), launcher)
        model.await { !it.loading }

        model.onIntent(BankIntent.Toggle("MB", true))
        model.onIntent(BankIntent.Toggle("BIDV", true))
        model.onIntent(BankIntent.MakeDefault("BIDV"))

        val state = model.state.value
        assertEquals(setOf("MB", "BIDV"), state.selection.enabled)
        assertEquals("BIDV", state.selection.defaultId)
        assertNull(repository.saved)
    }

    @Test
    fun saveSendsTheDraftAndSignalsSaved() = runBlocking {
        val repository = FakeRepository()
        val model = BankViewModel(repository, FakeInstalled(), launcher)
        model.await { !it.loading }
        model.onIntent(BankIntent.Toggle("VCB", true))

        model.onIntent(BankIntent.Save)

        assertEquals(BankEffect.Saved, withTimeout(5_000) { model.effect.first() })
        assertEquals(setOf("VCB"), repository.saved?.selection?.enabled)
        assertEquals("VCB", repository.saved?.selection?.defaultId)
        assertEquals(false, model.state.value.saving)
    }

    @Test
    fun aSaveFailureIsReportedAndTheDraftIsKept() = runBlocking {
        val repository = FakeRepository(saveResult = AppResult.Failure(storage))
        val model = BankViewModel(repository, FakeInstalled(), launcher)
        model.await { !it.loading }
        model.onIntent(BankIntent.Toggle("VCB", true))

        model.onIntent(BankIntent.Save)

        assertEquals(BankEffect.Failed(storage), withTimeout(5_000) { model.effect.first() })
        assertEquals(setOf("VCB"), model.state.value.selection.enabled)
        assertEquals(false, model.state.value.saving)
    }

    @Test
    fun saveDoesNothingWhileTheSavedSelectionCouldNotBeRead() = runBlocking {
        val repository = FakeRepository(AppResult.Failure(storage))
        val model = BankViewModel(repository, FakeInstalled(), launcher)
        model.await { !it.loading }

        model.onIntent(BankIntent.Save)

        // Lưu lúc chưa đọc được sẽ ghi đè lựa chọn cũ bằng bản nháp trống.
        assertNull(withTimeoutOrNull(300) { model.effect.first() })
        assertNull(repository.saved)
    }

    @Test
    fun anAppThatIsNotInstalledCannotBeTurnedOnButAnInstalledOneCan() = runBlocking {
        val model = BankViewModel(FakeRepository(), FakeInstalled(), launcher)
        model.await { !it.loading && it.installedIds != null }

        model.onIntent(BankIntent.Toggle("CTG", true))
        assertEquals(emptySet<String>(), model.state.value.selection.enabled)

        model.onIntent(BankIntent.Toggle("MB", true))
        assertEquals(setOf("MB"), model.state.value.selection.enabled)
    }

    @Test
    fun anAppRemovedFromThePhoneCanStillBeTurnedOff() = runBlocking {
        val saved = PaymentAppSettings(selection = PaymentSelection(setOf("CTG", "MB"), "MB"))
        val model = BankViewModel(FakeRepository(AppResult.Success(saved)), FakeInstalled(), launcher)
        val state = model.await { !it.loading && it.installedIds != null }
        // VietinBank đang bật nhưng không còn trên máy: vẫn hiện bật và không bị tự tắt.
        assertTrue(state.selection.isEnabled("CTG"))
        assertFalse(state.canEnable(state.apps.first { it.id == "CTG" }))

        model.onIntent(BankIntent.Toggle("CTG", false))
        assertEquals(setOf("MB"), model.state.value.selection.enabled)
    }

    @Test
    fun appsWithoutAKnownPackageAndUnknownInstallStateAreNeverBlocked() = runBlocking {
        val model = BankViewModel(FakeRepository(), FakeInstalled(), launcher)
        model.await { !it.loading && it.installedIds != null }
        // Sacombank chưa có tên gói nên không dò được: vẫn cho bật để người dùng dùng chế độ chỉ sao chép.
        model.onIntent(BankIntent.Toggle("STB", true))
        assertEquals(setOf("STB"), model.state.value.selection.enabled)

        // Đọc danh sách app đã cài thất bại thì không chặn ai.
        launcher.installedFails = true
        val unknown = BankViewModel(FakeRepository(), FakeInstalled(), launcher)
        unknown.await { !it.loading }
        unknown.onIntent(BankIntent.Toggle("CTG", true))
        assertNull(unknown.state.value.installedIds)
        assertEquals(setOf("CTG"), unknown.state.value.selection.enabled)
    }

    @Test
    fun refreshingReadsTheInstalledAppsAgain() = runBlocking {
        val model = BankViewModel(FakeRepository(), FakeInstalled(), launcher)
        model.await { !it.loading && it.installedIds != null }
        assertFalse(model.state.value.installedIds!!.contains("CTG"))

        launcher.installed = launcher.installed + "CTG"
        model.onIntent(BankIntent.RefreshInstalled)
        model.await { "CTG" in it.installedIds.orEmpty() }
        model.onIntent(BankIntent.Toggle("CTG", true))
        assertEquals(setOf("CTG"), model.state.value.selection.enabled)
    }

    @Test
    fun pickingAnInstalledAppAddsItEnabledAndClosesThePicker() = runBlocking {
        val installed = listOf(InstalledApp("com.example.pay", "Ví Mẫu"), InstalledApp("com.example.other", "Khác"))
        val model = BankViewModel(FakeRepository(), FakeInstalled(AppResult.Success(installed)), launcher)
        model.await { !it.loading }

        model.onIntent(BankIntent.OpenPicker)
        val open = model.await { it.picker != null && !it.picker.loading }
        assertEquals(installed, open.picker?.installed)

        model.onIntent(BankIntent.PickInstalled(installed[0]))

        val state = model.await { it.picker == null }
        assertEquals(listOf("app:com.example.pay"), state.customApps.map { it.id })
        assertEquals("Ví Mẫu", state.customApps.single().label)
        assertTrue(state.selection.isEnabled("app:com.example.pay"))
        assertEquals("app:com.example.pay", state.selection.defaultId)
    }

    @Test
    fun pickingTheSameAppTwiceDoesNotAddItTwice() = runBlocking {
        val app = InstalledApp("com.example.pay", "Ví Mẫu")
        val model = BankViewModel(FakeRepository(), FakeInstalled(AppResult.Success(listOf(app))), launcher)
        model.await { !it.loading }

        model.onIntent(BankIntent.PickInstalled(app))
        model.onIntent(BankIntent.Toggle("app:com.example.pay", false))
        model.onIntent(BankIntent.PickInstalled(app))

        val state = model.state.value
        assertEquals(1, state.customApps.size)
        assertTrue(state.selection.isEnabled("app:com.example.pay"))
    }

    @Test
    fun aPickerFailureShowsAnErrorInsideThePicker() = runBlocking {
        val model = BankViewModel(FakeRepository(), FakeInstalled(AppResult.Failure(storage)), launcher)
        model.await { !it.loading }

        model.onIntent(BankIntent.OpenPicker)

        val state = model.await { it.picker != null && !it.picker.loading }
        assertEquals(storage, state.picker?.error)
    }

    @Test
    fun searchIgnoresCaseAndDiacriticsAndMatchesInitials() = runBlocking {
        val model = BankViewModel(FakeRepository(), FakeInstalled(), launcher)
        model.await { !it.loading }

        model.onIntent(BankIntent.ChangeQuery("VIETIN"))
        assertEquals(listOf("VietinBank"), model.state.value.matches.map { it.label })

        model.onIntent(BankIntent.ChangeQuery("vi"))
        assertTrue(model.state.value.matches.map { it.label }.containsAll(listOf("Vietcombank", "VietinBank", "VIB")))
        assertTrue(model.state.value.matches.none { it.label == "MB Bank" })

        model.onIntent(BankIntent.ChangeQuery("ctg"))
        assertEquals(listOf("VietinBank"), model.state.value.matches.map { it.label })

        model.onIntent(BankIntent.ChangeQuery("zzz"))
        assertTrue(model.state.value.matches.isEmpty())

        model.onIntent(BankIntent.ClearQuery)
        assertEquals(false, model.state.value.searching)
    }

    @Test
    fun customAppsAreSearchableToo() = runBlocking {
        val model = BankViewModel(FakeRepository(), FakeInstalled(), launcher)
        model.await { !it.loading }
        model.onIntent(BankIntent.PickInstalled(InstalledApp("com.example.pay", "Ví Mẫu")))

        model.onIntent(BankIntent.ChangeQuery("vi mau"))

        assertEquals(listOf(PaymentApp.customId("com.example.pay")), model.state.value.matches.map { it.id })
    }

    @Test
    fun selectionEditsAreIgnoredWhileASaveIsInFlight() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        val slow = object : PaymentAppRepository {
            var saved: PaymentAppSettings? = null
            override fun observe(): Flow<AppResult<PaymentAppSettings>> =
                flowOf(AppResult.Success(PaymentAppSettings()))
            override suspend fun save(settings: PaymentAppSettings): AppResult<Unit> {
                gate.await()
                saved = settings
                return AppResult.Success(Unit)
            }
        }
        val model = BankViewModel(slow, FakeInstalled(), launcher)
        model.await { !it.loading }
        model.onIntent(BankIntent.Toggle("VCB", true))

        model.onIntent(BankIntent.Save)
        model.await { it.saving }
        // Trong lúc chờ lưu, đổi lựa chọn hay mở bảng chọn app đều bị bỏ qua.
        model.onIntent(BankIntent.Toggle("BIDV", true))
        model.onIntent(BankIntent.MakeDefault("BIDV"))
        model.onIntent(BankIntent.OpenPicker)
        assertEquals(setOf("VCB"), model.state.value.selection.enabled)
        assertNull(model.state.value.picker)

        gate.complete(Unit)
        assertEquals(BankEffect.Saved, withTimeout(5_000) { model.effect.first() })
        // Bản đã lưu khớp đúng với lựa chọn cuối cùng trên màn hình.
        assertEquals(setOf("VCB"), slow.saved?.selection?.enabled)
        assertEquals(setOf("VCB"), model.state.value.selection.enabled)
    }
}
