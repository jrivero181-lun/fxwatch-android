package com.dev.fxwatch.core.network.di

import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkModuleTest {
    @Test
    fun `release client has no logging interceptor`() {
        val client = NetworkModule.buildOkHttpClient(logBodies = false)

        assertTrue(client.interceptors.none { it is HttpLoggingInterceptor })
    }

    @Test
    fun `debug client logs bodies`() {
        val client = NetworkModule.buildOkHttpClient(logBodies = true)

        val logging = client.interceptors.filterIsInstance<HttpLoggingInterceptor>().single()
        assertEquals(HttpLoggingInterceptor.Level.BODY, logging.level)
    }
}
