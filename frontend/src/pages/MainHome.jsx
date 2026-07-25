// src/pages/MainHome.jsx
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { getStoredAuth } from '../services/api';

export default function MainHome() {
    const navigate = useNavigate();
    const auth = getStoredAuth();
    const displayName = auth?.displayName ?? '고객';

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