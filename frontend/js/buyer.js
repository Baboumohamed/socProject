import { api, downloadPdfReport, uploadDocument } from "./api.js";
import { renderSimpleCard, showMessage } from "./ui.js";

let buyerVehicles = [];
let availableListings = [];

export function setAvailableListingsForBuyer(items) {
  availableListings = items || [];
  renderBuyerTargetSelect();
}

function renderBuyerTargetSelect() {
  const sel = document.querySelector('#booking-form select[name="vehicleSelection"]');
  const docSel = document.querySelector('#buyer-doc-form select[name="vehicleId"]');
  if (docSel) {
    docSel.replaceChildren();
    for (const v of buyerVehicles) {
      const opt = document.createElement("option");
      opt.value = String(v.id);
      opt.textContent = `${v.manufacturingYear} ${v.make} ${v.model} (${v.registrationNumber})`;
      docSel.append(opt);
    }
  }
  if (!sel) return;
  sel.replaceChildren();
  for (const v of buyerVehicles) {
    const opt = document.createElement("option");
    opt.value = `vehicle:${v.id}`;
    opt.textContent = `My vehicle — ${v.manufacturingYear} ${v.make} ${v.model}`;
    sel.append(opt);
  }
  for (const l of availableListings) {
    const opt = document.createElement("option");
    opt.value = `listing:${l.id}`;
    opt.textContent = `Marketplace — ${l.year} ${l.make} ${l.model} (${l.askingPrice} ${l.currency})`;
    sel.append(opt);
  }
  const savedBox = document.querySelector("#saved-vehicles");
  if (savedBox) {
    savedBox.hidden = !buyerVehicles.length && !availableListings.length;
  }
}

export async function loadBuyerDashboard(garagesList) {
  const pkgSel = document.querySelector('#booking-form select[name="packageId"]');
  const garageSel = document.querySelector('#booking-form select[name="garageId"]');
  const dateInput = document.querySelector("#slot-date-picker");
  if (dateInput && !dateInput.value) {
    const tomorrow = new Date(Date.now() + 86400000);
    dateInput.value = tomorrow.toISOString().slice(0, 10);
  }

  const [packages, vehicles, bookings, inquiries] = await Promise.all([
    api("/api/packages"),
    api("/api/vehicles"),
    api("/api/bookings"),
    api("/api/inquiries/mine"),
  ]);
  buyerVehicles = vehicles;

  if (pkgSel) {
    pkgSel.replaceChildren();
    for (const p of packages) {
      const opt = document.createElement("option");
      opt.value = String(p.id);
      opt.textContent = `${p.name} — ${p.price} (${p.estimatedMinutes} min)`;
      pkgSel.append(opt);
    }
  }
  if (garageSel && garagesList?.length) {
    garageSel.replaceChildren();
    for (const g of garagesList) {
      const opt = document.createElement("option");
      opt.value = String(g.id);
      opt.textContent = `${g.name} (${g.distanceKm.toFixed(1)} km)`;
      garageSel.append(opt);
    }
  }
  renderBuyerTargetSelect();
  await loadAvailableSlots();
  renderBookings(bookings);
  renderBuyerInquiries(inquiries);
}

export async function loadAvailableSlots() {
  const garageId = document.querySelector('#booking-form select[name="garageId"]')?.value;
  const packageId = document.querySelector('#booking-form select[name="packageId"]')?.value;
  const date = document.querySelector("#slot-date-picker")?.value;
  const slotSel = document.querySelector("#slot-select");
  if (!slotSel || !garageId || !date) return;
  slotSel.replaceChildren();
  try {
    const query = packageId ? `?date=${encodeURIComponent(date)}&packageId=${encodeURIComponent(packageId)}` : `?date=${encodeURIComponent(date)}`;
    const slots = await api(`/api/garages/${garageId}/slots${query}`);
    const openSlots = slots.filter((s) => s.available);
    if (!openSlots.length) {
      const opt = document.createElement("option");
      opt.value = "";
      opt.textContent = "No open slots on this date";
      slotSel.append(opt);
      return;
    }
    for (const slot of openSlots) {
      const opt = document.createElement("option");
      opt.value = slot.start;
      opt.textContent = `${slot.start.slice(11, 16)} – ${slot.end.slice(11, 16)} UTC`;
      slotSel.append(opt);
    }
  } catch {
    const opt = document.createElement("option");
    opt.value = "";
    opt.textContent = "Unable to load slots";
    slotSel.append(opt);
  }
}

function renderBookings(bookings) {
  const container = document.querySelector("#request-list");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Your bookings & reports";
  container.append(h4);
  if (!bookings.length) {
    const p = document.createElement("p");
    p.className = "empty-state";
    p.textContent = "Your inspection requests will appear here.";
    container.append(p);
    return;
  }

  for (const b of bookings) {
    const { card, actions } = renderSimpleCard(
      `#${b.id} ${b.make} ${b.model} — ${b.packageName}`,
      `${b.garageName} | ${new Date(b.preferredAt).toLocaleString()}`,
      b.status
    );

    if (["CREATED", "PENDING_SELLER_CONFIRMATION", "PENDING_ASSIGNMENT", "ASSIGNED", "ACCEPTED"].includes(b.status)) {
      const cancelBtn = document.createElement("button");
      cancelBtn.type = "button";
      cancelBtn.className = "cancel-request";
      cancelBtn.textContent = "Cancel";
      cancelBtn.addEventListener("click", async () => {
        await api(`/api/bookings/${b.id}/cancel`, { method: "POST", body: JSON.stringify({}) });
        await loadBuyerDashboard();
      });
      actions.append(cancelBtn);
    }

    if (b.status === "COMPLETED") {
      const viewBtn = document.createElement("button");
      viewBtn.type = "button";
      viewBtn.className = "text-button";
      viewBtn.textContent = "View report";
      viewBtn.addEventListener("click", () => openReportViewer(b.id));

      const pdfBtn = document.createElement("button");
      pdfBtn.type = "button";
      pdfBtn.className = "text-button";
      pdfBtn.textContent = "Download PDF";
      pdfBtn.addEventListener("click", () => downloadPdfReport(b.id));

      const reviewBtn = document.createElement("button");
      reviewBtn.type = "button";
      reviewBtn.className = "text-button";
      reviewBtn.textContent = "Rate 5★";
      reviewBtn.addEventListener("click", async () => {
        const msg = document.querySelector("#vehicle-message");
        try {
          await api(`/api/bookings/${b.id}/review`, {
            method: "POST",
            body: JSON.stringify({ rating: 5, comment: "Verified inspection via AutoInspect" }),
          });
          showMessage(msg, `Review submitted for booking #${b.id}`);
        } catch (err) {
          showMessage(msg, err.message, true);
        }
      });
      actions.append(viewBtn, pdfBtn, reviewBtn);
    }
    container.append(card);
  }
}

async function openReportViewer(ticketId) {
  const drawer = document.querySelector("#buyer-report-viewer");
  if (!drawer) return;
  try {
    const report = await api(`/api/bookings/${ticketId}/report`);
    drawer.hidden = false;
    drawer.replaceChildren();
    const header = document.createElement("div");
    header.className = "panel-heading";
    const title = document.createElement("h4");
    title.textContent = `Report #${report.id} (${report.overallVerdict})`;
    const closeBtn = document.createElement("button");
    closeBtn.type = "button";
    closeBtn.className = "text-button";
    closeBtn.textContent = "Close";
    closeBtn.addEventListener("click", () => { drawer.hidden = true; });
    header.append(title, closeBtn);
    const summary = document.createElement("p");
    summary.className = "form-intro";
    summary.textContent = report.summary || "No summary provided.";
    drawer.append(header, summary);
    for (const f of report.findings || []) {
      const row = document.createElement("div");
      row.className = "checklist-row";
      row.textContent = `${f.categoryLabel}: ${f.conditionRating} — ${f.observations || ""}`;
      drawer.append(row);
    }
  } catch (err) {
    showMessage(document.querySelector("#vehicle-message"), err.message, true);
  }
}

function renderBuyerInquiries(inquiries) {
  const container = document.querySelector("#buyer-inquiries");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Your seller inquiries";
  container.append(h4);
  if (!inquiries.length) {
    const p = document.createElement("p");
    p.className = "empty-state";
    p.textContent = "No marketplace inquiries sent yet.";
    container.append(p);
    return;
  }
  for (const inq of inquiries) {
    const { card } = renderSimpleCard(`${inq.make} ${inq.model}`, inq.message, inq.status);
    container.append(card);
  }
}

export function initBuyerHandlers(reloadPublic) {
  document.querySelector("#vehicle-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const msg = document.querySelector("#vehicle-message");
    try {
      await api("/api/vehicles", {
        method: "POST",
        body: JSON.stringify({
          make: fd.get("make"),
          model: fd.get("model"),
          manufacturingYear: Number(fd.get("manufacturingYear")),
          registrationNumber: fd.get("registrationNumber"),
          vin: fd.get("vin") || null,
          mileage: Number(fd.get("mileage")),
          fuelType: fd.get("fuelType"),
          transmission: fd.get("transmission"),
          location: fd.get("location"),
          latitude: Number(fd.get("latitude")),
          longitude: Number(fd.get("longitude")),
        }),
      });
      e.target.reset();
      showMessage(msg, "Vehicle saved.");
      await loadBuyerDashboard();
    } catch (err) {
      showMessage(msg, err.message, true);
    }
  });

  document.querySelector("#buyer-doc-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const msg = document.querySelector("#buyer-doc-message");
    const vehicleId = fd.get("vehicleId");
    const file = fd.get("file");
    try {
      const doc = await uploadDocument(file, "VEHICLE_PHOTO");
      await api(`/api/vehicles/${vehicleId}/images`, {
        method: "POST",
        body: JSON.stringify({ documentId: doc.id, displayOrder: 0 }),
      });
      e.target.reset();
      showMessage(msg, `Uploaded & attached document ${doc.id}`);
    } catch (err) {
      showMessage(msg, err.message, true);
    }
  });

  document.querySelector('#booking-form select[name="garageId"]')?.addEventListener("change", loadAvailableSlots);
  document.querySelector('#booking-form select[name="packageId"]')?.addEventListener("change", loadAvailableSlots);
  document.querySelector("#slot-date-picker")?.addEventListener("change", loadAvailableSlots);

  document.querySelector("#booking-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const msg = document.querySelector("#vehicle-message");
    const selection = String(fd.get("vehicleSelection") || "");
    const [kind, idStr] = selection.split(":");
    const preferredAt = fd.get("slotStart");
    if (!preferredAt) {
      showMessage(msg, "Please pick an open time slot first.", true);
      return;
    }
    const payload = {
      vehicleId: kind === "vehicle" ? Number(idStr) : null,
      listingId: kind === "listing" ? Number(idStr) : null,
      packageId: Number(fd.get("packageId")),
      garageId: Number(fd.get("garageId")),
      preferredAt,
    };
    try {
      if (fd.get("useOrchestrator")) {
        await api("/api/workflows/bookings", {
          method: "POST",
          headers: { "Idempotency-Key": `ui-${Date.now()}-${Math.random()}` },
          body: JSON.stringify(payload),
        });
      } else {
        await api("/api/bookings", { method: "POST", body: JSON.stringify(payload) });
      }
      showMessage(msg, "Inspection booked successfully.");
      await loadBuyerDashboard();
      if (reloadPublic) await reloadPublic();
    } catch (err) {
      showMessage(msg, err.message, true);
    }
  });
}
