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
    has_contract: true,
    has_letter_of_credit: false,
    settlement_date_confirmed: true,
    sme: true,
};

const CURRENCY_META = {
    USD: {
        country: 'US',
        amountUnit: '달러',
        amountCode: 'USD',
        amountPlaceholder: '예: 100000',
        targetRatePlaceholder: '예: 1480',
        warningRatePlaceholder: '예: 수출 1450 / 수입 1510',
        rateHelp: '1 USD당 원화 환율을 입력합니다.',
    },
    CNY: {
        country: 'CN',
        amountUnit: '위안',
        amountCode: 'CNY',
        amountPlaceholder: '예: 500000',
        targetRatePlaceholder: '예: 205',
        warningRatePlaceholder: '예: 수출 198 / 수입 212',
        rateHelp: '1 CNY당 원화 환율을 입력합니다.',
    },
    JPY: {
        country: 'JP',
        amountUnit: '엔',
        amountCode: 'JPY',
        amountPlaceholder: '예: 8000000',
        targetRatePlaceholder: '예: 9.8',
        warningRatePlaceholder: '예: 수출 9.5 / 수입 10.1',
        rateHelp: '1 JPY당 원화 환율을 입력합니다.',
    },
};

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;

function getTodayDateString() {
    const today = new Date();
    const year = today.getFullYear();
    const month = String(today.getMonth() + 1).padStart(2, '0');
    const day = String(today.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
}

function formatDateInput(value) {
    const digits = value.replace(/\D/g, '').slice(0, 8);

    if (digits.length <= 4) return digits;
    if (digits.length <= 6) return `${digits.slice(0, 4)}-${digits.slice(4)}`;
    return `${digits.slice(0, 4)}-${digits.slice(4, 6)}-${digits.slice(6)}`;
}

function isValidDateString(value) {
    if (!DATE_PATTERN.test(value)) return false;

    const [year, month, day] = value.split('-').map(Number);
    if (year < 1000 || month < 1 || month > 12 || day < 1 || day > 31) return false;

    const lastDay = new Date(year, month, 0).getDate();
    return day <= lastDay;
}
function validate(formData) {
    const errors = {};

    if (formData.trade_amount === '') {
        errors.trade_amount = '거래금액을 입력해주세요.';
    } else if (Number(formData.trade_amount) <= 0) {
        errors.trade_amount = '거래금액은 0보다 커야 합니다.';
    } else if (Number(formData.trade_amount) > 100_000_000_000) {
        errors.trade_amount = '거래금액이 너무 큽니다. 다시 확인해주세요.';
    }

    if (!formData.settlement_date) {
        errors.settlement_date = '결제 예정일을 입력해주세요.';
    } else if (!isValidDateString(formData.settlement_date)) {
        errors.settlement_date = '결제 예정일은 YYYY-MM-DD 형식의 실제 날짜여야 합니다.';
    } else if (formData.settlement_date < getTodayDateString()) {
        errors.settlement_date = '결제 예정일은 오늘 이후여야 합니다.';
    }

    return errors;
}

function formatKrw(value) {
    return `${Math.abs(Number(value ?? 0)).toLocaleString()}원`;
}

function signedKrw(value) {
    const amount = Number(value ?? 0);
    if (amount === 0) return '변화 없음';
    return `${amount > 0 ? '+' : '-'}${formatKrw(amount)}`;
}

export default function InputForm() {
    const navigate = useNavigate();
    const [formData, setFormData] = useState(INITIAL_FORM);
    const [errors, setErrors] = useState({});
    const [touched, setTouched] = useState({});
    const [trades, setTrades] = useState([]);
    const [tradeStatus, setTradeStatus] = useState('idle');
    const [submitStatus, setSubmitStatus] = useState('idle');

    const currencyMeta = CURRENCY_META[formData.currency] ?? CURRENCY_META.USD;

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
        const { name, value, type, checked } = e.target;
        let nextValue = type === 'checkbox' ? checked : value;

        if (name === 'settlement_date') {
            nextValue = formatDateInput(value);

            if (nextValue.length === 10 && !isValidDateString(nextValue)) {
                return;
            }
        }

        const nextFormData = { ...formData, [name]: nextValue };

        if (name === 'currency') {
            nextFormData.country = CURRENCY_META[value]?.country ?? formData.country;
        }

        setFormData(nextFormData);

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
        setTouched({ trade_amount: true, settlement_date: true });

        if (Object.keys(validationErrors).length > 0) {
            return;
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
            <Title>내 거래 환율 리스크 모니터</Title>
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
                {trades.map((trade) => (
                    <TradeCard key={trade.tradeId} $status={trade.status}>
                        <TradeSummary>
                            <TradeMain>
                                <strong>{trade.country} {trade.tradeType === 'export' ? '수출' : '수입'} · {trade.currency} {Number(trade.tradeAmount).toLocaleString()}</strong>
                                <TradeMeta>결제 {trade.settlementDate} · 현재 {Number(trade.currentRate).toLocaleString()}원 · 변화 {signedKrw(trade.changeFromPreviousKrw)}</TradeMeta>
                            </TradeMain>
                            <StatusBadge $status={trade.status}>{trade.statusLabel}</StatusBadge>
                        </TradeSummary>
                        <TradeDetails>
                            <summary>상세 보기</summary>
                            <DetailGrid>
                                <Metric>
                                    <span>현재 환율</span>
                                    <strong>{Number(trade.currentRate).toLocaleString()}원</strong>
                                </Metric>
                                <Metric>
                                    <span>이전 환율</span>
                                    <strong>{Number(trade.previousRate).toLocaleString()}원</strong>
                                </Metric>
                                <Metric>
                                    <span>예상 원화금액</span>
                                    <strong>{formatKrw(trade.expectedKrwAmount)}</strong>
                                </Metric>
                                <Metric>
                                    <span>이전 예상금액</span>
                                    <strong>{formatKrw(trade.previousExpectedKrwAmount)}</strong>
                                </Metric>
                                <Metric>
                                    <span>예상금액 변화</span>
                                    <strong className={Number(trade.changeFromPreviousKrw) < 0 ? 'down' : 'up'}>{signedKrw(trade.changeFromPreviousKrw)}</strong>
                                </Metric>
                                <Metric>
                                    <span>예상 손실</span>
                                    <strong>{formatKrw(trade.estimatedLossKrw)}</strong>
                                </Metric>
                            </DetailGrid>
                            <TradeMessage>{trade.message}</TradeMessage>
                            <ActionList>
                                {trade.todayActions.map((action) => (
                                    <li key={action}>{action}</li>
                                ))}
                            </ActionList>
                        </TradeDetails>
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
                        <option value="USD">USD - 미국 달러</option>
                        <option value="CNY">CNY - 중국 위안</option>
                        <option value="JPY">JPY - 일본 엔</option>
                    </Select>
                </Field>

                <Field>
                    <Label>거래금액</Label>
                    <InputWithUnit>
                        <Input
                            type="number"
                            name="trade_amount"
                            value={formData.trade_amount}
                            onChange={handleChange}
                            onBlur={handleBlur}
                            placeholder={currencyMeta.amountPlaceholder}
                            $hasError={!!errors.trade_amount}
                        />
                        <UnitBadge>{currencyMeta.amountCode} · {currencyMeta.amountUnit}</UnitBadge>
                    </InputWithUnit>
                    <FieldHint>선택한 결제통화 기준 금액입니다.</FieldHint>
                    {errors.trade_amount && <ErrorText>{errors.trade_amount}</ErrorText>}
                </Field>

                <Field>
                    <Label>결제 예정일</Label>
                    <Input
                        type="text"
                        name="settlement_date"
                        value={formData.settlement_date}
                        onChange={handleChange}
                        onBlur={handleBlur}
                        placeholder="YYYY-MM-DD"
                        inputMode="numeric"
                        maxLength={10}
                        $hasError={!!errors.settlement_date}
                    />
                    <FieldHint>결제 예정일은 오늘 이후 날짜로 입력해주세요.</FieldHint>
                    {errors.settlement_date && <ErrorText>{errors.settlement_date}</ErrorText>}
                </Field>

                <Field>
                    <Label>목표환율</Label>
                    <InputWithUnit>
                        <Input type="number" name="target_rate" value={formData.target_rate} onChange={handleChange} placeholder={currencyMeta.targetRatePlaceholder} />
                        <UnitBadge>KRW / 1 {formData.currency}</UnitBadge>
                    </InputWithUnit>
                    <FieldHint>{currencyMeta.rateHelp}</FieldHint>
                </Field>

                <Field>
                    <Label>주의환율</Label>
                    <InputWithUnit>
                        <Input type="number" name="warning_rate" value={formData.warning_rate} onChange={handleChange} placeholder={currencyMeta.warningRatePlaceholder} />
                        <UnitBadge>KRW / 1 {formData.currency}</UnitBadge>
                    </InputWithUnit>
                    <FieldHint>수출은 기준 이하, 수입은 기준 이상이면 주의 구간으로 봅니다.</FieldHint>
                </Field>

                <Field>
                    <Label>손실한도</Label>
                    <InputWithUnit>
                        <Input type="number" name="loss_limit_krw" value={formData.loss_limit_krw} onChange={handleChange} placeholder="예: 3000000" />
                        <UnitBadge>KRW · 원</UnitBadge>
                    </InputWithUnit>
                    <FieldHint>환율 변동으로 감내 가능한 최대 원화 손실액입니다.</FieldHint>
                </Field>

                <ChecklistBox>
                    <ChecklistTitle>상품 신청 조건</ChecklistTitle>
                    <CheckboxLabel>
                        <input type="checkbox" name="has_contract" checked={formData.has_contract} onChange={handleChange} />
                        계약서 보유
                    </CheckboxLabel>
                    <CheckboxLabel>
                        <input type="checkbox" name="has_letter_of_credit" checked={formData.has_letter_of_credit} onChange={handleChange} />
                        신용장 보유
                    </CheckboxLabel>
                    <CheckboxLabel>
                        <input type="checkbox" name="settlement_date_confirmed" checked={formData.settlement_date_confirmed} onChange={handleChange} />
                        결제 예정일 확정
                    </CheckboxLabel>
                    <CheckboxLabel>
                        <input type="checkbox" name="sme" checked={formData.sme} onChange={handleChange} />
                        중소기업
                    </CheckboxLabel>
                </ChecklistBox>

                {errors.submit && <ErrorText>{errors.submit}</ErrorText>}
                <SubmitButton type="submit" disabled={submitStatus === 'loading'}>
                    {submitStatus === 'loading' ? '거래 등록 및 분석 중...' : '거래 등록하고 분석하기'}
                </SubmitButton>
            </form>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: 520px;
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
    padding: 0.65rem 0.75rem;
    margin-top: 0.5rem;
    background: var(--bg);
`;

const TradeSummary = styled.div`
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 0.75rem;
`;

const TradeMain = styled.div`
    min-width: 0;

    strong {
        display: block;
        color: var(--text-h);
        font-size: 13px;
        white-space: nowrap;
        overflow: hidden;
        text-overflow: ellipsis;
    }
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

const DetailGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 8px;
    margin-top: 8px;
`;

const Metric = styled.div`
    border: 1px solid var(--border);
    border-radius: var(--radius-button);
    padding: 8px;

    span {
        display: block;
        font-size: 11px;
        color: var(--text);
    }

    strong {
        display: block;
        margin-top: 2px;
        color: var(--text-h);
        font-size: 13px;
    }

    .down {
        color: var(--danger-text);
    }

    .up {
        color: var(--success-text);
    }
`;

const TradeDetails = styled.details`
    margin-top: 6px;

    summary {
        cursor: pointer;
        color: var(--text);
        font-size: 12px;
        list-style-position: inside;
    }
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

const InputWithUnit = styled.div`
    display: grid;
    grid-template-columns: minmax(0, 1fr) auto;
    align-items: center;
    gap: 8px;
`;

const UnitBadge = styled.span`
    min-width: 92px;
    text-align: center;
    border: 1px solid var(--border);
    border-radius: var(--radius-button);
    padding: 10px 9px;
    color: var(--text-h);
    background: var(--bg-surface);
    font-size: 12px;
    white-space: nowrap;
`;

const FieldHint = styled.p`
    margin-top: 6px;
    font-size: 12px;
    color: var(--text);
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

const ChecklistBox = styled.div`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 1rem;
    margin-bottom: 1rem;
    background: var(--bg-surface);
`;

const ChecklistTitle = styled.p`
    font-size: 13px;
    font-weight: 600;
    color: var(--text-h);
    margin-bottom: 0.75rem;
`;

const CheckboxLabel = styled.label`
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 13px;
    color: var(--text-h);
    margin-bottom: 8px;

    input {
        width: 15px;
        height: 15px;
        accent-color: var(--accent);
    }

    &:last-child {
        margin-bottom: 0;
    }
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
