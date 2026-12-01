# AGENTS.md

Guía operativa para agentes (humanos o IA) que trabajan en este repositorio.
La referencia de producto, arquitectura y fases vive en [`docs/`](docs/README.md);
este archivo define **cómo** se trabaja aquí.

## Reglas de oro

1. **La documentación es la especificación.** Si el código y `docs/` divergen, se
   corrige el que esté mal y se explica en el commit — nunca divergen en silencio.
2. **Las reglas de negocio se heredan del backend**
   ([SuricatoAviones/spentz-trackr](https://github.com/SuricatoAviones/spentz-trackr),
   ADR-001…013): conversión congelada al escribir, USDT 1:1 con USD, comisión
   `max(mínimo, monto × %)`, esquema espejo. No se re-discuten aquí; los ADRs
   propios de Android están en `docs/02-arquitectura.md`.
3. **Sin telemetría, sin analítica, sin blobs propietarios** (objetivo: F-Droid).
   Licencia MIT.
4. **Bilingüe ES/EN**: todo texto de UI va por `res/values/strings.xml` (español,
   default) y `res/values-en/strings.xml`. Paridad de claves obligatoria.
5. **El proyecto se desarrolla en español**; la app es bilingüe.

## Flujo de trabajo: ramas, commits y PRs

- **Una rama por fase**: `fase/<n>-<slug>`, creada desde `main` al iniciar la
  fase (ej. `fase/1-onboarding-modos`, `fase/2-dominio-datos`). `main` solo
  recibe merges de fase (y documentación/planificación de forma puntual).
- **Commits detallados por tarea**: cada tarea de `docs/08-backlog-tareas.md`
  produce al menos un commit [Conventional Commits](https://www.conventionalcommits.org/es/):
  - Prefijos: `feat:` funcionalidad · `fix:` corrección · `test:` solo tests ·
    `refactor:` · `docs:` · `chore:` build/tooling · `ci:`.
  - El asunto explica el **qué**; el cuerpo (cuando aporte) el **porqué** y las
    decisiones. Referencia la tarea al final del asunto: `(docs/08 F3-5)`.
- **Al terminar la fase → Pull Request a `main`**:
  1. La rama `fase/<n>-<slug>` debe estar en verde:
     `gradlew ktlintCheck lint test` y `gradlew assembleDebug`.
  2. El PR se titula `Fase <n>: <nombre>` y su descripción incluye: qué se
     implementó, qué criterios de salida de `docs/07-plan-de-fases.md` quedaron
     verificados (y cuáles quedan para la siguiente) y cómo probarla a mano.
  3. Los checkboxes de `docs/08-backlog-tareas.md` se marcan **dentro del PR**
     (no después del merge).
  4. Merge → la siguiente fase abre su rama desde el `main` actualizado.
  - Si no hay credenciales de GitHub disponibles para abrir el PR, se avisa y
    se deja la rama lista con un resumen para que el humano lo abra.
- **Calidad mínima en cada PR**: el CI
  (`.github/workflows/android-ci.yml`) corre ktlint + lint + tests en cada
  push/PR y `assembleDebug` + artefacto APK en `main`; nada se hace merge con CI
  en rojo.

## Skills locales (`.agents/skills/`)

`.agents/`, `.ai/` y `.cursor/` están en `.gitignore`: son tooling local, no
parte del proyecto. `.agents/skills/` contiene skills por superficie — **cargar
la correspondiente antes de tocar cada área**:

| Superficie | Skill a usar |
|---|---|
| Gradle, version catalog, plugins | `android-gradle-build-logic` |
| UI Jetpack Compose | `android-compose-foundations` |
| Kotlin base (idioms, nullability, sellados) | `android-kotlin-core` |
| Coroutines / Flow | `android-coroutines-flow` |
| Inyección con Hilt | `android-di-hilt` |
| Red: Retrofit + OkHttp | `android-networking-retrofit-okhttp` |
| Tests unitarios | `android-testing-unit` |
| Capas / repositorios / use cases | `android-architecture-clean` |

## Comandos frecuentes

```powershell
.\gradlew assembleDebug       # compilar APK debug (requiere SDK; ver docs/09)
.\gradlew ktlintFormat       # autocorregir formato
.\gradlew ktlintCheck        # verificar estilo
.\gradlew lint               # Android Lint
.\gradlew test               # tests unitarios (JVM)
```

JDK del entorno local: el JBR de Android Studio
(`C:\Program Files\Android\Android Studio\jbr`, Java 25) vía `JAVA_HOME`.
El bytecode target es Java 17 (compatible con CI y cualquier JDK 17+).

## Estado (mantener esta sección al día en cada fase)

- **Fase 0 — Fundaciones**: ✅ completada (2026-11-25) y en `main`.
- **Fase 1 — Onboarding y modos**: ✅ completada (2026-11-25) y en `main` (PR #1).
- **Fase 2 — Dominio del dinero y datos**: ✅ completada (2026-11-26) y en `main` (PR #2).
- **Fase 3 — Gastos**: ✅ completada (2026-11-26) y en `main` (PR #3).
- **Fase 4 — Ingresos y catálogos**: ✅ completada (2026-11-26) y en `main` (PR #4).
  CRUD de ingresos (con tasa congelada en Bs), gestión de categorías (con presupuesto,
  icono/color picker y borrado bloqueado), orígenes de pago,
  `TrackingSettingsRepository`, pestaña Ingresos.
- **Fase 5 — Tasas**: ✅ completada (2026-11-26) y en `main` (PR #5).
  `DolarApiClient` + `RatesSyncWorker` (WorkManager con Hilt), refresco perezoso
  "si > 60 min" no bloqueante, badge Estimada (ADR-002), pantalla de Tasas con
  override manual, histórico de 30 días y "Actualizar ahora" (local/remoto).
- **Fase 6 — Dashboard y ajustes completos**: ✅ completada (2026-11-26) y en `main`
  (PR #6). Dashboard local/remoto con totales congelados, presupuesto global y por
  categoría, mini-gráfico y últimos movimientos; ajustes completos (moneda display,
  tracking type, presupuesto, comisiones, tema, idioma, perfil remoto y Acerca de)
  con tema/idioma aplicados en vivo.
- **Fase 7 — Pulido y release v1**: ✅ completada (2026-11-26) y en `main` (PR #7).
  Splash API + icono adaptativo/monochrome, estados vacíos ilustrados y
  micro-animaciones, pasada de accesibilidad, R8 + firma de release fuera del repo,
  README/CONTRIBUTING/CHANGELOG y evaluación F-Droid con metadata fastlane.
  Tag `v1.0.0` y GitHub Release publicados con APK firmado + checksum.
- **Post-v1 F8 — Reportes + CSV + estado de cuenta**: ✅ completada (2026-11-28) y
  en `main` (PR #8). `ReportRepository` local/remoto/delegador, informe anual,
  estado de cuenta con neto acumulado, pantalla Reportes y export CSV
  (BOM UTF-8 + `FileProvider`).
- **Post-v1 F9 — Gastos mixtos + comprobantes**: ✅ completada (2026-11-28) y en
  `main` (PR #10). Porciones extra con tasa propia, comprobante local comprimido
  con migración Room v2→v3 y detalle con desglose. Subida remota pendiente de una
  ruta API autenticada de descarga.
- **Post-v1 F10a — Widgets Glance W1–W4**: ✅ completada (2026-11-28) y en `main`
  (PR #9). Snapshot en DataStore + `WidgetRefreshWorker`, registro rápido,
  resumen, presupuesto y tasas; deep links y toggle de privacidad.
- **Post-v1 F10b — Atajos, notificaciones y datos**: ✅ completada (2026-11-28) y
  en `main` (PR #11). Shortcuts estáticos, avisos de presupuesto (80 %/100 %) y
  tasa desactualizada con canales separados, categorías de ingreso por defecto
  con backfill y “Reiniciar datos locales” en Ajustes.
- **Post-v1 F11 — Recurrentes y metas**: ✅ completada (2026-11-30) y en `main`
  (PR #12). Recordatorios con avance tipo Carbon (marcar pagado no crea movimiento),
  metas con aportes y cumplimiento automático, Room v4 y recordatorio local de
  vencidos.
- **Post-v1 F12 — Tarjetas de crédito**: ✅ completada (2026-11-30) y en `main`
  (PR #13). Tarjeta con origen de pago propio (consumos = gastos normales), cortes
  y abonos, saldo proyectado híbrido, Room v5 y pantallas de
  lista/formulario/detalle.
- **Post-v1 F13 — IA BYOK**: ✅ completada (2026-11-30) y en `main` (PR #14).
  IA solo en remoto (ADR-A15): ajustes proveedor/modelo/clave en el servidor, chat,
  lectura de facturas a borrador y análisis/importación de estados de cuenta con
  confirmación humana. En local no se envía nada.
- **Post-v1 F14a — Backup/export/import local**: ✅ completada (2026-11-30) y en
  `main` (PR #15). ZIP con manifest versionado, JSON, CSV y comprobantes;
  exportación todo/solo movimientos y restauración transaccional con validación
  de formato/versión/modo/hash. Solo modo local.
- **Post-v1 F14b — Sync offline-first (núcleo)**: ✅ completada (2026-11-30) y en
  `main` (PR #16). Caché Room separada para el remoto, cola de altas de
  gastos/ingresos sin red, ids temporales estables, sync con WorkManager,
  dashboard desde caché y estado en Ajustes. Editar/borrar offline filas ya
  sincronizadas, adjuntos, recurrentes, metas, tarjetas, informes e idempotencia
  del backend quedan pendientes.
- **Post-v1 F15 — Sync offline-first: edición y borrado**: ✅ completada
  (2026-12-01) y en `main` (PR #17). Edición/borrado optimistas de gastos e
  ingresos ya sincronizados, cola `update`/`delete` coalescente, refresco que
  conserva cambios pendientes, 404 idempotente y detalle cache-first. Conflictos
  por campo/ETag, tombstones explícitos, adjuntos, recurrentes/metas/tarjetas e
  idempotencia de `POST` quedan pendientes.
- **Release v1.1.0**: tag y GitHub Release con APK firmado + checksum
  (Reportes + Widgets).
- **Release v1.2.0**: tag y GitHub Release con APK firmado + checksum
  (Gastos mixtos + comprobantes).
- **Release v1.3.0**: tag y GitHub Release con APK firmado + checksum
  (Atajos, notificaciones y datos).
- **Release v1.4.0**: tag y GitHub Release con APK firmado + checksum
  (Recurrentes, metas de ahorro y tarjetas de crédito).
- **Release v1.5.0**: tag y GitHub Release con APK firmado + checksum
  (Asistente IA BYOK y corrección del prefijo `/api/v1`).
- **Release v1.6.0**: tag y GitHub Release con APK firmado + checksum
  (Copias de seguridad locales).
- **Release v1.7.0**: tag y GitHub Release con APK firmado + checksum
  (Sync offline-first: caché remota y cola de altas).
- **Release v1.8.0**: tag y GitHub Release con APK firmado + checksum
  (Sync offline-first: edición y borrado).
- **Siguiente**: backlog post-F15 documentado en
  [`docs/11`](docs/11-hoja-de-ruta-post-v1.md) (sección “Pendiente tras F15”) y en
  [`docs/08`](docs/08-backlog-tareas.md). Recomendado: F16 de versionado/conflictos
  si el backend expone ETag/versión e idempotencia; si no, F16 de recurrentes y
  metas offline. Después: comprobantes remotos, tests de migración/integración y
  quick wins;
  hoja de ruta en [`docs/11-hoja-de-ruta-post-v1.md`](docs/11-hoja-de-ruta-post-v1.md),
  diseño de widgets en [`docs/12-widgets.md`](docs/12-widgets.md) y tablero en
  `docs/08`.
