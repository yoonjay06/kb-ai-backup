export const tradeFinanceProducts = [
    {
        id: 'export-bill-purchase',
        name: '수출환어음매입',
        trade_type: 'export',
        category: '자금 회수',
        application_likelihood: '서류 확인 필요',
        eligible_note: '수출신용장 또는 수출계약서와 선적 서류를 보유한 수출기업이 검토할 수 있습니다.',
        description: '수출기업이 해외 바이어에게 받을 수출대금을 결제일 전에 은행에서 먼저 현금화하는 상품입니다.',
        recommended_for: ['수출대금 회수까지 시간이 남은 기업', '운전자금이 필요한 수출기업', '선적 후 자금 공백을 줄이고 싶은 기업'],
        favorable_conditions: ['수출계약서 또는 신용장이 준비되어 있음', '상업송장과 운송서류가 준비되어 있음', '바이어와 결제 조건이 명확함'],
        eligibility_reasons: ['수출채권을 근거로 자금을 조기 회수할 수 있습니다.', '결제 예정일 전 현금흐름을 안정화하는 데 유리합니다.'],
        missing_conditions: ['수출신용장 또는 수출계약서', '상업송장', '선하증권 등 운송서류'],
        document_checklist: ['수출신용장 또는 수출계약서', '상업송장', '선하증권 또는 항공화물운송장', '포장명세서', '사업자등록증', '거래명세'],
        cautions: ['바이어 신용도와 서류 하자 여부에 따라 매입 가능 여부가 달라질 수 있습니다.', '실제 한도와 금리는 은행 심사 결과에 따릅니다.'],
    },
    {
        id: 'fx-insurance',
        name: '환변동보험',
        trade_type: 'both',
        category: '환헤지',
        application_likelihood: '신청 가능성 높음',
        eligible_note: '외화 결제 예정 금액과 결제 예정일이 있는 수출입 기업이 검토할 수 있습니다.',
        description: '환율 변동으로 생기는 손실을 보험 방식으로 보전해 외화 거래의 손익 변동성을 줄이는 상품입니다.',
        recommended_for: ['목표환율 아래로 내려가면 손실이 커지는 수출기업', '결제일까지 환율 변동이 걱정되는 기업', '파생상품보다 정책성 헤지를 먼저 검토하려는 중소기업'],
        favorable_conditions: ['외화 계약금액이 확정되어 있음', '결제 예정일이 정해져 있음', '목표환율 또는 손실한도가 설정되어 있음'],
        eligibility_reasons: ['환율 손실 구간을 보험으로 보전받을 수 있습니다.', '중소·중견기업의 환리스크 관리 수단으로 설명하기 쉽습니다.'],
        missing_conditions: [],
        document_checklist: ['수출입계약서', '사업자등록증', '외화 결제 예정 금액 자료', '결제 예정일 확인 자료', '최근 환율 노출 금액 산정 자료'],
        cautions: ['보장 범위와 보험료는 가입 조건에 따라 달라집니다.', '환율이 유리하게 움직일 때의 이익 처리 방식도 함께 확인해야 합니다.'],
    },
    {
        id: 'export-trade-loan',
        name: '무역금융대출(수출용)',
        trade_type: 'export',
        category: '운전자금',
        application_likelihood: '조건 확인 필요',
        eligible_note: '수출계약 또는 수출 실적이 있고 생산·구매자금이 필요한 기업이 검토할 수 있습니다.',
        description: '수출 이행에 필요한 원자재 구매, 생산, 선적 준비 자금을 지원하는 수출기업 대상 대출 상품입니다.',
        recommended_for: ['수출 계약은 있으나 생산자금이 부족한 기업', '원자재 구매 대금이 먼저 필요한 기업', '수출 전 운전자금 부담이 큰 기업'],
        favorable_conditions: ['수출계약서 또는 발주서가 있음', '수출 이행 일정이 명확함', '중소기업 또는 기존 거래 실적이 있음'],
        eligibility_reasons: ['수출 전 필요한 운전자금을 확보할 수 있습니다.', '수출계약 기반으로 자금 용도를 설명하기 쉽습니다.'],
        missing_conditions: ['수출계약서', '자금 사용 계획', '매출 또는 수출 실적 자료'],
        document_checklist: ['수출계약서 또는 구매주문서', '사업자등록증', '재무제표 또는 부가세 자료', '자금 사용 계획서', '수출 실적 증빙'],
        cautions: ['대출 한도는 매출, 신용도, 담보 여부에 따라 달라집니다.', '실제 실행 전 상환 재원과 만기 구조를 확인해야 합니다.'],
    },
    {
        id: 'import-trade-loan',
        name: '무역금융대출(수입용)',
        trade_type: 'import',
        category: '수입 결제자금',
        application_likelihood: '조건 확인 필요',
        eligible_note: '수입계약 또는 결제 예정 거래가 있고 수입대금 부담을 줄이고 싶은 기업이 검토할 수 있습니다.',
        description: '원자재나 상품 수입대금 결제를 위해 필요한 자금을 지원하는 수입기업 대상 대출 상품입니다.',
        recommended_for: ['원자재 수입대금 지급이 예정된 제조기업', '환율 상승과 결제자금 부담을 동시에 관리해야 하는 기업', '수입 물품 판매 전 자금 공백이 생기는 기업'],
        favorable_conditions: ['수입계약서가 있음', '결제 예정일과 금액이 확정됨', '수입 물품 사용처 또는 판매 계획이 명확함'],
        eligibility_reasons: ['수입대금 지급 시점의 자금 부담을 완화할 수 있습니다.', '환율 모니터링과 함께 결제자금 계획을 세우기 좋습니다.'],
        missing_conditions: ['수입계약서', '물품명세서', '결제 조건 확인 자료'],
        document_checklist: ['수입계약서', '상업송장', '물품명세서', '사업자등록증', '재무자료', '담보 또는 보증 관련 자료'],
        cautions: ['수입 물품, 결제 방식, 담보 조건에 따라 심사 기준이 달라집니다.', '환율 상승 시 원화 상환 부담도 함께 점검해야 합니다.'],
    },
    {
        id: 'import-lc',
        name: '수입신용장(L/C) 개설',
        trade_type: 'import',
        category: '결제 안정성',
        application_likelihood: '조건 확인 필요',
        eligible_note: '해외 공급업체와의 계약, 물품 조건, 은행 심사 조건이 준비된 수입기업이 검토할 수 있습니다.',
        description: '수입자의 은행이 해외 수출자에게 대금 지급을 보증해 거래 안정성을 높이는 결제 방식입니다.',
        recommended_for: ['해외 공급업체와 첫 거래를 하는 기업', '고액 수입계약의 결제 안정성이 필요한 기업', '공급업체가 은행 지급보증을 요구하는 경우'],
        favorable_conditions: ['수입계약 조건이 명확함', '물품명세와 선적 조건이 정리됨', '거래 은행의 한도 또는 심사 준비가 되어 있음'],
        eligibility_reasons: ['은행 지급보증을 통해 거래 상대방의 신뢰를 높일 수 있습니다.', '첫 거래나 고액 거래에서 결제 안정성을 설명하기 좋습니다.'],
        missing_conditions: ['수입계약서', '물품명세서', '선적·결제 조건', '은행 한도 심사 자료'],
        document_checklist: ['수입계약서', 'Proforma Invoice', '물품명세서', '보험 조건 자료', '사업자등록증', '담보 또는 보증 관련 자료'],
        cautions: ['신용장 조건과 실제 선적서류가 다르면 결제 지연이 발생할 수 있습니다.', '개설 수수료와 은행 한도 사용 여부를 확인해야 합니다.'],
    },
    {
        id: 'short-term-export-insurance',
        name: '단기수출보험',
        trade_type: 'export',
        category: '대금 미회수 위험',
        application_likelihood: '신청 가능성 높음',
        eligible_note: '결제기간 2년 이내의 수출거래에서 해외 바이어 대금 미회수 위험을 줄이고 싶은 기업이 검토할 수 있습니다.',
        description: '해외 바이어의 파산, 지급 지연, 정치적 위험 등으로 수출대금을 받지 못하는 위험에 대비하는 보험입니다.',
        recommended_for: ['해외 바이어 신용도가 걱정되는 기업', 'Open Account 또는 외상거래를 하는 수출기업', '신흥국 또는 정치적 위험 국가와 거래하는 기업'],
        favorable_conditions: ['수출계약이 확정됨', '바이어 정보가 준비됨', '결제 조건과 결제기간이 명확함'],
        eligibility_reasons: ['환율 리스크와 별개로 대금 미회수 위험을 줄일 수 있습니다.', '외상 수출 거래의 리스크 관리 수단으로 적합합니다.'],
        missing_conditions: ['수출계약서', '바이어 정보', '결제 조건 자료'],
        document_checklist: ['수출계약서', '바이어 정보', '결제조건 확인자료', '사업자등록증', '선적 예정 자료'],
        cautions: ['바이어와 국가 위험도에 따라 인수 여부와 보험료가 달라질 수 있습니다.', '보장 제외 조건을 반드시 확인해야 합니다.'],
    },
    {
        id: 'export-credit-guarantee-pre',
        name: '수출신용보증(선적전)',
        trade_type: 'export',
        category: '보증/생산자금',
        application_likelihood: '조건 확인 필요',
        eligible_note: '수출 계약 체결 후 생산·구매자금이 필요하지만 담보가 부족한 기업이 검토할 수 있습니다.',
        description: 'K-SURE 보증을 통해 금융기관 대출 접근성을 높여 수출 전 생산자금 조달을 돕는 제도입니다.',
        recommended_for: ['첫 수출기업', '담보가 부족한 중소기업', '수출 계약 후 생산자금이 필요한 기업'],
        favorable_conditions: ['수출계약서가 있음', '자금 사용 목적이 생산·구매자금으로 명확함', '중소기업 또는 스타트업'],
        eligibility_reasons: ['담보 부족을 보완해 대출 심사 접근성을 높일 수 있습니다.', '첫 수출 또는 수출 준비 단계의 자금 공백에 적합합니다.'],
        missing_conditions: ['수출계약서', '자금 사용 계획', '기업 기본 재무자료'],
        document_checklist: ['수출계약서', '사업자등록증', '재무제표', '자금 사용 계획서', '납품 또는 생산 일정 자료'],
        cautions: ['보증 가능 여부는 K-SURE 및 금융기관 심사 결과에 따릅니다.', '보증료와 대출금리는 별도로 확인해야 합니다.'],
    },
    {
        id: 'export-factoring',
        name: '수출팩토링',
        trade_type: 'export',
        category: '채권 유동화',
        application_likelihood: '조건 확인 필요',
        eligible_note: '반복적인 외상 수출거래나 Open Account 거래를 하는 기업이 검토할 수 있습니다.',
        description: '수출채권을 금융기관이 매입해 수출기업이 대금을 조기에 회수할 수 있게 하는 금융 방식입니다.',
        recommended_for: ['Open Account 방식으로 거래하는 기업', '반복 수출이 있고 회수기간이 긴 기업', '매출채권을 빠르게 현금화하고 싶은 기업'],
        favorable_conditions: ['반복 거래 이력이 있음', '바이어 신용정보가 준비됨', '채권 금액과 만기가 명확함'],
        eligibility_reasons: ['외상 매출채권을 조기 현금화해 유동성을 확보할 수 있습니다.', '반복 거래 기업의 현금흐름 관리에 유리합니다.'],
        missing_conditions: ['바이어 정보', '매출채권 증빙', '반복 거래 이력'],
        document_checklist: ['수출계약서', '상업송장', '바이어 정보', '매출채권 내역', '거래 이력 자료'],
        cautions: ['바이어 신용도와 채권 회수 가능성이 중요합니다.', '채권 매입 수수료와 상환청구 여부를 확인해야 합니다.'],
    },
    {
        id: 'import-finance',
        name: '수입금융',
        trade_type: 'import',
        category: '원자재/결제자금',
        application_likelihood: '조건 확인 필요',
        eligible_note: '원자재나 상품을 수입하는 제조·유통기업이 결제자금 부담을 줄이기 위해 검토할 수 있습니다.',
        description: '수입대금을 금융기관이 지원해 물품 매입과 판매 사이의 자금 공백을 줄이는 금융 상품입니다.',
        recommended_for: ['원자재 수입 제조기업', '수입 후 판매까지 시간이 필요한 기업', '고액 수입대금 결제 부담이 큰 기업'],
        favorable_conditions: ['수입 물품과 사용처가 명확함', '판매 또는 생산 계획이 있음', '결제 예정일과 금액이 확정됨'],
        eligibility_reasons: ['수입대금 선지급 부담을 줄이고 운전자금을 확보할 수 있습니다.', '환율 상승 리스크와 결제자금 계획을 함께 관리할 수 있습니다.'],
        missing_conditions: ['수입계약서', '물품 사용 또는 판매 계획', '재무자료'],
        document_checklist: ['수입계약서', '상업송장', '물품명세서', '사업자등록증', '재무자료', '판매 또는 생산 계획 자료'],
        cautions: ['수입품목과 기업 신용도에 따라 한도가 달라질 수 있습니다.', '환율 변동에 따른 원화 결제 부담을 같이 점검해야 합니다.'],
    },
    {
        id: 'trade-bill-discount',
        name: '무역어음 할인',
        trade_type: 'export',
        category: '단기 운전자금',
        application_likelihood: '조건 확인 필요',
        eligible_note: '만기 전 무역어음을 보유하고 단기 현금 확보가 필요한 기업이 검토할 수 있습니다.',
        description: '무역어음을 만기 전에 할인해 단기 운전자금을 확보하는 방식입니다.',
        recommended_for: ['단기 자금이 필요한 기업', '만기 전 현금 확보가 필요한 기업', '어음 기반 결제 조건을 가진 수출기업'],
        favorable_conditions: ['유효한 무역어음을 보유함', '만기와 금액이 명확함', '어음 발행 주체의 신용도가 확인됨'],
        eligibility_reasons: ['만기 전 현금화를 통해 단기 유동성을 확보할 수 있습니다.', '단기 운전자금 공백을 줄이는 데 유리합니다.'],
        missing_conditions: ['무역어음 원본 또는 증빙', '거래 증빙', '만기 정보'],
        document_checklist: ['무역어음', '수출입계약서', '상업송장', '사업자등록증', '거래명세', '만기 확인 자료'],
        cautions: ['할인율과 수수료를 고려해야 합니다.', '어음 발행자 신용도에 따라 가능 여부가 달라질 수 있습니다.'],
    },
];

function normalizeProductKey(value) {
    return decodeURIComponent(value ?? '')
        .replace(/[\s()/.-]/g, '')
        .toLowerCase();
}

function hasMeaningfulValue(value) {
    if (Array.isArray(value)) {
        return value.length > 0;
    }
    return value !== undefined && value !== null && value !== '';
}

const CONTEXTUAL_RECOMMENDATION_FIELDS = new Set([
    'application_likelihood',
    'eligibility_reasons',
    'missing_conditions',
    'readiness_score',
    'next_step',
]);

function mergeUniqueList(primary = [], secondary = []) {
    return [...primary, ...secondary].filter((item, index, list) => list.indexOf(item) === index);
}

export function findTradeFinanceProduct(productIdOrName) {
    const decoded = decodeURIComponent(productIdOrName ?? '');
    const normalized = normalizeProductKey(decoded);

    return tradeFinanceProducts.find((product) => {
        const productId = normalizeProductKey(product.id);
        const productName = normalizeProductKey(product.name);
        return product.id === decoded || product.name === decoded || productId === normalized || productName === normalized;
    });
}

export function mergeTradeFinanceProduct(product) {
    const catalogProduct = findTradeFinanceProduct(product?.id) ?? findTradeFinanceProduct(product?.name);
    if (!catalogProduct) {
        return product;
    }

    const originalId = product?.id;
    const merged = Object.entries(product ?? {}).reduce((current, [key, value]) => {
        if (!hasMeaningfulValue(value)) {
            return current;
        }
        if (key === 'id') {
            return current;
        }
        if (key === 'document_checklist') {
            return { ...current, document_checklist: mergeUniqueList(current.document_checklist, value) };
        }
        if (CONTEXTUAL_RECOMMENDATION_FIELDS.has(key)) {
            return { ...current, [key]: value };
        }
        if (!hasMeaningfulValue(current[key])) {
            return { ...current, [key]: value };
        }
        return current;
    }, { ...catalogProduct });

    if (originalId !== undefined && String(originalId) !== String(catalogProduct.id)) {
        return { ...merged, recommendation_id: originalId };
    }
    return merged;
}

export function tradeFinanceProductPath(product, managedTradeId) {
    const mergedProduct = mergeTradeFinanceProduct(product);
    const routeKey = mergedProduct?.id ?? mergedProduct?.name ?? '';
    const query = managedTradeId ? `?tradeId=${encodeURIComponent(managedTradeId)}` : '';
    return `/product/${encodeURIComponent(routeKey)}${query}`;
}
