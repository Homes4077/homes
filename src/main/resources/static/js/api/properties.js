import { getAuthorizationHeader } from "../services/auth.js";

const API_BASE = "/api/v1/properties";

async function handleResponse(response) {
    if (!response.ok) {
        let message = `Request failed (${response.status})`;

        try {
            const error = await response.json();
            message = error.message || error.error || message;
        } catch {
            // Keep the default error message.
        }

        throw new Error(message);
    }

    if (response.status === 204) {
        return null;
    }

    return response.json();
}

function getAuthHeaders() {
    const authorization = getAuthorizationHeader();

    if (!authorization) {
        throw new Error("Please log in to manage your properties.");
    }

    return {
        "Accept": "application/json",
        "Authorization": authorization
    };
}

// PUBLIC PROPERTY SEARCH

export async function searchProperties(filters = {}) {
    const params = new URLSearchParams();

    const allowedFields = [
        "location",
        "county",
        "town",
        "neighbourhood",
        "listingType",
        "propertyType",
        "minPrice",
        "maxPrice",
        "bedrooms",
        "page",
        "size",
        "sortBy",
        "sortDirection"
    ];

    for (const field of allowedFields) {
        const value = filters[field];

        if (value !== undefined && value !== null && value !== "") {
            params.set(field, value);
        }
    }

    const query = params.toString();
    const url = query ? `${API_BASE}?${query}` : API_BASE;

    const response = await fetch(url, {
        method: "GET",
        headers: {
            "Accept": "application/json"
        }
    });

    return handleResponse(response);
}

// PUBLIC PROPERTY MEDIA

export async function getPropertyMedia(propertyId) {
    const response = await fetch(
        `${API_BASE}/${encodeURIComponent(propertyId)}/media`,
        {
            method: "GET",
            headers: {
                "Accept": "application/json"
            }
        }
    );

    return handleResponse(response);
}

// PUBLIC PROPERTY DETAILS

export async function getPropertyById(propertyId) {
    const response = await fetch(
        `${API_BASE}/${encodeURIComponent(propertyId)}`,
        {
            method: "GET",
            headers: {
                "Accept": "application/json"
            }
        }
    );

    return handleResponse(response);
}

// OWNER: GET ALL MY LISTINGS

export async function getMyProperties() {
    const response = await fetch(`${API_BASE}/my-listings`, {
        method: "GET",
        headers: getAuthHeaders()
    });

    return handleResponse(response);
}

// OWNER: GET ONE OF MY LISTINGS

export async function getMyPropertyById(propertyId) {
    const response = await fetch(
        `${API_BASE}/my-listings/${encodeURIComponent(propertyId)}`,
        {
            method: "GET",
            headers: getAuthHeaders()
        }
    );

    return handleResponse(response);
}

// OWNER: UPDATE A LISTING

export async function updateProperty(propertyId, propertyData) {
    const response = await fetch(
        `${API_BASE}/${encodeURIComponent(propertyId)}`,
        {
            method: "PUT",
            headers: {
                ...getAuthHeaders(),
                "Content-Type": "application/json"
            },
            body: JSON.stringify(propertyData)
        }
    );

    return handleResponse(response);
}

// OWNER: PUBLISH A DRAFT

export async function publishProperty(propertyId) {
    const response = await fetch(
        `${API_BASE}/${encodeURIComponent(propertyId)}/publish`,
        {
            method: "POST",
            headers: getAuthHeaders()
        }
    );

    return handleResponse(response);
}

// OWNER: ARCHIVE A LISTING

export async function archiveProperty(propertyId) {
    const response = await fetch(
        `${API_BASE}/${encodeURIComponent(propertyId)}`,
        {
            method: "DELETE",
            headers: getAuthHeaders()
        }
    );

    return handleResponse(response);
}

// OWNER: MARK A PROPERTY AS RENTED OR SOLD

export async function completeProperty(propertyId, status) {
    const allowedStatuses = ["RENTED", "SOLD"];

    if (!allowedStatuses.includes(status)) {
        throw new Error("Status must be RENTED or SOLD.");
    }

    const response = await fetch(
        `${API_BASE}/${encodeURIComponent(propertyId)}/complete?status=${status}`,
        {
            method: "PATCH",
            headers: getAuthHeaders()
        }
    );

    return handleResponse(response);
}