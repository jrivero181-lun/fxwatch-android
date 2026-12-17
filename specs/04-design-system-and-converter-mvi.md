# SPEC 04 — Design system y conversor MVI

> **Status:** Implementado
> **Depends on:** SPEC 02, SPEC 03
> **Date:** 2026-12-15
> **Objective:** Crear `:core:designsystem` con la paleta FxWatch e implementar `:feature:converter` con MVI (intent, estado, reducer puro y efectos), escribiendo primero los tests del reducer.

## Por qué existe este spec

El dominio y los datos están completos, pero ninguna feature tiene pantalla.
La petición original cubre design system, rates, converter y navegación: es demasiado para un spec y un PR.
Se divide en dos: este spec (PR 1) crea el design system y el conversor; el SPEC 05 (PR 2) hará rates, el detalle con histórico y la navegación.
El conversor va primero porque solo necesita casos de uso que ya existen y no depende de la navegación.

## Alcance

**Dentro:**

- Módulo `:core:designsystem`: `FxWatchTheme`, colores, tipografía Inter, formas y los componentes `AmountField`, `ErrorState` y `LoadingState`, con previews.
- Fuente Inter (OFL) empaquetada en `res/font`, con su licencia.
- `fxwatch.android.feature` añade `:core:designsystem` a todas las features.
- `:feature:converter` en MVI: `ConverterIntent`, `ConverterAction`, `ConverterState`, `ConverterEffect`, `ConverterReducer`, `ConverterViewModel`, `ConverterRoute` y `ConverterScreen` con previews.
- Tests puros del reducer, escritos antes que el reducer, y tests del ViewModel con Turbine y `runTest`.
- Actualización de `README.md`.
- Simplificación de `CLAUDE.md`: el detalle de cada capa pasa a `core/CLAUDE.md` y `feature/CLAUDE.md`, y la raíz queda como índice con las reglas globales.
- PR `feat(converter): design system and MVI converter`.

**Fuera de alcance (para specs futuros):**

- `RateRow`. Entra en el SPEC 05 con `:feature:rates`, su primer consumidor.
- `:feature:rates`, detalle con histórico y navegación type-safe con Navigation Compose (SPEC 05).
- Cambios en `:app`: sigue con `Greeting` y `app/ui/theme` hasta el SPEC 05.
- Tabla comparativa MVVM (rates) vs MVI (converter). Se entrega al cerrar el SPEC 05, cuando existan los dos lados.
- Tema oscuro y color dinámico (Material You).
- Decimales propios de cada divisa (JPY 0, etc.).
- Persistencia del estado del conversor (`SavedStateHandle` o DataStore).
- Copiar el resultado al portapapeles.
- Tests de UI con Compose y módulos `@TestInstallIn`.

## Modelo de datos

Este spec no cambia el dominio, la base de datos ni la red.
Reutiliza `GetCurrenciesUseCase`, `GetLatestRatesUseCase` y `ConvertAmountUseCase`.

### Design system (`:core:designsystem`, `com.dev.fxwatch.core.designsystem`)

Paleta (`lightColorScheme`, semilla `#006A60`, sin color dinámico):

| Rol | Valor |
| --- | --- |
| `primary` | `#006A60` |
| `onPrimary` | `#FFFFFF` |
| `secondaryContainer` | `#CCE8E2` |
| `onSecondaryContainer` | `#05201C` |
| `surface` | `#F4FBF8` |
| `surfaceContainer` | `#E9EFED` |
| `onSurface` | `#161D1C` |
| `onSurfaceVariant` | `#3F4947` |
| `outline` | `#6F7977` |
| `outlineVariant` | `#BEC9C6` |
| `error` (baja) | `#BA1A1A` |
| `success` (sube, extendido) | `#146C2E` |

```kotlin
@Immutable
data class ExtendedColors(val success: Color)

val LocalExtendedColors = staticCompositionLocalOf { ExtendedColors(success = Color.Unspecified) }

@Composable
fun FxWatchTheme(content: @Composable () -> Unit)

object FxWatchTheme {
    val extendedColors: ExtendedColors @Composable get() = LocalExtendedColors.current
}
```

- Tipografía: la escala `Typography()` de Material 3 con `FontFamily` Inter en todos los estilos (Regular 400, Medium 500, SemiBold 600).
- Formas: `small = 8.dp` (chips), `medium = 16.dp` (tarjetas). Los botones usan la forma completa por defecto de Material 3.
- Roles no listados en la paleta usan los valores por defecto de `lightColorScheme`.

Componentes (`component/`):

```kotlin
@Composable
fun AmountField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier)

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier)

@Composable
fun LoadingState(modifier: Modifier = Modifier)
```

- `AmountField`: `OutlinedTextField` de una línea con `KeyboardType.Decimal`. No valida: la validación es del reducer.
- `ErrorState`: mensaje centrado y botón "Reintentar".
- `LoadingState`: `CircularProgressIndicator` centrado.
- Cada componente tiene al menos un `@Preview` envuelto en `FxWatchTheme`.

### Conversor (`:feature:converter`, `com.dev.fxwatch.feature.converter`)

```kotlin
// Lo que envía la UI
sealed interface ConverterIntent : ConverterAction {
    data class AmountChanged(val text: String) : ConverterIntent
    data class SelectFrom(val code: String) : ConverterIntent
    data class SelectTo(val code: String) : ConverterIntent
    data object SwapCurrencies : ConverterIntent
    data object Retry : ConverterIntent
}

// Todo lo que entra al reducer: intents y resultados de la carga
sealed interface ConverterAction {
    data object LoadStarted : ConverterAction
    data class Loaded(
        val currencies: List<Currency>,
        val rates: List<ExchangeRate>,
        val refreshError: DomainError.Data?,
    ) : ConverterAction
    data class LoadFailed(val error: DomainError) : ConverterAction
}

data class ConverterState(
    val isLoading: Boolean = true,
    val loadError: DomainError? = null,
    val currencies: List<Currency> = emptyList(),
    val rates: List<ExchangeRate> = emptyList(),
    val from: String = "EUR",
    val to: String = "USD",
    val amountInput: String = "",
    val result: BigDecimal? = null,
    val conversionError: DomainError.Validation? = null,
)

sealed interface ConverterEffect {
    data class ShowRefreshError(val error: DomainError.Data) : ConverterEffect
    data object HideKeyboard : ConverterEffect
}

data class ConverterUpdate(val state: ConverterState, val effects: List<ConverterEffect> = emptyList())

class ConverterReducer @Inject constructor(private val convertAmount: ConvertAmountUseCase) {
    fun reduce(state: ConverterState, action: ConverterAction): ConverterUpdate
}
```

Todo el contrato (`ConverterIntent`, `ConverterAction`, `ConverterState`, `ConverterEffect`, `ConverterUpdate`) vive en `ConverterContract.kt`.

Reglas del reducer:

| Acción | Estado | Efectos |
| --- | --- | --- |
| `LoadStarted` | `isLoading = true`, `loadError = null` | — |
| `Loaded` | `isLoading = false`, guarda `rates` y las `currencies` con tasa (las `quote` de `rates` más la base), recalcula `result` | `ShowRefreshError` si `refreshError != null` |
| `LoadFailed` | `isLoading = false`, `loadError = error` | — |
| `AmountChanged(text)` | Si `text` es válido: `amountInput = text` y recalcula. Si no, estado sin cambios | — |
| `SelectFrom(code)` / `SelectTo(code)` | Cambia la divisa y recalcula | `HideKeyboard` |
| `SwapCurrencies` | Intercambia `from` y `to` y recalcula | `HideKeyboard` |
| `Retry` | Sin cambios (el ViewModel relanza la carga) | — |

- Entrada válida: vacía, o hasta 12 dígitos enteros, un separador opcional (`,` o `.`) y hasta 2 decimales. No hay estado de error de entrada: lo inválido se ignora.
- Recalcular: con `amountInput` vacío o sin `rates`, `result = null` y `conversionError = null`. Si no, parsea a `BigDecimal` (`,` se trata como `.`) y llama a `ConvertAmountUseCase`. `Success` rellena `result`; `Failure` con `Validation` rellena `conversionError`.
- El reducer no redondea. `result` conserva la precisión de `DECIMAL64`.

ViewModel:

```kotlin
@HiltViewModel
class ConverterViewModel @Inject constructor(
    private val getCurrencies: GetCurrenciesUseCase,
    private val getLatestRates: GetLatestRatesUseCase,
    private val reducer: ConverterReducer,
) : ViewModel() {
    val state: StateFlow<ConverterState>
    val effects: Flow<ConverterEffect> // Channel<ConverterEffect>(Channel.BUFFERED).receiveAsFlow()
    fun onIntent(intent: ConverterIntent)
}
```

- `init` y `Retry` lanzan la carga: `LoadStarted`, después `getCurrencies()` y `getLatestRates("EUR")` en paralelo (`async`).
- Si las dos son `Success`: `Loaded` con el primer `refreshError` no nulo de las dos. Si alguna es `Failure`: `LoadFailed` con el primer error.
- Cada acción pasa por `reducer.reduce`; el estado se actualiza con `MutableStateFlow.update` y los efectos se envían al `Channel`.

UI:

- `ConverterRoute()`: obtiene el ViewModel con `hiltViewModel()`, lee el estado con `collectAsStateWithLifecycle()` y recoge los efectos en un `LaunchedEffect` con `repeatOnLifecycle(STARTED)`. `ShowRefreshError` muestra un `Snackbar`; `HideKeyboard` llama a `LocalFocusManager.current.clearFocus()`.
- `ConverterScreen(state, snackbarHostState, onIntent)`: sin estado propio. `LoadingState` si carga, `ErrorState` si `loadError`, y si no: `AmountField`, dos `CurrencyPicker` ("Desde" y "Hacia"), botón de intercambio y resultado.
- `CurrencyPicker`: `ExposedDropdownMenuBox` con código y nombre de cada divisa.
- Resultado: `result` con 2 decimales, `RoundingMode.HALF_EVEN`, y separadores del `Locale` del dispositivo, seguido del código `to`. Con `conversionError` se muestra su mensaje.
- `DomainError` se traduce a `@StringRes` con un `when` exhaustivo en la feature (`ConverterFormatting.kt`, junto al formateo del importe).
- Previews de `ConverterScreen`: cargando, error y conversión con resultado.

Archivos nuevos:

- `core/designsystem/build.gradle.kts`
- `core/designsystem/LICENSE-Inter.txt`
- `core/designsystem/src/main/res/font/inter_regular.ttf`
- `core/designsystem/src/main/res/font/inter_medium.ttf`
- `core/designsystem/src/main/res/font/inter_semibold.ttf`
- `core/designsystem/src/main/kotlin/com/dev/fxwatch/core/designsystem/theme/Color.kt`
- `core/designsystem/src/main/kotlin/com/dev/fxwatch/core/designsystem/theme/Type.kt`
- `core/designsystem/src/main/kotlin/com/dev/fxwatch/core/designsystem/theme/Shape.kt`
- `core/designsystem/src/main/kotlin/com/dev/fxwatch/core/designsystem/theme/Theme.kt`
- `core/designsystem/src/main/kotlin/com/dev/fxwatch/core/designsystem/component/AmountField.kt`
- `core/designsystem/src/main/kotlin/com/dev/fxwatch/core/designsystem/component/ErrorState.kt`
- `core/designsystem/src/main/kotlin/com/dev/fxwatch/core/designsystem/component/LoadingState.kt`
- `feature/converter/src/main/kotlin/com/dev/fxwatch/feature/converter/ConverterContract.kt`
- `feature/converter/src/main/kotlin/com/dev/fxwatch/feature/converter/ConverterReducer.kt`
- `feature/converter/src/main/kotlin/com/dev/fxwatch/feature/converter/ConverterViewModel.kt`
- `feature/converter/src/main/kotlin/com/dev/fxwatch/feature/converter/ConverterScreen.kt`
- `feature/converter/src/main/kotlin/com/dev/fxwatch/feature/converter/CurrencyPicker.kt`
- `feature/converter/src/main/kotlin/com/dev/fxwatch/feature/converter/ConverterFormatting.kt`
- `feature/converter/src/main/res/values/strings.xml`
- `feature/converter/src/main/res/drawable/ic_swap.xml`
- `feature/converter/src/test/kotlin/com/dev/fxwatch/feature/converter/ConverterReducerTest.kt`
- `feature/converter/src/test/kotlin/com/dev/fxwatch/feature/converter/ConverterViewModelTest.kt`
- `specs/04-design-system-and-converter-mvi.md`
- `core/CLAUDE.md`
- `feature/CLAUDE.md`

Archivos modificados:

- `settings.gradle.kts`
- `build-logic/convention/src/main/kotlin/AndroidFeatureConventionPlugin.kt`
- `CLAUDE.md`
- `README.md`

Total: 29 archivos, por debajo del límite de 30 por PR. No cabe ningún archivo más: si hace falta otro, se fusiona contenido en uno existente.

### Reparto de `CLAUDE.md`

| Archivo | Contenido |
| --- | --- |
| `CLAUDE.md` (raíz) | Estado del proyecto en pocas líneas, mapa de módulos (una línea por módulo), dirección de dependencias, build setup, reglas del proyecto, comandos y punteros a los otros archivos. |
| `core/CLAUDE.md` | Decisiones y convenciones de `:core:domain`, `:core:testing`, `:core:network`, `:core:database`, `:core:data` y `:core:designsystem`. |
| `feature/CLAUDE.md` | Reglas comunes de las features (ViewModel, `hiltViewModel()`, tests con fakes y `MainDispatcherRule`), MVVM + UDF en rates y el contrato MVI del conversor. |
| `build-logic/CLAUDE.md` | Sin cambios. |

- Ninguna regla o decisión actual se pierde: o queda en la raíz, o se mueve a un archivo de referencia.
- Las reglas que aplican a todo el repo (Hilt con KSP, inyección por constructor, versiones en el catálogo, commits, comando final) se quedan en la raíz.
- Se eliminan las redundancias y la redacción se condensa sin quitar el porqué de cada decisión.

## Plan de implementación

1. **Módulo `:core:designsystem`.** Crear `build.gradle.kts` con `fxwatch.android.library` y `fxwatch.android.compose`, namespace `com.dev.fxwatch.core.designsystem`, e `include` en `settings.gradle.kts`. Añadir las tres TTF de Inter y `LICENSE-Inter.txt`. Crear `Color.kt`, `Type.kt`, `Shape.kt` y `Theme.kt` con `FxWatchTheme` y `ExtendedColors`. Verificar con `:core:designsystem:assembleDebug`.
2. **Componentes.** Crear `AmountField`, `ErrorState` y `LoadingState` con sus previews. Verificar con `:core:designsystem:assembleDebug` y revisando las previews en Android Studio.
3. **Feature depende del design system.** Añadir `implementation(project(":core:designsystem"))` en `AndroidFeatureConventionPlugin`. Verificar con `assembleDebug`.
4. **Contrato y tests del reducer.** Crear `ConverterContract.kt` y un `ConverterReducer` cuyo `reduce` devuelve el estado sin cambios. Escribir `ConverterReducerTest` (tests puros, sin corrutinas ni `runTest`, con `ConvertAmountUseCase` real y builders de tasas y divisas). Confirmar que fallan con `:feature:converter:testDebugUnitTest`.
5. **Reducer.** Implementar `ConverterReducer.reduce` según la tabla de reglas hasta que pasen todos los tests del paso 4.
6. **ViewModel.** Crear `ConverterViewModel` con `StateFlow`, `Channel` de efectos y carga en paralelo. Escribir `ConverterViewModelTest` con `MainDispatcherRule`, `FakeRatesRepository`, casos de uso reales, Turbine y `runTest`. Verificar con `:feature:converter:testDebugUnitTest`.
7. **UI.** Crear `ConverterFormatting.kt`, `strings.xml`, `ic_swap.xml`, `CurrencyPicker`, `ConverterScreen` con previews y `ConverterRoute`. Verificar con `assembleDebug` y las previews.
8. **Documentación y PR.** Simplificar `CLAUDE.md` según la tabla "Reparto de `CLAUDE.md`": mover el detalle por capa a `core/CLAUDE.md` y `feature/CLAUDE.md` y dejar la raíz como índice con punteros. Incluir lo nuevo de este spec: `:core:designsystem` en `core/CLAUDE.md`, y el conversor hecho y las reglas MVI en `feature/CLAUDE.md`. Contrastar el `CLAUDE.md` antiguo, sección a sección, con los tres archivos nuevos para confirmar que no se pierde nada. Actualizar `README.md`. Abrir el PR `feat(converter): design system and MVI converter` siguiendo la plantilla.

## Criterios de aceptación

- [x] `./gradlew ktlintCheck detekt testDebugUnitTest` termina con éxito.
- [x] `./gradlew assembleDebug assembleRelease` termina con éxito.
- [x] `:core:designsystem` existe y `FxWatchTheme` usa exactamente los 11 roles de la tabla y `success = #146C2E` en `ExtendedColors`.
- [x] `FxWatchTheme` no usa `dynamicLightColorScheme` ni `darkColorScheme`.
- [x] Todos los estilos de `Typography` usan la `FontFamily` Inter cargada desde `res/font`.
- [x] `AmountField`, `ErrorState`, `LoadingState` y `ConverterScreen` tienen al menos un `@Preview` cada uno.
- [x] `:feature:converter` no depende de `:core:data`, `:core:network` ni `:core:database`.
- [x] `ConverterReducer` no importa `kotlinx.coroutines` ni `androidx`.
- [x] `ConverterReducerTest` no usa `runTest` ni dispatchers, y su commit es anterior al de la implementación del reducer.
- [x] Test: `Loaded` con `refreshError` deja `isLoading = false`, guarda las tasas y emite un `ShowRefreshError`.
- [x] Test: `Loaded` sin `refreshError` no emite efectos.
- [x] Test: `Loaded` deja en `currencies` solo las divisas con tasa, base incluida.
- [x] Test: `LoadFailed` deja `isLoading = false` y `loadError` con el error.
- [x] Test: `AmountChanged("10,5")` con EUR→USD a 1.1 deja `result = 11.55`.
- [x] Test: `AmountChanged("1.234")` y `AmountChanged("abc")` no cambian el estado.
- [x] Test: `AmountChanged("")` deja `result = null` y `conversionError = null`.
- [x] Test: `SwapCurrencies` intercambia `from` y `to`, recalcula y emite `HideKeyboard`.
- [x] Test: `SelectFrom` y `SelectTo` recalculan y emiten `HideKeyboard`.
- [x] Test: una divisa sin tasa deja `result = null` y `conversionError = RateUnavailable`.
- [x] Test ViewModel: el estado inicial es `isLoading = true` y tras la carga contiene tasas y divisas.
- [x] Test ViewModel: con `refreshError` en el fake, `effects` emite un único `ShowRefreshError`.
- [x] Test ViewModel: con `error` en el fake, el estado tiene `loadError`; tras quitar el error, `Retry` carga los datos.
- [x] Test ViewModel: `SwapCurrencies` emite `HideKeyboard` por `effects`.
- [x] `:app` no cambia en este PR.
- [x] El `CLAUDE.md` raíz tiene 70 líneas o menos (hoy tiene 124) y enlaza a `core/CLAUDE.md`, `feature/CLAUDE.md` y `build-logic/CLAUDE.md`.
- [x] Cada decisión del `CLAUDE.md` anterior aparece en la raíz o en uno de los archivos de referencia.
- [x] Existe un PR titulado `feat(converter): design system and MVI converter` con 30 archivos o menos.

## Decisiones

**Sí: dividir la petición en SPEC 04 (design system + converter) y SPEC 05 (rates + navegación).**
Cada spec corresponde a uno de los dos PRs pedidos.
El conversor no necesita navegación ni `RateRow`, así que puede ir primero.
Se descartan un solo spec con dos PRs y tres specs separados.

**Sí: `:core:designsystem` añadido por `fxwatch.android.feature`.**
Las dos features usan el mismo tema y componentes.
Añadirlo en la convención evita repetirlo en cada `build.gradle.kts`.
Se descarta declararlo módulo a módulo.

**Sí: `success` como color extendido en `LocalExtendedColors`.**
Material 3 no tiene rol para "sube".
Un `CompositionLocal` lo expone con el mismo patrón que `MaterialTheme.colorScheme`.
Se descarta reutilizar `tertiary` para ese significado.

**Sí: Inter en TTF dentro de `res/font`.**
Funciona offline y en las previews.
Cuesta unos 300 KB y cuatro archivos del PR.
Se descartan Google Fonts descargables y posponer la fuente.

**Sí: solo tema claro, sin color dinámico.**
La paleta solo define el esquema claro.
Sin color dinámico la identidad de FxWatch se mantiene.
Se descarta derivar un tema oscuro sin paleta aprobada.

**Sí: `RateRow` en el SPEC 05.**
Su único consumidor es `:feature:rates`.
Crearlo ahora sería una abstracción sin uso.
Se descarta incluirlo en este PR.

**Sí: reducer que devuelve `ConverterUpdate(state, effects)`.**
Estado y efectos se prueban juntos con funciones puras.
El ViewModel solo despacha acciones, actualiza el `StateFlow` y envía los efectos al `Channel`.
Se descartan efectos decididos en el ViewModel y efectos dentro del estado.

**Sí: `ConverterAction` incluye los intents y los resultados de carga.**
El reducer tiene una sola entrada para todo cambio de estado.
La UI solo puede enviar `ConverterIntent`, no acciones internas.
Se descarta un segundo reducer para los resultados.

**Sí: `ConvertAmountUseCase` dentro del reducer.**
El caso de uso es puro y síncrono, así que el reducer sigue siendo puro.
Los tests lo usan real, sin mocks.
Se descarta calcular la conversión en el ViewModel.

**Sí: tasas con base EUR cargadas una vez, con cruce para cualquier par.**
`ConvertAmountUseCase` ya resuelve el cruce con la base como tasa 1.
Una sola llamada de red sirve todas las combinaciones.
Se descarta recargar al cambiar la divisa origen.

**Sí: `amountInput` como texto crudo; lo inválido se ignora.**
Así el campo conserva lo que escribe el usuario (`10,`), algo imposible con un `BigDecimal`.
No hace falta un estado de error de entrada.
Se descarta mostrar error en `AmountField`.

**Sí: resultado siempre con 2 decimales, `HALF_EVEN`, en la UI.**
Redondear para mostrar es responsabilidad de la presentación, según `CLAUDE.md`.
Dos decimales fijos son lo más simple para este PR.
Se descartan los decimales propios de cada divisa.

**Sí: efectos `ShowRefreshError` y `HideKeyboard`.**
El aviso de caché se muestra una vez, no en cada recomposición.
Ocultar el teclado al cambiar o intercambiar divisas deja ver el resultado.
Se descarta copiar al portapapeles.

**No: estado en `SavedStateHandle`.**
Tras la muerte del proceso el conversor empieza vacío con EUR→USD.
Es menos código y nadie lo ha pedido.
Puede ir en otro spec.

**No: cambios en `:app`.**
La navegación y el punto de entrada llegan en el SPEC 05.
El conversor se revisa en previews y tests.
Se descarta conectar `MainActivity` de forma provisional.

**Sí: `CLAUDE.md` anidados en `core/` y `feature/` como referencia.**
Claude Code carga un `CLAUDE.md` anidado solo al trabajar en esa carpeta, así que la raíz pesa menos en cada sesión.
Ya existe el precedente de `build-logic/CLAUDE.md`, y dos archivos caben en el límite de 30.
Se descartan un `CLAUDE.md` por módulo (6 archivos, superaría el límite) y una carpeta `docs/`, que no se carga sola.

**Sí: tabla MVVM vs MVI al cerrar el SPEC 05.**
Comparar requiere código real de `:feature:rates`.
Se descarta compararlo con un diseño que aún no existe.

## Riesgos

| Riesgo | Mitigación |
| --- | --- |
| La API no tiene EUR o USD como divisa | Si falta la tasa, `conversionError = RateUnavailable` y la UI muestra el mensaje. El usuario elige otra divisa. |
| `ExposedDropdownMenuBox` con más de 150 divisas es incómodo | Aceptable en este PR. Un buscador irá en otro spec si hace falta. |
| Las TTF de Inter hacen crecer el APK | Solo tres pesos estáticos. R8 no las elimina, pero el coste es ~300 KB. |
| Un `Channel` pierde efectos si no hay colector | `Channel.BUFFERED` los guarda hasta que la UI vuelve a `STARTED`. |
| Recalcular en cada tecla es lento | `ConvertAmountUseCase` es síncrono y opera sobre una lista ya cargada. |

## Lo que **no** está en este spec

- `RateRow`, `:feature:rates`, detalle con histórico y navegación.
- Cambios en `:app`.
- Tabla comparativa MVVM vs MVI.
- Tema oscuro y color dinámico.
- Decimales propios de cada divisa.
- Persistencia del estado del conversor.
- Copiar el resultado al portapapeles.
- Tests de UI y módulos `@TestInstallIn`.

Cada uno de estos puntos irá en su propio spec.
