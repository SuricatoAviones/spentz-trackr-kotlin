# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/)
y [SemVer](https://semver.org/lang/es/).

## [1.8.0] — 2026-12-01

Edición y borrado offline de movimientos.

### Añadido

- **Edición y borrado offline de movimientos** (F15): gastos e ingresos ya
  sincronizados se pueden editar o borrar sin red. La caché se actualiza al
  instante y la cola envía `PUT`/`DELETE` al reconectar, coalesciendo ediciones y
  borrados. Un `DELETE` 404 se considera idempotente; el refresco conserva los
  cambios pendientes y no resucita filas borradas.
- Room v7 migra los tipos de operación antiguos; detalle de gasto/ingreso
  cache-first y recarga al volver de editar; formularios limitan la espera de tasas
  y los 5xx se tratan como fallo transitorio.

## [1.7.0] — 2026-11-30

Sync offline-first en modo remoto (núcleo).

### Añadido

- **Sync offline-first en modo remoto (F14b, núcleo)**: caché Room separada para
  categorías, orígenes, gastos, ingresos y dashboard; altas de gastos/ingresos sin
  red en una cola con ids temporales, reintento con WorkManager y estados visibles
  en Ajustes (pendientes, última sync, sin conexión y “Sincronizar ahora”). La caché
  y la cola se limpian al cerrar sesión o cambiar de cuenta.
- Política de conflicto documentada (ADR-A16): el servidor manda para filas ya
  sincronizadas. Editar/borrar sin red filas existentes, adjuntos, recurrentes,
  metas, tarjetas e informes siguen siendo online-only en esta entrega.
  Si se pierde la respuesta de un `POST` ya aplicado, el reintento puede duplicar
  hasta que el backend exponga idempotencia.

## [1.6.0] — 2026-11-30

Copias de seguridad locales.

### Añadido

- **Copias de seguridad locales** (F14a): ZIP con `manifest.json` versionado,
  `data.json`, `movimientos.csv` con BOM UTF-8 y comprobantes. Exporta todo
  (incluye tasas, recurrentes, metas, tarjetas y preferencias de negocio) o solo
  movimientos; restauración transaccional con validación de formato, versión,
  modo y hash. No incluye sesión, token, URL del servidor ni claves de IA.
- Pantalla Ajustes → Datos → Copias de seguridad (SAF), solo en modo local, con
  confirmación destructiva y resultados.

## [1.5.0] — 2026-11-30

Asistente de IA BYOK y corrección de red.

### Añadido

- **Asistente de IA** (F13, solo remoto): configuración de proveedor/modelo/clave
  (la clave se queda cifrada en el servidor), prueba de conexión, chat con
  propuestas de gasto que requieren confirmación, lectura de facturas/PDF a
  borrador editable y análisis/importación de estados de cuenta con filas
  revisables.
- **Corrección de red**: el cliente ahora compone el prefijo `/api/v1` sobre la URL
  raíz guardada, como ya documentaba `docs/05`.

## [1.4.0] — 2026-11-30

Pagos recurrentes, metas de ahorro y tarjetas de crédito.

### Añadido

- **Pagos recurrentes** (F11): CRUD con frecuencia, monto/moneda/tasa, categoría,
  pausa, “marcar pagado” (adelanta el vencimiento sin crear movimiento) y
  recordatorio diario de vencidos.
- **Metas de ahorro** (F11): CRUD con objetivo congelado en USD, fecha límite,
  aportes/retiros y cumplimiento automático con progreso.
- Migración Room v3→v4 (`recurring_payments`, `savings_goals`,
  `savings_contributions`), repositorios local/remoto y pantallas accesibles desde
  Ajustes → Planificación.
- **Tarjetas de crédito** (F12): CRUD con banco, marca, límite, días de corte/pago,
  moneda y tasa; la tarjeta posee un origen de pago para que sus consumos sean
  gastos normales. Detalle con ciclo, saldo proyectado, disponible, consumos,
  cortes y abonos; el abono no crea gasto y marca el corte pagado al cubrirlo.
- Migración Room v4→v5 (`credit_cards`, `credit_card_statements`,
  `credit_card_payments`), repositorios local/remoto y pantallas accesibles desde
  Ajustes → Planificación → Tarjetas de crédito.

## [1.3.0] — 2026-11-28

Atajos, notificaciones y gestión de datos locales.

### Añadido

- **Atajos de app** (F10b): Nuevo gasto, Nuevo ingreso, Tasas e Inicio al mantener
  pulsado el icono, con los deep links `spentz://` existentes.
- **Notificaciones locales** (F10b): aviso al 80 % y 100 % del presupuesto (una vez
  por umbral y mes) y tasa desactualizada > 24 h (una vez por día), con canales
  separados y permiso de Android 13+.
- **Categorías de ingreso por defecto** (Salario, Freelance, Ventas, Inversiones,
  Regalos, Otros ingresos) con backfill idempotente para instalaciones locales.
- **Reiniciar datos locales** en Ajustes → Datos: borra movimientos, catálogos,
  tasas y comprobantes, re-siembra defaults y conserva las preferencias.

## [1.2.0] — 2026-11-28

Gastos mixtos y comprobantes.

### Añadido

- **Gastos mixtos** (F9): hasta 6 porciones extra con su propia moneda, monto y tasa;
  el preview y el equivalente congelado suman la porción principal + ítems. El
  detalle muestra el desglose.
- **Comprobantes** (F9, modo local): foto desde la galería, compresión a JPEG
  (≤1600 px), almacenamiento app-scoped, miniatura y borrado junto al gasto.
  Migración Room v2→v3 (`receipt_path`).
- La subida remota de comprobantes queda documentada como deuda: el backend acepta
  multipart, pero su descarga es una ruta web sin token.

## [1.1.0] — 2026-11-28

Reportes, estado de cuenta y widgets.

### Añadido

- **Reportes** (F8): informe anual con 12 meses, variación y desglose por
  categoría/origen; estado de cuenta del mes con neto acumulado, tasa de ahorro,
  gasto diario promedio, comparativa con el periodo anterior, presupuesto y
  mayores gastos. Accesible desde Inicio y Ajustes.
- **Export CSV** del estado de cuenta con BOM UTF-8, RFC 4180, protección contra
  fórmulas y hoja de compartir vía `FileProvider`.
- Agregación local espejo del backend (`ReportAggregator`) sobre los
  equivalentes congelados, y consumo de `GET /reports` + `/reports/statement` en
  modo remoto.
- **Widgets Glance** (F10a): registro rápido (W1), resumen del mes (W2),
  presupuesto (W3) y tasas BCV/paralelo (W4), con deep links `spentz://…`,
  snapshot en DataStore refrescado por WorkManager y ajuste “ocultar montos en
  widgets”.

### Documentación

- Hoja de ruta post-v1 con matriz de paridad web/Android, fases F8–F14,
  dependencias del backend y criterios de salida (`docs/11`).
- Diseño técnico de widgets Glance: catálogo, datos, actualización, deep links,
  privacidad y pruebas (`docs/12`).

## [1.0.0] — 2026-11-26

Primera versión pública del cliente Android de Spentz Trackr.

### Añadido

- **Onboarding** con elección de modo local o remoto, login/registro contra el
  backend (Sanctum) y setup rápido local (moneda, seguimiento y presupuesto).
- **Gastos** en USD, Bs y USDT con comisión Bs (`max(mínimo, monto × %)`),
  método de pago, origen, categoría, fecha/nota y equivalente congelado.
- **Ingresos** con tasa congelada y catálogo propio de categorías.
- **Categorías** con presupuesto, icono/color y borrado bloqueado por
  movimientos.
- **Orígenes de pago** con CRUD y protección de borrado.
- **Tasas** BCV/paralelo desde `ve.dolarapi.com`, sincronización WorkManager
  (~6 h), refresco perezoso al abrir formularios, override manual del día,
  histórico de 30 días y badge **Estimada** sin red (ADR-002).
- **Dashboard** con totales del mes, presupuesto global y por categoría,
  mini-gráfico por categoría y últimos movimientos (Room en local,
  `GET /dashboard` en remoto).
- **Ajustes completos**: moneda de visualización, tipo de seguimiento,
  presupuesto, comisiones, tema claro/oscuro/sistema, idioma ES/EN/sistema,
  perfil remoto (email + servidor + logout) y Acerca de.
- **Bilingüe** ES/EN con paridad de claves.
- **Splash API**, icono adaptativo (incluido monochrome) y estados vacíos
  ilustrados.
- **Accesibilidad**: descripciones en controles, semántica de progreso y
  objetivos táctiles revisados.
- **Release**: R8/ProGuard activo, firma externa por `keystore.properties`,
  metadata de F-Droid (fastlane) y CI con `assembleRelease` de validación.

### Cambiado

- `versionName` pasa a `1.0.0`.
- Las listas principales animan la colocación de sus filas.
- El tema y el idioma se aplican en vivo desde Ajustes.

### Corregido

- Las filas de gastos e ingresos ahora abren su detalle al tocarlas.
- El RadioButton del onboarding no duplica la acción de la tarjeta.
- La lectura de configuración para el override de idioma usa
  `LocalConfiguration` (lint `LocalContextConfigurationRead`).

### Seguridad

- Sin telemetría, analítica ni crash reporting.
- Token Sanctum en almacenamiento cifrado (AndroidX Security).
- `http://` avisado en la UI; se recomienda HTTPS.

[Unreleased]: https://github.com/SuricatoAviones/spentz-trackr-kotlin/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/SuricatoAviones/spentz-trackr-kotlin/releases/tag/v1.0.0
