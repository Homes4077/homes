function formatCoordinate(value) {
    if (value === null || value === undefined || value === "") return null;
    const coordinate = Number(value);
    if (!Number.isFinite(coordinate)) throw new Error("Invalid map coordinates.");
    return Number(coordinate.toFixed(7));
}


import { GEOAPIFY_API_KEY } from "../config/map-config.js";

import {
    getMyPropertyById,
    updateProperty
} from "../api/properties.js";

import { getAuthorizationHeader } from "../services/auth.js";

import { mountPropertyMedia } from "../components/property-media.js";

/* ========================================
   HOMES - PROPERTY CREATION & EDITING
======================================== */

// Form elements
const createPropertyForm = document.getElementById("create-property-form");
const submitButton = createPropertyForm?.querySelector('button[type="submit"]');
const formStatus = document.getElementById("create-property-status");

// Map elements
const mapElement = document.getElementById("property-location-map");
const latitudeInput = document.getElementById("property-latitude");
const longitudeInput = document.getElementById("property-longitude");

const mapSearchInput = document.getElementById("map-location-search");
const mapSuggestions = document.getElementById("map-location-suggestions");
const mapStatus = document.getElementById("map-location-status");

// URL and mode
const urlParams = new URLSearchParams(window.location.search);
const propertyId = urlParams.get("id");
const isEditMode = Boolean(propertyId);

// Map state
let map;
let marker;
let searchTimeout;
let resetMapSelection = () => {};
let setMapSelection = () => {};

/* ========================================
   FORM STATUS
======================================== */

function setFormStatus(message, type = "") {
    if (!formStatus) return;

    formStatus.textContent = message;
    formStatus.className = "form-status";

    if (type) {
        formStatus.classList.add(`form-status--${type}`);
    }
}

function getErrorMessage(data, status) {
    return (
        data?.message ||
        data?.error ||
        data?.detail ||
        `Request failed (${status}). Please try again.`
    );
}

/* ========================================
   MAP INITIALISATION
======================================== */

function initialisePropertyMap() {
    if (!mapElement || !window.L) {
        console.error("Map element or Leaflet library is unavailable.");
        return;
    }

    if (!GEOAPIFY_API_KEY) {
        console.error("Geoapify API key is missing.");
        if (mapStatus) {
            mapStatus.textContent = "Map configuration is unavailable.";
        }
        return;
    }

    map = L.map(mapElement).setView([-0.0236, 37.9062], 6);

    L.tileLayer(
        `https://maps.geoapify.com/v1/tile/carto/{z}/{x}/{y}.png?apiKey=${GEOAPIFY_API_KEY}`,
        {
            attribution:
                'Powered by <a href="https://www.geoapify.com/" target="_blank" rel="noopener">Geoapify</a> | Map data © OpenStreetMap contributors',
            maxZoom: 20
        }
    ).addTo(map);

    /* ------------------------------------
       COORDINATES
    ------------------------------------ */

    function updateCoordinates(latitude, longitude) {
        latitudeInput.value = latitude;
        longitudeInput.value = longitude;
    }

    /* ------------------------------------
       MARKER
    ------------------------------------ */

    function placeMarker(latitude, longitude) {
        if (marker) {
            marker.setLatLng([latitude, longitude]);
        } else {
            marker = L.marker([latitude, longitude], {
                draggable: true
            }).addTo(map);

            marker.on("dragend", () => {
                const position = marker.getLatLng();

                updateCoordinates(
                    position.lat,
                    position.lng
                );

                if (mapStatus) {
                    mapStatus.textContent =
                        "Location updated. You can move the pin if needed.";
                }
            });
        }

        updateCoordinates(latitude, longitude);
    }

    /* ------------------------------------
       RESET MAP
    ------------------------------------ */

    resetMapSelection = () => {
        if (marker) {
            map.removeLayer(marker);
            marker = null;
        }

        latitudeInput.value = "";
        longitudeInput.value = "";

        if (mapSearchInput) {
            mapSearchInput.value = "";
        }

        if (mapSuggestions) {
            mapSuggestions.innerHTML = "";
        }

        map.setView([-0.0236, 37.9062], 6);

        if (mapStatus) {
            mapStatus.textContent =
                "Search for a location or select a point on the map.";
        }
    };

    /* ------------------------------------
       SET EXISTING MAP LOCATION
    ------------------------------------ */

    setMapSelection = (latitude, longitude) => {
        if (
            !Number.isFinite(latitude) ||
            !Number.isFinite(longitude)
        ) {
            return;
        }

        map.setView([latitude, longitude], 17);
        placeMarker(latitude, longitude);
    };

    /* ------------------------------------
       MAP CLICK
    ------------------------------------ */

    map.on("click", (event) => {
        const { lat, lng } = event.latlng;

        placeMarker(lat, lng);

        if (mapStatus) {
            mapStatus.textContent =
                "Location selected. You can move the pin if needed.";
        }
    });

    /* ====================================
       GEOAPIFY LOCATION SEARCH
    ==================================== */

    async function searchLocations(query) {
        if (!query.trim()) return [];

        const url = new URL(
            "https://api.geoapify.com/v1/geocode/autocomplete"
        );

        url.searchParams.set("text", query);
        url.searchParams.set("filter", "countrycode:ke");
        url.searchParams.set("format", "json");
        url.searchParams.set("limit", "6");
        url.searchParams.set("apiKey", GEOAPIFY_API_KEY);

        const response = await fetch(url);

        if (!response.ok) {
            throw new Error("Unable to search for this location.");
        }

        const data = await response.json();

        return data.results || [];
    }

    /* ------------------------------------
       SELECT SEARCH RESULT
    ------------------------------------ */

    function selectLocation(location) {
        const latitude = Number(location.lat);
        const longitude = Number(location.lon);

        if (
            !Number.isFinite(latitude) ||
            !Number.isFinite(longitude)
        ) {
            return;
        }

        setMapSelection(latitude, longitude);

        if (mapSearchInput) {
            mapSearchInput.value =
                location.formatted || location.address_line1 || "";
        }

        const fields = createPropertyForm.elements;

        const county =
            location.county ||
            location.state ||
            "";

        const town =
            location.city ||
            location.town ||
            location.municipality ||
            "";

        const neighbourhood =
            location.suburb ||
            location.neighbourhood ||
            location.district ||
            "";

        const streetAddress =
            location.address_line1 ||
            location.street ||
            "";

        if (county) {
            fields.namedItem("county").value = county;
        }

        if (town) {
            fields.namedItem("town").value = town;
        }

        if (neighbourhood) {
            fields.namedItem("neighbourhood").value = neighbourhood;
        }

        if (streetAddress) {
            fields.namedItem("streetAddress").value = streetAddress;
        }

        if (mapSuggestions) {
            mapSuggestions.innerHTML = "";
        }

        if (mapStatus) {
            mapStatus.textContent =
                "Location selected successfully. You can adjust the pin if needed.";
        }
    }

    /* ------------------------------------
       DISPLAY SEARCH SUGGESTIONS
    ------------------------------------ */

    function displaySuggestions(locations) {
        if (!mapSuggestions) return;

        mapSuggestions.innerHTML = "";

        locations.forEach((location) => {
            const button = document.createElement("button");

            button.type = "button";
            button.className = "map-location-suggestion";
            button.textContent =
                location.formatted ||
                location.address_line1 ||
                "Unknown location";

            button.addEventListener("click", () => {
                selectLocation(location);
            });

            mapSuggestions.appendChild(button);
        });
    }

    /* ------------------------------------
       SEARCH INPUT
    ------------------------------------ */

    if (mapSearchInput) {
        mapSearchInput.addEventListener("input", () => {
            clearTimeout(searchTimeout);

            const query = mapSearchInput.value.trim();

            if (mapSuggestions) {
                mapSuggestions.innerHTML = "";
            }

            if (query.length < 3) return;

            searchTimeout = setTimeout(async () => {
                try {
                    const locations = await searchLocations(query);
                    displaySuggestions(locations);
                } catch (error) {
                    console.error("Location search failed:", error);

                    if (mapStatus) {
                        mapStatus.textContent =
                            "Unable to search locations. Please try again.";
                    }
                }
            }, 350);
        });

        mapSearchInput.addEventListener("keydown", async (event) => {
            if (event.key === "Escape") {
                if (mapSuggestions) {
                    mapSuggestions.innerHTML = "";
                }
                return;
            }

            if (event.key !== "Enter") return;

            event.preventDefault();

            clearTimeout(searchTimeout);

            const query = mapSearchInput.value.trim();

            if (query.length < 3) return;

            try {
                const locations = await searchLocations(query);

                if (locations.length > 0) {
                    displaySuggestions(locations);
                    selectLocation(locations[0]);
                } else if (mapStatus) {
                    mapStatus.textContent =
                        "No matching locations found.";
                }
            } catch (error) {
                console.error("Location search failed:", error);

                if (mapStatus) {
                    mapStatus.textContent =
                        "Unable to search locations. Please try again.";
                }
            }
        });
    }
}

/* ========================================
   LOAD PROPERTY FOR EDITING
======================================== */

async function loadPropertyForEditing() {
    if (!isEditMode) return;

    submitButton.disabled = true;

    setFormStatus("Loading your property...");

    try {
        const property = await getMyPropertyById(propertyId);
        const fields = createPropertyForm.elements;

        fields.namedItem("title").value = property.title || "";
        fields.namedItem("description").value = property.description || "";

        fields.namedItem("listingType").value =
            property.listingType || "";

        fields.namedItem("propertyType").value =
            property.propertyType || "";

        fields.namedItem("price").value =
            property.price ?? "";

        fields.namedItem("bedrooms").value =
            property.bedrooms ?? "";

        fields.namedItem("bathrooms").value =
            property.bathrooms ?? "";

        fields.namedItem("county").value =
            property.county || "";

        fields.namedItem("town").value =
            property.town || "";

        fields.namedItem("neighbourhood").value =
            property.neighbourhood || "";

        fields.namedItem("streetAddress").value =
            property.streetAddress || "";

        if (
            property.latitude != null &&
            property.longitude != null
        ) {
            latitudeInput.value = property.latitude;
            longitudeInput.value = property.longitude;

            setMapSelection(
                Number(property.latitude),
                Number(property.longitude)
            );

            if (mapStatus) {
                mapStatus.textContent =
                    "Showing the saved location. You can move the pin if needed.";
            }
        }

        document.title = "Edit Property | Homes";

        const heading = document.querySelector(".page-heading h1");
        const eyebrow = document.querySelector(".page-heading .eyebrow");
        const description = document.querySelector(
            ".page-heading > p:last-child"
        );

        if (heading) {
            heading.textContent = "Edit your property.";
        }

        if (eyebrow) {
            eyebrow.textContent = "Manage your property listing";
        }

        if (description) {
            description.textContent =
                "Update the details of your property.";
        }

        submitButton.textContent = "Save changes";
        submitButton.disabled = false;

        setFormStatus("");

        const mediaContainer = document.getElementById("property-media-upload");

        if (mediaContainer) {
            const mediaManager = mountPropertyMedia(mediaContainer, propertyId, {
                status: property.status,
                onPublished: status => {
                    setFormStatus("Your listing is live and can now be found by people searching for homes.", "success");
                    mediaManager.setStatus(status);
                }
            });
        }

        if (urlParams.get("created") === "1") {
            setFormStatus(
                "Listing saved as a draft. Add photographs, then publish when it is ready.",
                "success"
            );
        }

    } catch (error) {
        console.error("Unable to load property:", error);

        setFormStatus(
            error.message || "Unable to load this property.",
            "error"
        );

        submitButton.disabled = true;
    }
}

/* ========================================
   FORM SUBMISSION
======================================== */

if (createPropertyForm) {
    createPropertyForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        if (!createPropertyForm.reportValidity()) {
            return;
        }

        const authorization = getAuthorizationHeader();

        if (!authorization) {
            setFormStatus(
                "Your session has expired. Please sign in again.",
                "error"
            );
            return;
        }

        const formData = new FormData(createPropertyForm);

        const propertyData = {
            title: formData.get("title")?.trim(),
            description: formData.get("description")?.trim(),
            listingType: formData.get("listingType"),
            propertyType: formData.get("propertyType"),
            price: Number(formData.get("price")),
            bedrooms: formData.get("bedrooms")
                ? Number(formData.get("bedrooms"))
                : null,
            bathrooms: formData.get("bathrooms")
                ? Number(formData.get("bathrooms"))
                : null,
            county: formData.get("county")?.trim(),
            town: formData.get("town")?.trim(),
            neighbourhood: formData.get("neighbourhood")?.trim(),
            streetAddress: formData.get("streetAddress")?.trim(),
            latitude: formatCoordinate(latitudeInput.value),
            longitude: formatCoordinate(longitudeInput.value)
        };

        if (
            (propertyData.latitude === null) !==
            (propertyData.longitude === null)
        ) {
            setFormStatus(
                "Please select a valid location on the map.",
                "error"
            );
            return;
        }

        submitButton.disabled = true;

        submitButton.textContent = isEditMode
            ? "Saving changes..."
            : "Creating listing...";

        setFormStatus(
            isEditMode
                ? "Saving your changes..."
                : "Creating your property listing..."
        );

        try {
            let data;

            if (isEditMode) {
                data = await updateProperty(
                    propertyId,
                    propertyData
                );

                setFormStatus(
                    "Your property has been updated successfully.",
                    "success"
                );

            } else {
                const response = await fetch("/api/v1/properties", {
                    method: "POST",
                    headers: {
                        "Authorization": authorization,
                        "Content-Type": "application/json",
                        "Accept": "application/json"
                    },
                    body: JSON.stringify(propertyData)
                });

                data = await response.json().catch(() => ({}));

                if (!response.ok) {
                    throw new Error(
                        getErrorMessage(data, response.status)
                    );
                }

                const statusMessage = data.status === "DRAFT"
                    ? "Your property has been created successfully and saved as a draft."
                    : "Your property has been created successfully.";

                setFormStatus(statusMessage, "success");

                window.location.assign(
                    `/create-property.html?id=${encodeURIComponent(data.id)}&created=1`
                );
            }

            console.log(
                isEditMode ? "Updated property:" : "Created property:",
                data
            );

        } catch (error) {
            console.error(
                isEditMode
                    ? "Unable to update property:"
                    : "Unable to create property:",
                error
            );

            setFormStatus(
                error.message || "Something went wrong. Please try again.",
                "error"
            );

        } finally {
            submitButton.disabled = false;

            submitButton.textContent = isEditMode
                ? "Save changes"
                : "Create property listing";
        }
    });
}

/* ========================================
   INITIALISE
======================================== */

initialisePropertyMap();
loadPropertyForEditing();
