import { useState, useEffect } from "react";
import { API_BASE } from "../Constants";
import { useNavigate } from "react-router-dom";
import TopBar from "../components/TopBar";
import { setSession, getUserRole, redirectToRoleHome, isAuthenticated } from "../Auth";

export default function LoginPage() {
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [success, setSuccess] = useState(false);

    // Redirect if already authenticated
    useEffect(() => {
        if (isAuthenticated()) {
            redirectToRoleHome();
        }
    }, []);

    async function handleSubmit(e: React.FormEvent) {
        e.preventDefault();
        setError(null);
        setSubmitting(true);
        try {
            const res = await fetch(`${API_BASE}/auth/login`, {
                method: "POST",
                headers: { "Content-Type": "application/x-www-form-urlencoded" },
                body: new URLSearchParams({ email, password }),
                credentials: "include"
            });

            if (res.ok) {
                const data = await res.json();
                setSession(data);
                setSuccess(true);
                redirectToRoleHome();
            } else if (res.status === 401) {
                setError("Invalid email or password.");
            } else {
                const text = await res.text();
                setError(text || `Unexpected error (${res.status}).`);
            }
        } catch (err) {
            setError("Network error. Please try again.");
        } finally {
            setSubmitting(false);
        }
    }

    const renderSuccess = () => {
        return (
            <div style={{
                backgroundColor: '#e8f5e9',
                color: '#2e7d32',
                padding: '12px',
                borderRadius: '4px',
                marginTop: '12px'
            }}>
                Login successful.
            </div>
        );
    }

    const renderForm = () => {
        return (
            <>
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

                <form onSubmit={handleSubmit} style={{ 
                    backgroundColor: '#f9f9f9', 
                    padding: '20px', 
                    borderRadius: '8px',
                    border: '1px solid #ddd'
                }}>
                    <div style={{ marginBottom: 12 }}>
                        <label htmlFor="email" style={{ display: 'block', marginBottom: 5 }}>Email</label>
                        <input
                            id="email"
                            type="email"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            required
                            disabled={submitting}
                            style={{
                                width: '100%',
                                padding: '8px',
                                border: '1px solid #ccc',
                                borderRadius: '4px',
                                fontSize: '16px'
                            }}
                        />
                    </div>
                    <div style={{ marginBottom: 12 }}>
                        <label htmlFor="password" style={{ display: 'block', marginBottom: 5 }}>Password</label>
                        <input
                            id="password"
                            type="password"
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            minLength={6}
                            required
                            disabled={submitting}
                            style={{
                                width: '100%',
                                padding: '8px',
                                border: '1px solid #ccc',
                                borderRadius: '4px',
                                fontSize: '16px'
                            }}
                        />
                    </div>
                    <button type="submit" disabled={submitting}
                        style={{
                            backgroundColor: submitting ? '#6c757d' : '#007bff',
                            color: 'white',
                            padding: '10px 20px',
                            border: 'none',
                            borderRadius: '4px',
                            fontSize: '16px',
                            cursor: submitting ? 'not-allowed' : 'pointer',
                            opacity: submitting ? 0.8 : 1
                        }}
                    >
                        {submitting ? "Signing in..." : "Login"}
                    </button>
                </form>
            </>
        );
    }

    return (
        <div>
            <TopBar />
            <div style={{ padding: '20px', maxWidth: '600px', margin: '0 auto' }}>
                <h2>Login</h2>
                {success ? renderSuccess() : renderForm()}
            </div>
        </div>
    );
}
