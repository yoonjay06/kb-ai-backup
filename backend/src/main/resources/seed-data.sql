DELETE FROM trade_finance_products
WHERE id NOT IN (
    SELECT MIN(id)
    FROM trade_finance_products
    GROUP BY name, trade_type
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '수출환어음매입', 'export', '수출신용장 또는 계약서 보유 시 이용 가능', '수출대금을 결제일 이전에 미리 현금화하는 상품'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '수출환어음매입' AND trade_type = 'export'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '환변동보험', 'both', '중소·중견기업 대상', '환리스크 관리를 위한 무역보험공사 상품'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '환변동보험' AND trade_type = 'both'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '무역금융대출(수출용)', 'export', '수출신용장 또는 수출계약서 보유, 선적 전 자금 필요 시', '원자재 구매 등 선적 전 운전자금을 지원하는 대출 상품'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '무역금융대출(수출용)' AND trade_type = 'export'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '무역금융대출(수입용)', 'import', '수입신용장 또는 계약서 보유, 결제일 확정', '수입대금 결제를 위한 이전자금을 지원하는 대출 상품'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '무역금융대출(수입용)' AND trade_type = 'import'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '수입신용장(L/C) 개설', 'import', '무역거래 계약 체결 및 담보/보증 조건 충족', '수입 거래의 대금결제를 보증하는 신용장을 개설하는 서비스'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '수입신용장(L/C) 개설' AND trade_type = 'import'
);

INSERT INTO trade_finance_products (name, trade_type, eligibility_note, description)
SELECT '단기수출보험', 'export', '결제기간 2년 이내 수출거래, 중소·중견기업 우대', '수출대금 미회수 위험에 대비하는 단기성 무역보험'
WHERE NOT EXISTS (
    SELECT 1 FROM trade_finance_products
    WHERE name = '단기수출보험' AND trade_type = 'export'
);
