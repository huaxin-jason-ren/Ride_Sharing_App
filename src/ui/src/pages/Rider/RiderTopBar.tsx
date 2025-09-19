import React from 'react';
import TopBar from '../../components/TopBar';

export default function RiderTopBar() {
    const navItems = [
        { label: 'Request Ride', href: '/rider/request-ride' }
    ];

    return <TopBar navItems={navItems} />;
}


