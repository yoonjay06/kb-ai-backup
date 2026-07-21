// src/pages/Dashboard.jsx
import { useState, useEffect } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import {
    LineChart, Line, XAxis, YAxis, Tooltip, ResponsiveContainer,
} from 'recharts';
import styled from 'styled-components';
import { mockRateTrend } from '../mock/mockTradeRisk';
import { mockFetchTradeRiskConsult } from '../mock/mockApi';
import { useDarkMode } from '../hooks/useDarkMode';

export default function Dashboard() {
    const location = useLocation();
    const navigate = useNavigate();
    const isDark = useDarkMode();
    const inputData = location.state;

    const [data, setData] = useState(null);
    const [status, setStatus] = useState('loading'); // 'loading' | 'success' | 'error'
    const [errorMessage, setErrorMessage] = useState('');

    const loadData = () => {
        setStatus('loading');
        mockFetchTradeRiskConsult(inputData)
            .then((result) => {
                setData(result);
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

    if (status === 'loading') {
        return (
            <Wrapper>
                <LoadingBox>
                    <Spinner />
                    <LoadingText>거래 정보를 분석하고 있어요...</LoadingText>
                </LoadingBox>
            </Wrapper>
        );
    }

    if (status === 'error') {
        return (
            <Wrapper>
                <ErrorBox>
                    <ErrorTitle>분석에 실패했어요</ErrorTitle>
                    <ErrorText>{errorMessage}</ErrorText>
                    <ButtonRow>
                        <OutlineButton onClick={loadData}>다시 시도</OutlineButton>
                        <OutlineButton onClick={() => navigate('/')}>조건 다시 입력</OutlineButton>
                    </ButtonRow>
                </ErrorBox>
            </Wrapper>
        );
    }

    // status === 'success'
    const { volatility_analysis, risk_exposure, recommended_strategy, matched_products, summary_report } = data;

    const riskClassMap = { '저위험': 'low', '중위험': 'medium', '고위험': 'high' };
    const riskLevel = riskClassMap[volatility_analysis.risk_grade] || 'medium';

    const chartLineColor = isDark ? '#f3f4f6' : '#1A1A1A';
    const chartTickColor = isDark ? '#6b7280' : '#999';

    return (
        <Wrapper>

            {/* 입력 요약 */}
            <SummaryBar>
                <SummaryItems>
                    <span>{inputData?.country ?? 'US'}</span>
                    <span>{inputData?.currency ?? 'USD'}</span>
                    <span>{Number(inputData?.trade_amount ?? 100000).toLocaleString()}</span>
                </SummaryItems>
                <OutlineButton onClick={() => navigate('/')}>조건 수정</OutlineButton>
            </SummaryBar>

            {/* 환율 추이 차트 */}
            <Card>
                <CardLabel>최근 환율 추이</CardLabel>
                <ResponsiveContainer width="100%" height={160}>
                    <LineChart data={mockRateTrend}>
                        <XAxis dataKey="date" hide />
                        <YAxis
                            domain={['auto', 'auto']}
                            width={44}
                            tick={{ fontSize: 11, fill: chartTickColor }}
                            axisLine={false}
                            tickLine={false}
                        />
                        <Tooltip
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

            {/* 변동성 게이지 */}
            <Card>
                <CardLabel>환율 변동성 분석</CardLabel>
                <VolatilityRow>
                    <VolatilityValue>{volatility_analysis.annualized_volatility_pct}%</VolatilityValue>
                    <Badge $level={riskLevel}>{volatility_analysis.risk_grade}</Badge>
                </VolatilityRow>
                <CardSub>
                    현재 환율 {volatility_analysis.current_rate}원 · 예상 범위 {volatility_analysis.expected_range.min}원 ~ {volatility_analysis.expected_range.max}원
                </CardSub>
            </Card>

            {/* 리스크 노출 + 전략 */}
            <Card>
                <CardLabel>예상 리스크 노출액</CardLabel>
                <ExposureValue>{risk_exposure.amount_krw.toLocaleString()}원</ExposureValue>
                <CardSub style={{ marginBottom: 14 }}>{risk_exposure.description}</CardSub>
                <StrategyBadge>추천 전략: {recommended_strategy.join(', ')}</StrategyBadge>
            </Card>

            {/* 매칭 상품 카드 */}
            <SectionTitle>이용 가능한 무역금융 상품</SectionTitle>
            {matched_products.map((p) => (
                <ProductCard
                    key={p.name}
                    onClick={() => navigate(`/product/${encodeURIComponent(p.name)}`, { state: p })}
                >
                    <ProductName>{p.name}</ProductName>
                    <CardSub>{p.eligible_note}</CardSub>
                </ProductCard>
            ))}

            {/* AI 리포트 */}
            <ReportBox>
                <p>{summary_report}</p>
            </ReportBox>

        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: 680px;
    margin: 0 auto;
    padding: 2rem;
`;

/* ── 로딩 상태 ── */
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
    margin-bottom: 16px;

    @keyframes spin {
        to { transform: rotate(360deg); }
    }
`;

const LoadingText = styled.p`
    font-size: 14px;
    color: var(--text);
`;

/* ── 에러 상태 ── */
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

/* ── 이하 기존 성공 상태 스타일 ── */
const SummaryBar = styled.div`
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 1.5rem;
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

const CardSub = styled.p`
    font-size: 13px;
    color: var(--text);
    line-height: 1.6;
`;

const VolatilityRow = styled.div`
    display: flex;
    align-items: baseline;
    gap: 8px;
    margin-bottom: 10px;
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
    font-weight: 500;
    padding: 4px 10px;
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

const StrategyBadge = styled.div`
    display: inline-block;
    font-size: 13px;
    font-weight: 500;
    padding: 8px 14px;
    background: var(--accent);
    color: var(--accent-text);
    border-radius: var(--radius-button);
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

const ProductName = styled.p`
    font-weight: 500;
    font-size: 14px;
    color: var(--text-h);
    margin-bottom: 4px;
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