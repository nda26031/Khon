package com.khonsaving

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khonsaving.core.result.AppError
import com.khonsaving.core.result.AppResult
import com.khonsaving.core.result.safeCall
import com.khonsaving.core.result.toLocalError
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Lỗi SQLite chỉ có trên thiết bị thật nên phần ánh xạ sang [AppError.Storage] được kiểm ở đây. */
@RunWith(AndroidJUnit4::class)
class AppErrorMappingTest {
    @Test
    fun sqliteFailuresBecomeStorageErrors() {
        assertTrue(SQLiteException("lỗi").toLocalError() is AppError.Storage)
        assertTrue(SQLiteConstraintException("trùng").toLocalError() is AppError.Storage)
    }

    @Test
    fun safeCallReportsARoomStyleFailureAsStorage() = runBlocking {
        val failure = SQLiteConstraintException("UNIQUE constraint failed")
        assertEquals(AppResult.Failure(AppError.Storage(failure)), safeCall<Unit> { throw failure })
    }
}
