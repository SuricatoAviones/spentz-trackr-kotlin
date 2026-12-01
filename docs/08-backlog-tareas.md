# 08 — Backlog de Tareas

El tablero operativo. Se marca `[x]` al completar y se reordena si la realidad manda.
Referencia de diseño por fase: `07-plan-de-fases.md`.

**Flujo de trabajo** (detalle en `AGENTS.md`): cada fase se desarrolla en su rama
`fase/<n>-<slug>`, una tarea ≈ un commit detallado (Conventional Commits), y al
cerrar la fase se abre un PR a `main` con los checkboxes de esa fase marcados.

Convención de commits: Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`,
`chore:`), en español o inglés pero consistente.

---

## Fase 0 — Fundaciones ✅ _completada (2026-11-25)_

> Verificado localmente: `assembleDebug` ✔ (APK debug generado), `ktlintCheck` ✔,
> `lint` + `test` ✔. La acción en GitHub se confirma al hacer push (CI corre en
> cada push/PR). Nota: Kotlin viene built-in en AGP 9 — no existe el plugin
> `org.jetbrains.kotlin.android` en este repo (ver `docs/09`).

- [x] Crear estructura Gradle: `settings.gradle.kts`, `build.gradle.kts` (root),
      `gradle/libs.versions.toml` (version catalog), wrapper
      (`gradle-wrapper.properties` + scripts, Gradle 9.7.0).
- [x] Módulo `:app` con `build.gradle.kts` + `applicationId
      io.github.suricatoaviones.spentztrackr` + minSdk 26 + targetSdk 36
      (compileSdk 37; plataforma android-37.0 instalada en el SDK local).
- [x] Dependencias base: Compose BOM 2026.09.00 (Compose 1.12.1 / M3 1.4.0),
      Navigation-Compose 2.10.2, Hilt 2.60.1 (KSP), Room 2.8.5 (KSP), DataStore
      1.3.0, Retrofit 3.0.0 + OkHttp 5.5.1 + kotlinx-serialization 1.13.0,
      WorkManager 2.12.0, kotlinx-datetime 0.8.0.
- [x] `SpentzApplication` (`@HiltAndroidApp`) + `MainActivity` con tema M3
      (claro/oscuro) y edge-to-edge.
- [x] Esqueleto de navegación (`Routes` + `SpentzNavHost`, placeholder de Inicio)
      y `strings.xml` ES + `values-en/`.
- [x] ktlint (plugin 14.2.0) + `.editorconfig` (function-naming desactivada por
      la convención PascalCase de Compose) + `.gitignore` Android definitivo +
      `.gitattributes`.
- [x] GitHub Actions: `android-ci.yml` → `gradlew ktlintCheck lint test` en cada
      push/PR; `assembleDebug` + APK como artefacto en `main`.
- [x] Commits de estructura por tarea (Conventional Commits).

## Fase 1 — Onboarding y modos ✅ _completada (2026-11-25, rama `fase/1-onboarding-modos`)_

> Verificado localmente: `assembleDebug`, `test` (SettingsStore/UrlNormalizer/ApiErrorMapper
> + Routes), `ktlintCheck`, `lint`. Shapes confirmados contra el código real del backend:
> envelope `{success, data, message}`, login 422 `{message, errors}`, userShape de
> `auth/me`, y los 8+8 defaults de `AssignDefaultUserDataAction`. Notas de entorno:
> `hiltViewModel` 1.4.0 vive en `androidx.hilt.lifecycle.viewmodel.compose`; el
> constructor de `MasterKey` está deprecado en security-crypto 1.1.0 (funciona).

- [x] `data/settings/SettingsStore` (DataStore): claves de `docs/04` expuestas como
      `AppSettings` (onboarding, modo, servidor, tema, idioma) + tests.
- [x] `data/token/TokenStore` sobre EncryptedSharedPreferences (ADR-A10,
      security-crypto 1.1.0) + permiso INTERNET y `network_security_config` (ADR-A11).
- [x] Pantalla Bienvenida (monograma + tres ideas).
- [x] Pantalla Elección de modo (radio-cards con copys honestos de `docs/04`).
- [x] Pantalla Login servidor: normalización de URL (`ServerUrlNormalizer`), estados de
      error específicos, toggle de registro (reglas de Fortify confirmadas), aviso
      cleartext para `http://`.
- [x] Retrofit mínimo: `SpentzApi` (login/register/me/logout) + `AuthInterceptor` +
      `DynamicBaseUrlInterceptor` + `ApiErrorMapper` (422/403/429/HTML-no-spentz).
- [x] Pantalla Setup local: moneda display, tracking type, presupuesto opcional.
- [x] `LocalInitializer`: transacción Room idempotente con los 8 categorías + 8 orígenes
      espejo del backend y `user_prefs` (comisión 14.00 Bs / 0.30 %).
- [x] Root de navegación con gating (`RootApp`: splash → onboarding | main con barra
      inferior) + Ajustes con cambio de modo (local ↔ remoto con sesión guardada,
      `auth/me` en pantalla y logout).
- [x] Tests: SettingsStore (Turbine sobre DataStore temporal), ServerUrlNormalizer
      (9 casos), ApiErrorMapper (5 casos con bodies reales del backend).

## Fase 2 — Dominio del dinero y datos ✅ _completada (2026-11-26, rama `fase/2-dominio-datos`)_

> Verificado localmente: `assembleDebug`, `test` (10 suites JVM: money/rate, conversión,
> comisión, política de tasas, mapeo de errores, normalizador de URL, settings, delegación por
> modo, API con MockWebServer y routes), `ktlintCheck`, `lint` y `assembleDebugAndroidTest`
> (compilado). El androidTest de Room (gasto+ítems, FK restrict, upsert de tasas) corre con
> `gradlew connectedDebugAndroidTest` en emulador/dispositivo — pendiente de ejecutar a mano.
> Hallazgos técnicos (notas en el código y `docs/09`): Room+KSP2 exige primitivas en columnas,
> así que `Money`/`Rate` y las fechas ISO van como **texto canónico** en las entidades (los
> value classes viven solo en dominio); `kotlinx.datetime.Clock` ya no existe — es
> `kotlin.time.Clock` (stdlib desde 0.7); los delegadores usan qualifiers
> `@LocalSource`/`@RemoteSource` para depender de interfaces y testear con fakes.

- [x] Spec confirmada contra `docs/api/api-documentation.md` + Presenters/FormRequests reales del
      backend (equivalente al volcado de `/api/v1.json`): envelope, items del presenter y reglas
      de `StoreExpenseRequest`/`StoreIncomeRequest` (items ≤ 6, tasa > 0, fecha no futura).
- [x] `core/money`: `Money` (2 dec, HALF_UP como `round()` de PHP), `Rate` (4 dec,
      estrictamente > 0), `CurrencyCode`/`PaymentMethod`/`RateProvider` +
      `FlexibleBigDecimalSerializer` (número o string, salida texto canónico) — con tests.
- [x] `domain/model`: `Expense`(+Draft/Item), `Income`(+Draft), `Category`(+Type/Draft),
      `PaymentSource`(+Draft), `ExchangeRate`(+RateSource); `AppSettings` movida al dominio.
- [x] Servicios: `ConversionService` (congela como el backend — ejemplo canónico del README
      (280+14)/28 = $10.50/10.50 USDT; ítems con su propia tasa; VES sin tasa lanza
      `MissingRateException`), `CommissionCalculator` (`max(mín, monto × %)`), `RatePolicy`
      (manual > API BCV > API paralelo > última conocida estimada) — con tests.
- [x] Room v2: `expenses`/`expense_items`/`incomes`/`exchange_rates` con índices por
      fecha/categoría/moneda, FKs RESTRICT (categoría/origen) y CASCADE (ítems), DAOs con
      filtros ISO, upsert idempotente de tasas por índice único (source, provider, rate_date).
- [x] DTOs y mappers contra shapes verificados + `SpentzApi` completa (CRUD de gastos, ingresos,
      categorías, orígenes; `rates` GET/PUT/`sync`) + `explicitNulls=false` para PUT parciales —
      con tests MockWebServer (parse número-o-string, requests como texto canónico).
- [x] Repositorios con delegación por modo (ADR-A01) para las cinco superficies: congelan en
      local vía `ConversionService` y delegan al backend en remoto; `EntityInUseException`
      unifica el FK restrict local con el 422/409 del API — con test de delegación por fakes.
- [x] Tests de integración Room en androidTest (insertar gasto con ítems, FK restrict, cascade
      de ítems, idempotencia de tasas) — compilados, ejecutables en emulador.

## Fase 3 — Gastos ✅ _completada (2026-11-26, rama `fase/3-gastos`)_

> Verificado localmente: `assembleDebug`, `test`, `ktlintCheck`, `lint` y
> `assembleDebugAndroidTest` (incluye el UI test de Compose, compilado; su ejecución y
> la del androidTest de Room requieren emulador: `gradlew connectedDebugAndroidTest`).
> El ejemplo canónico del README del backend se ve **en vivo** en la pantalla del
> formulario y está congelado en el UI test: (280 Bs + 14) / 28 = $10.50 / 10.50 USDT.

- [x] `ExpensesViewModel`: lista reactiva desde el repositorio delegador con filtros
      (mes → `firstDay`/`lastDay` pushdown, categoría, moneda), grupos por día con
      subtotal congelado, totales del período y estado de error con reintentar.
- [x] Pantalla Lista (docs/06): filas con categoría/origen, monto original + equivalente
      USD, tarjeta de totales, estados vacío/carga/error, FAB de alta.
- [x] `ModalBottomSheet` de filtros: meses (últimos 12 + todos), chips de categoría,
      moneda segmentada.
- [x] Formulario: monto grande, moneda segmentada, bloque Bs animado (método, comisión
      precargada `max(mín, %)` **editable** con "sin comisión", tasa con badge
      BCV/Paralelo/Manual), equivalente congelado en vivo ("Se registrará como…"),
      chips de categoría con color, dropdown de origen, DatePicker (validación de fecha
      no futura delegada al backend), descripción/nota, validaciones en línea.
- [x] `CommissionSettingsRepository` (nuevo, patrón ADR-A01): local lee `user_prefs`
      (14.00 Bs / 0.30 %); remoto usa defaults con **deuda técnica anotada** (la API no
      expone las comisiones del usuario en `auth/me`).
- [x] Detalle: monto, comisión, "Tasa aplicada: X Bs/USD (fuente)", equivalentes
      congelados, editar y eliminar con confirmación.
- [x] Navegación: pestaña Gastos en la barra inferior, rutas de formulario (alta/edición)
      y detalle, FAB en Inicio (alta rápida).
- [x] UI test de Compose del happy path (`ExpenseFormScreenTest`): ViewModel con fakes
      por interfaz (sin Hilt), locale forzado a ES para determinismo, campos con
      `testTag` estables; valida la comisión precargada (14.00 con piso) y el congelado
      del ejemplo canónico antes de guardar, y el borrador que llega al repositorio.
- [ ] **Verificación cruzada manual** (criterio docs/07): mismo input en la web y en la
      app local → mismos congelados — requiere instancia real del backend corriendo.
- [ ] Ejecutar `connectedDebugAndroidTest` en emulador (tests de Room + UI test de la
      F2 y este).

## Fase 4 — Ingresos y catálogos ✅ _completada (2026-11-26, rama `fase/4-ingresos-catalogos`)_

> Verificado localmente: `assembleDebug`, `test`, `ktlintCheck`, `lint` y
> `assembleDebugAndroidTest` (todo compilado). El CRUD de ingresos congela su tasa
> (para los reportes de la Fase 6); el borrado de categorías/orígenes con movimientos
> está bloqueado por `EntityInUseException` (FK restrict local / 422-409 API).

- [x] `IncomesViewModel` + lista con filtros (mes/categoría/moneda), grupos por día con
      subtotal congelado, totales del período, estados vacío/carga/error.
- [x] Formulario de ingreso: moneda, monto, tasa con badge si Bs (sin comisión/método/
      origen — no existen para ingresos, docs/03), categoría tipo INCOME, DatePicker,
      descripción, nota, equivalente congelado en vivo.
- [x] Detalle + editar/eliminar con confirmación.
- [x] Gestión de **Categorías**: lista por tipo (segmented gasto/ingreso), crear/editar
      (nombre, icono/color con picker reutilizable, tipo, presupuesto mensual en USD),
      borrar bloqueado con movimientos (`EntityInUseException` → snackbar).
- [x] Gestión de **Orígenes de pago**: CRUD en diálogo con icono/color picker.
- [x] `TrackingSettingsRepository` (patrón ADR-A01): local lee `user_prefs`, remoto lee
      `auth/me` — la pestaña Ingresos se gobernará por `tracking_type` desde la Fase 6.
- [x] Selector de icono (set fijo Material, 25 iconos) y color (paleta 12) reutilizable:
      `CatalogIconPickerDialog` + `CatalogIconBadge`.
- [x] Navegación: pestaña Ingresos, rutas de form/detalle de ingresos, catálogos desde
      Ajustes, rutas de categoría (crear/editar).
- [x] Strings ES/EN completos (ingresos + catálogos + ajustes).

## Fase 5 — Tasas ✅ _completada (2026-11-26, rama `fase/5-tasas`)_

> Verificado localmente: `assembleDebug`, `test`, `ktlintCheck`, `lint` y
> `assembleDebugAndroidTest`. La sincronización se prueba en el repositorio
> (`LocalRateRepositoryTest`) en lugar del WorkManager test framework: el worker
> quedó fino (decide modo y delega en `RateRepository.syncNow()`).

- [x] `DolarApiClient` (Retrofit aparte, sin auth) contra `ve.dolarapi.com/v1/dolares`;
      parse de lista `moneda/fuente/promedio` (`oficial` ⇒ BCV) con fecha de
      actualización y compatibilidad con el formato antiguo. Interfaz
      `DolarApiSource` para poder testear sin red.
- [x] `RatesSyncWorker` (WorkManager, ~6 h, red no medida) + upsert diario BCV+paralelo;
      `SpentzApplication` es `Configuration.Provider` con `HiltWorkerFactory`.
- [x] Refresco "si > 60 min" al abrir formularios en Bs (no bloqueante): se lanza en
      segundo plano y el formulario usa la cache; `observeSnapshot` actualiza la tasa
      mientras el usuario no la haya editado.
- [x] Pantalla Tasas: tarjetas BCV/Paralelo con "hace X min", override manual, histórico
      30 días (local), "Actualizar ahora" (local: dolarapi; remoto: `POST /rates/sync`).
- [x] Override manual persistido como `manual/user` del día (gana en formularios).
- [x] Badge **Estimada** en formularios cuando no hay tasa del día (ADR-002) y el
      proveedor real se conserva al congelar.
- [x] Tests: `RatePolicyTest` (manual > API > estimada), `LocalRateRepositoryTest`
      (sync, fallback, refresco perezoso, histórico) y `DolarApiMappingTest`.

## Fase 6 — Dashboard y ajustes ✅ _completada (2026-11-26, rama `fase/6-dashboard`)_

> Verificado localmente: `assembleDebug`, `test`, `ktlintCheck`, `lint` y
> `assembleDebugAndroidTest`. La prueba manual en emulador (cambio de fecha,
> tema/idioma y settings remotos contra una instancia real) queda para el PR.

- [x] `DashboardViewModel` local: movimientos de los últimos 6 meses filtrados por
      fecha en Room y agregados en `BigDecimal` (`DashboardAggregator`) para que los
      totales USD/USDT congelados cuadren exactamente con la lista; presupuesto global
      y por categoría, tendencia de 6 meses y últimos movimientos.
- [x] Dashboard remoto: `GET /dashboard` mapeado al mismo `Dashboard` (DTOs verificados
      contra `DashboardController`). `monthly-summary` no se consume: el dashboard ya
      trae totales/categorías/tendencia y la UI usa una sola forma.
- [x] Pantalla Inicio completa de `06`: tarjetas de totales según moneda de
      visualización, barra de presupuesto global y por categoría, mini-gráfico por
      categoría (Compose, sin librería) y últimos movimientos clicables.
- [x] Ajustes: moneda display, `tracking_type` (gobierna las pestañas), presupuesto,
      comisión mínima/%, apariencia (tema), idioma, perfil remoto (email + servidor +
      logout) y Acerca de.
- [x] Persistencia: local → `user_prefs`/DataStore; remoto → `PUT /user/profile`
      (moneda y tracking) + cache en `user_prefs` para uso sin red. Presupuesto y
      comisiones se guardan en `user_prefs` en ambos modos porque la API v1 no los
      expone (deuda técnica anotada abajo).
- [x] Test de agregación: `DashboardAggregatorTest` (totales = suma de la lista,
      categorías, presupuestos, ingresos, tendencia) y `DashboardMappingTest` con el
      shape real del backend.

## Fase 7 — Pulido y release ✅ _completada (2026-11-26, rama `fase/7-pulido`)_

> Verificado localmente: `assembleDebug`, `test`, `ktlintCheck`, `lint`,
> `assembleDebugAndroidTest` y `assembleRelease` firmado con R8. El flujo
> completo se prueba en emulador API 37; el tag `v1.0.0` y la GitHub Release
> se crean después del merge (el keystore de producción no vive en el repo).

- [x] Icono de launcher (adaptive icon + monochrome) + splash API con
      `core-splashscreen` y tema `Theme.SpentzTrackr.Starting`.
- [x] Pasada de accesibilidad: semántica de progreso en presupuestos,
      descripción del switch de registro, monograma del splash, radio-cards sin
      doble acción y revisión de descripciones en onboarding/formulario/dashboard.
- [x] Estados vacíos definitivos (`SpentzEmptyState` con ilustración) en Inicio,
      Gastos, Ingresos, Categorías y Orígenes + micro-animaciones
      (`animateItem`) en las listas principales.
- [x] `assembleRelease` firmado con keystore local (`keystore.properties`
      ignorado), R8/`shrinkResources` activos y reglas de Retrofit +
      kotlinx.serialization verificadas.
- [x] README final (funciones, requisitos, build, conexión al backend, release,
      privacidad y capturas), `CONTRIBUTING.md`, `CHANGELOG.md` (SemVer) y
      `docs/10-fdroid.md` + metadata fastlane ES/EN.
- [x] Flujo limpio en emulador API 37: instalación → onboarding → gasto →
      dashboard → tasas → ajustes. Dispositivo físico pendiente de la
      verificación manual del PR.
- [x] Evaluación F-Droid (sin blobs ni telemetría), tag `v1.0.0` y
      [GitHub Release](https://github.com/SuricatoAviones/spentz-trackr-kotlin/releases/tag/v1.0.0)
      publicados con APK firmado + checksum. Metadata fastlane lista para F-Droid.

---

## Backlog post-v1 (priorizado, sin fecha)

> Alcance detallado, dependencias del backend y criterios de salida:
> [`11-hoja-de-ruta-post-v1.md`](11-hoja-de-ruta-post-v1.md).
> Diseño de widgets: [`12-widgets.md`](12-widgets.md).

### F8 — Reportes + CSV + estado de cuenta ✅ _completada (2026-11-28, en `main`, PR #8)_

> Verificado localmente: `assembleDebug`, `test` (72→74 tests: agregación anual y
> de estado de cuenta, CSV y mapeo de `/reports` + `/reports/statement`),
> `ktlintCheck` y `lint`. Shapes confirmados contra `ReportController` y
> `AccountStatementService` del backend: el informe anual trae `months` con
> `{month, usd, usdt, byCurrency, variation}` y el estado de cuenta usa
> snake_case (`total_usd`, `running_usd`, `movements_truncated`). El CSV replica
> el del backend (`fecha,tipo,descripcion,categoria,origen,moneda,monto,equivalente_usd,neto_acumulado_usd`).

- [x] `domain/model/Report.kt`: `AnnualReport`/`ReportMonth`/`ReportCategory`/
      `ReportSource` y `AccountStatement`/`StatementTotals`/`StatementMovement`.
- [x] `ReportAggregator`: informe anual con variación mes a mes, desgloses y
      estado de cuenta con orden cronológico (ingresos primero del día), neto
      acumulado, comparativa del periodo anterior, presupuesto y mayores gastos.
- [x] `ReportRepository` local/remoto/delegador + `ReportDao` (años con
      movimientos) y bindings Hilt.
- [x] `SpentzApi`: `GET /reports` y `GET /reports/statement` + DTOs verificados.
- [x] Pantalla **Reportes** (pestañas anual/estado de cuenta, gráfico de 12
      meses, desgloses, movimientos) accesible desde Inicio y Ajustes.
- [x] `StatementCsvBuilder` + `FileProvider` + hoja de compartir (BOM, RFC 4180,
      protección de fórmulas, `1.234,50`).
- [x] Strings ES/EN, tests y documentación.

### F9 — Gastos mixtos + comprobantes ✅ _completada (2026-11-28, en `main`, PR #10)_

> Verificado localmente: `assembleDebug`, `assembleDebugAndroidTest` (compilado),
> `test` (82 JVM) `ktlintCheck` y `lint`. En emulador API 37 se creó un gasto mixto
> (10 USD + 280 Bs a 28 = $20.00), se adjuntó una foto, se reinició la app para
> comprobar persistencia y se borró el gasto verificando que el archivo desaparece.
> El backend confirma `receipt` multipart, pero su descarga es una ruta web con
> sesión: los comprobantes se quedan en local y la subida remota queda como deuda.

- [x] UI de porciones extra (máx. 6) con moneda/monto/tasa, preview total y
      validación; el borrador las envía al repositorio (local y remoto).
- [x] Detalle con desglose de porciones, tasa y equivalente congelado.
- [x] Comprobante local: galería, compresión a JPEG ≤1600 px, miniatura y borrado
      al quitar el gasto.
- [x] Migración Room v2→v3 (`receipt_path`) y `ReceiptStore` app-scoped.
- [x] Strings ES/EN, tests de UI del formulario y documentación.

### F10a — Widgets Glance W1–W4 ✅ _completada (2026-11-28, en `main`, PR #9)_

> Verificado localmente: `assembleDebug`, `assembleRelease` (R8), `test` (3
> suites nuevas de widgets), `ktlintCheck` y `lint`. En emulador API 37 se
> añadieron W1, W2 y W4 al launcher, se comprobó el deep link de “+ Gasto”, el
> snapshot real del dashboard, el toggle de privacidad (`••••`) y el refresco del
> worker. Decisión: snapshot en DataStore propio + `WidgetRefreshWorker`; los
> widgets nunca hacen red.

- [x] `WidgetSnapshot` + `WidgetSnapshotStore` (DataStore aparte, montos como
      texto canónico) y `WidgetSnapshotRepository` (dashboard + tasas del modo
      activo, conserva el último valor bueno si falla una fuente).
- [x] `WidgetRefreshWorker`/`WidgetRefreshScheduler` (arranque, cierre, cada
      30 min y al guardar preferencias) + `WidgetUpdater`.
- [x] **W1 Registro rápido** con deep links `spentz://expense/new` y
      `spentz://income/new`.
- [x] **W2 Resumen del mes** (gastos, ingresos, neto, moneda display).
- [x] **W3 Presupuesto** (barra global, restante/excedido, color por umbral).
- [x] **W4 Tasas** (BCV/paralelo, “hace X”, badge Estimada).
- [x] Deep links en `MainActivity` + `DeepLinkRouter` + `MainNavHost`.
- [x] Ajuste “Ocultar montos en widgets” en Ajustes → Apariencia.
- [x] `appwidget-provider` + previews + receivers en el manifest; strings ES/EN.

### F10b — Atajos, notificaciones y datos ✅ _completada (2026-11-28, en `main`, PR #11)_

> Verificado localmente: `assembleDebug`, `test` (85 JVM), `ktlintCheck` y `lint`.
> En emulador API 37: atajos estáticos registrados (`dumpsys shortcut`), aviso de
> presupuesto “Budget exceeded” en el canal `budget_alerts` al cruzar el 100 %,
> categorías de ingreso backfilleadas en una instalación existente y “Reiniciar
> datos locales” dejando el dashboard vacío y los catálogos por defecto.

- [x] `res/xml/shortcuts.xml`: Nuevo gasto, Nuevo ingreso, Tasas e Inicio con los
      deep links `spentz://` existentes.
- [x] Notificaciones locales con canales separados (`budget_alerts`,
      `rate_alerts`) y permiso `POST_NOTIFICATIONS`.
- [x] Presupuesto: aviso al 80 % y 100 %, una vez por umbral y mes
      (`BudgetAlertPolicy` + estado en DataStore).
- [x] Tasa desactualizada: aviso si lleva > 24 h sin actualizarse en modo local,
      una vez por día.
- [x] Ajuste “Avisos de presupuesto y tasas” en Ajustes → Notificaciones.
- [x] **Categorías de ingreso por defecto** (Salario, Freelance, Ventas,
      Inversiones, Regalos, Otros ingresos) y backfill idempotente al arrancar.
- [x] **Reiniciar datos locales** en Ajustes → Datos: borra movimientos,
      catálogos, tasas y comprobantes; re-siembra defaults y conserva
      preferencias. Solo modo local, con confirmación.

### F11 — Recurrentes y metas de ahorro ✅ _completada (2026-11-30, en `main`, PR #12)_

> Verificado localmente: `assembleDebug`, `assembleRelease`, `test` (tests de
> `Frequency.advance`, progreso/cumplimiento de metas y mapeo de shapes),
> `ktlintCheck` y `lint`. En emulador API 37: migración Room v3→v4, recurrente
> mensual con vencimiento, “marcar pagado” que adelanta la fecha **sin crear
> movimiento**, meta de 500 USD cumplida con aportes y vuelta a pendiente al
> borrar uno, y recordatorio diario de vencidos. El backend confirma que `pay`
> no crea gasto: es un recordatorio.

- [x] Dominio: `RecurringPayment`/`RecurringFrequency` (avance tipo Carbon,
      incluido el desborde de mes) y `SavingsGoal`/`SavingsContribution` con
      progreso, porcentaje y cumplimiento automático.
- [x] Room v4: `recurring_payments`, `savings_goals`, `savings_contributions`
      + migración real 3→4 y mappers.
- [x] Repositorios local/remoto/delegador para ambas superficies y DTOs/endpoints
      (`recurring-payments`, `pay`, `savings-goals`, `contributions`).
- [x] Pantallas: lista/formulario de recurrentes (pausa, pagado, borrado),
      lista/formulario/detalle de metas con aportes.
- [x] Recordatorio local de vencidos (canal `recurring_alerts`, una vez por día).
- [x] Strings ES/EN, tests y documentación.

### F12 — Tarjetas de crédito ✅ _completada (2026-11-30, en `main`, PR #13)_

> Verificado localmente: `assembleDebug`, `assembleRelease`, `test` (ciclo/fechas
> y saldo híbrido), `ktlintCheck` y `lint`. En emulador API 37: migración Room
> v4→v5, tarjeta en Bs con corte/vencimiento,
> corte de 300 Bs con tasa 40 (USD 7,50), abono de 100 Bs que baja el saldo a
> 200 Bs, abono de 300 Bs que marca el corte pagado y deja el saldo en 0, gasto
> en USD contra el origen que aparece como consumo y movimiento extranjero, y
> edición de la tarjeta reflejada al volver al detalle.

- [x] Dominio: `CreditCard`, `CreditCardStatement`, `CreditCardPayment` y
      `CreditCardCycle` (recorte de día 31, corte siguiente estrictamente
      posterior, vencimiento y saldo híbrido con consumos/abonos).
- [x] Room v5: `credit_cards`, `credit_card_statements`, `credit_card_payments`
      + migración real 4→5 y mappers; reinicio local borra las tres tablas.
- [x] Repositorios local/remoto/delegador, DTOs y endpoints `credit-cards`,
      `statements` y `payments`; el origen de pago se crea/renombra con la tarjeta.
- [x] Pantallas: lista con saldo/disponible/uso y badge Estimada, formulario,
      detalle con ciclo, desglose, consumos recientes, cortes y abonos; alta y
      borrado de cortes/abonos.
- [x] Reglas del backend: abono no crea gasto, corte pagado al cubrirse, tasa
      obligatoria en Bs y fechas no futuras.
- [x] Strings ES/EN, tests (`CreditCardCycleTest`) y documentación.

### F13 — IA BYOK ✅ _completada (2026-11-30, en `main`, PR #14)_

> Verificado localmente: `assembleDebug`, `assembleRelease`, `test`, `ktlintCheck`
> y `lint`. En emulador API 37 y un servidor mock: conexión remota con el prefijo
> `/api/v1`, guardar+probar la configuración de OpenAI con clave enmascarada,
> chat con propuesta de gasto que abre el formulario prellenado sin guardar,
> lectura de una factura demo (`low_confidence`) y análisis/importación de un
> estado de cuenta con filas revisables. No se probó contra un proveedor de IA
> real (no hay clave en el entorno); el contrato se validó con los shapes del
> `AiController` y tests de mapeo.

- [x] Dominio y DTOs de `ai/*`: configuración, chat, borrador de factura,
      análisis, escaneo e importación; errores con `reason` del backend.
- [x] Repositorio remoto (`/api/v1` compuesto por el interceptor) y ajustes de IA
      con proveedor, modelo, endpoint, clave de una sola escritura y “guardar y
      probar”; la clave nunca se guarda en el teléfono (ADR-A15).
- [x] Chat con historial en memoria, estado de envío, errores accionables y
      propuestas que solo se guardan tras confirmación humana.
- [x] Lectura de factura/PDF desde el formulario de gasto: borrador editable,
      avisos y aviso de privacidad; nada se guarda solo.
- [x] Análisis de estado de cuenta por periodo y importación de PDF/capturas con
      filas seleccionables, categoría/origen revisables y duplicados desmarcados.
- [x] Modo local sin IA, explicado en pantalla; la app sigue funcionando si el
      proveedor falla o no está configurado.
- [x] Strings ES/EN, tests (`AiMappingTest`, `ApiPathTest`) y documentación.

### F14a — Backup/export/import local ✅ _completada (2026-11-30, en `main`, PR #15)_

> Verificado en emulador API 37: exportación “Todo” con 14 categorías, 9 orígenes,
> gasto, tasas, recurrentes, meta y tarjeta; reinicio de datos locales y restauración
> del ZIP con gasto y tarjeta recuperados. Exportación “Solo movimientos” sin tasas,
> recurrentes, metas ni tarjetas. Tests JVM del ZIP/hash/CSV (`BackupArchiveTest`).

- [x] `BackupArchive`: ZIP con `manifest.json`, `data.json`, `movimientos.csv` y
      `receipts/`; límites de tamaño/entradas y SHA-256 del payload.
- [x] `LocalBackupService`: snapshot transaccional, exportación todo/movimientos,
      restauración transaccional con IDs preservados, prefs de negocio y
      comprobantes; solo modo local.
- [x] Validación de formato, versión, modo y hash; errores traducibles y
      confirmación explícita antes de reemplazar datos.
- [x] Pantalla Ajustes → Datos → Copias de seguridad con SAF; resultados y aviso
      de privacidad (sin sesión, token, URL ni claves de IA).
- [x] CSV legible con BOM/RFC 4180 reutilizando `StatementCsvBuilder`.
- [x] Strings ES/EN, tests y documentación. **F14b (sync offline-first) queda
      pendiente** como proyecto propio.

### F14b — Sync offline-first (núcleo) ✅ _completada (2026-11-30, en `main`, PR #16)_

> Verificado en emulador API 37 con un servidor mock: dashboard y listas desde
> caché sin red, alta de un gasto sin conexión (fila temporal + `pending_sync`),
> estado “1 cambio pendiente” y error de red en Ajustes, POST al volver la red,
> refresco de la caché y gasto con id remoto sin duplicados. Tests JVM de mapeo,
> payload y ids temporales (`SyncMappingTest`).

- [x] Room v6 con `pending_sync` y migración 5→6; base de caché remota separada
      (`spentz-remote-cache.db`) reutilizando el esquema y calificador Hilt propio.
- [x] Repositorios remotos de gastos, ingresos, categorías y orígenes con lectura
      cache-first, refresco con throttle y `SyncManager`/`SyncWorker`/`SyncScheduler`
      con red y backoff.
- [x] Altas offline de gastos e ingresos: id temporal estable, payload JSON,
      reconciliación `POST` → borrar temporal → refrescar; descartar temporales
      editados/borrados antes de enviar.
- [x] Dashboard remoto agregado desde la caché con `DashboardAggregator`; tasas
      remotas ya no tumban la pantalla si no hay red.
- [x] Ajustes → Sincronización remota con pendientes, última sync, sin conexión,
      error y botón manual; aviso al cerrar sesión con cambios sin enviar y borrado
      de caché/cola al salir o cambiar de cuenta.
- [x] Strings ES/EN, tests y documentación (ADR-A16 + `11`), con las limitaciones
      online-only documentadas.

### F15 — Sync offline-first: edición y borrado ✅ _completada (2026-12-01, en `main`, PR #17)_

> Verificado en emulador API 37 con servidor mock: edición offline de un gasto y un
> ingreso ya sincronizados, borrado offline de otro gasto e ingreso, `PUT`/`DELETE`
> al reconectar con caché y servidor coincidentes, sin duplicados ni filas
> resucitadas. Alta offline editada antes de sincronizar: una sola operación
> `expense_create` con el payload final. Migración Room v6→v7 y detalle cache-first
> recargado al volver de editar. Tests JVM de tipos de operación y fallos
> transitorios (`SyncMappingTest`, `NetworkFailuresTest`).

- [x] Cola con `expense_create/update/delete` e `income_*`; migración v6→v7 de los
      tipos antiguos y `tempId` negativo/positivo según alta o fila sincronizada.
- [x] Edición y borrado optimistas de gastos/ingresos en la caché remota; `PUT` y
      `DELETE` al reconectar, con `DELETE` 404 idempotente y edición 404 resuelta a
      favor del servidor.
- [x] Coalescencia: editar temporal actualiza el alta; editar sincronizada reemplaza
      la edición pendiente; borrar descarta la edición y encola el borrado; borrar
      temporal elimina el alta.
- [x] Refresco que conserva filas con edición pendiente y excluye borrados; si una
      operación falla, no se refresca para no pisar el cambio local.
- [x] Detalle cache-first y recarga al reanudar; formularios con timeout de tasas;
      5xx tratados como fallo transitorio al crear y en el estado de sync.
- [x] Tests y documentación (ADR-A16, `11` y este tablero).

| Fase | Item | Complejidad | Notas |
|---|---|---|---|
| **F8** ✅ | Reportes + CSV + estado de cuenta | S/M | `reports/*`; CSV con FileProvider/BOM UTF-8 |
| **F9** ✅ | Gastos mixtos + comprobantes | M | `expense_items` y comprobante local; subida remota pendiente |
| **F10a** ✅ | Widgets Glance W1–W4 | M | Snapshot DataStore + worker; deep links |
| **F10b** ✅ | Atajos + notificaciones | S/M | Shortcuts estáticos, canales y permiso Android 13+ |
| **F11** ✅ | Recurrentes + metas de ahorro | L | Recordatorios, aportes y cumplimiento automático |
| **F12** ✅ | Tarjetas de crédito | L | Origen propio, cortes/abonos y saldo híbrido |
| **F13** ✅ | IA BYOK | L | Solo remoto; chat, facturas y estado de cuenta con confirmación |
| **F14a** ✅ | Backup/export/import local | M | ZIP JSON+CSV+comprobantes; restauración versionada |
| **F14b** ✅ | Sync offline-first (núcleo) | L | Caché Room + cola; F15 añade edición/borrado |
| **F15** ✅ | Sync offline-first: edición y borrado | M | Cola update/delete y refresco seguro; conflictos por campo pendientes |
| Quick win | Atajos de app, share target, biométrico | S | Ver `11` |
| Quick win | Frecuencia de tasas, dynamic color, tablets | S/M | Ver `11` |
| Post-v1 | Multi-perfil local | M | Solo si usuarios reales lo piden |

## Pendiente post-F15 (cierre 2026-12-01)

> Estado: `main` en **v1.8.0**, PR #17 mergeado, CI verde y 128 tests. Detalle,
> dependencias y orden recomendado en la sección “Pendiente tras F15” de
> [`11-hoja-de-ruta-post-v1.md`](11-hoja-de-ruta-post-v1.md). Nada de esto bloquea
> la v1.8.0.

### P1 — Sync y backend

- [ ] Versionado/ETag en gastos e ingresos + `If-Match`/`409` y merge por campo.
- [ ] `Idempotency-Key` por alta en `pending_sync` (Room v8) y deduplicación backend.
- [ ] Política de reintentos 4xx: descartar/reabrir borrador en vez de reintentar sin fin.
- [ ] Delta sync (`updated_since`, ids borrados), paginación y tombstones con TTL.
- [ ] Refresco parcial por endpoint (catálogos/gastos/ingresos independientes).
- [ ] Migration tests Room y suite de integración contra backend real/Testcontainers.

### P2 — Cobertura offline

- [ ] Recurrentes: CRUD y `pay` sin red.
- [ ] Metas de ahorro y aportes offline.
- [ ] Tarjetas de crédito, cortes y abonos offline.
- [ ] Reportes, estado de cuenta y CSV desde caché remota.
- [ ] Comprobantes remotos (subida multipart + descarga API autenticada).
- [ ] Widgets en remoto (diseño en `12-widgets.md`).
- [ ] IA: sigue solo remota por ADR-A15, no se planea offline.

### P2 — Calidad y deuda técnica

- [ ] Probar en dispositivo físico y matriz de APIs (hoy emulador API 37 + mock).
- [ ] CI con emulador para `connectedDebugAndroidTest` y flujos de sync.
- [ ] Retirar `fallbackToDestructiveMigration` cuando haya cobertura de migraciones.
- [ ] Baseline profiles/startup, tablets/plegables y dynamic color.
- [ ] Bloqueo biométrico, share target y enlaces de “Acerca de”.
- [ ] Revisar metadata F-Droid/fastlane en cada release.

### P3 — Quick wins

- [ ] Atajos de app, share target, biométrico.
- [ ] Frecuencia de tasas, dynamic color, tablets.
- [ ] Tests de captura y enlaces de “Acerca de”.

## Deudas técnicas / verificaciones contra el backend

- [ ] Confirmar shape exacto de `auth/login` (¿`{token: "1\|…"}`?) contra OpenAPI.
- [ ] Confirmar query params de filtros de `expenses`/`incomes` (¿`month`, `category_id`?).
- [ ] Confirmar si `POST /expenses` acepta multipart con recibo (para P1 de comprobantes).
- [ ] Confirmar redondeo exacto del backend en conversión (¿HALF_UP?) para paridad total.
- [ ] Revisar periodicidad del scheduler de Docker (pendiente en el backend) — mientras
      tanto la app remota usa `POST /rates/sync` con moderación.
- [ ] **Comisiones y presupuesto en remoto**: `PUT /user/profile` solo acepta
      `name/email/default_display_currency/tracking_type`; `auth/me` tampoco devuelve
      comisiones ni presupuesto. Hasta que el backend los exponga, la app los guarda en
      `user_prefs` del dispositivo y la web no los verá.
- [ ] **Moneda display en `auth/me`**: el shape actual no incluye
      `default_display_currency`; en remoto se cachea localmente tras `PUT`.
- [ ] **Descarga autenticada de comprobantes**: el backend acepta `receipt`
      multipart al crear/editar un gasto, pero `receipts[].url` apunta a una ruta
      web con sesión, no a la API con token. La app guarda los comprobantes solo
      en modo local hasta que exista una ruta API autenticada de descarga.

