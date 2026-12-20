// Runtime public map configuration; restrict the configured key to your production domain.
const response = await fetch("/api/v1/public-config", { headers: { "Accept": "application/json" } });
if (!response.ok) throw new Error("Map configuration could not be loaded.");
const config = await response.json();
export const GEOAPIFY_API_KEY = config.geoapifyApiKey || "";
