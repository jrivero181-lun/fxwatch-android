package com.dev.fxwatch.core.domain.usecase

import com.dev.fxwatch.core.domain.repository.FavoritesRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Emits the current set of favorite codes and every subsequent change. */
class ObserveFavoritesUseCase @Inject constructor(private val favoritesRepository: FavoritesRepository) {
    operator fun invoke(): Flow<Set<String>> = favoritesRepository.observeFavorites()
}
