let accessToken = "";
let currentUser = null;

export function getAccessToken() {
  return accessToken;
}

export function getCurrentUser() {
  return currentUser;
}

export function setSession(token, user) {
  accessToken = token || "";
  currentUser = user || null;
}

export function clearSession() {
  accessToken = "";
  currentUser = null;
}

export async function refreshSession() {
  const response = await fetch("/api/auth/refresh", {
    method: "POST",
    headers: { Accept: "application/json" },
    credentials: "same-origin",
  });
  if (!response.ok) {
    clearSession();
    return false;
  }
  const data = await response.json();
  setSession(data.accessToken, data.user);
  return true;
}

export async function api(path, options = {}, retried = false) {
  const headers = new Headers(options.headers || {});
  headers.set("Accept", "application/json");
  if (options.body && !(options.body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
  }
  if (accessToken) {
    headers.set("Authorization", `Bearer ${accessToken}`);
  }
  const response = await fetch(path, { ...options, headers, credentials: "same-origin" });
  if (response.status === 401 && !retried && accessToken && !path.startsWith("/api/auth/")) {
    const refreshed = await refreshSession();
    if (refreshed) {
      return api(path, options, true);
    }
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    const error = new Error(problem.detail || problem.message || `Request failed (${response.status})`);
    error.status = response.status;
    throw error;
  }
  return response.status === 204 ? null : response.json();
}

export async function uploadDocument(file, category = "GENERAL") {
  const formData = new FormData();
  formData.append("file", file);
  formData.append("category", category);
  return api("/api/documents", { method: "POST", body: formData });
}

export async function downloadPdfReport(ticketId) {
  const headers = new Headers();
  if (accessToken) {
    headers.set("Authorization", `Bearer ${accessToken}`);
  }
  const response = await fetch(`/api/bookings/${ticketId}/report/pdf`, {
    headers,
    credentials: "same-origin",
  });
  if (!response.ok) {
    throw new Error(`Failed to download PDF (${response.status})`);
  }
  const blob = await response.blob();
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement("a");
  anchor.href = url;
  anchor.download = `inspection-report-${ticketId}.pdf`;
  document.body.append(anchor);
  anchor.click();
  anchor.remove();
  URL.revokeObjectURL(url);
}
