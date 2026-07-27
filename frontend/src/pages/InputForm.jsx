// src/pages/InputForm.jsx
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { createManagedTrade, getStoredAuth } from '../services/api';

const INITIAL_FORM = {
    country: 'US',
    currency: 'USD',
    trade_amount: '',
    settlement_date: '',
    trade_type: 'export',
    target_rate: '',
    warning_rate: '',
    loss_limit_krw: '',
    alert_enabled: true,
    has_contract: true,
    has_letter_of_credit: false,
    settlement_date_confirmed: true,
    sme: true,
    payment_method_confirmed: true,
    repeat_trade: false,
    buyer_credit_stable: true,
    collateral_available: false,
};

const CURRENCY_META = {
    USD: {
        country: 'US',
        amountUnit: '달러',
        amountCode: 'USD',
        amountPlaceholder: '예: 100,000',
        targetRatePlaceholder: '예: 1,480',
        warningRatePlaceholder: '예: 수출 1,450 / 수입 1,510',
        rateHelp: '1 USD당 원화 환율을 입력합니다.',
    },
    CNY: {
        country: 'CN',
        amountUnit: '위안',
        amountCode: 'CNY',
        amountPlaceholder: '예: 500,000',
        targetRatePlaceholder: '예: 205',
        warningRatePlaceholder: '예: 수출 198 / 수입 212',
        rateHelp: '1 CNY당 원화 환율을 입력합니다.',
    },
    JPY: {
        country: 'JP',
        amountUnit: '엔',
        amountCode: 'JPY',
        amountPlaceholder: '예: 8,000,000',
        targetRatePlaceholder: '예: 9.8',
        warningRatePlaceholder: '예: 수출 9.5 / 수입 10.1',
        rateHelp: '1 JPY당 원화 환율을 입력합니다.',
    },
};

const DATE_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const COMMA_NUMBER_FIELDS = new Set(['trade_amount', 'target_rate', 'warning_rate', 'loss_limit_krw']);
const DECIMAL_NUMBER_FIELDS = new Set(['target_rate', 'warning_rate']);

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

function normalizeNumberInput(value, allowDecimal = false) {
    const cleaned = String(value ?? '').replace(/,/g, '');
    if (allowDecimal) {
        const [integerPart, ...decimalParts] = cleaned.replace(/[^\d.]/g, '').split('.');
        const decimalPart = decimalParts.join('').slice(0, 4);
        return decimalParts.length > 0 ? `${integerPart}.${decimalPart}` : integerPart;
    }
    return cleaned.replace(/\D/g, '');
}

function formatNumberInput(value) {
    const normalized = String(value ?? '');
    if (normalized === '') return '';

    const [integerPart, decimalPart] = normalized.split('.');
    const formattedInteger = Number(integerPart || 0).toLocaleString();
    return decimalPart !== undefined ? `${formattedInteger}.${decimalPart}` : formattedInteger;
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

export default function InputForm() {
    const navigate = useNavigate();
    const [formData, setFormData] = useState(INITIAL_FORM);
    const [errors, setErrors] = useState({});
    const [touched, setTouched] = useState({});
    const [submitStatus, setSubmitStatus] = useState('idle');
    const [auth] = useState(() => getStoredAuth());

    const currencyMeta = CURRENCY_META[formData.currency] ?? CURRENCY_META.USD;

    useEffect(() => {
        if (!auth) {
            navigate('/login', { replace: true, state: { from: '/' } });
        }
    }, [auth, navigate]);

    if (!auth) {
        return null;
    }

    const handleChange = (e) => {
        const { name, value, type, checked } = e.target;
        let nextValue = type === 'checkbox' ? checked : value;

        if (COMMA_NUMBER_FIELDS.has(name)) {
            nextValue = normalizeNumberInput(value, DECIMAL_NUMBER_FIELDS.has(name));
        }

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
            const createdTrade = await createManagedTrade(formData);
            navigate('/dashboard', { state: { ...formData, managedTradeId: createdTrade.id } });
        } catch (err) {
            setErrors((prev) => ({ ...prev, submit: err.message }));
            setSubmitStatus('error');
        }
    };

    return (
        <Wrapper>
            <PageTitle>수출입 거래 리스크 분석</PageTitle>
            <Title>거래 조건 입력</Title>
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
                            type="text"
                            name="trade_amount"
                            value={formatNumberInput(formData.trade_amount)}
                            onChange={handleChange}
                            onBlur={handleBlur}
                            placeholder={currencyMeta.amountPlaceholder}
                            inputMode="numeric"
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
                        <Input type="text" name="target_rate" value={formatNumberInput(formData.target_rate)} onChange={handleChange} placeholder={currencyMeta.targetRatePlaceholder} inputMode="decimal" />
                        <UnitBadge>KRW / 1 {formData.currency}</UnitBadge>
                    </InputWithUnit>
                    <FieldHint>{currencyMeta.rateHelp}</FieldHint>
                </Field>

                <Field>
                    <Label>주의환율</Label>
                    <InputWithUnit>
                        <Input type="text" name="warning_rate" value={formatNumberInput(formData.warning_rate)} onChange={handleChange} placeholder={currencyMeta.warningRatePlaceholder} inputMode="decimal" />
                        <UnitBadge>KRW / 1 {formData.currency}</UnitBadge>
                    </InputWithUnit>
                    <FieldHint>수출은 기준 이하, 수입은 기준 이상이면 주의 구간으로 봅니다.</FieldHint>
                </Field>

                <Field>
                    <Label>손실한도</Label>
                    <InputWithUnit>
                        <Input type="text" name="loss_limit_krw" value={formatNumberInput(formData.loss_limit_krw)} onChange={handleChange} placeholder="예: 3,000,000" inputMode="numeric" />
                        <UnitBadge>KRW · 원</UnitBadge>
                    </InputWithUnit>
                    <FieldHint>환율 변동으로 감내 가능한 최대 원화 손실액입니다.</FieldHint>
                </Field>

                <AlertBox>
                    <CheckboxLabel>
                        <input type="checkbox" name="alert_enabled" checked={formData.alert_enabled} onChange={handleChange} />
                        인앱 알림 사용
                    </CheckboxLabel>
                    <FieldHint>주의환율 진입 또는 손실한도 초과 시 프로필 알림함에 알림을 저장합니다.</FieldHint>
                </AlertBox>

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
                    <CheckboxLabel>
                        <input type="checkbox" name="payment_method_confirmed" checked={formData.payment_method_confirmed} onChange={handleChange} />
                        결제 방식 확정
                    </CheckboxLabel>
                    <CheckboxLabel>
                        <input type="checkbox" name="repeat_trade" checked={formData.repeat_trade} onChange={handleChange} />
                        반복 거래 이력 있음
                    </CheckboxLabel>
                    <CheckboxLabel>
                        <input type="checkbox" name="buyer_credit_stable" checked={formData.buyer_credit_stable} onChange={handleChange} />
                        거래 상대방 신용 양호
                    </CheckboxLabel>
                    <CheckboxLabel>
                        <input type="checkbox" name="collateral_available" checked={formData.collateral_available} onChange={handleChange} />
                        담보 또는 보증 가능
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
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: var(--page-padding);
`;

const PageTitle = styled.h1`
    font-size: clamp(26px, 5vw, 32px);
    line-height: 1.2;
    color: var(--text-h);
    margin-bottom: 1.25rem;
`;

const Title = styled.h2`
    font-size: 18px;
    color: var(--text-h);
    margin-bottom: 1rem;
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

const AlertBox = styled(ChecklistBox)`
    padding: 0.85rem 1rem;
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
