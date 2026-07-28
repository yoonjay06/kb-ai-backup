import assert from 'node:assert/strict';
import test from 'node:test';
import {
    getManagedTradeHedgeScenarios,
    getManagedTradeRiskPlan,
    getManagedTradeStrategies,
    getManagedTradeSupplementReport,
} from './managedTradeRecommendations.js';

test('keeps fallback strategies when there is no managed trade status', () => {
    const fallback = ['일일 환율 모니터링'];

    assert.deepEqual(getManagedTradeStrategies(null, fallback), fallback);
});

test('uses status-based strategies for risky managed trades', () => {
    const strategies = getManagedTradeStrategies({ status: 'risk' }, ['일일 환율 모니터링']);

    assert.equal(strategies[0], '손실한도 초과 여부를 내부 담당자에게 공유');
    assert.match(strategies[1], /선물환/);
});

test('uses status-based risk plan for caution managed trades', () => {
    const plan = getManagedTradeRiskPlan({ status: 'caution' }, 'export', []);

    assert.equal(plan[0].phase, '즉시');
    assert.equal(plan[0].priority, 'high');
    assert.match(plan[2].action, /수출/);
});

test('uses status-based hedge ratios for risky managed trades', () => {
    const scenarios = getManagedTradeHedgeScenarios(
        { status: 'risk' },
        [{ label: '무헤지', hedge_ratio_pct: 0, worst_case_krw: -1000000, best_case_krw: 1000000 }],
        500000,
        700000
    );

    assert.deepEqual(scenarios.map((scenario) => scenario.hedge_ratio_pct), [0, 70, 80, null]);
    assert.equal(scenarios[1].worst_case_krw, -300000);
});

test('keeps zero hedge scenario amounts when there is no measurable exposure', () => {
    const scenarios = getManagedTradeHedgeScenarios({ status: 'stable' }, [], 0, 0);

    assert.equal(scenarios[0].worst_case_krw, 0);
    assert.equal(scenarios[0].best_case_krw, 0);
    assert.equal(scenarios[1].worst_case_krw, 0);
    assert.equal(scenarios[1].best_case_krw, 0);
});

test('builds a managed trade supplement report instead of repeating the fallback report', () => {
    const report = getManagedTradeSupplementReport({
        managedStatus: { status: 'caution' },
        fallbackReport: 'fallback report',
        tradeType: 'import',
        currency: 'USD',
        currentRate: 1480,
        targetLossKrw: 3000000,
        varExposureKrw: 1200000,
        products: [{ name: '환변동보험' }],
    });

    assert.match(report, /주의 구간/);
    assert.match(report, /3,000,000원/);
    assert.match(report, /환변동보험/);
});
