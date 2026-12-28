# SPEC 06 — Rediseño de tasas y conversor

> **Status:** Implemented
> **Depends on:** SPEC 03, SPEC 04, SPEC 05
> **Date:** 2026-12-18
> **Objective:** Adaptar las pantallas de tasas, detalle y conversor al nuevo diseño, con base USD, búsqueda de monedas y filtro de favoritas.

## Por qué existe este spec

Ya hay diseño para las pantallas que los SPEC 04 y 05 maquetaron sin referencia.
El diseño tiene cuatro pantallas. Este spec cubre solo dos: "2 · Inicio (tasas y favoritas)" y "3 · Convertir (MVI)".
El diseño también cambia el comportamiento: base USD, buscador, filtro de favoritas y montos rápidos.
Algunos elementos del boceto dependen de login, flavors o perfil, que no existen. Se omiten hasta su spec.

Los archivos de diseño están fuera del repositorio: "FxWatch especificación de pantallas.md", "FxWatch · esqueleto de pantallas.html" y sus PNG.
Las medidas necesarias están copiadas en este spec.

## Alcance

**Dentro:**

- Base USD en la lista, el detalle y la carga del conversor.
- Nombres de moneda en el idioma del dispositivo.
- Lista: cabecera nueva, buscador, chips "Todas" y "Favoritas", y fila rediseñada.
- Detalle: cabecera, chips, tasa, gráfico y botón con el estilo nuevo.
- Conversor: tarjetas "Envías" y "Recibes", botón circular de intercambio, línea de tasa y montos rápidos.
- Elección de divisa en una hoja inferior.
- Barra inferior con las pestañas "Inicio" y "Convertir" y los iconos del diseño.
- Ajustes de tipografía y de color de fondo en `:core:designsystem`.
- Tests de UI instrumentados de la lista y del conversor.
- Actualización de los `CLAUDE.md` y de `README.md`.

**Fuera de alcance (para specs futuros):**

- Pantallas de Login y de Perfil, y la pestaña Perfil.
- Saludo "Hola, Emily", distintivo DEV/QA/MOCK y flavors.
- Notas al pie del boceto.
- Variación diaria en la lista.
- Fecha de actualización en la cabecera.
- Búsqueda dentro de la hoja de divisas del conversor.
- Pantalla propia de favoritas.
- Base seleccionable.
- Tema oscuro y sus previews.
- Precisión del conversor con importes muy grandes y errores de favoritos mapeados en `RatesViewModel`. Cada uno va en su PR `fix:`.
- Paginación, skeletons y Baseline Profile.
- Textos de `:core:designsystem` como recursos.

## Modelo de datos

La base de datos, la red y los contratos de los repositorios no cambian.

### Base USD

- `RATES_BASE` pasa de `"EUR"` a `"USD"` en `RatesViewModel`, `RateDetailViewModel` y `ConverterViewModel`.
- Los textos con EUR pasan a USD: título del detalle, línea de tasa y mensaje de `SameCurrency`.
- Las filas EUR ya guardadas en Room se quedan. No estorban y no hace falta una migración.

### Nombres de moneda (`:core:domain` y `:core:data`)

```kotlin
class GetCurrenciesUseCase @Inject constructor(
    private val ratesRepository: RatesRepository,
    private val locale: Provider<Locale>,
)
```

- El caso de uso sustituye `Currency.name` por el nombre de `java.util.Currency` en el idioma de `locale.get()`, con la primera letra en mayúscula.
- Solo se aplica a `CurrencyType.FIAT`.
- Si Java no conoce el código o devuelve el propio código como nombre, se mantiene el nombre de la API.
- `LocaleModule`, en `:core:data`, provee `Locale.getDefault()` sin scope, igual que `ClockModule`.

### Búsqueda (`:core:domain`)

```kotlin
class MatchesCurrencyQueryUseCase @Inject constructor() {
    operator fun invoke(query: String, code: String, name: String): Boolean
}
```

- Es `true` si el código o el nombre contienen la consulta.
- Ignora mayúsculas, acentos y espacios al principio y al final.
- Una consulta vacía o en blanco siempre coincide.

### Design system (`:core:designsystem`)

**Color.** `background` y `onBackground` toman los valores de `surface` (`#F4FBF8`) y `onSurface` (`#161D1C`). Hoy `Scaffold` usa el fondo por defecto de Material, que no es el del diseño.

**Tipografía.** Solo cambian estos estilos:

| Estilo | Valor | Uso |
| --- | --- | --- |
| `displaySmall` | 34 sp, peso 600, cifras tabulares | Importes del conversor y tasa del detalle |
| `headlineSmall` | 24 sp, peso 600 | Títulos de pantalla |
| `titleMedium` | 15 sp, peso 500 | Nombre y valor de la fila |
| `titleSmall` | 13 sp, peso 500 | Etiquetas "Buscar moneda" y "Monto rápido" |
| `bodyMedium` | 13 sp, peso 400 | Texto secundario |

`labelLarge` (14 sp, peso 500) ya coincide con los chips.

**Componentes.**

```kotlin
@Composable
fun FxWatchTopBar(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null)

@Composable
fun FxWatchFilterChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier)
```

- `FxWatchTopBar` mantiene su firma. El título usa `headlineSmall` y el margen lateral es de 20 dp.
- `FxWatchFilterChip` tiene radio de 8 dp. Activo: fondo `secondaryContainer` y texto `onSecondaryContainer`. Inactivo: fondo transparente, borde `outline` y texto `onSurfaceVariant`. No lleva icono de selección.
- `AmountField` se borra, porque el conversor era su único consumidor.

### Lista (`com.dev.fxwatch.feature.rates.list`)

```kotlin
enum class RatesFilter { ALL, FAVORITES }

data class RatesUiState(
    // campos actuales sin cambios
    val filter: RatesFilter = RatesFilter.ALL,
    val query: String = "",
)

class RatesViewModel {
    val state: StateFlow<RatesUiState>
    var query: String // mutableStateOf, private set
    fun onQueryChange(query: String)
    fun onFilterSelected(filter: RatesFilter)
    // funciones actuales sin cambios
}
```

- `state.rates` contiene solo las filas que cumplen el filtro y la búsqueda a la vez.
- El orden no cambia: favoritas primero y, dentro de cada grupo, por código.
- El filtrado es local y sin debounce.
- `loadError` y `refreshError` dependen de las tasas cargadas, no de las filtradas.
- El filtro y la búsqueda se conservan al refrescar, al reintentar y al cambiar de pestaña.
- `RatesViewModel.query` es estado de snapshot (`mutableStateOf`) para el campo de texto, que debe recibir cada carácter en el mismo frame. Un `StateFlow`, aunque sea aparte, llega un frame tarde a través de `collectAsStateWithLifecycle` y un teclado con composición puede perder o reordenar pulsaciones.
- `RatesUiState.query` es la búsqueda ya aplicada a `rates`. La pantalla la usa para saber cuándo cambió la lista, nunca para pintar el campo.

**Maquetación, de arriba abajo:**

| Elemento | Detalle |
| --- | --- |
| Título | "Tasas de hoy" en `FxWatchTopBar` |
| Estado de los datos | "Base USD · disponible sin conexión", `bodyMedium`, `onSurfaceVariant` |
| Banners | Los `WarningBanner` actuales, debajo del estado de los datos |
| Buscador | Etiqueta "Buscar moneda" y campo de 48 dp en forma de píldora, fondo `surfaceContainer`, sin borde, ejemplo "EUR, peso, yen…" |
| Chips | "Todas" y "Favoritas", de 32 dp de alto, con 8 dp de separación |
| Filas | Margen lateral de 20 dp y separador `outlineVariant` |

**Fila:**

- Código con 44 dp de ancho mínimo, 13 sp, peso 600 y color `primary`.
- Nombre en `titleMedium`, en una línea con puntos suspensivos.
- Valor en `titleMedium` con peso 600 y cifras tabulares, con la regla actual de `formatRate`.
- Estrella de 20 dp en color `primary`, rellena o de contorno, con área táctil de 48 dp.
- La fila no reserva hueco para la variación.

**Comportamiento:**

- El estado de los datos y los banners son los primeros elementos de la `LazyColumn` y se desplazan con ella. El buscador y los chips son un `stickyHeader`: quedan fijos al desplazar. Así, en horizontal o con el teclado abierto, la lista siempre tiene espacio y se puede deslizar para refrescar.
- Durante la carga y con `loadError` solo se ven el título y el estado correspondiente.
- Cambiar el filtro o la búsqueda lleva la lista al principio, cuando `state` ya refleja el cambio (`state.filter` y `state.query`). Volver a la pestaña o marcar una favorita mantiene la posición, como hoy.
- Con "Favoritas" activo, quitar una favorita retira su fila al momento.
- Sin resultados de búsqueda: "No hay monedas que coincidan con «%1$s»."
- "Favoritas" sin ninguna marcada y sin búsqueda: "Aún no tienes monedas favoritas." Si `favoriteError` no es `null`, solo se ve el banner.
- Los mensajes de lista vacía son un elemento de la `LazyColumn`, así que se puede deslizar para refrescar.

### Detalle (`com.dev.fxwatch.feature.rates.detail`)

El estado y el ViewModel no cambian, salvo la base.

- Cabecera con flecha de volver y título "USD / COP".
- Margen lateral de 20 dp.
- `PeriodSelector` usa `FxWatchFilterChip`.
- El valor de la tasa va en `displaySmall`, con "1 USD" encima y el código de la otra divisa en `primary` a su derecha.
- La variación y las fechas se mantienen debajo.
- `RateChart` va dentro de una tarjeta con borde `outlineVariant`, radio de 16 dp y 16 dp de margen interior.
- Botón "Convertir" a todo el ancho y de 48 dp de alto.

### Conversor (`:feature:converter`)

```kotlin
sealed interface ConverterIntent : ConverterAction {
    // intents actuales sin cambios
    data class SelectQuickAmount(val amount: Int) : ConverterIntent
}

data class ConverterState(
    // campos actuales sin cambios, salvo estos valores iniciales
    val from: String = "USD",
    val to: String = "COP",
    val amountInput: String = "100",
    val rate: BigDecimal? = null,
) {
    val selectedQuickAmount: Int?
}
```

- `rate` es lo que vale una unidad de `from` en `to`. El reducer la calcula con `ConvertAmountUseCase` al cargar y al cambiar de divisa, aunque no haya importe.
- `SelectQuickAmount` escribe el monto en `amountInput`, recalcula y emite `HideKeyboard`.
- Los montos rápidos son 50, 100, 500 y 1000.
- `selectedQuickAmount` es el monto rápido con el mismo valor numérico que `amountInput`, o `null`. Con `100,00` también queda seleccionado el 100.
- `initialTo` sigue cambiando solo `to`. Desde el detalle de EUR se abre 100 USD → EUR.

**Maquetación, de arriba abajo:**

| Elemento | Detalle |
| --- | --- |
| Título | "Convertir" en `FxWatchTopBar`, con flecha solo si se abre desde el detalle |
| Tarjeta "Envías" | Borde `outlineVariant`, radio de 16 dp, 16 dp de margen interior, importe editable en `displaySmall` |
| Intercambiar | Botón circular de 48 dp, fondo `primary`, icono vertical del diseño en `onPrimary` |
| Tarjeta "Recibes" | Fondo `surfaceContainer` sin borde, resultado en `displaySmall` y línea "1 USD = 3.912,5000 COP" en `bodyMedium` |
| Monto rápido | Etiqueta y `FxWatchFilterChip` de 36 dp de alto, con separador de miles del `Locale`. Saltan de línea si no caben |

**Comportamiento:**

- "Envías" sin foco muestra el importe con 2 decimales: `100,00`. Con foco muestra el texto escrito: `100`.
- Con el importe vacío, "Envías" muestra `0,00` en `onSurfaceVariant` como texto de ayuda. "Recibes" muestra `0,00` y mantiene la línea de tasa.
- Con `conversionError`, el mensaje sustituye al resultado y a la línea de tasa, en color `error`.
- El resultado ocupa una sola línea y reduce su tamaño si no cabe.
- La línea de tasa usa la misma regla que la lista: 4 decimales, o 4 cifras significativas por debajo de 1.
- El código de cada tarjeta es un botón de 16 sp, peso 600 y color `primary`, con una flecha pequeña y área táctil de 48 dp.
- Ese botón abre `CurrencyPickerSheet`, un `ModalBottomSheet` con código y nombre de cada divisa y la actual marcada. Elegir una cierra la hoja y envía `SelectFrom` o `SelectTo`.
- El contenido se desplaza en vertical y respeta el teclado.

### Navegación (`:app`)

- Las pestañas pasan a llamarse "Inicio" y "Convertir", con los iconos de casa y de flechas del diseño.
- `FxWatchBottomBar` usa `surfaceContainer` de fondo, 80 dp de alto, indicador `secondaryContainer`, y texto `onSurface` con peso 600 en la pestaña activa.
- Los destinos y el grafo no cambian.

### Archivos por PR

**PR 1 — `feat(core): USD base and localized currency names` (22 archivos)**

| Acción | Archivos |
| --- | --- |
| Nuevos | `core/data/.../di/LocaleModule.kt`, `specs/06-rates-and-converter-redesign.md` |
| Modificados en `:core:domain` | `GetCurrenciesUseCase.kt`, `GetCurrenciesUseCaseTest.kt` |
| Modificados en `:feature:rates` | `RatesViewModel.kt`, `RateDetailViewModel.kt`, `RateDetailScreen.kt` (previews), `RatesPreviewData.kt`, `strings.xml`, `TestData.kt`, `RatesViewModelTest.kt`, `RateDetailViewModelTest.kt` |
| Modificados en `:feature:converter` | `ConverterContract.kt`, `ConverterViewModel.kt`, `ConverterPreviewData.kt`, `ConverterReducerTest.kt`, `ConverterViewModelTest.kt` |
| Modificados en `:app` (androidTest) | `FakeRepositoryModule.kt`, `NavigationTest.kt` |
| Documentación | `CLAUDE.md`, `core/CLAUDE.md`, `feature/CLAUDE.md` |

**PR 2 — `feat(rates): redesign the rates list and detail with search` (25 archivos)**

| Acción | Archivos |
| --- | --- |
| Nuevos en `:core:domain` | `MatchesCurrencyQueryUseCase.kt`, `MatchesCurrencyQueryUseCaseTest.kt` |
| Nuevo en `:core:designsystem` | `component/FxWatchFilterChip.kt` |
| Nuevos en `:feature:rates` | `list/RatesHeader.kt`, `list/CurrencySearchField.kt`, `src/androidTest/.../list/RatesScreenTest.kt` |
| Modificados en `:core:designsystem` | `theme/Color.kt`, `theme/Type.kt`, `component/FxWatchTopBar.kt` |
| Modificados en `:feature:rates` | `RatesUiState.kt`, `RatesViewModel.kt`, `RatesRoute.kt`, `RatesScreen.kt`, `RateRow.kt`, `RateDetailScreen.kt`, `PeriodSelector.kt`, `RateChart.kt`, `RatesPreviewData.kt`, `strings.xml`, `RatesViewModelTest.kt` |
| Modificado en `build-logic` | `AndroidFeatureConventionPlugin.kt` |
| Documentación | `build-logic/CLAUDE.md`, `core/CLAUDE.md`, `feature/CLAUDE.md`, `specs/06-rates-and-converter-redesign.md` |

**PR 3 — `feat(converter): redesign the converter and the bottom bar` (27 archivos)**

| Acción | Archivos |
| --- | --- |
| Nuevos en `:feature:converter` | `AmountCard.kt`, `QuickAmounts.kt`, `CurrencyPickerSheet.kt`, `ConverterFormattingTest.kt`, `src/androidTest/.../ConverterScreenTest.kt` |
| Borrados | `ConversionResult.kt`, `CurrencyPicker.kt`, `core/designsystem/.../component/AmountField.kt` |
| Modificados en `:feature:converter` | `ConverterContract.kt`, `ConverterReducer.kt`, `ConverterScreen.kt`, `ConverterFormatting.kt`, `ConverterPreviewData.kt`, `strings.xml`, `ic_swap.xml`, `ConverterReducerTest.kt`, `ConverterViewModelTest.kt` |
| Modificados en `:app` | `FxWatchBottomBar.kt`, `strings.xml`, `ic_rates.xml`, `ic_converter.xml`, `NavigationTest.kt` |
| Documentación | `CLAUDE.md`, `core/CLAUDE.md`, `feature/CLAUDE.md`, `README.md`, `specs/06-rates-and-converter-redesign.md` |

Cada PR parte de `master` con el anterior ya fusionado.

## Plan de implementación

### PR 1: base USD y nombres

1. **Nombres de moneda.** Ampliar `GetCurrenciesUseCaseTest`, cambiar `GetCurrenciesUseCase` y crear `LocaleModule`. Adaptar los tests de ViewModel que construyen el caso de uso. Verificar con `testDebugUnitTest` y `assembleDebug`.
2. **Base USD.** Cambiar primero los tests y los fakes, y después `RATES_BASE`, los textos, las previews y el par inicial USD → COP. `FakeRepositoryModule` pasa a tasas USD e incluye COP. Verificar con `testDebugUnitTest` y `connectedDebugAndroidTest`.
3. **Documentación y PR.** Actualizar los `CLAUDE.md` y abrir el PR 1.

### PR 2: lista y detalle

4. **Design system.** Cambiar `Color.kt`, `Type.kt` y `FxWatchTopBar`, y crear `FxWatchFilterChip` con su preview. Verificar con `assembleDebug` y las previews.
5. **Búsqueda.** Escribir `MatchesCurrencyQueryUseCaseTest` y después el caso de uso.
6. **ViewModel de la lista.** Añadir a `RatesViewModelTest` los casos de filtro y búsqueda, y después implementarlos en `RatesUiState` y `RatesViewModel`.
7. **Pantalla de la lista.** Crear `RatesHeader` y `CurrencySearchField`, y rediseñar `RatesScreen` y `RateRow`. Añadir previews de lista vacía. Verificar en un emulador.
8. **Pantalla del detalle.** Rediseñar `RateDetailScreen`, `PeriodSelector` y `RateChart`. Verificar en un emulador.
9. **Tests de UI.** Añadir a `AndroidFeatureConventionPlugin` las dependencias de test de Compose que ya usa `:app`. Crear `RatesScreenTest`. Verificar con `connectedDebugAndroidTest`.
10. **Documentación y PR.** Actualizar los `CLAUDE.md` y abrir el PR 2.

### PR 3: conversor y barra inferior

11. **Reducer.** Añadir a `ConverterReducerTest` los casos de `rate`, `SelectQuickAmount` y `selectedQuickAmount`. Después cambiar `ConverterContract` y `ConverterReducer`, con `100` como importe inicial.
12. **Formateo.** Escribir `ConverterFormattingTest` y ampliar `ConverterFormatting.kt` con el importe sin foco, la tasa y los montos rápidos.
13. **Pantalla.** Crear `AmountCard`, `QuickAmounts` y `CurrencyPickerSheet`, y rediseñar `ConverterScreen`. Adaptar a la vez los selectores de `NavigationTest`. Borrar `ConversionResult`, `CurrencyPicker` y `AmountField`. Verificar en un emulador, con el teclado abierto.
14. **Barra inferior.** Cambiar textos, iconos y colores. Ajustar `NavigationTest`, porque "Convertir" pasa a ser pestaña y título a la vez.
15. **Tests de UI.** Crear `ConverterScreenTest`. Verificar con `connectedDebugAndroidTest`.
16. **Documentación y PR.** Actualizar los `CLAUDE.md` y `README.md`, y abrir el PR 3.

## Criterios de aceptación

**Comunes a los tres PRs**

- [x] `./gradlew ktlintCheck detekt testDebugUnitTest` termina con éxito.
- [x] `./gradlew lintDebug assembleDebug assembleRelease` termina con éxito.
- [x] `./gradlew connectedDebugAndroidTest` pasa en un emulador.
- [x] Cada PR tiene 30 archivos o menos y sigue la plantilla.

**PR 1**

- [x] Test: con `Locale` español, COP se llama "Peso colombiano".
- [x] Test: una criptomoneda y un código que Java no conoce mantienen el nombre de la API.
- [x] Test: la lista, el detalle y el conversor piden tasas con base `USD`.
- [x] Test: `ConverterViewModel` empieza en USD → COP, y con `initialTo = "EUR"` en USD → EUR.
- [x] La lista contiene EUR y no contiene USD.
- [x] Ningún texto de `:feature:rates` menciona EUR o euro como base.

**PR 2**

- [x] Test: "peso", "PESO" y " peso " coinciden con "Peso colombiano"; "japones" coincide con "Yen japonés"; "cop" coincide por código.
- [x] Test: una consulta en blanco coincide con cualquier moneda.
- [x] Test lista: con `FAVORITES`, `rates` solo contiene favoritas, y quitar una la retira.
- [x] Test lista: la búsqueda y el filtro se aplican a la vez.
- [x] Test lista: `onRefresh` conserva el filtro y la búsqueda.
- [x] Test lista: si un refresco falla con una búsqueda sin resultados, el error va a `refreshError` y `loadError` sigue en `null`.
- [x] `RatesScreenTest`: tocar un chip, escribir en el buscador y tocar una estrella llaman a su callback con el valor correcto.
- [x] `RatesScreenTest`: una lista vacía muestra el mensaje de búsqueda o el de favoritas según el caso.
- [x] En el emulador, cambiar de filtro con la lista desplazada la lleva al principio.
- [x] En el emulador, escribir rápido en el buscador no pierde caracteres.
- [x] `RatesScreenTest`: ampliar una búsqueda deja la lista al principio, aunque el texto llegue antes que las tasas filtradas.
- [x] `RatesScreenTest`: al desplazar la lista, el buscador sigue visible y el estado de los datos no.
- [x] El detalle muestra "USD / COP", chips nuevos, gráfico en tarjeta y botón de 48 dp.
- [x] El fondo de todas las pantallas es `#F4FBF8`.

**PR 3**

- [x] Test reducer: tras `Loaded`, con 100 USD → COP y tasa 3912.5, `result` es 391250 y `rate` es 3912.5.
- [x] Test reducer: con el importe vacío, `result` es `null` y `rate` mantiene su valor.
- [x] Test reducer: `SwapCurrencies` recalcula `rate` como tasa inversa.
- [x] Test reducer: `SelectQuickAmount(500)` deja `amountInput = "500"`, recalcula y emite `HideKeyboard`.
- [x] Test reducer: `selectedQuickAmount` es 100 con `100` y con `100,00`, y `null` con `101` o vacío.
- [x] `ConverterScreenTest`: el importe muestra 2 decimales sin foco y el texto escrito con foco.
- [x] `ConverterScreenTest`: intercambiar, tocar un monto rápido y elegir una divisa en la hoja envían su intent.
- [x] `ConverterScreenTest`: con el importe vacío se ven el resultado a cero y la línea de tasa.
- [x] `NavigationTest`: los cinco casos actuales siguen cubiertos con los textos nuevos.
- [x] La barra inferior tiene dos pestañas: "Inicio" y "Convertir".
- [x] `AmountField`, `CurrencyPicker` y `ConversionResult` ya no existen.
- [x] `README.md` marca como hechos la búsqueda en la lista y los layouts del diseño, y mantiene pendientes la variación, la fecha y la búsqueda en el conversor.

## Decisiones

**Sí: base USD en toda la app.**
Es la del diseño, y las tres pantallas comparten la misma caché.
Se descarta USD solo en la lista, porque el detalle y el conversor mostrarían otra referencia.

**No: variación diaria en la lista.**
Obliga a cambiar repositorio, consulta de Room y fakes.
La fila se maqueta sin ella y sin hueco reservado. Va en otro spec.

**No: elementos del boceto sin función detrás.**
El saludo, el distintivo, la pestaña Perfil y las notas al pie llegarán con login, flavors y perfil.
Se descartan versiones provisionales, que habría que deshacer.

**Sí: solo "Base USD · disponible sin conexión", sin fecha.**
Las tasas de una misma base pueden tener fechas distintas.
Decir "actualizado hoy" podría ser falso. La fecha queda para otro spec.

**Sí: nombre de moneda según el idioma, calculado en `GetCurrenciesUseCase`.**
La API solo los da en inglés, y el buscador debe encontrar el nombre que se ve.
Al hacerlo en el caso de uso, la lista y el conversor lo reciben sin duplicar código.
El `Locale` se inyecta como el `Clock`, porque depende del entorno.

**Sí: búsqueda como caso de uso de dominio.**
Es lógica pura, y el `README.md` ya prevé reutilizarla en el conversor.
Se descarta filtrar con SQL: la lista ya está en memoria y Room no conoce los nombres traducidos.

**No: debounce en la búsqueda.**
Son unas 170 monedas filtradas en memoria, sin red ni base de datos.

**Sí: el texto del buscador como estado de snapshot en el ViewModel.**
Es una excepción a la regla de un solo `StateFlow` por pantalla, y se documenta en `feature/CLAUDE.md`.
Se descarta un `StateFlow` aparte (la primera versión del PR 2): `collectAsStateWithLifecycle` lo entrega un frame tarde. Se descarta también leer el texto de `RatesUiState`, que pasa por `combine`.

**Sí: solo el buscador y los chips fijos.**
Con toda la cabecera fija, en horizontal y con un banner la lista se quedaba sin espacio.
El estado de los datos y los banners se desplazan con la lista; se descarta una cabecera colapsable, que añade más código para el mismo resultado.

**Sí: favoritas primero con "Todas" activo.**
Es el comportamiento actual y coincide con el orden del boceto.

**Sí: el conversor empieza con 100 USD → COP.**
Es el estado inicial del diseño y muestra un resultado desde el primer momento.

**Sí: hoja inferior para elegir divisa.**
Es más cómoda que un menú con unas 170 opciones y admite un buscador más adelante.
Se descarta el menú desplegable actual.

**Sí: importe formateado solo sin foco.**
Coincide con el diseño y evita mover el cursor mientras se escribe.
El estado MVI sigue guardando el texto escrito. El foco es estado local de `AmountCard`.

**Sí: mantener la regla actual de decimales en las tasas.**
152,84 se verá como 152,8400, distinto del boceto.
Es una decisión consciente: una sola regla, sin casos por tamaño.

**Sí: repetir `formatRate` en el conversor.**
Las features no se ven entre sí y `:core:designsystem` no formatea números.
Si aparece un tercer consumidor, se moverá a un sitio común.

**Sí: adaptar el detalle aunque no tenga boceto.**
Sin ello, la app mezclaría dos estilos. Solo reutiliza piezas de las otras dos pantallas.

**Sí: `FxWatchFilterChip` compartido, y `AmountCard`, `RateRow` y el buscador en su feature.**
El chip lo usan dos features. Los demás tienen un único consumidor.
Se descarta crear ya toda la tabla de componentes del documento de diseño.

**No: previews oscuras.**
El documento de diseño las pide, pero no hay paleta oscura aprobada.

**Sí: tests de UI en cada feature, con las dependencias en el convention plugin.**
Dos features las necesitan. Prueban `XxxScreen` sin Hilt ni ViewModel.

**No: arreglar aquí los dos bugs conocidos.**
No tienen relación con la maquetación y cada uno va en su PR `fix:`.

**Sí: tres PRs.**
El cambio de base va primero, así la revisión no lo mezcla con el rediseño.
Un único PR superaría los 30 archivos.

## Riesgos

| Riesgo | Mitigación |
| --- | --- |
| La primera apertura tras actualizar, sin conexión, no tiene tasas USD guardadas | Se muestra `ErrorState` con "Reintentar". Las favoritas no se pierden. |
| Si cambia el idioma con la app abierta, los nombres siguen en el idioma anterior | Se corrigen en la siguiente carga. Deslizar para refrescar basta. |
| Java y Android pueden dar nombres algo distintos para la misma moneda | Los tests unitarios solo comprueban COP. Los fakes instrumentados usan `CurrencyType.OTHER`, que conserva el nombre. |
| Los TTF de Inter incluidos no tienen la función `tnum` | Comprobarlo en el paso 4. Si falta, sustituirlos por los TTF estáticos oficiales. |
| El diseño usa peso 700 en los códigos y la app solo incluye 400, 500 y 600 | Usar 600. No se añade otra fuente. |
| Algunos idiomas escriben 1000 sin separador de miles | Se acepta el formato del `Locale`. Los tests usan `Locale.US`. |
| Con el teclado abierto o en horizontal, el buscador y los chips fijos dejan poco espacio a la lista | Solo ellos quedan fijos; el estado de los datos y los banners se desplazan. Comprobarlo en el emulador en el paso 7. |
| Los tests instrumentados no se ejecutan en CI | Ejecutarlos en local antes de abrir cada PR e indicarlo en la plantilla. |

## Lo que **no** está en este spec

- Login, Perfil, sesión, flavors y distintivo de ambiente.
- Variación diaria y fecha de actualización en la lista.
- Búsqueda en la hoja de divisas del conversor.
- Pantalla propia de favoritas y base seleccionable.
- Tema oscuro.
- Los dos bugs conocidos, la paginación, los skeletons y el Baseline Profile.

Cada uno de estos puntos irá en su propio spec o PR.
