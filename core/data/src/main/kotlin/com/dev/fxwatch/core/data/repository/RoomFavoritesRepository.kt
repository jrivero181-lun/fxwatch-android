package com.dev.fxwatch.core.data.repository

import com.dev.fxwatch.core.data.error.DataOutcome
import com.dev.fxwatch.core.data.error.dataCall
import com.dev.fxwatch.core.database.dao.FavoritesDao
import com.dev.fxwatch.core.database.model.FavoriteEntity
import com.dev.fxwatch.core.domain.di.IoDispatcher
import com.dev.fxwatch.core.domain.repository.FavoritesRepository
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.domain.result.asFailure
import com.dev.fxwatch.core.domain.result.asSuccess
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
internal class RoomFavoritesRepository @Inject constructor(
    private val favoritesDao: FavoritesDao,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher
) : FavoritesRepository {

    // Room re-emits after any write to the table, even an ignored insert.
    override fun observeFavorites(): Flow<Set<String>> = favoritesDao.observeAll()
        .map { favorites -> favorites.mapTo(mutableSetOf()) { it.code } }
        .distinctUntilChanged()

    override suspend fun addFavorite(code: String): DomainResult<Unit> =
        write { favoritesDao.insert(FavoriteEntity(code)) }

    override suspend fun removeFavorite(code: String): DomainResult<Unit> = write { favoritesDao.delete(code) }

    private suspend fun write(block: suspend () -> Unit): DomainResult<Unit> = withContext(dispatcher) {
        when (dataCall(unsupportedCode = null, block)) {
            is DataOutcome.Failure -> DomainError.Storage.asFailure()
            is DataOutcome.Success -> Unit.asSuccess()
        }
    }
}
