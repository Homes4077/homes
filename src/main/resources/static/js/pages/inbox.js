/* ========================================
   HOMES - INBOX PAGE
   Enquiries and viewing requests, sent and received.
   ======================================== */

import { getPropertyById } from "../api/properties.js";
import {
    getSentEnquiries,
    getReceivedEnquiries,
    respondToEnquiry,
    closeEnquiry,
    getRequestedViewings,
    getReceivedViewings,
    decideViewing
} from "../api/engagement.js";
import { notify } from "../components/toast.js";
import { isAuthenticated, redirectToLogin } from "../services/auth.js";

const listElement = document.getElementById("inbox-list");
const statusElement = document.getElementById("inbox-status");
const sectionTabs = document.querySelectorAll("[data-section]");
const directionButtons = document.querySelectorAll("[data-direction]");
const sectionHeading = document.getElementById("inbox-heading");

const SECTION_COPY = {
    enquiries: {
        heading: "Enquiries",
        sent: "Messages you have sent about homes.",
        received: "Messages from people asking about your listings."
    },
    viewings: {
        heading: "Viewing requests",
        sent: "Viewings you have asked for.",
        received: "Viewings people have asked for on your listings."
    }
};

const ENQUIRY_LABEL = {
    PENDING: "Awaiting reply",
    RESPONDED: "Replied",
    CLOSED: "Closed"
};

const VIEWING_LABEL = {
    PENDING: "Awaiting response",
    ACCEPTED: "Accepted",
    DECLINED: "Declined",
    CANCELLED: "Cancelled",
    COMPLETED: "Completed"
};

const dateFormat = new Intl.DateTimeFormat("en-KE", {
    dateStyle: "medium",
    timeStyle: "short"
});

const state = {
    section: "enquiries",
    direction: "received",
    titles: new Map(),
    locations: new Map()
};

/* ---------- helpers ---------- */

function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;
    return node;
}

function setStatus(text, type = "") {
    statusElement.textContent = text;
    statusElement.className = `page-status${type ? ` page-status--${type}` : ""}`;
    statusElement.hidden = !text;
}

function formatDate(value) {
    if (!value) return "";
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? "" : dateFormat.format(date);
}

async function titleFor(propertyId) {
    if (!state.titles.has(propertyId)) {
        const lookup = getPropertyById(propertyId)
            .then(property => property.title)
            .catch(() => "Listing no longer available");

        state.titles.set(propertyId, lookup);
    }

    return state.titles.get(propertyId);
}



async function locationFor(propertyId) {
    if (!state.locations.has(propertyId)) {
        const lookup = getPropertyById(propertyId)
            .then(property => [property.neighbourhood, property.town, property.county].filter(Boolean).join(", "))
            .catch(() => "");
        state.locations.set(propertyId, lookup);
    }
    return state.locations.get(propertyId);
}

function whatsappUrl(phone, message) {
    if (!phone) return null;
    let digits = String(phone).replace(/\\D/g, "");
    if (digits.startsWith("0")) digits = `254${digits.slice(1)}`;
    if (!digits.startsWith("254") && digits.length === 9) digits = `254${digits}`;
    if (digits.length < 10) return null;
    return `https://wa.me/${digits}?text=${encodeURIComponent(message)}`;
}

function emptyMessage() {
    const copy = SECTION_COPY[state.section];
    const text = state.direction === "sent"
        ? `You have no ${copy.heading.toLowerCase()} yet.`
        : `Nothing has come in yet. ${copy.received}`;

    return el("p", "empty-state", text);
}

/* ---------- item builders ---------- */

function buildTextField(labelText, name, { required = false, maxLength = 2000, optional = false } = {}) {
    const wrapper = el("div", "field");
    const id = `${name}-${Math.random().toString(36).slice(2, 8)}`;

    const label = el("label", "", optional ? `${labelText} (optional)` : labelText);
    label.setAttribute("for", id);

    const textarea = el("textarea");
    textarea.id = id;
    textarea.name = name;
    textarea.rows = 3;
    textarea.maxLength = maxLength;
    textarea.required = required;

    wrapper.append(label, textarea);
    return { wrapper, textarea };
}

function actionButton(label, className, onClick) {
    const button = el("button", className, label);
    button.type = "button";
    button.addEventListener("click", onClick);
    return button;
}

function buildEnquiryActions(item, withBusy) {
    const actions = el("div", "inbox-item__actions");

    if (state.direction === "received" && item.status === "PENDING") {
        const { wrapper, textarea } = buildTextField("Your reply", "response", { required: true });
        const send = actionButton("Send reply", "button", () => {
            const text = textarea.value.trim();

            if (!text) {
                notify("Write a reply before sending.", "error");
                textarea.focus();
                return;
            }

            withBusy(send, async () => {
                await respondToEnquiry(item.id, text);
                notify("Reply sent.");
                await render();
            });
        });

        actions.append(wrapper, send);
    }

    if (state.direction === "sent" && item.status !== "CLOSED") {
        const close = actionButton("Close enquiry", "button button--quiet", () => {
            if (!window.confirm("Close this enquiry? You won't be able to send new messages on it.")) {
                return;
            }

            withBusy(close, async () => {
                await closeEnquiry(item.id);
                notify("Enquiry closed.");
                await render();
            });
        });

        actions.appendChild(close);
    }

    return actions;
}

function buildViewingActions(item, withBusy) {
    const actions = el("div", "inbox-item__actions");

    if (state.direction === "received" && item.status === "PENDING") {
        const { wrapper, textarea } = buildTextField("Note for the requester", "response", {
            optional: true,
            maxLength: 1000
        });

        const accept = actionButton("Accept", "button", () => decide(accept, "accept"));
        const decline = actionButton("Decline", "button button--quiet", () => decide(decline, "decline"));

        const decide = (button, action) => withBusy(button, async () => {
            const note = textarea.value.trim() || undefined;
            await decideViewing(item.id, action, note);
            notify(action === "accept" ? "Viewing accepted." : "Viewing declined.");
            await render();
        });

        actions.append(wrapper, accept, decline);
    }

    if (state.direction === "received" && item.status === "ACCEPTED") {
        const complete = actionButton("Mark as completed", "button", () => {
            withBusy(complete, async () => {
                await decideViewing(item.id, "complete");
                notify("Viewing marked as completed.");
                await render();
            });
        });

        actions.appendChild(complete);
    }

    if (state.direction === "sent" && ["PENDING", "ACCEPTED"].includes(item.status)) {
        const cancel = actionButton("Cancel request", "button button--quiet", () => {
            if (!window.confirm("Cancel this viewing request?")) {
                return;
            }

            withBusy(cancel, async () => {
                await decideViewing(item.id, "cancel");
                notify("Viewing request cancelled.");
                await render();
            });
        });

        actions.appendChild(cancel);
    }

    return actions;
}

function buildItem(item, kind, titleText, locationText) {
    const article = el("article", "inbox-item");

    const header = el("header", "inbox-item__header");
    const titleBlock = el("div");
    titleBlock.append(
        el("p", "inbox-item__eyebrow", kind === "enquiry" ? "Enquiry" : "Viewing request"),
        el("h3", "inbox-item__title", titleText)
    );

    const labels = kind === "enquiry" ? ENQUIRY_LABEL : VIEWING_LABEL;
    const tag = el("span", `tag tag--status tag--${item.status.toLowerCase()}`, labels[item.status] || item.status);

    header.append(titleBlock, tag);

    const meta = el("p", "inbox-item__meta");
    const when = kind === "viewing"
        ? `Requested for ${formatDate(item.requestedFor)}`
        : `Sent ${formatDate(item.createdAt)}`;
    meta.textContent = when;

    article.append(header, meta);

    const isReceived = state.direction === "received";
    const participantName = kind === "enquiry"
        ? (isReceived ? item.senderName : item.ownerName)
        : (isReceived ? item.requesterName : item.ownerName);
    const participantPhone = kind === "enquiry"
        ? (isReceived ? item.senderPhone : item.ownerPhone)
        : (isReceived ? item.requesterPhone : item.ownerPhone);
    const participantRoles = kind === "enquiry"
        ? (isReceived ? item.senderRoles : item.ownerRoles)
        : (isReceived ? item.requesterRoles : item.ownerRoles);
    const participantLabel = isReceived ? "From" : "To";
    const participant = el("section", "inbox-participant");
    participant.append(
        el("p", "inbox-item__eyebrow", `${participantLabel} account`),
        el("strong", "", participantName || "Homes member"),
        el("p", "inbox-item__meta", (participantRoles || "MEMBER").replaceAll("_", " ")),
        el("p", "inbox-item__meta", participantPhone || "Phone number not provided")
    );
    if (locationText) participant.append(el("p", "inbox-item__meta", `Property location: ${locationText}`));
    const contactUrl = whatsappUrl(
        participantPhone,
        `Hello ${participantName || "there"}, I'm contacting you about ${titleText} on Homes.`
    );
    if (contactUrl) {
        const contact = el("a", "button button--quiet button--small", "Continue on WhatsApp");
        contact.href = contactUrl;
        contact.target = "_blank";
        contact.rel = "noopener noreferrer";
        participant.append(contact);
    }
    article.appendChild(participant);

    if (item.message) {
        const quote = el("blockquote", "inbox-item__message");
        quote.textContent = item.message;
        article.appendChild(quote);
    }

    if (item.ownerResponse) {
        const reply = el("div", "inbox-item__reply");
        reply.append(
            el("p", "inbox-item__eyebrow", "Owner's reply"),
            el("p", "", item.ownerResponse)
        );
        article.appendChild(reply);
    }

    return article;
}

/* ---------- render ---------- */

async function loadItems() {
    if (state.section === "enquiries") {
        return state.direction === "sent"
            ? getSentEnquiries()
            : getReceivedEnquiries();
    }

    return state.direction === "sent"
        ? getRequestedViewings()
        : getReceivedViewings();
}

function makeBusy(render) {
    return async (button, task) => {
        button.disabled = true;

        try {
            await task();
        } catch (error) {
            notify(error.message || "That didn't work. Please try again.", "error");
            button.disabled = false;
        }
    };
}

async function render() {
    setStatus("");
    listElement.setAttribute("aria-busy", "true");
    listElement.replaceChildren(el("p", "empty-state", "Loading..."));

    const copy = SECTION_COPY[state.section];
    sectionHeading.textContent = copy.heading;

    let items = [];

    try {
        items = await loadItems();
    } catch (error) {
        listElement.setAttribute("aria-busy", "false");
        listElement.replaceChildren();
        setStatus(error.message || "We couldn't load your inbox.", "error");
        return;
    }

    listElement.setAttribute("aria-busy", "false");

    if (items.length === 0) {
        listElement.replaceChildren(emptyMessage());
        return;
    }

    items.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));

    const kind = state.section === "enquiries" ? "enquiry" : "viewing";
    const withBusy = makeBusy(render);

    const [titles, locations] = await Promise.all([
        Promise.all(items.map(item => titleFor(item.propertyId))),
        Promise.all(items.map(item => locationFor(item.propertyId)))
    ]);

    const articles = items.map((item, index) => {
        const article = buildItem(item, kind, titles[index], locations[index]);

        const actions = kind === "enquiry"
            ? buildEnquiryActions(item, withBusy)
            : buildViewingActions(item, withBusy);

        if (actions.children.length > 0) {
            article.appendChild(actions);
        }

        return article;
    });

    listElement.replaceChildren(...articles);
}

/* ---------- controls ---------- */

function syncControls() {
    sectionTabs.forEach(tab => {
        const active = tab.dataset.section === state.section;
        tab.setAttribute("aria-selected", String(active));
        tab.tabIndex = active ? 0 : -1;
    });

    directionButtons.forEach(button => {
        button.setAttribute("aria-pressed", String(button.dataset.direction === state.direction));
    });
}

function initialiseControls() {
    sectionTabs.forEach(tab => {
        tab.addEventListener("click", () => {
            state.section = tab.dataset.section;
            syncControls();
            render();
        });

        tab.addEventListener("keydown", event => {
            if (event.key !== "ArrowRight" && event.key !== "ArrowLeft") return;

            const tabs = [...sectionTabs];
            const next = tabs[(tabs.indexOf(tab) + (event.key === "ArrowRight" ? 1 : tabs.length - 1)) % tabs.length];
            next.focus();
            next.click();
        });
    });

    directionButtons.forEach(button => {
        button.addEventListener("click", () => {
            state.direction = button.dataset.direction;
            syncControls();
            render();
        });
    });
}

if (!isAuthenticated()) {
    redirectToLogin();
} else {
    initialiseControls();
    syncControls();
    render();
}
