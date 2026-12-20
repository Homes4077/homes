/* Homes: subtle pond ripples for navigation, pointer movement and touch scrolling. */
const STORAGE_KEY = "homes:pond-ripple-navigation";
const DURATION = 560;
const activeTrails = new Set();
const MAX_ACTIVE_TRAILS = 4;

function createRipple(x = 50, y = 50, mode = "outgoing") {
    const overlay = document.createElement("div");
    overlay.className = `homes-pond-ripple is-${mode}`;
    overlay.setAttribute("aria-hidden", "true");
    overlay.style.setProperty("--ripple-x", `${x}%`);
    overlay.style.setProperty("--ripple-y", `${y}%`);

    for (let i = 0; i < 3; i++) {
        const ring = document.createElement("span");
        ring.className = "homes-pond-ripple__ring";
        ring.style.setProperty("--ring-index", String(i));
        overlay.append(ring);
    }

    document.body.append(overlay);
    requestAnimationFrame(() => overlay.classList.add("is-active"));
    window.setTimeout(() => overlay.remove(), DURATION + 180);
    return overlay;
}

function createWaterTrail(x, y) {
    const trail = document.createElement("div");
    trail.className = "homes-water-trail";
    trail.setAttribute("aria-hidden", "true");
    trail.style.setProperty("--water-x", `${x}px`);
    trail.style.setProperty("--water-y", `${y}px`);
    for (let i = 0; i < 3; i++) trail.append(document.createElement("span"));

    document.body.append(trail);
    activeTrails.add(trail);
    while (activeTrails.size > MAX_ACTIVE_TRAILS) {
        const oldest = activeTrails.values().next().value;
        oldest?.remove();
        activeTrails.delete(oldest);
    }
    window.setTimeout(() => {
        trail.remove();
        activeTrails.delete(trail);
    }, 760);
}

function eligibleLink(link, event) {
    if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return false;
    if (!link || (link.target && link.target !== "_self") || link.hasAttribute("download")) return false;
    const href = link.getAttribute("href");
    if (!href || href.startsWith("#") || /^(mailto:|tel:|javascript:)/i.test(href)) return false;
    const destination = new URL(link.href, window.location.href);
    return destination.origin === window.location.origin &&
        !(destination.pathname === window.location.pathname && destination.search === window.location.search && destination.hash === window.location.hash);
}

function isFormControl(target) {
    return Boolean(target?.closest?.("input, textarea, select, [contenteditable='true']"));
}

export function initPondRippleTransitions() {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;

    try {
        const pending = sessionStorage.getItem(STORAGE_KEY);
        if (pending) {
            sessionStorage.removeItem(STORAGE_KEY);
            const [x, y] = pending.split(",").map(Number);
            createRipple(Number.isFinite(x) ? x : 50, Number.isFinite(y) ? y : 50, "incoming");
        }
    } catch { /* Storage may be unavailable; normal navigation remains functional. */ }

    let lastMouse = { x: -1000, y: -1000, time: 0 };
    let lastTouch = { x: -1000, y: -1000, time: 0 };

    const track = (x, y, pointerType) => {
        if (document.hidden) return;
        const state = pointerType === "touch" ? lastTouch : lastMouse;
        const now = performance.now();
        const minimumDistance = pointerType === "touch" ? 42 : 58;
        const minimumInterval = pointerType === "touch" ? 105 : 125;
        const distance = Math.hypot(x - state.x, y - state.y);
        if (distance < minimumDistance || now - state.time < minimumInterval) return;
        state.x = x;
        state.y = y;
        state.time = now;
        createWaterTrail(x, y);
    };

    document.addEventListener("pointermove", event => {
        if (event.pointerType === "mouse" || event.pointerType === "pen") {
            track(event.clientX, event.clientY, "mouse");
        }
    }, { passive: true });

    // touchmove is passive so the browser's native scrolling is never blocked.
    document.addEventListener("touchmove", event => {
        const touch = event.changedTouches?.[0];
        if (touch) track(touch.clientX, touch.clientY, "touch");
    }, { passive: true });

    document.addEventListener("pointerdown", event => {
        const target = event.target instanceof Element ? event.target : event.target?.parentElement;
        if (target?.closest("a[href]") || isFormControl(target)) return;
        if (event.pointerType === "mouse" || event.pointerType === "touch" || event.pointerType === "pen") {
            createWaterTrail(event.clientX, event.clientY);
        }
    }, { passive: true });

    document.addEventListener("click", event => {
        const target = event.target instanceof Element ? event.target : event.target?.parentElement;
        const link = target?.closest("a[href]");
        if (!eligibleLink(link, event)) return;

        const destination = link.href;
        const x = Math.max(0, Math.min(100, (event.clientX / window.innerWidth) * 100));
        const y = Math.max(0, Math.min(100, (event.clientY / window.innerHeight) * 100));
        event.preventDefault();
        try { sessionStorage.setItem(STORAGE_KEY, `${x},${y}`); } catch { /* Continue without incoming ripple. */ }
        createRipple(x, y, "outgoing");
        window.setTimeout(() => window.location.assign(destination), DURATION - 30);
    }, true);
}
