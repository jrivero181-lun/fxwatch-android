package com.dev.fxwatch.core.domain.usecase

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchesCurrencyQueryUseCaseTest {

    private val matches = MatchesCurrencyQueryUseCase()

    private fun matchesPeso(query: String) = matches(query, code = "COP", name = "Peso colombiano")

    @Test
    fun `matches the name ignoring case and surrounding spaces`() {
        listOf("peso", "PESO", " peso ", "colombiano").forEach { query ->
            assertTrue("Query '$query'", matchesPeso(query))
        }
    }

    @Test
    fun `matches the name ignoring accents in either side`() {
        assertTrue(matches("japones", code = "JPY", name = "Yen japonés"))
        assertTrue(matches("japonés", code = "JPY", name = "Yen japones"))
    }

    @Test
    fun `matches the code ignoring case`() {
        assertTrue(matchesPeso("cop"))
        assertTrue(matchesPeso("CO"))
    }

    @Test
    fun `a blank query matches any currency`() {
        listOf("", "   ").forEach { query ->
            assertTrue("Query '$query'", matchesPeso(query))
        }
    }

    @Test
    fun `a query in neither the code nor the name does not match`() {
        assertFalse(matchesPeso("dólar"))
        assertFalse(matchesPeso("p eso"))
    }
}
