# 주제 6. 수출입 금융 지원 에이전트 — 완전 상세 기획서

> 2026 KB AI Challenge 「현직자 Pick」 주제 6번 심층 기획
> 팀 스택 확정 기준(Spring Boot + React) 반영, 구현 착수 가능한 수준까지 구체화

---

## 0. 한 줄 정의

**"거래국가·통화·거래규모를 입력하면, 환율 변동성을 분석해 리스크 등급을 매기고 적합한 환헤지 전략과 무역금융 상품을 함께 제시하는 서비스"**

---

## 1. 문제 정의 및 페르소나

### 1-1. 문제의 본질
중소 수출입 기업이나 개인사업자는 환율 변동이 실제 수익에 얼마나 영향을 미치는지 정량적으로 파악하기 어렵고, 환헤지(선물환, 통화옵션 등)나 무역금융 상품 중 뭘 써야 할지 판단할 전문 지식이 부족함.

### 1-2. 페르소나 2종

**페르소나 A — 소규모 수입업체 사장**
- 중국에서 원자재를 위안화로 결제, 3개월 후 대금 지급 예정
- 니즈: "환율이 오르면 손해인데, 지금 헤지를 해야 하는지 판단이 안 섬"

**페르소나 B — 스타트업 수출기업 재무담당**
- 미국 바이어에게 달러로 대금 수령 예정 (2개월 후)
- 니즈: "무역금융 상품 중 뭐가 우리한테 맞는지 모르겠음, 서류도 복잡해 보임"

→ **페르소나 A 시나리오가 Tier 1 필수 완주 대상** (원/위안화보다 원/달러가 데이터 확보 쉬움 → 실제로는 페르소나 B(원/달러) 기준으로 우선 구현 권장)

---

## 2. 핵심 알고리즘 — 환율 리스크 분석

### 2-1. 변동성(Volatility) 계산 — 표준편차 기반

```
일별 변동률(%) = (당일 환율 - 전일 환율) / 전일 환율 × 100

변동성(연율화) = STDEV(최근 N일 일별 변동률) × √252
```
- N은 통상 최근 30~90일 데이터 사용 (초기 구현은 60일 권장 — 데이터 안정성과 반응성의 균형)
- √252는 영업일 기준 연율화 상수 (금융권 표준 관행)

### 2-2. 리스크 등급화

```
🟢 저위험: 연율화 변동성 ≤ 8%
🟡 중위험: 8% < 변동성 ≤ 15%
🔴 고위험: 변동성 > 15%
```
> ⚠️ 위 컷라인은 일반적인 통화 변동성 기준을 참고한 초기값. 실제로는 최근 3~5년 데이터로 백테스트해서 팀이 직접 임계값을 조정하는 걸 권장 (PPT에서 "왜 이 기준을 썼는지" 설명 가능해야 함).

### 2-3. 예상 손익 시뮬레이션 (결제일 환율 불확실성 반영)

```
예상 손익 범위 = 거래금액 × (현재환율 대비 ±1표준편차 변동 시나리오)

예: 거래금액 10만 달러, 현재환율 1,350원, 변동성 기준 표준편차 20원
   → 최선 시나리오: 10만달러 × 1,330원 = 1억3,300만원
   → 최악 시나리오: 10만달러 × 1,370원 = 1억3,700만원
   → 리스크 노출액: 400만원
```

이 "리스크 노출액"이 헤지 전략 추천의 핵심 근거가 됨.

---

## 3. 헤지 전략 및 무역금융 상품 매칭 로직

### 3-1. 헤지 전략 추천 매트릭스

| 리스크 등급 | 거래 규모 | 추천 전략 |
|---|---|---|
| 🟢 저위험 | 무관 | 헤지 불필요 (자연 노출 감수 가능) |
| 🟡 중위험 | 소액 | 선물환 계약 검토 |
| 🟡 중위험 | 대액 | 선물환 + 통화옵션 병행 검토 |
| 🔴 고위험 | 무관 | 선물환 계약 강력 권장 |

### 3-2. 무역금융 상품 매칭 (조건 파라미터화 — 1번 주제와 동일 설계 원칙)

| 상품 | 대상 | 매칭 조건(예시) |
|---|---|---|
| 무역금융대출(수입) | 수입기업 | 신용장/계약서 보유, 결제일 확정 |
| 수출환어음매입 | 수출기업 | 수출신용장 또는 계약서 보유 |
| 환변동보험(무역보험공사) | 중소·중견기업 | 환리스크 관리 필요 기업 |

### 3-3. 매칭 로직 의사코드
```java
public RiskGrade calculateRiskGrade(double volatility) {
    if (volatility <= 8.0) return RiskGrade.LOW;
    if (volatility <= 15.0) return RiskGrade.MEDIUM;
    return RiskGrade.HIGH;
}

public List<String> matchHedgeStrategy(RiskGrade grade, long tradeAmount) {
    List<String> strategies = new ArrayList<>();
    if (grade == RiskGrade.HIGH) strategies.add("선물환 계약 강력 권장");
    else if (grade == RiskGrade.MEDIUM && tradeAmount > THRESHOLD) strategies.add("선물환 + 통화옵션 병행 검토");
    else if (grade == RiskGrade.MEDIUM) strategies.add("선물환 계약 검토");
    else strategies.add("헤지 불필요 (자연 노출 감수 가능)");
    return strategies;
}
```

---

## 4. 에이전트 아키텍처 — Spring Boot 기준

```
[사용자 입력: 거래국가/통화/금액/결제예정일]
     ↓
┌─────────────────────┐
│ ① 입력 검증 서비스      │  통화코드/금액/날짜 유효성 검증
└─────────────────────┘
     ↓
┌─────────────────────┐      ┌─────────────────────┐
│ ② 환율 데이터 수집       │      │                        │
│   (ECOS API 호출)      │      │                        │
└─────────────────────┘      │                        │
     ↓                        │                        │
┌─────────────────────┐      │                        │
│ ③ 변동성 계산 + 리스크등급 │      │  (순수 계산 로직,        │
│   (순수 Java 로직)       │      │   LLM 불필요)           │
└─────────────────────┘      └─────────────────────┘
     ↓
┌─────────────────────┐
│ ④ 헤지전략·상품 매칭     │  (순수 계산 로직, LLM 불필요)
└─────────────────────┘
     ↓
┌─────────────────────┐
│ ⑤ 리포트 생성 서비스     │  ← 여기서만 LLM API 호출 (WebClient)
│   (③④ 결과를 자연어로)   │
└─────────────────────┘
     ↓
   [최종 출력]
```

**1번 주제와 동일한 설계 철학**: ②③④는 결정론적 데이터 처리/계산이고, LLM은 ⑤ "결과 설명"에만 사용. Spring Boot는 Python처럼 LangChain 생태계가 없지만, **이 설계에서는 애초에 LangChain이 필요 없음** — `WebClient`로 OpenAI/Claude API에 HTTP POST 요청 하나만 보내면 되는 구조라 오히려 Spring Boot 팀원 입장에서 훨씬 다루기 쉬움.

### ⑤ WebClient 기반 LLM 호출 예시
```java
@Service
public class ReportGenerationService {
    private final WebClient webClient;

    public String generateReport(RiskAnalysisResult result) {
        String prompt = buildPrompt(result); // 계산 결과를 프롬프트에 삽입
        Map<String, Object> requestBody = Map.of(
            "model", "claude-haiku-4-5",
            "max_tokens", 500,
            "messages", List.of(Map.of("role", "user", "content", prompt))
        );
        return webClient.post()
            .uri("https://api.anthropic.com/v1/messages")
            .header("x-api-key", apiKey)
            .bodyValue(requestBody)
            .retrieve()
            .bodyToMono(String.class)
            .block();
    }
}
```

---

## 5. API 명세 (백엔드 ↔ 프론트 계약)

### POST /api/trade-risk-consult

**Request**
```json
{
  "country": "US",
  "currency": "USD",
  "trade_amount": 100000,
  "settlement_date": "2026-10-15",
  "trade_type": "export"
}
```

**Response**
```json
{
  "volatility_analysis": {
    "annualized_volatility_pct": 12.4,
    "risk_grade": "중위험",
    "current_rate": 1350.5,
    "expected_range": { "min": 1330.2, "max": 1370.8 }
  },
  "risk_exposure": {
    "amount_krw": 4060000,
    "description": "예상 시나리오 범위 기준 최대 노출 금액"
  },
  "recommended_strategy": ["선물환 계약 검토"],
  "matched_products": [
    {
      "name": "수출환어음매입",
      "eligible_note": "수출신용장 또는 계약서 보유 시 이용 가능",
      "description": "수출대금을 결제일 이전에 미리 현금화하는 상품"
    }
  ],
  "summary_report": "USD 결제 예정 거래에서 연율화 변동성은 12.4%로 중위험 구간입니다. 결제일까지 환율이 1,330~1,371원 범위에서 움직일 가능성이 높아, 선물환 계약을 통한 헤지를 검토해볼 만합니다..."
}
```

이 계약을 스프링부트 팀원과 Day 1~2에 먼저 확정하면, 재원이는 이 형태의 더미 JSON으로 화면부터 만들 수 있음 (1번 주제 때와 동일한 흐름).

---

## 6. DB 스키마

```sql
-- 환율 시계열 캐시 테이블 (ECOS API 호출 결과 저장)
CREATE TABLE exchange_rate_cache (
    id BIGSERIAL PRIMARY KEY,
    currency_code VARCHAR(5),      -- USD, CNY, JPY 등
    rate_date DATE,
    rate_value DECIMAL(10,2),
    fetched_at TIMESTAMP
);

-- 무역금융 상품 마스터 테이블
CREATE TABLE trade_finance_products (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100),
    trade_type VARCHAR(20),        -- export / import
    eligibility_note TEXT,
    description TEXT,
    updated_at TIMESTAMP
);

-- 상담 이력 테이블 (데모 재현용)
CREATE TABLE consult_logs (
    id BIGSERIAL PRIMARY KEY,
    input_json JSONB,
    output_json JSONB,
    created_at TIMESTAMP DEFAULT now()
);
```

---

## 7. 데이터 소스 — 실제 API 정보

| 데이터 | 출처 | 비고 |
|---|---|---|
| 환율 시계열 | 한국은행 ECOS OpenAPI (ecos.bok.or.kr) | 회원가입 후 인증키 자동 발급(약 1일 이내 사용 가능). `StatisticSearch` 엔드포인트에 통계표코드/주기/기간 파라미터로 조회. **정확한 통화별 통계표코드는 ECOS 사이트 내 검색으로 재확인 필요** (예: 원/달러 관련 코드가 있는 "8.2.1 시장평균환율" 카테고리 참고) |
| 무역통계 | 관세청 수출입무역통계 오픈API (공공데이터포털) | 국가별/품목별 수출입 규모 데이터, Tier 2 확장용 |
| 무역금융 상품 정보 | 한국무역보험공사(K-SURE), 각 은행 무역금융 상품 공고 | 수동 정리 후 DB화 권장 (3~4개 핵심 상품만) |

**실전 팁**: ECOS는 인증키 신청 후 발급까지 다소 시간이 걸릴 수 있으니 **Day 1에 바로 회원가입 및 인증키 신청**. 인증키 없이도 샘플 데이터 URL로 API 응답 구조는 미리 테스트 가능 (`ecos.bok.or.kr/api/KeyStatisticList/sample/xml/kr/1/10`).

---

## 8. 화면 설계

### 화면 1 — 거래 정보 입력
- 거래국가 선택 (드롭다운 — 초기엔 미국/중국/일본 3개국으로 제한 권장)
- 통화, 거래금액, 결제예정일, 거래유형(수출/수입) 입력

### 화면 2 — 결과 대시보드
- 상단: 환율 추이 차트 (최근 3개월 라인 차트, Recharts)
- 중단: 변동성 게이지 (저/중/고위험 색상 구분 — 1번 주제 RIR 게이지와 동일 컴포넌트 재사용 가능)
- 하단: 예상 손익 범위 카드 + 추천 헤지전략 + 매칭 무역금융 상품 카드
- 최하단: AI 종합 설명 텍스트

### 화면 3 — 상품 상세
- 선택 상품의 이용 조건, 신청 절차 안내

**설계 재사용 포인트**: 1번 주제(청년 주거)에서 이미 "게이지 + 카드 리스트 + AI 설명"이라는 화면 패턴을 만들어봤기 때문에, 재원이 입장에서는 **컴포넌트 재사용이 가능** — RIR 게이지를 변동성 게이지로, 정책 카드를 상품 카드로 이름만 바꾸는 수준의 작업이 많음.

---

## 9. 기술 스택

| 영역 | 스택 | 비고 |
|---|---|---|
| 프론트 | React + Recharts | 1번 주제 작업물 재사용 가능 |
| 백엔드 | Spring Boot (REST API) | 팀 확정 스택 |
| LLM 연동 | Spring `WebClient`로 직접 API 호출 | LangChain 등 별도 프레임워크 불필요 |
| LLM 모델 | Claude Haiku 4.5 또는 GPT-4o-mini급 | 리포트 생성만 담당, 경량 모델로 충분 |
| DB | PostgreSQL | 팀 기존 스택 |

---

## 10. 스프린트 계획 (D-13 기준, 실제 팀 구성 반영)

| Day | 스프링부트 팀원 (백엔드) | 재원 (프론트) | 노베 팀원 (데이터/서포트) |
|---|---|---|---|
| 1~2 | ECOS API 인증키 신청, 변동성 계산 로직 구현 | 입력폼 컴포넌트 (1번 주제 컴포넌트 재활용) | 무역금융 상품 3~4개 조건 정리 |
| 3~4 | 리스크 등급화 + 헤지전략 매칭 로직 | 결과 대시보드 (더미데이터, 게이지 재활용) | 관세청 API 자료 조사 |
| 5~6 | LLM WebClient 연동 및 프롬프트 튜닝 | 환율 추이 차트 구현 | 무역금융 도메인 용어 정리(팀 학습자료) |
| 7~8 | API 엔드포인트 완성 | 상품 상세 화면 | 페르소나 A/B 시나리오 문서화 |
| 9~10 | 백엔드-프론트 통합 | 실제 API 연동 전환 | 초기 테스트 |
| 11~12 | 통합 테스트, 예외처리 | 페르소나 시나리오 테스트 | 버그 리포트, PPT 초안 |
| 13 | 최종 점검 + 제출 버퍼 | UI 폴리싱 | PPT 완성, 리허설 |

---

## 11. 심사 기준 대응 체크리스트

| 심사 관점 | 충족 방법 |
|---|---|
| 실제로 작동하는가 | 변동성 계산·매칭은 결정론적 로직 → 데모 안정성 높음 |
| AI를 의미있게 썼는가 | "계산은 로직, 설명은 LLM"으로 역할 분리 (1번 주제와 동일 설계 철학) |
| 차별화가 있는가 | 7년 대회 역사상 최초 주제, 선례 부담 없음 |
| 실현 가능성 | ECOS·관세청 등 전부 공식 공공 API 기반 |

---

## 12. 리스크 및 대응

| 리스크 | 대응 |
|---|---|
| 팀 전체 무역금융 도메인 지식 부족 | Day 1~2에 신용장/환헤지/무역금융 상품 기본 개념 학습 (노베 팀원이 정리한 자료 활용) |
| ECOS 통계표코드 찾기가 예상보다 오래 걸릴 가능성 | Day 1에 반나절 투자해 원/달러 코드부터 먼저 확정, 다른 통화는 후순위 |
| 변동성 계산 임계값(8%/15%)의 타당성 검증 필요 | 실제 최근 데이터로 간단히 백테스트해서 PPT에 근거로 제시 |
| 경쟁 위험 낮은 대신 심사위원이 생소해할 가능성 | 리포트/PPT에서 "왜 이 문제가 중요한지" 배경 설명을 충분히 넣을 것 |
