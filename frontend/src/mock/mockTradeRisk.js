export const mockTradeRiskResponse = {
  volatility_analysis: {
    annualized_volatility_pct: 12.4,
    risk_grade: '중위험',
    current_rate: 1350.5,
    expected_range: { min: 1330.2, max: 1370.8 },
  },
  risk_exposure: {
    amount_krw: 4060000,
    description: '예상 시나리오 범위 기준 최대 노출 금액',
  },
  recommended_hedge_ratio_pct: 40,
  action_items: ['선물환 만기일 확인', '목표환율 알림 설정', '수출계약서와 인보이스 준비'],
  recommended_strategy: ['선물환 견적 확인', '목표환율/주의환율 설정'],
  matched_products: [
    {
      name: '수출환어음매입',
      eligible_note: '수출신용장 또는 수출계약서 보유 시 이용 가능',
      description: '수출대금을 결제일 이전에 미리 현금화하는 상품',
      application_likelihood: '서류 확인 필요',
      eligibility_reasons: ['계약서를 보유하고 있어 기본 거래 증빙이 가능합니다.'],
      missing_conditions: ['수출신용장 또는 수출계약서'],
      document_checklist: ['수출신용장 또는 수출계약서', '상업송장', '선하증권'],
    },
    {
      name: '환변동보험',
      eligible_note: '수출입 계약과 외화 결제 예정 금액이 있는 기업 대상',
      description: '환율 변동 손실을 보험으로 보전하는 상품',
      application_likelihood: '신청 가능성 높음',
      eligibility_reasons: ['중소기업 조건에 해당해 정책성 상품 검토에 적합합니다.'],
      missing_conditions: [],
      document_checklist: ['수출입계약서', '사업자등록증', '결제 예정일 자료'],
    },
  ],
  summary_report:
    'USD 결제 예정 거래에서 환율 변동성은 중위험 구간입니다. 목표환율과 손실한도를 등록해 일일 모니터링을 유지하고, 결제 예정일 기준 선물환 견적을 확인하는 것이 좋습니다.',
};

export const mockRateTrend = Array.from({ length: 30 }, (_, i) => ({
  date: `${i + 1}일전`,
  rate: 1340 + Math.round(Math.sin(i / 3) * 15 + Math.random() * 5),
}));
