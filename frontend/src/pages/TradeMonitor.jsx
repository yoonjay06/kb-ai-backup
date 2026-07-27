// src/pages/TradeMonitor.jsx
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import { tradeFinanceProducts } from '../data/tradeFinanceProducts';
import { calculateDocumentReadinessForTrade } from '../utils/documentReadiness';
import {
    deleteManagedTrade,
    fetchManagedTrades,
    fetchManagedTradeStatuses,
    fetchPortfolioRisk,
    fetchProfileDocumentChecklist,
    getStoredAuth,
    refreshManagedTradeStatuses,
    updateManagedTrade,
} from '../services/api';

function formatKrw(value) {
    return `${Math.abs(Number(value ?? 0)).toLocaleString()}원`;
}

function signedKrw(value) {
    const amount = Number(value ?? 0);
    if (amount === 0) return '변화 없음';
    return `${amount > 0 ? '+' : '-'}${formatKrw(amount)}`;
}

function formatTargetGap(value) {
    if (value === null || value === undefined) {
        return '미설정';
    }
    const gap = Number(value);
    if (gap === 0) {
        return '0%';
    }
    return `${gap > 0 ? '+' : ''}${gap}%`;
}

const NUMBER_FIELDS = new Set(['trade_amount', 'target_rate', 'warning_rate', 'loss_limit_krw']);
const DECIMAL_FIELDS = new Set(['target_rate', 'warning_rate']);

function normalizeNumberInput(value, allowDecimal = false) {
    const cleaned = String(value ?? '').replace(/,/g, '');
    if (allowDecimal) {
        const [integerPart, ...decimalParts] = cleaned.replace(/[^\d.]/g, '').split('.');
        const decimalPart = decimalParts.join('').slice(0, 4);
        return decimalParts.length > 0 ? `${integerPart}.${decimalPart}` : integerPart;
    }
    return cleaned.replace(/\D/g, '');
}

function formatNumberInput(value) {
    const normalized = String(value ?? '');
    if (normalized === '') return '';

    const [integerPart, decimalPart] = normalized.split('.');
    const formattedInteger = Number(integerPart || 0).toLocaleString();
    return decimalPart !== undefined ? `${formattedInteger}.${decimalPart}` : formattedInteger;
}

function toDashboardState(trade) {
    return {
        managedTradeId: trade.tradeId,
        trade_type: trade.tradeType,
        country: trade.country,
        currency: trade.currency,
        trade_amount: trade.tradeAmount,
        settlement_date: trade.settlementDate,
        has_contract: trade.hasContract ?? true,
        has_letter_of_credit: trade.hasLetterOfCredit ?? false,
        settlement_date_confirmed: trade.settlementDateConfirmed ?? true,
        sme: trade.sme ?? true,
        payment_method_confirmed: trade.paymentMethodConfirmed ?? true,
        repeat_trade: trade.repeatTrade ?? false,
        buyer_credit_stable: trade.buyerCreditStable ?? true,
        collateral_available: trade.collateralAvailable ?? false,
    };
}

export default function TradeMonitor() {
    const navigate = useNavigate();
    const [trades, setTrades] = useState([]);
    const [status, setStatus] = useState('idle');
    const [auth] = useState(() => getStoredAuth());
    const [editingId, setEditingId] = useState(null);
    const [editForm, setEditForm] = useState(null);
    const [savingId, setSavingId] = useState(null);
    const [portfolioRisk, setPortfolioRisk] = useState(null);
    const [profileChecklist, setProfileChecklist] = useState([]);

    const loadTrades = () => {
        setStatus('loading');
        Promise.all([
            fetchManagedTradeStatuses(),
            fetchManagedTrades(),
            fetchPortfolioRisk(),
            fetchProfileDocumentChecklist().catch(() => []),
        ])
            .then(([tradeStatuses, tradeSettings, portfolio, checklist]) => {
                const settingsById = new Map(tradeSettings.map((trade) => [trade.id, trade]));
                setTrades(tradeStatuses.map((tradeStatus) => ({
                    ...tradeStatus,
                    ...(settingsById.get(tradeStatus.tradeId) ?? {}),
                })));
                setPortfolioRisk(portfolio);
                setProfileChecklist(checklist);
                setStatus('success');
            })
            .catch(() => {
                setStatus('error');
            });
    };

    useEffect(() => {
        if (!auth) {
            navigate('/login', { replace: true, state: { from: '/trades' } });
            return;
        }
        loadTrades();
    }, [auth, navigate]);

    if (!auth) {
        return null;
    }

    const openAnalysis = (trade) => {
        navigate('/dashboard', { state: toDashboardState(trade) });
    };

    const handleRefreshStatuses = async () => {
        setStatus('loading');
        try {
            await refreshManagedTradeStatuses();
            loadTrades();
        } catch {
            setStatus('error');
        }
    };

    const handleDelete = async (event, trade) => {
        event.stopPropagation();
        if (!window.confirm('\uC774 \uAC70\uB798\uB97C \uC0AD\uC81C\uD560\uAE4C\uC694?')) {
            return;
        }

        try {
            await deleteManagedTrade(trade.tradeId);
            setTrades((current) => current.filter((item) => item.tradeId !== trade.tradeId));
        } catch {
            window.alert('\uAC70\uB798 \uC0AD\uC81C\uC5D0 \uC2E4\uD328\uD588\uC2B5\uB2C8\uB2E4.');
        }
    };

    const handleEditStart = (event, trade) => {
        event.stopPropagation();
        setEditingId(trade.tradeId);
        setEditForm({
            trade_type: trade.tradeType,
            country: trade.country,
            currency: trade.currency,
            trade_amount: String(trade.tradeAmount ?? ''),
            settlement_date: trade.settlementDate,
            target_rate: String(trade.targetRate ?? ''),
            warning_rate: String(trade.warningRate ?? ''),
            loss_limit_krw: String(trade.lossLimitKrw ?? ''),
            alert_enabled: trade.alertEnabled ?? true,
            has_contract: trade.hasContract ?? true,
            has_letter_of_credit: trade.hasLetterOfCredit ?? false,
            settlement_date_confirmed: trade.settlementDateConfirmed ?? true,
            sme: trade.sme ?? true,
            payment_method_confirmed: trade.paymentMethodConfirmed ?? true,
            repeat_trade: trade.repeatTrade ?? false,
            buyer_credit_stable: trade.buyerCreditStable ?? true,
            collateral_available: trade.collateralAvailable ?? false,
        });
    };

    const handleEditChange = (event) => {
        const { name, value, type, checked } = event.target;
        let nextValue = type === 'checkbox' ? checked : value;
        if (NUMBER_FIELDS.has(name)) {
            nextValue = normalizeNumberInput(value, DECIMAL_FIELDS.has(name));
        }
        setEditForm((current) => ({ ...current, [name]: nextValue }));
    };

    const handleEditCancel = (event) => {
        event.stopPropagation();
        setEditingId(null);
        setEditForm(null);
    };

    const handleEditSave = async (event, trade) => {
        event.stopPropagation();
        if (!editForm) {
            return;
        }

        setSavingId(trade.tradeId);
        try {
            await updateManagedTrade(trade.tradeId, editForm);
            setEditingId(null);
            setEditForm(null);
            loadTrades();
        } catch {
            window.alert('거래 수정에 실패했습니다.');
        } finally {
            setSavingId(null);
        }
    };

    return (
        <Wrapper>
            <HeaderRow>
                <div>
                    <Title>내 거래 환율 모니터</Title>
                    <SubTitle>등록한 거래의 환율 상태를 확인하고 다시 분석할 수 있습니다.</SubTitle>
                </div>
                <ButtonGroup>
                    <OutlineButton type="button" onClick={handleRefreshStatuses}>상태 갱신</OutlineButton>
                    <PrimaryButton type="button" onClick={() => navigate('/new')}>거래 등록</PrimaryButton>
                </ButtonGroup>
            </HeaderRow>

            {status === 'loading' && <MutedText>거래 현황을 불러오는 중입니다.</MutedText>}
            {status === 'error' && <MutedText>거래 현황을 불러오지 못했습니다.</MutedText>}
            {status === 'success' && trades.length === 0 && (
                <EmptyBox>
                    <strong>아직 등록된 거래가 없습니다.</strong>
                    <span>홈에서 첫 거래를 등록하면 이곳에서 계속 관리할 수 있습니다.</span>
                </EmptyBox>
            )}

            {status === 'success' && portfolioRisk?.tradeCount > 0 && (
                <PortfolioCard>
                    <PortfolioTop>
                        <div>
                            <CardLabel>포트폴리오 순노출</CardLabel>
                            <PortfolioAmount>{formatKrw(portfolioRisk.totalNetExposureKrw)}</PortfolioAmount>
                        </div>
                        <PortfolioBadge>
                            자연 헤지 {portfolioRisk.naturalHedgeReductionPct}%
                        </PortfolioBadge>
                    </PortfolioTop>
                    <PortfolioSummary>{portfolioRisk.summary}</PortfolioSummary>
                    <PortfolioMetrics>
                        <Metric>
                            <span>총 노출</span>
                            <strong>{formatKrw(portfolioRisk.totalGrossExposureKrw)}</strong>
                        </Metric>
                        <Metric>
                            <span>상쇄 효과</span>
                            <strong>{formatKrw(portfolioRisk.naturalHedgeReductionKrw)}</strong>
                        </Metric>
                    </PortfolioMetrics>
                    <CurrencyExposureList>
                        {(portfolioRisk.currencyExposures ?? []).map((exposure) => (
                            <CurrencyExposureRow key={exposure.currency}>
                                <strong>{exposure.currency}</strong>
                                <span>
                                    순노출 {Number(Math.abs(exposure.netAmount)).toLocaleString()} · {formatKrw(exposure.netExposureKrw)}
                                </span>
                            </CurrencyExposureRow>
                        ))}
                    </CurrencyExposureList>
                </PortfolioCard>
            )}

            <TradeList>
                {trades.map((trade) => {
                    const documentReadiness = calculateDocumentReadinessForTrade(
                        trade,
                        profileChecklist,
                        tradeFinanceProducts
                    );

                    return (
                    <TradeCard key={trade.tradeId} $status={trade.status} onClick={() => openAnalysis(trade)}>
                        <TradeSummary>
                            <TradeMain>
                                <strong>{trade.country} {trade.tradeType === 'export' ? '수출' : '수입'} · {trade.currency} {Number(trade.tradeAmount).toLocaleString()}</strong>
                                <TradeMeta>결제 {trade.settlementDate} · 현재 {Number(trade.currentRate).toLocaleString()}원 · 변화 {signedKrw(trade.changeFromPreviousKrw)}</TradeMeta>
                            </TradeMain>
                            <CardActions>
                                <StatusBadge $status={trade.status}>{trade.statusLabel}</StatusBadge>
                                <EditButton type="button" onClick={(event) => handleEditStart(event, trade)}>수정</EditButton>
                                <DeleteButton type="button" onClick={(event) => handleDelete(event, trade)}>{'\uC0AD\uC81C'}</DeleteButton>
                            </CardActions>
                        </TradeSummary>
                        <QuickGrid>
                            <Metric><span>예상 원화금액</span><strong>{formatKrw(trade.expectedKrwAmount)}</strong></Metric>
                            <Metric><span>예상 손실</span><strong>{formatKrw(trade.estimatedLossKrw)}</strong></Metric>
                            <Metric><span>목표환율 대비</span><strong>{formatTargetGap(trade.targetGapPct)}</strong></Metric>
                            <Metric>
                                <span>서류 준비율</span>
                                <strong>{documentReadiness.prepared}/{documentReadiness.total} · {documentReadiness.percentage}%</strong>
                            </Metric>
                        </QuickGrid>
                        {editingId === trade.tradeId && editForm && (
                            <EditPanel onClick={(event) => event.stopPropagation()}>
                                <EditGrid>
                                    <EditField>
                                        <span>거래금액</span>
                                        <EditInput name="trade_amount" value={formatNumberInput(editForm.trade_amount)} onChange={handleEditChange} inputMode="numeric" />
                                    </EditField>
                                    <EditField>
                                        <span>결제 예정일</span>
                                        <EditInput name="settlement_date" value={editForm.settlement_date} onChange={handleEditChange} placeholder="YYYY-MM-DD" />
                                    </EditField>
                                    <EditField>
                                        <span>목표환율</span>
                                        <EditInput name="target_rate" value={formatNumberInput(editForm.target_rate)} onChange={handleEditChange} inputMode="decimal" />
                                    </EditField>
                                    <EditField>
                                        <span>주의환율</span>
                                        <EditInput name="warning_rate" value={formatNumberInput(editForm.warning_rate)} onChange={handleEditChange} inputMode="decimal" />
                                    </EditField>
                                    <EditField>
                                        <span>손실한도</span>
                                        <EditInput name="loss_limit_krw" value={formatNumberInput(editForm.loss_limit_krw)} onChange={handleEditChange} inputMode="numeric" />
                                    </EditField>
                                    <AlertToggle>
                                        <input type="checkbox" name="alert_enabled" checked={Boolean(editForm.alert_enabled)} onChange={handleEditChange} />
                                        인앱 알림 사용
                                    </AlertToggle>
                                </EditGrid>
                                <ConditionPanel>
                                    <ConditionTitle>상품 신청 조건</ConditionTitle>
                                    <ConditionGrid>
                                        <ConditionToggle>
                                            <input type="checkbox" name="has_contract" checked={Boolean(editForm.has_contract)} onChange={handleEditChange} />
                                            계약서 보유
                                        </ConditionToggle>
                                        <ConditionToggle>
                                            <input type="checkbox" name="has_letter_of_credit" checked={Boolean(editForm.has_letter_of_credit)} onChange={handleEditChange} />
                                            신용장 보유
                                        </ConditionToggle>
                                        <ConditionToggle>
                                            <input type="checkbox" name="settlement_date_confirmed" checked={Boolean(editForm.settlement_date_confirmed)} onChange={handleEditChange} />
                                            결제 예정일 확정
                                        </ConditionToggle>
                                        <ConditionToggle>
                                            <input type="checkbox" name="sme" checked={Boolean(editForm.sme)} onChange={handleEditChange} />
                                            중소기업
                                        </ConditionToggle>
                                        <ConditionToggle>
                                            <input type="checkbox" name="payment_method_confirmed" checked={Boolean(editForm.payment_method_confirmed)} onChange={handleEditChange} />
                                            결제 방식 확정
                                        </ConditionToggle>
                                        <ConditionToggle>
                                            <input type="checkbox" name="repeat_trade" checked={Boolean(editForm.repeat_trade)} onChange={handleEditChange} />
                                            반복 거래
                                        </ConditionToggle>
                                        <ConditionToggle>
                                            <input type="checkbox" name="buyer_credit_stable" checked={Boolean(editForm.buyer_credit_stable)} onChange={handleEditChange} />
                                            거래처 신용 양호
                                        </ConditionToggle>
                                        <ConditionToggle>
                                            <input type="checkbox" name="collateral_available" checked={Boolean(editForm.collateral_available)} onChange={handleEditChange} />
                                            담보/보증 가능
                                        </ConditionToggle>
                                    </ConditionGrid>
                                </ConditionPanel>
                                <EditActions>
                                    <DeleteButton type="button" onClick={handleEditCancel}>취소</DeleteButton>
                                    <EditButton type="button" onClick={(event) => handleEditSave(event, trade)} disabled={savingId === trade.tradeId}>
                                        {savingId === trade.tradeId ? '저장 중' : '저장'}
                                    </EditButton>
                                </EditActions>
                            </EditPanel>
                        )}
                    </TradeCard>
                    );
                })}
            </TradeList>
        </Wrapper>
    );
}

const STATUS_COLORS = { stable: { bg: 'var(--success-bg)', text: 'var(--success-text)' }, caution: { bg: 'var(--warning-bg)', text: 'var(--warning-text)' }, risk: { bg: 'var(--danger-bg)', text: 'var(--danger-text)' } };

const Wrapper = styled.div`max-width: var(--page-max-width); margin: 0 auto; padding: var(--page-padding);`;
const HeaderRow = styled.div`display: flex; justify-content: space-between; gap: 1rem; align-items: flex-start; margin-bottom: 1.2rem; @media (max-width: 560px) { flex-direction: column; }`;
const Title = styled.h1`font-size: clamp(26px, 5vw, 32px); line-height: 1.2; color: var(--text-h);`;
const SubTitle = styled.p`margin-top: 6px; color: var(--text); font-size: 13px;`;
const ButtonGroup = styled.div`display: flex; gap: 8px; flex-shrink: 0;`;
const OutlineButton = styled.button`border: 1px solid var(--border); border-radius: var(--radius-button); background: var(--bg); color: var(--text-h); padding: 8px 11px; cursor: pointer;`;
const PrimaryButton = styled(OutlineButton)`border-color: var(--accent); background: var(--accent); color: white;`;
const MutedText = styled.p`font-size: 13px; color: var(--text);`;
const EmptyBox = styled.div`border: 1px solid var(--border); border-radius: var(--radius-card); padding: 1rem; color: var(--text); background: var(--bg-surface); strong, span { display: block; } strong { color: var(--text-h); margin-bottom: 4px; }`;
const PortfolioCard = styled.section`border: 1px solid var(--border); border-radius: var(--radius-card); padding: 1rem; margin-bottom: 0.75rem; background: var(--bg);`;
const PortfolioTop = styled.div`display: flex; align-items: flex-start; justify-content: space-between; gap: 0.75rem;`;
const CardLabel = styled.p`font-size: 12px; color: var(--text); margin-bottom: 4px;`;
const PortfolioAmount = styled.strong`display: block; color: var(--text-h); font-size: 22px; line-height: 1.25;`;
const PortfolioBadge = styled.span`display: inline-flex; align-items: center; justify-content: center; height: 28px; padding: 0 10px; border-radius: 999px; background: var(--success-bg); color: var(--success-text); font-size: 12px; font-weight: 700; white-space: nowrap;`;
const PortfolioSummary = styled.p`margin-top: 8px; color: var(--text-h); font-size: 13px; line-height: 1.5;`;
const PortfolioMetrics = styled.div`display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; margin-top: 10px; @media (max-width: 560px) { grid-template-columns: 1fr; }`;
const CurrencyExposureList = styled.div`display: grid; gap: 6px; margin-top: 10px;`;
const CurrencyExposureRow = styled.div`display: flex; justify-content: space-between; gap: 8px; border: 1px solid var(--border); border-radius: var(--radius-button); padding: 8px; font-size: 12px; strong { color: var(--text-h); } span { color: var(--text); text-align: right; }`;
const TradeList = styled.div`display: grid; gap: 0.6rem;`;
const TradeCard = styled.div`width: 100%; text-align: left; border: 1px solid var(--border); border-left: 4px solid ${(props) => STATUS_COLORS[props.$status]?.text ?? 'var(--border)'}; border-radius: var(--radius-card); padding: 0.75rem; background: var(--bg); cursor: pointer; &:hover { border-color: ${(props) => STATUS_COLORS[props.$status]?.text ?? 'var(--accent)'}; }`;
const TradeSummary = styled.div`display: flex; align-items: flex-start; justify-content: space-between; gap: 0.75rem;`;
const TradeMain = styled.div`min-width: 0; strong { display: block; color: var(--text-h); font-size: 14px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }`;
const TradeMeta = styled.p`margin-top: 4px; color: var(--text); font-size: 12px;`;
const CardActions = styled.div`display: flex; align-items: center; gap: 6px; flex-shrink: 0;`;
const StatusBadge = styled.span`display: inline-flex; align-items: center; justify-content: center; min-width: 54px; height: 28px; box-sizing: border-box; font-family: inherit; font-size: 12px; font-weight: 700; line-height: 1; padding: 0 10px; border-radius: 999px; background: ${(props) => STATUS_COLORS[props.$status]?.bg ?? 'var(--bg-surface)'}; color: ${(props) => STATUS_COLORS[props.$status]?.text ?? 'var(--text)'}; white-space: nowrap; vertical-align: middle;`;
const DeleteButton = styled.button`appearance: none; display: inline-flex; align-items: center; justify-content: center; min-width: 54px; height: 28px; box-sizing: border-box; border: 1px solid var(--border); border-radius: 999px; background: var(--bg); color: var(--text); font-family: inherit; font-size: 12px; font-weight: 700; line-height: 1; padding: 0 10px; cursor: pointer; white-space: nowrap; vertical-align: middle; &:hover { border-color: var(--danger-text); color: var(--danger-text); }`;
const EditButton = styled(DeleteButton)`&:hover { border-color: var(--accent); color: var(--accent); } &:disabled { cursor: wait; opacity: 0.6; }`;
const QuickGrid = styled.div`display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 8px; margin-top: 8px; @media (max-width: 760px) { grid-template-columns: repeat(2, minmax(0, 1fr)); } @media (max-width: 560px) { grid-template-columns: 1fr; }`;
const Metric = styled.div`border: 1px solid var(--border); border-radius: var(--radius-button); padding: 7px 8px; span { display: block; color: var(--text); font-size: 11px; } strong { display: block; margin-top: 2px; color: var(--text-h); font-size: 12px; }`;
const EditPanel = styled.div`margin-top: 10px; border: 1px solid var(--border); border-radius: var(--radius-card); background: var(--bg-surface); padding: 10px;`;
const EditGrid = styled.div`display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; @media (max-width: 720px) { grid-template-columns: 1fr; }`;
const EditField = styled.label`display: grid; gap: 5px; span { color: var(--text); font-size: 11px; font-weight: 700; }`;
const EditInput = styled.input`width: 100%; border: 1px solid var(--border); border-radius: var(--radius-button); background: var(--bg); color: var(--text-h); font-size: 13px; padding: 9px 10px; outline: none; &:focus { border-color: var(--accent); }`;
const AlertToggle = styled.label`display: flex; align-items: center; gap: 8px; color: var(--text-h); font-size: 13px; font-weight: 700; padding-top: 18px; input { width: 16px; height: 16px; accent-color: var(--accent); }`;
const ConditionPanel = styled.div`margin-top: 10px; border-top: 1px solid var(--border); padding-top: 10px;`;
const ConditionTitle = styled.p`color: var(--text); font-size: 11px; font-weight: 700; margin-bottom: 8px;`;
const ConditionGrid = styled.div`display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 7px; @media (max-width: 820px) { grid-template-columns: repeat(2, minmax(0, 1fr)); } @media (max-width: 520px) { grid-template-columns: 1fr; }`;
const ConditionToggle = styled.label`display: flex; align-items: center; gap: 7px; min-height: 32px; border: 1px solid var(--border); border-radius: var(--radius-button); background: var(--bg); color: var(--text-h); font-size: 12px; font-weight: 700; padding: 0 9px; input { width: 15px; height: 15px; accent-color: var(--accent); }`;
const EditActions = styled.div`display: flex; justify-content: flex-end; gap: 6px; margin-top: 10px;`;
