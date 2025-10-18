import React from 'react';
import TopBar from '../../components/TopBar';

export default function DriverTopBar() {
    const navItems = [
        { label: 'Rides', href: '/driver/rides' },
        { label: 'Schedule', href: '/driver/schedule' },
        { label: 'History', href: '/driver/history' },
        { label: 'Wallet', href: '/driver/wallet' }
    ];

    return <TopBar navItems={navItems} />;
}


