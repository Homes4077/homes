import { initPondRippleTransitions } from "./components/pond-ripple-transition.js";
import { initPasswordVisibility, initPasswordRequirements } from "./components/password-ui.js";
/* ========================================
   HOMES - APPLICATION SHELL
   Runs on every page: session-aware navigation, mobile menu, footer year.
   ======================================== */

import { isAuthenticated, logout } from "./services/auth.js";
import { getCurrentUser } from "./api/users.js";

const HOST_ROLES = ["LANDLORD", "AGENT", "ADMIN"];

function setCurrentYear() {
    const year = String(new Date().getFullYear());

    document.querySelectorAll("[data-current-year]").forEach(element => {
        element.textContent = year;
    });
}

function setupNavigationToggle() {
    const toggle = document.querySelector("[data-nav-toggle]");
    const panel = document.getElementById("site-nav");

    if (!toggle || !panel) return;

    const setOpen = open => {
        toggle.setAttribute("aria-expanded", String(open));
        toggle.setAttribute("aria-label", open ? "Close menu" : "Open menu");
        panel.dataset.open = String(open);
    };

    toggle.addEventListener("click", () => {
        setOpen(toggle.getAttribute("aria-expanded") !== "true");
    });

    document.addEventListener("keydown", event => {
        if (event.key === "Escape" && toggle.getAttribute("aria-expanded") === "true") {
            setOpen(false);
            toggle.focus();
        }
    });

    window.matchMedia("(min-width: 900px)").addEventListener("change", event => {
        if (event.matches) setOpen(false);
    });
}

function showOnly(selector, visible) {
    document.querySelectorAll(selector).forEach(element => {
        element.hidden = !visible;
    });
}

async function setupSession() {
    if (!isAuthenticated()) {
        showOnly("[data-when='member'], [data-when='host'], [data-when='admin']", false);
        showOnly("[data-when='guest']", true);
        return;
    }

    try {
        const user = await getCurrentUser();
        const roles = Array.isArray(user.roles) ? user.roles : [];
        const canHost = roles.some(role => HOST_ROLES.includes(role));

        document.querySelectorAll("[data-user-name]").forEach(element => {
            element.textContent = user.firstName || "Your account";
        });

        showOnly("[data-when='guest']", false);
        showOnly("[data-when='member']", true);
        showOnly("[data-when='host']", canHost);
        showOnly("[data-when='admin']", roles.includes("ADMIN"));
    } catch (error) {
        // An expired or revoked session falls back to the guest navigation.
        logout();
        showOnly("[data-when='member'], [data-when='host'], [data-when='admin']", false);
        showOnly("[data-when='guest']", true);
    }
}

function setupSignOut() {
    document.querySelectorAll("[data-sign-out]").forEach(button => {
        button.addEventListener("click", () => {
            logout();
            window.location.assign("/");
        });
    });
}

function init() {
    initPondRippleTransitions();
    initPasswordVisibility();
    initPasswordRequirements();
    setCurrentYear();
    setupNavigationToggle();
    setupSignOut();
    setupSession();
}

if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", init);
} else {
    init();
}
