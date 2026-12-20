/* Homes signature fractured-glass page transition. */
const STORAGE_KEY = "homes:glass-navigation";
const DURATION = 820;
const SHARD_COUNT = 42;

// Build irregular, adjoining polygons by clipping the viewport against
// perpendicular bisectors. Unlike radial wedges, these read as broken glass.
function clipCell(polygon, site, other) {
    const nx = other.x - site.x;
    const ny = other.y - site.y;
    const limit = (other.x * other.x + other.y * other.y - site.x * site.x - site.y * site.y) / 2;
    const output = [];
    for (let i = 0; i < polygon.length; i++) {
        const a = polygon[i];
        const b = polygon[(i + 1) % polygon.length];
        const da = nx * a.x + ny * a.y - limit;
        const db = nx * b.x + ny * b.y - limit;
        const insideA = da <= 0;
        const insideB = db <= 0;
        if (insideA) output.push(a);
        if (insideA !== insideB) {
            const t = da / (da - db);
            output.push({ x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t });
        }
    }
    return output;
}

function seededSites(width, height) {
    let seed = 734921;
    const random = () => { seed = (seed * 16807) % 2147483647; return (seed - 1) / 2147483646; };
    const cols = 7, rows = 6;
    const sites = [];
    for (let row = 0; row < rows; row++) {
        for (let col = 0; col < cols; col++) {
            sites.push({
                x: (col + .5 + (random() - .5) * .72) * width / cols,
                y: (row + .5 + (random() - .5) * .72) * height / rows
            });
        }
    }
    // A few smaller fragments around the impact area make the fracture less uniform.
    for (let i = 0; i < SHARD_COUNT - sites.length; i++) {
        const angle = random() * Math.PI * 2;
        const radius = 35 + random() * Math.min(width, height) * .38;
        sites.push({ x: width / 2 + Math.cos(angle) * radius, y: height / 2 + Math.sin(angle) * radius });
    }
    return sites;
}

function makeShard(site, sites, index, width, height) {
    let polygon = [{ x: 0, y: 0 }, { x: width, y: 0 }, { x: width, y: height }, { x: 0, y: height }];
    for (const other of sites) {
        if (other === site) continue;
        polygon = clipCell(polygon, site, other);
        if (!polygon.length) break;
    }
    if (polygon.length < 3) return null;
    const points = polygon.map(p => `${(p.x / width * 100).toFixed(3)}% ${(p.y / height * 100).toFixed(3)}%`).join(",");
    const shard = document.createElement("i");
    shard.className = "homes-glass-shard";
    shard.style.setProperty("--shard-clip", `polygon(${points})`);
    const dx = site.x - width / 2;
    const dy = site.y - height / 2;
    const length = Math.max(1, Math.hypot(dx, dy));
    const travel = Math.max(width, height) * (.72 + (index % 5) * .12) + 120;
    const directionX = dx / length;
    const directionY = dy / length;
    const travelX = directionX * travel + Math.sin(index * 4.7) * 70;
    const travelY = directionY * travel + Math.cos(index * 3.1) * 65;
    shard.style.setProperty("--shard-x", `${travelX.toFixed(1)}px`);
    shard.style.setProperty("--shard-y", `${travelY.toFixed(1)}px`);
    shard.style.setProperty("--shard-near-x", `${(travelX * .12).toFixed(1)}px`);
    shard.style.setProperty("--shard-near-y", `${(travelY * .12).toFixed(1)}px`);
    shard.style.setProperty("--shard-far-depth", `${(40 + (index % 6) * 34) * 2}px`);
    shard.style.setProperty("--shard-rotate", `${(index % 2 ? 1 : -1) * (18 + (index * 17) % 48)}deg`);
    shard.style.setProperty("--shard-delay", `${(index % 7) * 11}ms`);
    shard.style.setProperty("--shard-depth", `${-40 - (index % 6) * 34}px`);
    return shard;
}

function createOverlay(mode) {
    const overlay = document.createElement("div");
    overlay.className = `homes-glass-transition is-${mode}`;
    overlay.setAttribute("aria-hidden", "true");
    const width = window.innerWidth;
    const height = window.innerHeight;
    const sites = seededSites(width, height);
    sites.forEach((site, index) => {
        const shard = makeShard(site, sites, index, width, height);
        if (shard) overlay.append(shard);
    });
    document.body.append(overlay);
    requestAnimationFrame(() => requestAnimationFrame(() => overlay.classList.add("is-active")));
    return overlay;
}

function isEligibleLink(link, event) {
    if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return false;
    if (!link || (link.target && link.target !== "_self") || link.hasAttribute("download")) return false;
    const raw = link.getAttribute("href");
    if (!raw || raw.startsWith("#") || /^(mailto:|tel:|javascript:)/i.test(raw)) return false;
    const url = new URL(link.href, window.location.href);
    return url.origin === window.location.origin && !(url.pathname === window.location.pathname && url.search === window.location.search);
}

export function initGlassTransitions() {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;

    try {
        if (sessionStorage.getItem(STORAGE_KEY) === "1") {
            sessionStorage.removeItem(STORAGE_KEY);
            const overlay = createOverlay("incoming");
            window.setTimeout(() => overlay.remove(), DURATION + 180);
        }
    } catch { /* Storage may be disabled. */ }

    document.addEventListener("click", event => {
        const target = event.target instanceof Element ? event.target : event.target?.parentElement;
        const link = target?.closest("a[href]");
        if (!isEligibleLink(link, event)) return;
        event.preventDefault();
        const destination = link.href;
        const overlay = createOverlay("outgoing");
        try { sessionStorage.setItem(STORAGE_KEY, "1"); } catch { /* Continue without session storage. */ }
        window.setTimeout(() => window.location.assign(destination), DURATION);
        window.setTimeout(() => overlay.remove(), DURATION + 1800);
    }, true);
}
