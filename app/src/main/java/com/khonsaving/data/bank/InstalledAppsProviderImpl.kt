package com.khonsaving.data.bank

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.domain.bank.repository.InstalledApp
import com.khonsaving.domain.bank.repository.InstalledAppsProvider
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Chỉ hỏi app có biểu tượng mở được ở màn hình chính, nên không cần quyền xem toàn bộ app đã cài. */
internal class InstalledAppsProviderImpl(private val context: Context) : InstalledAppsProvider {
    override suspend fun launchableApps(): AppResult<List<InstalledApp>> = safeCall {
        withContext(Dispatchers.IO) {
            val manager = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            manager.launchers(launcher)
                .filter { it.activityInfo.packageName != context.packageName }
                .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(manager).toString()) }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
        }
    }
}

private fun PackageManager.launchers(intent: Intent): List<ResolveInfo> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        queryIntentActivities(intent, 0)
    }
