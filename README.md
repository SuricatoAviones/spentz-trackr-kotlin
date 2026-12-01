# Spentz Trackr — Android (Kotlin)

**Cliente Android nativo de [Spentz Trackr](https://github.com/SuricatoAviones/spentz-trackr)**, el control de
gastos e ingresos multi-moneda (USD · Bs · USDT) open source y auto-hospedable.

Kotlin · Jetpack Compose · Material 3 · Room (SQLite) · Retrofit · Hilt · WorkManager.

---

## ¿Qué es?

La app Android de Spentz Trackr. Al primer arranque eliges cómo usarla:

- **Modo remoto** — te conectas a tu propia instancia del backend (la URL donde lo tienes
  hospedado). La app habla con la API REST `/api/v1` (tokens Sanctum) y tus datos viven en
  tu servidor, igual que en la web.
- **Modo local** — la app funciona sola, sin servidor: todo se guarda en SQLite en el
  teléfono, con la misma lógica de negocio (conversión congelada, comisiones Bs, tasas
  BCV/paralelo desde [ve.dolarapi.com](https://ve.dolarapi.com)).

El modo se puede cambiar después en **Ajustes**; cambiar de modo no copia ni borra datos.

## Funcionalidad de la v1

- **Gastos** en USD, Bs y USDT, con comisión Bs (`max(mínimo, monto × %)`), método de pago,
  origen, categoría, fecha, nota y equivalente USD/USDT **congelado al escribir**.
- **Gastos mixtos** con hasta 6 porciones en otras monedas, cada una con su tasa, y
  **comprobante** local (galería, compresión, miniatura y borrado con el gasto).
- **Ingresos** con tasa congelada en Bs y su propio catálogo de categorías.
- **Categorías** con presupuesto mensual, icono y color; borrado bloqueado si tienen
  movimientos.
- **Orígenes de pago** editables.
- **Tasas** BCV y paralelo: sincronización con dolarapi (WorkManager ~6 h), refresco
  perezoso al abrir formularios, override manual del día, histórico de 30 días y badge
  **Estimada** cuando no hay red (la app nunca se bloquea por la tasa).
- **Dashboard** con totales del mes, presupuesto global y por categoría, mini-gráfico por
  categoría y últimos movimientos.
- **Reportes** (post-v1): informe anual con 12 meses, desgloses por categoría/origen,
  estado de cuenta con neto acumulado y export CSV para compartir.
- **Widgets** (post-v1): registro rápido, resumen del mes, presupuesto y tasas en
  el launcher, con montos ocultables y deep links a la pantalla correcta.
- **Metas de ahorro** con progreso y aportes.
- **Pagos recurrentes** con recordatorios, pausa y “marcar pagado” (sin crear el
  movimiento).
- **Tarjetas de crédito** con cortes, abonos, saldo proyectado, disponible y aviso
  de movimientos en otra moneda; los consumos son gastos normales contra el origen
  que posee la tarjeta.
- **Asistente de IA** (solo modo remoto): chat sobre tus finanzas, lectura de
  facturas a borrador y análisis/importación de estados de cuenta con tu propia
  clave en el servidor. Nada se guarda sin confirmación humana.
- **Copias de seguridad locales**: ZIP con JSON versionado, CSV legible y
  comprobantes; exporta todo o solo movimientos y restaura con validación de
  formato/versión/hash. No incluye sesión, token, URL ni claves.
- **Atajos y avisos** (post-v1): atajos del icono (gasto, ingreso, tasas) y
  notificaciones locales de presupuesto y tasa desactualizada, con canales
  separados.
- **Datos locales**: categorías de ingreso por defecto y “Reiniciar datos
  locales” en Ajustes (con confirmación).
- **Ajustes completos**: moneda de visualización, tipo de seguimiento, presupuesto,
  comisiones, tema (claro/oscuro/sistema), idioma (ES/EN/sistema), perfil remoto y
  Acerca de.
- **Bilingüe** español (por defecto) e inglés, con paridad de claves.
- **Sin telemetría, analítica ni blobs propietarios**; licencia MIT, objetivo F-Droid.

## Estado

✅ **v1.6.0 — Copias de seguridad locales** en `main` (PR #15). Release publicada:
[v1.6.0](https://github.com/SuricatoAviones/spentz-trackr-kotlin/releases/tag/v1.6.0)
con APK firmado y checksum SHA-256. Plan en
[`docs/07-plan-de-fases.md`](docs/07-plan-de-fases.md), tablero en
[`docs/08-backlog-tareas.md`](docs/08-backlog-tareas.md) y flujo de trabajo en
[`AGENTS.md`](AGENTS.md). El detalle de versiones está en
[`CHANGELOG.md`](CHANGELOG.md).

## Requisitos

- Android 8.0 (API 26) o superior.
- JDK 17 (el JBR de Android Studio sirve).
- Android SDK con `compileSdk 37` / `targetSdk 36`.
- Android Studio reciente (AGP 9.3.3 + Gradle 9.7.0 + Kotlin 2.4.21).

## Compilar y ejecutar

```powershell
# Windows (PowerShell)
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
.\gradlew.bat test
.\gradlew.bat ktlintCheck lint
```

```bash
# Linux / macOS / CI
./gradlew assembleDebug test ktlintCheck lint
```

Instala el APK de debug en un emulador o teléfono:

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

El detalle del entorno (Android Studio, emulador, SDK) está en
[`docs/09-entorno-y-herramientas.md`](docs/09-entorno-y-herramientas.md).

## Conectar con tu backend

1. Instala el backend de [SuricatoAviones/spentz-trackr](https://github.com/SuricatoAviones/spentz-trackr)
   en tu servidor.
2. En el onboarding elige **Conectar a mi servidor**.
3. Escribe la URL **sin** `/api/v1` (ej. `gastos.midominio.com`); la app añade la ruta.
4. Inicia sesión con tu cuenta (o crea una si el servidor lo permite).

Si la URL es `http://`, la app avisa de que la conexión no va cifrada. Para uso real,
usa HTTPS. La app **no** llama a dolarapi en modo remoto: las tasas las resuelve tu
servidor.

## Release

El APK de release se firma con un keystore **fuera del repositorio**:

```powershell
Copy-Item keystore.properties.example keystore.properties
# edita storeFile, storePassword, keyAlias y keyPassword
.\gradlew.bat assembleRelease
```

Salida: `app/build/outputs/apk/release/app-release.apk`.
Sin `keystore.properties`, Gradle genera un APK **unsigned** (válido para CI/lint).
No commitees nunca `keystore.properties` ni el `.jks`; haz copia de seguridad del
keystore: sin él no podrás actualizar la app en Google Play/F-Droid.

## Privacidad y F-Droid

- Modo local: los movimientos no salen del teléfono. La única petición externa es a
  `ve.dolarapi.com` para las tasas.
- Modo remoto: la app solo habla con la URL de tu servidor.
- Sin SDK de analítica, crash reporting ni publicidad. Ver
  [`docs/10-fdroid.md`](docs/10-fdroid.md) para el empaquetado y la metadata de F-Droid.

## Capturas

Capturas reales de la v1.0.0 en un emulador API 37 (onboarding local, un gasto
de ejemplo y tasas BCV/paralelo reales):

| Inicio | Gastos | Tasas |
|---|---|---|
| ![Inicio](docs/screenshots/06-inicio-con-datos.png) | ![Gastos](docs/screenshots/07-gastos.png) | ![Tasas](docs/screenshots/09-tasas.png) |

| Onboarding | Formulario de gasto | Ajustes |
|---|---|---|
| ![Onboarding](docs/screenshots/01-onboarding-bienvenida.png) | ![Formulario](docs/screenshots/05-formulario-gasto.png) | ![Ajustes](docs/screenshots/08-ajustes.png) |

El resto (estado vacío de Inicio, selección de modo, setup local y ajustes de
apariencia) vive en [`docs/screenshots/`](docs/screenshots/). Se regeneran con
un emulador API 37; ver [`docs/screenshots/README.md`](docs/screenshots/README.md).

## Arquitectura

- **Clean-ish por capas**: `domain` (modelos, repositorios y servicios puros),
  `data` (Room/Retrofit/DataStore) y `feature` (Compose + ViewModel).
- **Un contrato, dos fuentes** (ADR-A01): repositorios local/remoto + delegador por modo.
- **Dinero exacto** (ADR-A03): `BigDecimal`, sin `Double`; Room guarda texto canónico.
- **Conversión congelada** (ADR-001): los equivalentes USD/USDT se calculan al escribir y
  no se recalculan.
- **Sin Hilt en tests**: los repositorios son interfaces y los tests usan fakes.

Detalle en [`docs/02-arquitectura.md`](docs/02-arquitectura.md).

## Roadmap

La v1.6.0 añade planificación (recurrentes y metas), tarjetas de crédito, el
asistente de IA y copias de seguridad locales al núcleo de la v1.0.0 (gastos,
ingresos, catálogos, tasas, dashboard y ajustes). La paridad con la app web sigue
en fases post-v1:

- ~~**F8** Reportes + CSV + estado de cuenta.~~ ✅ (en `main`, PR #8).
- ~~**F9** Gastos mixtos + comprobantes.~~ ✅ (en `main`, PR #10).
- ~~**F10a** Widgets W1–W4.~~ ✅ (en `main`, PR #9).
- ~~**F10b** Atajos + notificaciones.~~ ✅ (en `main`, PR #11).
- ~~**F11** Recurrentes + metas de ahorro.~~ ✅ (en `main`, PR #12).
- ~~**F12** Tarjetas de crédito.~~ ✅ (en `main`, PR #13).
- ~~**F13** IA BYOK.~~ ✅ (en `main`, PR #14).
- ~~**F14a** Backup/export/import local.~~ ✅ (en `main`, PR #15).
- ~~**F14b** Sync offline-first (núcleo: caché Room + cola de altas).~~ ✅
  (en `main`, PR #16; edición/borrado offline, adjuntos y sync incremental quedan
  pendientes).
- ~~**F15** Sync offline-first: edición y borrado de movimientos.~~ ✅
  (en `main`, PR #17; conflictos por campo, adjuntos e idempotencia del backend
  quedan pendientes).

El backlog pendiente posterior a F15 está priorizado en la sección
“Pendiente tras F15” de [`docs/11-hoja-de-ruta-post-v1.md`](docs/11-hoja-de-ruta-post-v1.md)
y en el tablero [`docs/08-backlog-tareas.md`](docs/08-backlog-tareas.md).

Detalle de alcance, dependencias del backend y criterios de salida en
[`docs/11-hoja-de-ruta-post-v1.md`](docs/11-hoja-de-ruta-post-v1.md); diseño de
widgets en [`docs/12-widgets.md`](docs/12-widgets.md).

## Documentación

| Documento | Descripción |
|---|---|
| [`docs/README.md`](docs/README.md) | Índice de la documentación |
| [`docs/01-vision-y-alcance.md`](docs/01-vision-y-alcance.md) | Visión, decisiones de producto y alcance v1 |
| [`docs/02-arquitectura.md`](docs/02-arquitectura.md) | Arquitectura técnica y ADRs |
| [`docs/03-modelo-de-datos.md`](docs/03-modelo-de-datos.md) | Esquema Room local y DTOs de la API |
| [`docs/04-onboarding-y-modos.md`](docs/04-onboarding-y-modos.md) | Primer arranque, modo remoto/local y cambio de modo |
| [`docs/05-integracion-api.md`](docs/05-integracion-api.md) | Endpoints, auth Sanctum y manejo de errores |
| [`docs/06-diseno-ui.md`](docs/06-diseno-ui.md) | Pantallas, navegación y componentes |
| [`docs/07-plan-de-fases.md`](docs/07-plan-de-fases.md) | Plan de fases con criterios de salida |
| [`docs/08-backlog-tareas.md`](docs/08-backlog-tareas.md) | Backlog de tareas detallado |
| [`docs/09-entorno-y-herramientas.md`](docs/09-entorno-y-herramientas.md) | Android Studio / IntelliJ, emulador y convenciones |
| [`docs/10-fdroid.md`](docs/10-fdroid.md) | Empaquetado, metadata y publicación en F-Droid |
| [`docs/11-hoja-de-ruta-post-v1.md`](docs/11-hoja-de-ruta-post-v1.md) | Paridad con la web, fases post-v1 y criterios de salida |
| [`docs/12-widgets.md`](docs/12-widgets.md) | Catálogo y diseño técnico de widgets Glance |
| [`CONTRIBUTING.md`](CONTRIBUTING.md) | Cómo contribuir: ramas, tests, estilo y PRs |
| [`CHANGELOG.md`](CHANGELOG.md) | Historial de versiones (SemVer) |

## Contribuir

Issues y pull requests bienvenidos. Lee [CONTRIBUTING.md](CONTRIBUTING.md) antes de
empezar; el flujo de fases y commits está en [`AGENTS.md`](AGENTS.md).

## Seguridad

¿Encontraste un fallo? **No abras un issue público.** Usa el canal de
[SECURITY.md](https://github.com/SuricatoAviones/spentz-trackr/blob/main/SECURITY.md)
del proyecto.

## Licencia

[MIT](LICENSE).
