import React from 'react';
import { Link } from 'react-router-dom';

export default function TopBar() {
    return (
        <div style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            padding: '12px 16px',
            borderBottom: '1px solid #e0e0e0',
            backgroundColor: '#ffffff',
            marginBottom: '16px'
        }}>
            <div style={{ display: 'flex', gap: '16px', alignItems: 'center' }}>
                <Link to="/driver/rides" style={{ textDecoration: 'none', color: '#1976d2', fontWeight: 600 }}>
                    Rides
                </Link>
                <Link to="/driver/history" style={{ textDecoration: 'none', color: '#1976d2', fontWeight: 600 }}>
                    Ride History
                </Link>
                <Link to="/driver/schedule" style={{ textDecoration: 'none', color: '#1976d2', fontWeight: 600 }}>
                    Schedule
                </Link>
            </div>
            <div style={{ display: 'flex', gap: '12px', alignItems: 'center' }}>
                <span style={{ color: '#424242' }}>Driver's Name</span>
                <button
                    onClick={() => { window.location.href = '/'; }}
                    style={{
                        backgroundColor: '#dc3545',
                        color: '#ffffff',
                        border: 'none',
                        borderRadius: '4px',
                        padding: '6px 12px',
                        cursor: 'pointer',
                        fontWeight: 600
                    }}
                >
                    Sign Out
                </button>
            </div>
        </div>
    );
}


