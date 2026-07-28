import assert from 'node:assert/strict';
import test from 'node:test';
import { getHedgeBadgeText } from './hedgeRecommendation.js';

test('uses volatility hedge ratio when there is no managed trade status', () => {
    assert.equal(getHedgeBadgeText(null, 20), '20% 헤지 검토');
});

test('uses monitoring label for stable managed trades', () => {
    assert.equal(getHedgeBadgeText({ status: 'stable' }, 20), '모니터링 중심');
});

test('uses partial hedge label for caution managed trades', () => {
    assert.equal(getHedgeBadgeText({ status: 'caution' }, 20), '40% 부분 헤지 검토');
});

test('uses active hedge label for risky managed trades', () => {
    assert.equal(getHedgeBadgeText({ status: 'risk' }, 20), '70~80% 적극 헤지 검토');
});
