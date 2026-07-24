// src/pages/InputForm.jsx
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { createManagedTrade, fetchManagedTradeStatuses } from '../services/api';

const INITIAL_FORM = {
    country: 'US',
    currency: 'USD',
    trade_amount: '',
    settlement_date: '',
    trade_type: 'export',
    target_rate: '',
    warning_rate: '',
    loss_limit_krw: '',
};

function validate(formData) {
    const errors = {};

    // 거래금액: 필수, 숫자, 0 초과
    if (formData.trade_amount === '') {
        errors.trade_amount = '거래금액을 입력해주세요';
    } else if (Number(formData.trade_amount) <= 0) {
        errors.trade_amount = '거래금액은 0보다 커야 해요';
    } else if (Number(formData.trade_amount) > 100_000_000_000) {
        errors.trade_amount = '거래금액이 너무 커요, 다시 확인해주세요';
    }

    // 결제예정일: 필수, 오늘 이후
    if (!formData.settlement_date) {
        errors.settlement_date = '결제예정일을 선택해주세요';
    } else {
        const today = new Date();
        today.setHours(0, 0, 0, 0);
        const selected = new Date(formData.settlement_date);
        if (selected < today) {
            errors.settlement_date = '결제예정일은 오늘 이후여야 해요';
        }
    }

    return errors;
}

export default function InputForm() {
    const navigate = useNavigate();
    const [formData, setFormData] = useState(INITIAL_FORM);
    const [errors, setErrors] = useState({});
    const [touched, setTouched] = useState({});
    const [trades, setTrades] = useState([]);
    const [tradeStatus, setTradeStatus] = useState('idle');
    const [submitStatus, setSubmitStatus] = useState('idle');

    const loadTrades = () => {
        setTradeStatus('loading');
        fetchManagedTradeStatuses()
            .then((result) => {
                setTrades(result);
                setTradeStatus('success');
            })
            .catch(() => {
                setTradeStatus('error');
            });
    };

    useEffect(() => {
        loadTrades();
    }, []);

    const handleChange = (e) => {
        const { name, value } = e.target;
        const nextFormData = { ...formData, [name]: value };
        setFormData(nextFormData);

        // 이미 한 번 건드린 필드는 입력할 때마다 바로 재검증 (실시간 피드백)
        if (touched[name]) {
            setErrors(validate(nextFormData));
        }
    };

    const handleBlur = (e) => {
        const { name } = e.target;
        setTouched((prev) => ({ ...prev, [name]: true }));
        setErrors(validate(formData));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        const validationErrors = validate(formData);
        setErrors(validationErrors);
        setTouched({
            trade_amount: true,
            settlement_date: true,
        });

        if (Object.keys(validationErrors).length > 0) {
            return; // 에러 있으면 제출 막음
        }

        setSubmitStatus('loading');
        try {
            await createManagedTrade(formData);
            navigate('/dashboard', { state: formData });
        } catch (err) {
            setErrors((prev) => ({ ...prev, submit: err.message }));
            setSubmitStatus('error');
        }
    };

    return (
        <Wrapper>
            <Title>내 무역 환리스크 현황</Title>
            <MonitorPanel>
                <PanelHeader>
                    <PanelTitle>관리 중인 거래</PanelTitle>
                    <RefreshButton type="button" onClick={loadTrades}>새로고침</RefreshButton>
                </PanelHeader>
                {tradeStatus === 'loading' && <MutedText>거래 현황을 불러오는 중입니다.</MutedText>}
                {tradeStatus === 'error' && <MutedText>거래 현황을 불러오지 못했습니다.</MutedText>}
                {tradeStatus === 'success' && trades.length === 0 && (
                    <MutedText>아직 등록된 거래가 없습니다. 아래에서 첫 거래를 등록하세요.</MutedText>
                )}
                {trades.slice(0, 3).map((trade) => (
                    <TradeCard key={trade.tradeId} $status={trade.status}>
                        <TradeTop>
                            <strong>{trade.country} {trade.tradeType === 'export' ? '수출' : '수입'}</strong>
                            <StatusBadge $status={trade.status}>{trade.statusLabel}</StatusBadge>
                        </TradeTop>
                        <TradeMeta>
                            {trade.currency} {Number(trade.tradeAmount).toLocaleString()} · 결제 {trade.settlementDate}
                        </TradeMeta>
                        <TradeMessage>{trade.message}</TradeMessage>
                        <ActionList>
                            {trade.todayActions.slice(0, 2).map((action) => (
                                <li key={action}>{action}</li>
                            ))}
                        </ActionList>
                    </TradeCard>
                ))}
            </MonitorPanel>

            <Title>수출입 거래 등록</Title>
            <form onSubmit={handleSubmit} noValidate>
                <Field>
                    <Label>거래유형</Label>
                    <Select name="trade_type" value={formData.trade_type} onChange={handleChange}>
                        <option value="export">수출</option>
                        <option value="import">수입</option>
                    </Select>
                </Field>

                <Field>
                    <Label>거래국가</Label>
                    <Select name="country" value={formData.country} onChange={handleChange}>
                        <option value="US">미국</option>
                        <option value="CN">중국</option>
                        <option value="JP">일본</option>
                    </Select>
                </Field>

                <Field>
                    <Label>결제통화</Label>
                    <Select name="currency" value={formData.currency} onChange={handleChange}>
                        <option value="USD">USD</option>
                        <option value="CNY">CNY</option>
                        <option value="JPY">JPY</option>
                    </Select>
                </Field>

                <Field>
                    <Label>거래금액</Label>
                    <Input
                        type="number"
                        name="trade_amount"
                        value={formData.trade_amount}
                        onChange={handleChange}
                        onBlur={handleBlur}
                        placeholder="예: 100000"
                        $hasError={!!errors.trade_amount}
                    />
                    {errors.trade_amount && <ErrorText>{errors.trade_amount}</ErrorText>}
                </Field>

                <Field>
                    <Label>결제예정일</Label>
                    <Input
                        type="date"
                        name="settlement_date"
                        value={formData.settlement_date}
                        onChange={handleChange}
                        onBlur={handleBlur}
                        $hasError={!!errors.settlement_date}
                    />
                    {errors.settlement_date && <ErrorText>{errors.settlement_date}</ErrorText>}
                </Field>

                <Field>
                    <Label>목표환율</Label>
                    <Input
                        type="number"
                        name="target_rate"
                        value={formData.target_rate}
                        onChange={handleChange}
                        placeholder="예: 1480"
                    />
                </Field>

                <Field>
                    <Label>주의환율</Label>
                    <Input
                        type="number"
                        name="warning_rate"
                        value={formData.warning_rate}
                        onChange={handleChange}
                        placeholder="예: 수출 1450 / 수입 1510"
                    />
                </Field>

                <Field>
                    <Label>손실한도</Label>
                    <Input
                        type="number"
                        name="loss_limit_krw"
                        value={formData.loss_limit_krw}
                        onChange={handleChange}
                        placeholder="예: 3000000"
                    />
                </Field>

                {errors.submit && <ErrorText>{errors.submit}</ErrorText>}
                <SubmitButton type="submit" disabled={submitStatus === 'loading'}>
                    {submitStatus === 'loading' ? '거래 등록 및 분석 중...' : '거래 등록하고 분석하기'}
                </SubmitButton>
            </form>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: 480px;
    margin: 0 auto;
    padding: 2rem;
`;

const Title = styled.h1`
    font-size: 22px;
    margin-bottom: 1.5rem;
`;

const MonitorPanel = styled.section`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 1rem;
    margin-bottom: 2rem;
    background: var(--bg-surface);
`;

const PanelHeader = styled.div`
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 0.75rem;
`;

const PanelTitle = styled.h2`
    font-size: 15px;
`;

const RefreshButton = styled.button`
    border: 1px solid var(--border);
    border-radius: var(--radius-button);
    background: var(--bg);
    color: var(--text-h);
    padding: 6px 10px;
    cursor: pointer;
`;

const MutedText = styled.p`
    font-size: 13px;
    color: var(--text);
`;

const STATUS_COLORS = {
    stable: { bg: 'var(--success-bg)', text: 'var(--success-text)' },
    caution: { bg: 'var(--warning-bg)', text: 'var(--warning-text)' },
    risk: { bg: 'var(--danger-bg)', text: 'var(--danger-text)' },
};

const TradeCard = styled.article`
    border: 1px solid var(--border);
    border-left: 4px solid ${(props) => STATUS_COLORS[props.$status]?.text ?? 'var(--border)'};
    border-radius: var(--radius-card);
    padding: 0.9rem;
    margin-top: 0.75rem;
    background: var(--bg);
`;

const TradeTop = styled.div`
    display: flex;
    justify-content: space-between;
    gap: 0.75rem;
    color: var(--text-h);
    font-size: 14px;
`;

const StatusBadge = styled.span`
    font-size: 12px;
    padding: 3px 9px;
    border-radius: 999px;
    background: ${(props) => STATUS_COLORS[props.$status]?.bg ?? 'var(--bg-surface)'};
    color: ${(props) => STATUS_COLORS[props.$status]?.text ?? 'var(--text)'};
`;

const TradeMeta = styled.p`
    margin-top: 4px;
    color: var(--text);
    font-size: 12px;
`;

const TradeMessage = styled.p`
    margin-top: 8px;
    font-size: 13px;
    color: var(--text-h);
`;

const ActionList = styled.ul`
    margin: 8px 0 0;
    padding-left: 1.1rem;
    color: var(--text);
    font-size: 12px;
    line-height: 1.5;
`;

const Field = styled.div`
    margin-bottom: 1.1rem;
    text-align: left;
`;

const Label = styled.label`
    display: block;
    font-size: 13px;
    font-weight: 500;
    color: var(--text-h);
    margin-bottom: 6px;
`;

const inputStyle = `
    width: 100%;
    font-size: 14px;
    padding: 10px 12px;
    border-radius: var(--radius-button);
    background: var(--bg);
    color: var(--text-h);
    outline: none;
`;

const Select = styled.select`
    ${inputStyle}
    border: 1px solid var(--border);

    &:focus {
        border-color: var(--accent);
    }
`;

const Input = styled.input`
    ${inputStyle}
    border: 1px solid ${(props) => (props.$hasError ? 'var(--danger-text)' : 'var(--border)')};

    &:focus {
        border-color: ${(props) => (props.$hasError ? 'var(--danger-text)' : 'var(--accent)')};
    }
`;

const ErrorText = styled.p`
    font-size: 12px;
    color: var(--danger-text);
    margin-top: 6px;
`;

const SubmitButton = styled.button`
    width: 100%;
    font-size: 15px;
    font-weight: 600;
    color: var(--accent-text);
    background: var(--accent);
    border: none;
    border-radius: var(--radius-button);
    padding: 14px 0;
    margin-top: 0.5rem;
    cursor: pointer;

    &:hover {
        opacity: 0.9;
    }
`;
