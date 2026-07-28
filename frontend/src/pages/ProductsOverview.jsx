// src/pages/ProductsOverview.jsx
import { useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { tradeFinanceProducts } from '../data/tradeFinanceProducts';

const FILTERS = [
    { label: '전체', value: 'all' },
    { label: '수출', value: 'export' },
    { label: '수입', value: 'import' },
    { label: '공통', value: 'both' },
];

const tradeTypeLabel = {
    export: '수출',
    import: '수입',
    both: '수출입 공통',
};

export default function ProductsOverview() {
    const navigate = useNavigate();
    const [activeFilter, setActiveFilter] = useState('all');

    const products = useMemo(() => {
        if (activeFilter === 'all') {
            return tradeFinanceProducts;
        }

        return tradeFinanceProducts.filter((product) => (
            product.trade_type === activeFilter || product.trade_type === 'both'
        ));
    }, [activeFilter]);

    return (
        <Wrapper>
            <PageHeader>
                <Title>무역금융 상품 안내</Title>
                <Sub>
                    거래 유형, 필요 서류, 신청 가능성이 높은 조건을 기준으로 상품을 비교해보세요.
                </Sub>
            </PageHeader>

            <FilterRow aria-label="상품 유형 필터">
                {FILTERS.map((filter) => (
                    <FilterButton
                        key={filter.value}
                        type="button"
                        $active={activeFilter === filter.value}
                        onClick={() => setActiveFilter(filter.value)}
                    >
                        {filter.label}
                    </FilterButton>
                ))}
            </FilterRow>

            <ProductGrid>
                {products.map((product) => (
                    <ProductCard
                        key={product.id}
                        type="button"
                        onClick={() => navigate(`/product/${product.id}`, { state: product })}
                    >
                        <ProductTop>
                            <ProductMeta>
                                <TradeBadge>{tradeTypeLabel[product.trade_type]}</TradeBadge>
                                <Category>{product.category}</Category>
                            </ProductMeta>
                            <Likelihood>{product.application_likelihood}</Likelihood>
                        </ProductTop>

                        <ProductName>{product.name}</ProductName>
                        <ProductDescription>{product.description}</ProductDescription>

                        <PreviewGrid>
                            <PreviewSection>
                                <PreviewLabel>유리한 경우</PreviewLabel>
                                <PreviewList>
                                    {(product.recommended_for ?? []).slice(0, 2).map((item) => (
                                        <li key={item}>{item}</li>
                                    ))}
                                </PreviewList>
                            </PreviewSection>
                            <PreviewSection>
                                <PreviewLabel>필요 서류</PreviewLabel>
                                <PreviewList>
                                    {(product.document_checklist ?? []).slice(0, 3).map((item) => (
                                        <li key={item}>{item}</li>
                                    ))}
                                </PreviewList>
                            </PreviewSection>
                        </PreviewGrid>

                        <DetailCue>자세히 보기</DetailCue>
                    </ProductCard>
                ))}
            </ProductGrid>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: var(--page-padding);
    text-align: left;
`;

const PageHeader = styled.div`
    margin-bottom: 1.25rem;
`;

const Title = styled.h1`
    font-size: clamp(28px, 5vw, 36px);
    line-height: 1.18;
    margin-bottom: 8px;
`;

const Sub = styled.p`
    font-size: 14px;
    color: var(--text);
    line-height: 1.6;
`;

const FilterRow = styled.div`
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    margin-bottom: 1rem;
`;

const FilterButton = styled.button`
    border: 1px solid ${({ $active }) => ($active ? 'var(--accent)' : 'var(--border)')};
    background: ${({ $active }) => ($active ? 'var(--accent-soft)' : 'var(--bg-surface)')};
    color: ${({ $active }) => ($active ? 'var(--accent)' : 'var(--text)')};
    border-radius: 999px;
    padding: 7px 12px;
    font-size: 13px;
    font-weight: 700;
    cursor: pointer;
`;

const ProductGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;

    @media (max-width: 780px) {
        grid-template-columns: 1fr;
    }
`;

const ProductCard = styled.button`
    display: grid;
    grid-template-rows: auto 52px 76px 1fr auto;
    width: 100%;
    height: 100%;
    min-height: 318px;
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 1rem 1.1rem;
    background: var(--bg-surface);
    color: inherit;
    text-align: left;
    cursor: pointer;
    transition: border-color 0.15s, transform 0.15s, box-shadow 0.15s;

    &:hover {
        border-color: var(--accent);
        transform: translateY(-1px);
        box-shadow: 0 8px 22px rgba(15, 23, 42, 0.08);
    }

    @media (max-width: 560px) {
        grid-template-rows: auto auto auto auto auto;
        min-height: 0;
    }
`;

const ProductTop = styled.div`
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 0.75rem;
    min-height: 30px;
    margin-bottom: 12px;
`;

const ProductMeta = styled.div`
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    min-width: 0;
`;

const TradeBadge = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 44px;
    height: 25px;
    box-sizing: border-box;
    font-size: 12px;
    font-weight: 700;
    padding: 0 8px;
    border-radius: 999px;
    color: var(--accent);
    background: var(--accent-soft);
`;

const Category = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-height: 25px;
    box-sizing: border-box;
    font-size: 12px;
    font-weight: 700;
    padding: 0 8px;
    border-radius: 999px;
    color: var(--text);
    background: var(--bg);
`;

const Likelihood = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
    width: fit-content;
    min-height: 25px;
    box-sizing: border-box;
    font-size: 12px;
    font-weight: 700;
    line-height: 1.35;
    padding: 0 8px;
    border-radius: 999px;
    color: var(--success-text);
    background: var(--success-bg);
    text-align: center;
    white-space: nowrap;
`;

const ProductName = styled.h2`
    display: flex;
    align-items: flex-start;
    font-size: 19px;
    line-height: 1.3;
    margin-bottom: 8px;
    overflow: hidden;
`;

const ProductDescription = styled.p`
    font-size: 13px;
    color: var(--text);
    line-height: 1.65;
    margin-bottom: 1rem;
`;

const PreviewGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    align-content: start;
    gap: 10px;
    margin-bottom: 1rem;

    @media (max-width: 560px) {
        grid-template-columns: 1fr;
    }
`;

const PreviewSection = styled.div`
    border-top: 1px solid var(--border);
    padding-top: 10px;
`;

const PreviewLabel = styled.p`
    font-size: 12px;
    font-weight: 800;
    color: var(--text-h);
    margin-bottom: 5px;
`;

const PreviewList = styled.ul`
    margin: 0;
    padding-left: 1rem;
    font-size: 12px;
    color: var(--text);
    line-height: 1.55;
`;

const DetailCue = styled.span`
    display: inline-flex;
    align-items: center;
    min-height: 28px;
    font-size: 13px;
    font-weight: 800;
    color: var(--accent);
`;
