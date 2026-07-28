import assert from 'node:assert/strict';
import test from 'node:test';
import { prepareReportLines } from './reportFormatting.js';

test('removes duplicated action section and renumbers report headings', () => {
    const lines = prepareReportLines(`
### 1. 핵심 요약
요약 내용
### 2. 환율 리스크 판단
판단 내용
### 3. 추천 헤지 전략
전략 내용
### 4. 오늘 할 일
* 현재 환율 확인
* 서류 확인
### 5. 추천 상품
상품 내용
### 6. 유의사항
유의사항 내용
`);

    assert.deepEqual(lines, [
        '1. 핵심 요약',
        '요약 내용',
        '2. 환율 리스크 판단',
        '판단 내용',
        '3. 추천 헤지 전략',
        '전략 내용',
        '4. 추천 상품',
        '상품 내용',
        '5. 유의사항',
        '유의사항 내용',
    ]);
});

test('keeps existing report numbering when action section is absent', () => {
    const lines = prepareReportLines(`
1. 핵심 요약
요약
2. 유의사항
주의
`);

    assert.deepEqual(lines, [
        '1. 핵심 요약',
        '요약',
        '2. 유의사항',
        '주의',
    ]);
});

test('strips markdown bold markers from body lines', () => {
    const lines = prepareReportLines(`
1. 핵심 요약
* **현재 환율:** 1,480원
`);

    assert.deepEqual(lines, [
        '1. 핵심 요약',
        '현재 환율: 1,480원',
    ]);
});
