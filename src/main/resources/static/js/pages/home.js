/* ========================================
   HOMES - HOME PAGE
   ======================================== */

import { searchProperties, getPropertyMedia } from "../api/properties.js";
import { createPropertyCard } from "../components/property-card.js";
import { notify } from "../components/toast.js";
import { createSavedHomes } from "../services/saved-homes.js";

const featuredContainer = document.getElementById("featured-properties");
const searchForm = document.getElementById("property-search-form");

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

function setStatus(container, text) {
    const message = document.createElement("p");
    message.className = "empty-state";
    message.textContent = text;
    container.replaceChildren(message);
}

async function renderFeatured() {
    if (!featuredContainer) return;

    setStatus(featuredContainer, "Finding the latest listings...");

    try {
        const [result] = await Promise.all([
            searchProperties({
                page: 0,
                size: 6,
                sortBy: "createdAt",
                sortDirection: "DESC"
            }),
            savedHomes.load()
        ]);

        if (!result.content || result.content.length === 0) {
            setStatus(featuredContainer, "No listings are published yet. Check back soon.");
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

        featuredContainer.replaceChildren(...cards);
    } catch (error) {
        console.error("Could not load listings:", error);
        setStatus(
            featuredContainer,
            "We couldn't load listings right now. Please refresh the page to try again."
        );
    }
}

function initialiseSearch() {
    if (!searchForm) return;

    searchForm.addEventListener("submit", event => {
        event.preventDefault();

        const params = new URLSearchParams();

        const location = document.getElementById("property-location")?.value.trim();
        const listingType = document.getElementById("listing-type")?.value;
        const propertyType = document.getElementById("property-type")?.value;

        if (location) params.set("location", location);
        if (listingType) params.set("listingType", listingType);
        if (propertyType) params.set("propertyType", propertyType);

        const query = params.toString();
        window.location.assign(query ? `/properties.html?${query}` : "/properties.html");
    });
}

initialiseSearch();
renderFeatured();
