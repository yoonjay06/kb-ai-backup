// src/pages/ProductDetail.jsx
import { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import styled from 'styled-components';
import { mergeTradeFinanceProduct } from '../data/tradeFinanceProducts';
import { fetchTradeDocumentChecklist, getStoredAuth, updateTradeDocumentChecklist } from '../services/api';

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
    const queryTradeId = new URLSearchParams(location.search).get('tradeId');
    const managedTradeId = location.state?.managedTradeId ?? queryTradeId;
    const productKey = String(product?.id ?? product?.name ?? id);
    const [savedDocuments, setSavedDocuments] = useState([]);
    const [localCheckedDocuments, setLocalCheckedDocuments] = useState(() => new Set());
    const [checklistError, setChecklistError] = useState('');
    const auth = getStoredAuth();
    const canSaveChecklist = Boolean(auth && managedTradeId && product?.name);

    useEffect(() => {
        if (!canSaveChecklist) {
            return;
        }
        fetchTradeDocumentChecklist(managedTradeId, productKey)
            .then(setSavedDocuments)
            .catch(() => setSavedDocuments([]));
    }, [canSaveChecklist, managedTradeId, productKey]);

    const checkedDocumentNames = useMemo(
        () => {
            if (!canSaveChecklist) {
                return localCheckedDocuments;
            }
            return new Set(savedDocuments.filter((item) => item.checked).map((item) => item.documentName));
        },
        [canSaveChecklist, localCheckedDocuments, savedDocuments]
    );

    const checkedCount = checkedDocumentNames.size;
    const documentCount = product?.document_checklist?.length ?? 0;

    const toggleDocument = async (documentName) => {
        if (!canSaveChecklist) {
            setLocalCheckedDocuments((current) => {
                const next = new Set(current);
                if (next.has(documentName)) {
                    next.delete(documentName);
                } else {
                    next.add(documentName);
                }
                return next;
            });
            return;
        }
        setChecklistError('');
        try {
            const updated = await updateTradeDocumentChecklist(managedTradeId, {
                productKey,
                productName: product.name,
                documentName,
                checked: !checkedDocumentNames.has(documentName),
            });
            setSavedDocuments((current) => {
                const exists = current.some((item) => item.documentName === updated.documentName);
                if (exists) {
                    return current.map((item) => (item.documentName === updated.documentName ? updated : item));
                }
                return [...current, updated];
            });
        } catch {
            setChecklistError('서류 체크 상태를 저장하지 못했습니다. 로그인 상태와 거래 연결 여부를 확인하세요.');
        }
    };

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
                    {canSaveChecklist && (
                        <ProgressText>
                            준비 완료 {checkedCount}/{documentCount}
                        </ProgressText>
                    )}
                    {!canSaveChecklist && (
                        <ProgressText>
                            이 화면의 체크는 임시 표시입니다. 내 거래 분석 화면에서 상품을 열면 거래별 서류 준비 상태로 저장됩니다.
                        </ProgressText>
                    )}
                    {checklistError && <ErrorText>{checklistError}</ErrorText>}
                    <DocumentGrid>
                        {(product.document_checklist ?? []).map((item) => (
                            <DocumentItem
                                as="button"
                                type="button"
                                key={item}
                                $checked={checkedDocumentNames.has(item)}
                                onClick={() => toggleDocument(item)}
                            >
                                <CheckBox $checked={checkedDocumentNames.has(item)}>{checkedDocumentNames.has(item) ? '✓' : ''}</CheckBox>
                                <span>{item}</span>
                            </DocumentItem>
                        ))}
                    </DocumentGrid>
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
    appearance: none;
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
    cursor: pointer;

    &:hover {
        border-color: var(--accent);
    }
`;

const CheckBox = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 16px;
    height: 16px;
    flex: 0 0 16px;
    border: 1px solid ${(props) => (props.$checked ? 'var(--success-text)' : 'var(--border)')};
    border-radius: 4px;
    color: var(--success-text);
    font-size: 11px;
    font-weight: 800;
    background: var(--bg);
`;

const ProgressText = styled.p`
    margin: -4px 0 10px;
    font-size: 12px;
    color: var(--text);
`;

const ErrorText = styled.p`
    margin: -4px 0 10px;
    font-size: 12px;
    color: var(--danger-text);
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
