const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';
const AUTH_STORAGE_KEY = 'tradeon_auth';

export function getStoredAuth() {
    const raw = localStorage.getItem(AUTH_STORAGE_KEY);
    if (!raw) return null;
    try {
        return JSON.parse(raw);
    } catch {
        localStorage.removeItem(AUTH_STORAGE_KEY);
        return null;
    }
}

export function storeAuth(auth) {
    localStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(auth));
}

export function clearStoredAuth() {
    localStorage.removeItem(AUTH_STORAGE_KEY);
}

function authHeaders() {
    const auth = getStoredAuth();
    return auth?.token ? { Authorization: `Bearer ${auth.token}` } : {};
}

async function parseError(response, fallbackMessage) {
    const errorBody = await response.json().catch(() => null);
    return new Error(errorBody?.message ?? fallbackMessage);
}

export async function login(payload) {
    const response = await fetch(`${API_BASE_URL}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
    });

    if (!response.ok) {
        throw await parseError(response, '로그인에 실패했습니다.');
    }

    const auth = await response.json();
    storeAuth(auth);
    return auth;
}

export async function register(payload) {
    const response = await fetch(`${API_BASE_URL}/api/auth/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
    });

    if (!response.ok) {
        throw await parseError(response, '회원가입에 실패했습니다.');
    }

    const auth = await response.json();
    storeAuth(auth);
    return auth;
}

export async function fetchTradeRiskConsult(formData) {
    const payload = {
        tradeType: formData.tradeType ?? formData.trade_type,
        tradeAmount: Number(formData.tradeAmount ?? formData.trade_amount),
        currency: formData.currency ?? 'USD',
        settlementDate: formData.settlementDate ?? formData.settlement_date,
        hasContract: Boolean(formData.hasContract ?? formData.has_contract),
        hasLetterOfCredit: Boolean(formData.hasLetterOfCredit ?? formData.has_letter_of_credit),
        settlementDateConfirmed: Boolean(formData.settlementDateConfirmed ?? formData.settlement_date_confirmed),
        sme: Boolean(formData.sme),
        paymentMethodConfirmed: Boolean(formData.paymentMethodConfirmed ?? formData.payment_method_confirmed),
        repeatTrade: Boolean(formData.repeatTrade ?? formData.repeat_trade),
        buyerCreditStable: Boolean(formData.buyerCreditStable ?? formData.buyer_credit_stable),
        collateralAvailable: Boolean(formData.collateralAvailable ?? formData.collateral_available),
    };

    const response = await fetch(`${API_BASE_URL}/api/trade-risk-consult`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
    });

    if (!response.ok) {
        const errorBody = await response.json().catch(() => null);
        throw new Error(errorBody?.message ?? '요청에 실패했습니다.');
    }

    const result = await response.json();
    return mapTradeRiskResponse(result);
}

export async function createManagedTrade(formData) {
    const payload = {
        tradeType: formData.tradeType ?? formData.trade_type,
        country: formData.country,
        currency: formData.currency,
        tradeAmount: Number(formData.tradeAmount ?? formData.trade_amount),
        settlementDate: formData.settlementDate ?? formData.settlement_date,
        targetRate: toOptionalNumber(formData.targetRate ?? formData.target_rate),
        warningRate: toOptionalNumber(formData.warningRate ?? formData.warning_rate),
        lossLimitKrw: toOptionalNumber(formData.lossLimitKrw ?? formData.loss_limit_krw),
        alertEnabled: formData.alertEnabled ?? formData.alert_enabled ?? true,
        hasContract: Boolean(formData.hasContract ?? formData.has_contract),
        hasLetterOfCredit: Boolean(formData.hasLetterOfCredit ?? formData.has_letter_of_credit),
        settlementDateConfirmed: Boolean(formData.settlementDateConfirmed ?? formData.settlement_date_confirmed),
        sme: Boolean(formData.sme),
        paymentMethodConfirmed: Boolean(formData.paymentMethodConfirmed ?? formData.payment_method_confirmed),
        repeatTrade: Boolean(formData.repeatTrade ?? formData.repeat_trade),
        buyerCreditStable: Boolean(formData.buyerCreditStable ?? formData.buyer_credit_stable),
        collateralAvailable: Boolean(formData.collateralAvailable ?? formData.collateral_available),
    };

    const response = await fetch(`${API_BASE_URL}/api/trades`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', ...authHeaders() },
        body: JSON.stringify(payload),
    });

    if (!response.ok) {
        throw await parseError(response, '거래 등록에 실패했습니다.');
    }

    return response.json();
}

export async function fetchManagedTradeStatuses() {
    const response = await fetch(`${API_BASE_URL}/api/trades/statuses`, { headers: authHeaders() });
    if (!response.ok) {
        const errorBody = await response.json().catch(() => null);
        throw new Error(errorBody?.message ?? '거래 현황 조회에 실패했습니다.');
    }
    return response.json();
}

export async function fetchPortfolioRisk() {
    const response = await fetch(`${API_BASE_URL}/api/trades/portfolio-risk`, { headers: authHeaders() });
    if (!response.ok) {
        throw await parseError(response, '포트폴리오 리스크 조회에 실패했습니다.');
    }
    return response.json();
}

export async function fetchManagedTrades() {
    const response = await fetch(`${API_BASE_URL}/api/trades`, { headers: authHeaders() });
    if (!response.ok) {
        throw await parseError(response, '거래 목록 조회에 실패했습니다.');
    }
    return response.json();
}

export async function fetchManagedTradeStatus(tradeId) {
    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}/status`, { headers: authHeaders() });
    if (!response.ok) {
        const errorBody = await response.json().catch(() => null);
        throw new Error(errorBody?.message ?? '거래 상태 조회에 실패했습니다.');
    }
    return response.json();
}

export async function updateManagedTrade(tradeId, formData) {
    const payload = {
        tradeType: formData.tradeType ?? formData.trade_type,
        country: formData.country,
        currency: formData.currency,
        tradeAmount: Number(formData.tradeAmount ?? formData.trade_amount),
        settlementDate: formData.settlementDate ?? formData.settlement_date,
        targetRate: toOptionalNumber(formData.targetRate ?? formData.target_rate),
        warningRate: toOptionalNumber(formData.warningRate ?? formData.warning_rate),
        lossLimitKrw: toOptionalNumber(formData.lossLimitKrw ?? formData.loss_limit_krw),
        alertEnabled: formData.alertEnabled ?? formData.alert_enabled ?? true,
        hasContract: Boolean(formData.hasContract ?? formData.has_contract),
        hasLetterOfCredit: Boolean(formData.hasLetterOfCredit ?? formData.has_letter_of_credit),
        settlementDateConfirmed: Boolean(formData.settlementDateConfirmed ?? formData.settlement_date_confirmed),
        sme: Boolean(formData.sme),
        paymentMethodConfirmed: Boolean(formData.paymentMethodConfirmed ?? formData.payment_method_confirmed),
        repeatTrade: Boolean(formData.repeatTrade ?? formData.repeat_trade),
        buyerCreditStable: Boolean(formData.buyerCreditStable ?? formData.buyer_credit_stable),
        collateralAvailable: Boolean(formData.collateralAvailable ?? formData.collateral_available),
    };

    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', ...authHeaders() },
        body: JSON.stringify(payload),
    });

    if (!response.ok) {
        throw await parseError(response, '거래 수정에 실패했습니다.');
    }

    return response.json();
}

export async function deleteManagedTrade(tradeId) {
    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}`, {
        method: 'DELETE',
        headers: authHeaders(),
    });

    if (!response.ok) {
        const errorBody = await response.json().catch(() => null);
        throw new Error(errorBody?.message ?? '거래 삭제에 실패했습니다.');
    }
}

export async function fetchManagedTradeHistory(tradeId, days = 30) {
    const params = new URLSearchParams({ days: String(days) });
    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}/history?${params}`, { headers: authHeaders() });
    if (!response.ok) {
        throw await parseError(response, '손익 변화 기록 조회에 실패했습니다.');
    }
    return response.json();
}

export async function fetchManagedTradeHistorySummary(tradeId) {
    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}/history/summary`, { headers: authHeaders() });
    if (!response.ok) {
        throw await parseError(response, '손익 요약 조회에 실패했습니다.');
    }
    return response.json();
}

export async function fetchTradeTodayActions(tradeId) {
    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}/today-actions`, { headers: authHeaders() });
    if (!response.ok) {
        throw await parseError(response, '오늘 할 일 조회에 실패했습니다.');
    }
    return response.json();
}

export async function updateTradeTodayAction(tradeId, actionId, checked) {
    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}/today-actions/${actionId}`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', ...authHeaders() },
        body: JSON.stringify({ checked }),
    });
    if (!response.ok) {
        throw await parseError(response, '오늘 할 일 저장에 실패했습니다.');
    }
    return response.json();
}

export async function fetchTradeAlerts() {
    const response = await fetch(`${API_BASE_URL}/api/trades/alerts`, { headers: authHeaders() });
    if (!response.ok) {
        throw await parseError(response, '알림 조회에 실패했습니다.');
    }
    return response.json();
}

export async function markTradeAlertRead(alertId) {
    const response = await fetch(`${API_BASE_URL}/api/trades/alerts/${alertId}/read`, {
        method: 'POST',
        headers: authHeaders(),
    });
    if (!response.ok) {
        throw await parseError(response, '알림 읽음 처리에 실패했습니다.');
    }
    return response.json();
}

export async function markTradeAlertUnread(alertId) {
    const response = await fetch(`${API_BASE_URL}/api/trades/alerts/${alertId}/unread`, {
        method: 'POST',
        headers: authHeaders(),
    });
    if (!response.ok) {
        throw await parseError(response, '알림 읽지 않음 처리에 실패했습니다.');
    }
    return response.json();
}

export async function deleteTradeAlert(alertId) {
    const response = await fetch(`${API_BASE_URL}/api/trades/alerts/${alertId}`, {
        method: 'DELETE',
        headers: authHeaders(),
    });
    if (!response.ok) {
        throw await parseError(response, '알림 삭제에 실패했습니다.');
    }
}

export async function fetchTradeDocumentChecklist(tradeId, productKey) {
    const params = new URLSearchParams({ productKey: String(productKey) });
    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}/document-checklist?${params}`, {
        headers: authHeaders(),
    });
    if (!response.ok) {
        throw await parseError(response, '서류 체크리스트 조회에 실패했습니다.');
    }
    return response.json();
}

export async function updateTradeDocumentChecklist(tradeId, payload) {
    const response = await fetch(`${API_BASE_URL}/api/trades/${tradeId}/document-checklist`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', ...authHeaders() },
        body: JSON.stringify(payload),
    });
    if (!response.ok) {
        throw await parseError(response, '서류 체크 상태 저장에 실패했습니다.');
    }
    return response.json();
}

export async function fetchProfileDocumentChecklist() {
    const response = await fetch(`${API_BASE_URL}/api/profile/document-checklist`, { headers: authHeaders() });
    if (!response.ok) {
        throw await parseError(response, '프로필 서류 체크리스트 조회에 실패했습니다.');
    }
    return response.json();
}

export async function updateProfileDocumentChecklist(payload) {
    const response = await fetch(`${API_BASE_URL}/api/profile/document-checklist`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json', ...authHeaders() },
        body: JSON.stringify(payload),
    });
    if (!response.ok) {
        throw await parseError(response, '프로필 서류 체크 상태 저장에 실패했습니다.');
    }
    return response.json();
}

export async function refreshManagedTradeStatuses() {
    const response = await fetch(`${API_BASE_URL}/api/trades/refresh-statuses`, { method: 'POST' });
    if (!response.ok) {
        throw await parseError(response, '거래 상태 갱신에 실패했습니다.');
    }
    return response.json();
}

function toOptionalNumber(value) {
    if (value === undefined || value === null || value === '') {
        return null;
    }
    return Number(value);
}

function mapTradeRiskResponse(result) {
    const monthlyMovePct = result.annualizedVolatilityPct / Math.sqrt(12);
    const rangeOffset = result.latestRate * (monthlyMovePct / 100);
    const fallbackExposure = Math.round(result.tradeAmount * rangeOffset);
    const trendRates = (result.recentRates ?? []).slice(-30);

    return {
        volatility_analysis: {
            annualized_volatility_pct: result.annualizedVolatilityPct,
            risk_grade: result.riskGrade,
            current_rate: result.latestRate,
            currency: result.currency ?? 'USD',
            expected_range: {
                min: result.expectedRangeMin ?? Math.round((result.latestRate - rangeOffset) * 100) / 100,
                max: result.expectedRangeMax ?? Math.round((result.latestRate + rangeOffset) * 100) / 100,
            },
        },
        rate_trend: trendRates.map((rate, index, rates) => ({
            date: (rates.length - index) + '일전',
            rate,
        })),
        risk_exposure: {
            amount_krw: result.estimatedExposureKrw ?? fallbackExposure,
            description: `현재 변동성 기준 약 ${(result.estimatedExposureKrw ?? fallbackExposure).toLocaleString()}원 수준의 환율 리스크 노출이 예상됩니다.`,
        },
        risk_metrics: result.riskMetrics,
        recommended_hedge_ratio_pct: result.recommendedHedgeRatioPct,
        action_items: result.actionItems ?? [],
        risk_response_plan: result.riskResponsePlan ?? [],
        recommended_strategy: result.recommendedStrategies,
        matched_products: result.recommendedProducts.map((product) => ({
            id: product.id,
            name: product.name,
            trade_type: product.tradeType,
            eligible_note: product.eligibilityNote,
            description: product.description,
            application_likelihood: product.applicationLikelihood,
            eligibility_reasons: product.eligibilityReasons ?? [],
            missing_conditions: product.missingConditions ?? [],
            document_checklist: product.documentChecklist ?? [],
            readiness_score: product.readinessScore,
            next_step: product.nextStep,
        })),
        // ⚠️ 여기가 빠져있던 부분 — 헤지 시나리오 비교 매핑 추가
        hedge_scenarios: (result.hedgeScenarios ?? []).map((s) => ({
            label: s.label,
            hedge_ratio_pct: s.hedgeRatioPct,
            worst_case_krw: s.worstCaseKrw,
            best_case_krw: s.bestCaseKrw,
            note: s.note,
        })),
        summary_report: result.report,
        raw: result,
    };
}
