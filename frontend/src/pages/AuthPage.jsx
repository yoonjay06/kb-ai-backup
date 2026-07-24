import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { login, register } from '../services/api';

export default function AuthPage({ mode }) {
    const navigate = useNavigate();
    const location = useLocation();
    const isRegister = mode === 'register';
    const [formData, setFormData] = useState({ username: '', password: '', displayName: '' });
    const [errorMessage, setErrorMessage] = useState('');
    const [status, setStatus] = useState('idle');

    const redirectTo = location.state?.from ?? '/trades';

    const handleChange = (event) => {
        const { name, value } = event.target;
        setFormData((current) => ({ ...current, [name]: value }));
    };

    const handleSubmit = async (event) => {
        event.preventDefault();
        setStatus('loading');
        setErrorMessage('');

        try {
            if (isRegister) {
                await register(formData);
            } else {
                await login({ username: formData.username, password: formData.password });
            }
            navigate(redirectTo, { replace: true });
        } catch (error) {
            setErrorMessage(error.message);
            setStatus('error');
        }
    };

    return (
        <Wrapper>
            <Title>{isRegister ? '회원가입' : '로그인'}</Title>
            <SubTitle>거래 정보는 로그인한 사용자별로 따로 저장됩니다.</SubTitle>

            <DemoBox>
                <span>테스트 사용자: testuser / test1234</span>
                <span>관리자: admin / admin1234</span>
            </DemoBox>

            <Form onSubmit={handleSubmit}>
                <Field>
                    <Label>아이디</Label>
                    <Input name="username" value={formData.username} onChange={handleChange} autoComplete="username" />
                </Field>

                {isRegister && (
                    <Field>
                        <Label>이름</Label>
                        <Input name="displayName" value={formData.displayName} onChange={handleChange} autoComplete="name" />
                    </Field>
                )}

                <Field>
                    <Label>비밀번호</Label>
                    <Input name="password" type="password" value={formData.password} onChange={handleChange} autoComplete={isRegister ? 'new-password' : 'current-password'} />
                </Field>

                {errorMessage && <ErrorText>{errorMessage}</ErrorText>}
                <SubmitButton type="submit" disabled={status === 'loading'}>
                    {status === 'loading' ? '처리 중입니다' : isRegister ? '회원가입' : '로그인'}
                </SubmitButton>
            </Form>

            <SwitchText>
                {isRegister ? '이미 계정이 있나요?' : '계정이 없나요?'}{' '}
                <Link to={isRegister ? '/login' : '/register'} state={{ from: redirectTo }}>
                    {isRegister ? '로그인' : '회원가입'}
                </Link>
            </SwitchText>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: 420px;
    margin: 0 auto;
    padding: var(--page-padding);
`;

const Title = styled.h1`
    font-size: clamp(26px, 5vw, 32px);
    line-height: 1.2;
    margin-bottom: 8px;
`;

const SubTitle = styled.p`
    font-size: 13px;
    color: var(--text);
    margin-bottom: 1rem;
`;

const DemoBox = styled.div`
    display: grid;
    gap: 4px;
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    background: var(--bg-surface);
    padding: 0.85rem 1rem;
    margin-bottom: 1rem;
    color: var(--text-h);
    font-size: 13px;
`;

const Form = styled.form`
    display: grid;
    gap: 1rem;
`;

const Field = styled.div`
    text-align: left;
`;

const Label = styled.label`
    display: block;
    margin-bottom: 6px;
    font-size: 13px;
    font-weight: 500;
    color: var(--text-h);
`;

const Input = styled.input`
    width: 100%;
    border: 1px solid var(--border);
    border-radius: var(--radius-button);
    background: var(--bg);
    color: var(--text-h);
    padding: 10px 12px;
    font-size: 14px;

    &:focus {
        outline: none;
        border-color: var(--accent);
    }
`;

const ErrorText = styled.p`
    color: var(--danger-text);
    font-size: 12px;
`;

const SubmitButton = styled.button`
    border: none;
    border-radius: var(--radius-button);
    background: var(--accent);
    color: var(--accent-text);
    padding: 13px 0;
    font-weight: 600;
    cursor: pointer;
`;

const SwitchText = styled.p`
    margin-top: 1rem;
    font-size: 13px;
    color: var(--text);

    a {
        color: var(--text-h);
        font-weight: 600;
    }
`;
