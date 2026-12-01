# 11 — Hoja de ruta post-v1 (paridad con Spentz)

Este documento es la referencia canónica de **qué falta para que el cliente Android
alcance la paridad funcional con la app web de Spentz Trackr** y en qué orden se
hará. El backlog resumido vive en
[`08-backlog-tareas.md`](08-backlog-tareas.md); el diseño detallado de widgets en
[`12-widgets.md`](12-widgets.md).

Estado: **v1.0.0 publicada** (2026-11-26). Lo de abajo es post-v1, sin fechas
comprometidas; cada fase se abrirá en su rama `fase/<n>-<slug>` cuando se priorice.

## Cómo leer “paridad”

No todo lo que hace la web debe existir en Android:

- **Paridad funcional**: el usuario puede hacer en el teléfono lo mismo que en la web
  (capturar, consultar, reportar, automatizar).
- **Solo web**: panel de administración multiusuario, PWA instalable, gestión de la
  instancia, 2FA/passkeys del login web (salvo que el backend exponga un flujo API).
- **Solo Android**: widgets, atajos, notificaciones locales, biométrico, cámara,
  almacenamiento app-scoped y modo local sin servidor.

## Matriz de paridad

| Área | Web / backend | Android v1 | Estado | Fase |
|---|---|---|---|---|
| Onboarding y modos | Login web | Local/remoto | ✅ | — |
| Gastos e ingresos simples | ✅ | ✅ | ✅ | — |
| Categorías con presupuesto | ✅ | ✅ | ✅ | — |
| Orígenes de pago | ✅ | ✅ | ✅ | — |
| Tasas BCV/paralelo/manual | ✅ (sync 5 min) | ✅ (~6 h + lazy) | ✅/⚠️ | — |
| Dashboard | ✅ | ✅ | ✅ | — |
| Gastos mixtos (`expense_items`) | ✅ | ✅ | ✅ | 9 |
| Comprobantes/fotos | ✅ | ✅ local | Subida remota pendiente de API de descarga | 9 |
| Reportes y estado de cuenta | ✅ | ✅ | ✅ | 8 |
| Exportación CSV | ✅ | ✅ | ✅ | 8 |
| Metas de ahorro + aportes | ✅ | ✅ | ✅ | 11 |
| Pagos recurrentes + `pay` | ✅ | ✅ recordatorio | `pay` adelanta fecha; no crea gasto | 11 |
| Tarjetas de crédito | ✅ | ✅ | Origen propio, cortes/abonos; ADR-012 | 12 |
| IA BYOK (chat, escaneo, importación) | ✅ | ✅ | Solo remoto (ADR-A15); clave en el servidor | 13 |
| Notificaciones de presupuesto/vencimientos | Parcial | ✅ presupuesto/tasas | Vencimientos tras F11 | 10/11 |
| Widgets | — | ✅ W1–W4 | W5–W7 pendientes | 10 |
| Atajos de app / share target | — | ✅ atajos | Share target pendiente | 10 |
| Sync offline-first remoto | — | ✅ movimientos | Caché Room + cola de altas/ediciones/borrados; adjuntos e incremental pendientes | 14b/15 |
| Backup/export/import local | ✅ | ✅ | ZIP JSON+CSV+comprobantes, restauración versionada | 14a |
| Bloqueo biométrico | — | ❌ | BiometricPrompt | Quick win |
| Multi-perfil local | — | ❌ | Solo si hay demanda | Post-v1 |
| 2FA/passkeys | ✅ web | ❌/⚠️ | La API de login no expone el flujo | Backend |

## Dependencias del backend

Antes de algunas fases hay que confirmar o ampliar el backend. No se asume nada que
no esté en la API:

| Necesidad | Estado actual | Qué falta |
|---|---|---|
| Comprobantes | `has_receipt` en gastos; subida por verificar | Confirmar `POST/PUT /expenses` multipart y shape de `receipt` |
| Comisiones y presupuesto remotos | `PUT /user/profile` solo acepta `name/email/default_display_currency/tracking_type` | Exponer `min_commission`, `commission_rate`, `monthly_budget` en perfil/`auth/me` |
| Moneda de visualización | `auth/me` no la devuelve | Incluir `default_display_currency` en `userShape()` |
| Reportes | `GET /reports`, `/reports/monthly-summary`, `/reports/statement` | Verificar shapes contra OpenAPI antes de mapear |
| Metas de ahorro | `savings-goals` + contributions | Verificar reglas de aporte/retiro y moneda |
| Pagos recurrentes | `recurring-payments` + `pay` | Confirmar qué crea `pay` (gasto/ingreso) y cómo avanza la fecha |
| Tarjetas de crédito | `credit-cards` + statements/payments | Verificado 2026-11-30: shapes del Presenter y reglas de ciclo/abono |
| IA | `ai/settings`, `chat`, `receipts/scan`, `statement/analyze`, `statements/scan/import` | Verificado 2026-11-30: shapes y errores del `AiController` |
| 2FA/passkeys | Web | Solo si se quiere login API con 2FA; hoy la app usa email/contraseña + Sanctum |

## Fases propuestas

### Fase 8 — Reportes, estado de cuenta y CSV ✅ _completada (2026-11-28, en `main`, PR #8)_

**Objetivo**: que el usuario pueda responder “¿cómo voy?” y sacar sus datos.

**Alcance**

- `ReportRepository` local/remoto/delegador (ADR-A01) con:
  - informe anual: totales, 12 meses con variación, desglose por categoría/origen,
  - estado de cuenta por periodo con neto acumulado.
- Pantalla **Reportes** accesible desde Inicio y Ajustes: pestañas anual/estado de
  cuenta, selector de año/mes, tarjetas de totales, gráfico de 12 meses (Compose,
  sin librería) y lista de movimientos con neto acumulado.
- **CSV** con BOM UTF-8, `FileProvider` y hoja de compartir; mismas columnas que
  el backend (`StatementController@export`):
  `fecha,tipo,descripcion,categoria,origen,moneda,monto,equivalente_usd,neto_acumulado_usd`.
- Remoto: `GET /reports` y `GET /reports/statement`; local: agregaciones en
  `ReportAggregator` sobre los equivalentes congelados (`BigDecimal`).
  `GET /reports/monthly-summary` queda disponible para widgets (F10).
- Tests: totales del reporte = suma de la lista; CSV bien escapado; estado de
  cuenta cuadra; mapeo de los shapes reales del backend.

**Criterios de salida**

- [x] Reporte anual coincide con Dashboard y con la lista del mes (mismos
      equivalentes congelados y mismos redondeos).
- [x] Comparativo de 12 meses con los meses sin movimientos en cero.
- [x] Estado de cuenta con neto acumulado correcto y exportable.
- [x] CSV abre en Excel/LibreOffice con acentos y montos correctos (BOM UTF-8,
      coma decimal y punto de miles, RFC 4180).

**Complejidad**: S/M. **Riesgo**: shapes de reportes remotos (verificados contra
`ReportController` y `AccountStatementService`).

### Fase 9 — Gastos mixtos y comprobantes ✅ _completada (2026-11-28, en `main`, PR #10)_

**Objetivo**: paridad real de captura con la web.

**Alcance**

- UI de **porciones extra** (`expense_items`): moneda, monto y tasa por porción;
  alta/edición/borrado; el preview y el congelado suman la porción principal +
  ítems. ✅
- Detalle de gasto con desglose de ítems y total congelado. ✅
- **Comprobante** local: galería, compresión (máx. 1600 px, JPEG 82), almacenamiento
  en `filesDir/receipts`, miniatura, borrado y persistencia. ✅
- Remoto: el backend acepta `receipt` multipart, pero su descarga es una ruta web
  con sesión (no API con token); se documenta como deuda y se mantiene **solo local**.
- Migración Room v2→v3 (`expenses.receipt_path`). ✅

**Criterios de salida**

- [x] Gasto mixto (Bs + USD) congela cada porción y el total coincide con la
      suma de equivalentes (verificado: 10 USD + 280 Bs/28 = $20.00).
- [x] Editar/eliminar un ítem recalcula una sola vez al guardar.
- [x] El comprobante sobrevive a reinicios y se borra con el gasto (verificado en
      emulador: archivo eliminado y dashboard vuelve al total anterior).
- [x] Sin red, el comprobante local sigue disponible.

**Complejidad**: M. **Riesgo**: multipart confirmado para subida, pero sin descarga
autenticada por API; las imágenes se comprimen antes de guardarlas.

### Fase 10 — Widgets, atajos y notificaciones ✅ _completada (2026-11-28; widgets en `main` PR #9, F10b en `main` PR #11)_

**Objetivo**: que registrar y consultar no requiera abrir la app.

**Alcance**

- Widgets Glance según [`12-widgets.md`](12-widgets.md): ✅ **W1–W4 implementados**
  (registro rápido, resumen del mes, presupuesto y tasas) con snapshot en
  DataStore, deep links `spentz://…` y ajuste “ocultar montos en widgets”.
- **Atajos de app** al mantener pulsado el icono: Nuevo gasto, Nuevo ingreso,
  Tasas, Inicio. ✅ estáticos con los mismos deep links.
- **Notificaciones** (Android 13+ con permiso): presupuesto 80 %/100 % y tasa
  desactualizada (> 24 h en local). ✅ Canales separados y aviso una vez por
  umbral/mes y por día. Los vencimientos recurrentes llegan con F11.
- Deep links `spentz://…` y manejo en `MainActivity`/`NavHost`. ✅
- Ajuste “ocultar montos en widgets”. ✅
- Extras pedidos: **categorías de ingreso por defecto** (con backfill idempotente)
  y **“Reiniciar datos locales”** en Ajustes. ✅

**Criterios de salida**

- [x] Los widgets se actualizan al abrir/cerrar la app, cada 30 min y al cambiar
      preferencias (no hacen red en `provideGlance`; el snapshot lo refresca un
      worker con el dashboard del modo activo).
- [x] Los widgets respetan tema claro/oscuro y el ajuste de privacidad.
- [x] Tocar un widget abre la pantalla correcta (probado en emulador con W1, W2
      y W4).
- [x] Las notificaciones no se duplican (estado por mes/día) y se pueden
      desactivar por canal (dos canales separados).

**Complejidad**: M. **Riesgo**: limitaciones de actualización de App Widgets.

### Fase 11 — Pagos recurrentes y metas de ahorro ✅ _completada (2026-11-30, en `main`, PR #12)_

**Objetivo**: automatizar lo que se repite y ahorrar con un objetivo.

**Alcance**

- **Recurrentes**: CRUD, próxima fecha, monto/moneda/tasa/categoría, pausa,
  “marcar pagado” e historial mínimo (`last_paid_at`). **Marcar pagado no crea un
  movimiento**: guarda la fecha y adelanta el vencimiento con la regla de Carbon
  (`+N meses` desborda si el día no existe); el gasto/ingreso se registra aparte,
  como en el backend (`MarkRecurringPaymentPaidAction`). ✅
- **Metas**: CRUD, objetivo congelado en USD, fecha límite, icono/color, aportes y
  retiros, progreso, cumplimiento automático y borrado en cascada. ✅
- Tablas Room nuevas + migración v3→v4; dominio y repositorios local/remoto. ✅
- **Recordatorios** de vencidos con WorkManager/notificaciones locales (una vez
  por día). ✅

**Criterios de salida**

- [x] Marcar pagado **no duplica** ni crea movimientos: solo adelanta el
      vencimiento (verificado en emulador).
- [x] La meta muestra progreso correcto tras aportar/retirar y se marca cumplida
      sola al llegar al objetivo (con camino de vuelta).
- [x] El recordatorio de vencidos respeta la fecha local y no se repite el mismo
      día.
- [x] Remoto y local comparten contrato de repositorio.

**Complejidad**: L. **Riesgo**: reglas del backend para `pay` y aportes (leídas
del código; `pay` no crea gasto).

### Fase 12 — Tarjetas de crédito ✅ _completada (2026-11-30, en `main`, PR #13)_

**Objetivo**: cubrir el modelo de tarjetas con cortes y abonos.

**Alcance**

- Leer primero `docs/12-tarjetas-de-credito.md` y ADR-012 del backend.
- Modelo local espejo: tarjeta, corte/estado de cuenta y abonos; moneda y tasa
  cuando aplique.
- Pantallas: lista de tarjetas, detalle, corte actual, historial de cortes y
  abonos; saldo/consumo disponible.
- Repositorios local/remoto; endpoints `credit-cards`,
  `statements`, `payments`.
- Reportes: incluir tarjetas en el estado de cuenta si el backend lo hace.

> Implementado: la tarjeta posee un `PaymentSource` (los consumos son gastos
> normales), Room v5 y repositorios local/remoto/delegador. El saldo proyectado
> es `max(0, último corte + consumos nativos − abonos nativos)`; los movimientos
> extranjeros no suman al nativo y se avisan. El abono no crea gasto y marca el
> corte pagado al cubrirlo. Reportes no cambian: los consumos ya entran como
> gastos y los abonos no son movimientos.

**Criterios de salida**

- [x] Un corte y un abono actualizan el saldo correctamente.
- [x] Una tarjeta en Bs congela la tasa al registrar el corte/abono.
- [x] El historial cuadra con la web (shapes y reglas verificados contra el backend).

**Complejidad**: L. **Riesgo**: modelo de saldo híbrido; leer ADR antes de codear.

### Fase 13 — IA BYOK ✅ _completada (2026-11-30, en `main`, PR #14)_

**Objetivo**: asistente con la clave del usuario, sin telemetría.

**Alcance**

- Ajustes de IA: proveedor (OpenAI, Claude, Gemini, Mistral, Groq, DeepSeek,
  OpenRouter, OpenCode, Ollama), clave, modelo y “probar conexión”.
- Clave en almacenamiento cifrado (AndroidX Security) y nunca en logs.
- **Remoto**: usar los endpoints `ai/*` del backend (la clave vive en el servidor).
- **Local**: decidir entre llamar directo al proveedor con consentimiento
  explícito o no ofrecer IA local en v1; documentar la decisión y el aviso de
  privacidad/coste.
- Funciones: chat sobre finanzas, escaneo de factura → borrador de gasto,
  análisis/importación de estado de cuenta → movimientos propuestos que el
  usuario confirma.
- Nada se guarda como movimiento sin confirmación humana.

> Decisión (ADR-A15): **IA solo en modo remoto**. La app nunca guarda la clave ni
> llama directo a un proveedor; la clave se cifra en el servidor del usuario y la
> app solo recibe `has_key`/`masked_key`. En local no se ofrece IA y la app sigue
> funcionando sin ella. Consecuencia: cero claves en DataStore/Room/backups del
> teléfono y una sola implementación de prompts/drivers (la del backend).

**Criterios de salida**

- [x] La clave no aparece en logs, backups ni crash reports (no se guarda en el teléfono).
- [x] Una factura escaneada propone un borrador editable, no guarda sola.
- [x] Si el proveedor falla, la app sigue funcionando sin IA.
- [x] Se avisa de que las imágenes/textos salen del teléfono.

**Complejidad**: L. **Riesgo**: coste, privacidad, límites de proveedores.

### Fase 14a — Backup/export/import local ✅ _completada (2026-11-30, en `main`, PR #15)_

**Objetivo**: no perder datos y poder restaurarlos en este teléfono o en uno limpio.

**Alcance**

- ZIP con `manifest.json` versionado, `data.json` (esquema propio), `movimientos.csv`
  legible y `receipts/` con los comprobantes.
- Exportar **todo** (movimientos, catálogos, tasas, recurrentes, metas, tarjetas y
  preferencias de negocio) o **solo movimientos** (gastos/ingresos + catálogos
  necesarios).
- Restauración con validación de formato, versión, modo local y hash SHA-256;
  reemplaza los datos locales en una transacción. No toca sesión, token, URL del
  servidor ni claves de IA.
- Pantalla en Ajustes → Datos, con SAF (`CreateDocument`/`OpenDocument`), progreso,
  resultado y confirmación antes de restaurar.

**Criterios de salida**

- [x] Exportar e importar en un teléfono limpio reproduce los datos.
- [x] El ZIP abre en herramientas estándar y el CSV conserva acentos/montos.
- [x] Una copia corrupta, de otro modo o de una versión futura se rechaza.

**Complejidad**: M. **Riesgo**: compatibilidad de esquema y comprobantes huérfanos.

### Fase 14b — Sync offline-first (núcleo) ✅ _completada_

**Objetivo**: usar el modo remoto sin conexión y sincronizar sin duplicar.

**Alcance entregado**

- Caché Room propia del remoto (`spentz-remote-cache.db`, mismo esquema), separada
  del `spentz.db` local: categorías, orígenes, gastos, ingresos y dashboard se leen
  de la caché y se refrescan con throttle (2 min) contra la API.
- Cola `pending_sync` para **altas** de gastos e ingresos sin red, con ids negativos
  estables (`MIN(id) - 1`), payload JSON del request y reintento con WorkManager
  cuando vuelve la red. Al sincronizar: `POST`, borrado de la fila temporal y
  refresco completo; sin duplicados.
- Estados visibles en Ajustes: pendientes, última sincronización, sin conexión,
  error y “Sincronizar ahora”. La caché y la cola se borran al cerrar sesión o
  cambiar de cuenta, con aviso si quedan cambios sin enviar.
- Política de conflicto documentada en ADR-A16: el servidor manda para filas ya
  sincronizadas y esta entrega no sobrescribe ediciones remotas.

**Pendiente para una fase posterior**

- **Resuelto en F15**: editar y borrar sin red filas ya sincronizadas.
- Tombstones explícitos y sync incremental.
- Adjuntos/comprobantes remotos, recurrentes, metas, tarjetas e informes offline.
- Idempotencia en el backend para evitar duplicados si se pierde la respuesta de
  un `POST` que el servidor ya aplicó.
- Resolución de conflictos por campo y pruebas de integración con backend real.

**Criterios de salida**

- [x] En remoto sin red se puede consultar y registrar gastos/ingresos; al volver
      la red se sincroniza sin duplicar (verificado en emulador API 37 con mock).
- [x] Los conflictos tienen una política documentada y visible (ADR-A16 y estado
      de sincronización en Ajustes).

**Complejidad**: L el núcleo entregado; el resto del alcance original (XL) queda
como proyecto aparte. **Riesgo**: IDs, conflictos y tamaño de la caché.

### Fase 15 — Sync offline-first: edición y borrado ✅ _completada_

**Objetivo**: completar el flujo de movimientos del modo remoto sin red.

**Alcance entregado**

- Cola con tipos explícitos `expense_create/update/delete` e
  `income_create/update/delete` (Room v7 migra los tipos antiguos).
- Edición offline optimista de gastos e ingresos ya sincronizados: la caché se
  actualiza al guardar y el `PUT` se envía después.
- Borrado offline optimista: la fila desaparece de listas/dashboard y el `DELETE`
  se encola. Un `DELETE` 404 se considera éxito idempotente.
- Coalescencia de la cola: editar temporal actualiza el alta; editar sincronizada
  reemplaza la edición pendiente; borrar descarta ediciones pendientes; borrar
  temporal elimina el alta.
- Refresco seguro: conserva filas con edición pendiente, excluye borrados
  pendientes y no refresca si queda una operación con error para no pisar el
  cambio local.
- Detalle de gasto/ingreso cache-first y recarga al volver de editar; formularios
  limitan la espera de tasas para no bloquearse sin red; los 5xx se tratan como
  fallo transitorio y se encolan al crear.

**Pendiente para una fase posterior**

- Conflictos por campo con versión/ETag (hoy la edición es last-write-wins) y
  tombstones explícitos.
- Idempotencia de `POST` en el backend, sync incremental y adjuntos remotos.
- Recurrentes, metas, tarjetas e informes offline.

**Criterios de salida**

- [x] Editar y borrar gastos/ingresos sincronizados sin red, y verlo reflejado al
      volver la conexión sin duplicar ni resucitar filas.
- [x] La cola coalesce operaciones y los errores quedan visibles en Ajustes.

**Complejidad**: M. **Riesgo**: conflictos entre dispositivos sin versionado.

## Pendiente tras F15 (cierre de sesión 2026-12-01)

**Estado**: `main` en **v1.8.0** (tag y release), PR #17 mergeado, CI en verde y
128 tests JVM. El modo remoto ya cubre lectura, alta, edición y borrado de
gastos/ingresos con caché Room y cola offline. Nada de lo siguiente bloquea la
v1.8.0; es el backlog para las próximas sesiones, en orden recomendado.

### P1 — Sync y conflictos

- **Versionado/ETag**: el backend debe exponer `updated_at`/`version` en gastos e
  ingresos. El cliente enviará `If-Match` (o versión) y resolverá `409` con merge
  por campo o elección explícita. Hoy la edición offline es *last-write-wins*.
- **Idempotencia de `POST`**: guardar una `Idempotency-Key` por alta en
  `pending_sync` (Room v8), reutilizarla en reintentos y que el backend deduplique.
  Evita duplicados si se pierde la respuesta de un alta ya aplicada.
- **Reintentos 4xx**: distinguir error permanente de fallo transitorio; no reintentar
  indefinidamente con WorkManager. Añadir acción para descartar la operación o
  reabrir el borrador con el payload.
- **Tombstones y delta sync**: `updated_since` + ids borrados + paginación en el
  backend; reconciliación incremental en el cliente y tombstones con TTL. Hoy se
  refresca la lista completa y los borrados se filtran mientras están en cola.
- **Refresco parcial**: un endpoint que falla cancela todo el refresco; separar
  catálogos, gastos e ingresos para que un fallo no bloquee el resto.
- **Pruebas de integración**: Room migration tests (v5→v6→v7→…), tests de DAO para
  coalescencia/refresco y una suite contra un backend real o Testcontainers.

### P1 — Dependencias del backend

- `updated_at`/`version`/`ETag` en movimientos y `If-Match` en `PUT`.
- `Idempotency-Key` en `POST /expenses` e `POST /incomes`.
- Delta sync (`updated_since`, ids borrados) y paginación de listados.
- Subida multipart de comprobantes y ruta API autenticada de descarga (`receipts[].url`
  hoy apunta a la web con sesión).
- Exponer comisiones, presupuesto y moneda de visualización en `auth/me`/
  `PUT /user/profile` para que la web y Android compartan ajustes.

### P2 — Cobertura offline pendiente

- Recurrentes: crear/editar/pausar/borrar y `pay` sin red (fechas y conflictos).
- Metas de ahorro y aportes offline.
- Tarjetas de crédito, cortes y abonos offline.
- Reportes, estado de cuenta y CSV desde caché remota (hoy son online-only).
- Comprobantes remotos (bloqueados por la ruta de descarga autenticada).
- Widgets en remoto (hoy último snapshot local; ver `12-widgets.md`).
- La IA sigue siendo solo remota por ADR-A15; no se planea offline.

### P2 — Calidad y deuda técnica

- Probar en dispositivo físico y matriz de APIs; hoy la verificación es emulador
  API 37 + mock.
- CI con emulador para `connectedDebugAndroidTest`, migraciones Room y flujos de
  sync reales.
- Retirar `fallbackToDestructiveMigration` cuando las migraciones publicadas estén
  cubiertas por tests.
- Baseline profiles/startup, tablets/plegables (`WindowSizeClass`) y dynamic color.
- Bloqueo biométrico, share target y enlaces de “Acerca de”.
- Revisar metadata F-Droid/fastlane en cada release.

### P3 — Quick wins

Ver la tabla de [quick wins](#quick-wins-no-son-fases-completas): atajos, share
target, biométrico, frecuencia de tasas, dynamic color, tablets, baseline profiles,
tests de captura y enlaces de “Acerca de”.

### Orden sugerido para la próxima fase

1. **F16 — Conflictos y versionado** si el backend puede exponer versión/ETag e
   idempotencia en esta iteración. Es el riesgo real del sync multi-dispositivo.
2. Si el backend no cambia, **F16 — Recurrentes y metas offline**, que reutiliza la
   cola y la caché ya existentes.
3. **F17 — Comprobantes remotos** cuando exista subida/descarga autenticada.
4. En paralelo, tests de migración/integración y los quick wins de menor riesgo.

## Quick wins (no son fases completas)

| Mejora | Esfuerzo | Nota |
|---|---|---|
| Atajos de app (long-press) | S | Nuevo gasto/ingreso, Tasas, Inicio |
| Share target de imágenes/PDF | S/M | Base para comprobantes e IA |
| Bloqueo biométrico | S | BiometricPrompt + ajuste |
| Ajuste de frecuencia de tasas | S | Evaluar 30/60 min frente a batería |
| Dynamic color / Material You | S | Opcional, sin Play Services |
| Tablets y plegables | M | `WindowSizeClass`, dos paneles |
| Baseline profiles / startup | M | Arranque y scroll |
| Tests de captura y CI con emulador | M | Suite más estable |
| Enlaces `Acerca de` | S | Repo, licencia, changelog, F-Droid |

## Decisiones abiertas

| Pregunta | Opciones | Impacto |
|---|---|---|
| ¿IA local? | Solo remoto / BYOK directo con consentimiento | Privacidad, coste, complejidad |
| ¿Widgets en remoto? | Solo local / caché de último snapshot | UX y complejidad de caché |
| ¿Sync o backup primero? | Backup JSON primero / sync completo | Riesgo y tiempo |
| ¿2FA en API? | Mantener email/contraseña / ampliar backend | Seguridad de instancias con 2FA |
| ¿Frecuencia de tasas local? | 6 h / 60 min / 30 min | Frescura vs batería |
| ¿Multi-perfil local? | No / sí | Solo si hay demanda |

## Definition of Done por fase

Cada fase post-v1 repite el flujo de `AGENTS.md`:

- Rama `fase/<n>-<slug>` desde `main`.
- Commits convencionales por tarea, referencia `docs/08 F<n>-<tarea>`.
- `ktlintCheck`, `lint`, `test`, `assembleDebug`, `assembleRelease` y
  `assembleDebugAndroidTest` en verde.
- Documentación actualizada: `07`, `08`, este documento y `12` si toca widgets.
- Capturas nuevas si hay UI.
- PR con criterios de salida verificados y cómo probarlo a mano.
