// Authentication and session management utilities

import { API_BASE } from "./Constants";

const SESSION_KEY = 'session';

export interface Session {
    accessToken: string;
    refreshTokenId?: string;
    email: string;
    role: string;
    name: string;
}

/**
 * Set user session in localStorage
 * @param session - The session object containing user data and tokens
 */
export function setSession(session: Session): void {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}

/**
 * Get user session from localStorage
 * @returns The stored session object or null if not found
 */
export function getSession(): Session | null {
    const sessionStr = localStorage.getItem(SESSION_KEY);
    if (!sessionStr) return null;
    
    try {
        return JSON.parse(sessionStr) as Session;
    } catch {
        return null;
    }
}

/**
 * Get access token from current session
 * @returns The access token or null if no session
 */
export function getToken(): string | null {
    const session = getSession();
    return session?.accessToken || null;
}

/**
 * Get refresh token ID from current session
 * @returns The refresh token ID or null if no session
 */
export function getRefreshToken(): string | null {
    const session = getSession();
    return session?.refreshTokenId || null;
}

/**
 * Get user email from current session
 * @returns The user email or null if no session
 */
export function getUserEmail(): string | null {
    const session = getSession();
    return session?.email || null;
}

/**
 * Get user role from current session
 * @returns The user role or null if no session
 */
export function getUserRole(): string | null {
    const session = getSession();
    return session?.role || null;
}

/**
 * Get user name from current session
 * @returns The user name or null if no session
 */
export function getUserName(): string | null {
    const session = getSession();
    return session?.name || null;
}

/**
 * Clear user session from localStorage
 */
export function clearSession(): void {
    localStorage.removeItem(SESSION_KEY);
}

/**
 * Check if user is authenticated (has a valid session)
 * @returns True if user has a session, false otherwise
 */
export function isAuthenticated(): boolean {
    return getSession() !== null;
}

/**
 * Fetch with automatic session token authorization
 * @param url - The URL to fetch
 * @param init - Request initialization options
 * @returns Promise<Response>
 */
async function fetchWithSession(
    url: string, 
    init?: RequestInit
): Promise<Response> {
    const token = getToken();
    
    if (!token) {
        throw new Error('No authentication token available');
    }
    
    const authHeaders = {
        ...init?.headers,
        'Authorization': `Bearer ${token}`
    };

    init = {
        ...init,
        headers: authHeaders
    };
    
    return fetch(url, init);
}

/**
 * Refresh the access token using the refresh token
 */
async function doRefresh() {
    const token = getToken();
    
    if (!token) {
        throw new Error('No access token available for refresh');
    }
    
    const response = await fetch(`${API_BASE}/auth/refresh`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded'
        },
        body: new URLSearchParams({ accessToken: token }),
        credentials: "include" // ensures cookies are sent
    });
    
    if (response.ok) {
        const data = await response.json();
        const newAccessToken = data.accessToken;
        const newRefreshTokenId = data.refreshTokenId;
        
        if (newAccessToken) {
            // Get current session and update with new tokens
            const currentSession = getSession();
            if (currentSession) {
                const updatedSession: Session = {
                    ...currentSession,
                    accessToken: newAccessToken,
                    refreshTokenId: newRefreshTokenId
                };
                setSession(updatedSession);
            }
        }
    } else {
        throw new Error(`Token refresh failed: ${response.status} ${response.statusText}`);
    }
}

/**
 * Logout user by clearing session and redirecting to root
 */
export async function logout(): Promise<void> {
    // Try to call logout endpoint, but ignore any exceptions
    try {
        await fetchWithSession(`${API_BASE}/auth/logout`, {
            method: 'POST',
            credentials: "include",
        });
    } catch (error) {
        // Ignore logout endpoint errors
    }
    
    clearSession();
    window.location.href = '/';
}

/**
 * Redirect user to their role-specific home page
 */
export function redirectToRoleHome(): void {
    const session = getSession();
    
    if (!session) {
        window.location.href = '/';
        return;
    }
    
    switch (session.role) {
        case 'RIDER':
            window.location.href = '/rider/request-ride';
            break;
        case 'DRIVER':
            window.location.href = '/driver/rides';
            break;
        default:
            window.location.href = '/';
            break;
    }
}

/**
 * Fetch with automatic token refresh on 401. Logs out user if refresh fails.
 * @param url - The URL to fetch
 * @param init - Request initialization options
 * @returns Promise<Response> - The fetch response
 */
export async function fetchWithRefresh(
    url: string,
    init?: RequestInit
): Promise<Response> {
    // First attempt with current token
    let response = await fetchWithSession(url, init);
    
    // If 401, try to refresh token
    if (response.status === 401) {
        try {
            await doRefresh();
        } catch (error) {
            // Refresh failed, logout user
            await logout();
            throw error;
        }

        // Retry with new token
        response = await fetchWithSession(url, init);
    }
    
    return response;
}
