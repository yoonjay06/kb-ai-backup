// src/components/Layout/Header.jsx
import { Link, useLocation, useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import LogoMark from '../LogoMark';
import { clearStoredAuth, getStoredAuth } from '../../services/api';

const NAV_ITEMS = [
    { label: '홈', to: '/' },
    { label: '내 거래', to: '/trades' },
    { label: '상품안내', to: '/products' },
];

export default function Header() {
    const location = useLocation();
    const navigate = useNavigate();
    const auth = getStoredAuth();

    const handleLogout = () => {
        clearStoredAuth();
        navigate('/login');
    };

    return (
        <Wrapper>
            <Inner>
                <Brand to="/">
                    <LogoMark size={26} />
                    <Wordmark>Tradeon</Wordmark>
                </Brand>
                <Nav>
                    {NAV_ITEMS.map((item) => (
                        <NavLink key={item.to} to={item.to} $active={location.pathname === item.to || (item.to !== '/' && location.pathname.startsWith(item.to))}>
                            {item.label}
                        </NavLink>
                    ))}
                    {auth ? (
                        <>
                            <UserText>{auth.role === 'ADMIN' ? '관리자' : auth.displayName}</UserText>
                            <AuthButton type="button" onClick={handleLogout}>로그아웃</AuthButton>
                        </>
                    ) : (
                        <NavLink to="/login" $active={location.pathname === '/login' || location.pathname === '/register'}>로그인</NavLink>
                    )}
                </Nav>
            </Inner>
        </Wrapper>
    );
}

const Wrapper = styled.header`
    border-bottom: 1px solid var(--border);
`;

const Inner = styled.div`
    max-width: var(--page-max-width);
    margin: 0 auto;
    padding: 0.9rem var(--page-padding-x);
    display: flex;
    align-items: center;
    justify-content: space-between;
`;

const Brand = styled(Link)`
    display: flex;
    align-items: center;
    gap: 8px;
    text-decoration: none;
`;

const Wordmark = styled.span`
    font-size: clamp(14px, 3.5vw, 16px);
    font-weight: 600;
    color: var(--text-h);

    @media (max-width: 360px) {
        display: none;
    }
`;

const Nav = styled.nav`
    display: flex;
    align-items: center;
    gap: clamp(0.75rem, 3vw, 1.25rem);
`;

const NavLink = styled(Link)`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 26px;
    box-sizing: border-box;
    font-size: clamp(12px, 3vw, 13px);
    font-weight: 500;
    text-decoration: none;
    white-space: nowrap;
    color: ${(props) => (props.$active ? 'var(--text-h)' : 'var(--text)')};
    border-bottom: 2px solid ${(props) => (props.$active ? 'var(--accent)' : 'transparent')};
    padding-bottom: 2px;
`;

const UserText = styled.span`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 26px;
    box-sizing: border-box;
    font-size: 12px;
    color: var(--text-h);
    white-space: nowrap;
    border-bottom: 2px solid transparent;
    padding-bottom: 2px;
`;

const AuthButton = styled.button`
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 26px;
    box-sizing: border-box;
    border: none;
    border-bottom: 2px solid transparent;
    background: none;
    color: var(--text);
    cursor: pointer;
    font-size: 12px;
    padding: 0 0 2px;
    white-space: nowrap;

    &:hover {
        color: var(--text-h);
    }
`;
