package com.khonsaving.data.bank

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.repository.LaunchResult
import com.khonsaving.domain.bank.repository.PaymentAppLauncher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Chỉ dành cho test trên máy: khi khác `null`, mọi app có mã trong tập này được coi là đã cài (và app khác là chưa cài),
 * để luồng giao diện thật không phụ thuộc máy thử đang có app ngân hàng nào. Bản chạy thật luôn để `null`.
 */
internal object InstalledAppsOverride {
    @Volatile
    var ids: Set<String>? = null
}

/**
 * Nhận biết và mở app qua intent mở app chuẩn của hệ thống. Thấy được app nhờ khai báo `<queries>` cho các app
 * có biểu tượng ở màn hình chính, nên không cần quyền xem toàn bộ app đã cài.
 */
internal class AndroidPaymentAppLauncher(private val context: Context) : PaymentAppLauncher {
    override suspend fun installedAppIds(apps: List<PaymentApp>): AppResult<Set<String>> = safeCall {
        withContext(Dispatchers.IO) {
            InstalledAppsOverride.ids?.let { forced -> return@withContext apps.filter { it.id in forced }.map { it.id }.toSet() }
            apps.filter { launchIntentOf(it) != null }.map { it.id }.toSet()
        }
    }

    override suspend fun open(app: PaymentApp): AppResult<LaunchResult> = safeCall {
        withContext(Dispatchers.Main.immediate) {
            val found = app.candidatePackages.firstNotNullOfOrNull { name ->
                context.packageManager.getLaunchIntentForPackage(name)?.let { name to it }
            }
            if (found == null) {
                LaunchResult.NotInstalled
            } else {
                val (name, intent) = found
                try {
                    context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    LaunchResult.Opened(name)
                } catch (_: ActivityNotFoundException) {
                    LaunchResult.Failed
                } catch (_: SecurityException) {
                    LaunchResult.Failed
                }
            }
        }
    }

    override suspend fun openLink(url: String): AppResult<LaunchResult> = safeCall {
        withContext(Dispatchers.Main.immediate) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                LaunchResult.LinkDispatched
            } catch (_: ActivityNotFoundException) {
                LaunchResult.Failed
            } catch (_: SecurityException) {
                LaunchResult.Failed
            }
        }
    }

    private fun launchIntentOf(app: PaymentApp): Intent? =
        app.candidatePackages.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
}
