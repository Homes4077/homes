import { getCurrentUser } from "../api/users.js";
import {
    getAdminDashboard, getAdminUsers, assignUserRole, revokeUserRole, setUserActive,
    getAdminProperties, suspendProperty, restoreProperty
} from "../api/admin.js";

const status = document.getElementById("admin-status");
const stats = document.getElementById("admin-stats");
const usersBody = document.getElementById("admin-users");
const propertiesBody = document.getElementById("admin-properties");
let usersPage = 0;
let propertiesPage = 0;
let usersLast = true;
let propertiesLast = true;

function message(text, error = false) {
    status.textContent = text;
    status.className = `auth-status${error ? " auth-status--error" : " auth-status--success"}`;
}
function node(tag, text, cls) {
    const item = document.createElement(tag);
    if (text != null) item.textContent = text;
    if (cls) item.className = cls;
    return item;
}
function action(label, callback, quiet = false) {
    const button = node("button", label, quiet ? "button button--quiet button--small" : "button button--small");
    button.type = "button";
    button.addEventListener("click", async () => {
        button.disabled = true;
        try { await callback(); }
        catch (error) { message(error.message || "Action failed.", true); button.disabled = false; }
    });
    return button;
}
function stat(label, value) {
    const card = node("article", null, "admin-stat");
    card.append(node("span", label), node("strong", String(value ?? 0)));
    return card;
}
async function loadDashboard() {
    const data = await getAdminDashboard();
    stats.replaceChildren(
        stat("Registered users", data.totalUsers), stat("Active users", data.activeUsers),
        stat("Inactive users", data.inactiveUsers), stat("Published listings", data.publishedProperties),
        stat("Draft listings", data.draftProperties), stat("Suspended listings", data.suspendedProperties),
        stat("Pending enquiries", data.pendingEnquiries), stat("Viewing requests", data.pendingViewingRequests),
        stat("Open reports", data.openReports)
    );
}
async function loadUsers() {
    const page = await getAdminUsers(usersPage, 20);
    usersLast = page.last;
    document.getElementById("users-page").textContent = `Page ${usersPage + 1} of ${Math.max(1, page.totalPages)}`;
    usersBody.replaceChildren();
    for (const user of page.content || []) {
        const tr = node("tr");
        const who = node("td");
        who.append(node("strong", `${user.firstName || ""} ${user.lastName || ""}`.trim() || "Unnamed user"));
        who.append(node("small", user.email));
        const contact = node("td", user.phoneNumber || "No phone supplied");
        const roles = node("td");
        roles.textContent = (user.roles || []).join(", ");
        const stateCell = node("td");
        stateCell.append(node("span", user.active ? "Active" : "Suspended", `admin-pill${user.active ? "" : " admin-pill--inactive"}`));
        const actions = node("td");
        const group = node("div", null, "admin-actions");
        if (!user.roles?.includes("LANDLORD")) group.append(action("Promote to landlord", async () => { await assignUserRole(user.id, "LANDLORD"); message("User promoted to landlord."); await refresh(); }, true));
        if (!user.roles?.includes("AGENT")) group.append(action("Promote to agent", async () => { await assignUserRole(user.id, "AGENT"); message("User promoted to agent."); await refresh(); }, true));
        if (user.roles?.includes("LANDLORD")) group.append(action("Remove landlord", async () => { if (!confirm("Remove the LANDLORD role?")) return; await revokeUserRole(user.id, "LANDLORD"); message("Landlord role removed."); await refresh(); }, true));
        if (user.roles?.includes("AGENT")) group.append(action("Remove agent", async () => { if (!confirm("Remove the AGENT role?")) return; await revokeUserRole(user.id, "AGENT"); message("Agent role removed."); await refresh(); }, true));
        if (!user.roles?.includes("ADMIN")) group.append(action(user.active ? "Suspend account" : "Reactivate", async () => { if (!confirm(`${user.active ? "Suspend" : "Reactivate"} this account?`)) return; await setUserActive(user.id, !user.active); message("Account status updated."); await refresh(); }, true));
        actions.append(group);
        tr.append(who, contact, roles, stateCell, actions);
        usersBody.append(tr);
    }
    if (!page.content?.length) {
        const emptyRow = node("tr");
        const emptyCell = node("td", "No users found.");
        emptyCell.colSpan = 5;
        emptyRow.append(emptyCell);
        usersBody.append(emptyRow);
    }
}
async function loadProperties() {
    const page = await getAdminProperties(propertiesPage, 20);
    propertiesLast = page.last;
    document.getElementById("properties-page").textContent = `Page ${propertiesPage + 1} of ${Math.max(1, page.totalPages)}`;
    propertiesBody.replaceChildren();
    for (const property of page.content || []) {
        const tr = node("tr");
        const title = node("td");
        title.append(node("strong", property.title || "Untitled listing"), node("small", `${property.propertyType || ""} · ${property.listingType || ""}`));
        const location = node("td", [property.neighbourhood, property.town, property.county].filter(Boolean).join(", ") || "Location not supplied");
        const price = node("td", `${property.currency || "KES"} ${Number(property.price || 0).toLocaleString("en-KE")}`);
        const stateCell = node("td", property.status);
        const actionCell = node("td");
        if (property.status === "PUBLISHED") actionCell.append(action("Suspend", async () => { const reason = prompt("Reason for suspending this listing:"); if (!reason?.trim()) return; await suspendProperty(property.id, reason.trim()); message("Listing suspended."); await refresh(); }, true));
        if (property.status === "SUSPENDED") actionCell.append(action("Restore", async () => { const reason = prompt("Reason for restoring this listing:"); if (!reason?.trim()) return; await restoreProperty(property.id, reason.trim()); message("Listing restored."); await refresh(); }, true));
        tr.append(title, location, price, stateCell, actionCell);
        propertiesBody.append(tr);
    }
    if (!page.content?.length) {
        const emptyRow = node("tr");
        const emptyCell = node("td", "No listings found.");
        emptyCell.colSpan = 5;
        emptyRow.append(emptyCell);
        propertiesBody.append(emptyRow);
    }
}
async function refresh() {
    await Promise.all([loadDashboard(), loadUsers(), loadProperties()]);
}
document.getElementById("refresh-users").addEventListener("click", () => loadUsers().catch(e => message(e.message, true)));
document.getElementById("refresh-properties").addEventListener("click", () => loadProperties().catch(e => message(e.message, true)));
document.getElementById("users-prev").addEventListener("click", () => { if (usersPage > 0) { usersPage--; loadUsers().catch(e => message(e.message, true)); } });
document.getElementById("users-next").addEventListener("click", () => { if (!usersLast) { usersPage++; loadUsers().catch(e => message(e.message, true)); } });
document.getElementById("properties-prev").addEventListener("click", () => { if (propertiesPage > 0) { propertiesPage--; loadProperties().catch(e => message(e.message, true)); } });
document.getElementById("properties-next").addEventListener("click", () => { if (!propertiesLast) { propertiesPage++; loadProperties().catch(e => message(e.message, true)); } });

try {
    const me = await getCurrentUser();
    if (!me.roles?.includes("ADMIN")) {
        message("This page is restricted to administrator accounts.", true);
        usersBody.replaceChildren(node("tr", "Access denied."));
        propertiesBody.replaceChildren(node("tr", "Access denied."));
        stats.replaceChildren();
    } else {
        await refresh();
    }
} catch (error) {
    if (error.status === 401) {
        window.location.replace("/login.html?next=%2Fadmin.html");
    } else {
        message(error.message || "Administrator access required.", true);
        usersBody.replaceChildren(node("tr", "Unable to load administration data."));
        propertiesBody.replaceChildren(node("tr", "Unable to load administration data."));
        stats.replaceChildren();
    }
}
