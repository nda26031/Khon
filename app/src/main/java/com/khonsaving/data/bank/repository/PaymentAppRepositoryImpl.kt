package com.khonsaving.data.bank.repository

import androidx.room.withTransaction
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.asResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.ledger.datasource.local.entity.SelectedPaymentApp
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.model.PaymentAppCatalog
import com.khonsaving.domain.bank.model.PaymentAppSettings
import com.khonsaving.domain.bank.model.PaymentSelection
import com.khonsaving.domain.bank.repository.PaymentAppRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class PaymentAppRepositoryImpl(
    private val database: LedgerDatabase,
    private val clock: () -> Long = System::currentTimeMillis,
) : PaymentAppRepository {
    private val dao = database.paymentAppDao()

    override fun observe(): Flow<AppResult<PaymentAppSettings>> =
        dao.observeAll().map { rows -> rows.toSettings() }.asResult()

    override suspend fun save(settings: PaymentAppSettings): AppResult<Unit> = safeCall {
        val knownIds = settings.order.toSet()
        // Chuẩn hoá trước khi ghi để mặc định luôn thuộc nhóm đang bật, kể cả khi nơi gọi truyền lệch.
        val selection = settings.selection
            .copy(enabled = settings.selection.enabled.filterTo(LinkedHashSet()) { it in knownIds })
            .normalized(settings.order)
        val now = clock()
        val customRows = settings.customApps.map { app ->
            SelectedPaymentApp(
                appId = app.id,
                enabled = app.id in selection.enabled,
                isDefault = app.id == selection.defaultId,
                label = app.label,
                packageName = app.packageName,
                updatedAt = now,
            )
        }
        val customIds = settings.customApps.map { it.id }.toSet()
        val builtInRows = selection.enabled.filter { it !in customIds }.map { id ->
            SelectedPaymentApp(id, enabled = true, isDefault = id == selection.defaultId, updatedAt = now)
        }
        database.withTransaction {
            dao.clear()
            dao.insertAll(builtInRows + customRows)
        }
    }
}

private fun List<SelectedPaymentApp>.toSettings(): PaymentAppSettings {
    val custom = mapNotNull { row ->
        row.packageName?.let { PaymentApp.custom(it, row.label ?: it) }
    }
    val known = (PaymentAppCatalog.apps + custom).map { it.id }
    val enabledRows = filter { it.enabled && it.appId in known }
    val selection = PaymentSelection(
        enabled = enabledRows.mapTo(LinkedHashSet()) { it.appId },
        defaultId = enabledRows.firstOrNull { it.isDefault }?.appId,
    ).normalized(known)
    return PaymentAppSettings(customApps = custom, selection = selection)
}
