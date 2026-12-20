/* ========================================
   HOMES - PROPERTY DETAIL PAGE
   ======================================== */

import { getPropertyById, getPropertyMedia } from "../api/properties.js";
import {
    createEnquiry,
    createViewingRequest,
    reportListing
} from "../api/engagement.js";
import { isAuthenticated, redirectToLogin } from "../services/auth.js";
import { createSavedHomes } from "../services/saved-homes.js";
import { notify } from "../components/toast.js";
import {
    formatPrice,
    formatPropertyType,
    formatLocation
} from "../components/property-card.js";

const $ = id => document.getElementById(id);

const els = {
    status: $("property-status"),
    view: $("property-view"),
    crumb: $("crumb-title"),
    listing: $("property-listing"),
    type: $("property-type"),
    state: $("property-state"),
    title: $("property-title"),
    location: $("property-location"),
    gallery: $("property-gallery"),
    description: $("property-description"),
    facts: $("property-facts"),
    address: $("property-address"),
    map: $("property-map"),
    mapFallback: $("property-map-fallback"),
    mapsLink: $("property-maps-link"),
    videos: $("property-videos"),
    videoList: $("property-video-list"),
    price: $("property-price"),
    save: $("property-save"),
    guestPrompt: $("guest-prompt"),
    guestSignIn: $("guest-signin"),
    contactTools: $("contact-tools"),
    enquiryForm: $("enquiry-form"),
    enquiryMessage: $("enquiry-message"),
    enquiryStatus: $("enquiry-status"),
    viewingForm: $("viewing-form"),
    viewingDate: $("viewing-date"),
    viewingMessage: $("viewing-message"),
    viewingStatus: $("viewing-status"),
    reportForm: $("report-form"),
    reportStatus: $("report-status"),
    dialog: $("photo-dialog"),
    dialogImage: $("photo-dialog-image"),
    dialogCounter: $("photo-dialog-counter"),
    dialogPrev: $("photo-dialog-prev"),
    dialogNext: $("photo-dialog-next"),
    dialogClose: $("photo-dialog-close")
};

const savedHomes = createSavedHomes();

const LISTING_LABEL = { RENT: "For rent", SALE: "For sale" };

const STATE_LABEL = {
    RENTED: "Rented",
    SOLD: "Sold",
    SUSPENDED: "Unavailable"
};

let property = null;
let photos = [];
let dialogIndex = 0;

/* ---------- helpers ---------- */

function setFormStatus(node, text, type = "") {
    node.textContent = text;
    node.className = `form-status${type ? ` form-status--${type}` : ""}`;
}

function formatDateTimeLocal(date) {
    const pad = value => String(value).padStart(2, "0");

    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
        + `T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

function setDetail(term, value) {
    const row = document.createElement("div");
    const dt = document.createElement("dt");
    const dd = document.createElement("dd");

    dt.textContent = term;
    dd.textContent = value;
    row.append(dt, dd);
    els.facts.appendChild(row);
}

function mapsUrl(query) {
    return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(query)}`;
}

/* ---------- gallery and lightbox ---------- */

function renderGallery() {
    els.gallery.replaceChildren();
    els.gallery.classList.toggle("gallery--single", photos.length === 1);

    if (photos.length === 0) {
        const empty = document.createElement("p");
        empty.className = "gallery__empty";
        empty.textContent = "No photographs have been added to this listing yet.";
        els.gallery.appendChild(empty);
        return;
    }

    photos.forEach((photo, index) => {
        const button = document.createElement("button");
        button.type = "button";
        button.className = index === 0 ? "gallery__item gallery__item--lead" : "gallery__item";
        button.setAttribute("aria-label", `Open photograph ${index + 1} of ${photos.length}`);

        const image = document.createElement("img");
        image.src = photo.mediaUrl;
        image.alt = `${property.title}, photograph ${index + 1} of ${photos.length}`;
        image.loading = index === 0 ? "eager" : "lazy";
        image.decoding = "async";

        image.addEventListener("error", () => {
            image.replaceWith(Object.assign(document.createElement("span"), {
                className: "gallery__fallback",
                textContent: "Photograph unavailable"
            }));
        });

        button.appendChild(image);
        button.addEventListener("click", () => openDialog(index));
        els.gallery.appendChild(button);
    });
}

function renderDialog() {
    const photo = photos[dialogIndex];

    els.dialogImage.src = photo.mediaUrl;
    els.dialogImage.alt = `${property.title}, photograph ${dialogIndex + 1} of ${photos.length}`;
    els.dialogCounter.textContent = `${dialogIndex + 1} / ${photos.length}`;

    const single = photos.length < 2;
    els.dialogPrev.hidden = single;
    els.dialogNext.hidden = single;
}

function openDialog(index) {
    dialogIndex = index;
    renderDialog();
    els.dialog.showModal();
    els.dialogClose.focus();
}

function step(direction) {
    dialogIndex = (dialogIndex + direction + photos.length) % photos.length;
    renderDialog();
}

function initialiseDialog() {
    els.dialogClose.addEventListener("click", () => els.dialog.close());
    els.dialogPrev.addEventListener("click", () => step(-1));
    els.dialogNext.addEventListener("click", () => step(1));

    els.dialog.addEventListener("click", event => {
        if (event.target === els.dialog) els.dialog.close();
    });

    els.dialog.addEventListener("keydown", event => {
        if (event.key === "ArrowLeft") step(-1);
        if (event.key === "ArrowRight") step(1);
    });
}

/* ---------- details ---------- */

function renderFacts() {
    els.facts.replaceChildren();

    setDetail("Listing", LISTING_LABEL[property.listingType] || "Listing");
    setDetail("Property type", formatPropertyType(property.propertyType));

    if (property.bedrooms !== null && property.bedrooms !== undefined) {
        setDetail("Bedrooms", String(property.bedrooms));
    }

    if (property.bathrooms !== null && property.bathrooms !== undefined) {
        setDetail("Bathrooms", String(property.bathrooms));
    }

    if (property.county) setDetail("County", property.county);
    if (property.town) setDetail("Town", property.town);
    if (property.neighbourhood) setDetail("Neighbourhood", property.neighbourhood);
}

function hasCoordinates() {
    return typeof property.latitude === "number" && typeof property.longitude === "number";
}

function renderMap(addressLine) {
    const query = addressLine || formatLocation(property);

    els.address.textContent = addressLine || formatLocation(property) || "Address on request";
    els.mapsLink.href = mapsUrl(query);

    if (!hasCoordinates() || typeof window.L === "undefined") {
        els.map.hidden = true;
        els.mapFallback.hidden = false;
        return;
    }

    els.map.hidden = false;
    els.mapFallback.hidden = false;

    const map = window.L.map(els.map, {
        scrollWheelZoom: false,
        attributionControl: true
    }).setView([property.latitude, property.longitude], 15);

    window.L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
        maxZoom: 19,
        attribution: "&copy; OpenStreetMap contributors"
    }).addTo(map);

    window.L.circle([property.latitude, property.longitude], {
        radius: 180,
        color: "#8E4B30",
        weight: 1.5,
        fillColor: "#B66F50",
        fillOpacity: 0.18
    }).addTo(map);
}

function renderVideos(videos) {
    if (videos.length === 0) return;

    els.videoList.replaceChildren();

    videos.forEach(item => {
        const video = document.createElement("video");
        video.src = item.mediaUrl;
        video.controls = true;
        video.preload = "metadata";
        video.playsInline = true;
        video.setAttribute("aria-label", `Video tour of ${property.title}`);
        els.videoList.appendChild(video);
    });

    els.videos.hidden = false;
}

function renderStateAndActions() {
    const unavailable = property.status && property.status !== "PUBLISHED";
    const signedIn = isAuthenticated();

    if (unavailable) {
        els.state.textContent = STATE_LABEL[property.status] || "Unavailable";
        els.state.hidden = false;
    }

    els.guestPrompt.hidden = signedIn;
    els.contactTools.hidden = !signedIn || unavailable;

    const existingNote = els.contactTools.parentElement.querySelector(".panel-note");

    if (unavailable && !existingNote) {
        const note = document.createElement("p");
        note.className = "panel-note";
        note.textContent = "This listing is no longer accepting enquiries.";
        els.contactTools.before(note);
    }

    els.guestSignIn.href = `/login.html?next=${encodeURIComponent(
        `/property.html?id=${property.id}`
    )}`;

    const viewingMin = new Date(Date.now() + 60 * 60 * 1000);
    els.viewingDate.min = formatDateTimeLocal(viewingMin);

    els.save.hidden = !signedIn;
    els.save.setAttribute("aria-pressed", String(savedHomes.has(property.id)));
    els.save.textContent = savedHomes.has(property.id) ? "Saved to your homes" : "Save this home";
    els.save.classList.toggle("is-saved", savedHomes.has(property.id));
}

function renderProperty(data, media) {
    property = data;
    photos = media.filter(item => item.mediaType === "IMAGE");
    const videos = media.filter(item => item.mediaType === "VIDEO");

    document.title = `${property.title} | Homes`;
    document.querySelector('meta[name="description"]')?.setAttribute(
        "content",
        `${LISTING_LABEL[property.listingType] || "Listing"} in ${formatLocation(property) || "Kenya"}: `
        + `${formatPrice(property)}. View photographs, details and location on Homes.`
    );

    els.crumb.textContent = property.title;
    els.listing.textContent = LISTING_LABEL[property.listingType] || "Listing";
    els.type.textContent = formatPropertyType(property.propertyType);
    els.title.textContent = property.title;
    els.location.textContent = formatLocation(property);
    els.price.textContent = formatPrice(property);
    els.description.textContent = property.description || "The owner has not written a description for this home yet.";

    renderGallery();
    renderFacts();
    renderMap(property.streetAddress);
    renderVideos(videos);
    renderStateAndActions();

    els.status.hidden = true;
    els.view.hidden = false;
}

/* ---------- actions ---------- */

function requireSignIn() {
    if (!isAuthenticated()) {
        redirectToLogin();
        return false;
    }
    return true;
}

function initialiseActions() {
    els.save.addEventListener("click", async () => {
        if (!requireSignIn()) return;

        const wantSaved = !savedHomes.has(property.id);
        els.save.disabled = true;

        try {
            await savedHomes.toggle(property, wantSaved);
            notify(wantSaved ? "Saved to your homes." : "Removed from your saved homes.");
        } catch (error) {
            notify(error.message || "We couldn't update your saved homes.", "error");
        } finally {
            els.save.disabled = false;
            renderStateAndActions();
        }
    });

    els.enquiryForm.addEventListener("submit", async event => {
        event.preventDefault();
        if (!requireSignIn()) return;

        const message = els.enquiryMessage.value.trim();

        if (!message) {
            setFormStatus(els.enquiryStatus, "Write a message for the owner first.", "error");
            return;
        }

        const submit = els.enquiryForm.querySelector("button[type='submit']");
        submit.disabled = true;
        setFormStatus(els.enquiryStatus, "Sending your enquiry...");

        try {
            await createEnquiry(property.id, message);
            els.enquiryForm.reset();
            setFormStatus(els.enquiryStatus, "Enquiry sent. You can follow the reply in your inbox.", "success");
        } catch (error) {
            setFormStatus(els.enquiryStatus, error.message, "error");
        } finally {
            submit.disabled = false;
        }
    });

    els.viewingForm.addEventListener("submit", async event => {
        event.preventDefault();
        if (!requireSignIn()) return;

        const value = els.viewingDate.value;
        const requested = value ? new Date(value) : null;

        if (!requested || Number.isNaN(requested.getTime())) {
            setFormStatus(els.viewingStatus, "Choose a date and time for the viewing.", "error");
            return;
        }

        if (requested.getTime() <= Date.now()) {
            setFormStatus(els.viewingStatus, "Choose a time in the future.", "error");
            return;
        }

        const submit = els.viewingForm.querySelector("button[type='submit']");
        submit.disabled = true;
        setFormStatus(els.viewingStatus, "Sending your request...");

        try {
            await createViewingRequest(
                property.id,
                requested.toISOString(),
                els.viewingMessage.value.trim() || undefined
            );
            els.viewingForm.reset();
            setFormStatus(els.viewingStatus, "Request sent. The owner will confirm the time with you.", "success");
        } catch (error) {
            setFormStatus(els.viewingStatus, error.message, "error");
        } finally {
            submit.disabled = false;
        }
    });

    els.reportForm.addEventListener("submit", async event => {
        event.preventDefault();
        if (!requireSignIn()) return;

        const category = els.reportForm.elements.namedItem("category").value;
        const details = els.reportForm.elements.namedItem("details").value.trim();

        if (!details) {
            setFormStatus(els.reportStatus, "Describe the problem so our team can review it.", "error");
            return;
        }

        const submit = els.reportForm.querySelector("button[type='submit']");
        submit.disabled = true;

        try {
            await reportListing(property.id, category, details);
            els.reportForm.reset();
            setFormStatus(els.reportStatus, "Thank you. Our team will review this listing.", "success");
        } catch (error) {
            setFormStatus(els.reportStatus, error.message, "error");
        } finally {
            submit.disabled = false;
        }
    });
}

/* ---------- boot ---------- */

function showError(message) {
    els.status.textContent = message;
    els.status.className = "page-status page-status--error";
    els.status.hidden = false;
    els.view.hidden = true;
}

async function initialisePage() {
    initialiseDialog();
    initialiseActions();

    const propertyId = new URLSearchParams(window.location.search).get("id");

    if (!propertyId) {
        showError("No property was specified. Browse homes to find one.");
        return;
    }

    try {
        const [data, media] = await Promise.all([
            getPropertyById(propertyId),
            getPropertyMedia(propertyId).catch(() => []),
            savedHomes.load()
        ]);

        renderProperty(data, media);
    } catch (error) {
        console.error("Could not load property:", error);
        showError("We couldn't find this home. It may have been removed or is no longer available.");
    }
}

initialisePage();
