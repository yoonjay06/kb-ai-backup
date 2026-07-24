const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export async function fetchTradeRiskConsult(formData) {
    const payload = {
        tradeType: formData.tradeType ?? formData.trade_type,
        tradeAmount: Number(formData.tradeAmount ?? formData.trade_amount),
    };

    const response = await fetch(`${API_BASE_URL}/api/trade-risk-consult`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
    });

    if (!response.ok) {
        const errorBody = await response.json().catch(() => null);
        throw new Error(errorBody?.message ?? '요청 실패');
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
    };

    const response = await fetch(`${API_BASE_URL}/api/trades`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
    });

    if (!response.ok) {
        const errorBody = await response.json().catch(() => null);
        throw new Error(errorBody?.message ?? '거래 등록 실패');
    }

    return response.json();
}

export async function fetchManagedTradeStatuses() {
    const response = await fetch(`${API_BASE_URL}/api/trades/statuses`);
    if (!response.ok) {
        const errorBody = await response.json().catch(() => null);
        throw new Error(errorBody?.message ?? '거래 현황 조회 실패');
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
    const exposureAmount = Math.round(result.tradeAmount * rangeOffset);

    return {
        volatility_analysis: {
            annualized_volatility_pct: result.annualizedVolatilityPct,
            risk_grade: result.riskGrade,
            current_rate: result.latestRate,
            expected_range: {
                min: Math.round((result.latestRate - rangeOffset) * 100) / 100,
                max: Math.round((result.latestRate + rangeOffset) * 100) / 100,
            },
        },
        risk_exposure: {
            amount_krw: exposureAmount,
            description: `현재 변동성 기준 약 ${exposureAmount.toLocaleString()}원 수준의 환율 리스크 노출이 예상됩니다.`,
        },
        recommended_strategy: result.recommendedStrategies,
        matched_products: result.recommendedProducts.map((product) => ({
            id: product.id,
            name: product.name,
            trade_type: product.tradeType,
            eligible_note: product.eligibilityNote,
            description: product.description,
        })),
        summary_report: result.report,
        raw: result,
    };
}
