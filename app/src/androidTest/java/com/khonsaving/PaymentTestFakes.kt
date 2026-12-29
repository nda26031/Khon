package com.khonsaving

import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.domain.bank.model.PaymentApp
import com.khonsaving.domain.bank.repository.LaunchResult
import com.khonsaving.domain.bank.repository.PaymentAppLauncher
import com.khonsaving.domain.bank.repository.PaymentClipboard

/** Giả lập launcher: không mở app thật nên test không phụ thuộc app nào có trên máy. */
internal class FakeLauncher(var installed: Set<String> = setOf("MB", "BIDV")) : PaymentAppLauncher {
    var installedFails = false
    var openResult: AppResult<LaunchResult> = AppResult.Success(LaunchResult.Opened("pkg"))
    val opened = mutableListOf<String>()
    val openedLinks = mutableListOf<String>()

    override suspend fun installedAppIds(apps: List<PaymentApp>): AppResult<Set<String>> =
        if (installedFails) AppResult.Failure(AppError.Storage()) else AppResult.Success(installed.intersect(apps.map { it.id }.toSet()))

    override suspend fun open(app: PaymentApp): AppResult<LaunchResult> {
        opened += app.id
        return openResult
    }

    override suspend fun openLink(url: String): AppResult<LaunchResult> {
        openedLinks += url
        // Liên kết thật chỉ báo "đã giao cho trình duyệt"; kết quả lỗi thì giữ nguyên.
        return (openResult as? AppResult.Success)?.takeIf { it.value is LaunchResult.Opened }?.let { AppResult.Success(LaunchResult.LinkDispatched) } ?: openResult
    }
}

internal class FakeClipboard : PaymentClipboard {
    var failing = false
    val copied = mutableListOf<Pair<String, String>>()

    override suspend fun copy(label: String, text: String): AppResult<Unit> {
        if (failing) return AppResult.Failure(AppError.Storage())
        copied += label to text
        return AppResult.Success(Unit)
    }
}
