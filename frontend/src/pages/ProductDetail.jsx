// src/pages/ProductDetail.jsx
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import styled from 'styled-components';
import { findTradeFinanceProduct } from '../data/tradeFinanceProducts';

const tradeTypeLabel = {
    export: '수출',
    import: '수입',
    both: '수출입 공통',
};

export default function ProductDetail() {
    const location = useLocation();
    const navigate = useNavigate();
    const { id } = useParams();
    const catalogProduct = findTradeFinanceProduct(id ?? location.state?.id ?? location.state?.name);
    const product = catalogProduct ? { ...catalogProduct, ...(location.state ?? {}) } : location.state;

    if (!product) {
        return (
            <Wrapper>
                <BackButton type="button" onClick={() => navigate('/products')}>상품 안내로 돌아가기</BackButton>
                <EmptyBox>
                    <EmptyTitle>상품 정보를 찾을 수 없습니다.</EmptyTitle>
                    <EmptyText>상품 안내 화면에서 다시 선택해 주세요.</EmptyText>
                </EmptyBox>
            </Wrapper>
        );
    }

    return (
        <Wrapper>
            <BackButton type="button" onClick={() => navigate('/products')}>상품 안내로 돌아가기</BackButton>

            <Hero>
                <MetaRow>
                    <TradeBadge>{tradeTypeLabel[product.trade_type] ?? '\uC0C1\uD488'}</TradeBadge>
                    <Category>{product.category ?? '\uBB34\uC5ED\uAE08\uC735'}</Category>
                    <Likelihood>{product.application_likelihood ?? '\uC870\uAC74 \uD655\uC778 \uD544\uC694'}</Likelihood>
                </MetaRow>
                <ProductName>{product.name}</ProductName>
                <Description>{product.description}</Description>
                <EligibleNote>{product.eligible_note}</EligibleNote>
            </Hero>

            <ContentGrid>
                <InfoSection>
                    <SectionTitle>어떤 경우에 유리한가</SectionTitle>
                    <Checklist>
                        {(product.recommended_for ?? []).map((item) => (
                            <li key={item}>{item}</li>
                        ))}
                    </Checklist>
                </InfoSection>

                <InfoSection>
                    <SectionTitle>신청 가능성이 높은 조건</SectionTitle>
                    <Checklist>
                        {(product.favorable_conditions ?? []).map((item) => (
                            <li key={item}>{item}</li>
                        ))}
                    </Checklist>
                </InfoSection>

                <InfoSection>
                    <SectionTitle>판단 이유</SectionTitle>
                    <Checklist>
                        {(product.eligibility_reasons ?? []).map((item) => (
                            <li key={item}>{item}</li>
                        ))}
                    </Checklist>
                </InfoSection>

                <InfoSection>
                    <SectionTitle>보완할 조건</SectionTitle>
                    {(product.missing_conditions ?? []).length > 0 ? (
                        <Checklist>
                            {product.missing_conditions.map((item) => (
                                <li key={item}>{item}</li>
                            ))}
                        </Checklist>
                    ) : (
                        <MutedText>현재 입력 조건만으로도 기본 검토가 가능합니다.</MutedText>
                    )}
                </InfoSection>

                <WideSection>
                    <SectionTitle>필요 서류 체크리스트</SectionTitle>
                    <DocumentGrid>
                        {(product.document_checklist ?? []).map((item) => (
                            <DocumentItem key={item}>{item}</DocumentItem>
                        ))}
                    </DocumentGrid>
                </WideSection>

                <WideSection>
                    <SectionTitle>유의사항</SectionTitle>
                    <Checklist>
                        {(product.cautions ?? []).map((item) => (
                            <li key={item}>{item}</li>
                        ))}
                    </Checklist>
                </WideSection>
            </ContentGrid>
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
    font-weight: 700;
    color: var(--text);
    background: none;
    border: none;
    cursor: pointer;
    padding: 0;
    margin-bottom: 1rem;

    &:hover {
        color: var(--accent);
    }
`;

const Hero = styled.section`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    background: var(--bg-surface);
    padding: 1.35rem 1.5rem;
    margin-bottom: 1rem;
`;

const MetaRow = styled.div`
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    margin-bottom: 12px;
`;

const TradeBadge = styled.span`
    font-size: 12px;
    font-weight: 800;
    padding: 4px 9px;
    border-radius: 999px;
    color: var(--accent);
    background: var(--accent-soft);
`;

const Category = styled.span`
    font-size: 12px;
    font-weight: 800;
    padding: 4px 9px;
    border-radius: 999px;
    color: var(--text);
    background: var(--bg);
`;

const Likelihood = styled.span`
    font-size: 12px;
    font-weight: 800;
    padding: 4px 9px;
    border-radius: 999px;
    color: var(--success-text);
    background: var(--success-bg);
`;

const ProductName = styled.h1`
    font-size: clamp(26px, 4vw, 34px);
    line-height: 1.18;
    margin-bottom: 10px;
`;

const Description = styled.p`
    font-size: 15px;
    color: var(--text-h);
    line-height: 1.7;
    margin-bottom: 12px;
`;

const EligibleNote = styled.p`
    font-size: 13px;
    color: var(--text);
    line-height: 1.65;
`;

const ContentGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 12px;

    @media (max-width: 760px) {
        grid-template-columns: 1fr;
    }
`;

const InfoSection = styled.section`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    background: var(--bg-surface);
    padding: 1rem 1.15rem;
`;

const WideSection = styled(InfoSection)`
    grid-column: 1 / -1;
`;

const SectionTitle = styled.h2`
    font-size: 15px;
    line-height: 1.35;
    margin-bottom: 10px;
`;

const Checklist = styled.ul`
    margin: 0;
    padding-left: 1rem;
    font-size: 13px;
    color: var(--text);
    line-height: 1.75;
`;

const DocumentGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;

    @media (max-width: 560px) {
        grid-template-columns: 1fr;
    }
`;

const DocumentItem = styled.div`
    border: 1px solid var(--border);
    border-radius: 8px;
    padding: 10px 12px;
    font-size: 13px;
    color: var(--text-h);
    background: var(--bg);
`;

const MutedText = styled.p`
    font-size: 13px;
    color: var(--text);
    line-height: 1.65;
`;

const EmptyBox = styled.div`
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    background: var(--bg-surface);
    padding: 1.25rem;
`;

const EmptyTitle = styled.h1`
    font-size: 22px;
    margin-bottom: 8px;
`;

const EmptyText = styled.p`
    font-size: 13px;
    color: var(--text);
`;
