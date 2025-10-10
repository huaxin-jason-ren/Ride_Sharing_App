import React from 'react';
import TopBar from '../../components/TopBar';

export default function RiderTopBar() {
    const navItems = [
        { label: 'Request Ride', href: '/rider/request-ride' },
        { label: 'Wallet', href: '/wallet' }
    ];

    return <TopBar navItems={navItems} />;
}


