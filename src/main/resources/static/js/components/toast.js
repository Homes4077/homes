/* ========================================
   HOMES - NOTIFICATIONS
   A single polite live region for success and error feedback.
   ======================================== */

let region = null;
let timer = null;

function ensureRegion() {
    if (region && document.body.contains(region)) {
        return region;
    }

    region = document.createElement("div");
    region.className = "toast";
    region.setAttribute("role", "status");
    region.setAttribute("aria-live", "polite");
    region.hidden = true;
    document.body.appendChild(region);

    return region;
}

/**
 * Show a short message. Errors use the assertive live region for clarity.
 */
export function notify(message, type = "success") {
    const element = ensureRegion();

    element.textContent = message;
    element.dataset.type = type;
    element.setAttribute("aria-live", type === "error" ? "assertive" : "polite");
    element.hidden = false;

    clearTimeout(timer);
    timer = setTimeout(() => {
        element.hidden = true;
        element.textContent = "";
    }, type === "error" ? 6000 : 3800);
}
