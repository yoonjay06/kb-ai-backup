// src/pages/ProductsOverview.jsx
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { mockTradeRiskResponse } from '../mock/mockTradeRisk';

export default function ProductsOverview() {
    const navigate = useNavigate();
    const { matched_products } = mockTradeRiskResponse;

    return (
        <Wrapper>
            <Title>무역금융 상품안내</Title>
            <Sub>Tradeon에서 안내하는 무역금융 상품이에요. 실제 이용 가능 여부는 거래 조건에 따라 달라져요.</Sub>

            {matched_products.map((p) => (
                <ProductCard
                    key={p.name}
                    onClick={() => navigate(`/product/${encodeURIComponent(p.name)}`, { state: p })}
                >
                    <ProductName>{p.name}</ProductName>
                    <ProductNote>{p.eligible_note}</ProductNote>
                </ProductCard>
            ))}
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: 680px;
    margin: 0 auto;
    padding: 2rem;
    text-align: left;
`;

const Title = styled.h1`
    font-size: 22px;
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

const ProductName = styled.p`
    font-weight: 500;
    font-size: 14px;
    color: var(--text-h);
    margin-bottom: 4px;
`;

const ProductNote = styled.p`
    font-size: 13px;
    color: var(--text);
`;