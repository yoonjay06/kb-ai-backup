// src/components/Layout/Footer.jsx
import styled from 'styled-components';

export default function Footer() {
    return (
        <Wrapper>
            <Inner>
                <Badge>2026 KB AI Challenge 참가작</Badge>
                <Disclaimer>
                    본 서비스에서 제공하는 정보는 참고용이며, 실제 금융 의사결정 시에는
                    전문가 상담을 권장합니다.
                </Disclaimer>
            </Inner>
        </Wrapper>
    );
}

const Wrapper = styled.footer`
    border-top: 1px solid var(--border);
    margin-top: auto;
`;

const Inner = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: 1.5rem var(--page-padding-x) 2rem;
    text-align: center;
`;

const Badge = styled.p`
    display: inline-block;
    font-size: 12px;
    font-weight: 500;
    color: var(--accent-text);
    background: var(--accent);
    padding: 4px 12px;
    border-radius: 999px;
    margin-bottom: 10px;
`;

const Disclaimer = styled.p`
    font-size: clamp(11px, 3vw, 12px);
    color: var(--text);
    line-height: 1.6;
    max-width: 400px;
    margin: 0 auto;
`;