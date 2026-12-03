import { api, downloadPdfReport } from "./api.js";
import { renderSimpleCard, showMessage } from "./ui.js";

let hasGarageProfile = false;
let categories = [];

export async function loadGarageDashboard() {
  const form = document.querySelector("#garage-application-form");
  const scheduleForm = document.querySelector("#garage-schedule-form");
  const stateMsg = document.querySelector("#garage-application-state");
  const bookingsBox = document.querySelector("#garage-bookings");

  if (!categories.length) {
    categories = await api("/api/reports/categories").catch(() => []);
  }

  let profile = null;
  try {
    profile = await api("/api/garages/mine");
    hasGarageProfile = true;
  } catch (err) {
    if (err.status !== 404) throw err;
    hasGarageProfile = false;
  }

  if (!profile) {
    showMessage(stateMsg, "Submit your garage details to request verification.");
    if (scheduleForm) scheduleForm.hidden = true;
    if (bookingsBox) bookingsBox.hidden = true;
    return;
  }

  if (form) {
    form.elements.name.value = profile.name || "";
    form.elements.phone.value = profile.phone || "";
    form.elements.address.value = profile.address || "";
    form.elements.latitude.value = profile.latitude;
    form.elements.longitude.value = profile.longitude;
    form.elements.businessRegNumber.value = profile.businessRegNumber || "";
    form.elements.workingHours.value = profile.workingHours || "";
    form.elements.servicesOffered.value = profile.servicesOffered || "";
  }
  showMessage(stateMsg, `Verification status: ${profile.status}`);
  if (scheduleForm) scheduleForm.hidden = false;

  if (profile.status === "APPROVED") {
    if (bookingsBox) bookingsBox.hidden = false;
    const bookings = await api("/api/garage/bookings");
    renderGarageBookings(bookings);
  } else {
    if (bookingsBox) bookingsBox.hidden = true;
  }
}

function renderGarageBookings(bookings) {
  const container = document.querySelector("#garage-bookings");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Incoming inspection bookings";
  container.append(h4);
  if (!bookings.length) {
    const p = document.createElement("p");
    p.className = "empty-state";
    p.textContent = "No inspection requests assigned yet.";
    container.append(p);
    return;
  }

  for (const b of bookings) {
    const { card, actions } = renderSimpleCard(
      `#${b.id} ${b.make} ${b.model} — ${b.packageName}`,
      `${new Date(b.preferredAt).toLocaleString()}${b.mechanicName ? ` | Mechanic: ${b.mechanicName}` : ""}`,
      b.status
    );
    const ifMatch = b.version != null ? `"v${b.version}"` : undefined;
    const headers = ifMatch ? { "If-Match": ifMatch } : {};

    if (b.status === "PENDING_ASSIGNMENT") {
      const assignBtn = actionBtn("Assign", async () => {
        await api(`/api/garage/bookings/${b.id}/assign`, {
          method: "POST",
          headers,
          body: JSON.stringify({ mechanicName: "Lead Inspector", notes: "Assigned via console" }),
        });
        await loadGarageDashboard();
      });
      const acceptBtn = actionBtn("Schedule", async () => {
        await api(`/api/garage/bookings/${b.id}/accept`, { method: "POST", headers, body: JSON.stringify({}) });
        await loadGarageDashboard();
      });
      const rejectBtn = actionBtn("Reject", async () => {
        await api(`/api/garage/bookings/${b.id}/reject`, {
          method: "POST",
          headers,
          body: JSON.stringify({ reason: "Slot unavailable" }),
        });
        await loadGarageDashboard();
      }, true);
      actions.append(assignBtn, acceptBtn, rejectBtn);
    } else if (b.status === "ASSIGNED" || b.status === "ACCEPTED") {
      actions.append(actionBtn("Schedule", async () => {
        await api(`/api/garage/bookings/${b.id}/accept`, { method: "POST", headers, body: JSON.stringify({}) });
        await loadGarageDashboard();
      }));
    } else if (b.status === "SCHEDULED") {
      actions.append(actionBtn("Start inspection", async () => {
        await api(`/api/garage/bookings/${b.id}/start`, { method: "POST", headers });
        await loadGarageDashboard();
      }));
    } else if (b.status === "IN_PROGRESS" || b.status === "COMPLETED") {
      actions.append(actionBtn("13-point checklist", () => openChecklistDrawer(b)));
      if (b.status === "COMPLETED") {
        actions.append(actionBtn("PDF", () => downloadPdfReport(b.id)));
      }
    }
    container.append(card);
  }
}

function actionBtn(label, onClick, danger = false) {
  const btn = document.createElement("button");
  btn.type = "button";
  btn.className = danger ? "cancel-request" : "text-button";
  btn.textContent = label;
  btn.addEventListener("click", onClick);
  return btn;
}

async function openChecklistDrawer(booking) {
  const drawer = document.querySelector("#garage-checklist-drawer");
  if (!drawer) return;
  drawer.hidden = false;

  let existing = null;
  try {
    existing = await api(`/api/bookings/${booking.id}/report`);
  } catch {
    existing = null;
  }

  const submitted = existing?.status === "SUBMITTED";
  drawer.replaceChildren();
  const header = document.createElement("div");
  header.className = "panel-heading";
  const h4 = document.createElement("h4");
  h4.textContent = `13-Category Inspection Report — Booking #${booking.id} (${existing ? existing.status : "NEW"})`;
  const closeBtn = actionBtn("Close", () => { drawer.hidden = true; });
  header.append(h4, closeBtn);
  drawer.append(header);

  const form = document.createElement("form");
  form.className = "form-grid";

  const inspLabel = document.createElement("label");
  inspLabel.textContent = "Inspector name";
  const inspInput = document.createElement("input");
  inspInput.name = "inspectorName";
  inspInput.value = existing?.inspectorName || "Lead Diagnostician";
  inspInput.disabled = submitted;
  inspLabel.append(inspInput);

  const verdictLabel = document.createElement("label");
  verdictLabel.textContent = "Overall verdict";
  const verdictSel = document.createElement("select");
  verdictSel.name = "overallVerdict";
  verdictSel.disabled = submitted;
  for (const v of ["PASS", "PASS_WITH_ADVISORIES", "FAIL"]) {
    const o = document.createElement("option");
    o.value = v;
    o.textContent = v;
    if (existing?.overallVerdict === v) o.selected = true;
    verdictSel.append(o);
  }
  verdictLabel.append(verdictSel);

  const sumLabel = document.createElement("label");
  sumLabel.className = "full-width";
  sumLabel.textContent = "Summary";
  const sumInput = document.createElement("textarea");
  sumInput.name = "summary";
  sumInput.value = existing?.summary || "";
  sumInput.disabled = submitted;
  sumLabel.append(sumInput);

  form.append(inspLabel, verdictLabel, sumLabel);

  const findingsWrap = document.createElement("div");
  findingsWrap.className = "full-width";
  const existingMap = new Map((existing?.findings || []).map((f) => [f.categoryCode, f]));

  for (const cat of categories) {
    const prev = existingMap.get(cat.code);
    const row = document.createElement("div");
    row.className = "checklist-row";
    const lbl = document.createElement("span");
    lbl.textContent = cat.label;

    const rateSel = document.createElement("select");
    rateSel.name = `rating:${cat.code}`;
    rateSel.disabled = submitted;
    for (const r of ["GOOD", "FAIR", "POOR", "CRITICAL", "NOT_APPLICABLE"]) {
      const o = document.createElement("option");
      o.value = r;
      o.textContent = r;
      if (prev?.conditionRating === r) o.selected = true;
      rateSel.append(o);
    }

    const obsInput = document.createElement("input");
    obsInput.name = `obs:${cat.code}`;
    obsInput.placeholder = "Observations / notes";
    obsInput.value = prev?.observations || "";
    obsInput.disabled = submitted;

    row.append(lbl, rateSel, obsInput);
    findingsWrap.append(row);
  }
  form.append(findingsWrap);

  const msg = document.createElement("p");
  msg.className = "form-message full-width";
  form.append(msg);

  if (!submitted) {
    const saveBtn = document.createElement("button");
    saveBtn.type = "submit";
    saveBtn.className = "secondary-button";
    saveBtn.textContent = "Save draft";

    const submitBtn = document.createElement("button");
    submitBtn.type = "button";
    submitBtn.className = "primary-button";
    submitBtn.textContent = "Submit immutable report";

    const buildPayload = () => {
      const fd = new FormData(form);
      return {
        inspectorName: fd.get("inspectorName"),
        overallVerdict: fd.get("overallVerdict"),
        summary: fd.get("summary"),
        findings: categories.map((cat) => ({
          categoryCode: cat.code,
          conditionRating: fd.get(`rating:${cat.code}`),
          observations: fd.get(`obs:${cat.code}`),
        })),
      };
    };

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      try {
        await api(`/api/bookings/${booking.id}/report`, {
          method: "PUT",
          body: JSON.stringify(buildPayload()),
        });
        showMessage(msg, "Draft saved.");
      } catch (err) {
        showMessage(msg, err.message, true);
      }
    });

    submitBtn.addEventListener("click", async () => {
      try {
        await api(`/api/bookings/${booking.id}/report`, {
          method: "PUT",
          body: JSON.stringify(buildPayload()),
        });
        await api(`/api/bookings/${booking.id}/report/submit`, { method: "POST" });
        showMessage(msg, "Report submitted & locked!");
        await loadGarageDashboard();
        await openChecklistDrawer({ ...booking, status: "COMPLETED" });
      } catch (err) {
        showMessage(msg, err.message, true);
      }
    });

    form.append(saveBtn, submitBtn);
  } else {
    const amendBtn = actionBtn("Add amendment", async () => {
      try {
        await api(`/api/bookings/${booking.id}/report/amendments`, {
          method: "POST",
          body: JSON.stringify({
            reason: "Follow-up clarification",
            newVerdict: existing.overallVerdict,
            changesSummary: "Amended post-submission via garage console",
          }),
        });
        showMessage(msg, "Amendment recorded.");
      } catch (err) {
        showMessage(msg, err.message, true);
      }
    });
    const pdfBtn = actionBtn("Download PDF", () => downloadPdfReport(booking.id));
    form.append(amendBtn, pdfBtn);
  }

  drawer.append(form);
}

export function initGarageHandlers() {
  document.querySelector("#garage-application-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const msg = document.querySelector("#garage-account-message");
    const payload = {
      name: fd.get("name"),
      phone: fd.get("phone"),
      address: fd.get("address"),
      latitude: Number(fd.get("latitude")),
      longitude: Number(fd.get("longitude")),
      businessRegNumber: fd.get("businessRegNumber") || null,
      workingHours: fd.get("workingHours") || null,
      servicesOffered: fd.get("servicesOffered") || null,
    };
    try {
      await api(hasGarageProfile ? "/api/garages/mine" : "/api/garages/applications", {
        method: hasGarageProfile ? "PUT" : "POST",
        body: JSON.stringify(payload),
      });
      showMessage(msg, hasGarageProfile ? "Profile updated." : "Application submitted for verification.");
      await loadGarageDashboard();
    } catch (err) {
      showMessage(msg, err.message, true);
    }
  });

  document.querySelector("#garage-schedule-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const msg = document.querySelector("#garage-account-message");
    const schedules = [1, 2, 3, 4, 5, 6].map((dayOfWeek) => ({
      dayOfWeek,
      startTime: fd.get("startTime"),
      endTime: fd.get("endTime"),
      slotDurationMinutes: Number(fd.get("slotDurationMinutes")),
      active: true,
    }));
    try {
      await api("/api/garages/mine/availability", {
        method: "PUT",
        body: JSON.stringify({ schedules }),
      });
      showMessage(msg, "Weekly schedule updated.");
    } catch (err) {
      showMessage(msg, err.message, true);
    }
  });
}
