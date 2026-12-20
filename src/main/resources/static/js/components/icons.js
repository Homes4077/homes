/* ========================================
   HOMES - ICONS
   Single-weight line icons on a 24px grid. Static markup only.
   ======================================== */

const PATHS = {
    bookmark: '<path d="M6.5 3.5h11v17l-5.5-4-5.5 4z"/>',
    pin: '<path d="M12 21s-6.5-5.6-6.5-11a6.5 6.5 0 0 1 13 0c0 5.4-6.5 11-6.5 11z"/><circle cx="12" cy="10" r="2.3"/>',
    bed: '<path d="M3 18.5V6.5M3 14.5h18v4M21 14.5v-3a3 3 0 0 0-3-3h-7.5v6"/><circle cx="7" cy="11.5" r="1.7"/>',
    bath: '<path d="M3.5 12.5h17v2.5a4 4 0 0 1-4 4h-9a4 4 0 0 1-4-4zM6.5 12.5V6a2.2 2.2 0 0 1 4.2-.9M8 19.5l-1 2M16 19.5l1 2"/>',
    home: '<path d="M4 10.5 12 4l8 6.5V20H4z"/><path d="M10 20v-5h4v5"/>',
    play: '<path d="M8 5.5v13l10.5-6.5z"/>',
    arrow: '<path d="M4.5 12h15M13.5 6.5 19 12l-5.5 5.5"/>',
    close: '<path d="M6 6l12 12M18 6 6 18"/>',
    prev: '<path d="M15 5.5 8.5 12l6.5 6.5"/>',
    next: '<path d="M9 5.5l6.5 6.5L9 18.5"/>',
    mail: '<rect x="3.5" y="5.5" width="17" height="13"/><path d="m4 6.5 8 6.5 8-6.5"/>',
    calendar: '<rect x="3.5" y="5" width="17" height="15.5"/><path d="M3.5 10h17M8 3v4M16 3v4"/>',
    flag: '<path d="M5.5 21V4h11.5l-2 4.5 2 4.5H5.5"/>',
    upload: '<path d="M12 15.5V4M7.5 8.5 12 4l4.5 4.5M4 20h16"/>',
    check: '<path d="m5 12.5 4.5 4.5L19 7.5"/>',
    trash: '<path d="M4.5 7h15M9.5 7V4.5h5V7M6.5 7l1 13h9l1-13"/>',
    user: '<circle cx="12" cy="8.5" r="3.8"/><path d="M4.5 20.5a7.5 7.5 0 0 1 15 0"/>'
};

/**
 * Create an inline SVG icon element.
 * @param {string} name   Key in PATHS
 * @param {number} size   Pixel size (default 20)
 */
export function icon(name, size = 20) {
    const markup = PATHS[name];

    if (!markup) {
        throw new Error(`Unknown icon: ${name}`);
    }

    const wrapper = document.createElement("span");

    wrapper.innerHTML =
        `<svg class="icon" width="${size}" height="${size}" viewBox="0 0 24 24" ` +
        `fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="square" ` +
        `stroke-linejoin="miter" aria-hidden="true" focusable="false">${markup}</svg>`;

    return wrapper.firstElementChild;
}
