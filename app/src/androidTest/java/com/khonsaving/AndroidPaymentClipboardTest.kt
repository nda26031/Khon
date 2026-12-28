package com.khonsaving

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.core.result.AppResult
import com.khonsaving.data.bank.AndroidPaymentClipboard
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F09.4: sao chép từng mục vào clipboard thật. Cần activity đang chạy để được phép đọc lại clipboard. */
@RunWith(AndroidJUnit4::class)
class AndroidPaymentClipboardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun primaryText(): String? {
        var text: String? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            text = manager.primaryClip?.getItemAt(0)?.text?.toString()
        }
        return text
    }

    @Test
    fun copiesTheRawTextAndReplacesThePreviousItem() = runBlocking {
        val clipboard = AndroidPaymentClipboard(context)
        assertTrue(clipboard.copy("Account", "0123456789") is AppResult.Success)
        assertEquals("0123456789", primaryText())

        assertTrue(clipboard.copy("Amount", "80000") is AppResult.Success)
        assertEquals("80000", primaryText())
    }

    @Test
    fun marksTheCopiedTextAsSensitiveOnAndroid13AndUp() = runBlocking {
        AndroidPaymentClipboard(context).copy("Account", "0123456789")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            var sensitive = false
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                sensitive = manager.primaryClipDescription?.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true
            }
            assertTrue(sensitive)
        }
    }
}
