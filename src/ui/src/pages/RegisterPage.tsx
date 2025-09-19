import { useState, useEffect } from "react";
import { API_BASE } from "../Constants";
import TopBar from "../components/TopBar";
import { isAuthenticated, redirectToRoleHome } from "../Auth";

export default function RegisterPage() {
    const [name, setName] = useState("");
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [role, setRole] = useState("RIDER");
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
            const res = await fetch(`${API_BASE}/users/register`, {
                method: "POST",
                headers: { "Content-Type": "application/x-www-form-urlencoded" },
                body: new URLSearchParams({ name, email, password, role })
            });

            if (res.status === 201) {
                setSuccess(true);
            } else if (res.status === 409) {
                setError("Email already exists.");
            } else if (res.status === 400) {
                const text = await res.text();
                setError(text || "Invalid request.");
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
                Registration successful, <a href="/login">click here to login</a>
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
                        <label htmlFor="name" style={{ display: 'block', marginBottom: 5 }}>Name</label>
                        <input
                            id="name"
                            type="text"
                            value={name}
                            onChange={(e) => setName(e.target.value)}
                            minLength={2}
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
                    <div style={{ marginBottom: 12 }}>
                        <label htmlFor="role" style={{ display: 'block', marginBottom: 5 }}>Role</label>
                        <select
                            id="role"
                            value={role}
                            onChange={(e) => setRole(e.target.value)}
                            disabled={submitting}
                            style={{
                                width: '100%',
                                padding: '8px',
                                border: '1px solid #ccc',
                                borderRadius: '4px',
                                fontSize: '16px'
                            }}
                        >
                            <option value="DRIVER">DRIVER</option>
                            <option value="RIDER">RIDER</option>
                        </select>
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
                        {submitting ? "Registering..." : "Register"}
                    </button>
                </form>
            </>
        );
    }

    return (
        <div>
            <TopBar />
            <div style={{ padding: '20px', maxWidth: '600px', margin: '0 auto' }}>
                <h2>Register</h2>

                {success ? renderSuccess() : renderForm()}
            </div>
        </div>
    );
}
