// src/components/LogoMark.jsx

export default function LogoMark({ size = 32 }) {
    return (
        <svg
            width={size}
            height={size}
            viewBox="0 0 80 80"
            fill="none"
            role="img"
            aria-label="Tradeon 로고"
        >
            <path
                d="M 60 24 A 24 24 0 1 1 12 48"
                fill="none"
                stroke="var(--accent)"
                strokeWidth="7"
                strokeLinecap="round"
            />
            <line
                x1="40"
                y1="4"
                x2="40"
                y2="30"
                stroke="var(--text-h)"
                strokeWidth="7"
                strokeLinecap="round"
            />
        </svg>
    );
}