// src/components/Layout/Header.jsx
import { useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import styled from 'styled-components';
import LogoMark from '../LogoMark';
import { clearStoredAuth, getStoredAuth } from '../../services/api';

const NAV_ITEMS = [
    { label: '홈', to: '/' },
    { label: '상품안내', to: '/products' },
];

export default function Header() {
    const location = useLocation();
    const navigate = useNavigate();
    const auth = getStoredAuth();
    const [menuOpen, setMenuOpen] = useState(false);

    const handleLogout = () => {
        setMenuOpen(false);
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
                        <NavLink key={item.to} to={item.to} $active={location.pathname === item.to}>
                            {item.label}
                        </NavLink>
                    ))}

                    {auth ? (
                        <ProfileWrapper>
                            <ProfileButton type="button" onClick={() => setMenuOpen((open) => !open)}>
                                프로필
                            </ProfileButton>
                            {menuOpen && (
                                <Dropdown>
                                    <DropdownName>
                                        {auth.role === 'ADMIN' ? '관리자' : auth.displayName}님
                                    </DropdownName>
                                    <DropdownLink to="/alerts" onClick={() => setMenuOpen(false)}>
                                        알림함
                                    </DropdownLink>
                                    <DropdownLink to="/profile/checklist" onClick={() => setMenuOpen(false)}>
                                        서류 체크리스트
                                    </DropdownLink>
                                    <DropdownButton type="button" onClick={handleLogout}>
                                        로그아웃
                                    </DropdownButton>
                                </Dropdown>
                            )}
                        </ProfileWrapper>
                    ) : (
                        <NavLink
                            to="/login"
                            $active={location.pathname === '/login' || location.pathname === '/register'}
                        >
                            로그인
                        </NavLink>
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
    line-height: 1.2;
    text-decoration: none;
    white-space: nowrap;
    color: ${(props) => (props.$active ? 'var(--text-h)' : 'var(--text)')};
    border-bottom: 2px solid ${(props) => (props.$active ? 'var(--accent)' : 'transparent')};
    padding-bottom: 2px;
`;

const ProfileWrapper = styled.div`
    position: relative;
    display: inline-flex;
    align-items: center;
`;

const ProfileButton = styled.button`
    appearance: none;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 26px;
    box-sizing: border-box;
    padding: 0 0 2px;
    border: none;
    border-bottom: 2px solid transparent;
    border-radius: 0;
    background: transparent;
    color: var(--text);
    font-family: inherit;
    font-size: clamp(12px, 3vw, 13px);
    font-weight: 500;
    line-height: 1.2;
    white-space: nowrap;
    cursor: pointer;

    &:hover {
        color: var(--text-h);
        border-bottom-color: var(--accent);
    }
`;

const Dropdown = styled.div`
    position: absolute;
    top: calc(100% + 8px);
    right: 0;
    min-width: 140px;
    background: var(--bg);
    border: 1px solid var(--border);
    border-radius: var(--radius-card);
    padding: 0.75rem;
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
    z-index: 20;
`;

const DropdownName = styled.p`
    font-size: 12px;
    font-weight: 600;
    color: var(--text-h);
    margin-bottom: 8px;
`;

const DropdownLink = styled(Link)`
    display: block;
    width: 100%;
    text-align: left;
    text-decoration: none;
    color: var(--text);
    font-size: 12px;
    padding: 6px 0;

    &:hover {
        color: var(--accent);
    }
`;

const DropdownButton = styled.button`
    width: 100%;
    text-align: left;
    border: none;
    background: none;
    color: var(--text);
    font-size: 12px;
    padding: 6px 0;
    cursor: pointer;

    &:hover {
        color: var(--danger-text);
    }
`;
