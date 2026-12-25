package com.khonsaving

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.di.LedgerDatabaseFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Bảo đảm test trên thiết bị chạy trên sổ thử, không phải sổ thật của máy. */
@RunWith(AndroidJUnit4::class)
class LedgerIsolationTest {
    @Test
    fun instrumentedTestsUseTheirOwnLedgerFile() {
        assertNotEquals(LedgerDatabaseFile.DEFAULT_NAME, LedgerDatabaseFile.name)
        assertEquals(KhonTestRunner.TEST_DATABASE_NAME, LedgerDatabaseFile.name)
    }
}
