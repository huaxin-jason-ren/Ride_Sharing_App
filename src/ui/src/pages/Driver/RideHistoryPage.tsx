import React, { useState, useEffect } from 'react';
import { API_BASE } from '../../Constants';
import { formatCentsToDollars, formatDateTime } from '../../Util';
import DriverTopBar from './DriverTopbar';
import { fetchWithRefresh } from '../../Auth';

interface HistoricalRide {
    id: number;
    status: string; // REQUESTED | ACCEPTED | ENROUTE | COMPLETED | CANCELLED
    // Amount is optional and displayed only for COMPLETED rides
    priceCents?: number;
    pickupPostcode: string;
    dropPostcode: string;
    // Rider name should be displayed if available
    riderName?: string;
    // Timestamp of payment (only when COMPLETED)
    paidAt?: string;
}

export default function RideHistoryPage() {
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [rides, setRides] = useState<HistoricalRide[]>([]);

    useEffect(() => {
        fetchRideHistory();
    }, []);

    const fetchRideHistory = async () => {
        try {
            setLoading(true);
            setError(null);

            const response = await fetchWithRefresh(`${API_BASE}/driver/rides/history`, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                },
            });

            if (response.ok) {
                const data = await response.json();
                const items = Array.isArray(data.items) ? data.items : [];
                // Normalize backend field names to the UI's expected shape
                const normalized: HistoricalRide[] = items.map((item: any) => ({
                    id: item.id,
                    status: item.status,
                    pickupPostcode: item.pickupPostcode,
                    dropPostcode: item.dropPostcode,
                    // Prefer priceCents if already present; otherwise map fareReceivedCents
                    priceCents: typeof item.priceCents === 'number' ? item.priceCents : item.fareReceivedCents,
                    riderName: item.rider?.name ?? '',
                    // Map paymentTimestamp to paidAt if provided
                    paidAt: item.paymentRecord?.paymentTimestamp ?? null
                }));
                setRides(normalized);
            } else {
                const jsonResponse = await response.json();
                throw new Error(`Failed to fetch ride history: ${jsonResponse.error}`);
            }
        } catch (err) {
            setError(err instanceof Error ? err.message : 'Failed to load ride history');
        } finally {
            setLoading(false);
        }
    };

    const renderRideCard = (ride: HistoricalRide) => {
        return (
            <div
                key={ride.id}
                style={{
                    backgroundColor: '#f9f9f9',
                    border: '1px solid #ddd',
                    borderRadius: '8px',
                    padding: '16px',
                    marginBottom: '12px'
                }}
            >
                <div style={{ marginBottom: '6px' }}>
                    <strong>Pickup:</strong> {ride.pickupPostcode}
                </div>
                <div style={{ marginBottom: '6px' }}>
                    <strong>Destination:</strong> {ride.dropPostcode}
                </div>
                {ride.status === 'COMPLETED' && typeof ride.priceCents === 'number' && (
                    <div style={{ marginBottom: '6px' }}>
                        <strong>Fare received:</strong> {formatCentsToDollars(ride.priceCents)}
                    </div>
                )}
                {ride.status === 'COMPLETED' && ride.paidAt && (
                    <div style={{ marginBottom: '6px' }}>
                        <strong>Timestamp of payment:</strong> {formatDateTime(ride.paidAt)}
                    </div>
                )}
                {ride.riderName && (
                    <div style={{ marginBottom: '6px' }}>
                        <strong>Rider’s name:</strong> {ride.riderName}
                    </div>
                )}
                <div>
                    <strong>Status:</strong>{' '}
                    <span style={{
                        color: ride.status === 'COMPLETED' ? '#28a745' : '#dc3545',
                        fontWeight: 600
                    }}>
                        {ride.status}
                    </span>
                </div>
            </div>
        );
    };

    if (loading) {
        return (
            <div>
                <DriverTopBar />
                <div style={{ padding: '20px', textAlign: 'center' }}>
                    <h2>Loading ride history...</h2>
                </div>
            </div>
        );
    }

    return (
        <div>
            <DriverTopBar />
            <div style={{ padding: '20px', maxWidth: '800px', margin: '0 auto' }}>
                <h2>Ride History</h2>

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

                {rides.length === 0 ? (
                    <div style={{
                        backgroundColor: '#f5f5f5',
                        padding: '20px',
                        borderRadius: '8px',
                        textAlign: 'center',
                        color: '#666'
                    }}>
                        No ride history available.
                    </div>
                ) : (
                    <div>
                        {rides.map(ride => renderRideCard(ride))}
                    </div>
                )}
            </div>
        </div>
    );
}


