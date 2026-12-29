package com.khonsaving

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.result.AppResult
import com.khonsaving.data.bank.AndroidPaymentAppLauncher
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.repository.LaunchResult
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * F09.2 và F09.3 trên máy thật. Máy thử không có app ngân hàng nên dùng app hệ thống làm vật thay thế để chứng minh
 * cơ chế nhận biết và mở app; kết quả với từng ngân hàng thật phải thử riêng và ghi ở docs/bank-capabilities.md.
 */
@RunWith(AndroidJUnit4::class)
class AndroidPaymentAppLauncherTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val launcher get() = AndroidPaymentAppLauncher(context)

    /** App có biểu tượng ở màn hình chính chắc chắn có trên máy: chính Khôn. */
    private val installed get() = PaymentApp.custom(context.packageName, "Khôn")
    private val missing = PaymentApp.custom("com.example.khong.co.that", "Không có")
    private val unknownPackage = PaymentApp(id = "X", label = "X", initials = "X")

    @Test
    fun anInstalledAppIsRecognisedAndAnAbsentOneIsNot() = runBlocking {
        val ids = (launcher.installedAppIds(listOf(installed, missing, unknownPackage)) as AppResult.Success).value
        assertEquals(setOf(installed.id), ids)
    }

    @Test
    fun anAppWithoutAKnownPackageIsNeverReportedInstalled() = runBlocking {
        val ids = (launcher.installedAppIds(listOf(unknownPackage)) as AppResult.Success).value
        assertTrue(ids.isEmpty())
    }

    @Test
    fun theCatalogCandidatesAreDetectedWithoutCrashingWhateverIsInstalled() = runBlocking {
        val all = com.khonsaving.domain.bank.model.PaymentAppCatalog.apps
        val ids = (launcher.installedAppIds(all) as AppResult.Success).value
        // Chỉ khẳng định kết quả là tập con của danh mục; app nào cài thật phụ thuộc máy.
        assertTrue(all.map { it.id }.containsAll(ids))
        assertFalse(ids.contains("STB"))
    }

    @Test
    fun opensAnInstalledAppThroughItsLaunchIntent() = runBlocking {
        val result = (launcher.open(installed) as AppResult.Success).value
        assertEquals(LaunchResult.Opened(context.packageName), result)
    }

    @Test
    fun opensTheRealCatalogBankWhenTheDeviceHasIt() = runBlocking {
        val installedCatalog = com.khonsaving.domain.bank.model.PaymentAppCatalog.apps.filter { app ->
            app.candidatePackages.any { context.packageManager.getLaunchIntentForPackage(it) != null }
        }
        // Máy không có app ngân hàng nào trong danh mục thì không có gì để thử; không tính là đạt hay hỏng.
        org.junit.Assume.assumeTrue(installedCatalog.isNotEmpty())
        val app = installedCatalog.first()
        val result = (launcher.open(app) as AppResult.Success).value
        assertTrue(result is LaunchResult.Opened)
        // Đưa Khôn lên lại để các test sau không chạy khi app ngân hàng đang ở trước.
        context.startActivity(
            context.packageManager.getLaunchIntentForPackage(context.packageName)!!.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    @Test
    fun openingAnAbsentAppReportsNotInstalledInsteadOfFailing() = runBlocking {
        assertEquals(LaunchResult.NotInstalled, (launcher.open(missing) as AppResult.Success).value)
        assertEquals(LaunchResult.NotInstalled, (launcher.open(unknownPackage) as AppResult.Success).value)
    }
}
