// src/pages/Dashboard.jsx
import { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import styled from 'styled-components';
import {
    fetchManagedTradeHistory,
    fetchManagedTradeHistorySummary,
    fetchManagedTradeStatus,
    fetchProfileDocumentChecklist,
    fetchTradeRiskConsult,
    getStoredAuth,
} from '../services/api';
import { mergeTradeFinanceProduct, tradeFinanceProductPath } from '../data/tradeFinanceProducts';
import { useDarkMode } from '../hooks/useDarkMode';
import { calculateDocumentReadinessForProduct } from '../utils/documentReadiness';
import { getHedgeBadgeText } from '../utils/hedgeRecommendation';
import {
    getManagedTradeHedgeScenarios,
    getManagedTradeRiskPlan,
    getManagedTradeStrategies,
    getManagedTradeSupplementReport,
} from '../utils/managedTradeRecommendations';
import { prepareReportLines } from '../utils/reportFormatting';

function formatKrw(value) {
    return `${Number(value ?? 0).toLocaleString()}원`;
}

function formatSignedKrw(value) {
    if (value === null || value === undefined) {
        return '데이터 없음';
    }
    const amount = Number(value);
    if (amount === 0) {
        return '변화 없음';
    }
    return `${amount > 0 ? '+' : '-'}${formatKrw(Math.abs(amount))}`;
}

function ReportContent({ text }) {
    const displayLines = prepareReportLines(text);

    return (
        <ReportText>
            {displayLines.map((line, index) => {
                const isHeading = /^\d+\.\s/.test(line);
                return isHeading ? <strong key={`${line}-${index}`}>{line}</strong> : <span key={`${line}-${index}`}>{line}</span>;
            })}
        </ReportText>
    );
}

export default function Dashboard() {
    const location = useLocation();
    const navigate = useNavigate();
    const isDark = useDarkMode();
    const inputData = location.state;

    const [data, setData] = useState(null);
    const [managedStatus, setManagedStatus] = useState(null);
    const [tradeHistory, setTradeHistory] = useState([]);
    const [historySummary, setHistorySummary] = useState(null);
    const [profileChecklist, setProfileChecklist] = useState([]);
    const [historyDays, setHistoryDays] = useState(30);
    const [status, setStatus] = useState('loading');
    const [errorMessage, setErrorMessage] = useState('');

    const loadData = () => {
        setStatus('loading');
        setManagedStatus(null);
        setTradeHistory([]);
        setHistorySummary(null);
        setProfileChecklist([]);

        const managedTradeId = inputData?.managedTradeId ?? inputData?.tradeId;
        const statusRequest = managedTradeId ? fetchManagedTradeStatus(managedTradeId) : Promise.resolve(null);
        const historyRequest = managedTradeId ? fetchManagedTradeHistory(managedTradeId, historyDays) : Promise.resolve([]);
        const summaryRequest = managedTradeId ? fetchManagedTradeHistorySummary(managedTradeId) : Promise.resolve(null);
        const checklistRequest = getStoredAuth() ? fetchProfileDocumentChecklist().catch(() => []) : Promise.resolve([]);

        Promise.all([fetchTradeRiskConsult(inputData), statusRequest, historyRequest, summaryRequest, checklistRequest])
            .then(([result, tradeStatus, history, summary, checklist]) => {
                setData(result);
                setManagedStatus(tradeStatus);
                setTradeHistory(history);
                setHistorySummary(summary);
                setProfileChecklist(checklist);
                setStatus('success');
            })
            .catch((err) => {
                setErrorMessage(err.message);
                setStatus('error');
            });
    };

    useEffect(() => {
        loadData();
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []);

    const handleHistoryDaysChange = async (days) => {
        setHistoryDays(days);
        const managedTradeId = inputData?.managedTradeId ?? inputData?.tradeId;
        if (!managedTradeId) {
            return;
        }

        try {
            const [history, summary] = await Promise.all([
                fetchManagedTradeHistory(managedTradeId, days),
                fetchManagedTradeHistorySummary(managedTradeId),
            ]);
            setTradeHistory(history);
            setHistorySummary(summary);
        } catch (err) {
            setErrorMessage(err.message);
        }
    };

    if (status === 'loading') {
        return (
            <Wrapper>
                <LoadingBox>
                    <Spinner />
                    <LoadingText>거래 정보를 분석하고 있습니다.</LoadingText>
                </LoadingBox>
            </Wrapper>
        );
    }

    if (status === 'error') {
        return (
            <Wrapper>
                <ErrorBox>
                    <ErrorTitle>분석에 실패했습니다</ErrorTitle>
                    <ErrorText>{errorMessage}</ErrorText>
                    <ButtonRow>
                        <OutlineButton onClick={loadData}>다시 시도</OutlineButton>
                        <OutlineButton onClick={() => navigate('/new')}>조건 다시 입력</OutlineButton>
                    </ButtonRow>
                </ErrorBox>
            </Wrapper>
        );
    }

    const {
        volatility_analysis,
        rate_trend,
        risk_exposure,
        recommended_strategy,
        matched_products,
        summary_report,
        recommended_hedge_ratio_pct,
        action_items,
        risk_metrics,
        risk_response_plan,
        spike_probability_pct,
        hedge_decision_reasoning,
        agent_breakdown,
    } = data;

    const riskClassMap = { '저위험': 'low', '중위험': 'medium', '고위험': 'high', stable: 'low', caution: 'medium', risk: 'high' };
    const displayedStatusLabel = managedStatus?.statusLabel ?? volatility_analysis.risk_grade;
    const riskLevel = riskClassMap[managedStatus?.status ?? volatility_analysis.risk_grade] || 'medium';
    const chartLineColor = isDark ? '#f3f4f6' : '#1A1A1A';
    const chartTickColor = isDark ? '#6b7280' : '#999';
    const displayCurrency = volatility_analysis.currency ?? inputData?.currency ?? 'USD';
    const tradeType = inputData?.trade_type ?? inputData?.tradeType ?? 'export';
    const tradeAmount = inputData?.trade_amount ?? inputData?.tradeAmount ?? 0;
    const trendData = rate_trend?.length ? rate_trend : [{ date: '현재', rate: volatility_analysis.current_rate }];
    const displayedActions = managedStatus?.todayActions?.length ? managedStatus.todayActions : action_items;
    const targetLossKrw = managedStatus?.estimatedLossKrw ?? 0;
    const varExposureKrw = risk_exposure.amount_krw;
    const displayedCurrentRate = managedStatus?.currentRate ?? volatility_analysis.current_rate;
    const displayedHedgeBadge = getHedgeBadgeText(managedStatus, recommended_hedge_ratio_pct);
    const displayProducts = (matched_products ?? []).map(mergeTradeFinanceProduct);
    const displayedStrategies = getManagedTradeStrategies(managedStatus, recommended_strategy ?? []);
    const displayedRiskResponsePlan = getManagedTradeRiskPlan(managedStatus, tradeType, risk_response_plan ?? []);
    const displayedHedgeScenarios = getManagedTradeHedgeScenarios(
        managedStatus,
        data.hedge_scenarios ?? [],
        targetLossKrw,
        varExposureKrw
    );
    const displayedReportText = getManagedTradeSupplementReport({
        managedStatus,
        fallbackReport: summary_report,
        tradeType,
        currency: displayCurrency,
        currentRate: displayedCurrentRate,
        targetLossKrw,
        varExposureKrw,
        products: displayProducts,
    });
    const reportTitle = managedStatus ? '상태 기준 보강 설명' : 'AI 보강 설명';
    const reportVerified = Boolean(data.raw?.llmToolCalls?.includes('verify_report_facts'));
    const historyChartData = tradeHistory.map((item) => ({
        date: item.snapshotDate?.slice(5) ?? item.snapshotDate,
        amount: Math.round((item.expectedKrwAmount ?? 0) / 10000),
        change: item.changeFromPreviousKrw ?? 0,
    }));
    const latestHistory = tradeHistory.at(-1);
    const displayedActionItems = (displayedActions ?? []).map((action, index) => ({
        id: `action-${index}`,
        actionText: action,
    }));

    return (
        <Wrapper>
            <SummaryBar>
                <SummaryItems>
                    <span>{inputData?.country ?? 'US'}</span>
                    <span>{displayCurrency}</span>
                    <span>{Number(tradeAmount).toLocaleString()}</span>
                </SummaryItems>
                <OutlineButton onClick={() => navigate('/trades')}>내 거래로</OutlineButton>
            </SummaryBar>

            <DecisionPanel $level={riskLevel}>
                <DecisionTop>
                    <div>
                        <CardLabel>현재 판단</CardLabel>
                        <DecisionTitle>{displayedStatusLabel}</DecisionTitle>
                    </div>
                    <Badge $level={riskLevel}>{displayedHedgeBadge}</Badge>
                </DecisionTop>
                <DecisionText>
                    {managedStatus?.message ??
                        ('현재 ' + displayCurrency + '/KRW 환율은 ' + Number(displayedCurrentRate).toLocaleString() + '원이고 VaR 기준 리스크 노출액은 약 ' + formatKrw(varExposureKrw) + '입니다.')}
                </DecisionText>
            </DecisionPanel>

            <Card>
                <CardLabel>해야 할 일</CardLabel>
                <ActionList>
                    {displayedActionItems.map((action) => (
                        <ActionItem key={action.id}>
                            <ActionMarker />
                            <span>{action.actionText}</span>
                        </ActionItem>
                    ))}
                </ActionList>
            </Card>

            <Card>
                <CardLabel>최근 {displayCurrency}/KRW 환율 추이</CardLabel>
                <ResponsiveContainer width="100%" height={170}>
                    <LineChart data={trendData}>
                        <XAxis dataKey="date" hide />
                        <YAxis domain={['auto', 'auto']} width={48} tick={{ fontSize: 11, fill: chartTickColor }} axisLine={false} tickLine={false} />
                        <Tooltip
                            formatter={(value) => [`${Number(value).toLocaleString()}원`, `${displayCurrency}/KRW`]}
                            contentStyle={{
                                background: isDark ? '#1f2028' : '#fff',
                                border: `1px solid ${isDark ? '#2e303a' : '#eaeaea'}`,
                                borderRadius: 8,
                                fontSize: 12,
                            }}
                        />
                        <Line type="monotone" dataKey="rate" stroke={chartLineColor} dot={false} strokeWidth={2} />
                    </LineChart>
                </ResponsiveContainer>
            </Card>

            {historyChartData.length > 0 && (
                <Card>
                    <CardLabel>손익 변화 추적</CardLabel>
                    <PeriodButtons>
                        {[7, 30, 90].map((days) => (
                            <PeriodButton
                                type="button"
                                key={days}
                                $active={historyDays === days}
                                onClick={() => handleHistoryDaysChange(days)}
                            >
                                {days}일
                            </PeriodButton>
                        ))}
                    </PeriodButtons>
                    <HistorySummary>
                        <strong>{formatKrw(latestHistory?.expectedKrwAmount)}</strong>
                        <span>최근 저장 기준 변화 {formatKrw(latestHistory?.changeFromPreviousKrw)}</span>
                    </HistorySummary>
                    <HistoryStats>
                        <span>직전 대비 <strong>{formatSignedKrw(historySummary?.changeFromPreviousKrw ?? latestHistory?.changeFromPreviousKrw)}</strong></span>
                        <span>7일 전 대비 <strong>{formatSignedKrw(historySummary?.changeFromWeekAgoKrw)}</strong></span>
                        <span>30일 전 대비 <strong>{formatSignedKrw(historySummary?.changeFromMonthAgoKrw)}</strong></span>
                    </HistoryStats>
                    <ResponsiveContainer width="100%" height={150}>
                        <LineChart data={historyChartData}>
                            <XAxis dataKey="date" tick={{ fontSize: 11, fill: chartTickColor }} axisLine={false} tickLine={false} />
                            <YAxis domain={['auto', 'auto']} width={54} tick={{ fontSize: 11, fill: chartTickColor }} axisLine={false} tickLine={false} />
                            <Tooltip
                                formatter={(value) => [`${Number(value).toLocaleString()}만원`, '예상 원화금액']}
                                contentStyle={{
                                    background: isDark ? '#1f2028' : '#fff',
                                    border: `1px solid ${isDark ? '#2e303a' : '#eaeaea'}`,
                                    borderRadius: 8,
                                    fontSize: 12,
                                }}
                            />
                            <Line type="monotone" dataKey="amount" stroke={chartLineColor} dot={false} strokeWidth={2} />
                        </LineChart>
                    </ResponsiveContainer>
                </Card>
            )}

            <CardGrid>
                <Card>
                    <CardLabel>환율 변동성</CardLabel>
                    <VolatilityValue>{volatility_analysis.annualized_volatility_pct}%</VolatilityValue>
                    <CardSub>최근 {displayCurrency}/KRW 환율 기준 연환산 표준편차입니다.</CardSub>
                </Card>
                {managedStatus && (
                    <Card>
                        <CardLabel>목표 대비 예상 손실</CardLabel>
                        <ExposureValue>{formatKrw(targetLossKrw)}</ExposureValue>
                        <CardSub>등록한 목표환율과 현재 환율을 비교한 거래 관리 기준 손실 금액입니다.</CardSub>
                    </Card>
                )}
                {!managedStatus && !risk_metrics && (
                    <Card>
                        <CardLabel>예상 리스크 노출액</CardLabel>
                        <ExposureValue>{formatKrw(varExposureKrw)}</ExposureValue>
                        <CardSub>{risk_exposure.description}</CardSub>
                    </Card>
                )}
            </CardGrid>

            {risk_metrics && (
                <Card>
                    <CardLabel>95% Historical VaR / CVaR</CardLabel>
                    <RiskMetricGrid>
                        <MetricBox>
                            <span>VaR</span>
                            <strong>{formatKrw(risk_metrics.varKrw)}</strong>
                        </MetricBox>
                        <MetricBox>
                            <span>CVaR</span>
                            <strong>{formatKrw(risk_metrics.cvarKrw)}</strong>
                        </MetricBox>
                        <MetricBox>
                            <span>분석 기간</span>
                            <strong>{risk_metrics.horizonDays}일</strong>
                        </MetricBox>
                    </RiskMetricGrid>
                    <CardSub>
                        최근 환율 수익률 분포 기준으로 결제일까지의 95% 손실 가능 구간과 꼬리위험을 계산했습니다.
                    </CardSub>
                </Card>
            )}

            {(spike_probability_pct !== undefined || hedge_decision_reasoning) && (
                <Card>
                    <CardLabel>AI 판단 보강</CardLabel>
                    <RiskMetricGrid>
                        <MetricBox>
                            <span>5일 급등확률</span>
                            <strong>{Number(spike_probability_pct ?? 0).toLocaleString()}%</strong>
                        </MetricBox>
                        <MetricBox>
                            <span>에이전트 단계</span>
                            <strong>{agent_breakdown?.length ?? 0}개</strong>
                        </MetricBox>
                    </RiskMetricGrid>
                    {hedge_decision_reasoning && <CardSub>{hedge_decision_reasoning}</CardSub>}
                </Card>
            )}

            <Card>
                <CardLabel>추천 전략</CardLabel>
                <StrategyList>
                    {displayedStrategies.map((strategy) => (
                        <li key={strategy}>{strategy}</li>
                    ))}
                </StrategyList>
            </Card>

            {displayedRiskResponsePlan.length > 0 && (
                <Card>
                    <CardLabel>리스크 대응 플랜</CardLabel>
                    <PlanList>
                        {displayedRiskResponsePlan.map((step) => (
                            <PlanItem key={`${step.phase}-${step.action}`} $priority={step.priority}>
                                <strong>{step.phase}</strong>
                                <div>
                                    <span>{step.action}</span>
                                    <small>{step.reason}</small>
                                </div>
                            </PlanItem>
                        ))}
                    </PlanList>
                </Card>
            )}

            {displayedHedgeScenarios.length > 0 && (
                <>
                    <SectionTitle>헤지 시나리오 비교</SectionTitle>
                    <Card>
                        {displayedHedgeScenarios.map((s) => (
                            <ScenarioRow key={s.label}>
                                <ScenarioLabel>{s.label}</ScenarioLabel>
                                {s.worst_case_krw != null ? (
                                    <ScenarioRange>
                                        {s.worst_case_krw.toLocaleString()}원 ~ +{s.best_case_krw.toLocaleString()}원
                                    </ScenarioRange>
                                ) : (
                                    <ScenarioNote>{s.note}</ScenarioNote>
                                )}
                            </ScenarioRow>
                        ))}
                    </Card>
                </>
            )}

            <SectionTitle>신청 가능성 기준 추천 상품</SectionTitle>
            {displayProducts.map((product) => {
                const documentReadiness = calculateDocumentReadinessForProduct(product, profileChecklist);

                return (
                <ProductCard
                    key={product.name}
                    onClick={() => navigate(tradeFinanceProductPath(product), { state: product })}
                >
                    <ProductTop>
                        <ProductName>{product.name}</ProductName>
                        <Likelihood>{product.application_likelihood}</Likelihood>
                    </ProductTop>
                    <ProductDocumentStatus>
                        서류 준비 {documentReadiness.prepared}/{documentReadiness.total} · {documentReadiness.percentage}%
                    </ProductDocumentStatus>
                    {product.readiness_score !== undefined && (
                        <ReadinessLine>
                            신청 준비도 {product.readiness_score}점 · {product.next_step}
                        </ReadinessLine>
                    )}
                    <CardSub>{product.eligible_note}</CardSub>
                    {(product.missing_conditions ?? []).length > 0 && (
                        <MissingText>보완 필요: {product.missing_conditions.join(', ')}</MissingText>
                    )}
                    <ChecklistPreview>
                        {(product.document_checklist ?? []).slice(0, 3).map((item) => (
                            <li key={item}>{item}</li>
                        ))}
                    </ChecklistPreview>
                </ProductCard>
                );
            })}

            <ReportBox>
                <ReportHeader>
                    <CardLabel>{reportTitle}</CardLabel>
                    {!managedStatus && reportVerified && <VerifiedBadge>계산값 검증 완료</VerifiedBadge>}
                </ReportHeader>
                <ReportContent text={displayedReportText} />
            </ReportBox>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: var(--page-padding);
`;

const LoadingBox = styled.div`
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 5rem 0;
`;

const Spinner = styled.div`
    width: 32px;
    height: 32px;
    border: 3px solid var(--border);
    border-top-color: var(--accent);
    border-radius: 50%;
    animation: spin 0.8s linear infinite;

    @keyframes spin {
        to { transform: rotate(360deg); }
    }
`;

const LoadingText = styled.p`
    font-size: 14px;
    color: var(--text);
`;

const ErrorBox = styled.div`
    display: flex;
    flex-direction: column;
    align-items: center;
    text-align: center;
    padding: 4rem 1rem;
`;

const ErrorTitle = styled.h2`
    font-size: 18px;
    margin-bottom: 8px;
`;

const ErrorText = styled.p`
    font-size: 13px;
    color: var(--text);
    margin-bottom: 24px;
`;

const ButtonRow = styled.div`
    display: flex;
    gap: 8px;
`;

const SummaryBar = styled.div`
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 1rem;
    padding: 0.75rem 1rem;
    background: var(--bg-surface);
    border-radius: var(--radius-card);
`;

const SummaryItems = styled.div`
    display: flex;
    gap: 1.25rem;
    font-size: 13px;
    color: var(--text);
`;

const OutlineButton = styled.button`
    font-size: 13px;
    padding: 6px 14px;
    border: 1px solid var(--border);
    border-radius: var(--radius-button);
    background: var(--bg);
    color: var(--text-h);
    cursor: pointer;

    &:hover {
        border-color: var(--accent);
    }
`;

const DecisionPanel = styled.section`
    border: 1px solid var(--border);
    border-left: 5px solid ${(props) => RISK_COLORS[props.$level].text};
    border-radius: var(--radius-card);
    padding: 1.25rem;
    margin-bottom: 1rem;
    background: var(--bg);
`;

const DecisionTop = styled.div`
    display: flex;
    justify-content: space-between;
    gap: 1rem;
    align-items: flex-start;
`;

const DecisionTitle = styled.h1`
    font-size: clamp(26px, 5vw, 32px);
    line-height: 1.2;
`;

const DecisionText = styled.p`
    margin-top: 10px;
    color: var(--text-h);
    line-height: 1.6;
`;

const CardGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 1rem;

    @media (max-width: 640px) {
        grid-template-columns: 1fr;
    }
`;

const Card = styled.div`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 1.25rem;
    margin-bottom: 1rem;
`;

const CardLabel = styled.p`
    font-size: 13px;
    color: var(--text);
    margin-bottom: 10px;
`;

const ReportHeader = styled.div`
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    margin-bottom: 10px;

    ${CardLabel} {
        margin-bottom: 0;
    }
`;

const VerifiedBadge = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 26px;
    border-radius: 999px;
    padding: 0 10px;
    background: var(--success-bg);
    color: var(--success-text);
    font-size: 12px;
    font-weight: 800;
    white-space: nowrap;
`;

const CardSub = styled.p`
    font-size: 13px;
    color: var(--text);
    line-height: 1.6;
`;

const RiskMetricGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 8px;
    margin-bottom: 10px;

    @media (max-width: 640px) {
        grid-template-columns: 1fr;
    }
`;

const MetricBox = styled.div`
    border: 1px solid var(--border);
    border-radius: var(--radius-button);
    padding: 10px;

    span {
        display: block;
        color: var(--text);
        font-size: 12px;
        margin-bottom: 4px;
    }

    strong {
        color: var(--text-h);
        font-size: 15px;
    }
`;

const HistorySummary = styled.div`
    display: flex;
    justify-content: space-between;
    gap: 1rem;
    align-items: baseline;
    margin-bottom: 0.75rem;

    strong {
        color: var(--text-h);
        font-size: 20px;
    }

    span {
        color: var(--text);
        font-size: 12px;
    }
`;

const PeriodButtons = styled.div`
    display: flex;
    justify-content: flex-end;
    gap: 6px;
    margin: -2px 0 10px;
`;

const PeriodButton = styled.button`
    border: 1px solid ${(props) => (props.$active ? 'var(--accent)' : 'var(--border)')};
    border-radius: 999px;
    background: ${(props) => (props.$active ? 'var(--accent-bg)' : 'var(--bg)')};
    color: ${(props) => (props.$active ? 'var(--accent)' : 'var(--text)')};
    font-size: 12px;
    font-weight: 700;
    line-height: 1;
    padding: 7px 10px;
    cursor: pointer;
`;

const HistoryStats = styled.div`
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 8px;
    margin-bottom: 0.75rem;

    span {
        border: 1px solid var(--border);
        border-radius: var(--radius-button);
        color: var(--text);
        font-size: 12px;
        padding: 8px;
    }

    strong {
        display: block;
        color: var(--text-h);
        margin-top: 3px;
    }

    @media (max-width: 640px) {
        grid-template-columns: 1fr;
    }
`;

const VolatilityValue = styled.span`
    font-size: 26px;
    font-weight: 600;
    color: var(--text-h);
`;

const RISK_COLORS = {
    low: { bg: 'var(--success-bg)', text: 'var(--success-text)' },
    medium: { bg: 'var(--warning-bg)', text: 'var(--warning-text)' },
    high: { bg: 'var(--danger-bg)', text: 'var(--danger-text)' },
};

const Badge = styled.span`
    font-size: 12px;
    font-weight: 600;
    padding: 5px 10px;
    border-radius: 999px;
    background: ${(props) => RISK_COLORS[props.$level].bg};
    color: ${(props) => RISK_COLORS[props.$level].text};
`;

const ExposureValue = styled.p`
    font-size: 22px;
    font-weight: 600;
    color: var(--text-h);
    margin-bottom: 4px;
`;

const ActionList = styled.div`
    margin: 0;
    color: var(--text-h);
    font-size: 14px;
    display: grid;
    gap: 8px;
`;

const ActionItem = styled.div`
    display: grid;
    grid-template-columns: auto minmax(0, 1fr);
    align-items: flex-start;
    gap: 8px;
    border: 1px solid var(--border);
    border-radius: var(--radius-button);
    padding: 9px 10px;
    line-height: 1.5;

    span {
        color: var(--text-h);
        overflow-wrap: anywhere;
    }
`;

const ActionMarker = styled.span`
    display: block;
    width: 7px;
    height: 7px;
    margin-top: 7px;
    border-radius: 999px;
    background: var(--accent);
`;

const StrategyList = styled.ul`
    margin: 0;
    padding-left: 1.2rem;
    color: var(--text-h);
    font-size: 14px;
    line-height: 1.8;
`;

const PlanList = styled.div`
    display: grid;
    gap: 8px;
`;

const PlanItem = styled.div`
    display: grid;
    grid-template-columns: 64px minmax(0, 1fr);
    gap: 10px;
    align-items: start;
    border: 1px solid var(--border);
    border-left: 4px solid ${(props) => (props.$priority === 'high' ? 'var(--danger-text)' : 'var(--warning-text)')};
    border-radius: var(--radius-button);
    padding: 10px;

    strong {
        color: var(--text-h);
        font-size: 13px;
    }

    span {
        display: block;
        color: var(--text-h);
        font-size: 13px;
        line-height: 1.5;
    }

    small {
        display: block;
        color: var(--text);
        font-size: 12px;
        line-height: 1.5;
        margin-top: 3px;
    }
`;

const SectionTitle = styled.p`
    font-weight: 600;
    font-size: 14px;
    color: var(--text-h);
    margin-bottom: 10px;
`;

const ProductCard = styled.div`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 1rem 1.25rem;
    margin-bottom: 8px;
    cursor: pointer;
    transition: border-color 0.15s;

    &:hover {
        border-color: var(--accent);
    }
`;

const ProductTop = styled.div`
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 0.75rem;
    margin-bottom: 4px;
`;

const ProductName = styled.p`
    font-weight: 600;
    font-size: 14px;
    color: var(--text-h);
`;

const Likelihood = styled.span`
    flex-shrink: 0;
    font-size: 12px;
    padding: 3px 8px;
    border-radius: 999px;
    color: var(--success-text);
    background: var(--success-bg);
`;

const ReadinessLine = styled.p`
    margin: 6px 0;
    color: var(--text-h);
    font-size: 12px;
    line-height: 1.5;
`;

const ProductDocumentStatus = styled.p`
    display: inline-flex;
    align-items: center;
    width: fit-content;
    min-height: 24px;
    margin: 4px 0 6px;
    border-radius: 999px;
    background: var(--accent-soft);
    color: var(--accent);
    font-size: 12px;
    font-weight: 800;
    line-height: 1;
    padding: 0 9px;
`;

const ChecklistPreview = styled.ul`
    margin: 8px 0 0;
    padding-left: 1rem;
    color: var(--text);
    font-size: 12px;
    line-height: 1.5;
`;

const MissingText = styled.p`
    margin-top: 6px;
    color: var(--warning-text);
    font-size: 12px;
    line-height: 1.5;
`;

const ReportBox = styled.div`
    margin-top: 1.25rem;
    padding: 1.25rem;
    background: var(--bg-surface);
    border-radius: var(--radius-card);
    font-size: 13px;
    line-height: 1.7;
    color: var(--text-h);
`;

const ReportText = styled.div`
    display: grid;
    gap: 8px;

    strong {
        display: block;
        margin-top: 8px;
        font-size: 14px;
        font-weight: 800;
        color: var(--text-h);
    }

    span {
        display: block;
        font-size: 13px;
        font-weight: 400;
        color: var(--text-h);
    }
`;

const ScenarioRow = styled.div`
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 10px 0;
    border-bottom: 1px solid var(--border);
    &:last-child { border-bottom: none; }
`;

const ScenarioLabel = styled.span`
    font-size: 13px;
    font-weight: 500;
    color: var(--text-h);
`;

const ScenarioRange = styled.span`
    font-size: 13px;
    color: var(--text);
`;

const ScenarioNote = styled.span`
    font-size: 12px;
    color: var(--text);
    text-align: right;
    max-width: 60%;
`;
