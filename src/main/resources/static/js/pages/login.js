/* ========================================
   HOMES - SIGN IN PAGE
   ======================================== */

import { login, isAuthenticated, safeNextPath } from "../services/auth.js";
import { getCurrentUser } from "../api/users.js";

const loginForm = document.getElementById("login-form");
const emailInput = document.getElementById("login-email");
const passwordInput = document.getElementById("login-password");
const statusElement = document.getElementById("login-status");
const submitButton = document.getElementById("login-submit");

const params = new URLSearchParams(window.location.search);
const requestedNext = params.get("next");
const destination = requestedNext ? safeNextPath(requestedNext) : null;

async function defaultDestination() {
    const user = await getCurrentUser();
    const roles = Array.isArray(user.roles) ? user.roles : [];
    const canHost = roles.includes("LANDLORD") || roles.includes("AGENT") || roles.includes("ADMIN");

    if (destination) {
        if ((destination === "/create-property.html" || destination === "/my-listings.html") && !canHost) {
            return "/";
        }
        if (destination === "/admin.html" && !roles.includes("ADMIN")) {
            return "/";
        }
        return destination;
    }

    if (roles.includes("ADMIN")) return "/admin.html";
    if (canHost) return "/my-listings.html";
    return "/";
}

function showStatus(text, type) {
    statusElement.textContent = text;
    statusElement.className = `auth-status${type ? ` auth-status--${type}` : ""}`;
}

if (params.get("registered") === "1") {
    showStatus("Your account is ready. Sign in to continue.", "success");
} else if (params.get("passwordReset") === "1") {
    showStatus("Your password has been updated. Sign in with your new password.", "success");
}

if (isAuthenticated()) {
    defaultDestination()
        .then(path => window.location.replace(path))
        .catch(() => window.location.replace("/"));
}

loginForm.addEventListener("submit", async event => {
    event.preventDefault();

    const email = emailInput.value.trim();
    const password = passwordInput.value;

    if (!loginForm.reportValidity()) {
        return;
    }

    submitButton.disabled = true;
    submitButton.textContent = "Signing in...";
    showStatus("");

    try {
        await login(email, password);
        showStatus("Signed in. Taking you there now...", "success");
        const path = await defaultDestination();
        window.location.replace(path);
    } catch (error) {
        showStatus(error.message || "We couldn't sign you in. Please try again.", "error");
        submitButton.disabled = false;
        submitButton.textContent = "Sign in";
        passwordInput.select();
    }
});
