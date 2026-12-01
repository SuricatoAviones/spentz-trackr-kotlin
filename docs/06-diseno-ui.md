# 06 — Diseño de UI

Jetpack Compose + Material 3, un solo Activity con `Navigation-Compose`. Pantallas
declarativas con state hoisting estricto: los ViewModels exponen `StateFlow<UiState>`,
las composables no conocen repositorios.

## Mapa de navegación

```mermaid
flowchart TD
    O[Onboarding] --> H
    subgraph SCAFFOLD[Barra inferior: Inicio · Gastos · (Ingresos) · Ajustes]
        H[Inicio / Dashboard]
        E[Gastos: lista + filtros]
        I[Ingresos: lista] 
        T[Ajustes]
        EF[Formulario de gasto]
        ED[Detalle de gasto]
        IF[Formulario de ingreso]
        CAT[Categorías y orígenes]
        RT[Tasas]
        RP[Reportes]
        MD[Cambio de modo / login servidor]
    end
    H -.FAB.-> EF
    E --> ED --> EF
    T --> CAT
    T --> RT
    T --> RP
    H --> RP
    T --> MD
    E --> EF
    I --> IF
```

- La pestaña **Ingresos** solo aparece si `tracking_type` ∈ {income, both}; la de
  **Gastos** si ∈ {expenses, both} (uno de los dos siempre visible; si el tipo es
  "expenses" la de ingresos se oculta).
- **FAB global** (＋) en Inicio: abre el formulario de gasto — la acción más frecuente de
  la app (métrica de éxito: < 20 s para registrar).

## Pantallas de la v1

### Onboarding (3–4 pantallas)
Definidas en `04-onboarding-y-modos.md`: bienvenida → elección de modo (radio-cards) →
login del servidor (remoto) o setup rápido (local).

### Dashboard (`Inicio`)
- **Tarjeta de totales del mes**: gasto e ingreso en USD y USDT (según
  `default_display_currency` se destaca una), mes en curso con nombre localizado.
- **Presupuesto**: barra de progreso del presupuesto global del mes
  (gastado/total, color según %).
- **Próximos cortes / vencimientos**: fuera de v1 (recurrentes/tarjetas).
- **Últimos movimientos**: lista compacta (descripción, categoría con su color, monto
  con moneda) — toca y abre el detalle.
- **Mini gráfico** de gasto por categoría del mes (chips de progreso o barras simples;
  sin librería de charts: Compose `Canvas`/`LinearProgressIndicator`).
- Estados: vacío ("Aún no hay movimientos este mes — registra el primero"),
  carga, error (remoto).

### Gastos
- **Lista** agrupada por día (header con fecha localizada y subtotal del día), cada fila:
  icono de la categoría con su color, descripción, método/origen, monto en la moneda
  original + equivalente USD.
- **Filtros** en un `ModalBottomSheet`: mes (selector), categoría (chips), moneda
  (todas/USD/Bs/USDT).
- **Detalle**: todos los campos, comisión y tasa congelada visible ("Tasa aplicada:
  28.5000 Bs/USD (BCV)"), editar/eliminar (confirmación).

### Formulario de gasto — la pantalla más importante de la app
Diseño de **una pantalla con secciones**, no wizard (menos clicks, el wizard cansa con
uso frecuente):

1. **Monto grande** + selector de moneda (segmented: USD · Bs · USDT).
2. Si **Bs**: selector de método (`pago móvil` / `transferencia` / sin método) →
   **comisión precargada** con la regla `max(mín, %)` y **editable** (campo con botón
   "sin comisión"); **tasa precargada** (BCV/paralelo del día o manual) con badge de
   fuente y edición inline; el equivalente USD/USDT se ve **en vivo**.
3. **Porciones extra** (gasto mixto, máx. 6): moneda, monto y tasa propia si es Bs;
   se suman al equivalente congelado total.
4. **Categoría** (chips horizontales con icono/color) y **origen de pago** (dropdown).
5. **Fecha** (default hoy, selector Material), **descripción** y **nota** (opcional).
6. **Comprobante** (solo modo local): cámara/galería, compresión y miniatura; se
   borra con el gasto.
7. Botón guardar fijo abajo; validaciones en línea (monto > 0, tasa > 0 si Bs).

- La tasa **nunca** bloquea: si no hay red ni tasa local, el campo queda libre para
  escritura manual con aviso "no hay tasa del día".
- Equivalente congelado mostrado antes de guardar: "Se registrará como $10.50 /
  10.50 USDT" — sin sorpresas.

### Ingresos
Lista + detalle + formulario, sin método/comisión; mismo patrón de tasa congelada en Bs.

### Categorías y orígenes (`Ajustes → Catálogos`)
Listas con edición (nombre, color de una paleta fija, icono de un set fijo, presupuesto
mensual para categorías, tipo gasto/ingreso al crear). Borrar con gasto/ingreso asociado
→ **bloqueado** con mensaje (espejo del backend FK restrict).

### Tasas (`Ajustes → Tasas`)
- Tarjeta **BCV** y tarjeta **Paralelo** del día (tasa, fuente, "hace X min").
- **Override manual**: "Usar mi tasa de hoy" (queda como `manual`/`user`).
- **Histórico**: lista por fecha (últimos 30 días en v1).
- Botón **Actualizar ahora** (local: dolarapi; remoto: `POST /rates/sync`).

### Reportes (`Inicio → Reportes`, `Ajustes → Reportes`)
- Dos pestañas: **Anual** y **Estado de cuenta**.
- **Anual**: selector de año, totales gastos/ingresos/neto (USD y USDT), gráfico de
  12 meses en Compose (sin librería), desglose por categoría y por origen.
- **Estado de cuenta**: selector de mes, totales, tasa de ahorro, gasto diario
  promedio, comparativa con el periodo anterior, presupuesto del mes, mayores
  gastos y movimientos en orden cronológico con el **neto acumulado** (no es un
  saldo bancario: ADR-012 del backend).
- **Exportar CSV**: escribe en caché y abre la hoja de compartir vía
  `FileProvider`; BOM UTF-8, RFC 4180 y protección contra fórmulas.

### Recurrentes (`Ajustes → Planificación → Pagos recurrentes`)
- Lista ordenada por vencidos, con badge, monto, frecuencia y próximo vencimiento.
- Formulario: nombre, monto/moneda/tasa, frecuencia (diaria…anual), fecha, categoría
  opcional, icono/color, activo y nota; el equivalente USD se congela al guardar.
- Acciones: **marcar pagado** (solo adelanta la fecha; no crea un gasto), pausar/
  reactivar y eliminar con confirmación.
- Recordatorio local diario si hay vencidos.

### Metas de ahorro (`Ajustes → Planificación → Metas de ahorro`)
- Lista con progreso, porcentaje y estado cumplido.
- Formulario: nombre, objetivo/moneda/tasa, fecha límite opcional, icono/color y nota.
- Detalle con aportes: alta/baja de aportes (monto/moneda/tasa/fecha/nota), progreso
  y cumplimiento automático al llegar al objetivo.

### Tarjetas de crédito (`Ajustes → Planificación → Tarjetas de crédito`)
- Lista con banco/nombre, próximo corte, saldo proyectado, disponible, % de uso y
  badge **Estimada** cuando hay movimientos desde el último corte.
- Formulario: banco, nombre, últimos 4 dígitos, marca, moneda, límite, día de corte
  y de pago, interés/mínimo informativos, icono/color, activo y nota.
- Detalle: ciclo vigente, desglose (corte + consumos − abonos), consumos recientes,
  cortes y abonos. Alta de corte (fecha, saldo, mínimo, tasa en Bs, nota) y de abono
  (monto, fecha, corte opcional, tasa en Bs, nota); borrado con confirmación.
- Reglas visibles: los consumos son gastos normales contra el origen de la tarjeta;
  los abonos no son gastos y el corte se marca pagado al cubrirlo.

### Asistente de IA (`Ajustes → Asistente IA`, icono en Inicio y Reportes)
- **Solo modo remoto** (ADR-A15). En local la pantalla explica que no se envía nada a
  ningún proveedor y la app sigue funcionando sin IA.
- **Ajustes**: proveedor del catálogo del backend, modelo sugerido o libre, endpoint
  (OpenCode/Ollama/custom cuando el operador lo permite), clave (nunca se guarda en el
  teléfono; solo se muestra `masked_key`), guardar, guardar+probar y desconectar.
- **Chat**: historial en memoria, respuestas del asistente, errores con `reason`
  (`invalid_key`, `rate_limited`, `disabled`…) y tarjetas de propuesta de gasto que solo
  se guardan tras “Revisar y guardar” (abren el formulario prellenado).
- **Leer factura**: botón en el formulario de gasto (imagen o PDF ≤ 7 MB); vuelca el
  borrador editable y muestra avisos (`no_total`, `low_confidence`, `not_receipt`…).
  Nada se guarda automáticamente.
- **Estado de cuenta**: análisis del periodo con fechas; importación de PDF/capturas
  (máx. 5), filas con categoría/origen revisables, duplicados desmarcados y confirmación
  explícita antes de crear movimientos.
- **Privacidad**: aviso visible de que imágenes, textos y resúmenes salen del teléfono
  hacia el proveedor del usuario.

### Ajustes
- Perfil/estado: remoto → servidor + email ("Sesión: user@x · https://…") con logout;
  local → "Modo local — datos en este teléfono".
- **Cambiar de modo** → flujo de `04-onboarding-y-modos.md`.
- Moneda de visualización, tipo de seguimiento, presupuesto mensual, comisión mínima y
  porcentaje.
- Apariencia (claro/oscuro/sistema), idioma (sistema/es/en) y **ocultar montos en
  widgets**.
- **Notificaciones**: avisos de presupuesto (80 %/100 %) y de tasa desactualizada;
  pide el permiso de Android 13+ al activarlas y usa canales separados.
- **Datos**: “Reiniciar datos locales” (solo modo local) borra movimientos,
  catálogos, tasas y comprobantes, re-siembra las categorías/orígenes por defecto
  y conserva las preferencias; pide confirmación destructiva. **Copias de
  seguridad** permite exportar un ZIP (todo o solo movimientos, con
  JSON/CSV/comprobantes) y restaurarlo con confirmación; solo modo local, sin
  sesión/token/claves.
- Acerca de (versión, licencia, repo).

## Widgets (post-v1)

Los widgets no forman parte de las pantallas Compose: son Glance y se documentan en
[`12-widgets.md`](12-widgets.md). Resumen de producto:

- **W1 Registro rápido** (2×1/4×1): + Gasto / + Ingreso → formulario.
- **W2 Resumen del mes** (4×2): gastos, ingresos y neto.
- **W3 Presupuesto** (2×2/4×2): barra global y restante.
- **W4 Tasas** (2×1): BCV/paralelo y actualización.
- **W5 Últimos movimientos** (4×2/4×4).
- **W6 Categoría configurable** (2×2/4×2).
- **W7 Metas/vencimientos** (4×2, tras F11).

Principios: sin acciones destructivas desde el widget, opción “ocultar montos”,
mismas reglas de dinero congelado y cero telemetría.

## Tema y identidad

- Material 3, **esquema por defecto generado de una semilla verde** (finanzas) hasta que
  el proyecto web defina paleta oficial; modo oscuro completo.
- Tipografía por defecto M3 (`Typography` con ajustes de tamaño si hace falta).
- Iconos: Material Symbols; iconos de categorías = set fijo de ~24 símbolos mapeados a
  nombres (almacenados como string, igual que el backend).
- Formato de montos: `NumberFormat` con locale del teléfono; Bs con separador de miles y
  sin decimales ocultos (2 siempre); USD/USDT con símbolo según locale.

## i18n y accesibilidad

- Español por defecto (`values/`), inglés en `values-en/` — paridad de claves verificada
  por test (ADR-A13).
- `contentDescription` en todos los elementos con significado (chips de categoría, FAB,
  barras de presupuesto), touch targets ≥ 48 dp, contraste AA mínimo.
- Navegación por teclado/scroll restaurable (state de lista persistido por ruta).
