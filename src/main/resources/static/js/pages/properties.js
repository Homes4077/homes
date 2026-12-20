/* ========================================
   HOMES - EXPLORE PAGE
   ======================================== */

import { searchProperties, getPropertyMedia } from "../api/properties.js";
import { createPropertyCard } from "../components/property-card.js";
import { notify } from "../components/toast.js";
import { createSavedHomes } from "../services/saved-homes.js";

const filterForm = document.getElementById("properties-filter-form");
const resultsContainer = document.getElementById("properties-results");
const resultCount = document.getElementById("properties-result-count");
const pagination = document.getElementById("properties-pagination");

const PAGE_SIZE = 9;
const FILTER_FIELDS = [
    "location",
    "listingType",
    "propertyType",
    "minPrice",
    "maxPrice",
    "bedrooms"
];

const savedHomes = createSavedHomes();

async function announceSave(property, wantSaved) {
    const state = await savedHomes.toggle(property, wantSaved);

    if (state) {
        notify("Saved to your homes.");
    } else if (wantSaved === false) {
        notify("Removed from your saved homes.");
    }

    return state;
}

let currentPage = 0;
let currentFilters = {};
let requestId = 0;

function setStatus(text) {
    const message = document.createElement("p");
    message.className = "empty-state";
    message.textContent = text;
    resultsContainer.replaceChildren(message);
}

function readFiltersFromForm() {
    const filters = {};

    new FormData(filterForm).forEach((value, key) => {
        const trimmed = String(value).trim();

        if (trimmed !== "") {
            filters[key] = trimmed;
        }
    });

    return filters;
}

function applyFiltersToForm(filters) {
    FILTER_FIELDS.forEach(key => {
        const field = filterForm.elements.namedItem(key);

        if (field) {
            field.value = filters[key] ?? "";
        }
    });
}

function readFiltersFromUrl() {
    const params = new URLSearchParams(window.location.search);
    const filters = {};

    FILTER_FIELDS.forEach(key => {
        const value = params.get(key);

        if (value && value.trim() !== "") {
            filters[key] = value.trim();
        }
    });

    return filters;
}

async function loadProperties() {
    const thisRequest = ++requestId;

    resultCount.textContent = "Loading homes...";
    pagination.replaceChildren();
    setStatus("Finding homes...");

    try {
        const result = await searchProperties({
            ...currentFilters,
            page: currentPage,
            size: PAGE_SIZE,
            sortBy: "createdAt",
            sortDirection: "DESC"
        });

        if (thisRequest !== requestId) return;

        const total = result.totalElements;
        resultCount.textContent = `${total} ${total === 1 ? "home" : "homes"} found`;

        if (!result.content || result.content.length === 0) {
            setStatus("No homes match these filters yet. Try widening your search.");
            return;
        }

        const cards = await Promise.all(
            result.content.map(async property => {
                let media = [];

                try {
                    media = await getPropertyMedia(property.id);
                } catch (error) {
                    console.warn(`Could not load media for ${property.id}`, error);
                }

                return createPropertyCard(property, media, {
                    saved: savedHomes.has(property.id),
                    onSaveToggle: announceSave,
                    onError: message => notify(message, "error")
                });
            })
        );

        if (thisRequest !== requestId) return;

        resultsContainer.replaceChildren(...cards);
        renderPagination(result);
    } catch (error) {
        if (thisRequest !== requestId) return;

        console.error("Could not load properties:", error);
        resultCount.textContent = "Results unavailable";
        setStatus("We couldn't load homes right now. Please try again in a moment.");
    }
}

function paginationButton(label, { disabled = false, current = false, onClick, ariaLabel }) {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = label;
    button.disabled = disabled;

    if (ariaLabel) button.setAttribute("aria-label", ariaLabel);

    if (current) {
        button.setAttribute("aria-current", "page");
    }

    button.addEventListener("click", onClick);

    return button;
}

function renderPagination(result) {
    pagination.replaceChildren();

    if (result.totalPages <= 1) return;

    const goTo = page => {
        currentPage = page;
        loadProperties();
        document.getElementById("properties-results-top")?.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });
    };

    pagination.appendChild(paginationButton("Previous", {
        disabled: result.first,
        ariaLabel: "Previous page",
        onClick: () => goTo(currentPage - 1)
    }));

    for (let page = 0; page < result.totalPages; page++) {
        pagination.appendChild(paginationButton(String(page + 1), {
            current: page === currentPage,
            ariaLabel: page === currentPage
                ? `Page ${page + 1}, current page`
                : `Go to page ${page + 1}`,
            onClick: () => goTo(page)
        }));
    }

    pagination.appendChild(paginationButton("Next", {
        disabled: result.last,
        ariaLabel: "Next page",
        onClick: () => goTo(currentPage + 1)
    }));
}

function initialiseFilters() {
    filterForm.addEventListener("submit", event => {
        event.preventDefault();

        currentFilters = readFiltersFromForm();
        currentPage = 0;

        const params = new URLSearchParams(currentFilters);
        const query = params.toString();
        history.replaceState(null, "", query ? `?${query}` : window.location.pathname);

        loadProperties();
    });

    filterForm.addEventListener("reset", () => {
        window.setTimeout(() => {
            currentFilters = {};
            currentPage = 0;
            history.replaceState(null, "", window.location.pathname);
            loadProperties();
        });
    });
}

async function initialisePage() {
    currentFilters = readFiltersFromUrl();
    applyFiltersToForm(currentFilters);
    initialiseFilters();

    await savedHomes.load();
    loadProperties();
}

initialisePage();
