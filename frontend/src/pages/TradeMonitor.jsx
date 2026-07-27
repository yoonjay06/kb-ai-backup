// src/pages/TradeMonitor.jsx
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import {
    deleteManagedTrade,
    fetchManagedTradeStatuses,
    getStoredAuth,
    refreshManagedTradeStatuses,
} from '../services/api';

function formatKrw(value) {
    return `${Math.abs(Number(value ?? 0)).toLocaleString()}원`;
}

function signedKrw(value) {
    const amount = Number(value ?? 0);
    if (amount === 0) return '변화 없음';
    return `${amount > 0 ? '+' : '-'}${formatKrw(amount)}`;
}

function formatTargetGap(value) {
    if (value === null || value === undefined) {
        return '미설정';
    }
    const gap = Number(value);
    if (gap === 0) {
        return '0%';
    }
    return `${gap > 0 ? '+' : ''}${gap}%`;
}

function toDashboardState(trade) {
    return {
        managedTradeId: trade.tradeId,
        trade_type: trade.tradeType,
        country: trade.country,
        currency: trade.currency,
        trade_amount: trade.tradeAmount,
        settlement_date: trade.settlementDate,
        has_contract: true,
        has_letter_of_credit: false,
        settlement_date_confirmed: true,
        sme: true,
    };
}

export default function TradeMonitor() {
    const navigate = useNavigate();
    const [trades, setTrades] = useState([]);
    const [status, setStatus] = useState('idle');
    const [auth] = useState(() => getStoredAuth());

    const loadTrades = () => {
        setStatus('loading');
        fetchManagedTradeStatuses()
            .then((tradeStatuses) => {
                setTrades(tradeStatuses);
                setStatus('success');
            })
            .catch(() => {
                setStatus('error');
            });
    };

    useEffect(() => {
        if (!auth) {
            navigate('/login', { replace: true, state: { from: '/trades' } });
            return;
        }
        loadTrades();
    }, [auth, navigate]);

    if (!auth) {
        return null;
    }

    const openAnalysis = (trade) => {
        navigate('/dashboard', { state: toDashboardState(trade) });
    };

    const handleRefreshStatuses = async () => {
        setStatus('loading');
        try {
            await refreshManagedTradeStatuses();
            loadTrades();
        } catch {
            setStatus('error');
        }
    };

    const handleDelete = async (event, trade) => {
        event.stopPropagation();
        if (!window.confirm('\uC774 \uAC70\uB798\uB97C \uC0AD\uC81C\uD560\uAE4C\uC694?')) {
            return;
        }

        try {
            await deleteManagedTrade(trade.tradeId);
            setTrades((current) => current.filter((item) => item.tradeId !== trade.tradeId));
        } catch {
            window.alert('\uAC70\uB798 \uC0AD\uC81C\uC5D0 \uC2E4\uD328\uD588\uC2B5\uB2C8\uB2E4.');
        }
    };

    return (
        <Wrapper>
            <HeaderRow>
                <div>
                    <Title>내 거래 환율 모니터</Title>
                    <SubTitle>등록한 거래의 환율 상태를 확인하고 다시 분석할 수 있습니다.</SubTitle>
                </div>
                <ButtonGroup>
                    <OutlineButton type="button" onClick={handleRefreshStatuses}>상태 갱신</OutlineButton>
                    <PrimaryButton type="button" onClick={() => navigate('/new')}>거래 등록</PrimaryButton>
                </ButtonGroup>
            </HeaderRow>

            {status === 'loading' && <MutedText>거래 현황을 불러오는 중입니다.</MutedText>}
            {status === 'error' && <MutedText>거래 현황을 불러오지 못했습니다.</MutedText>}
            {status === 'success' && trades.length === 0 && (
                <EmptyBox>
                    <strong>아직 등록된 거래가 없습니다.</strong>
                    <span>홈에서 첫 거래를 등록하면 이곳에서 계속 관리할 수 있습니다.</span>
                </EmptyBox>
            )}

            <TradeList>
                {trades.map((trade) => (
                    <TradeCard key={trade.tradeId} $status={trade.status} onClick={() => openAnalysis(trade)}>
                        <TradeSummary>
                            <TradeMain>
                                <strong>{trade.country} {trade.tradeType === 'export' ? '수출' : '수입'} · {trade.currency} {Number(trade.tradeAmount).toLocaleString()}</strong>
                                <TradeMeta>결제 {trade.settlementDate} · 현재 {Number(trade.currentRate).toLocaleString()}원 · 변화 {signedKrw(trade.changeFromPreviousKrw)}</TradeMeta>
                            </TradeMain>
                            <CardActions>
                                <StatusBadge $status={trade.status}>{trade.statusLabel}</StatusBadge>
                                <DeleteButton type="button" onClick={(event) => handleDelete(event, trade)}>{'\uC0AD\uC81C'}</DeleteButton>
                            </CardActions>
                        </TradeSummary>
                        <QuickGrid>
                            <Metric><span>예상 원화금액</span><strong>{formatKrw(trade.expectedKrwAmount)}</strong></Metric>
                            <Metric><span>예상 손실</span><strong>{formatKrw(trade.estimatedLossKrw)}</strong></Metric>
                            <Metric><span>목표환율 대비</span><strong>{formatTargetGap(trade.targetGapPct)}</strong></Metric>
                        </QuickGrid>
                    </TradeCard>
                ))}
            </TradeList>
        </Wrapper>
    );
}

const STATUS_COLORS = { stable: { bg: 'var(--success-bg)', text: 'var(--success-text)' }, caution: { bg: 'var(--warning-bg)', text: 'var(--warning-text)' }, risk: { bg: 'var(--danger-bg)', text: 'var(--danger-text)' } };

const Wrapper = styled.div`max-width: var(--page-max-width); margin: 0 auto; padding: var(--page-padding);`;
const HeaderRow = styled.div`display: flex; justify-content: space-between; gap: 1rem; align-items: flex-start; margin-bottom: 1.2rem; @media (max-width: 560px) { flex-direction: column; }`;
const Title = styled.h1`font-size: clamp(26px, 5vw, 32px); line-height: 1.2; color: var(--text-h);`;
const SubTitle = styled.p`margin-top: 6px; color: var(--text); font-size: 13px;`;
const ButtonGroup = styled.div`display: flex; gap: 8px; flex-shrink: 0;`;
const OutlineButton = styled.button`border: 1px solid var(--border); border-radius: var(--radius-button); background: var(--bg); color: var(--text-h); padding: 8px 11px; cursor: pointer;`;
const PrimaryButton = styled(OutlineButton)`border-color: var(--accent); background: var(--accent); color: white;`;
const MutedText = styled.p`font-size: 13px; color: var(--text);`;
const EmptyBox = styled.div`border: 1px solid var(--border); border-radius: var(--radius-card); padding: 1rem; color: var(--text); background: var(--bg-surface); strong, span { display: block; } strong { color: var(--text-h); margin-bottom: 4px; }`;
const TradeList = styled.div`display: grid; gap: 0.6rem;`;
const TradeCard = styled.div`width: 100%; text-align: left; border: 1px solid var(--border); border-left: 4px solid ${(props) => STATUS_COLORS[props.$status]?.text ?? 'var(--border)'}; border-radius: var(--radius-card); padding: 0.75rem; background: var(--bg); cursor: pointer; &:hover { border-color: ${(props) => STATUS_COLORS[props.$status]?.text ?? 'var(--accent)'}; }`;
const TradeSummary = styled.div`display: flex; align-items: flex-start; justify-content: space-between; gap: 0.75rem;`;
const TradeMain = styled.div`min-width: 0; strong { display: block; color: var(--text-h); font-size: 14px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }`;
const TradeMeta = styled.p`margin-top: 4px; color: var(--text); font-size: 12px;`;
const CardActions = styled.div`display: flex; align-items: center; gap: 6px; flex-shrink: 0;`;
const StatusBadge = styled.span`display: inline-flex; align-items: center; justify-content: center; min-width: 54px; height: 28px; box-sizing: border-box; font-family: inherit; font-size: 12px; font-weight: 700; line-height: 1; padding: 0 10px; border-radius: 999px; background: ${(props) => STATUS_COLORS[props.$status]?.bg ?? 'var(--bg-surface)'}; color: ${(props) => STATUS_COLORS[props.$status]?.text ?? 'var(--text)'}; white-space: nowrap; vertical-align: middle;`;
const DeleteButton = styled.button`appearance: none; display: inline-flex; align-items: center; justify-content: center; min-width: 54px; height: 28px; box-sizing: border-box; border: 1px solid var(--border); border-radius: 999px; background: var(--bg); color: var(--text); font-family: inherit; font-size: 12px; font-weight: 700; line-height: 1; padding: 0 10px; cursor: pointer; white-space: nowrap; vertical-align: middle; &:hover { border-color: var(--danger-text); color: var(--danger-text); }`;
const QuickGrid = styled.div`display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; margin-top: 8px; @media (max-width: 560px) { grid-template-columns: 1fr; }`;
const Metric = styled.div`border: 1px solid var(--border); border-radius: var(--radius-button); padding: 7px 8px; span { display: block; color: var(--text); font-size: 11px; } strong { display: block; margin-top: 2px; color: var(--text-h); font-size: 12px; }`;
