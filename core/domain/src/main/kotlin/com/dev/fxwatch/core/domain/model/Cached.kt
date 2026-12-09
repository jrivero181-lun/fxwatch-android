package com.dev.fxwatch.core.domain.model

import com.dev.fxwatch.core.domain.result.DomainError

/** [data] comes from the local source of truth; [refreshError] is set when the network refresh failed. */
data class Cached<out T>(val data: T, val refreshError: DomainError.Data? = null) {
    inline fun <R> map(transform: (T) -> R): Cached<R> = Cached(transform(data), refreshError)
}
