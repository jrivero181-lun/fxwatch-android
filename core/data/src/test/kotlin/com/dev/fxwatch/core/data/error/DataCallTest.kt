package com.dev.fxwatch.core.data.error

import android.database.sqlite.SQLiteException
import com.dev.fxwatch.core.domain.result.DomainError
import io.mockk.mockk
import java.io.IOException
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class DataCallTest {
    private fun httpError(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))

    private suspend fun failureOf(exception: Exception, unsupportedCode: String? = "XYZ"): DomainError.Data {
        val outcome = dataCall(unsupportedCode) { throw exception }
        return (outcome as DataOutcome.Failure).error
    }

    @Test
    fun `returns the block value on success`() = runTest {
        assertEquals(DataOutcome.Success(42), dataCall(null) { 42 })
    }

    @Test
    fun `IOException maps to Network`() = runTest {
        assertEquals(DomainError.Network, failureOf(IOException()))
        assertEquals(DomainError.Network, failureOf(SocketTimeoutException()))
    }

    @Test
    fun `HTTP 422 and 404 map to UnsupportedCurrency with the requested code`() = runTest {
        assertEquals(DomainError.UnsupportedCurrency("XYZ"), failureOf(httpError(422)))
        assertEquals(DomainError.UnsupportedCurrency("XYZ"), failureOf(httpError(404)))
    }

    @Test
    fun `HTTP 422 and 404 without a code map to Server`() = runTest {
        assertEquals(DomainError.Server(422), failureOf(httpError(422), unsupportedCode = null))
        assertEquals(DomainError.Server(404), failureOf(httpError(404), unsupportedCode = null))
    }

    @Test
    fun `other HTTP codes map to Server with the code`() = runTest {
        assertEquals(DomainError.Server(500), failureOf(httpError(500)))
    }

    @Test
    fun `SerializationException maps to Server without code`() = runTest {
        assertEquals(DomainError.Server(null), failureOf(SerializationException("bad body")))
    }

    @Test
    fun `SQLiteException maps to Storage`() = runTest {
        // android.jar stubs can't be constructed in a JVM test.
        assertEquals(DomainError.Storage, failureOf(mockk<SQLiteException>()))
    }

    @Test
    fun `any other exception maps to Unknown with its cause`() = runTest {
        val cause = IllegalStateException("boom")

        assertEquals(DomainError.Unknown(cause), failureOf(cause))
    }

    @Test
    fun `CancellationException is rethrown`() = runTest {
        val cancellation = CancellationException("cancelled")

        val thrown = try {
            dataCall(null) { throw cancellation }
            null
        } catch (e: CancellationException) {
            e
        }

        assertSame(cancellation, thrown)
    }

    @Test(expected = StackOverflowError::class)
    fun `errors are not caught`() = runTest {
        dataCall(null) { throw StackOverflowError() }
    }
}
