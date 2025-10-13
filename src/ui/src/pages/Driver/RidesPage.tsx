import React, { useEffect, useState } from 'react';
import { API_BASE } from '../../Constants';
import DriverTopBar from './DriverTopbar';
import { formatCentsToDollars, formatDateTime } from '../../Util';
import { fetchWithRefresh } from '../../Auth';

interface CurrentRide {
    id: string;
    status: string;
    scheduledAt: string;
    priceCents: number;
    pickupPostcode: string;
    dropPostcode: string;
}

interface AvailableRide {
    id: string;
    scheduledAt: string;
    priceCents: number;
    pickupPostcode: string;
    dropPostcode: string;
}

export default function RidesPage() {
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [currentRide, setCurrentRide] = useState<CurrentRide | null>(null);
    const [availableRides, setAvailableRides] = useState<AvailableRide[]>([]);
    const [acceptingRideId, setAcceptingRideId] = useState<string | null>(null);
    const [actionInProgress, setActionInProgress] = useState(false);

    useEffect(() => {
        fetchAvailableRides();
    }, []);

    const fetchCurrentRide = async () => {
        return await fetchWithRefresh(`${API_BASE}/driver/rides/current`, {
            method: 'GET',
        });
    };

    const fetchAvailableRides = async () => {
        setError(null);
        setLoading(true);
        
        try {
            const currentResp = await fetchCurrentRide();
            if (currentResp.ok) {
                const ride = await currentResp.json();
                setCurrentRide(ride);
                setAvailableRides([]);
            } else if (currentResp.status === 404) {
                // No current ride; fetch available rides
                const availResp = await fetchWithRefresh(`${API_BASE}/driver/rides/available`, {
                    method: 'GET',
                    headers: { 
                        'Content-Type': 'application/www-form-urlencoded', 
                    }
                });
                if (availResp.ok) {
                    const rides = await availResp.json();
                    setAvailableRides(Array.isArray(rides["items"]) ? rides["items"] : []);
                    setCurrentRide(null);
                } else {
                    throw new Error(`Failed to fetch available rides: ${availResp.statusText}`);
                }
            } else {
                throw new Error(`Failed to fetch current ride: ${currentResp.statusText}`);
            }
        } catch (err) {
            setError(err instanceof Error ? err.message : 'An error occurred');
        } finally {
            setLoading(false);
        }
    };

    const handleAcceptRide = async (rideId: string) => {
        try {
            setError(null);
            setAcceptingRideId(rideId);

            const resp = await fetchWithRefresh(`${API_BASE}/driver/rides/${rideId}/accept`, {
                method: 'POST',
                headers: { 
                    'Content-Type': 'application/www-form-urlencoded', 
                }
            });
            if (!resp.ok) {
                const jsonResponse = await resp.json();
                throw new Error(`Failed to accept ride: ${jsonResponse.error}`);
            }

            // After accepting, fetch current ride
            const currentResp = await fetchCurrentRide();
            if (currentResp.ok) {
                const ride = await currentResp.json();
                setCurrentRide(ride);
                setAvailableRides([]);
            } else {
                throw new Error('Accepted ride, but failed to load current ride');
            }
        } catch (err) {
            setError(err instanceof Error ? err.message : 'An error occurred while accepting ride');
        } finally {
            setAcceptingRideId(null);
        }
    };

    const handleBeginRide = async () => {
        if (!currentRide) return;

        try {
            setError(null);
            setActionInProgress(true);

            const resp = await fetchWithRefresh(`${API_BASE}/driver/rides/${currentRide.id}/begin`, {
                method: 'POST',
                headers: { 
                    'Content-Type': 'application/x-www-form-urlencoded', 
                }
            });

            if (!resp.ok) {
                const jsonResponse = await resp.json();
                throw new Error(`Failed to begin ride: ${jsonResponse.error}`);
            }

            // Refresh current ride
            await fetchAvailableRides();
        } catch (err) {
            setError(err instanceof Error ? err.message : 'An error occurred while beginning ride');
        } finally {
            setActionInProgress(false);
        }
    };

    const handleCompleteRide = async () => {
        if (!currentRide) return;

        if (!window.confirm('Are you sure you want to mark this ride as completed?')) {
            return;
        }

        try {
            setError(null);
            setActionInProgress(true);

            const resp = await fetchWithRefresh(`${API_BASE}/driver/rides/${currentRide.id}/complete`, {
                method: 'POST',
                headers: { 
                    'Content-Type': 'application/x-www-form-urlencoded', 
                }
            });

            if (!resp.ok) {
                const jsonResponse = await resp.json();
                throw new Error(`Failed to complete ride: ${jsonResponse.error}`);
            }

            // Refresh to show no current ride
            await fetchAvailableRides();
        } catch (err) {
            setError(err instanceof Error ? err.message : 'An error occurred while completing ride');
        } finally {
            setActionInProgress(false);
        }
    };

    const renderCurrentRide = () => {
        const ride = currentRide;
        if (!ride) return null;

        return (
            <div>
                <h3>Current Ride</h3>
                <div key={ride.id}
                    style={{
                        backgroundColor: '#f9f9f9',
                        border: '1px solid #ddd',
                        borderRadius: '8px',
                        padding: '16px',
                        marginBottom: '12px'
                    }}
                >
                    <div style={{ marginBottom: '6px' }}><strong>Status:</strong> {ride.status}</div>
                    <div style={{ marginBottom: '6px' }}><strong>Requested Time:</strong> {formatDateTime(ride.scheduledAt)}</div>
                    <div style={{ marginBottom: '6px' }}><strong>Fare:</strong> {formatCentsToDollars(ride.priceCents)}</div>
                    <div style={{ marginBottom: '6px' }}><strong>Pickup:</strong> {ride.pickupPostcode}</div>
                    <div style={{ marginBottom: '12px' }}><strong>Dropoff:</strong> {ride.dropPostcode}</div>

                    {ride.status === 'ACCEPTED' && (
                        <button
                            onClick={handleBeginRide}
                            disabled={actionInProgress}
                            style={{
                                backgroundColor: actionInProgress ? '#6c757d' : '#007bff',
                                color: 'white',
                                padding: '10px 20px',
                                border: 'none',
                                borderRadius: '4px',
                                fontSize: '16px',
                                cursor: actionInProgress ? 'not-allowed' : 'pointer',
                                opacity: actionInProgress ? 0.6 : 1
                            }}
                        >
                            {actionInProgress ? 'Processing...' : 'Begin Ride'}
                        </button>
                    )}

                    {ride.status === 'ENROUTE' && (
                        <div>
                            <div style={{
                                backgroundColor: '#e7f3ff',
                                padding: '12px',
                                borderRadius: '4px',
                                marginBottom: '12px',
                                border: '1px solid #b3d9ff'
                            }}>
                                <strong>🚗 Ride in Progress</strong>
                                <p style={{ margin: '8px 0 0 0', color: '#333' }}>
                                    You are currently enroute with the rider.
                                </p>
                            </div>
                            <button
                                onClick={handleCompleteRide}
                                disabled={actionInProgress}
                                style={{
                                    backgroundColor: actionInProgress ? '#6c757d' : '#28a745',
                                    color: 'white',
                                    padding: '10px 20px',
                                    border: 'none',
                                    borderRadius: '4px',
                                    fontSize: '16px',
                                    cursor: actionInProgress ? 'not-allowed' : 'pointer',
                                    opacity: actionInProgress ? 0.6 : 1
                                }}
                            >
                                {actionInProgress ? 'Processing...' : 'Complete Ride'}
                            </button>
                        </div>
                    )}
                </div>
            </div>
        );
    };

    const renderAvailableRides = () => {
        const rides = availableRides;
        if (!rides) return null;

        if (rides.length === 0) {
            return (
                <div>
                    <h3>Available Rides</h3>
                    <div>No rides available.</div>
                </div>
            )
        };

        const isAcceptingRide = acceptingRideId != null;

        return (
            <div>
                <h3>Available Rides</h3>

                {rides.map(ride => (
                    <div key={ride.id}
                        style={{
                            backgroundColor: '#f9f9f9',
                            border: '1px solid #ddd',
                            borderRadius: '8px',
                            padding: '16px',
                            marginBottom: '12px'
                        }}
                    >
                        <div style={{ marginBottom: '6px' }}><strong>Requested Time:</strong> {formatDateTime(ride.scheduledAt)}</div>
                        <div style={{ marginBottom: '6px' }}><strong>Fare:</strong> {formatCentsToDollars(ride.priceCents)}</div>
                        <div style={{ marginBottom: '6px' }}><strong>Pickup:</strong> {ride.pickupPostcode}</div>
                        <div><strong>Dropoff:</strong> {ride.dropPostcode}</div>

                        <button
                            onClick={() => handleAcceptRide(ride.id)}
                            disabled={isAcceptingRide}
                            style={{
                                backgroundColor: isAcceptingRide ? '#6c757d' : '#28a745',
                                color: 'white',
                                padding: '8px 12px',
                                border: 'none',
                                borderRadius: '4px',
                                cursor: isAcceptingRide ? 'not-allowed' : 'pointer',
                                fontWeight: 600,
                            }}
                        >
                            {acceptingRideId === ride.id ? 'Accepting...' : 'Accept Ride'}
                        </button>
                    </div>
                ))}
            </div>
        );
    };

    if (loading) {
        return (
            <div>
                <DriverTopBar />
                <div style={{ padding: '20px', textAlign: 'center' }}>
                    <h2>Loading...</h2>
                </div>
            </div>
        );
    }

    return (
        <div>
            <DriverTopBar />
            <div style={{ padding: '20px', maxWidth: '800px', margin: '0 auto' }}>
                <h2>Rides</h2>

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

                {currentRide ? renderCurrentRide() : renderAvailableRides()}
            </div>
        </div>
    );
}


