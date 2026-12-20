/* ========================================
   HOMES - ENGAGEMENT API
   Saved homes, enquiries, viewing requests and listing reports.
   ======================================== */

import { apiRequest } from "./client.js";

/** Normalise list responses that may be a bare array or a paged object. */
function asList(data) {
    if (Array.isArray(data)) return data;
    if (data && Array.isArray(data.content)) return data.content;
    return [];
}

// SAVED HOMES

export async function getSavedProperties() {
    const data = await apiRequest(
        "/api/v1/users/me/saved-properties?page=0&size=100",
        { auth: true }
    );

    return asList(data);
}

export function saveProperty(propertyId) {
    return apiRequest(
        `/api/v1/users/me/saved-properties/${encodeURIComponent(propertyId)}`,
        { method: "POST", auth: true }
    );
}

export function removeSavedProperty(propertyId) {
    return apiRequest(
        `/api/v1/users/me/saved-properties/${encodeURIComponent(propertyId)}`,
        { method: "DELETE", auth: true }
    );
}

// ENQUIRIES

export function createEnquiry(propertyId, message) {
    return apiRequest(
        `/api/v1/properties/${encodeURIComponent(propertyId)}/enquiries`,
        { method: "POST", body: { message }, auth: true }
    );
}

export async function getSentEnquiries() {
    return asList(await apiRequest("/api/v1/enquiries/sent", { auth: true }));
}

export async function getReceivedEnquiries() {
    return asList(await apiRequest("/api/v1/enquiries/received", { auth: true }));
}

export function respondToEnquiry(enquiryId, response) {
    return apiRequest(
        `/api/v1/enquiries/${encodeURIComponent(enquiryId)}/respond`,
        { method: "PATCH", body: { response }, auth: true }
    );
}

export function closeEnquiry(enquiryId) {
    return apiRequest(
        `/api/v1/enquiries/${encodeURIComponent(enquiryId)}/close`,
        { method: "PATCH", auth: true }
    );
}

// VIEWING REQUESTS

export function createViewingRequest(propertyId, requestedFor, message) {
    const body = { requestedFor };

    if (message) {
        body.message = message;
    }

    return apiRequest(
        `/api/v1/properties/${encodeURIComponent(propertyId)}/viewing-requests`,
        { method: "POST", body, auth: true }
    );
}

export async function getRequestedViewings() {
    return asList(await apiRequest("/api/v1/viewing-requests/requested", { auth: true }));
}

export async function getReceivedViewings() {
    return asList(await apiRequest("/api/v1/viewing-requests/received", { auth: true }));
}

export function decideViewing(viewingId, decision, response) {
    const allowed = ["accept", "decline", "complete", "cancel"];

    if (!allowed.includes(decision)) {
        throw new Error("Unknown viewing action.");
    }

    const body = response ? { response } : undefined;

    return apiRequest(
        `/api/v1/viewing-requests/${encodeURIComponent(viewingId)}/${decision}`,
        { method: "PATCH", body, auth: true }
    );
}

// LISTING REPORTS

export function reportListing(propertyId, category, details) {
    return apiRequest(
        `/api/v1/properties/${encodeURIComponent(propertyId)}/reports`,
        { method: "POST", body: { category, details }, auth: true }
    );
}
