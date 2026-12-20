const PASSWORD_RULES = {
    length: value => value.length >= 8 && value.length <= 64,
    letter: value => /[A-Za-z]/.test(value),
    number: value => /[0-9]/.test(value),
    special: value => /[^A-Za-z0-9\s]/.test(value)
};

export function initPasswordVisibility() {
    document.querySelectorAll("[data-password-toggle]").forEach(button => {
        const input = document.getElementById(button.dataset.target);
        if (!input) return;

        button.addEventListener("click", () => {
            const reveal = input.type === "password";
            input.type = reveal ? "text" : "password";
            button.textContent = reveal ? "Hide" : "Show";
            button.setAttribute("aria-pressed", String(reveal));
            button.setAttribute("aria-label", `${reveal ? "Hide" : "Show"} password`);
            input.focus({ preventScroll: true });
        });
    });
}

export function initPasswordRequirements() {
    document.querySelectorAll("[data-password-rules-for]").forEach(list => {
        const input = document.getElementById(list.dataset.passwordRulesFor);
        if (!input) return;

        const update = () => {
            const value = input.value;
            Object.entries(PASSWORD_RULES).forEach(([rule, test]) => {
                const item = list.querySelector(`[data-rule="${rule}"]`);
                if (!item) return;
                const valid = value.length > 0 && test(value);
                item.classList.toggle("is-valid", valid);
                item.setAttribute("aria-label", `${item.textContent.trim()}: ${valid ? "met" : "not met"}`);
            });
        };

        input.addEventListener("input", update);
        update();
    });
}
