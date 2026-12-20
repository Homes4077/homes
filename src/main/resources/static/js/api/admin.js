import { apiRequest } from "./client.js";

export const getAdminDashboard = () => apiRequest("/api/v1/admin/dashboard", { auth: true });
export const getAdminUsers = (page = 0, size = 20) =>
    apiRequest(`/api/v1/admin/users?page=${page}&size=${size}`, { auth: true });
export const assignUserRole = (userId, role) =>
    apiRequest(`/api/v1/admin/users/${userId}/roles/${role}`, { method: "POST", auth: true });
export const revokeUserRole = (userId, role) =>
    apiRequest(`/api/v1/admin/users/${userId}/roles/${role}`, { method: "DELETE", auth: true });
export const setUserActive = (userId, active) =>
    apiRequest(`/api/v1/admin/users/${userId}/status?active=${active}`, { method: "PATCH", auth: true });
export const getAdminProperties = (page = 0, size = 20) =>
    apiRequest(`/api/v1/admin/properties?page=${page}&size=${size}`, { auth: true });
export const suspendProperty = (id, reason) =>
    apiRequest(`/api/v1/admin/properties/${id}/suspend`, { method: "PATCH", body: { reason }, auth: true });
export const restoreProperty = (id, reason) =>
    apiRequest(`/api/v1/admin/properties/${id}/restore`, { method: "PATCH", body: { reason }, auth: true });
