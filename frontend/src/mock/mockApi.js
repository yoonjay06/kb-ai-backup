// src/mock/mockApi.js
import { mockTradeRiskResponse } from './mockTradeRisk';

/**
 * 실제 API가 준비되기 전까지 사용하는 mock 호출 함수.
 * 실제 네트워크 요청처럼 지연시간(1.2초)을 흉내내고,
 * forceError를 true로 주면 실패 케이스도 테스트할 수 있음.
 */
export function mockFetchTradeRiskConsult(formData, { forceError = false } = {}) {
    return new Promise((resolve, reject) => {
        setTimeout(() => {
            if (forceError) {
                reject(new Error('환율 데이터를 불러오지 못했어요. 잠시 후 다시 시도해주세요.'));
                return;
            }
            resolve(mockTradeRiskResponse);
        }, 1200);
    });
}