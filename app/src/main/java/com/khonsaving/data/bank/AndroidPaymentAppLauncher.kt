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
 * Nhận biết và mở app qua intent mở app chuẩn của hệ thống. Thấy được app nhờ khai báo `<queries>` cho các app
 * có biểu tượng ở màn hình chính, nên không cần quyền xem toàn bộ app đã cài.
 */
internal class AndroidPaymentAppLauncher(private val context: Context) : PaymentAppLauncher {
    override suspend fun installedAppIds(apps: List<PaymentApp>): AppResult<Set<String>> = safeCall {
        withContext(Dispatchers.IO) {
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
                LaunchResult.Opened("link")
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
