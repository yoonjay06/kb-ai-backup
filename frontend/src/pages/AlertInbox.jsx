import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import {
    deleteTradeAlert,
    fetchManagedTrades,
    fetchTradeAlerts,
    getStoredAuth,
    markTradeAlertRead,
    markTradeAlertUnread,
} from '../services/api';

const ALERT_TYPE_LABELS = {
    LOSS_LIMIT: '손실한도 초과',
    WARNING_RATE: '주의환율 진입',
};

const TRADE_TYPE_LABELS = {
    export: '수출',
    import: '수입',
};

const COUNTRY_LABELS = {
    US: '미국',
    CN: '중국',
    JP: '일본',
};

function formatDateTime(value) {
    if (!value) return '-';
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return value;
    return new Intl.DateTimeFormat('ko-KR', {
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
    }).format(date);
}

function toDashboardState(trade) {
    return {
        managedTradeId: trade.tradeId ?? trade.id,
        trade_type: trade.tradeType,
        country: trade.country,
        currency: trade.currency,
        trade_amount: trade.tradeAmount,
        settlement_date: trade.settlementDate,
        target_rate: trade.targetRate,
        warning_rate: trade.warningRate,
        loss_limit_krw: trade.lossLimitKrw,
        alert_enabled: trade.alertEnabled ?? true,
        has_contract: trade.hasContract ?? true,
        has_letter_of_credit: trade.hasLetterOfCredit ?? false,
        settlement_date_confirmed: trade.settlementDateConfirmed ?? true,
        sme: trade.sme ?? true,
        payment_method_confirmed: trade.paymentMethodConfirmed ?? true,
        repeat_trade: trade.repeatTrade ?? false,
        buyer_credit_stable: trade.buyerCreditStable ?? true,
        collateral_available: trade.collateralAvailable ?? false,
    };
}

export default function AlertInbox() {
    const navigate = useNavigate();
    const [auth] = useState(() => getStoredAuth());
    const [alerts, setAlerts] = useState([]);
    const [trades, setTrades] = useState([]);
    const [status, setStatus] = useState('loading');

    const unreadCount = useMemo(() => alerts.filter((alert) => !alert.read).length, [alerts]);
    const tradeMap = useMemo(
        () => new Map(trades.map((trade) => [trade.tradeId ?? trade.id, trade])),
        [trades]
    );

    const loadAlerts = () => {
        setStatus('loading');
        Promise.all([fetchTradeAlerts(), fetchManagedTrades()])
            .then(([alertResult, tradeResult]) => {
                setAlerts(alertResult);
                setTrades(tradeResult);
                setStatus('success');
            })
            .catch(() => setStatus('error'));
    };

    useEffect(() => {
        if (!auth) {
            navigate('/login', { replace: true, state: { from: '/alerts' } });
            return;
        }
        loadAlerts();
    }, [auth, navigate]);

    if (!auth) {
        return null;
    }

    const toggleRead = async (event, alert) => {
        event.stopPropagation();
        const updated = alert.read ? await markTradeAlertUnread(alert.id) : await markTradeAlertRead(alert.id);
        setAlerts((current) => current.map((item) => (item.id === updated.id ? updated : item)));
    };

    const removeAlert = async (event, alertId) => {
        event.stopPropagation();
        await deleteTradeAlert(alertId);
        setAlerts((current) => current.filter((alert) => alert.id !== alertId));
    };

    const tradeSummary = (alert) => {
        const trade = tradeMap.get(alert.tradeId);
        if (!trade) {
            return '삭제되었거나 확인할 수 없는 거래';
        }

        const country = COUNTRY_LABELS[trade.country] ?? trade.country;
        const tradeType = TRADE_TYPE_LABELS[trade.tradeType] ?? trade.tradeType;
        return `${country} ${tradeType} · ${trade.currency} ${Number(trade.tradeAmount).toLocaleString()} · 결제 ${trade.settlementDate}`;
    };

    const openTrade = (alert) => {
        const trade = tradeMap.get(alert.tradeId);
        if (!trade) {
            navigate('/trades');
            return;
        }
        navigate('/dashboard', { state: toDashboardState(trade) });
    };

    return (
        <Wrapper>
            <HeaderRow>
                <div>
                    <Title>알림함</Title>
                    <SubTitle>환율 기준에 걸린 거래 알림을 확인하고 정리합니다.</SubTitle>
                </div>
                <UnreadBadge>읽지 않음 {unreadCount}</UnreadBadge>
            </HeaderRow>

            {status === 'loading' && <MutedText>알림을 불러오는 중입니다.</MutedText>}
            {status === 'error' && <MutedText>알림을 불러오지 못했습니다.</MutedText>}
            {status === 'success' && alerts.length === 0 && (
                <EmptyBox>
                    <strong>아직 알림이 없습니다.</strong>
                    <span>주의환율이나 손실한도에 걸리면 여기에 표시됩니다.</span>
                </EmptyBox>
            )}

            <AlertList>
                {alerts.map((alert) => (
                    <AlertCard key={alert.id} $read={alert.read} onClick={() => openTrade(alert)}>
                        <AlertBody>
                            <AlertTop>
                                <StatusPill $read={alert.read}>{alert.read ? '읽음' : '읽지 않음'}</StatusPill>
                                <AlertTime>{formatDateTime(alert.createdAt)}</AlertTime>
                            </AlertTop>
                            <AlertMessage>{alert.message}</AlertMessage>
                            <AlertMeta>
                                <span>{tradeSummary(alert)}</span>
                                <AlertType>{ALERT_TYPE_LABELS[alert.alertType] ?? alert.alertType}</AlertType>
                            </AlertMeta>
                        </AlertBody>
                        <ActionGroup>
                            <SmallButton type="button" onClick={(event) => toggleRead(event, alert)}>
                                {alert.read ? '읽지 않음' : '읽음'}
                            </SmallButton>
                            <DangerButton type="button" onClick={(event) => removeAlert(event, alert.id)}>
                                삭제
                            </DangerButton>
                        </ActionGroup>
                    </AlertCard>
                ))}
            </AlertList>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: var(--page-padding);
`;

const HeaderRow = styled.div`
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 1rem;
    margin-bottom: 1.2rem;
`;

const Title = styled.h1`
    font-size: clamp(26px, 5vw, 32px);
    line-height: 1.2;
    color: var(--text-h);
`;

const SubTitle = styled.p`
    margin-top: 6px;
    color: var(--text);
    font-size: 13px;
`;

const UnreadBadge = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    min-width: 86px;
    height: 30px;
    box-sizing: border-box;
    border-radius: 999px;
    padding: 0 10px;
    background: var(--warning-bg);
    color: var(--warning-text);
    font-size: 12px;
    font-weight: 700;
`;

const MutedText = styled.p`
    font-size: 13px;
    color: var(--text);
`;

const EmptyBox = styled.div`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 1rem;
    color: var(--text);
    background: var(--bg-surface);

    strong,
    span {
        display: block;
    }

    strong {
        color: var(--text-h);
        margin-bottom: 4px;
    }
`;

const AlertList = styled.div`
    display: grid;
    gap: 0.7rem;
`;

const AlertCard = styled.article`
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    align-items: center;
    gap: 1rem;
    border: 1px solid var(--border);
    border-left: 4px solid ${(props) => (props.$read ? 'var(--border)' : 'var(--warning-text)')};
    border-radius: var(--radius-card);
    padding: 0.9rem;
    background: ${(props) => (props.$read ? 'var(--bg)' : 'var(--bg-surface)')};
    cursor: pointer;
    transition: border-color 0.15s, box-shadow 0.15s;

    &:hover {
        border-color: var(--accent);
        box-shadow: 0 8px 22px rgba(15, 23, 42, 0.06);
    }

    @media (max-width: 640px) {
        grid-template-columns: 1fr;
    }
`;

const AlertBody = styled.div`
    min-width: 0;
`;

const AlertTop = styled.div`
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 7px;
`;

const StatusPill = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 76px;
    height: 28px;
    box-sizing: border-box;
    border-radius: 999px;
    padding: 0 10px;
    background: ${(props) => (props.$read ? 'var(--bg-surface)' : 'var(--warning-bg)')};
    color: ${(props) => (props.$read ? 'var(--text)' : 'var(--warning-text)')};
    font-family: inherit;
    font-size: 11px;
    font-weight: 700;
    line-height: 1;
    white-space: nowrap;
`;

const AlertTime = styled.span`
    color: var(--text);
    font-size: 12px;
`;

const AlertMessage = styled.p`
    color: var(--text-h);
    font-size: 14px;
    line-height: 1.55;
`;

const AlertMeta = styled.p`
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 6px;
    margin-top: 5px;
    color: var(--text);
    font-size: 12px;
`;

const AlertType = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 22px;
    border-radius: 999px;
    padding: 0 8px;
    background: var(--bg-surface);
    color: var(--text-h);
    font-size: 11px;
    font-weight: 700;
`;

const ActionGroup = styled.div`
    display: flex;
    align-items: center;
    gap: 6px;
    flex-wrap: wrap;
    justify-content: flex-end;
`;

const SmallButton = styled.button`
    appearance: none;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 74px;
    height: 28px;
    box-sizing: border-box;
    border: 1px solid var(--border);
    border-radius: 999px;
    background: var(--bg);
    color: var(--text-h);
    font-family: inherit;
    font-size: 12px;
    font-weight: 700;
    line-height: 1;
    padding: 0 9px;
    cursor: pointer;
    white-space: nowrap;
`;

const DangerButton = styled(SmallButton)`
    color: var(--danger-text);
`;
