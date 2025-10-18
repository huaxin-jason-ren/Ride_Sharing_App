import React, { useState, useEffect } from 'react';
import { API_BASE } from '../../Constants';
import { formatCentsToDollars, formatDateTime } from '../../Util';
import RiderTopBar from './RiderTopBar';
import { fetchWithRefresh } from '../../Auth';

// TypeScript interfaces
interface RideDetails {
    id: number;
    status: string;
    scheduledAt: string;
    priceCents: number;
    pickupPostcode: string;
    dropPostcode: string;
}

interface QuoteRequest {
    pickupPostcode: string;
    dropPostcode: string;
}

interface QuoteResponse {
    priceCents: number;
    pickupPostcode: string;
    dropPostcode: string;
}

interface CreateRideRequest {
    pickupPostcode: string;
    dropPostcode: string;
    expectedPriceCents: number;
}

export default function RequestRidePage() {
    const [currentRide, setCurrentRide] = useState<RideDetails | null>(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [quoteData, setQuoteData] = useState<QuoteResponse | null>(null);
    const [formData, setFormData] = useState<QuoteRequest>({
        pickupPostcode: '',
        dropPostcode: ''
    });
    const [quoteLoading, setQuoteLoading] = useState(false);
    const [acceptLoading, setAcceptLoading] = useState(false);
    const [cancelLoading, setCancelLoading] = useState(false);

    const isValidPostcode = (value: string) => /^\d{4}$/.test(value);

    // Fetch current ride on component mount
    useEffect(() => {
        fetchCurrentRide();
    }, []);

    const fetchCurrentRide = async () => {
        try {
            setLoading(true);
            setError(null);
            const response = await fetchWithRefresh(`${API_BASE}/rider/rides/current`, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                },
            });

            const jsonResponse = await response.json();
        
            if (response.ok) {
                const rideData: RideDetails = jsonResponse;

                setCurrentRide(rideData);
            } else if (response.status === 404) {
                // No current ride exists
                setCurrentRide(null);
            } else {
                throw new Error(`Failed to fetch current ride: ${jsonResponse.error}`);
            }
        } catch (err) {
            setError(err instanceof Error ? err.message : 'An error occurred');
        } finally {
            setLoading(false);
        }
    };

    const handleRequestQuote = async (e: React.FormEvent) => {
        setError(null);

        e.preventDefault();
        if (!formData.pickupPostcode || !formData.dropPostcode) {
            setError('Please fill in both pickup and destination postcodes');
            return;
        }

        if (!isValidPostcode(formData.pickupPostcode) || !isValidPostcode(formData.dropPostcode)) {
            setError('Postcodes must be exactly 4 digits (e.g., 3000)');
            return;
        }

        try {
            setError(null);
            setQuoteLoading(true);
            const response = await fetchWithRefresh(`${API_BASE}/rider/rides/quote`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                },
                body: new URLSearchParams({
                    pickupPostcode: formData.pickupPostcode,
                    dropPostcode: formData.dropPostcode
                }),
            });

            const jsonResponse = await response.json();

            if (response.ok) {
                const quoteResponse: QuoteResponse = jsonResponse;

                setQuoteData({
                    priceCents: quoteResponse.priceCents,
                    pickupPostcode: formData.pickupPostcode,
                    dropPostcode: formData.dropPostcode
                });
            } else {
                throw new Error(`Failed to get quote: ${jsonResponse.error}`);
            }
        } catch (err) {
            setError(err instanceof Error ? err.message : 'Failed to get quote');
        } finally {
            setQuoteLoading(false);
        }
    };

    const handleAcceptQuote = async () => {
        if (!quoteData) return;

        try {
            setAcceptLoading(true);
            const createRideRequest: CreateRideRequest = {
                pickupPostcode: quoteData.pickupPostcode,
                dropPostcode: quoteData.dropPostcode,
                expectedPriceCents: quoteData.priceCents
            };
            const response = await fetchWithRefresh(`${API_BASE}/rider/rides`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                },
                body: new URLSearchParams({
                    pickupPostcode: createRideRequest.pickupPostcode,
                    dropPostcode: createRideRequest.dropPostcode,
                    expectedPriceCents: createRideRequest.expectedPriceCents.toString()
                }),
            });

            const jsonResponse = await response.json();
            
            if (response.ok) {
                setFormData({ pickupPostcode: '', dropPostcode: '' });

                // Fetch the newly created ride
                await fetchCurrentRide();
            } else {
                throw new Error(`Failed to create ride: ${jsonResponse.error}`);
            }
        } catch (err) {
            setError(err instanceof Error ? err.message : 'Failed to create ride');
        } finally {
            setQuoteData(null);
            setAcceptLoading(false);
        }
    };

    const handleCancelQuote = () => {
        setQuoteData(null);
    };

    const handleCancelRide = async () => {
        if (!currentRide) return;

        if (!window.confirm('Are you sure you want to cancel this ride? This action cannot be undone.')) {
            return;
        }

        try {
            setError(null);
            setCancelLoading(true);

            const response = await fetchWithRefresh(`${API_BASE}/rider/rides/${currentRide.id}/cancel`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                },
            });

            if (!response.ok) {
                const jsonResponse = await response.json();
                throw new Error(`Failed to cancel ride: ${jsonResponse.error}`);
            }

            // Refresh to clear current ride
            await fetchCurrentRide();
        } catch (err) {
            setError(err instanceof Error ? err.message : 'Failed to cancel ride');
        } finally {
            setCancelLoading(false);
        }
    };

    const handleInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        const { name, value } = e.target;
        setFormData(prev => ({
            ...prev,
            [name]: value
        }));
    };

    const renderCurrentRideDetails = () => {
        if (!currentRide) return null;

        return (
            <div style={{ 
                backgroundColor: '#f5f5f5', 
                padding: '20px', 
                borderRadius: '8px',
                border: '1px solid #ddd'
            }}>
                <h3>Current Ride Details</h3>
                <div style={{ marginBottom: '10px' }}>
                    <strong>Status:</strong> {currentRide.status}
                </div>
                <div style={{ marginBottom: '10px' }}>
                    <strong>Requested Time:</strong> {formatDateTime(currentRide.scheduledAt)}
                </div>
                <div style={{ marginBottom: '10px' }}>
                    <strong>Fare Amount:</strong> {formatCentsToDollars(currentRide.priceCents)}
                </div>
                <div style={{ marginBottom: '10px' }}>
                    <strong>Pickup Postcode:</strong> {currentRide.pickupPostcode}
                </div>
                <div style={{ marginBottom: currentRide.status === 'REQUESTED' ? '20px' : '0' }}>
                    <strong>Destination Postcode:</strong> {currentRide.dropPostcode}
                </div>

                {currentRide.status === 'REQUESTED' && (
                    <button
                        onClick={handleCancelRide}
                        disabled={cancelLoading}
                        style={{
                            backgroundColor: cancelLoading ? '#6c757d' : '#dc3545',
                            color: 'white',
                            padding: '10px 20px',
                            border: 'none',
                            borderRadius: '4px',
                            fontSize: '16px',
                            cursor: cancelLoading ? 'not-allowed' : 'pointer',
                            opacity: cancelLoading ? 0.6 : 1
                        }}
                    >
                        {cancelLoading ? 'Cancelling...' : 'Cancel Ride'}
                    </button>
                )}
            </div>
        );
    };

    const renderRequestForm = () => {
        return (
            <form onSubmit={handleRequestQuote} style={{ 
                backgroundColor: '#f9f9f9', 
                padding: '20px', 
                borderRadius: '8px',
                border: '1px solid #ddd'
            }}>
                <div style={{ marginBottom: '15px' }}>
                    <label htmlFor="pickupPostcode" style={{ display: 'block', marginBottom: '5px' }}>
                        Pickup Postcode:
                    </label>
                    <input
                        type="text"
                        id="pickupPostcode"
                        name="pickupPostcode"
                        value={formData.pickupPostcode}
                        onChange={handleInputChange}
                        required
                        inputMode="numeric"
                        maxLength={4}
                        title="Enter a 4-digit postcode"
                        disabled={quoteLoading}
                        style={{
                            width: '100%',
                            padding: '8px',
                            border: '1px solid #ccc',
                            borderRadius: '4px',
                            fontSize: '16px',
                            opacity: quoteLoading ? 0.6 : 1
                        }}
                    />
                </div>
                <div style={{ marginBottom: '20px' }}>
                    <label htmlFor="dropPostcode" style={{ display: 'block', marginBottom: '5px' }}>
                        Destination Postcode:
                    </label>
                    <input
                        type="text"
                        id="dropPostcode"
                        name="dropPostcode"
                        value={formData.dropPostcode}
                        onChange={handleInputChange}
                        required
                        inputMode="numeric"
                        maxLength={4}
                        title="Enter a 4-digit postcode"
                        disabled={quoteLoading}
                        style={{
                            width: '100%',
                            padding: '8px',
                            border: '1px solid #ccc',
                            borderRadius: '4px',
                            fontSize: '16px',
                            opacity: quoteLoading ? 0.6 : 1
                        }}
                    />
                </div>
                <button
                    type="submit"
                    disabled={quoteLoading}
                    style={{
                        backgroundColor: quoteLoading ? '#6c757d' : '#007bff',
                        color: 'white',
                        padding: '10px 20px',
                        border: 'none',
                        borderRadius: '4px',
                        fontSize: '16px',
                        cursor: quoteLoading ? 'not-allowed' : 'pointer',
                        opacity: quoteLoading ? 0.6 : 1
                    }}
                >
                    {quoteLoading ? 'Getting Quote...' : 'Get Quote'}
                </button>
            </form>
        );
    };

    const renderQuotePopup = () => {
        if (!quoteData) return null;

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
                    <h3>Ride Quote</h3>
                    <div style={{ marginBottom: '20px' }}>
                        <p><strong>Pickup:</strong> {quoteData.pickupPostcode}</p>
                        <p><strong>Destination:</strong> {quoteData.dropPostcode}</p>
                        <p><strong>Estimated Fare:</strong> {formatCentsToDollars(quoteData.priceCents)}</p>
                    </div>
                    <div style={{ display: 'flex', gap: '10px', justifyContent: 'center' }}>
                        <button
                            onClick={handleAcceptQuote}
                            disabled={acceptLoading}
                            style={{
                                backgroundColor: acceptLoading ? '#6c757d' : '#28a745',
                                color: 'white',
                                padding: '10px 20px',
                                border: 'none',
                                borderRadius: '4px',
                                fontSize: '16px',
                                cursor: acceptLoading ? 'not-allowed' : 'pointer',
                                opacity: acceptLoading ? 0.6 : 1
                            }}
                        >
                            {acceptLoading ? 'Creating Ride...' : 'Accept'}
                        </button>
                        <button
                            onClick={handleCancelQuote}
                            disabled={acceptLoading}
                            style={{
                                backgroundColor: acceptLoading ? '#6c757d' : '#dc3545',
                                color: 'white',
                                padding: '10px 20px',
                                border: 'none',
                                borderRadius: '4px',
                                fontSize: '16px',
                                cursor: acceptLoading ? 'not-allowed' : 'pointer',
                                opacity: acceptLoading ? 0.6 : 1
                            }}
                        >
                            Cancel
                        </button>
                    </div>
                </div>
            </div>
        );
    };

    if (loading) {
        return (
            <div>
                <RiderTopBar />
                <div style={{ padding: '20px', textAlign: 'center' }}>
                    <h2>Loading...</h2>
                </div>
            </div>

        );
    }

    return (
        <div>
            <RiderTopBar />
            <div style={{ padding: '20px', maxWidth: '600px', margin: '0 auto' }}>
                <h2>Request a Ride</h2>
                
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

                {currentRide ? renderCurrentRideDetails() : renderRequestForm()}

                {renderQuotePopup()}
            </div>
        </div>
    );
}