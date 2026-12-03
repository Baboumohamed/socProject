import { api } from "./api.js";

let eventSource = null;

export function initNotificationBell() {
  const bell = document.querySelector("#notif-bell");
  const dropdown = document.querySelector("#notif-dropdown");
  const readAllBtn = document.querySelector("#notif-read-all");

  bell?.addEventListener("click", () => {
    dropdown.hidden = !dropdown.hidden;
  });

  readAllBtn?.addEventListener("click", async () => {
    await api("/api/notifications/read-all", { method: "POST" }).catch(() => {});
    await refreshNotifications();
  });
}

export async function startNotificationStream() {
  const wrapper = document.querySelector("#notif-wrapper");
  if (wrapper) wrapper.hidden = false;
  await refreshNotifications();
  stopNotificationStream();
  try {
    const { ticket } = await api("/api/notifications/stream-ticket", { method: "POST" });
    eventSource = new EventSource(`/api/notifications/stream?ticket=${encodeURIComponent(ticket)}`);
    eventSource.addEventListener("notification", () => {
      refreshNotifications().catch(() => {});
    });
  } catch {
    // Fallback gracefully if notification-service is restarting
  }
}

export function stopNotificationStream() {
  if (eventSource) {
    eventSource.close();
    eventSource = null;
  }
  const wrapper = document.querySelector("#notif-wrapper");
  if (wrapper) wrapper.hidden = true;
}

export async function refreshNotifications() {
  const badge = document.querySelector("#notif-badge");
  const list = document.querySelector("#notif-list");
  if (!list || !badge) return;
  try {
    const data = await api("/api/notifications");
    const count = data?.unreadCount || 0;
    badge.textContent = String(count);
    badge.hidden = count === 0;
    list.replaceChildren();
    if (!data?.items?.length) {
      const empty = document.createElement("p");
      empty.className = "empty-state";
      empty.textContent = "No notifications yet.";
      list.append(empty);
      return;
    }
    for (const n of data.items.slice(0, 15)) {
      const item = document.createElement("div");
      item.className = `notif-item ${n.read ? "" : "unread"}`;
      const title = document.createElement("strong");
      title.textContent = n.title;
      const body = document.createElement("div");
      body.textContent = n.message;
      item.append(title, body);
      if (!n.read) {
        const markBtn = document.createElement("button");
        markBtn.type = "button";
        markBtn.className = "text-button";
        markBtn.textContent = "Mark read";
        markBtn.addEventListener("click", async () => {
          await api(`/api/notifications/${n.id}/read`, { method: "POST" });
          await refreshNotifications();
        });
        item.append(markBtn);
      }
      list.append(item);
    }
  } catch {
    // Ignore transient notification fetch failures
  }
}
