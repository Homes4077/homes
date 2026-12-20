/* ========================================
   HOMES - CREATE ACCOUNT PAGE
   ======================================== */

import { registerAccount } from "../api/users.js";
import { isAuthenticated } from "../services/auth.js";

const form = document.getElementById("register-form");
const statusElement = document.getElementById("register-status");
const submitButton = document.getElementById("register-submit");
const passwordInput = document.getElementById("register-password");
const confirmInput = document.getElementById("register-confirm");

if (isAuthenticated()) {
    window.location.replace("/");
}

function showStatus(text, type = "") {
    statusElement.textContent = text;
    statusElement.className = `auth-status${type ? ` auth-status--${type}` : ""}`;
}

confirmInput.addEventListener("input", () => {
    confirmInput.setCustomValidity(
        confirmInput.value && confirmInput.value !== passwordInput.value
            ? "The passwords do not match."
            : ""
    );
});

passwordInput.addEventListener("input", () => {
    confirmInput.dispatchEvent(new Event("input"));
});

form.addEventListener("submit", async event => {
    event.preventDefault();

    if (!form.reportValidity()) {
        return;
    }

    const data = new FormData(form);
    const phone = String(data.get("phoneNumber") || "").trim();

    const payload = {
        firstName: String(data.get("firstName")).trim(),
        lastName: String(data.get("lastName")).trim(),
        email: String(data.get("email")).trim(),
        password: String(data.get("password"))
    };

    if (phone) {
        payload.phoneNumber = phone;
    }

    submitButton.disabled = true;
    submitButton.textContent = "Creating account...";
    showStatus("");

    try {
        await registerAccount(payload);
        window.location.assign("/login.html?registered=1");
    } catch (error) {
        showStatus(error.message || "We couldn't create your account. Please try again.", "error");
        submitButton.disabled = false;
        submitButton.textContent = "Create account";
    }
});
