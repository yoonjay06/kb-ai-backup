// src/pages/InputForm.jsx
import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';

const INITIAL_FORM = {
    country: 'US',
    currency: 'USD',
    trade_amount: '',
    settlement_date: '',
    trade_type: 'export',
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

    const handleSubmit = (e) => {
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

        navigate('/dashboard', { state: formData });
    };

    return (
        <Wrapper>
            <Title>수출입 거래 정보 입력</Title>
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

                <SubmitButton type="submit">리스크 분석하기</SubmitButton>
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