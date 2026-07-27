import assert from 'node:assert/strict';
import {
    findTradeFinanceProduct,
    mergeTradeFinanceProduct,
    tradeFinanceProductPath,
} from './tradeFinanceProducts.js';

const lcProduct = findTradeFinanceProduct('\uC218\uC785\uC2E0\uC6A9\uC7A5LC\uAC1C\uC124');
assert.equal(lcProduct.name, '\uC218\uC785\uC2E0\uC6A9\uC7A5(L/C) \uAC1C\uC124');

const sparseRecommendation = mergeTradeFinanceProduct({
    id: undefined,
    name: '\uD658\uBCC0\uB3D9\uBCF4\uD5D8',
    category: undefined,
    document_checklist: [],
});
assert.equal(sparseRecommendation.id, 'fx-insurance');
assert.equal(sparseRecommendation.category, '\uD658\uD5E4\uC9C0');
assert.ok(sparseRecommendation.document_checklist.length > 0);

const contextualRecommendation = mergeTradeFinanceProduct({
    id: 1,
    name: '\uC218\uCD9C\uD658\uC5B4\uC74C\uB9E4\uC785',
    application_likelihood: '\uC870\uAC74 \uCD94\uAC00 \uD544\uC694',
    missing_conditions: ['\uC0C1\uC5C5\uC1A1\uC7A5'],
    document_checklist: ['\uC0C1\uC5C5\uC1A1\uC7A5'],
});
const catalogExportBill = findTradeFinanceProduct('export-bill-purchase');
assert.equal(contextualRecommendation.id, 'export-bill-purchase');
assert.equal(contextualRecommendation.recommendation_id, 1);
assert.equal(contextualRecommendation.application_likelihood, '\uC870\uAC74 \uCD94\uAC00 \uD544\uC694');
assert.deepEqual(contextualRecommendation.missing_conditions, ['\uC0C1\uC5C5\uC1A1\uC7A5']);
assert.ok(contextualRecommendation.recommended_for.length > 0);
assert.deepEqual(contextualRecommendation.document_checklist, catalogExportBill.document_checklist);

assert.equal(tradeFinanceProductPath({ name: '\uC218\uC785\uC2E0\uC6A9\uC7A5(L/C) \uAC1C\uC124' }), '/product/import-lc');
assert.equal(
    tradeFinanceProductPath({ id: 5, name: '\uC218\uC785\uC2E0\uC6A9\uC7A5(L/C) \uAC1C\uC124' }, 12),
    '/product/import-lc?tradeId=12'
);

console.log('trade finance product tests passed');
