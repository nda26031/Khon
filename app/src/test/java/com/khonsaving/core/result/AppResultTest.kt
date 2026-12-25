package com.khonsaving.core.result

import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AppResultTest {
    @Test
    fun safeCallWrapsAValueAsSuccess() = runBlocking {
        assertEquals(AppResult.Success(42), safeCall { 42 })
    }

    @Test
    fun localSourcesTreatIoFailuresAsStorageNotNetwork() = runBlocking {
        // Lỗi đọc tệp cục bộ (ví dụ tệp sao lưu hỏng) không được báo là mất mạng.
        val io = IOException("không đọc được tệp")
        assertEquals(AppResult.Failure(AppError.Storage(io)), safeCall<Int> { throw io })

        val other = IllegalStateException("boom")
        assertEquals(AppResult.Failure(AppError.Unknown(other)), safeCall<Int> { throw other })
    }

    @Test
    fun remoteSourcesTreatIoFailuresAsNetwork() = runBlocking {
        val io = IOException("offline")
        assertEquals(AppResult.Failure(AppError.Network(io)), safeCall(mapError = Throwable::toRemoteError) { throw io })
        assertEquals(AppError.Unknown(IllegalStateException("x")).javaClass, IllegalStateException("x").toRemoteError().javaClass)
    }

    @Test
    fun safeCallUsesTheMapperForANewDataSource() = runBlocking {
        val result = safeCall(mapError = { AppError.Unauthenticated }) { error("token expired") }
        assertEquals(AppResult.Failure(AppError.Unauthenticated), result)
    }

    @Test
    fun safeCallNeverSwallowsCoroutineCancellation() {
        try {
            runBlocking { safeCall<Int> { throw CancellationException("cancelled") } }
            fail("CancellationException phải được ném lại")
        } catch (expected: CancellationException) {
            assertEquals("cancelled", expected.message)
        }
    }

    @Test
    fun suspendWorkInsideSafeCallIsAllowed() = runBlocking {
        val result = safeCall { kotlinx.coroutines.yield(); "xong" }
        assertEquals(AppResult.Success("xong"), result)
    }

    @Test
    fun asResultWrapsEachValueThenTurnsAnUpstreamErrorIntoAFinalFailure() = runBlocking {
        val failure = IOException("mất mạng")
        val results = flow {
            emit(1)
            emit(2)
            throw failure
        }.asResult().toList()

        assertEquals(
            listOf(AppResult.Success(1), AppResult.Success(2), AppResult.Failure(AppError.Storage(failure))),
            results,
        )
    }

    @Test
    fun asResultOfAHealthyFlowHasOnlySuccesses() = runBlocking {
        assertEquals(listOf(AppResult.Success("a")), flowOf("a").asResult().toList())
    }

    @Test
    fun foldMapAndAccessorsFollowTheBranch() {
        val ok: AppResult<Int> = AppResult.Success(2)
        val failed: AppResult<Int> = AppResult.Failure(AppError.Permission)

        assertEquals("2", ok.fold({ it.toString() }, { "lỗi" }))
        assertEquals("lỗi", failed.fold({ it.toString() }, { "lỗi" }))
        assertEquals(AppResult.Success(4), ok.map { it * 2 })
        assertSame(failed, failed.map { it * 2 })
        assertEquals(2, ok.getOrNull())
        assertNull(failed.getOrNull())
        assertNull(ok.errorOrNull())
        assertEquals(AppError.Permission, failed.errorOrNull())
    }

    @Test
    fun errorsKeepTheirCauseForDiagnosticsButNotForTheUser() {
        val cause = IOException("x")
        assertSame(cause, cause.toLocalError().cause)
        assertTrue(AppError.Unauthenticated.cause == null && AppError.Permission.cause == null)
    }
}
