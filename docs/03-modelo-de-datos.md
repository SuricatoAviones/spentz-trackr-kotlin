# 03 — Modelo de Datos

Dos almacenes, un modelo. El **dominio** (`domain/model`) es único; cada modo lo materializa
distinto: **Room/SQLite** en local, **DTOs JSON** en remoto. El esquema local es espejo del
ER del backend (`spentz-trackr/docs/03-modelo-de-datos.md`) — solo tablas de negocio, sin
infraestructura Laravel.

Regla de dinero (ADR-A03): `BigDecimal` en Kotlin, **TEXT decimal canónico** en Room,
número-o-string en JSON. Montos a 2 decimales, tasas a 4, redondeo `HALF_UP`.

## Diagrama ER — esquema local v1 (Room)

```mermaid
erDiagram
    user_prefs ||--o| nothing : "fila única (id=1)"
    categories ||--o{ expenses : clasifica
    categories ||--o{ incomes : clasifica
    payment_sources ||--o{ expenses : origina
    expenses ||--o{ expense_items : "tiene (mixto)"
    categories ||--o{ recurring_payments : "categoría opcional"
    savings_goals ||--o{ savings_contributions : aportes
    incomes ||--o{ savings_contributions : "origen opcional"
    payment_sources ||--o| credit_cards : "origen propio"
    credit_cards ||--o{ credit_card_statements : cortes
    credit_cards ||--o{ credit_card_payments : abonos
    credit_card_statements ||--o{ credit_card_payments : "abono opcional"

    user_prefs {
        int id PK "siempre 1"
        text default_display_currency "usd | usdt"
        text tracking_type "expenses | income | both"
        text monthly_budget "nullable"
        text min_commission "default 14.00"
        text commission_rate "porcentaje, default 0.30"
        text locale "es | en, nullable"
        text appearance "light | dark | system"
    }

    categories {
        integer id PK "autoincrement"
        text name
        text icon "identificador de icono M3/emoji"
        text color "hex #RRGGBB"
        text type "expense | income"
        text budget "nullable, presupuesto mensual"
        boolean is_system "default false"
        integer created_at "epoch millis"
        integer updated_at "epoch millis"
    }

    payment_sources {
        integer id PK "autoincrement"
        text name
        text icon
        text color
        boolean is_system
        integer created_at
        integer updated_at
    }

    expenses {
        integer id PK "autoincrement"
        integer category_id FK
        integer payment_source_id FK
        text currency "usd | ves | usdt"
        text payment_method "pago_movil | transferencia, nullable (solo ves)"
        text commission "nullable, solo ves"
        text amount "base SIN comisión"
        text exchange_rate "nullable, solo ves (4 dec)"
        text rate_provider "bcv | paralelo | user | custom, nullable"
        text usd_amount "congelado al insertar"
        text usdt_amount "congelado al insertar"
        text description
        text note "nullable"
        text spent_at "fecha YYYY-MM-DD"
        text receipt_path "nullable, archivo local (F9)"
        integer created_at
        integer updated_at
    }

    expense_items {
        integer id PK
        integer expense_id FK "cascade"
        text currency
        text amount
        text exchange_rate "nullable, solo ves"
        text usd_amount "congelado"
        text usdt_amount "congelado"
        integer created_at
        integer updated_at
    }

    incomes {
        integer id PK "autoincrement"
        integer category_id FK
        text currency
        text amount
        text exchange_rate "nullable, solo ves"
        text rate_provider "nullable"
        text usd_amount "congelado"
        text usdt_amount "congelado"
        text description
        text note "nullable"
        text received_at "fecha YYYY-MM-DD"
        integer created_at
        integer updated_at
    }

    exchange_rates {
        integer id PK
        text source "api | manual"
        text provider "bcv | paralelo | user"
        text rate "4 decimales"
        text rate_date "YYYY-MM-DD"
        integer created_at
        integer updated_at
    }

    recurring_payments {
        integer id PK
        integer category_id FK "nullable, SET NULL"
        text name
        text amount
        text currency
        text exchange_rate "nullable, solo ves"
        text usd_amount "congelado"
        text usdt_amount "congelado"
        text frequency "daily | weekly | monthly | quarterly | yearly"
        text next_due_date "YYYY-MM-DD"
        text last_paid_at "nullable"
        text icon
        text color
        boolean active
        text note "nullable"
        integer created_at
        integer updated_at
    }

    savings_goals {
        integer id PK
        text name
        text target_amount
        text currency
        text exchange_rate "nullable, solo ves"
        text target_usd_amount "congelado"
        text icon
        text color
        text deadline "nullable, YYYY-MM-DD"
        text note "nullable"
        integer created_at
        integer updated_at
    }

    savings_contributions {
        integer id PK
        integer savings_goal_id FK "cascade"
        integer income_id FK "nullable, SET NULL"
        text amount
        text currency
        text exchange_rate "nullable, solo ves"
        text usd_amount "congelado"
        text usdt_amount "congelado"
        text contributed_at "YYYY-MM-DD"
        text note "nullable"
        integer created_at
        integer updated_at
    }

    credit_cards {
        integer id PK
        integer payment_source_id FK "único, nullable, SET NULL"
        text bank
        text name
        text last_four "nullable, 4 dígitos"
        text brand "visa | mastercard | amex | other"
        text currency "usd | ves | usdt"
        text credit_limit
        integer cut_day "1..31, recortado al último día real"
        integer due_day "1..31"
        text annual_interest_rate "nullable, informativo"
        text minimum_payment_rate "nullable, informativo"
        text icon
        text color
        boolean active
        text note "nullable"
        integer created_at
        integer updated_at
    }

    credit_card_statements {
        integer id PK
        integer credit_card_id FK "cascade"
        text cut_date "YYYY-MM-DD, único por tarjeta"
        text due_date "YYYY-MM-DD"
        text closing_balance "lo que dice el banco"
        text minimum_payment "nullable"
        text currency "la de la tarjeta"
        text exchange_rate "nullable, solo ves"
        text usd_amount "congelado"
        text usdt_amount "congelado"
        text paid_at "nullable, lo marca el abono completo"
        text note "nullable"
        integer created_at
        integer updated_at
    }

    credit_card_payments {
        integer id PK
        integer credit_card_id FK "cascade"
        integer credit_card_statement_id FK "nullable, SET NULL"
        text amount
        text currency "la de la tarjeta"
        text exchange_rate "nullable, solo ves"
        text usd_amount "congelado"
        text usdt_amount "congelado"
        text paid_at "YYYY-MM-DD"
        text note "nullable"
        integer created_at
        integer updated_at
    }
```

La tabla **se crea completa en la Fase 2** (incluida `expense_items`); su UI llegó en
F9 junto con los comprobantes locales (`receipt_path`, migración Room v2→v3).
F10b añade categorías de ingreso por defecto (solo cliente) y un backfill
idempotente para instalaciones locales existentes. F11 añade las tablas de
recurrentes y metas de ahorro (migración v3→v4). F12 añade tarjetas de
crédito, sus cortes y sus abonos (migración v4→v5); los consumos siguen siendo
gastos normales contra el origen que posee la tarjeta.

### Índices (espejo del backend)

- `expenses`: `(spent_at)`, `(category_id)`, `(currency)`, `(spent_at, category_id)`
- `incomes`: `(received_at)`, `(category_id)`, `(currency)`
- `exchange_rates`: **único** `(source, provider, rate_date)`
- `credit_cards`: **único** `(payment_source_id)`, `(active)`
- `credit_card_statements`: **único** `(credit_card_id, cut_date)`,
  `(credit_card_id, due_date)`
- `credit_card_payments`: `(credit_card_id, paid_at)`, `(credit_card_statement_id)`
- FKs con `onDelete = RESTRICT` para `categories`/`payment_sources` (no se borra una
  categoría con gastos; igual que el backend) y `CASCADE` para `expense_items`.

## Reglas por entidad (heredadas del backend)

### `expenses`
- `amount` guarda la **base**; la comisión va en su columna. El equivalente USD/USDT se
  calcula sobre `amount + commission`.
- `usd` → `usd_amount = amount`; `usdt` → `usdt_amount = amount` (1:1, ADR-001 backend);
  `ves` → `usd_amount = (amount + commission) / exchange_rate`, `usdt_amount = usd_amount`.
- `exchange_rate` **obligatoria y > 0** cuando `currency = ves`.
- `payment_method` y `commission` solo existen con `currency = ves`.
- `usd_amount` / `usdt_amount` se calculan **una vez al insertar** y jamás se recalculan
  (congelado, ADR-001 backend). Los reportes suman esos campos.
- `spent_at` es **fecha**, no timestamp. Todo agrupado por día va sobre ella.

### `incomes`
Análogo sin comisión, sin método y sin ítems. `received_at` es la fecha.

### `exchange_rates`
- `source = api` con `provider = bcv | paralelo`: lo trae la sincronización con
  `ve.dolarapi.com`.
- `source = manual` con `provider = user`: override del usuario para ese día.
- **Tasa vigente para un día** (`RatePolicy`): su `manual` más reciente del día → si no,
  la `api` más reciente del día → si no, la última conocida marcada como *estimada*.
  Espejo de `ExchangeRateService::rateForUser` del backend.

### `credit_cards`, `credit_card_statements` y `credit_card_payments`
- La tarjeta **posee** un `payment_source` (único): sus consumos son `expenses`
  normales contra ese origen; no hay tabla paralela de movimientos.
- El saldo es **híbrido**: `projected_used = max(0, último corte + consumos
  nativos − abonos nativos)`. El último corte es la verdad del banco; entre
  cortes la cifra es una proyección y viaja con `is_estimate`.
- Los movimientos en otra moneda **no** suman al saldo nativo (se cuentan en
  `foreign_movements`); sí suman al `usd.projected_used` con su equivalente
  congelado. El backend hace exactamente lo mismo.
- Cortes y abonos heredan la moneda de la tarjeta. En Bs exigen
  `exchange_rate > 0` y congelan `usd_amount`/`usdt_amount` al escribir.
- Un abono **no crea un gasto**: pagar la tarjeta mueve dinero a la deuda. Un
  corte se marca `paid_at` cuando los abonos asociados cubren su
  `closing_balance` con tolerancia de 0.001 (espejo del backend).
- Fechas: `cut_date`/`paid_at` no pueden ser futuras; `due_date >= cut_date`;
  un solo corte por `(tarjeta, cut_date)`.

### `user_prefs` (espejo de las columnas de `users` del backend)
- `default_display_currency` ∈ {usd, usdt} — moneda principal del dashboard.
- `tracking_type` ∈ {expenses, income, both} — qué pestañas se muestran.
- `min_commission` / `commission_rate` — regla `max(mín, monto × %)` (ADR-006 backend).
- `monthly_budget` — presupuesto global mensual (nullable).

## Backup local (Fase 14a)

El modo local exporta un ZIP (SAF) con:

- `manifest.json`: `format = spentz-backup`, `version = 1`, `createdAt`,
  versión de la app, `mode = local`, `scope` (`all`/`movements`), contadores y
  `dataSha256`.
- `data.json`: copia tipada de las tablas de negocio (IDs, enums como texto,
  dinero como texto canónico) con `prefs` de negocio incluidas solo en `all`.
- `movimientos.csv`: gastos/ingresos con el mismo formato del estado de cuenta
  (BOM UTF-8, RFC 4180, montos con coma decimal).
- `receipts/<archivo>`: comprobantes locales referenciados por `receipt_path`.

La restauración valida formato, versión ≤ soportada, modo local y hash; reemplaza
las tablas locales en una transacción (los IDs se preservan) y luego copia los
comprobantes. **No** incluye sesión, token, URL del servidor ni claves de IA.
`movements` incluye gastos/ingresos + categorías/orígenes necesarios; al restaurar
se reemplazan igualmente las tablas locales.

## Configuración que NO va en Room

Modo, URL del servidor, token, onboarding completado, tema e idioma de la UI van en
**DataStore** (ver `04-onboarding-y-modos.md`). Room solo datos de negocio.

## Equivalencias local ↔ remoto

| Dominio | Room (local) | API (remoto) |
|---|---|---|
| `Expense` | `entities.ExpenseEntity` | DTO de `GET/POST /api/v1/expenses` (Presenter del backend) |
| `Income` | `IncomeEntity` | DTO `/api/v1/incomes` |
| `Category` | `CategoryEntity` | DTO `/api/v1/categories` |
| `PaymentSource` | `PaymentSourceEntity` | DTO `/api/v1/sources` |
| `CreditCard` | `CreditCardEntity` | DTO `/api/v1/credit-cards` (Presenter con ciclo/saldo) |
| `ExchangeRate` | `ExchangeRateEntity` | DTO `/api/v1/rates` |
| `AppSettings` | `user_prefs` + DataStore | `GET /api/v1/auth/me` + `PUT /api/v1/user/profile` |
| Dashboard | agregaciones SQL locales | `GET /api/v1/dashboard` (ya calculado) |

Notas de mapeo:
- **IDs**: en local son autoincrement propios; en remoto son los del servidor. Como cada
  modo usa su propia fuente, no se cruzan (la sincronización offline es post-v1 y cuando
  llegue traerá su estrategia de IDs).
- **DTOs**: definirlos contra la spec OpenAPI (`/api/v1.json`) en la Fase 2 — el backend
  publica el JSON con Scramble. `ignoreUnknownKeys = true` para tolerar campos nuevos.
- Fechas: `"YYYY-MM-DD"` en JSON y TEXT en Room; parse a `LocalDate` con kotlinx-datetime.
