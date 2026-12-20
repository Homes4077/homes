/* ========================================
   HOMES - SAVED HOMES PAGE
   ======================================== */

import { getSavedProperties } from "../api/engagement.js";
import { getPropertyMedia } from "../api/properties.js";
import { createPropertyCard } from "../components/property-card.js";
import { notify } from "../components/toast.js";
import { isAuthenticated, redirectToLogin } from "../services/auth.js";
import { createSavedHomes } from "../services/saved-homes.js";

const grid = document.getElementById("saved-grid");
const countElement = document.getElementById("saved-count");
const statusElement = document.getElementById("saved-status");

const savedHomes = createSavedHomes();

function setStatus(text, type = "") {
    statusElement.textContent = text;
    statusElement.className = `page-status${type ? ` page-status--${type}` : ""}`;
    statusElement.hidden = !text;
}

function updateCount(total) {
    countElement.textContent = total === 0
        ? "You have no saved homes yet."
        : `${total} saved ${total === 1 ? "home" : "homes"}`;
}

function renderEmpty() {
    const wrapper = document.createElement("div");
    wrapper.className = "empty-panel";

    const heading = document.createElement("h2");
    heading.textContent = "Nothing saved yet";

    const text = document.createElement("p");
    text.textContent = "Tap the bookmark on any home you want to come back to. It will appear here.";

    const link = document.createElement("a");
    link.className = "button";
    link.href = "/properties.html";
    link.textContent = "Explore homes";

    wrapper.append(heading, text, link);
    grid.replaceChildren(wrapper);
}

async function renderSaved() {
    setStatus("");
    grid.replaceChildren();

    let saved = [];

    try {
        saved = await getSavedProperties();
    } catch (error) {
        setStatus(error.message || "We couldn't load your saved homes.", "error");
        countElement.textContent = "Saved homes unavailable";
        return;
    }

    updateCount(saved.length);

    if (saved.length === 0) {
        renderEmpty();
        return;
    }

    const cards = await Promise.all(
        saved.map(async item => {
            const property = item.property;
            let media = [];

            try {
                media = await getPropertyMedia(property.id);
            } catch (error) {
                console.warn(`Could not load media for ${property.id}`, error);
            }

            let card = null;

            card = createPropertyCard(property, media, {
                saved: true,
                onSaveToggle: async (target, wantSaved) => {
                    const state = await savedHomes.toggle(target, wantSaved);

                    if (!state) {
                        // Removing a saved home drops its card from the list.
                        card.remove();
                        updateCount(grid.querySelectorAll(".property-card").length);

                        if (!grid.querySelector(".property-card")) {
                            renderEmpty();
                        }

                        notify("Removed from your saved homes.");
                    }

                    return state;
                },
                onError: message => notify(message, "error")
            });

            return card;
        })
    );

    grid.replaceChildren(...cards);
}

if (!isAuthenticated()) {
    redirectToLogin();
} else {
    renderSaved();
}
