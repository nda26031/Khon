package com.khonsaving

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.khonsaving.data.bank.InstalledAppsProviderImpl
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InstalledAppsProviderTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun listsLaunchableAppsSortedByNameWithoutKhonItself() = runBlocking {
        val apps = InstalledAppsProviderImpl(context).launchableApps().ok()

        assertTrue(apps.isNotEmpty())
        assertTrue(apps.none { it.packageName == context.packageName })
        assertEquals(apps.size, apps.map { it.packageName }.toSet().size)
        assertTrue(apps.all { it.label.isNotBlank() })
        assertEquals(apps.sortedBy { it.label.lowercase(Locale.ROOT) }.map { it.packageName }, apps.map { it.packageName })
    }
}
