# SPEC 05 — Pantallas de tasas y navegación

> **Status:** Implemented
> **Depends on:** SPEC 03, SPEC 04
> **Date:** 2026-12-17
> **Objective:** Implementar `:feature:rates` con MVVM + UDF (lista y detalle con histórico) y conectar las features en `:app` con navegación type-safe.

## Por qué existe este spec

El SPEC 04 dejó pendientes la pantalla de tasas, el detalle con histórico, la navegación, la conexión en `:app` y la tabla comparativa MVVM vs MVI.
Hoy la app instalada solo muestra la plantilla `Greeting`.
Además, `ConverterScreen.kt` mezcla el host, la maquetación y los datos de preview, y las pantallas nuevas no deben repetir ese error.
El trabajo se reparte en tres PRs para respetar el límite de 30 archivos y no mezclar un refactor con una feature.

## Alcance

**Dentro:**

- Regla de archivos por pantalla: host, maquetación, componentes, formateo y datos de preview por separado.
- División de `ConverterScreen.kt` según esa regla, sin cambiar su comportamiento.
- Lista de tasas con base EUR fija: código, nombre, tasa y estrella. Los favoritos van primero.
- Deslizar para refrescar en la lista.
- Detalle de EUR frente a una divisa: tasa, variación del periodo, gráfico de línea, selector de los cuatro `HistoryPeriod` y botón "Convertir".
- Banner de aviso en el estado cuando se muestran datos guardados.
- `RateHistory.changePercent` en `:core:domain`.
- `FxWatchTopBar` en `:core:designsystem`.
- Navegación con Navigation Compose: barra inferior con Tasas (inicio) y Conversor, detalle y conversor abierto desde el detalle.
- Parámetro `initialTo` en el conversor.
- Borrado de la plantilla de `:app` (`Greeting`, `ui/theme/` y `colors.xml`).
- Test instrumentado de navegación con fakes mediante `@TestInstallIn`.
- Tabla comparativa MVVM vs MVI en `README.md`, en inglés.
- Actualización de `CLAUDE.md`, `core/CLAUDE.md`, `feature/CLAUDE.md` y `README.md`.

**Fuera de alcance (para specs futuros):**

- Precisión del conversor con importes muy grandes. Es un bug independiente y va en su propio PR `fix:`.
- Divisa base seleccionable.
- Variación en la lista de tasas.
- Búsqueda y filtro de favoritos en la lista.
- Marcar favoritos desde el detalle.
- Gestos, ejes y marcadores en el gráfico.
- Tema oscuro y color dinámico.
- Persistencia del estado tras la muerte del proceso.
- Deep links.
- Observación reactiva de tasas, TTL y WorkManager.
- Ejecutar los tests instrumentados en CI.

## Modelo de datos

Este spec no cambia la base de datos, la red ni los contratos de los repositorios.
Reutiliza `GetCurrenciesUseCase`, `GetLatestRatesUseCase`, `GetRateHistoryUseCase`, `ObserveFavoritesUseCase` y `ToggleFavoriteUseCase`.

### Regla de archivos por pantalla

| Archivo | Contenido |
| --- | --- |
| `XxxRoute.kt` | Host: obtiene el ViewModel, lee el estado y recoge los efectos. Sin maquetación. |
| `XxxScreen.kt` | Solo maquetación sin estado propio y sus `@Preview`. |
| Un archivo por componente | Por ejemplo `RateRow.kt`, `RateChart.kt` o `ConversionResult.kt`, con su preview si aporta. |
| `XxxFormatting.kt` | Formateo de números y mensajes de `DomainError`. |
| `XxxPreviewData.kt` | Datos `internal` que usan las previews. |

En `:app`, `FxWatchApp.kt` es el host, `FxWatchNavHost.kt` contiene el grafo y `FxWatchBottomBar.kt` solo maquetación y preview.

### Dominio (`:core:domain`)

```kotlin
data class RateHistory(val base: String, val quote: String, val points: List<RatePoint>) {
    val latest: RatePoint?
    val changePercent: BigDecimal?
}
```

- `changePercent` es `(última - primera) * 100 / primera`, con `MathContext.DECIMAL64`.
- Vale `null` con menos de dos puntos o si la primera tasa es cero.
- No redondea: el redondeo es de la presentación.

### Design system (`:core:designsystem`)

```kotlin
@Composable
fun FxWatchTopBar(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null)
```

La flecha de volver solo aparece si `onBack` no es `null`.

### Lista (`com.dev.fxwatch.feature.rates.list`)

```kotlin
data class RatesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val loadError: DomainError? = null,
    val refreshError: DomainError? = null,
    val favoriteError: DomainError? = null,
    val rates: List<RateItem> = emptyList(),
)

data class RateItem(val code: String, val name: String, val rate: BigDecimal, val isFavorite: Boolean)

@HiltViewModel
class RatesViewModel @Inject constructor(
    private val getCurrencies: GetCurrenciesUseCase,
    private val getLatestRates: GetLatestRatesUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    observeFavorites: ObserveFavoritesUseCase,
) : ViewModel() {
    val state: StateFlow<RatesUiState>
    fun onRefresh()
    fun onRetry()
    fun onToggleFavorite(code: String)
}

@Composable
fun RatesRoute(onRateClick: (String) -> Unit, modifier: Modifier = Modifier)
```

- `state` combina el resultado de la carga con `observeFavorites()` y usa `stateIn` con `WhileSubscribed(5_000)`.
- `init`, `onRetry` y `onRefresh` piden divisas y tasas EUR en paralelo. `init` y `onRetry` activan `isLoading`; `onRefresh` activa `isRefreshing` y mantiene la lista visible.
- Si ya hay una carga en curso, una llamada nueva se ignora.
- Si las dos peticiones son `Success`, se guardan los datos y el primer `refreshError` no nulo. Si alguna es `Failure`, el primer error va a `loadError` si aún no hay tasas cargadas. Si ya las hay, va a `refreshError` y la lista sigue visible.
- Orden: favoritos primero y, dentro de cada grupo, por código.
- Una tasa sin divisa conocida usa el código como nombre.
- Un fallo de `toggleFavorite` rellena `favoriteError`. El siguiente cambio correcto lo limpia.
- `ToggleFavoriteUseCase` lee los favoritos antes de escribir y esa lectura puede lanzar una excepción. `onToggleFavorite` la captura, relanza `CancellationException` y rellena `favoriteError` con `Storage`.
- Un fallo de lectura de `observeFavorites()` se captura en el ViewModel: rellena `favoriteError` con `Storage` y la lista se muestra sin favoritos.
- Ese fallo termina el flujo, así que `onRetry`, `onRefresh` y un cambio correcto vuelven a observar los favoritos. El error de lectura solo se limpia cuando el flujo emite de nuevo.

### Detalle (`com.dev.fxwatch.feature.rates.detail`)

```kotlin
data class RateDetailUiState(
    val quote: String,
    val period: HistoryPeriod = HistoryPeriod.MONTH,
    val isLoading: Boolean = true,
    val loadError: DomainError? = null,
    val refreshError: DomainError.Data? = null,
    val history: RateHistory? = null,
)

@HiltViewModel(assistedFactory = RateDetailViewModel.Factory::class)
class RateDetailViewModel @AssistedInject constructor(
    @Assisted private val quote: String,
    private val getRateHistory: GetRateHistoryUseCase,
) : ViewModel() {
    val state: StateFlow<RateDetailUiState>
    fun onPeriodSelected(period: HistoryPeriod)
    fun onRetry()

    @AssistedFactory
    interface Factory {
        fun create(quote: String): RateDetailViewModel
    }
}

@Composable
fun RateDetailRoute(quote: String, onBack: () -> Unit, onConvert: (String) -> Unit, modifier: Modifier = Modifier)
```

- Elegir otro periodo cancela la carga anterior, así que una respuesta antigua nunca sustituye a la nueva.
- Elegir el periodo ya activo no hace nada.
- La barra superior y los chips de periodo siguen visibles durante la carga y con error.
- La cabecera muestra `history.latest` y la variación. Si sube, usa `success` y signo `+`; si baja, `error` y signo `-`; si es cero, `onSurfaceVariant` sin signo. "Sube" significa que 1 EUR compra más de la otra divisa.
- Junto a la variación se muestran las fechas del primer y del último punto, con el formato del `Locale`. Sin conexión, los datos guardados pueden no cubrir todo el periodo.
- `RateChart(points)` dibuja una línea con `Canvas` en color `primary`, con el mínimo y el máximo del periodo como texto y una `contentDescription` que incluye ambos.
- Si mínimo y máximo son iguales, la línea es horizontal y va centrada.
- Con menos de dos puntos no hay gráfico ni variación: se muestra "No hay datos suficientes para este periodo."
- La conversión a `Float` solo se usa para calcular coordenadas de dibujo.

### Formateo y avisos (`com.dev.fxwatch.feature.rates`)

- `formatRate(locale)`: 4 decimales si la tasa es 1 o más, y 4 cifras significativas si es menor. `HALF_EVEN` y separadores del `Locale`.
- `formatChange(locale)`: 2 decimales, `HALF_EVEN`, con signo y `%`.
- `DomainError.message(resources)`: `when` exhaustivo sin `else`, con textos propios del módulo.
- `WarningBanner(message)`: aviso fijo sobre el contenido. Lo usan la lista (`refreshError` y `favoriteError`) y el detalle (`refreshError`). El de `refreshError` desaparece con la siguiente carga correcta de la red.

### Conversor (`:feature:converter`)

```kotlin
@Composable
fun ConverterRoute(modifier: Modifier = Modifier, initialTo: String? = null, onBack: (() -> Unit)? = null)
```

- `ConverterViewModel` pasa a `@AssistedInject` con `@Assisted initialTo: String?` y su `Factory`.
- El estado inicial es `ConverterState()` con `to = initialTo` cuando no es `null`. Si es `null`, sigue siendo EUR→USD.
- El contrato MVI y el reducer no cambian.
- `ConverterScreen` añade `FxWatchTopBar` con el título "Conversor".

### Navegación (`:app`, `com.dev.fxwatch.navigation`)

```kotlin
@Serializable data object Rates
@Serializable data object Converter
@Serializable data class RateDetail(val quote: String)
@Serializable data class ConvertTo(val to: String)
```

| Destino | Pantalla | Barra inferior | Volver |
| --- | --- | --- | --- |
| `Rates` (inicio) | `RatesRoute` | Sí | Sale de la app |
| `Converter` | `ConverterRoute()` | Sí | `Rates` |
| `RateDetail` | `RateDetailRoute` | No | `Rates` |
| `ConvertTo` | `ConverterRoute(initialTo = to)` | No | `RateDetail` |

- Cambiar de pestaña usa `popUpTo` al inicio con `saveState`, `launchSingleTop` y `restoreState`.
- `FxWatchNavHost` ignora `onBack`, `onRateClick` y `onConvert` si el destino no está en `RESUMED`. Así un doble toque no vacía la pila ni abre dos pantallas.
- "Convertir" abre `ConvertTo` encima del detalle, con el importe vacío y su propio ViewModel. La pestaña Conversor conserva su estado.
- Las features no dependen de Navigation: reciben argumentos y callbacks, y `:app` es dueño de los destinos.

### DI y tests instrumentados

- `RepositoryModule` pasa a ser público para que `:app` pueda nombrarlo en `replaces`. Sus métodos `@Binds` siguen `internal`, igual que las implementaciones.
- `FakeRepositoryModule`, en `app/src/androidTest`, lleva `@TestInstallIn(components = [SingletonComponent::class], replaces = [RepositoryModule::class])`. Provee `FakeRatesRepository` y `FakeFavoritesRepository` como `@Singleton`, ya con datos creados con builders.

### Archivos por PR

**PR 1 — `refactor(converter): split screen, host and preview data` (6 archivos)**

| Acción | Archivos |
| --- | --- |
| Nuevos en `feature/converter/src/main/kotlin/com/dev/fxwatch/feature/converter/` | `ConverterRoute.kt`, `ConversionResult.kt`, `ConverterPreviewData.kt` |
| Nuevo | `specs/05-rates-feature-and-navigation.md` |
| Modificados | `ConverterScreen.kt`, `feature/CLAUDE.md` |

**PR 2 — `feat(rates): rates list and history detail` (28 archivos)**

| Acción | Archivos |
| --- | --- |
| Nuevos en `feature/rates/src/main/kotlin/com/dev/fxwatch/feature/rates/list/` | `RatesUiState.kt`, `RatesViewModel.kt`, `RatesRoute.kt`, `RatesScreen.kt`, `RateRow.kt` |
| Nuevos en `feature/rates/src/main/kotlin/com/dev/fxwatch/feature/rates/detail/` | `RateDetailUiState.kt`, `RateDetailViewModel.kt`, `RateDetailRoute.kt`, `RateDetailScreen.kt`, `PeriodSelector.kt`, `RateChart.kt` |
| Nuevos en `feature/rates/src/main/kotlin/com/dev/fxwatch/feature/rates/` | `RatesFormatting.kt`, `RatesPreviewData.kt`, `WarningBanner.kt` |
| Nuevos en `feature/rates/src/main/res/` | `values/strings.xml`, `drawable/ic_star.xml`, `drawable/ic_star_outline.xml` |
| Nuevos en `feature/rates/src/test/kotlin/com/dev/fxwatch/feature/rates/` | `TestData.kt`, `RatesFormattingTest.kt`, `list/RatesViewModelTest.kt`, `detail/RateDetailViewModelTest.kt` |
| Nuevos en `core/designsystem/src/main/` | `kotlin/com/dev/fxwatch/core/designsystem/component/FxWatchTopBar.kt`, `res/drawable/ic_arrow_back.xml` |
| Nuevo en `core/domain/src/test/kotlin/com/dev/fxwatch/core/domain/model/` | `RateHistoryTest.kt` |
| Modificados | `core/domain/src/main/kotlin/com/dev/fxwatch/core/domain/model/RateHistory.kt`, `CLAUDE.md`, `core/CLAUDE.md`, `feature/CLAUDE.md` |

**PR 3 — `feat(app): type-safe navigation between rates and converter` (28 archivos)**

| Acción | Archivos |
| --- | --- |
| Nuevos en `app/src/main/java/com/dev/fxwatch/` | `FxWatchApp.kt`, `navigation/Destinations.kt`, `navigation/FxWatchNavHost.kt`, `navigation/FxWatchBottomBar.kt` |
| Nuevos en `app/src/main/res/drawable/` | `ic_rates.xml`, `ic_converter.xml` |
| Nuevos en `app/src/androidTest/java/com/dev/fxwatch/` | `FakeRepositoryModule.kt`, `NavigationTest.kt` |
| Modificados en `:app` | `build.gradle.kts`, `MainActivity.kt`, `res/values/strings.xml`, `DiGraphSmokeTest.kt` |
| Borrados en `:app` | `ui/theme/Color.kt`, `ui/theme/Theme.kt`, `ui/theme/Type.kt`, `res/values/colors.xml` |
| Modificados en `:feature:converter` | `ConverterRoute.kt`, `ConverterScreen.kt`, `ConverterViewModel.kt`, `ConverterViewModelTest.kt`, `res/values/strings.xml` |
| Otros modificados | `gradle/libs.versions.toml`, `RepositoryModule.kt`, `CLAUDE.md`, `core/CLAUDE.md`, `feature/CLAUDE.md`, `README.md`, `specs/05-rates-feature-and-navigation.md` |

En el PR 3 solo caben dos archivos más. El PR 2 tiene uno más de lo previsto: `PeriodSelector.kt` va aparte porque detekt limita las funciones por archivo. Cada PR parte de `master` con el anterior ya fusionado.

## Plan de implementación

**Progreso (2026-12-18):** PR 1 fusionado (#11). PR 2 fusionado (#12). PR 3 implementado (pasos 11 a 15), pendiente de abrir.

### PR 1: refactor del conversor

1. **Dividir `ConverterScreen.kt`.** Mover `ConverterRoute` a `ConverterRoute.kt`, `ConversionResult` a `ConversionResult.kt` y los datos de preview a `ConverterPreviewData.kt`. Verificar con `:feature:converter:testDebugUnitTest` y `assembleDebug`, sin tocar los tests.
2. **Regla y PR.** Añadir la regla de archivos por pantalla a `feature/CLAUDE.md`. Abrir el PR 1.

### PR 2: `:feature:rates`

3. **Dominio.** Escribir `RateHistoryTest` y después `changePercent`. Verificar con `:core:domain:test`.
4. **Barra superior.** Crear `FxWatchTopBar` con previews con y sin flecha, e `ic_arrow_back.xml`. Verificar con `:core:designsystem:assembleDebug`.
5. **Formateo.** Escribir `RatesFormattingTest` y después `RatesFormatting.kt` con `strings.xml`.
6. **ViewModel de la lista.** Crear `RatesUiState`, `TestData.kt` y `RatesViewModelTest`. Implementar `RatesViewModel` hasta que los tests pasen.
7. **Pantalla de la lista.** Crear `WarningBanner`, `RateRow`, `RatesPreviewData`, `RatesScreen` con `LazyColumn` y `PullToRefreshBox`, y `RatesRoute`. Verificar con `assembleDebug` y las previews.
8. **ViewModel del detalle.** Crear `RateDetailUiState` y `RateDetailViewModelTest`, y después `RateDetailViewModel`.
9. **Pantalla del detalle.** Crear `RateChart`, `RateDetailScreen` y `RateDetailRoute`. Verificar con `assembleDebug` y las previews.
10. **Documentación y PR.** Actualizar `CLAUDE.md`, `core/CLAUDE.md` y `feature/CLAUDE.md`, incluida la excepción de `@AssistedInject`. Abrir el PR 2.

### PR 3: navegación

11. **Conversor con divisa inicial.** Añadir a `ConverterViewModelTest` los casos de `initialTo` y después cambiar `ConverterViewModel`, `ConverterRoute` y `ConverterScreen`.
12. **Dependencias.** Añadir `androidx-navigation-compose` 2.10.2 al catálogo. En `:app`, aplicar el plugin de serialización como en `:core:network` y añadir Navigation, `kotlinx-serialization-json` y `:core:designsystem`. Verificar con `assembleDebug`.
13. **Navegación.** Crear `Destinations.kt`, `FxWatchNavHost.kt`, `FxWatchBottomBar.kt`, `FxWatchApp.kt`, los iconos y los textos. `MainActivity` pasa a mostrar `FxWatchTheme { FxWatchApp() }`. Borrar `Greeting`, `ui/theme/` y `colors.xml`. Verificar en un emulador.
14. **Tests instrumentados.** Hacer público `RepositoryModule`, añadir `:core:testing` como `androidTestImplementation`, y crear `FakeRepositoryModule` y `NavigationTest`. Actualizar el comentario de `DiGraphSmokeTest`. Verificar con `connectedDebugAndroidTest`.
15. **Documentación y PR.** Escribir en `README.md` la tabla MVVM vs MVI con estas filas: entrada de eventos, estado, dónde vive la lógica, avisos y efectos, concurrencia, tests, número de archivos y cuándo elegir cada uno. Actualizar los `CLAUDE.md`. Abrir el PR 3.

## Criterios de aceptación

**Comunes a los tres PRs**

- [x] `./gradlew ktlintCheck detekt testDebugUnitTest` termina con éxito.
- [x] `./gradlew lintDebug assembleDebug assembleRelease` termina con éxito.
- [ ] Cada PR tiene 30 archivos o menos, sigue la plantilla y usa el título de "Archivos por PR".

**PR 1**

- [x] `ConverterScreen.kt` solo contiene composables de maquetación y previews: no usa `hiltViewModel` ni `LaunchedEffect`, ni define datos de preview.
- [x] `ConverterReducerTest` y `ConverterViewModelTest` pasan sin modificaciones.

**PR 2**

- [x] `:feature:rates` no depende de `:core:data`, `:core:network`, `:core:database` ni Navigation.
- [x] `RatesScreen.kt` y `RateDetailScreen.kt` cumplen la regla de archivos y tienen previews de carga, error y contenido.
- [x] Test: `changePercent` de 1.00 a 1.10 es 10, y de 1.10 a 0.99 es -10.
- [x] Test: `changePercent` es `null` con cero puntos, con un punto y con primera tasa cero.
- [x] Test: con `Locale.US`, `formatRate` da `1.0842` para 1.08423 y `0.00001235` para 0.000012346.
- [x] Test lista: el estado empieza con `isLoading = true` y tras la carga contiene las tasas con su nombre.
- [x] Test lista: con `USD` favorito y tasas de `GBP`, `JPY` y `USD`, el orden es `USD`, `GBP`, `JPY`.
- [x] Test lista: `onToggleFavorite` marca la divisa y la mueve al principio. Repetirlo la devuelve a su sitio.
- [x] Test lista: un fallo al guardar rellena `favoriteError` y no cambia la lista. El siguiente cambio correcto lo limpia.
- [x] Test lista: un fallo de lectura de favoritos rellena `favoriteError` y las tasas siguen visibles.
- [x] Test lista: `onToggleFavorite` con un fallo de lectura rellena `favoriteError` y no lanza ninguna excepción.
- [x] Test lista: tras un fallo de lectura, `onRefresh` vuelve a observar los favoritos, los muestra y limpia `favoriteError`.
- [x] Test lista: `onRefresh` activa `isRefreshing`, conserva la lista y termina con las tasas nuevas.
- [x] Test lista: `refreshError` queda en el estado junto a las tasas y se limpia tras un refresco correcto.
- [x] Test lista: si `onRefresh` termina en `Failure` con tasas ya cargadas, el error va a `refreshError`, `loadError` sigue en `null` y la lista no cambia.
- [x] Test lista: con `Failure` hay `loadError`, y `onRetry` carga los datos cuando el error desaparece.
- [x] El detalle muestra las fechas del primer y del último punto junto a la variación.
- [x] Test detalle: la primera carga pide EUR, la divisa recibida y un rango de 30 días.
- [x] Test detalle: `onPeriodSelected(YEAR)` pide un rango de 365 días y actualiza `period`.
- [x] Test detalle: con dos cambios de periodo seguidos, el estado final corresponde al último aunque la primera respuesta llegue más tarde.
- [x] Test detalle: `loadError`, `refreshError` y `onRetry` se comportan como en la lista.

**PR 3**

- [x] Test: `ConverterViewModel` con `initialTo = "GBP"` empieza en EUR→GBP, y con `null` en EUR→USD.
- [x] `app/src/main` no contiene `Greeting`, `ui/theme/` ni `colors.xml`, y `MainActivity` usa el `FxWatchTheme` de `:core:designsystem`.
- [x] `./gradlew connectedDebugAndroidTest` pasa en un emulador.
- [x] `NavigationTest`: la app abre en Tasas, y la barra inferior lleva al Conversor y de vuelta.
- [x] `NavigationTest`: tocar una tasa abre su detalle sin barra inferior, y volver regresa a la lista.
- [x] `NavigationTest`: un doble toque en volver desde el detalle deja visible la lista de tasas.
- [x] `NavigationTest`: "Convertir" en el detalle de GBP abre el conversor en EUR→GBP, y volver regresa al detalle.
- [x] `NavigationTest`: un importe escrito en la pestaña Conversor sigue ahí tras pasar por Tasas.
- [x] Las implementaciones de los repositorios siguen siendo `internal`.
- [x] `README.md` contiene la tabla MVVM vs MVI con las ocho filas del paso 15 y marca como hecho el último punto del roadmap.
- [x] `CLAUDE.md` describe `:app` y `:feature:rates` como hechos y mantiene 70 líneas o menos.

## Decisiones

**Sí: un spec con tres PRs.**
Es el SPEC 05 que anunció el SPEC 04, más el refactor del conversor.
El refactor va solo y primero, así la revisión no lo mezcla con comportamiento nuevo.
Se descartan un único PR, que superaría los 30 archivos, dos PRs y un SPEC 06.

**Sí: host, maquetación, componentes, formateo y datos de preview en archivos separados.**
Cada archivo de pantalla se lee de una vez y las previews no arrastran lógica.
Se aplica igual al conversor, a tasas y a `:app`.
Se descartan subpaquetes por tipo (`ui/`, `components/`, `helpers/`), que moverían más archivos.

**No: arreglar aquí la precisión del conversor.**
Es un bug de `ConvertAmountUseCase` sin relación con estas pantallas.
Irá en su propio PR `fix:` con TDD.

**Sí: base EUR fija.**
Comparte carga y caché con el conversor.
Se descarta un selector de base, que añade estado y errores sin conexión para cada base nueva.

**Sí: variación solo en el detalle.**
El histórico ya contiene los datos necesarios.
Mostrarla en la lista obligaría a cambiar `RatesRepository`, la consulta de Room y los fakes.

**Sí: `changePercent` en `RateHistory`.**
Es un cálculo puro sobre el modelo, como `latest`.
Así se prueba en la JVM sin ViewModel.
Se descarta calcularlo en la UI o crear un caso de uso para una sola propiedad.

**Sí: gráfico propio con `Canvas`.**
Una línea con mínimo y máximo no necesita una librería.
Se descartan Vico, por la dependencia nueva, y una lista de fechas, ilegible con un año de datos.

**Sí: avisos como campos del `UiState`.**
MVVM + UDF no necesita un canal de efectos, y el aviso sigue visible mientras los datos sean antiguos.
También marca la diferencia con el `Snackbar` del conversor MVI en la tabla comparativa.
Se descarta un `Snackbar` con confirmación al ViewModel.

**Sí: capturar en `RatesViewModel` el fallo de lectura de favoritos.**
El SPEC 03 decidió que el repositorio lo propague, así que el colector debe tratarlo o la app se cierra.
Mostrar la lista sin favoritos es correcto porque el banner informa del fallo.

**Sí: tasas con 4 decimales, o 4 cifras significativas por debajo de 1.**
Con 2 decimales, una criptomoneda cara se vería como `0.00` y los cambios diarios no se apreciarían.
El conversor mantiene sus 2 decimales, porque muestra importes.

**Sí: textos de `DomainError` repetidos en cada feature.**
Las features no se ven entre sí y `:core:designsystem` no conoce el dominio.
Se descarta un módulo compartido solo para esos textos.

**Sí: `@AssistedInject` para `quote` e `initialTo`.**
Los argumentos tienen tipo y los tests crean el ViewModel a mano.
Las features no dependen de Navigation.
Se descarta `SavedStateHandle.toRoute()`, que acopla la feature a los destinos y necesita Robolectric en los tests.

**Sí: Navigation Compose con barra inferior.**
Son dos secciones del mismo nivel, y cada una conserva su estado.
Navigation Compose ya estaba decidido en el SPEC 04.
Se descarta un botón en la barra superior como único acceso al conversor.

**Sí: "Convertir" abre un destino propio, `ConvertTo`, encima del detalle.**
Volver regresa al detalle y el par elegido en la pestaña Conversor no se pierde.
Un destino distinto de `Converter` evita que las dos instancias se confundan al cambiar de pestaña.
Se descarta cambiar a la pestaña y sustituir sus divisas.

**Sí: `@TestInstallIn` para los fakes.**
Es lo previsto en `CLAUDE.md`, y todo test instrumentado futuro usa fakes sin configuración.
A cambio, `DiGraphSmokeTest` deja de comprobar los repositorios reales.
Dagger sigue validando esos bindings al compilar `:app`, porque ahora los ViewModels los piden.
Se descarta `@UninstallModules` por clase de test.

**Sí: tabla comparativa en `README.md`.**
Es visible para quien visita el repositorio y no añade archivos.
Se descartan `feature/CLAUDE.md` y un documento en `docs/`.

## Riesgos

| Riesgo | Mitigación |
| --- | --- |
| Dagger con KSP no acepta métodos `@Binds` `internal` en un módulo público | El módulo público `RepositoryModule` queda vacío e incluye con `includes` un módulo `internal` con los `@Binds`, en el mismo archivo. |
| Navigation 2.10.2 no es compatible con Kotlin 2.2.10 | Se detecta en el paso 12. Usar 2.9.8, que ya tiene rutas type-safe. |
| Sin conexión, el histórico guardado no cubre todo el periodo | El detalle muestra el banner y las fechas reales de los datos. Con menos de dos puntos, "No hay datos suficientes para este periodo." |
| `Scaffold` anidados (`:app` y pantalla) aplican dos veces los insets | `FxWatchNavHost` aplica el padding de la barra inferior y consume esos insets. Se comprueba en el emulador, también con el teclado abierto. |
| R8 elimina los serializadores de los destinos | `assembleRelease` en cada PR y abrir la app release una vez en el PR 3. |
| Los tests instrumentados no se ejecutan en CI | Ejecutarlos en local antes de abrir el PR 3 e indicarlo en la plantilla. |

## Lo que **no** está en este spec

- Precisión del conversor con importes muy grandes.
- Divisa base seleccionable.
- Variación, búsqueda o filtro en la lista.
- Favoritos desde el detalle.
- Gestos, ejes y marcadores en el gráfico.
- Tema oscuro y color dinámico.
- Persistencia tras la muerte del proceso y deep links.
- Observación reactiva de tasas, TTL y WorkManager.
- Tests instrumentados en CI.

Cada uno de estos puntos irá en su propio spec o PR.
