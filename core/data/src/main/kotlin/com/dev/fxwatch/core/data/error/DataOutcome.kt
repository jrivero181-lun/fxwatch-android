package com.dev.fxwatch.core.data.error

import com.dev.fxwatch.core.domain.result.DomainError

/** Like `DomainResult`, but the failure is always a [DomainError.Data], as `Cached.refreshError` needs. */
internal sealed interface DataOutcome<out T> {
    data class Success<out T>(val value: T) : DataOutcome<T>

    data class Failure(val error: DomainError.Data) : DataOutcome<Nothing>
}
