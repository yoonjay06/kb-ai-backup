// src/pages/ProductsOverview.jsx
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { mockTradeRiskResponse } from '../mock/mockTradeRisk';

export default function ProductsOverview() {
    const navigate = useNavigate();
    const { matched_products } = mockTradeRiskResponse;

    return (
        <Wrapper>
            <Title>무역금융 상품 안내</Title>
            <Sub>거래 조건과 준비 서류 기준으로 신청 가능성을 먼저 확인하세요.</Sub>

            {matched_products.map((product) => (
                <ProductCard key={product.name} onClick={() => navigate(`/product/${encodeURIComponent(product.name)}`, { state: product })}>
                    <ProductTop>
                        <ProductName>{product.name}</ProductName>
                        <Likelihood>{product.application_likelihood}</Likelihood>
                    </ProductTop>
                    <ProductNote>{product.eligible_note}</ProductNote>
                </ProductCard>
            ))}
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: var(--page-padding);
    text-align: left;
`;

const Title = styled.h1`
    font-size: clamp(26px, 5vw, 32px);
    line-height: 1.2;
    margin-bottom: 8px;
`;

const Sub = styled.p`
    font-size: 13px;
    color: var(--text);
    margin-bottom: 1.5rem;
`;

const ProductCard = styled.div`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 1rem 1.25rem;
    margin-bottom: 10px;
    cursor: pointer;
    transition: border-color 0.15s;

    &:hover {
        border-color: var(--accent);
    }
`;

const ProductTop = styled.div`
    display: flex;
    justify-content: space-between;
    gap: 0.75rem;
    margin-bottom: 4px;
`;

const ProductName = styled.p`
    font-weight: 600;
    font-size: 14px;
    color: var(--text-h);
`;

const ProductNote = styled.p`
    font-size: 13px;
    color: var(--text);
`;

const Likelihood = styled.span`
    flex-shrink: 0;
    font-size: 12px;
    padding: 3px 8px;
    border-radius: 999px;
    color: var(--success-text);
    background: var(--success-bg);
`;
