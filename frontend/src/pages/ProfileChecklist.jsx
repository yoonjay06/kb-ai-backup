import { useEffect, useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { tradeFinanceProducts } from '../data/tradeFinanceProducts';
import {
    fetchProfileDocumentChecklist,
    getStoredAuth,
    updateProfileDocumentChecklist,
} from '../services/api';

const tradeTypeLabel = {
    export: '수출',
    import: '수입',
    both: '수출입 공통',
};

function checklistKey(productKey, documentName) {
    return `${productKey}::${documentName}`;
}

const FILTER_OPTIONS = [
    { key: 'all', label: '전체' },
    { key: 'export', label: '수출' },
    { key: 'import', label: '수입' },
    { key: 'both', label: '공통' },
    { key: 'incomplete', label: '미완료' },
];

export default function ProfileChecklist() {
    const navigate = useNavigate();
    const location = useLocation();
    const [auth] = useState(() => getStoredAuth());
    const [savedItems, setSavedItems] = useState([]);
    const [draftItems, setDraftItems] = useState([]);
    const [status, setStatus] = useState('loading');
    const [errorMessage, setErrorMessage] = useState('');
    const [activeFilter, setActiveFilter] = useState('all');
    const [saveStatus, setSaveStatus] = useState('saved');
    const selectedProduct = new URLSearchParams(location.search).get('product');

    useEffect(() => {
        if (!auth) {
            navigate('/login', { replace: true, state: { from: '/profile/checklist' } });
            return;
        }

        fetchProfileDocumentChecklist()
            .then((items) => {
                setSavedItems(items);
                setDraftItems(items);
                setStatus('success');
                setSaveStatus('saved');
            })
            .catch((error) => {
                setErrorMessage(error.message);
                setStatus('error');
            });
    }, [auth, navigate]);

    const checkedMap = useMemo(
        () => new Map(draftItems.map((item) => [checklistKey(item.productKey, item.documentName), item])),
        [draftItems]
    );
    const savedCheckedMap = useMemo(
        () => new Map(savedItems.map((item) => [checklistKey(item.productKey, item.documentName), Boolean(item.checked)])),
        [savedItems]
    );

    if (!auth) {
        return null;
    }

    const allChecklistEntries = tradeFinanceProducts.flatMap((product) => (
        product.document_checklist.map((documentName) => ({ product, documentName }))
    ));
    const hasUnsavedChanges = allChecklistEntries.some(({ product, documentName }) => {
        const key = checklistKey(product.id, documentName);
        return Boolean(checkedMap.get(key)?.checked) !== Boolean(savedCheckedMap.get(key));
    });
    const saveStatusMessage = saveStatus === 'saving'
        ? '저장 중'
        : hasUnsavedChanges
            ? '저장 필요'
            : '저장됨';

    const toggleDocument = (product, documentName) => {
        const key = checklistKey(product.id, documentName);
        const current = checkedMap.get(key);
        const optimistic = {
            id: current?.id ?? key,
            productKey: product.id,
            productName: product.name,
            documentName,
            checked: !current?.checked,
            updatedAt: new Date().toISOString(),
        };

        setDraftItems((items) => {
            const exists = items.some((item) => checklistKey(item.productKey, item.documentName) === key);
            if (exists) {
                return items.map((item) => (checklistKey(item.productKey, item.documentName) === key ? optimistic : item));
            }
            return [...items, optimistic];
        });
        setSaveStatus('dirty');
    };

    const saveChecklist = async () => {
        const changedEntries = allChecklistEntries.filter(({ product, documentName }) => {
            const key = checklistKey(product.id, documentName);
            return Boolean(checkedMap.get(key)?.checked) !== Boolean(savedCheckedMap.get(key));
        });
        if (changedEntries.length === 0) {
            setSaveStatus('saved');
            return;
        }

        setSaveStatus('saving');
        try {
            await Promise.all(changedEntries.map(({ product, documentName }) => (
                updateProfileDocumentChecklist({
                    productKey: product.id,
                    productName: product.name,
                    documentName,
                    checked: Boolean(checkedMap.get(checklistKey(product.id, documentName))?.checked),
                })
            )));
            const refreshed = await fetchProfileDocumentChecklist();
            setSavedItems(refreshed);
            setDraftItems(refreshed);
            setSaveStatus('saved');
        } catch (error) {
            setErrorMessage(error.message);
            setSaveStatus('dirty');
        }
    };
    const filteredProducts = tradeFinanceProducts.filter((product) => {
        if (activeFilter === 'all') return true;
        if (activeFilter === 'incomplete') {
            return product.document_checklist.some((documentName) => (
                !checkedMap.get(checklistKey(product.id, documentName))?.checked
            ));
        }
        return product.trade_type === activeFilter;
    });

    return (
        <Wrapper>
            <HeaderRow>
                <div>
                    <Title>서류 체크리스트</Title>
                    <SubTitle>상품별 필요 서류 준비 상태를 프로필에 저장해서 관리합니다.</SubTitle>
                </div>
                <SavePanel>
                    <SaveState $dirty={hasUnsavedChanges}>{saveStatusMessage}</SaveState>
                    <SaveButton
                        type="button"
                        disabled={!hasUnsavedChanges || saveStatus === 'saving'}
                        onClick={saveChecklist}
                    >
                        저장
                    </SaveButton>
                </SavePanel>
            </HeaderRow>

            <FilterRow>
                {FILTER_OPTIONS.map((option) => (
                    <FilterButton
                        key={option.key}
                        type="button"
                        $active={activeFilter === option.key}
                        onClick={() => setActiveFilter(option.key)}
                    >
                        {option.label}
                    </FilterButton>
                ))}
            </FilterRow>

            {status === 'loading' && <MutedText>서류 체크리스트를 불러오는 중입니다.</MutedText>}
            {status === 'error' && <ErrorBox>{errorMessage}</ErrorBox>}

            <ProductList>
                {filteredProducts.map((product) => {
                    const productCheckedCount = product.document_checklist.filter((documentName) => (
                        checkedMap.get(checklistKey(product.id, documentName))?.checked
                    )).length;
                    return (
                        <ProductCard key={product.id} $selected={selectedProduct === product.id}>
                            <ProductTop>
                                <div>
                                    <MetaRow>
                                        <TradeBadge>{tradeTypeLabel[product.trade_type]}</TradeBadge>
                                        <Category>{product.category}</Category>
                                    </MetaRow>
                                    <ProductName>{product.name}</ProductName>
                                </div>
                                <ProductProgress>{productCheckedCount}/{product.document_checklist.length}</ProductProgress>
                            </ProductTop>

                            <DocumentGrid>
                                {product.document_checklist.map((documentName) => {
                                    const checked = Boolean(checkedMap.get(checklistKey(product.id, documentName))?.checked);
                                    return (
                                        <DocumentButton
                                            key={documentName}
                                            type="button"
                                            $checked={checked}
                                            onClick={() => toggleDocument(product, documentName)}
                                        >
                                            <CheckBox $checked={checked}>{checked ? '✓' : ''}</CheckBox>
                                            <span>{documentName}</span>
                                        </DocumentButton>
                                    );
                                })}
                            </DocumentGrid>
                        </ProductCard>
                    );
                })}
            </ProductList>
        </Wrapper>
    );
}

const Wrapper = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: var(--page-padding);
    text-align: left;
`;

const HeaderRow = styled.div`
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 1rem;
    margin-bottom: 1.2rem;
`;

const Title = styled.h1`
    font-size: clamp(26px, 5vw, 32px);
    line-height: 1.2;
    color: var(--text-h);
`;

const SubTitle = styled.p`
    margin-top: 6px;
    color: var(--text);
    font-size: 13px;
`;

const SavePanel = styled.div`
    display: inline-flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
`;

const SaveState = styled.span`
    color: ${(props) => (props.$dirty ? 'var(--warning-text)' : 'var(--text)')};
    font-size: 12px;
    font-weight: 800;
    white-space: nowrap;
`;

const SaveButton = styled.button`
    appearance: none;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 58px;
    height: 32px;
    border: 1px solid var(--accent);
    border-radius: var(--radius-button);
    background: var(--accent);
    color: white;
    font-family: inherit;
    font-size: 12px;
    font-weight: 800;
    cursor: pointer;

    &:disabled {
        border-color: var(--border);
        background: var(--bg);
        color: var(--text);
        cursor: default;
    }
`;

const MutedText = styled.p`
    font-size: 13px;
    color: var(--text);
`;

const ErrorBox = styled.div`
    border: 1px solid var(--danger-text);
    border-radius: var(--radius-card);
    padding: 0.9rem;
    color: var(--danger-text);
    font-size: 13px;
`;

const FilterRow = styled.div`
    display: flex;
    flex-wrap: wrap;
    gap: 7px;
    margin-bottom: 1rem;
`;

const FilterButton = styled.button`
    appearance: none;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 30px;
    border: 1px solid ${(props) => (props.$active ? 'var(--accent)' : 'var(--border)')};
    border-radius: 999px;
    background: ${(props) => (props.$active ? 'var(--accent-soft)' : 'var(--bg)')};
    color: ${(props) => (props.$active ? 'var(--accent)' : 'var(--text)')};
    font-family: inherit;
    font-size: 12px;
    font-weight: 800;
    padding: 0 11px;
    cursor: pointer;
`;

const ProductList = styled.div`
    display: grid;
    gap: 0.75rem;
`;

const ProductCard = styled.section`
    border: 1px solid ${(props) => (props.$selected ? 'var(--accent)' : 'var(--border)')};
    border-radius: var(--radius-card);
    padding: 1rem;
    background: var(--bg-surface);
`;

const ProductTop = styled.div`
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 1rem;
    margin-bottom: 0.75rem;
`;

const MetaRow = styled.div`
    display: flex;
    flex-wrap: wrap;
    gap: 6px;
    margin-bottom: 7px;
`;

const TradeBadge = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 24px;
    border-radius: 999px;
    padding: 0 8px;
    background: var(--accent-soft);
    color: var(--accent);
    font-size: 12px;
    font-weight: 800;
`;

const Category = styled(TradeBadge)`
    background: var(--bg);
    color: var(--text);
`;

const ProductName = styled.h2`
    font-size: 17px;
    line-height: 1.35;
    color: var(--text-h);
`;

const ProductProgress = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    min-width: 52px;
    height: 28px;
    border-radius: 999px;
    background: var(--success-bg);
    color: var(--success-text);
    font-size: 12px;
    font-weight: 800;
`;

const DocumentGrid = styled.div`
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 8px;

    @media (max-width: 640px) {
        grid-template-columns: 1fr;
    }
`;

const DocumentButton = styled.button`
    appearance: none;
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    border: 1px solid ${(props) => (props.$checked ? 'var(--success-text)' : 'var(--border)')};
    border-radius: var(--radius-button);
    background: ${(props) => (props.$checked ? 'var(--success-bg)' : 'var(--bg)')};
    color: var(--text-h);
    font-family: inherit;
    font-size: 13px;
    line-height: 1.45;
    padding: 10px 11px;
    text-align: left;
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
