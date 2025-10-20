import React from 'react';
import TopBar from '../../components/TopBar';

export default function RiderTopBar() {
    const navItems = [
        { label: 'Request Ride', href: '/rider/request-ride' },
        { label: 'History', href: '/rider/history' },
        { label: 'Wallet', href: '/rider/wallet' }
    ];

    return <TopBar navItems={navItems} />;
}


