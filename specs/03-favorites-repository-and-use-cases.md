# SPEC 03 — Repositorio de favoritos y casos de uso pendientes

> **Status:** Implementado
> **Depends on:** SPEC 01, SPEC 02
> **Date:** 2026-12-10
> **Objective:** Implementar `FavoritesRepository` sobre Room y añadir los casos de uso que faltan para que las features dependan solo de casos de uso inyectables.

## Por qué existe este spec

El SPEC 02 dejó `FavoriteEntity` y `FavoritesDao`, pero ningún repositorio los usa.
Por eso `ToggleFavoriteUseCase` no se puede inyectar.
Además, las features necesitarán listar divisas y observar favoritos, y hoy no hay casos de uso para eso.
Este spec cierra la capa de dominio y datos antes de empezar con los ViewModels.

## Alcance

**Dentro:**

- `RoomFavoritesRepository` en `:core:data`, sobre `FavoritesDao`, `@Singleton`.
- Binding de `FavoritesRepository` en `RepositoryModule`.
- `GetCurrenciesUseCase` y `ObserveFavoritesUseCase` en `:core:domain`, con sus tests.
- Tests Robolectric de `RoomFavoritesRepository` con base en memoria.
- `DiGraphSmokeTest` pide `FavoritesRepository` y los casos de uso que dependen de un repositorio.
- Actualización de `CLAUDE.md` y `README.md`.
- PR `feat(data): favorites repository and remaining use cases`.

**Fuera de alcance (para specs futuros):**

- Módulos `@TestInstallIn` con fakes en `:app`. Entrarán con el primer test de UI.
- Casos de uso que combinen tasas y favoritos (marcar o priorizar favoritos en la lista).
- Orden o filtrado de divisas por tipo.
- Validación del código de divisa en `addFavorite`.
- ViewModels y pantallas de `:feature:rates` y `:feature:converter`.
- Observación reactiva de tasas, TTL y WorkManager.

## Modelo de datos

Este spec no introduce entidades, tablas ni cambios de esquema.
Reutiliza `FavoriteEntity`, `FavoritesDao` y `FxWatchDatabase` versión 1 del SPEC 02.
El contrato `FavoritesRepository` no cambia.

### Dominio (`:core:domain`, `com.dev.fxwatch.core.domain.usecase`)

```kotlin
class GetCurrenciesUseCase @Inject constructor(private val ratesRepository: RatesRepository) {
    suspend operator fun invoke(): DomainResult<Cached<List<Currency>>>
}

class ObserveFavoritesUseCase @Inject constructor(private val favoritesRepository: FavoritesRepository) {
    operator fun invoke(): Flow<Set<String>>
}
```

- `GetCurrenciesUseCase` devuelve la respuesta del repositorio sin transformarla. Llega ordenada por `code` desde Room.
- `ObserveFavoritesUseCase` devuelve el `Flow` del repositorio sin transformarlo.

### Datos (`:core:data`, `com.dev.fxwatch.core.data.repository`)

```kotlin
@Singleton
internal class RoomFavoritesRepository @Inject constructor(
    private val favoritesDao: FavoritesDao,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
) : FavoritesRepository
```

| Método | Implementación | Resultado |
| --- | --- | --- |
| `observeFavorites()` | `favoritesDao.observeAll()` mapeado a `Set<String>` con `distinctUntilChanged()` | Emite el conjunto actual y cada cambio |
| `addFavorite(code)` | `favoritesDao.insert(FavoriteEntity(code))` en `withContext(dispatcher)` dentro de `dataCall` | `Success(Unit)` o `Failure(Storage)` |
| `removeFavorite(code)` | `favoritesDao.delete(code)` en `withContext(dispatcher)` dentro de `dataCall` | `Success(Unit)` o `Failure(Storage)` |

- `addFavorite` guarda `code` tal cual, sin validar ni normalizar.
- Añadir un código que ya existe devuelve `Success(Unit)`, porque el DAO usa `OnConflictStrategy.IGNORE`.
- Quitar un código que no existe devuelve `Success(Unit)`.
- Cualquier fallo de escritura se devuelve como `Failure(Storage)`, igual que la escritura en `OfflineFirstRatesRepository`.
- `observeFavorites()` no captura excepciones: un fallo de lectura de Room se propaga al colector.

### DI (`:core:data`, `com.dev.fxwatch.core.data.di`)

```kotlin
// RepositoryModule
@Binds abstract fun bindFavoritesRepository(repository: RoomFavoritesRepository): FavoritesRepository
```

Archivos nuevos:

- `core/domain/src/main/kotlin/com/dev/fxwatch/core/domain/usecase/GetCurrenciesUseCase.kt`
- `core/domain/src/main/kotlin/com/dev/fxwatch/core/domain/usecase/ObserveFavoritesUseCase.kt`
- `core/domain/src/test/kotlin/com/dev/fxwatch/core/domain/usecase/GetCurrenciesUseCaseTest.kt`
- `core/domain/src/test/kotlin/com/dev/fxwatch/core/domain/usecase/ObserveFavoritesUseCaseTest.kt`
- `core/data/src/main/kotlin/com/dev/fxwatch/core/data/repository/RoomFavoritesRepository.kt`
- `core/data/src/test/kotlin/com/dev/fxwatch/core/data/repository/RoomFavoritesRepositoryTest.kt`
- `specs/03-favorites-repository-and-use-cases.md`

Archivos modificados:

- `core/data/src/main/kotlin/com/dev/fxwatch/core/data/di/RepositoryModule.kt`
- `app/src/androidTest/java/com/dev/fxwatch/DiGraphSmokeTest.kt`
- `CLAUDE.md`
- `README.md`
- `specs/02-offline-first-rates-repository.md`

Total: 12 archivos, por debajo del límite de 30 por PR.

## Plan de implementación

1. **Casos de uso.** Crear `GetCurrenciesUseCase` y `ObserveFavoritesUseCase` con `@Inject constructor`. Tests con `FakeRatesRepository` y `FakeFavoritesRepository`: el primero conserva `data` y `refreshError` y propaga `Failure`; el segundo emite el estado inicial y cada cambio (Turbine). Verificar con `:core:domain:test`.
2. **Repositorio.** Crear `RoomFavoritesRepository`. Tests Robolectric con base en memoria, `setQueryCoroutineContext(testDispatcher)`, `allowMainThreadQueries()` y `StandardTestDispatcher` inyectado. Verificar con `:core:data:testDebugUnitTest`.
3. **Binding y grafo.** Añadir `bindFavoritesRepository` a `RepositoryModule`. Pedir en `DiGraphSmokeTest` `FavoritesRepository`, `ToggleFavoriteUseCase`, `ObserveFavoritesUseCase`, `GetCurrenciesUseCase`, `GetLatestRatesUseCase` y `GetRateHistoryUseCase`. Verificar con `assembleDebug` y `connectedDebugAndroidTest`.
4. **Documentación y PR.** Actualizar el estado en `CLAUDE.md`: favoritos hechos, `ToggleFavoriteUseCase` inyectable, `RoomFavoritesRepository` en lugar de `FavoritesRepositoryImpl` y el pendiente de favoritos eliminado. Actualizar `README.md`. Abrir el PR `feat(data): favorites repository and remaining use cases`.

## Criterios de aceptación

- [x] `./gradlew ktlintCheck detekt testDebugUnitTest` termina con éxito.
- [x] `./gradlew assembleDebug assembleRelease` termina con éxito.
- [x] `./gradlew connectedDebugAndroidTest` pasa, y `DiGraphSmokeTest` inyecta `FavoritesRepository` y los cinco casos de uso que dependen de un repositorio.
- [x] `RoomFavoritesRepository` es `internal` y no aparece `FavoriteEntity` en ninguna firma pública de `:core:data`.
- [x] `:core:domain` no contiene imports de `android`, `dagger`, `retrofit` ni `androidx.room`.
- [x] El esquema de Room sigue en la versión 1 y `core/database/schemas/` no cambia.
- [x] Test: `addFavorite("USD")` devuelve `Success(Unit)` y `observeFavorites()` emite un conjunto con `"USD"`.
- [x] Test: añadir dos veces el mismo código devuelve `Success(Unit)` las dos veces y deja una sola entrada.
- [x] Test: `removeFavorite` quita solo ese código, y quitar un código ausente devuelve `Success(Unit)`.
- [x] Test: `observeFavorites()` emite el conjunto vacío al empezar y un valor nuevo tras cada cambio real.
- [x] Test: añadir un código que ya existe no provoca una emisión repetida de `observeFavorites()`.
- [x] Test: `ToggleFavoriteUseCase` sobre `RoomFavoritesRepository` añade y después quita un código.
- [x] Test: un fallo de escritura en Room devuelve `Failure(Storage)` (con un `FavoritesDao` falso que lanza `SQLiteException`: cerrar la base cancela el scope de Room, ver Riesgos).
- [x] Test: `GetCurrenciesUseCase` devuelve `data` y `refreshError` del repositorio sin cambios.
- [x] Test: `GetCurrenciesUseCase` propaga `Failure` del repositorio.
- [x] Test: `ObserveFavoritesUseCase` emite el conjunto inicial y cada cambio del repositorio.
- [x] Existe un PR titulado `feat(data): favorites repository and remaining use cases`.

## Decisiones

**Sí: `GetCurrenciesUseCase` y `ObserveFavoritesUseCase`.**
Los ViewModels dependerán solo de casos de uso, nunca de repositorios.
Así el grafo de dominio queda completo antes de empezar las features.
Se descarta que cada feature cree sus casos de uso en su propio spec.

**No: caso de uso que combine tasas y favoritos.**
Marcar o priorizar favoritos es una regla de la pantalla de tasas.
Fijarla hoy adelantaría decisiones de UI que aún no están tomadas.
Irá en el spec de `:feature:rates` si hace falta.

**Sí: `GetCurrenciesUseCase` devuelve la respuesta sin transformar.**
Room ya devuelve las divisas ordenadas por `code`.
Ordenar o filtrar por tipo es decisión de cada pantalla.
Se descartan ordenar FIAT primero y un parámetro `types`.

**Sí: `observeFavorites()` propaga los fallos de lectura.**
Un fallo de lectura de Room es raro y no es un error esperado.
Emitir un conjunto vacío mostraría al usuario que no tiene favoritos, y eso sería falso.
Se descartan emitir `emptySet()` y cambiar el contrato a `Flow<DomainResult<Set<String>>>`.

**Sí: `addFavorite` no valida el código.**
La UI solo ofrece códigos que vienen de `getCurrencies()`.
Validar contra la tabla `currencies` fallaría si la caché aún está vacía.
Se descartan normalizar a mayúsculas y validar contra `currencies`.

**Sí: nombre `RoomFavoritesRepository`.**
El nombre dice qué distingue a la implementación, igual que `OfflineFirstRatesRepository`.
El sufijo `Impl` no aporta información.
Se descarta `FavoritesRepositoryImpl`, que usaba `CLAUDE.md`.

**Sí: escrituras en `withContext(@IoDispatcher)` y dentro de `dataCall`.**
Es el mismo patrón que `OfflineFirstRatesRepository`.
Los tests controlan la ejecución con un `StandardTestDispatcher` inyectado.
Se descarta confiar solo en el executor de Room.

**Sí: cualquier fallo de escritura es `Storage`.**
El contrato de `FavoritesRepository` dice que los fallos de escritura son `Storage`.
`OfflineFirstRatesRepository` ya trata igual los fallos de escritura en Room.
Se descarta devolver `Unknown` para excepciones que no sean `SQLiteException`.

**Sí: `distinctUntilChanged()` en `observeFavorites()`.**
Room vuelve a emitir tras cualquier escritura en la tabla, aunque el contenido no cambie.
Un `INSERT` ignorado no debe provocar una recomposición en la UI.
Se descarta emitir cada invalidación de Room.

**No: módulos `@TestInstallIn` en este spec.**
Hoy no hay tests de UI que los usen.
Reemplazar `RepositoryModule` dejaría `DiGraphSmokeTest` probando fakes y no el grafo real.
Entrarán con el primer test de UI.

## Riesgos

| Riesgo | Mitigación |
| --- | --- |
| Robolectric no permite provocar un fallo de escritura de forma fiable | Cerrar la base antes de escribir. Si eso no lanza una excepción, usar un `FavoritesDao` falso que lance `SQLiteException` solo en ese test. |
| `distinctUntilChanged()` oculta un cambio real | Los tests verifican una emisión por cada alta o baja real. |
| Inyectar los casos de uso en `DiGraphSmokeTest` falla por un binding ausente | Es justo lo que el test debe detectar. Se corrige antes de abrir el PR. |

## Lo que **no** está en este spec

- Módulos `@TestInstallIn` con fakes.
- Casos de uso que combinen tasas y favoritos.
- Orden o filtrado de divisas por tipo.
- Validación o normalización de códigos de favoritos.
- ViewModels y pantallas.
- Observación reactiva de tasas, TTL y WorkManager.

Cada uno de estos puntos irá en su propio spec.
