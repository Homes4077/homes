/* ========================================
   HOMES - SAVED HOMES CONTROLLER
   Keeps a per-page set of saved property ids in step with the API.
   ======================================== */

import { isAuthenticated, redirectToLogin } from "./auth.js";
import {
    getSavedProperties,
    saveProperty,
    removeSavedProperty
} from "../api/engagement.js";

export function createSavedHomes() {
    const ids = new Set();
    let loaded = false;

    return {
        /** Load saved ids for the signed-in visitor. Safe to call when signed out. */
        async load() {
            if (!isAuthenticated()) {
                loaded = true;
                return;
            }

            try {
                const saved = await getSavedProperties();
                ids.clear();
                saved.forEach(item => item.property && ids.add(item.property.id));
            } catch (error) {
                console.warn("Could not load saved homes:", error);
            } finally {
                loaded = true;
            }
        },

        isLoaded() {
            return loaded;
        },

        has(propertyId) {
            return ids.has(propertyId);
        },

        /**
         * Save or unsave a property. Resolves with the new saved state.
         * Signed-out visitors are sent to sign in instead.
         */
        async toggle(property, wantSaved) {
            if (!isAuthenticated()) {
                redirectToLogin();
                return false;
            }

            if (wantSaved) {
                await saveProperty(property.id);
                ids.add(property.id);
            } else {
                await removeSavedProperty(property.id);
                ids.delete(property.id);
            }

            return wantSaved;
        }
    };
}
