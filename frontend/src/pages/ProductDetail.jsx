// src/pages/ProductDetail.jsx
import { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import styled from 'styled-components';
import { mergeTradeFinanceProduct } from '../data/tradeFinanceProducts';
import { fetchProfileDocumentChecklist, getStoredAuth } from '../services/api';

const tradeTypeLabel = {
    export: '수출',
    import: '수입',
    both: '수출입 공통',
};

export default function ProductDetail() {
    const location = useLocation();
    const navigate = useNavigate();
    const { id } = useParams();
    const product = mergeTradeFinanceProduct(location.state ?? { id });
    const productKey = product?.id ?? id;
    const documentCount = product?.document_checklist?.length ?? 0;
    const checklistPath = useMemo(() => `/profile/checklist?product=${encodeURIComponent(productKey ?? '')}`, [productKey]);
    const [profileChecklist, setProfileChecklist] = useState([]);
    const [checklistStatus, setChecklistStatus] = useState('guest');

    useEffect(() => {
        const auth = getStoredAuth();
        if (!auth || !productKey) {
            setProfileChecklist([]);
            setChecklistStatus('guest');
            return;
        }

        setChecklistStatus('loading');
        fetchProfileDocumentChecklist()
            .then((items) => {
                setProfileChecklist(items);
                setChecklistStatus('success');
            })
            .catch(() => {
                setProfileChecklist([]);
                setChecklistStatus('error');
            });
    }, [productKey]);

    const preparedDocuments = useMemo(() => new Set(
        profileChecklist
            .filter((item) => item.productKey === productKey && item.checked)
            .map((item) => item.documentName)
    ), [profileChecklist, productKey]);
    const preparedDocumentCount = (product?.document_checklist ?? []).filter((item) => preparedDocuments.has(item)).length;
    const missingDocumentCount = Math.max(documentCount - preparedDocumentCount, 0);

    if (!product?.name) {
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
                    {product.readiness_score !== undefined && <ScoreBadge>{product.readiness_score}점</ScoreBadge>}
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
                    <ChecklistHeader>
                        <ProgressText>
                            {checklistStatus === 'success'
                                ? `프로필 기준 준비 완료 ${preparedDocumentCount}/${documentCount}`
                                : `필요 서류 ${documentCount}개`}
                        </ProgressText>
                        <ManageButton type="button" onClick={() => navigate(checklistPath)}>
                            프로필에서 체크하기
                        </ManageButton>
                    </ChecklistHeader>
                    <DocumentGrid>
                        {(product.document_checklist ?? []).map((item) => (
                            <DocumentItem
                                key={item}
                                $checked={preparedDocuments.has(item)}
                            >
                                <ReadOnlyCheckBox $checked={preparedDocuments.has(item)}>
                                    {preparedDocuments.has(item) ? '✓' : ''}
                                </ReadOnlyCheckBox>
                                <span>{item}</span>
                            </DocumentItem>
                        ))}
                    </DocumentGrid>
                    {checklistStatus === 'success' && missingDocumentCount > 0 && (
                        <MissingHint>아직 준비되지 않은 서류 {missingDocumentCount}개가 있습니다.</MissingHint>
                    )}
                    {product.next_step && <NextStep>{product.next_step}</NextStep>}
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

const ScoreBadge = styled.span`
    font-size: 12px;
    font-weight: 800;
    padding: 4px 9px;
    border-radius: 999px;
    color: var(--warning-text);
    background: var(--warning-bg);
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
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    text-align: left;
    border: 1px solid var(--border);
    border-radius: 8px;
    padding: 10px 12px;
    font-family: inherit;
    font-size: 13px;
    color: var(--text-h);
    background: ${(props) => (props.$checked ? 'var(--success-bg)' : 'var(--bg)')};
`;

const ReadOnlyCheckBox = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 16px;
    height: 16px;
    flex: 0 0 16px;
    border: 1px solid ${(props) => (props.$checked ? 'var(--success-text)' : 'var(--border)')};
    border-radius: 4px;
    color: var(--success-text);
    background: var(--bg-surface);
    font-size: 11px;
    font-weight: 800;
`;

const ChecklistHeader = styled.div`
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 0.75rem;
    margin: -4px 0 10px;
`;

const ProgressText = styled.p`
    font-size: 12px;
    color: var(--text);
`;

const MissingHint = styled.p`
    margin-top: 8px;
    color: var(--warning-text);
    font-size: 12px;
    font-weight: 700;
`;

const ManageButton = styled.button`
    border: 1px solid var(--accent);
    border-radius: var(--radius-button);
    background: var(--accent-soft);
    color: var(--accent);
    font-family: inherit;
    font-size: 12px;
    font-weight: 800;
    padding: 7px 10px;
    cursor: pointer;
    white-space: nowrap;
`;

const NextStep = styled.p`
    margin-top: 10px;
    border-radius: var(--radius-button);
    background: var(--bg);
    padding: 10px 12px;
    color: var(--text-h);
    font-size: 13px;
    line-height: 1.55;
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
