// src/pages/MainHome.jsx
import { Link, useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { getStoredAuth } from '../services/api';

export default function MainHome() {
    const navigate = useNavigate();
    const auth = getStoredAuth();

    if (!auth) {
        return (
            <Wrapper>
                <GuardBox>
                    <GuardTitle>로그인이 필요한 페이지입니다</GuardTitle>
                    <GuardText>내 거래 현황과 새 거래 등록은 로그인 후 이용할 수 있어요.</GuardText>
                    <GuardButton as={Link} to="/login">로그인하러 가기</GuardButton>
                </GuardBox>
            </Wrapper>
        );
    }

    const displayName = auth.displayName ?? '고객';

    return (
        <Wrapper>
            <Greeting>안녕하세요, {displayName}님</Greeting>
            <SubText>오늘의 환율 리스크를 확인해보세요.</SubText>

            <ButtonGrid>
                <ActionCard type="button" onClick={() => navigate('/trades')}>
                    <ActionTitle>내 거래</ActionTitle>
                    <ActionDesc>등록해둔 거래의 현재 상태를 확인합니다.</ActionDesc>
                </ActionCard>
                <ActionCard type="button" onClick={() => navigate('/new')}>
                    <ActionTitle>새 거래 등록하기</ActionTitle>
                    <ActionDesc>거래 정보를 입력하고 리스크를 분석합니다.</ActionDesc>
                </ActionCard>
            </ButtonGrid>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: var(--page-padding);
`;

const Greeting = styled.h1`
    font-size: clamp(24px, 5vw, 30px);
    font-weight: 700;
    color: var(--text-h);
    text-align: left;
`;

const SubText = styled.p`
    margin-top: 6px;
    color: var(--text);
    font-size: 14px;
`;

const ButtonGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 1rem;
    margin-top: 2.5rem;

    @media (max-width: 640px) {
        grid-template-columns: 1fr;
    }
`;

const ActionCard = styled.button`
    text-align: left;
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 1.5rem;
    background: var(--bg);
    cursor: pointer;
    transition: border-color 0.15s;

    &:hover {
        border-color: var(--accent);
    }
`;

const ActionTitle = styled.p`
    font-size: 18px;
    font-weight: 700;
    color: var(--text-h);
    margin-bottom: 6px;
`;

const ActionDesc = styled.p`
    font-size: 13px;
    color: var(--text);
`;

const GuardBox = styled.div`
    max-width: 420px;
    margin: 4rem auto 0;
    text-align: center;
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 2.5rem 1.5rem;
`;

const GuardTitle = styled.p`
    font-size: 18px;
    font-weight: 700;
    color: var(--text-h);
    margin-bottom: 8px;
`;

const GuardText = styled.p`
    font-size: 13px;
    color: var(--text);
    margin-bottom: 1.5rem;
    line-height: 1.6;
`;

const GuardButton = styled.button`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 10px 20px;
    border: none;
    border-radius: var(--radius-button);
    background: var(--accent);
    color: var(--text-h);
    font-size: 13px;
    font-weight: 600;
    text-decoration: none;
    cursor: pointer;

    &:hover {
        opacity: 0.9;
    }
`;