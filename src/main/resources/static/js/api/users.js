import { apiRequest } from "./client.js";

export function getCurrentUser() {
    return apiRequest("/api/v1/users/me", { auth: true });
}

export function registerAccount(details) {
    return apiRequest("/api/v1/auth/register", {
        method: "POST",
        body: details
    });
}
