/* ========================================
   HOMES - LISTING MEDIA MANAGER
   Upload, cover selection, removal and publishing for a listing owner.
   ======================================== */

import { apiRequest } from "../api/client.js";
import { getAuthorizationHeader } from "../services/auth.js";
import { icon } from "./icons.js";
import { notify } from "./toast.js";

const API = "/api/v1/properties";
const ACCEPTED_TYPES = ["image/jpeg", "image/png", "image/webp", "video/mp4", "video/webm"];
const MAX_IMAGE_BYTES = 10 * 1024 * 1024;
const MAX_VIDEO_BYTES = 100 * 1024 * 1024;

function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;
    return node;
}

function formatSize(bytes) {
    if (!bytes) return "";
    if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`;
    return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function validateFile(file) {
    if (!ACCEPTED_TYPES.includes(file.type)) {
        return `${file.name} is not a supported format. Use JPEG, PNG, WebP, MP4 or WebM.`;
    }

    const isVideo = file.type.startsWith("video/");
    const limit = isVideo ? MAX_VIDEO_BYTES : MAX_IMAGE_BYTES;

    if (file.size > limit) {
        return `${file.name} is larger than ${isVideo ? "100 MB" : "10 MB"}.`;
    }

    return null;
}

/**
 * Mount the media manager into a container.
 * @param {HTMLElement} container
 * @param {string}      propertyId
 * @param {object}      options  { status, onPublished(status) }
 */
export function mountPropertyMedia(container, propertyId, { status = "DRAFT", onPublished } = {}) {
    let currentStatus = status;
    let items = [];

    container.replaceChildren();

    const intro = el("p", "media-manager__intro",
        "Photographs are the first thing people look at. Add clear, well-lit images of each room."
    );

    const input = document.createElement("input");
    input.type = "file";
    input.id = `media-input-${propertyId}`;
    input.multiple = true;
    input.accept = ACCEPTED_TYPES.join(",");
    input.className = "visually-hidden";

    const dropLabel = el("label", "upload-drop");
    dropLabel.setAttribute("for", input.id);
    dropLabel.append(
        icon("upload", 24),
        el("span", "upload-drop__title", "Choose photographs or videos"),
        el("span", "upload-drop__hint", "JPEG, PNG, WebP up to 10 MB. MP4 or WebM up to 100 MB.")
    );

    const queue = el("ul", "upload-queue");
    queue.setAttribute("aria-live", "polite");

    const grid = el("ul", "media-grid");
    grid.setAttribute("aria-label", "Uploaded media");

    const message = el("p", "form-status");
    message.setAttribute("role", "status");

    const publishBar = el("div", "publish-bar");

    container.append(intro, input, dropLabel, queue, message, grid, publishBar);

    function setMessage(text, type = "") {
        message.textContent = text;
        message.className = `form-status${type ? ` form-status--${type}` : ""}`;
    }

    function renderPublishBar() {
        publishBar.replaceChildren();

        const text = el("p", "publish-bar__text");

        if (currentStatus === "PUBLISHED") {
            text.textContent = "This listing is live. Changes to photographs appear straight away.";
            publishBar.appendChild(text);
            return;
        }

        text.textContent = items.length === 0
            ? "Add at least one photograph, then publish when the listing is ready for enquiries."
            : "Your listing is saved as a draft. Publish it when you are happy with it.";

        const button = el("button", "button", "Publish listing");
        button.type = "button";
        button.disabled = items.length === 0;

        button.addEventListener("click", async () => {
            button.disabled = true;
            button.textContent = "Publishing...";

            try {
                const published = await apiRequest(`${API}/${encodeURIComponent(propertyId)}/publish`, {
                    method: "POST",
                    auth: true
                });

                currentStatus = published?.status || "PUBLISHED";
                notify("Your listing is now live.");
                onPublished?.(currentStatus);
                renderPublishBar();
            } catch (error) {
                notify(error.message, "error");
                button.disabled = false;
                button.textContent = "Publish listing";
            }
        });

        publishBar.append(text, button);
    }

    function renderGrid() {
        grid.replaceChildren();

        if (items.length === 0) {
            grid.hidden = true;
            return;
        }

        grid.hidden = false;

        items.forEach(item => {
            const isVideo = item.mediaType === "VIDEO";
            const card = el("li", `media-card${item.cover ? " media-card--cover" : ""}`);

            const thumb = el("div", "media-card__thumb");

            if (isVideo) {
                thumb.append(icon("play", 28), el("span", "", "Video"));
            } else {
                const img = document.createElement("img");
                img.src = item.mediaUrl;
                img.alt = item.originalFilename || "Uploaded photograph";
                img.loading = "lazy";
                thumb.appendChild(img);
            }

            if (item.cover) {
                thumb.appendChild(el("span", "media-card__badge", "Cover"));
            }

            const meta = el("p", "media-card__meta", item.originalFilename || "Untitled file");
            const size = el("span", "media-card__size", formatSize(item.fileSize));
            meta.appendChild(size);

            const actions = el("div", "media-card__actions");

            if (!isVideo && !item.cover) {
                const cover = el("button", "button button--quiet button--small", "Set as cover");
                cover.type = "button";
                cover.setAttribute("aria-label", `Set ${item.originalFilename || "this photograph"} as the cover`);
                cover.addEventListener("click", () => setCover(item, cover));
                actions.appendChild(cover);
            }

            const remove = el("button", "button button--quiet button--small", "Remove");
            remove.type = "button";
            remove.setAttribute("aria-label", `Remove ${item.originalFilename || "this file"}`);
            remove.addEventListener("click", () => removeItem(item, remove));
            actions.appendChild(remove);

            card.append(thumb, meta, actions);
            grid.appendChild(card);
        });
    }

    async function refresh() {
        try {
            items = await apiRequest(`${API}/${encodeURIComponent(propertyId)}/media/manage`, { auth: true });
            setMessage("");
        } catch (error) {
            items = [];
            setMessage(`We couldn't load your current media. ${error.message}`, "error");
        }

        renderGrid();
        renderPublishBar();
    }

    async function setCover(item, button) {
        button.disabled = true;

        try {
            await apiRequest(
                `${API}/${encodeURIComponent(propertyId)}/media/${encodeURIComponent(item.id)}/cover`,
                { method: "PATCH", auth: true }
            );
            notify("Cover photograph updated.");
            await refresh();
        } catch (error) {
            notify(error.message, "error");
            button.disabled = false;
        }
    }

    async function removeItem(item, button) {
        if (!window.confirm(`Remove ${item.originalFilename || "this file"} from the listing?`)) {
            return;
        }

        button.disabled = true;

        try {
            await apiRequest(
                `${API}/${encodeURIComponent(propertyId)}/media/${encodeURIComponent(item.id)}`,
                { method: "DELETE", auth: true }
            );
            notify("File removed.");
            await refresh();
        } catch (error) {
            notify(error.message, "error");
            button.disabled = false;
        }
    }

    async function uploadFiles(files) {
        const authorization = getAuthorizationHeader();

        if (!authorization) {
            setMessage("Your session has ended. Sign in again to upload.", "error");
            return;
        }

        queue.replaceChildren();

        for (const file of files) {
            const row = el("li", "upload-queue__item");
            row.append(el("span", "", file.name), el("span", "upload-queue__state", "Waiting"));
            queue.appendChild(row);

            const problem = validateFile(file);

            if (problem) {
                row.querySelector(".upload-queue__state").textContent = "Not added";
                row.classList.add("upload-queue__item--error");
                row.append(el("span", "upload-queue__reason", problem));
                continue;
            }

            row.querySelector(".upload-queue__state").textContent = "Uploading";

            try {
                const body = new FormData();
                body.append("file", file);

                const response = await fetch(`${API}/${encodeURIComponent(propertyId)}/media`, {
                    method: "POST",
                    headers: {
                        "Accept": "application/json",
                        "Authorization": authorization
                    },
                    body
                });

                const data = await response.json().catch(() => null);

                if (!response.ok) {
                    throw new Error(data?.message || "The file could not be uploaded.");
                }

                row.querySelector(".upload-queue__state").textContent = "Added";
                row.classList.add("upload-queue__item--done");
            } catch (error) {
                row.querySelector(".upload-queue__state").textContent = "Failed";
                row.classList.add("upload-queue__item--error");
                row.append(el("span", "upload-queue__reason", error.message));
            }
        }

        input.value = "";
        await refresh();
    }

    input.addEventListener("change", () => {
        const files = [...input.files];

        if (files.length > 0) {
            uploadFiles(files);
        }
    });

    refresh();

    return {
        refresh,
        setStatus(newStatus) {
            currentStatus = newStatus;
            renderPublishBar();
        }
    };
}
