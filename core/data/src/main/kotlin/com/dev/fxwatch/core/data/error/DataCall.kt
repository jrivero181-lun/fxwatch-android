package com.dev.fxwatch.core.data.error

import android.database.sqlite.SQLiteException
import com.dev.fxwatch.core.domain.result.DomainError
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException

private val UNSUPPORTED_CURRENCY_CODES = setOf(404, 422)

/** Maps [block]'s exceptions to [DomainError.Data]; 404 and 422 report [unsupportedCode] when it isn't null. */
@Suppress("TooGenericExceptionCaught")
internal suspend fun <T> dataCall(unsupportedCode: String?, block: suspend () -> T): DataOutcome<T> = try {
    DataOutcome.Success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    DataOutcome.Failure(e.toDataError(unsupportedCode))
}

private fun Exception.toDataError(unsupportedCode: String?): DomainError.Data = when (this) {
    is IOException -> DomainError.Network
    is HttpException -> if (code() in UNSUPPORTED_CURRENCY_CODES && unsupportedCode != null) {
        DomainError.UnsupportedCurrency(unsupportedCode)
    } else {
        DomainError.Server(code())
    }
    is SerializationException -> DomainError.Server(null)
    is SQLiteException -> DomainError.Storage
    else -> DomainError.Unknown(this)
}
