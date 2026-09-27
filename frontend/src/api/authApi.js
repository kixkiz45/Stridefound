import { apiRequest } from "./client";

export function register({ name, email, password, userType }) {
  return apiRequest("/api/auth/register", {
    method: "POST",
    body: { name, email, password, userType },
  });
}

export function login({ email, password }) {
  return apiRequest("/api/auth/login", {
    method: "POST",
    body: { email, password },
  });
}

export function logout() {
  return apiRequest("/api/auth/logout", { method: "POST" });
}

export function getCurrentUser() {
  return apiRequest("/api/auth/me");
}
