export const mockTradeRiskResponse = {
  volatility_analysis: {
    annualized_volatility_pct: 12.4,
    risk_grade: "중위험",
    current_rate: 1350.5,
    expected_range: { min: 1330.2, max: 1370.8 },
  },
  risk_exposure: {
    amount_krw: 4060000,
    description: "예상 시나리오 범위 기준 최대 노출 금액",
  },
  recommended_strategy: ["선물환 계약 검토"],
  matched_products: [
    {
      name: "수출환어음매입",
      eligible_note: "수출신용장 또는 계약서 보유 시 이용 가능",
      description: "수출대금을 결제일 이전에 미리 현금화하는 상품",
    },
    {
      name: "환변동보험",
      eligible_note: "중소·중견기업 대상",
      description: "환리스크 관리를 위한 무역보험공사 상품",
    },
  ],
  summary_report:
    "USD 결제 예정 거래에서 연율화 변동성은 12.4%로 중위험 구간입니다. 결제일까지 환율이 1,330~1,371원 범위에서 움직일 가능성이 높아, 선물환 계약을 통한 헤지를 검토해볼 만합니다.",
};

// 환율 추이 차트용 (최근 30일 더미)
export const mockRateTrend = Array.from({ length: 30 }, (_, i) => ({
  date: `${i + 1}일전`,
  rate: 1340 + Math.round(Math.sin(i / 3) * 15 + Math.random() * 5),
}));