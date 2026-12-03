import { api } from "./api.js";
import { renderBarChartSvg, renderSimpleCard, showMessage } from "./ui.js";

export async function loadAdminDashboard(reloadPublic) {
  const [analytics, pending, allGarages, usersPage, auditPage] = await Promise.all([
    api("/api/admin/analytics"),
    api("/api/admin/garages/pending"),
    api("/api/admin/garages"),
    api("/api/admin/users?size=10"),
    api("/api/admin/audit-logs?size=10"),
  ]);

  renderAnalytics(analytics);
  renderPendingGarages(pending, reloadPublic);
  renderAllGarages(allGarages, reloadPublic);
  renderUsers(usersPage?.content || []);
  renderAuditLogs(auditPage?.content || []);
}

function renderAnalytics(a) {
  const grid = document.querySelector("#admin-analytics");
  if (!grid || !a) return;
  grid.replaceChildren();

  const kpi = document.createElement("div");
  kpi.className = "metric-card";
  kpi.innerHTML = `<h4>Platform Totals</h4>
    <div class="metric-value">${a.totalBookings} bookings</div>
    <small>${a.totalUsers} users · ${a.totalGarages} garages · ${a.submittedReports} reports · ★ ${a.averageRating}</small>`;

  const bookingsCard = document.createElement("div");
  bookingsCard.className = "metric-card";
  const bTitle = document.createElement("h4");
  bTitle.textContent = "Bookings by Status";
  bookingsCard.append(bTitle, renderBarChartSvg("Bookings by status", Object.entries(a.bookingsByStatus || {})));

  const verdictsCard = document.createElement("div");
  verdictsCard.className = "metric-card";
  const vTitle = document.createElement("h4");
  vTitle.textContent = "Reports by Verdict";
  verdictsCard.append(vTitle, renderBarChartSvg("Reports by verdict", Object.entries(a.reportsByVerdict || {})));

  grid.append(kpi, bookingsCard, verdictsCard);
}

function renderPendingGarages(pending, reloadPublic) {
  const container = document.querySelector("#pending-garages");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Pending garage applications";
  container.append(h4);
  if (!pending.length) {
    const p = document.createElement("p");
    p.className = "empty-state";
    p.textContent = "No pending applications.";
    container.append(p);
    return;
  }
  const msg = document.querySelector("#admin-message");
  for (const g of pending) {
    const { card, actions } = renderSimpleCard(g.name, `${g.address} · ${g.phone}`, g.status);
    const approve = document.createElement("button");
    approve.type = "button";
    approve.className = "text-button";
    approve.textContent = "Approve";
    approve.addEventListener("click", async () => {
      await api(`/api/admin/garages/${g.id}/status`, {
        method: "PATCH",
        body: JSON.stringify({ status: "APPROVED", reviewNotes: "Approved via admin console" }),
      });
      showMessage(msg, `Approved ${g.name}`);
      await loadAdminDashboard(reloadPublic);
      if (reloadPublic) await reloadPublic();
    });
    const reject = document.createElement("button");
    reject.type = "button";
    reject.className = "cancel-request";
    reject.textContent = "Reject";
    reject.addEventListener("click", async () => {
      await api(`/api/admin/garages/${g.id}/status`, {
        method: "PATCH",
        body: JSON.stringify({ status: "REJECTED", reviewNotes: "Rejected via admin console" }),
      });
      showMessage(msg, `Rejected ${g.name}`);
      await loadAdminDashboard(reloadPublic);
    });
    actions.append(approve, reject);
    container.append(card);
  }
}

function renderAllGarages(all, reloadPublic) {
  const container = document.querySelector("#all-garages");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "All garages";
  container.append(h4);
  for (const g of all) {
    const { card, actions } = renderSimpleCard(g.name, g.address, g.status);
    if (g.status === "APPROVED" || g.status === "SUSPENDED") {
      const next = g.status === "APPROVED" ? "SUSPENDED" : "APPROVED";
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = g.status === "APPROVED" ? "cancel-request" : "text-button";
      btn.textContent = g.status === "APPROVED" ? "Suspend" : "Reactivate";
      btn.addEventListener("click", async () => {
        await api(`/api/admin/garages/${g.id}/status`, {
          method: "PATCH",
          body: JSON.stringify({ status: next, reviewNotes: `Updated to ${next}` }),
        });
        await loadAdminDashboard(reloadPublic);
        if (reloadPublic) await reloadPublic();
      });
      actions.append(btn);
    }
    container.append(card);
  }
}

function renderUsers(users) {
  const container = document.querySelector("#admin-users");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Users";
  container.append(h4);
  for (const u of users) {
    const { card, actions } = renderSimpleCard(u.email, `${u.role} · ${u.fullName || "No name"}`, u.enabled ? "ACTIVE" : "SUSPENDED");
    if (u.role !== "ADMIN") {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "text-button";
      btn.textContent = u.enabled ? "Disable" : "Enable";
      btn.addEventListener("click", async () => {
        await api(`/api/admin/users/${u.id}/status`, {
          method: "PATCH",
          body: JSON.stringify({ enabled: !u.enabled }),
        });
        await loadAdminDashboard();
      });
      actions.append(btn);
    }
    container.append(card);
  }
}

function renderAuditLogs(logs) {
  const container = document.querySelector("#admin-audit-logs");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Recent audit logs";
  container.append(h4);
  for (const entry of logs) {
    const { card } = renderSimpleCard(
      `${entry.action} — ${entry.entityType}#${entry.entityId}`,
      `${entry.actorEmail || "system"} · ${new Date(entry.createdAt).toLocaleString()}`,
      entry.actorRole
    );
    container.append(card);
  }
}
