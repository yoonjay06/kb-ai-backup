# Tradeon Backend

Spring Boot backend for the KB AI Challenge trade risk consultation service.

## Requirements

- Java 21
- PostgreSQL
- Local database: `tradeon`

## Environment Variables

Set these values before running the server.

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="postgres"
$env:ECOS_API_KEY="your-ecos-api-key"
$env:GEMINI_API_KEY="your-gemini-api-key"
```

`DB_USERNAME` and `DB_PASSWORD` default to `postgres` when omitted. `ECOS_API_KEY` is required for fresh exchange-rate collection. `GEMINI_API_KEY` is optional at runtime because the report service falls back to a deterministic report if Gemini fails.

## Run

```powershell
.\gradlew.bat bootRun
```

Server:

```text
http://localhost:8080
```

Swagger UI:

```text
http://localhost:8080/swagger-ui/index.html
```

## Main API

```http
POST /api/trade-risk-consult
Content-Type: application/json
```

Request:

```json
{
  "tradeType": "export",
  "tradeAmount": 100000
}
```

`tradeType` must be `export` or `import`. `tradeAmount` must be greater than zero.

Response fields:

```json
{
  "consultHistoryId": 1,
  "tradeType": "export",
  "tradeAmount": 100000,
  "latestRate": 1480.9,
  "annualizedVolatilityPct": 8.9,
  "riskGrade": "중위험",
  "recommendedStrategies": ["선물환 계약 검토"],
  "recommendedProducts": [],
  "llmFallback": false,
  "llmToolCalls": ["simulate_hedge_scenarios"],
  "report": "..."
}
```

## Trade Monitoring APIs

Register trades that should be monitored continuously.

```http
POST /api/trades
Content-Type: application/json
```

Request:

```json
{
  "tradeType": "export",
  "country": "US",
  "currency": "USD",
  "tradeAmount": 100000,
  "settlementDate": "2026-09-30",
  "targetRate": 1480,
  "warningRate": 1450,
  "lossLimitKrw": 3000000
}
```

Status APIs:

```text
GET /api/trades
GET /api/trades/statuses
GET /api/trades/{id}/status
```

The status response includes the current rate, risk state, estimated loss, and today's recommended actions.

## Health And Test APIs

```text
GET /api/health
GET /api/test-ecos
GET /api/test-volatility
GET /api/test-products?tradeType=export
GET /api/test-llm-report?tradeType=export&tradeAmount=100000
```

## Persistence

The backend stores:

- Exchange-rate cache in `exchange_rate_cache`
- Product master data in `trade_finance_products`
- Consultation history in `consult_histories`

Hibernate is currently configured with `ddl-auto: update`, so local tables are created or updated on boot.
