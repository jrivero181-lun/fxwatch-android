package com.dev.fxwatch.core.domain.model

import com.dev.fxwatch.core.domain.result.DomainError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CachedTest {
    @Test
    fun `refreshError defaults to null`() {
        assertNull(Cached(data = 1).refreshError)
    }

    @Test
    fun `map transforms the data and keeps the refresh error`() {
        val cached = Cached(data = listOf(1, 2), refreshError = DomainError.Network)

        assertEquals(Cached(data = 3, refreshError = DomainError.Network), cached.map { it.sum() })
    }
}
