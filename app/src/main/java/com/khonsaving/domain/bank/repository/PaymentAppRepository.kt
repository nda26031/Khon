package com.khonsaving.domain.bank.repository

import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.bank.model.PaymentAppSettings
import kotlinx.coroutines.flow.Flow

internal interface PaymentAppRepository {
    fun observe(): Flow<AppResult<PaymentAppSettings>>

    /** Thay toàn bộ lựa chọn trong một giao dịch; lỗi thì giữ nguyên lựa chọn cũ. */
    suspend fun save(settings: PaymentAppSettings): AppResult<Unit>
}

internal data class InstalledApp(val packageName: String, val label: String)

internal interface InstalledAppsProvider {
    /** App có thể mở từ màn hình chính, không gồm chính Khôn. */
    suspend fun launchableApps(): AppResult<List<InstalledApp>>
}
