# Tradeon - 무역 환리스크 일일 관리 에이전트

중소 수출입 기업이 외화 거래를 등록하면 환율 변동이 실제 예상 수취/지급 금액에 미치는 영향을 매일 확인하고, 위험 구간 진입 시 해야 할 업무와 신청 가능한 무역금융 상품을 제안하는 서비스입니다.

기존의 일회성 리포트형 상담이 아니라 **내 거래 환율 리스크 모니터**를 목표로 합니다.

## 핵심 기능

- ECOS USD/KRW 환율 수집 및 DB 캐싱
- 환율 변동성 계산 및 `저위험 / 중위험 / 고위험` 등급화
- 거래 등록 후 일일 모니터링
- 목표환율, 주의환율, 손실한도 기준 상태 판단
- 예상 원화 금액과 이전 환율 대비 변화액 계산
- 오늘 해야 할 일 카드 제공
- 상품별 신청 가능성 판단
- 부족한 조건 및 필요 서류 체크리스트 제공
- Gemini LLM 리포트 생성 및 Tool Use fallback 구조

## 기술 스택

- Backend: Spring Boot 4.1.0, Java 21, Gradle, JPA
- DB: PostgreSQL, local profile은 H2 메모리 DB
- External API: 한국은행 ECOS API, Gemini API
- Frontend: React, Vite, styled-components, Recharts
- API Docs: springdoc-openapi Swagger UI

## 실행 방법

### 1. 백엔드 실행

PostgreSQL을 사용하는 기본 실행:

```powershell
cd backend
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your-db-password"
$env:ECOS_API_KEY="your-ecos-key"
$env:GEMINI_API_KEY="your-gemini-key"
.\gradlew.bat bootRun
```

로컬 데모용 H2 실행:

```powershell
cd backend
.\gradlew.bat bootRun --args="--spring.profiles.active=local"
```

`local` 프로필은 DB 비밀번호 없이 실행됩니다. ECOS 키가 없고 캐시도 없으면 데모용 환율 데이터로 fallback 합니다.

### 2. 프론트 실행

```powershell
cd frontend
npm install
npm run dev -- --host 127.0.0.1
```

접속 URL:

- Frontend: http://127.0.0.1:5173
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health Check: http://localhost:8080/api/health

## 주요 API

### POST `/api/trade-risk-consult`

환율 리스크 분석, 헤지 전략, 상품 신청 가능성, LLM 리포트를 생성합니다.

Request:

```json
{
  "tradeType": "export",
  "tradeAmount": 100000,
  "settlementDate": "2026-09-30",
  "hasContract": true,
  "hasLetterOfCredit": false,
  "settlementDateConfirmed": true,
  "sme": true
}
```

Response 주요 필드:

```json
{
  "riskGrade": "저위험",
  "expectedRangeMin": 1469.47,
  "expectedRangeMax": 1494.36,
  "estimatedExposureKrw": 1244862,
  "recommendedHedgeRatioPct": 20,
  "actionItems": [
    "현재 환율과 목표환율 차이를 확인하세요."
  ],
  "recommendedProducts": [
    {
      "name": "수출환어음매입",
      "applicationLikelihood": "신청 가능성 높음",
      "eligibilityReasons": [
        "계약서를 보유하고 있어 기본 거래 증빙이 가능합니다."
      ],
      "missingConditions": [],
      "documentChecklist": [
        "수출신용장 또는 수출계약서",
        "상업송장",
        "선하증권"
      ]
    }
  ]
}
```

### POST `/api/trades`

모니터링할 수출입 거래를 등록합니다.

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

### GET `/api/trades/statuses`

최근 등록 거래의 현재 환율 기준 상태를 조회합니다.

주요 응답 필드:

- `currentRate`: 현재 환율
- `expectedKrwAmount`: 현재 예상 원화 금액
- `changeFromPreviousKrw`: 이전 환율 대비 예상 금액 변화
- `targetGapPct`: 목표환율 대비 차이율
- `status`: `stable`, `caution`, `risk`
- `todayActions`: 오늘 해야 할 일

## 데모 시나리오

1. 첫 화면에서 `수출 / US / USD / 100000 / 2026-09-30` 거래를 등록합니다.
2. 목표환율 `1480`, 주의환율 `1450`, 손실한도 `3000000`을 입력합니다.
3. 상품 신청 조건에서 계약서, 결제 예정일 확정, 중소기업을 체크합니다.
4. 결과 화면에서 현재 위험 등급, 권장 헤지 비율, 오늘 할 일, 추천 상품의 신청 가능성을 확인합니다.
5. 상품 상세로 이동해 부족한 조건과 필요 서류 체크리스트를 확인합니다.
6. 첫 화면으로 돌아오면 등록 거래의 상태, 예상금액 변화, 오늘 할 일이 현황판에 표시됩니다.

## 검증 명령

```powershell
cd backend
.\gradlew.bat test

cd ..\frontend
npm run build
```

현재 확인된 상태:

- 백엔드 테스트 통과
- 프론트 빌드 통과
- Swagger JSON 노출 확인
- `local` 프로필 기준 실제 API 응답 200 확인

## 발표 포인트

- 단순 챗봇이 아니라 매일 다시 들어올 이유가 있는 환율 리스크 모니터입니다.
- 환율 수집, 변동성 계산, 상품 매칭은 결정론적 로직으로 안정성을 확보했습니다.
- LLM은 필요할 때 설명을 보강하는 역할로 제한해 데모 안정성을 높였습니다.
- 상품 추천은 단순 나열이 아니라 신청 가능성, 부족한 조건, 필요 서류까지 제시합니다.](https://github.com/kb-ai-challenge-team-jt/kb-ai-challenge.git)
