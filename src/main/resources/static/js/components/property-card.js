/* ========================================
   HOMES - PROPERTY CARD
   ======================================== */

import { icon } from "./icons.js";

const LISTING_LABEL = {
    RENT: "For rent",
    SALE: "For sale"
};

export function formatPrice(property) {
    return new Intl.NumberFormat("en-KE", {
        style: "currency",
        currency: property.currency || "KES",
        maximumFractionDigits: 0
    }).format(property.price);
}

export function formatPropertyType(value) {
    if (!value) return "Property";

    const words = value.replaceAll("_", " ").toLowerCase();

    return words.charAt(0).toUpperCase() + words.slice(1);
}

export function formatLocation(property) {
    return [property.neighbourhood, property.town, property.county]
        .filter(Boolean)
        .join(", ");
}

function element(tag, className, text) {
    const node = document.createElement(tag);

    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;

    return node;
}

/**
 * Build a property card.
 * @param {object}   property
 * @param {Array}    media     Media records for the property
 * @param {object}   options   { saved, onSaveToggle(property, wantSaved), onError(message) }
 */
export function createPropertyCard(property, media = [], options = {}) {
    const card = element("article", "property-card");

    const link = element("a", "property-card__link");
    link.href = `/property.html?id=${encodeURIComponent(property.id)}`;

    const frame = element("div", "property-card__media");
    const cover = media.find(item => item.cover && item.mediaType === "IMAGE")
        || media.find(item => item.mediaType === "IMAGE");

    if (cover) {
        const image = element("img");
        image.src = cover.mediaUrl;
        image.alt = property.title || "Property photograph";
        image.loading = "lazy";
        image.decoding = "async";
        frame.appendChild(image);
    } else {
        frame.appendChild(
            element("span", "property-card__placeholder", "No photograph yet")
        );
    }

    frame.appendChild(
        element("span", "property-card__tag", LISTING_LABEL[property.listingType] || "Listing")
    );

    if (media.some(item => item.mediaType === "VIDEO")) {
        const video = element("span", "property-card__video");
        video.append(icon("play", 14), element("span", "", "Video tour"));
        frame.appendChild(video);
    }

    const body = element("div", "property-card__body");

    body.appendChild(element("p", "property-card__price", formatPrice(property)));
    body.appendChild(element("h3", "property-card__title", property.title));
    body.appendChild(element("p", "property-card__location", formatLocation(property)));

    const facts = element("ul", "property-card__facts");
    facts.setAttribute("aria-label", "Property details");

    const factItems = [];

    if (property.bedrooms !== null && property.bedrooms !== undefined) {
        factItems.push([icon("bed", 16), `${property.bedrooms} bed`]);
    }

    if (property.bathrooms !== null && property.bathrooms !== undefined) {
        factItems.push([icon("bath", 16), `${property.bathrooms} bath`]);
    }

    factItems.push([null, formatPropertyType(property.propertyType)]);

    factItems.forEach(([glyph, label]) => {
        const item = element("li");

        if (glyph) item.appendChild(glyph);
        item.appendChild(element("span", "", label));
        facts.appendChild(item);
    });

    body.appendChild(facts);
    link.append(frame, body);
    card.appendChild(link);

    if (options.onSaveToggle) {
        card.appendChild(createSaveButton(property, options));
    }

    return card;
}

function createSaveButton(property, options) {
    let saved = Boolean(options.saved);

    const button = element("button", "save-button");
    button.type = "button";

    const label = () => {
        button.setAttribute(
            "aria-label",
            saved ? `Remove ${property.title} from saved homes` : `Save ${property.title}`
        );
        button.setAttribute("aria-pressed", String(saved));
        button.classList.toggle("is-saved", saved);
        button.replaceChildren(icon(saved ? "check" : "bookmark", 18));
        button.title = saved ? "Saved" : "Save home";
    };

    label();

    button.addEventListener("click", async () => {
        button.disabled = true;

        try {
            saved = Boolean(await options.onSaveToggle(property, !saved));
        } catch (error) {
            options.onError?.(error.message || "We couldn't update your saved homes.");
        } finally {
            button.disabled = false;
            label();
        }
    });

    return button;
}
