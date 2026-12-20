import { requestPasswordReset } from "../services/auth.js";

const form = document.getElementById("forgot-password-form");
const emailInput = document.getElementById("forgot-email");
const status = document.getElementById("forgot-status");
const submit = document.getElementById("forgot-submit");

form.addEventListener("submit", async event => {
    event.preventDefault();
    if (!form.reportValidity()) return;
    submit.disabled = true;
    submit.textContent = "Sending...";
    status.textContent = "";
    status.className = "auth-status";
    try {
        const result = await requestPasswordReset(emailInput.value);
        status.textContent = result.message;
        status.classList.add("auth-status--success");
    } catch (error) {
        status.textContent = error.message || "We could not process that request.";
        status.classList.add("auth-status--error");
    } finally {
        submit.disabled = false;
        submit.textContent = "Send reset link";
    }
});
