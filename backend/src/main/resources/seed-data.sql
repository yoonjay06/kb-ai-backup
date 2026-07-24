DELETE FROM trade_finance_products
WHERE id NOT IN (
    SELECT MIN(id)
    FROM trade_finance_products
    GROUP BY name, trade_type
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '수출환어음매입', 'export', '수출신용장 또는 수출계약서 보유 시 이용 가능', '수출대금을 결제일 이전에 미리 현금화하는 상품'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '수출환어음매입' AND trade_type = 'export'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '환변동보험', 'both', '수출입 계약과 외화 결제 예정 금액이 있는 기업 대상', '환율 변동으로 생기는 손실을 보험으로 보전하는 상품'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '환변동보험' AND trade_type = 'both'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '무역금융대출(수출용)', 'export', '수출실적 또는 수출계약을 보유하고 자금 수요가 있는 기업 대상', '원자재 구매와 생산자금을 지원하는 수출용 대출 상품'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '무역금융대출(수출용)' AND trade_type = 'export'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '무역금융대출(수입용)', 'import', '수입계약 또는 결제 예정 거래를 보유한 기업 대상', '수입대금 결제를 위한 운전자금을 지원하는 대출 상품'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '무역금융대출(수입용)' AND trade_type = 'import'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '수입신용장(L/C) 개설', 'import', '수입계약 체결 및 은행 심사 조건 충족 필요', '수입 거래의 대금결제를 은행이 보증하는 신용장 서비스'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '수입신용장(L/C) 개설' AND trade_type = 'import'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '단기수출보험', 'export', '결제기간 2년 이내 수출거래 대상', '수출대금 미회수 위험에 대비하는 단기 무역보험'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '단기수출보험' AND trade_type = 'export'
);