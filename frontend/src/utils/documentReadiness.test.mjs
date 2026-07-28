import assert from 'node:assert/strict';
import test from 'node:test';
import { calculateDocumentReadinessForProduct } from './documentReadiness.js';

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

test('calculates document readiness for a single product', () => {
    const result = calculateDocumentReadinessForProduct(
        products[0],
        [
            { productKey: 'export-bill', documentName: '계약서', checked: true },
            { productKey: 'export-bill', documentName: '상업송장', checked: false },
        ]
    );

    assert.deepEqual(result, {
        prepared: 1,
        total: 2,
        percentage: 50,
    });
});

test('returns zero progress when product has no checklist', () => {
    const result = calculateDocumentReadinessForProduct({ id: 'empty', document_checklist: [] }, []);

    assert.deepEqual(result, {
        prepared: 0,
        total: 0,
        percentage: 0,
    });
});
