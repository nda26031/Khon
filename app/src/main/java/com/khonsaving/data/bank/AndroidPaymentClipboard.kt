package com.khonsaving.data.bank

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.domain.bank.repository.PaymentClipboard

internal class AndroidPaymentClipboard(private val context: Context) : PaymentClipboard {
    override suspend fun copy(label: String, text: String): AppResult<Unit> = safeCall {
        val manager = context.getSystemService(ClipboardManager::class.java)
        val clip = ClipData.newPlainText(label, text)
        // Từ Android 13 có cờ nhạy cảm để hệ thống không hiện nội dung trong cửa sổ xem trước clipboard.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        }
        manager.setPrimaryClip(clip)
    }
}
