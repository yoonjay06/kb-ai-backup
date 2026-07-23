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
