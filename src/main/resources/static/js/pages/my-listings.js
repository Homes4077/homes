
import {
    getMyProperties,
    getPropertyMedia,
    publishProperty,
    archiveProperty,
    completeProperty
} from "../api/properties.js";

import {
    isAuthenticated,
    logout
} from "../services/auth.js";

// ========================================
// DASHBOARD ELEMENTS
// ========================================

const listingsContainer = document.getElementById("dashboard-listings");
const statusElement = document.getElementById("dashboard-status");
const listingCount = document.getElementById("listing-count");

const totalElement = document.getElementById("total-listings");
const publishedElement = document.getElementById("published-listings");
const draftElement = document.getElementById("draft-listings");
const completedElement = document.getElementById("completed-listings");

const filterButtons = document.querySelectorAll("[data-filter]");
const logoutButton = document.getElementById("logout-button");

let allProperties = [];
let activeFilter = "ALL";

// ========================================
// PAGE INITIALISATION
// ========================================

const yearElement = document.getElementById("current-year");

if (yearElement) {
    yearElement.textContent = new Date().getFullYear();
}

if (!isAuthenticated()) {
    window.location.replace("/login.html");
} else {
    initialiseDashboard();
}

logoutButton?.addEventListener("click", () => {
    logout();
    window.location.replace("/");
});

// ========================================
// STATUS HELPERS
// ========================================

function isCompleted(property) {
    return property.status === "RENTED" ||
        property.status === "SOLD";
}

function matchesFilter(property) {
    switch (activeFilter) {
        case "PUBLISHED":
            return property.status === "PUBLISHED";

        case "DRAFT":
            return property.status === "DRAFT";

        case "ARCHIVED":
            return property.status === "ARCHIVED";

        case "COMPLETED":
            return isCompleted(property);

        default:
            return true;
    }
}

// ========================================
// STATUS MESSAGES
// ========================================

function showStatus(message, type = "") {
    statusElement.textContent = message;
    statusElement.className = "auth-status";
    statusElement.hidden = false;

    if (type) {
        statusElement.classList.add(`auth-status--${type}`);
    }
}

function clearStatus() {
    statusElement.textContent = "";
    statusElement.hidden = true;
    statusElement.className = "auth-status";
}

// ========================================
// DASHBOARD SUMMARY
// ========================================

function updateSummary() {
    totalElement.textContent = allProperties.length;

    publishedElement.textContent = allProperties.filter(
        property => property.status === "PUBLISHED"
    ).length;

    draftElement.textContent = allProperties.filter(
        property => property.status === "DRAFT"
    ).length;

    completedElement.textContent = allProperties.filter(
        isCompleted
    ).length;
}

// ========================================
// FORMATTING
// ========================================

function formatPrice(property) {
    return new Intl.NumberFormat("en-KE", {
        style: "currency",
        currency: property.currency || "KES",
        maximumFractionDigits: 0
    }).format(property.price);
}

function formatStatus(status) {
    const labels = {
        DRAFT: "Draft",
        PUBLISHED: "Published",
        ARCHIVED: "Archived",
        RENTED: "Rented",
        SOLD: "Sold"
    };

    return labels[status] || status;
}

function getLocation(property) {
    return [
        property.neighbourhood,
        property.town,
        property.county
    ].filter(Boolean).join(", ");
}

function createElement(tag, className, text) {
    const element = document.createElement(tag);

    if (className) {
        element.className = className;
    }

    if (text !== undefined) {
        element.textContent = text;
    }

    return element;
}

// ========================================
// PROPERTY MEDIA
// ========================================

async function getCoverImage(propertyId) {
    try {
        const media = await getPropertyMedia(propertyId);

        if (!Array.isArray(media)) {
            return null;
        }

        const image = media.find(item =>
            item.mediaType === "IMAGE" ||
            item.type === "IMAGE"
        );

        return image?.url || image?.secureUrl || image?.mediaUrl || null;

    } catch (error) {
        console.warn(`Could not load media for ${propertyId}:`, error);
        return null;
    }
}

// ========================================
// PROPERTY CARD
// ========================================

function createPropertyCard(property, imageUrl) {
    const card = createElement("article", "dashboard-property-card");

    const imageContainer = createElement(
        "div",
        "dashboard-property-card__image"
    );

    if (imageUrl) {
        const image = document.createElement("img");
        image.src = imageUrl;
        image.alt = property.title;
        image.loading = "lazy";
        imageContainer.appendChild(image);
    } else {
        imageContainer.appendChild(
            createElement("span", "", "No image available")
        );
    }

    const status = createElement(
        "span",
        `dashboard-property-card__status status--${property.status.toLowerCase()}`,
        formatStatus(property.status)
    );

    imageContainer.appendChild(status);

    const content = createElement(
        "div",
        "dashboard-property-card__content"
    );

    const title = createElement(
        "h3",
        "dashboard-property-card__title",
        property.title
    );

    const price = createElement(
        "p",
        "dashboard-property-card__price",
        formatPrice(property)
    );

    const location = createElement(
        "p",
        "dashboard-property-card__location",
        getLocation(property) || "Location not specified"
    );

    const type = createElement(
        "p",
        "dashboard-property-card__type",
        `${property.listingType || ""} · ${property.propertyType || ""}`
    );

    const details = createElement(
        "div",
        "dashboard-property-card__details"
    );

    if (property.bedrooms !== null && property.bedrooms !== undefined) {
        details.appendChild(
            createElement("span", "", `${property.bedrooms} bedrooms`)
        );
    }

    if (property.bathrooms !== null && property.bathrooms !== undefined) {
        details.appendChild(
            createElement("span", "", `${property.bathrooms} bathrooms`)
        );
    }

    content.append(
        title,
        price,
        location,
        type,
        details
    );

    const actions = createElement(
        "div",
        "dashboard-property-card__actions"
    );

    addPropertyActions(actions, property);

    card.append(imageContainer, content, actions);

    return card;
}

// ========================================
// PROPERTY ACTIONS
// ========================================

function createActionButton(label, action, className = "") {
    const button = createElement(
        "button",
        className,
        label
    );

    button.type = "button";
    button.dataset.action = action;

    return button;
}

function addPropertyActions(container, property) {
    if (["DRAFT", "PUBLISHED", "ARCHIVED"].includes(property.status)) {
        const editLink = createElement("a", "button button--secondary", "Edit listing");
        editLink.href = `/create-property.html?id=${encodeURIComponent(property.id)}`;
        container.appendChild(editLink);
    }

    if (property.status === "DRAFT") {
        container.appendChild(
            createActionButton("Publish listing", "publish", "button")
        );
    }

    if (property.status === "PUBLISHED") {
        container.appendChild(
            createActionButton("Mark as completed", "complete", "button")
        );
    }

    if (
        property.status === "DRAFT" ||
        property.status === "PUBLISHED"
    ) {
        container.appendChild(
            createActionButton("Archive", "archive", "button button--secondary")
        );
    }

    if (property.status === "PUBLISHED") {
        const viewLink = createElement("a", "text-link", "View listing");

        viewLink.href = `/property.html?id=${encodeURIComponent(property.id)}`;

        container.appendChild(viewLink);
    }
}

// ========================================
// RENDER LISTINGS
// ========================================

async function renderListings() {
    const filteredProperties = allProperties.filter(matchesFilter);

    listingsContainer.replaceChildren();

    listingCount.textContent =
        `${filteredProperties.length} ${
            filteredProperties.length === 1 ? "listing" : "listings"
        }`;

    if (filteredProperties.length === 0) {
        const emptyState = createElement(
            "div",
            "dashboard-empty-state"
        );

        const heading = createElement(
            "h3",
            "",
            allProperties.length === 0
                ? "You haven't created any listings yet."
                : "No listings in this category."
        );

        const message = createElement(
            "p",
            "",
            allProperties.length === 0
                ? "Create your first property listing to get started."
                : "Try selecting another status filter."
        );

        emptyState.append(heading, message);

        if (allProperties.length === 0) {
            const link = createElement(
                "a",
                "button",
                "Create your first listing"
            );

            link.href = "/create-property.html";
            emptyState.appendChild(link);
        }

        listingsContainer.appendChild(emptyState);
        return;
    }

    for (const property of filteredProperties) {
        const imageUrl = await getCoverImage(property.id);

        listingsContainer.appendChild(
            createPropertyCard(property, imageUrl)
        );
    }
}

// ========================================
// FILTERS
// ========================================

filterButtons.forEach(button => {
    button.addEventListener("click", async () => {
        activeFilter = button.dataset.filter;

        filterButtons.forEach(filterButton => {
            const active = filterButton === button;

            filterButton.classList.toggle("active", active);
            filterButton.setAttribute("aria-pressed", String(active));
        });

        clearStatus();
        await renderListings();
    });
});

// ========================================
// PROPERTY ACTION HANDLING
// ========================================

listingsContainer.addEventListener("click", async event => {
    const button = event.target.closest("[data-action]");

    if (!button) {
        return;
    }

    const card = button.closest(".dashboard-property-card");

    if (!card) {
        return;
    }

    const propertyIndex = Array.from(
        listingsContainer.children
    ).indexOf(card);

    const filteredProperties = allProperties.filter(matchesFilter);
    const property = filteredProperties[propertyIndex];

    if (!property) {
        return;
    }

    const action = button.dataset.action;

    if (action === "archive") {
        if (!confirm(`Archive "${property.title}"?`)) {
            return;
        }

        await performAction(
            button,
            () => archiveProperty(property.id),
            "Property archived successfully."
        );
    }

    if (action === "publish") {
        if (!confirm(`Publish "${property.title}"?`)) {
            return;
        }

        await performAction(
            button,
            () => publishProperty(property.id),
            "Property published successfully."
        );
    }

    if (action === "complete") {
        const status = property.listingType === "RENT"
            ? "RENTED"
            : "SOLD";

        const confirmation = status === "RENTED"
            ? "Mark this property as rented?"
            : "Mark this property as sold?";

        if (!confirm(confirmation)) {
            return;
        }

        await performAction(
            button,
            () => completeProperty(property.id, status),
            `Property marked as ${status.toLowerCase()} successfully.`
        );
    }
});

async function performAction(button, action, successMessage) {
    button.disabled = true;
    const originalText = button.textContent;
    button.textContent = "Please wait...";

    try {
        await action();

        showStatus(successMessage, "success");

        await loadDashboard();

    } catch (error) {
        console.error("Property action failed:", error);

        showStatus(
            error.message || "The action could not be completed.",
            "error"
        );

        button.disabled = false;
        button.textContent = originalText;
    }
}

// ========================================
// LOAD DASHBOARD
// ========================================

async function loadDashboard() {
    listingsContainer.replaceChildren();

    listingsContainer.appendChild(
        createElement("p", "dashboard-loading", "Loading your properties...")
    );

    try {
        const properties = await getMyProperties();

        allProperties = Array.isArray(properties)
            ? properties
            : properties.content || [];

        updateSummary();

        await renderListings();

    } catch (error) {
        console.error("Dashboard loading failed:", error);

        if (
            error.message.toLowerCase().includes("session") ||
            error.message.toLowerCase().includes("unauthorized") ||
            error.message.includes("401")
        ) {
            logout();
            window.location.replace("/login.html");
            return;
        }

        listingsContainer.replaceChildren();

        listingsContainer.appendChild(
            createElement(
                "p",
                "dashboard-error",
                error.message || "Unable to load your listings."
            )
        );

        listingCount.textContent = "Unable to load listings";
    }
}

async function initialiseDashboard() {
    await loadDashboard();
}
