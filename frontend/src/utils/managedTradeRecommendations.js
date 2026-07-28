function statusValue(managedStatus) {
    return managedStatus?.status ?? null;
}

function tradeTypeLabel(tradeType) {
    return tradeType === 'import' ? '수입' : '수출';
}

function money(value) {
    return `${Number(value ?? 0).toLocaleString()}원`;
}

function scenarioBaseKrw(existingScenarios, targetLossKrw, varExposureKrw) {
    const unhedged = (existingScenarios ?? []).find((scenario) => Number(scenario.hedge_ratio_pct ?? -1) === 0);
    return Math.max(
        Math.abs(Number(unhedged?.worst_case_krw ?? 0)),
        Math.abs(Number(unhedged?.best_case_krw ?? 0)),
        Math.abs(Number(targetLossKrw ?? 0)),
        Math.abs(Number(varExposureKrw ?? 0))
    );
}

function hedgeScenario(label, ratio, baseKrw, note) {
    if (ratio === null) {
        return {
            label,
            hedge_ratio_pct: null,
            worst_case_krw: null,
            best_case_krw: null,
            note,
        };
    }

    const exposureFactor = 1 - ratio / 100;
    const scenarioAmount = Math.round(baseKrw * exposureFactor);
    return {
        label,
        hedge_ratio_pct: ratio,
        worst_case_krw: scenarioAmount === 0 ? 0 : -scenarioAmount,
        best_case_krw: scenarioAmount,
        note,
    };
}

export function getManagedTradeStrategies(managedStatus, fallbackStrategies = []) {
    const status = statusValue(managedStatus);
    if (!status) {
        return fallbackStrategies;
    }

    if (status === 'stable') {
        return [
            '현재 환율과 목표환율 차이를 계속 모니터링',
            '목표환율 도달 시 환전 또는 헤지 실행 준비',
            '결제 예정일 전까지 알림 기준 유지',
        ];
    }
    if (status === 'caution') {
        return [
            '선물환 견적 확인 후 부분 헤지 여부 검토',
            '환변동보험 가입 가능 여부 확인',
            '목표환율과 주의환율을 현재 시장 기준으로 재점검',
        ];
    }
    if (status === 'risk') {
        return [
            '손실한도 초과 여부를 내부 담당자에게 공유',
            '선물환 또는 환변동보험 실행을 우선 검토',
            '결제 전 미헤지 잔액을 줄이는 방향으로 헤지 비율 상향 검토',
        ];
    }
    return fallbackStrategies;
}

export function getManagedTradeRiskPlan(managedStatus, tradeType, fallbackPlan = []) {
    const status = statusValue(managedStatus);
    if (!status) {
        return fallbackPlan;
    }

    const typeLabel = tradeTypeLabel(tradeType);
    if (status === 'stable') {
        return [
            {
                phase: 'D-30',
                priority: 'medium',
                action: '목표환율과 주의환율 기준이 현재 거래 조건에 맞는지 점검하세요.',
                reason: `${typeLabel} 거래가 안정 구간에 있어 과도한 실행보다 기준 관리가 우선입니다.`,
            },
            {
                phase: 'D-14',
                priority: 'medium',
                action: '알림 기준과 결제 예정일을 다시 확인하세요.',
                reason: '결제일이 가까워지면 환율 변동에 대응할 시간이 줄어듭니다.',
            },
            {
                phase: 'D-Day',
                priority: 'high',
                action: '실제 고시환율과 최종 수취/지급 금액을 기록하세요.',
                reason: '이후 손익 히스토리와 헤지 효과를 비교하는 기준이 됩니다.',
            },
        ];
    }
    if (status === 'caution') {
        return [
            {
                phase: '즉시',
                priority: 'high',
                action: '선물환 견적을 확인하고 부분 헤지 실행 여부를 결정하세요.',
                reason: '주의환율 또는 결제일 기준으로 검토 구간에 진입했습니다.',
            },
            {
                phase: 'D-14',
                priority: 'high',
                action: '환변동보험 가입 가능 여부와 필요 서류를 확인하세요.',
                reason: '보험 방식은 실행 전 조건 확인과 서류 준비 시간이 필요합니다.',
            },
            {
                phase: 'D-7',
                priority: 'high',
                action: `${typeLabel} 계약서와 인보이스 등 필수 서류 준비 상태를 점검하세요.`,
                reason: '상품 신청 가능성은 서류 준비 상태의 영향을 크게 받습니다.',
            },
            {
                phase: 'D-Day',
                priority: 'high',
                action: '실행 여부와 실제 손익을 기록하세요.',
                reason: '대응 결과를 남겨 다음 거래 기준을 조정할 수 있습니다.',
            },
        ];
    }
    if (status === 'risk') {
        return [
            {
                phase: '즉시',
                priority: 'high',
                action: '손실한도 초과 여부를 내부 담당자에게 공유하세요.',
                reason: '거래 관리 기준상 위험 상태이므로 의사결정 지연을 줄여야 합니다.',
            },
            {
                phase: '즉시',
                priority: 'high',
                action: '선물환 또는 환변동보험 실행을 우선 검토하세요.',
                reason: '불리한 환율 움직임이 이미 목표 기준 손실로 반영되고 있습니다.',
            },
            {
                phase: 'D-7',
                priority: 'high',
                action: '미헤지 잔액을 줄이는 방향으로 헤지 비율 상향을 검토하세요.',
                reason: '결제일 전 남은 노출액을 줄이는 것이 핵심입니다.',
            },
            {
                phase: 'D-Day',
                priority: 'high',
                action: '실제 손실과 대응 결과를 기록하고 다음 거래 기준에 반영하세요.',
                reason: '손실한도와 주의환율 기준을 사후 검증할 수 있습니다.',
            },
        ];
    }
    return fallbackPlan;
}

export function getManagedTradeHedgeScenarios(managedStatus, existingScenarios = [], targetLossKrw = 0, varExposureKrw = 0) {
    const status = statusValue(managedStatus);
    if (!status) {
        return existingScenarios;
    }

    const baseKrw = scenarioBaseKrw(existingScenarios, targetLossKrw, varExposureKrw);
    if (status === 'stable') {
        return [
            hedgeScenario('무헤지', 0, baseKrw, '헤지 없이 환율 변동을 계속 관찰합니다.'),
            hedgeScenario('20% 부분 헤지', 20, baseKrw, '낮은 비율만 고정해 급격한 변화에 대비합니다.'),
            hedgeScenario('목표환율 도달 시 실행', null, baseKrw, '목표환율에 도달하면 환전 또는 헤지 실행을 검토합니다.'),
        ];
    }
    if (status === 'caution') {
        return [
            hedgeScenario('무헤지', 0, baseKrw, '현재 불리한 구간 진입 여부를 그대로 감수합니다.'),
            hedgeScenario('40% 부분 헤지', 40, baseKrw, '주의 구간에서 기본 검토할 수 있는 부분 헤지안입니다.'),
            hedgeScenario('60% 선제 헤지', 60, baseKrw, '결제일이 가깝거나 손실 확대가 우려될 때 검토합니다.'),
            hedgeScenario('환변동보험', null, baseKrw, '보험료와 보장환율을 확인해 선물환과 비교합니다.'),
        ];
    }
    if (status === 'risk') {
        return [
            hedgeScenario('무헤지', 0, baseKrw, '손실한도 초과 위험을 그대로 부담합니다.'),
            hedgeScenario('70% 적극 헤지', 70, baseKrw, '불리한 환율 노출을 빠르게 줄이는 방안입니다.'),
            hedgeScenario('80% 적극 헤지', 80, baseKrw, '손실 확대를 억제하는 보수적 대응안입니다.'),
            hedgeScenario('환변동보험', null, baseKrw, '보장한도와 보험료를 확인해 즉시 실행 가능성을 검토합니다.'),
        ];
    }
    return existingScenarios;
}

export function getManagedTradeSupplementReport({
    managedStatus,
    fallbackReport,
    tradeType,
    currency,
    currentRate,
    targetLossKrw,
    varExposureKrw,
    products = [],
}) {
    const status = statusValue(managedStatus);
    if (!status) {
        return fallbackReport;
    }

    const typeLabel = tradeTypeLabel(tradeType);
    const productNames = products.slice(0, 2).map((product) => product.name).filter(Boolean).join(', ') || '추천 상품';
    const lossText = money(targetLossKrw);
    const varText = money(varExposureKrw);
    const rateText = Number(currentRate ?? 0).toLocaleString();

    if (status === 'stable') {
        return `
1. 판단 이유
현재 ${currency}/KRW 환율은 ${rateText}원이며 ${typeLabel} 거래는 설정한 주의/손실 기준 안에서 관리되고 있습니다.
목표 대비 예상 손실은 ${lossText}, VaR 기준 리스크 노출액은 ${varText}입니다.

2. 우선 대응
지금은 즉시 실행보다 목표환율과 주의환율을 유지하면서 알림 기준을 점검하는 것이 적절합니다.

3. 상품 검토 포인트
${productNames}은 바로 신청보다 조건과 서류를 미리 확인하는 용도로 보는 것이 좋습니다.
        `;
    }
    if (status === 'caution') {
        return `
1. 판단 이유
현재 ${currency}/KRW 환율은 ${rateText}원이며 ${typeLabel} 거래가 주의 구간에 들어왔습니다.
목표 대비 예상 손실은 ${lossText}, VaR 기준 리스크 노출액은 ${varText}입니다.

2. 우선 대응
선물환 견적과 환변동보험 가능 여부를 비교하고, 목표환율과 주의환율을 현재 시장 기준으로 다시 점검해야 합니다.

3. 상품 검토 포인트
${productNames}을 검토하되 부족 조건과 필요 서류를 먼저 확인하는 것이 중요합니다.
        `;
    }
    if (status === 'risk') {
        return `
1. 판단 이유
현재 ${currency}/KRW 환율은 ${rateText}원이며 ${typeLabel} 거래가 손실한도 또는 위험 기준에 도달했습니다.
목표 대비 예상 손실은 ${lossText}, VaR 기준 리스크 노출액은 ${varText}입니다.

2. 우선 대응
손실한도 초과 여부를 내부 공유하고 선물환 또는 환변동보험 실행을 우선 검토해야 합니다.

3. 상품 검토 포인트
${productNames} 중 즉시 실행 가능한 상품을 먼저 확인하고, 미비 서류는 결제일 전까지 보완해야 합니다.
        `;
    }
    return fallbackReport;
}
