package com.dev.fxwatch.core.domain.usecase

import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject

/** True when [code] or [name] contains [query], ignoring case, accents and surrounding spaces. */
class MatchesCurrencyQueryUseCase @Inject constructor() {

    operator fun invoke(query: String, code: String, name: String): Boolean {
        val normalizedQuery = query.trim().normalized()
        return normalizedQuery in code.normalized() || normalizedQuery in name.normalized()
    }

    private fun String.normalized(): String =
        Normalizer.normalize(this, Normalizer.Form.NFD).replace(DIACRITICS, "").lowercase(Locale.ROOT)

    private companion object {
        val DIACRITICS = Regex("\\p{Mn}+")
    }
}
