/* ========================================
   HOMES - AUTHENTICATION SERVICE
   ======================================== */

const AUTH_BASE = "/api/v1/auth";

const TOKEN_KEY = "homes_access_token";
const TOKEN_EXPIRY_KEY = "homes_token_expiry";
const TOKEN_TYPE_KEY = "homes_token_type";

/**
 * Authenticate a user and store their access token for this tab.
 */
export async function login(email, password) {
    const response = await fetch(`${AUTH_BASE}/login`, {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            "Accept": "application/json"
        },
        body: JSON.stringify({
            email: email.trim(),
            password
        })
    });

    const data = await response.json().catch(() => ({}));

    if (!response.ok) {
        throw new Error(
            data.message || "Sign in failed. Check your email and password."
        );
    }

    if (!data.accessToken) {
        throw new Error("The server did not return an access token.");
    }

    const expiresAt = Date.now() + (data.expiresIn * 1000);

    sessionStorage.setItem(TOKEN_KEY, data.accessToken);
    sessionStorage.setItem(TOKEN_EXPIRY_KEY, String(expiresAt));
    sessionStorage.setItem(TOKEN_TYPE_KEY, data.tokenType || "Bearer");

    return data;
}

/**
 * Retrieve the current valid access token, or null if the session has ended.
 */
export function getAccessToken() {
    const token = sessionStorage.getItem(TOKEN_KEY);
    const expiry = Number(sessionStorage.getItem(TOKEN_EXPIRY_KEY));

    if (!token || !expiry || Date.now() >= expiry) {
        logout();
        return null;
    }

    return token;
}

/**
 * Return the authorization header value, or null when signed out.
 */
export function getAuthorizationHeader() {
    const token = getAccessToken();

    if (!token) {
        return null;
    }

    const tokenType = sessionStorage.getItem(TOKEN_TYPE_KEY) || "Bearer";

    return `${tokenType} ${token}`;
}

/**
 * Check whether a valid session exists.
 */
export function isAuthenticated() {
    return getAccessToken() !== null;
}

/**
 * Clear the current authentication session.
 */
export function logout() {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(TOKEN_EXPIRY_KEY);
    sessionStorage.removeItem(TOKEN_TYPE_KEY);
}

/**
 * Only allow same-site relative paths as post-login destinations.
 * Anything else (absolute URLs, protocol-relative paths) falls back to a default.
 */
export function safeNextPath(value, fallback = "/my-listings.html") {
    if (typeof value !== "string" || !value.startsWith("/") || value.startsWith("//")) {
        return fallback;
    }

    if (value.includes("\\")) {
        return fallback;
    }

    return value;
}

/**
 * Send the visitor to sign in, returning them to the current page afterwards.
 */
export function redirectToLogin() {
    const next = window.location.pathname + window.location.search;
    window.location.assign(`/login.html?next=${encodeURIComponent(next)}`);
}


export async function requestPasswordReset(email) {
    const response = await fetch(`${AUTH_BASE}/forgot-password`, {
        method: "POST",
        headers: { "Content-Type": "application/json", "Accept": "application/json" },
        body: JSON.stringify({ email: email.trim() })
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) throw new Error(data.message || "We could not process that request.");
    return data;
}

export async function submitPasswordReset(token, password) {
    const response = await fetch(`${AUTH_BASE}/reset-password`, {
        method: "POST",
        headers: { "Content-Type": "application/json", "Accept": "application/json" },
        body: JSON.stringify({ token, password })
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
        const validationMessage = data.errors ? Object.values(data.errors)[0] : null;
        throw new Error(validationMessage || data.message || "We could not update your password.");
    }
    return data;
}
