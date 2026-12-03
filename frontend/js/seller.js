import { api, uploadDocument } from "./api.js";
import { renderSimpleCard, showMessage } from "./ui.js";

export async function loadSellerDashboard() {
  const [vehicles, listings, inquiries, bookings] = await Promise.all([
    api("/api/vehicles"),
    api("/api/seller/listings"),
    api("/api/seller/inquiries"),
    api("/api/seller/bookings"),
  ]);

  for (const sel of [
    document.querySelector('#seller-listing-form select[name="vehicleId"]'),
    document.querySelector('#seller-doc-form select[name="vehicleId"]'),
  ]) {
    if (!sel) continue;
    sel.replaceChildren();
    for (const v of vehicles) {
      const opt = document.createElement("option");
      opt.value = String(v.id);
      opt.textContent = `${v.manufacturingYear} ${v.make} ${v.model} (${v.registrationNumber})`;
      sel.append(opt);
    }
  }

  renderSellerListings(listings);
  renderSellerInquiries(inquiries);
  renderSellerBookings(bookings);
}

function renderSellerListings(listings) {
  const container = document.querySelector("#seller-listings");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Your listings";
  container.append(h4);
  if (!listings.length) {
    const p = document.createElement("p");
    p.className = "empty-state";
    p.textContent = "No listings published yet.";
    container.append(p);
    return;
  }
  for (const l of listings) {
    const { card, actions } = renderSimpleCard(
      `${l.year} ${l.make} ${l.model} — ${l.askingPrice} ${l.currency}`,
      l.description,
      l.status
    );
    if (l.status === "AVAILABLE" || l.status === "RESERVED") {
      const withdrawBtn = document.createElement("button");
      withdrawBtn.type = "button";
      withdrawBtn.className = "cancel-request";
      withdrawBtn.textContent = "Withdraw";
      withdrawBtn.addEventListener("click", async () => {
        await api(`/api/seller/listings/${l.id}/status`, {
          method: "PATCH",
          body: JSON.stringify({ status: "WITHDRAWN" }),
        });
        await loadSellerDashboard();
      });
      actions.append(withdrawBtn);
    }
    container.append(card);
  }
}

function renderSellerInquiries(inquiries) {
  const container = document.querySelector("#seller-inquiries");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Buyer inquiries";
  container.append(h4);
  if (!inquiries.length) {
    const p = document.createElement("p");
    p.className = "empty-state";
    p.textContent = "No buyer inquiries yet.";
    container.append(p);
    return;
  }
  for (const inq of inquiries) {
    const { card, actions } = renderSimpleCard(
      `${inq.make} ${inq.model}`,
      inq.buyerEmail ? `${inq.buyerEmail}: ${inq.message}` : inq.message,
      inq.status
    );
    if (inq.status === "NEW") {
      for (const nextStatus of ["ACCEPTED", "DECLINED"]) {
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "text-button";
        btn.textContent = nextStatus === "ACCEPTED" ? "Accept" : "Decline";
        btn.addEventListener("click", async () => {
          await api(`/api/seller/inquiries/${inq.id}`, {
            method: "PATCH",
            body: JSON.stringify({ status: nextStatus }),
          });
          await loadSellerDashboard();
        });
        actions.append(btn);
      }
    }
    container.append(card);
  }
}

function renderSellerBookings(bookings) {
  const container = document.querySelector("#seller-bookings");
  if (!container) return;
  container.replaceChildren();
  const h4 = document.createElement("h4");
  h4.textContent = "Inspection requests on your listings";
  container.append(h4);
  if (!bookings.length) {
    const p = document.createElement("p");
    p.className = "empty-state";
    p.textContent = "No inspection requests on your listings.";
    container.append(p);
    return;
  }
  for (const b of bookings) {
    const { card, actions } = renderSimpleCard(
      `#${b.id} ${b.make} ${b.model} (${b.garageName})`,
      new Date(b.preferredAt).toLocaleString(),
      b.status
    );
    if (b.status === "PENDING_SELLER_CONFIRMATION") {
      const confirmBtn = document.createElement("button");
      confirmBtn.type = "button";
      confirmBtn.className = "text-button";
      confirmBtn.textContent = "Confirm";
      confirmBtn.addEventListener("click", async () => {
        await api(`/api/seller/bookings/${b.id}/confirm`, { method: "POST", body: JSON.stringify({}) });
        await loadSellerDashboard();
      });
      const rejectBtn = document.createElement("button");
      rejectBtn.type = "button";
      rejectBtn.className = "cancel-request";
      rejectBtn.textContent = "Reject";
      rejectBtn.addEventListener("click", async () => {
        await api(`/api/seller/bookings/${b.id}/reject`, {
          method: "POST",
          body: JSON.stringify({ reason: "Unavailable at requested time" }),
        });
        await loadSellerDashboard();
      });
      actions.append(confirmBtn, rejectBtn);
    }
    container.append(card);
  }
}

export function initSellerHandlers(reloadPublic) {
  document.querySelector("#seller-vehicle-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const msg = document.querySelector("#seller-message");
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
      showMessage(msg, "Vehicle added.");
      await loadSellerDashboard();
    } catch (err) {
      showMessage(msg, err.message, true);
    }
  });

  document.querySelector("#seller-doc-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const msg = document.querySelector("#seller-message");
    try {
      const doc = await uploadDocument(fd.get("file"), "VEHICLE_PHOTO");
      await api(`/api/vehicles/${fd.get("vehicleId")}/images`, {
        method: "POST",
        body: JSON.stringify({ documentId: doc.id, displayOrder: 0 }),
      });
      e.target.reset();
      showMessage(msg, `Photo uploaded & attached (${doc.id}).`);
    } catch (err) {
      showMessage(msg, err.message, true);
    }
  });

  document.querySelector("#seller-listing-form")?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const msg = document.querySelector("#seller-message");
    try {
      await api("/api/listings", {
        method: "POST",
        body: JSON.stringify({
          vehicleId: Number(fd.get("vehicleId")),
          askingPrice: Number(fd.get("askingPrice")),
          currency: fd.get("currency"),
          description: fd.get("description"),
        }),
      });
      e.target.reset();
      showMessage(msg, "Listing published.");
      await loadSellerDashboard();
      if (reloadPublic) await reloadPublic();
    } catch (err) {
      showMessage(msg, err.message, true);
    }
  });
}
