import { Link } from "react-router-dom";
import TopBar from "../components/TopBar";

export default function HomePage() {
    return (
        <div>
            <TopBar />
            
            {/* Hero Section */}
            <div style={{
                background: 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)',
                color: 'white',
                padding: '80px 20px',
                textAlign: 'center'
            }}>
                <div style={{ maxWidth: '800px', margin: '0 auto' }}>
                    <h1 style={{
                        fontSize: '3.5rem',
                        fontWeight: 'bold',
                        marginBottom: '20px',
                        textShadow: '2px 2px 4px rgba(0,0,0,0.3)'
                    }}>
                        Welcome to 8AM-Express
                    </h1>
                    <p style={{
                        fontSize: '1.3rem',
                        marginBottom: '40px',
                        opacity: 0.9,
                        lineHeight: '1.6'
                    }}>
                        Your reliable ride-sharing platform connecting riders and drivers across the city. 
                        Fast, safe, and convenient transportation at your fingertips.
                    </p>
                    
                    {/* Call to Action Buttons */}
                    <div style={{ display: 'flex', gap: '20px', justifyContent: 'center', flexWrap: 'wrap' }}>
                        <Link
                            to="/login"
                            style={{
                                backgroundColor: '#28a745',
                                color: 'white',
                                padding: '15px 30px',
                                borderRadius: '8px',
                                textDecoration: 'none',
                                fontSize: '1.1rem',
                                fontWeight: '600',
                                boxShadow: '0 4px 15px rgba(40, 167, 69, 0.3)',
                                transition: 'all 0.3s ease',
                                display: 'inline-block'
                            }}
                            onMouseEnter={(e) => {
                                e.currentTarget.style.transform = 'translateY(-2px)';
                                e.currentTarget.style.boxShadow = '0 6px 20px rgba(40, 167, 69, 0.4)';
                            }}
                            onMouseLeave={(e) => {
                                e.currentTarget.style.transform = 'translateY(0)';
                                e.currentTarget.style.boxShadow = '0 4px 15px rgba(40, 167, 69, 0.3)';
                            }}
                        >
                            Sign In
                        </Link>
                        <Link
                            to="/register"
                            style={{
                                backgroundColor: '#007bff',
                                color: 'white',
                                padding: '15px 30px',
                                borderRadius: '8px',
                                textDecoration: 'none',
                                fontSize: '1.1rem',
                                fontWeight: '600',
                                boxShadow: '0 4px 15px rgba(0, 123, 255, 0.3)',
                                transition: 'all 0.3s ease',
                                display: 'inline-block'
                            }}
                            onMouseEnter={(e) => {
                                e.currentTarget.style.transform = 'translateY(-2px)';
                                e.currentTarget.style.boxShadow = '0 6px 20px rgba(0, 123, 255, 0.4)';
                            }}
                            onMouseLeave={(e) => {
                                e.currentTarget.style.transform = 'translateY(0)';
                                e.currentTarget.style.boxShadow = '0 4px 15px rgba(0, 123, 255, 0.3)';
                            }}
                        >
                            Register
                        </Link>
                    </div>
                </div>
            </div>

            {/* Features Section */}
            <div style={{
                padding: '80px 20px',
                backgroundColor: '#f8f9fa'
            }}>
                <div style={{ maxWidth: '1200px', margin: '0 auto' }}>
                    <h2 style={{
                        textAlign: 'center',
                        fontSize: '2.5rem',
                        marginBottom: '60px',
                        color: '#333'
                    }}>
                        Why Choose 8AM-Express?
                    </h2>
                    
                    <div style={{
                        display: 'grid',
                        gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))',
                        gap: '40px'
                    }}>
                        <div style={{
                            textAlign: 'center',
                            padding: '30px',
                            backgroundColor: 'white',
                            borderRadius: '12px',
                            boxShadow: '0 4px 15px rgba(0,0,0,0.1)'
                        }}>
                            <div style={{
                                fontSize: '3rem',
                                marginBottom: '20px'
                            }}>🚗</div>
                            <h3 style={{
                                fontSize: '1.5rem',
                                marginBottom: '15px',
                                color: '#333'
                            }}>Reliable Rides</h3>
                            <p style={{
                                color: '#666',
                                lineHeight: '1.6'
                            }}>
                                Professional drivers and well-maintained vehicles ensure you reach your destination safely and on time.
                            </p>
                        </div>
                        
                        <div style={{
                            textAlign: 'center',
                            padding: '30px',
                            backgroundColor: 'white',
                            borderRadius: '12px',
                            boxShadow: '0 4px 15px rgba(0,0,0,0.1)'
                        }}>
                            <div style={{
                                fontSize: '3rem',
                                marginBottom: '20px'
                            }}>⚡</div>
                            <h3 style={{
                                fontSize: '1.5rem',
                                marginBottom: '15px',
                                color: '#333'
                            }}>Quick Booking</h3>
                            <p style={{
                                color: '#666',
                                lineHeight: '1.6'
                            }}>
                                Book a ride in seconds with our intuitive interface. Real-time tracking keeps you informed every step of the way.
                            </p>
                        </div>
                        
                        <div style={{
                            textAlign: 'center',
                            padding: '30px',
                            backgroundColor: 'white',
                            borderRadius: '12px',
                            boxShadow: '0 4px 15px rgba(0,0,0,0.1)'
                        }}>
                            <div style={{
                                fontSize: '3rem',
                                marginBottom: '20px'
                            }}>💰</div>
                            <h3 style={{
                                fontSize: '1.5rem',
                                marginBottom: '15px',
                                color: '#333'
                            }}>Fair Pricing</h3>
                            <p style={{
                                color: '#666',
                                lineHeight: '1.6'
                            }}>
                                Transparent pricing with no hidden fees. Get upfront quotes and pay securely through our platform.
                            </p>
                        </div>
                    </div>
                </div>
            </div>

            {/* Footer */}
            <div style={{
                backgroundColor: '#333',
                color: 'white',
                padding: '40px 20px',
                textAlign: 'center'
            }}>
                <p style={{
                    margin: 0,
                    fontSize: '1rem',
                    opacity: 0.8
                }}>
                    © 2025 8AM-Express. All rights reserved.
                </p>
            </div>
        </div>
    );
}
