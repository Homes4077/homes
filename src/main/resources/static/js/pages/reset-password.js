import { submitPasswordReset } from "../services/auth.js";

const form = document.getElementById("reset-password-form");
const passwordInput = document.getElementById("reset-password");
const confirmInput = document.getElementById("reset-confirm");
const status = document.getElementById("reset-status");
const submit = document.getElementById("reset-submit");
const token = new URLSearchParams(window.location.search).get("token") || "";

function checkMatch() {
    confirmInput.setCustomValidity(
        confirmInput.value && confirmInput.value !== passwordInput.value
            ? "The passwords do not match." : ""
    );
}
passwordInput.addEventListener("input", checkMatch);
confirmInput.addEventListener("input", checkMatch);

if (!token) {
    status.textContent = "This reset link is missing or invalid. Request a new password reset link.";
    status.classList.add("auth-status--error");
    submit.disabled = true;
}

form.addEventListener("submit", async event => {
    event.preventDefault();
    checkMatch();
    if (!form.reportValidity() || !token) return;
    submit.disabled = true;
    submit.textContent = "Updating...";
    status.textContent = "";
    status.className = "auth-status";
    try {
        const result = await submitPasswordReset(token, passwordInput.value);
        status.textContent = result.message;
        status.classList.add("auth-status--success");
        form.reset();
        window.setTimeout(() => window.location.assign("/login.html?passwordReset=1"), 1600);
    } catch (error) {
        status.textContent = error.message || "We could not update your password.";
        status.classList.add("auth-status--error");
        submit.disabled = false;
        submit.textContent = "Update password";
    }
});
