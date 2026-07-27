import { useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import {
    deleteTradeAlert,
    fetchTradeAlerts,
    getStoredAuth,
    markTradeAlertRead,
    markTradeAlertUnread,
} from '../services/api';

function formatDateTime(value) {
    if (!value) return '-';
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return value;
    return new Intl.DateTimeFormat('ko-KR', {
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
    }).format(date);
}

export default function AlertInbox() {
    const navigate = useNavigate();
    const [auth] = useState(() => getStoredAuth());
    const [alerts, setAlerts] = useState([]);
    const [status, setStatus] = useState('loading');

    const unreadCount = useMemo(() => alerts.filter((alert) => !alert.read).length, [alerts]);

    const loadAlerts = () => {
        setStatus('loading');
        fetchTradeAlerts()
            .then((result) => {
                setAlerts(result);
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

    const toggleRead = async (alert) => {
        const updated = alert.read ? await markTradeAlertUnread(alert.id) : await markTradeAlertRead(alert.id);
        setAlerts((current) => current.map((item) => (item.id === updated.id ? updated : item)));
    };

    const removeAlert = async (alertId) => {
        await deleteTradeAlert(alertId);
        setAlerts((current) => current.filter((alert) => alert.id !== alertId));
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
                    <AlertCard key={alert.id} $read={alert.read}>
                        <AlertBody>
                            <AlertTop>
                                <StatusPill $read={alert.read}>{alert.read ? '읽음' : '읽지 않음'}</StatusPill>
                                <AlertTime>{formatDateTime(alert.createdAt)}</AlertTime>
                            </AlertTop>
                            <AlertMessage>{alert.message}</AlertMessage>
                            <AlertMeta>거래 #{alert.tradeId} · {alert.alertType}</AlertMeta>
                        </AlertBody>
                        <ActionGroup>
                            <SmallButton type="button" onClick={() => navigate('/trades')}>
                                거래 보기
                            </SmallButton>
                            <SmallButton type="button" onClick={() => toggleRead(alert)}>
                                {alert.read ? '읽지 않음' : '읽음'}
                            </SmallButton>
                            <DangerButton type="button" onClick={() => removeAlert(alert.id)}>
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
    flex-shrink: 0;
    border-radius: 999px;
    padding: 6px 10px;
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
    gap: 1rem;
    border: 1px solid var(--border);
    border-left: 4px solid ${(props) => (props.$read ? 'var(--border)' : 'var(--warning-text)')};
    border-radius: var(--radius-card);
    padding: 0.9rem;
    background: ${(props) => (props.$read ? 'var(--bg)' : 'var(--bg-surface)')};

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
    gap: 8px;
    margin-bottom: 7px;
`;

const StatusPill = styled.span`
    border-radius: 999px;
    padding: 3px 8px;
    background: ${(props) => (props.$read ? 'var(--bg-surface)' : 'var(--warning-bg)')};
    color: ${(props) => (props.$read ? 'var(--text)' : 'var(--warning-text)')};
    font-size: 11px;
    font-weight: 700;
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
    margin-top: 5px;
    color: var(--text);
    font-size: 12px;
`;

const ActionGroup = styled.div`
    display: flex;
    align-items: flex-start;
    gap: 6px;
    flex-wrap: wrap;
    justify-content: flex-end;
`;

const SmallButton = styled.button`
    border: 1px solid var(--border);
    border-radius: 999px;
    background: var(--bg);
    color: var(--text-h);
    font-size: 12px;
    padding: 5px 9px;
    cursor: pointer;
`;

const DangerButton = styled(SmallButton)`
    color: var(--danger-text);
`;
