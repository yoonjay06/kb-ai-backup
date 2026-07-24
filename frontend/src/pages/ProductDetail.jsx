// src/pages/ProductDetail.jsx
import { useLocation, useNavigate } from 'react-router-dom';
import styled from 'styled-components';

export default function ProductDetail() {
    const location = useLocation();
    const navigate = useNavigate();
    const product = location.state;

    if (!product) {
        return (
            <Wrapper>
                <p>상품 정보를 찾을 수 없어요.</p>
                <BackButton onClick={() => navigate('/dashboard')}>돌아가기</BackButton>
            </Wrapper>
        );
    }

    return (
        <Wrapper>
            <BackButton onClick={() => navigate(-1)}>이전으로</BackButton>
            <ProductName>{product.name}</ProductName>
            <Description>{product.description}</Description>
            <ConditionBox>
                <ConditionLabel>신청 가능성</ConditionLabel>
                <ConditionText>{product.application_likelihood ?? '거래 조건 확인 필요'}</ConditionText>
            </ConditionBox>
            {(product.eligibility_reasons ?? []).length > 0 && (
                <ConditionBox>
                    <ConditionLabel>판단 이유</ConditionLabel>
                    <Checklist>
                        {product.eligibility_reasons.map((item) => (
                            <li key={item}>{item}</li>
                        ))}
                    </Checklist>
                </ConditionBox>
            )}
            {(product.missing_conditions ?? []).length > 0 && (
                <ConditionBox>
                    <ConditionLabel>보완할 조건</ConditionLabel>
                    <Checklist>
                        {product.missing_conditions.map((item) => (
                            <li key={item}>{item}</li>
                        ))}
                    </Checklist>
                </ConditionBox>
            )}
            <ConditionBox>
                <ConditionLabel>이용 조건</ConditionLabel>
                <ConditionText>{product.eligible_note}</ConditionText>
            </ConditionBox>
            <ConditionBox>
                <ConditionLabel>필요 서류</ConditionLabel>
                <Checklist>
                    {(product.document_checklist ?? []).map((item) => (
                        <li key={item}>{item}</li>
                    ))}
                </Checklist>
            </ConditionBox>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: var(--page-padding);
    text-align: left;
`;

const BackButton = styled.button`
    font-size: 13px;
    color: var(--text);
    background: none;
    border: none;
    cursor: pointer;
    padding: 0;
    margin-bottom: 1rem;

    &:hover {
        color: var(--text-h);
    }
`;

const ProductName = styled.h2`
    font-size: clamp(24px, 4vw, 28px);
    margin-bottom: 8px;
`;

const Description = styled.p`
    font-size: 14px;
    color: var(--text);
    line-height: 1.6;
    margin-bottom: 1.25rem;
`;

const ConditionBox = styled.div`
    padding: 1rem 1.25rem;
    background: var(--bg-surface);
    border-radius: var(--radius-card);
    margin-bottom: 0.75rem;
`;

const ConditionLabel = styled.p`
    font-size: 13px;
    font-weight: 600;
    color: var(--text-h);
    margin-bottom: 6px;
`;

const ConditionText = styled.p`
    font-size: 13px;
    color: var(--text);
    line-height: 1.6;
`;

const Checklist = styled.ul`
    margin: 0;
    padding-left: 1rem;
    font-size: 13px;
    color: var(--text);
    line-height: 1.7;
`;
