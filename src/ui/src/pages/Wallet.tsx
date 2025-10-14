import React, { useState, useEffect } from 'react';
import { API_BASE } from '../Constants';
import { fetchWithRefresh, getSession } from '../Auth';
import { formatCentsToDollars } from '../Util';
import DriverTopBar from './Driver/DriverTopbar';
import RiderTopBar from './Rider/RiderTopBar';

// Types
interface Wallet {
    userId: number;
    balanceCents: number;
}


export default function WalletPage() {
    const [wallet, setWallet] = useState<Wallet | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [topUpAmount, setTopUpAmount] = useState<string>('');
    const [showTopUpModal, setShowTopUpModal] = useState(false);
    const [topUpLoading, setTopUpLoading] = useState(false);
    const [topUpError, setTopUpError] = useState<string | null>(null);

    const session = getSession();
    const isDriver = session?.role === 'DRIVER';
    const isRider = session?.role === 'RIDER';

    useEffect(() => {
        fetchWalletData();
    }, []);

    const fetchWalletData = async () => {
        try {
            setLoading(true);
            setError(null);
            
            // Fetch wallet balance
            const path = isDriver ? '/driver/wallet' : '/rider/wallet';
            const walletResponse = await fetchWithRefresh(`${API_BASE}${path}`, {
                method: 'GET',
                headers: { 'Content-Type': 'application/json' }
            });

            if (walletResponse.ok) {
                const walletData = await walletResponse.json();
                setWallet(walletData);
            } else {
                throw new Error('Failed to fetch wallet data');
            }

        } catch (err) {
            setError(err instanceof Error ? err.message : 'Failed to load wallet data');
        } finally {
            setLoading(false);
        }
    };

    const handleTopUp = async (e: React.FormEvent) => {
        e.preventDefault();
        
        if (!topUpAmount || isNaN(Number(topUpAmount)) || Number(topUpAmount) <= 0) {
            setTopUpError('Please enter a valid amount');
            return;
        }

        try {
            setTopUpLoading(true);
            setTopUpError(null);

            const amountCents = Math.round(Number(topUpAmount) * 100); // Convert dollars to cents
            
            const response = await fetchWithRefresh(`${API_BASE}/rider/wallet/credit`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: new URLSearchParams({ amountCents: String(amountCents) })
            });

            if (response.ok) {
                // Refresh wallet data
                await fetchWalletData();
                setShowTopUpModal(false);
                setTopUpAmount('');
            } else {
                const errorData = await response.json();
                throw new Error(errorData.error || 'Top-up failed');
            }
        } catch (err) {
            setTopUpError(err instanceof Error ? err.message : 'Top-up failed');
        } finally {
            setTopUpLoading(false);
        }
    };


    const renderTopUpModal = () => {
        if (!showTopUpModal) return null;

        return (
            <div style={{
                position: 'fixed',
                top: 0,
                left: 0,
                right: 0,
                bottom: 0,
                backgroundColor: 'rgba(0, 0, 0, 0.5)',
                display: 'flex',
                justifyContent: 'center',
                alignItems: 'center',
                zIndex: 1000
            }}>
                <div style={{
                    backgroundColor: 'white',
                    padding: '30px',
                    borderRadius: '8px',
                    maxWidth: '400px',
                    width: '90%',
                    textAlign: 'center'
                }}>
                    <h3>Top Up Wallet</h3>
                    <p style={{ color: '#666', marginBottom: '20px' }}>
                        Enter the amount you want to add to your wallet
                    </p>
                    
                    {topUpError && (
                        <div style={{
                            backgroundColor: '#ffebee',
                            color: '#c62828',
                            padding: '10px',
                            borderRadius: '4px',
                            marginBottom: '15px'
                        }}>
                            {topUpError}
                        </div>
                    )}

                    <form onSubmit={handleTopUp}>
                        <div style={{ marginBottom: '20px' }}>
                            <label htmlFor="amount" style={{ display: 'block', marginBottom: '5px' }}>
                                Amount (AUD):
                            </label>
                            <input
                                type="number"
                                id="amount"
                                value={topUpAmount}
                                onChange={(e) => setTopUpAmount(e.target.value)}
                                min="0.01"
                                step="0.01"
                                required
                                disabled={topUpLoading}
                                style={{
                                    width: '100%',
                                    padding: '10px',
                                    border: '1px solid #ccc',
                                    borderRadius: '4px',
                                    fontSize: '16px',
                                    opacity: topUpLoading ? 0.6 : 1
                                }}
                                placeholder="Enter amount"
                            />
                        </div>
                        
                        <div style={{ display: 'flex', gap: '10px', justifyContent: 'center' }}>
                            <button
                                type="submit"
                                disabled={topUpLoading}
                                style={{
                                    backgroundColor: topUpLoading ? '#6c757d' : '#28a745',
                                    color: 'white',
                                    padding: '10px 20px',
                                    border: 'none',
                                    borderRadius: '4px',
                                    fontSize: '16px',
                                    cursor: topUpLoading ? 'not-allowed' : 'pointer',
                                    opacity: topUpLoading ? 0.6 : 1
                                }}
                            >
                                {topUpLoading ? 'Processing...' : 'Add Funds'}
                            </button>
                            <button
                                type="button"
                                onClick={() => {
                                    setShowTopUpModal(false);
                                    setTopUpAmount('');
                                    setTopUpError(null);
                                }}
                                disabled={topUpLoading}
                                style={{
                                    backgroundColor: topUpLoading ? '#6c757d' : '#dc3545',
                                    color: 'white',
                                    padding: '10px 20px',
                                    border: 'none',
                                    borderRadius: '4px',
                                    fontSize: '16px',
                                    cursor: topUpLoading ? 'not-allowed' : 'pointer',
                                    opacity: topUpLoading ? 0.6 : 1
                                }}
                            >
                                Cancel
                            </button>
                        </div>
                    </form>
                </div>
            </div>
        );
    };

    if (loading) {
        return (
            <div>
                {isDriver ? <DriverTopBar /> : <RiderTopBar />}
                <div style={{ padding: '20px', textAlign: 'center' }}>
                    <h2>Loading wallet...</h2>
                </div>
            </div>
        );
    }

    return (
        <div>
            {isDriver ? <DriverTopBar /> : <RiderTopBar />}
            <div style={{ padding: '20px', maxWidth: '800px', margin: '0 auto' }}>
                <h2>Wallet Dashboard</h2>
                
                {error && (
                    <div style={{
                        backgroundColor: '#ffebee',
                        color: '#c62828',
                        padding: '10px',
                        borderRadius: '4px',
                        marginBottom: '20px'
                    }}>
                        {error}
                    </div>
                )}

                {/* Wallet Balance Card */}
                <div style={{
                    backgroundColor: '#f8f9fa',
                    border: '1px solid #dee2e6',
                    borderRadius: '8px',
                    padding: '20px',
                    marginBottom: '20px'
                }}>
                    <h3 style={{ marginTop: 0, color: '#333' }}>Current Balance</h3>
                    <div style={{
                        fontSize: '2rem',
                        fontWeight: 'bold',
                        color: '#28a745',
                        marginBottom: '10px'
                    }}>
                        {wallet ? formatCentsToDollars(wallet.balanceCents) : '$0.00'}
                    </div>
                    <p style={{ color: '#666', margin: 0 }}>
                        {isDriver 
                            ? 'Your earnings from completed rides' 
                            : 'Available funds for ride payments'
                        }
                    </p>
                </div>

                {/* Action Buttons */}
                <div style={{ marginBottom: '20px' }}>
                    {isRider && (
                        <button
                            onClick={() => setShowTopUpModal(true)}
                            style={{
                                backgroundColor: '#007bff',
                                color: 'white',
                                padding: '10px 20px',
                                border: 'none',
                                borderRadius: '4px',
                                fontSize: '16px',
                                cursor: 'pointer',
                                marginRight: '10px'
                            }}
                        >
                            Add Funds
                        </button>
                    )}
                    <button
                        onClick={fetchWalletData}
                        style={{
                            backgroundColor: '#6c757d',
                            color: 'white',
                            padding: '10px 20px',
                            border: 'none',
                            borderRadius: '4px',
                            fontSize: '16px',
                            cursor: 'pointer'
                        }}
                    >
                         Refresh
                    </button>
                </div>


                {renderTopUpModal()}
            </div>
        </div>
    );
}
