import { useState } from "react";
import { getUserName, isAuthenticated, logout, redirectToRoleHome } from "../Auth";

interface NavItem {
    label: string;
    href: string;
}

interface TopBarProps {
    navItems?: NavItem[];
}

export default function TopBar({ navItems = [] }: TopBarProps) {
    const [showDropdown, setShowDropdown] = useState(false);
    const isLoggedIn = isAuthenticated();
    const username = getUserName();

    const handleLogout = async () => {
        await logout();
    };

    const renderTitle = () => (
        <h1 
            onClick={redirectToRoleHome}
            style={{
                margin: 0,
                fontSize: '24px',
                fontWeight: 'bold',
                color: '#007bff',
                cursor: 'pointer',
                transition: 'opacity 0.2s ease'
            }}
            onMouseEnter={(e) => {
                e.currentTarget.style.opacity = '0.8';
            }}
            onMouseLeave={(e) => {
                e.currentTarget.style.opacity = '1';
            }}
        >
            8AM-Express
        </h1>
    );

    const renderNavItems = () => {
        if (navItems.length === 0) return null;
        
        return (
            <nav style={{ display: 'flex', gap: '16px' }}>
                {navItems.map((item, index) => (
                    <a
                        key={index}
                        href={item.href}
                        style={{
                            textDecoration: 'none',
                            color: '#495057',
                            fontWeight: '500',
                            padding: '8px 12px',
                            borderRadius: '4px',
                            transition: 'background-color 0.2s'
                        }}
                        onMouseEnter={(e) => {
                            e.currentTarget.style.backgroundColor = '#e9ecef';
                        }}
                        onMouseLeave={(e) => {
                            e.currentTarget.style.backgroundColor = 'transparent';
                        }}
                    >
                        {item.label}
                    </a>
                ))}
            </nav>
        );
    };

    const renderUser = () => {
        if (!isLoggedIn || !username) return null;

        return (
            <div style={{ position: 'relative' }}>
                <button
                    onClick={() => setShowDropdown(!showDropdown)}
                    style={{
                        background: 'none',
                        border: '1px solid #dee2e6',
                        borderRadius: '4px',
                        padding: '8px 16px',
                        cursor: 'pointer',
                        display: 'flex',
                        alignItems: 'center',
                        gap: '8px',
                        fontSize: '14px',
                        color: '#495057'
                    }}
                >
                    <span>{username}</span>
                    <span style={{ fontSize: '12px' }}>▼</span>
                </button>

                {showDropdown && (
                    <div style={{
                        position: 'absolute',
                        top: '100%',
                        right: 0,
                        marginTop: '4px',
                        backgroundColor: 'white',
                        border: '1px solid #dee2e6',
                        borderRadius: '4px',
                        boxShadow: '0 2px 8px rgba(0,0,0,0.1)',
                        minWidth: '120px',
                        zIndex: 1000
                    }}>
                        <button
                            onClick={handleLogout}
                            style={{
                                width: '100%',
                                background: 'none',
                                border: 'none',
                                padding: '12px 16px',
                                textAlign: 'left',
                                cursor: 'pointer',
                                fontSize: '14px',
                                color: '#dc3545',
                                borderBottom: '1px solid #f8f9fa'
                            }}
                            onMouseEnter={(e) => {
                                e.currentTarget.style.backgroundColor = '#f8f9fa';
                            }}
                            onMouseLeave={(e) => {
                                e.currentTarget.style.backgroundColor = 'white';
                            }}
                        >
                            Logout
                        </button>
                    </div>
                )}
            </div>
        );
    };

    return (
        <div style={{
            backgroundColor: '#f8f9fa',
            borderBottom: '1px solid #dee2e6',
            padding: '12px 20px',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            position: 'relative'
        }}>
            {/* Left side - App title and nav items */}
            <div style={{ display: 'flex', alignItems: 'center', gap: '24px' }}>
                {renderTitle()}
                {renderNavItems()}
            </div>

            {/* Right side - User dropdown */}
            {renderUser()}
        </div>
    );
}
