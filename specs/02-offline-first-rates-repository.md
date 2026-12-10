# SPEC 02 — Repositorio de tasas offline-first

> **Status:** Implementado
> **Depends on:** SPEC 01
> **Date:** 2026-12-09
> **Objective:** Implementar `RatesRepository` con Room como fuente de verdad y la API Frankfurter v2 como refresco, y avisar del fallo de red aunque se sirva la caché.

## Por qué existe este spec

El dominio y la base de Hilt están listos, pero ningún caso de uso con repositorio se puede inyectar.
Este spec crea la red, la base de datos y el primer repositorio real, y deja las features listas para sus ViewModels.
También cambia el contrato de `RatesRepository`: sin ese cambio, servir la caché silenciaría el fallo de red.

## Alcance

**Dentro:**

- Módulo `:core:network`: Retrofit, kotlinx.serialization, `FrankfurterApi` (v2), DTOs y `NetworkModule`.
- Interceptor de logging de OkHttp añadido solo en builds debug.
- Módulo `:core:database`: Room con `RateEntity`, `CurrencyEntity` y `FavoriteEntity`, sus DAOs con `Flow` y `DatabaseModule`.
- Plugin de convención `fxwatch.android.room`.
- Modelo de dominio `Cached<T>` y cambio de los tipos de retorno de `RatesRepository`.
- Adaptación de `GetLatestRatesUseCase`, `GetRateHistoryUseCase`, `FakeRatesRepository` y sus tests al nuevo contrato.
- En `:core:data`: mappers DTO → entidad → dominio, helper de errores, `OfflineFirstRatesRepository` y `RepositoryModule`.
- Tests: mappers, helper de errores, DAOs y repositorio con API falsa y base en memoria (Robolectric).
- Actualización de `CLAUDE.md` y eliminación del skill `di-data-layer-plan`.
- PR `feat(data): offline-first repository`.

**Fuera de alcance (para specs futuros):**

- `FavoritesRepositoryImpl` y su binding. Este spec solo crea `FavoriteEntity` y `FavoritesDao`.
- Observación reactiva de tasas en el dominio (`Flow` en `RatesRepository`).
- Política de caché con TTL o refresco en segundo plano (WorkManager).
- ViewModels y pantallas de `:feature:rates` y `:feature:converter`.
- Módulos `@TestInstallIn` con fakes para tests instrumentados.
- Endpoints `/v2/rate/{base}/{quote}`, `/v2/currency/{code}`, `group` y `providers`.

## Flujo de lectura y refresco

Los tres métodos siguen el mismo flujo, siempre en `@IoDispatcher`:

1. Llamar a la API.
2. Si responde, mapear DTO → entidad y escribir en Room dentro de una transacción.
3. Leer desde Room (DAO `Flow` + `.first()`), mapear entidad → dominio y devolver `Success(Cached(data, refreshError = null))`.
4. Si la API falla, mapear la excepción a `DomainError.Data` y leer Room.
5. Si Room tiene datos, devolver `Success(Cached(data, refreshError = error))`.
6. Si Room no tiene datos, devolver `Failure(error)`.

La respuesta del paso 3 sale de Room, no del DTO, para que Room sea la única fuente de verdad.
Si la escritura en Room falla en el paso 2, se devuelve `Failure(Storage)`.

| Método | Petición | Escritura en Room | Lectura de Room | "Sin datos" significa |
| --- | --- | --- | --- | --- |
| `getCurrencies()` | `GET /v2/currencies` | Reemplaza la tabla completa | Todas, por `code` | Tabla vacía |
| `getLatestRates(base)` | `GET /v2/rates?base={base}` | Upsert por `(base, quote, date)` | Fila más reciente de cada `quote` de `base` | Lista vacía |
| `getRateHistory(base, quote, from, to)` | `GET /v2/rates?base={base}&quotes={quote}&from={from}&to={to}` | Upsert por `(base, quote, date)` | Filas del par con `date` en `[from, to]`, ascendente | Lista vacía |

Las tasas más recientes se buscan por `quote`, no con un único `max(date)` por base.
La API v2 agrega varios proveedores, y cada `quote` puede tener una fecha distinta.

## Mapeo de errores

El helper `dataCall` en `:core:data/error/` envuelve cada llamada a red y a Room:

| Excepción | `DomainError.Data` |
| --- | --- |
| `CancellationException` | Se relanza siempre. |
| `IOException` (sin conexión, timeout) | `Network` |
| `HttpException` 422 o 404 | `UnsupportedCurrency(code)` |
| `HttpException` con otro código | `Server(code)` |
| `SerializationException` (respuesta inválida) | `Server(null)` |
| `SQLiteException` | `Storage` |
| Cualquier otra `Exception` | `Unknown(cause)` |

`code` es la `base` de la petición, también en el histórico.
En `getCurrencies()` no hay código, así que 422 y 404 se mapean a `Server(code)`.
El helper no usa `runCatching`, porque se tragaría la `CancellationException`.
Los `Error` (`OutOfMemoryError`, etc.) no se capturan.

## Modelo de datos

### Dominio (`:core:domain`)

```kotlin
// com.dev.fxwatch.core.domain.model
/** [data] viene de la fuente de verdad local. [refreshError] no es null si el refresco de red falló. */
data class Cached<out T>(val data: T, val refreshError: DomainError.Data? = null)

// RatesRepository: nuevos tipos de retorno
suspend fun getCurrencies(): DomainResult<Cached<List<Currency>>>
suspend fun getLatestRates(base: String): DomainResult<Cached<List<ExchangeRate>>>
suspend fun getRateHistory(base: String, quote: String, from: LocalDate, to: LocalDate): DomainResult<Cached<RateHistory>>
```

`GetLatestRatesUseCase` devuelve `DomainResult<Cached<List<ExchangeRate>>>`.
`GetRateHistoryUseCase` devuelve `DomainResult<Cached<RateHistory>>`.
Ambos transforman `data` y conservan `refreshError`.
`FakeRatesRepository` gana `var refreshError: DomainError.Data? = null`, que se copia en cada `Cached` devuelto.

### Red (`:core:network`, `com.dev.fxwatch.core.network`)

```kotlin
interface FrankfurterApi {
    @GET("v2/currencies") suspend fun getCurrencies(): List<CurrencyDto>
    @GET("v2/rates") suspend fun getRates(
        @Query("base") base: String,
        @Query("quotes") quotes: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
    ): List<RateDto>
}

@Serializable data class RateDto(
    val date: String,
    val base: String,
    val quote: String,
    @Serializable(BigDecimalSerializer::class) val rate: BigDecimal,
)

@Serializable data class CurrencyDto(
    @SerialName("iso_code") val isoCode: String,
    @SerialName("iso_numeric") val isoNumeric: String? = null,
    val name: String,
    val symbol: String? = null,
    val type: String,
)
```

- Base URL: `https://api.frankfurter.dev/`.
- `Json { ignoreUnknownKeys = true }`, para tolerar campos como `start_date`, `end_date` y `providers`.
- `BigDecimalSerializer` lee el contenido literal del `JsonPrimitive`, sin pasar por `Double`.
- `NetworkModule` (`@Singleton`) provee `Json`, `OkHttpClient`, `Retrofit` y `FrankfurterApi`.
- `HttpLoggingInterceptor` con nivel `BODY` se añade solo si `BuildConfig.DEBUG`. En release no se añade.

### Base de datos (`:core:database`, `com.dev.fxwatch.core.database`)

```kotlin
@Entity(tableName = "rates", primaryKeys = ["base", "quote", "date"])
data class RateEntity(val base: String, val quote: String, val date: LocalDate, val rate: BigDecimal)

@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey val code: String,
    val name: String,
    val symbol: String?,
    val type: String,
    val isoNumeric: Int?,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(@PrimaryKey val code: String)
```

- `Converters`: `LocalDate` ↔ texto ISO-8601 (ordenable), y `BigDecimal` ↔ texto (`toPlainString`).
- `FxWatchDatabase`, versión 1, `exportSchema = true`, esquema en `core/database/schemas/`.
- Sin `fallbackToDestructiveMigration`: los favoritos son datos del usuario.
- `DatabaseModule` (`@Singleton`) provee `FxWatchDatabase` y los tres DAOs.

DAOs:

- `RatesDao`: `observeLatest(base): Flow<List<RateEntity>>`, `observeHistory(base, quote, from, to): Flow<List<RateEntity>>`, `upsert(List<RateEntity>)`.
- `CurrenciesDao`: `observeAll(): Flow<List<CurrencyEntity>>`, `@Transaction replaceAll(List<CurrencyEntity>)`.
- `FavoritesDao`: `observeAll(): Flow<List<FavoriteEntity>>`, `insert(FavoriteEntity)`, `delete(code)`.

### Datos (`:core:data`, `com.dev.fxwatch.core.data`)

- `mapper/`: `RateDto.toEntity()`, `CurrencyDto.toEntity()`, `RateEntity.toDomain()`, `CurrencyEntity.toDomain()`.
- Tipo de divisa: `"currency"` → `FIAT`, `"crypto"` → `CRYPTO`, `"metal"` y cualquier otro valor → `OTHER`.
- `iso_numeric`: texto → `Int?`. Un valor no numérico se guarda como `null`.
- `error/DataCall.kt`: `suspend fun <T> dataCall(unsupportedCode: String?, block: suspend () -> T): DataOutcome<T>`, interno al módulo.
- `repository/OfflineFirstRatesRepository`: `@Singleton`, `@Inject constructor(api, ratesDao, currenciesDao, database, @IoDispatcher dispatcher)`.
- `di/RepositoryModule`: `@Binds RatesRepository` → `OfflineFirstRatesRepository`.

Dirección de dependencias:

```
:app → :core:data → :core:network
                  → :core:database
                  → :core:domain
```

`:core:network` y `:core:database` no dependen de `:core:domain` ni entre sí.

## Plan de implementación

1. **Catálogo y build-logic.** Añadir Retrofit, el converter de kotlinx.serialization, OkHttp logging, kotlinx-serialization-json, Room (runtime, ktx, compiler), Robolectric y `androidx.test:core`. Fijar versiones compatibles con Kotlin, KSP y AGP actuales. Añadir los plugins de kotlinx.serialization y Room al classpath de build-logic. Crear `fxwatch.android.room`, que aplica KSP y `androidx.room`, añade runtime y `ksp(compiler)` y fija `schemaDirectory`. Verificar con `./gradlew help`.
2. **`:core:network`.** Crear el módulo con `fxwatch.android.library`, `fxwatch.android.hilt` y el plugin de serialización. Añadir `FrankfurterApi`, DTOs, `BigDecimalSerializer` y `NetworkModule`. Activar `buildConfig` para `BuildConfig.DEBUG`. Tests JVM de deserialización con JSON de ejemplo de la API.
3. **`:core:database`.** Crear el módulo con `fxwatch.android.library`, `fxwatch.android.hilt` y `fxwatch.android.room`. Añadir entidades, `Converters`, DAOs, `FxWatchDatabase` y `DatabaseModule`. Generar y commitear el esquema `1.json`. Tests Robolectric de los DAOs con base en memoria.
4. **Contrato de dominio.** Añadir `Cached<T>`. Cambiar `RatesRepository`, `GetLatestRatesUseCase` y `GetRateHistoryUseCase`. Actualizar `FakeRatesRepository`, `FakeRatesRepositoryTest` y los tests de casos de uso. Verificar con `:core:domain:test :core:testing:test`.
5. **Mappers y errores en `:core:data`.** Añadir dependencias a `:core:network` y `:core:database`. Crear `mapper/` y `error/DataCall.kt`, con sus tests JUnit.
6. **Repositorio.** Crear `OfflineFirstRatesRepository` y `RepositoryModule`. Tests Robolectric con `FakeFrankfurterApi` (en `src/test` de `:core:data`), base en memoria y `StandardTestDispatcher` inyectado.
7. **Grafo.** Pedir `RatesRepository` en `DiGraphSmokeTest`. Verificar con `assembleDebug assembleRelease` y añadir keep rules de kotlinx.serialization o Retrofit solo si R8 las necesita.
8. **Documentación y PR.** Actualizar el estado del proyecto en `CLAUDE.md`, `README.md` y eliminar el skill `di-data-layer-plan` dejando lo faltante y necesario en `CLAUDE.md` (módulos separados, favoritos en Room, paso de datos parcial). Abrir el PR `feat(data): offline-first repository`.

## Criterios de aceptación

- [x] `./gradlew ktlintCheck detekt testDebugUnitTest` termina con éxito.
- [x] `./gradlew assembleDebug assembleRelease` termina con éxito.
- [x] Un segundo `./gradlew assembleDebug` reutiliza el configuration cache.
- [x] `./gradlew connectedDebugAndroidTest` pasa, y `DiGraphSmokeTest` inyecta `RatesRepository`.
- [x] Ningún archivo usa `kapt`.
- [x] `:feature:rates` y `:feature:converter` no dependen de `:core:data`, `:core:network` ni `:core:database`.
- [x] `:core:domain` no contiene imports de `android`, `dagger`, `retrofit` ni `androidx.room`.
- [x] Ningún DTO ni entidad aparece en una firma pública de `:core:data`.
- [x] Release no incluye `HttpLoggingInterceptor` en el `OkHttpClient`.
- [x] `core/database/schemas/` contiene el esquema de la versión 1.
- [x] `RateEntity` guarda `rate` como texto, y un round-trip conserva escala y precisión del `BigDecimal`.
- [x] Test: con red OK, el repositorio escribe en Room y devuelve `Cached(data, refreshError = null)` leído de Room.
- [x] Test: con `IOException` y caché presente, devuelve `Success(Cached(cache, refreshError = Network))`.
- [x] Test: con `IOException` y caché vacía, devuelve `Failure(Network)`.
- [x] Test: HTTP 422 en `getLatestRates("XYZ")` sin caché devuelve `Failure(UnsupportedCurrency("XYZ"))`.
- [x] Test: HTTP 500 sin caché devuelve `Failure(Server(500))`.
- [x] Test: una `CancellationException` lanzada por la API se propaga y no se convierte en `DomainError`.
- [x] Test: `getLatestRates` devuelve la fila más reciente de cada `quote` cuando las fechas difieren entre quotes.
- [x] Test: `getRateHistory` sin red devuelve solo los puntos cacheados dentro de `[from, to]`, ordenados.
- [x] Test: `getCurrencies` con red OK elimina de Room las divisas que ya no llegan.
- [x] Tests de mappers cubren los tres valores de `type`, un valor desconocido e `iso_numeric` nulo y no numérico.
- [x] Existe un PR titulado `feat(data): offline-first repository`.

## Decisiones

**Sí: módulos `:core:network` y `:core:database` separados.**
Aíslan Retrofit, Room y sus procesadores KSP de los repositorios.
`:core:data` es el único que ve DTOs y entidades, y los traduce a dominio.
Se descarta `remote/` y `local/` dentro de `:core:data`, que proponía el skill.

**Sí: `Cached<T>` en el dominio.**
Con `Success` o `Failure` solos, servir la caché ocultaría el fallo de red al usuario.
El envoltorio da datos y error de refresco en una sola respuesta.
Se descartan métodos `getCached*` aparte y un `Flow` de errores separado de cada petición.

**Sí: mantener funciones `suspend`, sin `Flow` en el dominio.**
Limita el cambio de dominio al tipo de retorno.
Los DAOs ya devuelven `Flow`, así que la observación reactiva podrá añadirse en otro spec.
Se descarta añadir `observe*` y `refresh*` ahora.

**Sí: siempre red primero, caché como respaldo.**
La API no tiene cuotas, y la regla no necesita reloj ni TTL.
Las tasas llevan `date`, así que la UI puede mostrar la antigüedad de la caché.
Se descarta caché primero con TTL por la lógica extra de frescura.

**Sí: una tabla `rates` para últimas tasas e histórico.**
Ambas son el mismo hecho: la tasa de un par en una fecha.
El histórico gana funcionamiento sin red sin una tabla más.
Se descarta no cachear el histórico.

**Sí: la respuesta se lee de Room también cuando la red responde.**
Room es la única fuente de verdad y no hay dos caminos de mapeo hacia dominio.
Los tests verifican el comportamiento real de los DAOs.
Se descarta devolver el DTO mapeado directamente.

**Sí: API Frankfurter v2.**
v1 está deprecada.
v2 trae `iso_numeric`, `symbol` y `type`, que encajan con `Currency` y `CurrencyType`.
Se descarta v1.

**Sí: 422 y 404 → `UnsupportedCurrency(base)`.**
La API responde 422 con "invalid currency" a un código desconocido.
No se parsea el cuerpo del error porque su formato no está garantizado en la especificación.
En el histórico se informa `base`, aunque el código erróneo pueda ser `quote`.

**Sí: `BigDecimal` como texto, en DTO y en Room.**
Pasar por `Double` o `REAL` perdería precisión en las tasas.
El texto conserva la escala exacta que envía la API.
Se descarta `REAL` en SQLite.

**Sí: favoritos en Room, solo entidad y DAO.**
Una sola base de datos simplifica inyección y tests.
`FavoritesRepositoryImpl` irá en otro spec para mantener este PR centrado en tasas.
Se descarta DataStore, que proponía el skill.

**Sí: Robolectric para tests de Room.**
Los tests corren en `testDebugUnitTest`, sin emulador.
Así entran en el comando de verificación obligatorio.
Se descartan los tests instrumentados para DAOs y repositorio.

**Sí: un solo spec y un solo PR.**
El entregable pedido es un PR, y cada paso del plan deja el build verde.
Toca red, base de datos, datos y el contrato de dominio, que es el límite de tamaño recomendado.
Se descarta dividir red y base de datos en specs propios.

## Riesgos

| Riesgo | Mitigación |
| --- | --- |
| Robolectric no soporta targetSdk 37 | Fijar `@Config(sdk = [...])` o `robolectric.properties` con el SDK soportado más alto. |
| Room o el plugin de serialización no son compatibles con AGP 9 y Kotlin built-in | Elegir versiones compatibles en el paso 1. Verificar con `assembleDebug` antes de seguir. |
| Hilt no encuentra `NetworkModule` o `DatabaseModule` desde `:app` por dependencias transitivas `implementation` | El aggregating task de Hilt lo cubre. `DiGraphSmokeTest` lo detecta. |
| R8 elimina serializers o métodos de Retrofit en release | `assembleRelease` está en la aceptación. Añadir reglas en `app/src/main/keepRules/` si hace falta. |
| La API cambia campos de v2 | `ignoreUnknownKeys` y campos opcionales en los DTOs. |
| Cambiar `RatesRepository` rompe consumidores | Hoy solo hay dos casos de uso y un fake, y todos se actualizan en el paso 4. |

## Lo que **no** está en este spec

- `FavoritesRepositoryImpl` y su binding.
- `Flow` u observación reactiva en `RatesRepository`.
- TTL, refresco periódico o WorkManager.
- ViewModels y pantallas.
- Fakes con `@TestInstallIn`.
- Endpoints de par único, detalle de divisa, agrupación y proveedores.

Cada uno de estos puntos irá en su propio spec.
