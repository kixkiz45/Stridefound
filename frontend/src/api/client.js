const BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "";

export class ApiError extends Error {
  constructor(message, status, fieldErrors = {}) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

function readCookie(name) {
  const match = document.cookie.match(new RegExp(`(?:^|; )${name}=([^;]*)`));
  return match ? decodeURIComponent(match[1]) : null;
}

async function ensureCsrfCookie() {
  if (readCookie("XSRF-TOKEN")) return;
  await fetch(`${BASE_URL}/api/auth/csrf`, { credentials: "include" });
}

export async function apiRequest(path, { method = "GET", body } = {}) {
  const isMutating = method !== "GET" && method !== "HEAD";

  if (isMutating) {
    await ensureCsrfCookie();
  }

  const headers = { Accept: "application/json" };
  if (body !== undefined) {
    headers["Content-Type"] = "application/json";
  }
  if (isMutating) {
    const csrfToken = readCookie("XSRF-TOKEN");
    if (csrfToken) {
      headers["X-XSRF-TOKEN"] = csrfToken;
    }
  }

  let response;
  try {
    response = await fetch(`${BASE_URL}${path}`, {
      method,
      credentials: "include",
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError("Unable to reach the server. Please try again.", 0, {});
  }

  if (response.status === 204) {
    return null;
  }

  const contentType = response.headers.get("content-type") || "";
  const data = contentType.includes("json") ? await response.json() : null;

  if (!response.ok) {
    throw new ApiError(
      data?.message || data?.error || "Something went wrong. Please try again.",
      response.status,
      data?.fieldErrors || {},
    );
  }

  return data;
}
