/* ========================================
   HOMES - API CLIENT
   Shared fetch wrapper: JSON handling, bearer auth and consistent errors.
   ======================================== */

import { getAuthorizationHeader, logout } from "../services/auth.js";

export class ApiError extends Error {
    constructor(message, status, data = null) {
        super(message);
        this.name = "ApiError";
        this.status = status;
        this.data = data;
    }
}

function messageFor(data, status) {
    if (data && typeof data.message === "string" && data.message.trim()) {
        return data.message;
    }

    switch (status) {
        case 400: return "Please check the details you entered.";
        case 401: return "Your session has ended. Please sign in again.";
        case 403: return "You do not have permission to do that.";
        case 404: return "We couldn't find what you were looking for.";
        case 409: return "That action conflicts with the current state.";
        default:  return "Something went wrong. Please try again.";
    }
}

/**
 * Perform a JSON request against the Homes API.
 * @param {string} path      Absolute API path, e.g. /api/v1/properties
 * @param {object} options   { method, body, auth }
 */
export async function apiRequest(path, { method = "GET", body, auth = false } = {}) {
    const headers = { "Accept": "application/json" };

    if (body !== undefined) {
        headers["Content-Type"] = "application/json";
    }

    if (auth) {
        const authorization = getAuthorizationHeader();

        if (!authorization) {
            throw new ApiError("Please sign in to continue.", 401);
        }

        headers["Authorization"] = authorization;
    }

    const response = await fetch(path, {
        method,
        headers,
        body: body !== undefined ? JSON.stringify(body) : undefined
    });

    if (response.status === 204) {
        return null;
    }

    const data = await response.json().catch(() => null);

    if (!response.ok) {
        if (response.status === 401 && auth) {
            logout();
        }

        throw new ApiError(messageFor(data, response.status), response.status, data);
    }

    return data;
}
