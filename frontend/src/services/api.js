// src/services/api.js
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL;

export async function fetchTradeRiskConsult(formData) {
    const response = await fetch(`${API_BASE_URL}/api/trade-risk-consult`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(formData),
    });
    if (!response.ok) throw new Error('요청 실패');
    return response.json();
}