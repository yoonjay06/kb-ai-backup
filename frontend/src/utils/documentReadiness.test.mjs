import assert from 'node:assert/strict';
import test from 'node:test';
import { calculateDocumentReadinessForTrade } from './documentReadiness.js';

const products = [
    {
        id: 'export-bill',
        trade_type: 'export',
        document_checklist: ['계약서', '상업송장'],
    },
    {
        id: 'import-lc',
        trade_type: 'import',
        document_checklist: ['수입계약서'],
    },
    {
        id: 'fx-insurance',
        trade_type: 'both',
        document_checklist: ['사업자등록증'],
    },
];

test('calculates document readiness for trade-specific and common products', () => {
    const result = calculateDocumentReadinessForTrade(
        { tradeType: 'export' },
        [
            { productKey: 'export-bill', documentName: '계약서', checked: true },
            { productKey: 'export-bill', documentName: '상업송장', checked: false },
            { productKey: 'fx-insurance', documentName: '사업자등록증', checked: true },
            { productKey: 'import-lc', documentName: '수입계약서', checked: true },
        ],
        products
    );

    assert.deepEqual(result, {
        prepared: 2,
        total: 3,
        percentage: 67,
    });
});

test('returns zero progress when no products apply', () => {
    const result = calculateDocumentReadinessForTrade({ tradeType: 'export' }, [], []);

    assert.deepEqual(result, {
        prepared: 0,
        total: 0,
        percentage: 0,
    });
});
