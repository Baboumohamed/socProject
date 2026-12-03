import { api, clearSession, getAccessToken, refreshSession, setSession } from "./api.js";
import { initBuyerHandlers, loadBuyerDashboard, setAvailableListingsForBuyer } from "./buyer.js";
import { initGarageHandlers, loadGarageDashboard } from "./garage.js";
import { initNotificationBell, startNotificationStream, stopNotificationStream } from "./notifications.js";
import { initSellerHandlers, loadSellerDashboard } from "./seller.js";
import { loadAdminDashboard } from "./admin.js";
import { initThemeToggle, renderSimpleCard, showMessage } from "./ui.js";

const accountPanel = document.querySelector("#account-panel");
const buyerPanel = document.querySelector("#booking-panel");
const sellerPanel = document.querySelector("#seller-panel");
const garagePanel = document.querySelector("#garage-panel");
const adminPanel = document.querySelector("#admin-panel");
const authForm = document.querySelector("#auth-form");
const authMessage = document.querySelector("#account-message");

let registering = false;
let publicGarages = [];
let listings = [];
let userRole = "";

function showRolePanel(role) {
  accountPanel.hidden = true;
  buyerPanel.hidden = role !== "BUYER";
  sellerPanel.hidden = role !== "SELLER";
  garagePanel.hidden = role !== "GARAGE";
  adminPanel.hidden = role !== "ADMIN";
  userRole = role;
}

function resetAuthentication() {
  clearSession();
  stopNotificationStream();
  userRole = "";
  authForm?.reset();
  registering = false;
  const roleField = document.querySelector("#role-field");
  if (roleField) roleField.hidden = true;
  const regBtn = document.querySelector("#register-button");
  if (regBtn) regBtn.textContent = "New here? Create an account";
  const signBtn = document.querySelector("#sign-in-button");
  if (signBtn) signBtn.textContent = "Sign in →";
  buyerPanel.hidden = true;
  sellerPanel.hidden = true;
  garagePanel.hidden = true;
  adminPanel.hidden = true;
  accountPanel.hidden = false;
}

async function signOut() {
  await api("/api/auth/logout", { method: "POST" }).catch(() => {});
  resetAuthentication();
  showMessage(authMessage, "Signed out.");
}

async function loadRoleWorkspace(role) {
  showRolePanel(role);
  await startNotificationStream();
  if (role === "BUYER") await loadBuyerDashboard(publicGarages);
  if (role === "SELLER") await loadSellerDashboard();
  if (role === "GARAGE") await loadGarageDashboard();
  if (role === "ADMIN") await loadAdminDashboard(loadPublicMarketplace);
}

async function loadPublicMarketplace() {
  const statusEl = document.querySelector("#listing-status");
  try {
    listings = await api("/api/listings");
    setAvailableListingsForBuyer(listings);
    renderListings();
    if (statusEl) statusEl.textContent = `${listings.length} verified-ready cars available`;
  } catch {
    if (statusEl) statusEl.textContent = "Unable to load marketplace right now.";
  }
}

function renderListings() {
  const query = (document.querySelector("#listing-search")?.value || "").trim().toLowerCase();
  const grid = document.querySelector("#listing-grid");
  if (!grid) return;
  grid.replaceChildren();
  const matches = listings.filter((l) =>
    `${l.make} ${l.model} ${l.location}`.toLowerCase().includes(query));
  if (!matches.length) {
    const empty = document.createElement("p");
    empty.className = "empty-state";
    empty.textContent = query ? "No cars match that search." : "No cars are listed right now.";
    grid.append(empty);
    return;
  }
  for (const l of matches) {
    const card = document.createElement("article");
    card.className = "listing-card";
    const h3 = document.createElement("h3");
    h3.textContent = `${l.year} ${l.make} ${l.model}`;
    const desc = document.createElement("p");
    desc.textContent = l.description;
    const meta = document.createElement("p");
    meta.textContent = `${l.mileage.toLocaleString()} km · ${l.fuelType} · ${l.transmission} · ${l.location}`;
    const price = document.createElement("div");
    price.className = "listing-price";
    price.textContent = `${l.askingPrice} ${l.currency}`;

    const actions = document.createElement("div");
    actions.className = "listing-actions";

    const bookBtn = document.createElement("a");
    bookBtn.href = "#booking";
    bookBtn.className = "primary-button";
    bookBtn.textContent = "Inspect this car";
    bookBtn.addEventListener("click", () => {
      const sel = document.querySelector('#booking-form select[name="vehicleSelection"]');
      if (sel) sel.value = `listing:${l.id}`;
    });

    const msgBtn = document.createElement("button");
    msgBtn.type = "button";
    msgBtn.className = "text-button";
    msgBtn.textContent = "Contact seller";
    msgBtn.addEventListener("click", async () => {
      if (!getAccessToken() || userRole !== "BUYER") {
        window.location.hash = "#booking";
        showMessage(authMessage, "Sign in as a Buyer to contact sellers.", true);
        return;
      }
      try {
        await api(`/api/listings/${l.id}/inquiries`, {
          method: "POST",
          body: JSON.stringify({ message: `Interested in ${l.year} ${l.make} ${l.model}. Can we arrange an inspection?` }),
        });
        showMessage(document.querySelector("#listing-status"), "Inquiry sent to seller!");
        await loadBuyerDashboard(publicGarages);
      } catch (err) {
        showMessage(document.querySelector("#listing-status"), err.message, true);
      }
    });

    actions.append(bookBtn, msgBtn);
    card.append(h3, desc, meta, price, actions);
    grid.append(card);
  }
}

async function searchGarages(latitude, longitude, radiusKm) {
  const msg = document.querySelector("#garage-message");
  const list = document.querySelector("#garage-list");
  const map = document.querySelector("#garage-map");
  try {
    publicGarages = await api(`/api/garages/nearby?latitude=${latitude}&longitude=${longitude}&radiusKm=${radiusKm}`);
    list.replaceChildren();
    if (!publicGarages.length) {
      showMessage(msg, "No approved garages found in that radius.");
    } else {
      showMessage(msg, `Found ${publicGarages.length} verified garage(s).`);
    }
    for (const g of publicGarages) {
      const card = document.createElement("div");
      card.className = "garage-card";
      const title = document.createElement("strong");
      title.textContent = `${g.name} (${g.distanceKm.toFixed(1)} km)`;
      const addr = document.createElement("span");
      addr.textContent = `${g.address} · ${g.phone}`;
      const rating = document.createElement("span");
      rating.textContent = g.reviewCount ? `★ ${g.averageRating.toFixed(1)} (${g.reviewCount} reviews)` : "No reviews yet";
      const reviewsBtn = document.createElement("button");
      reviewsBtn.type = "button";
      reviewsBtn.className = "text-button";
      reviewsBtn.textContent = "Read reviews";
      reviewsBtn.addEventListener("click", () => loadGarageReviews(g));
      card.append(title, addr, rating, reviewsBtn);
      list.append(card);
    }
    if (map) {
      const delta = 0.08;
      map.src = `https://www.openstreetmap.org/export/embed.html?bbox=${longitude - delta},${latitude - delta},${longitude + delta},${latitude + delta}&layer=mapnik&marker=${latitude},${longitude}`;
    }
  } catch (err) {
    showMessage(msg, err.message, true);
  }
}

async function loadGarageReviews(garage) {
  const drawer = document.querySelector("#garage-reviews-drawer");
  const title = document.querySelector("#garage-reviews-title");
  const list = document.querySelector("#garage-reviews-list");
  if (!drawer || !list) return;
  drawer.hidden = false;
  title.textContent = `${garage.name} — Reviews`;
  const data = await api(`/api/garages/${garage.id}/reviews`);
  list.replaceChildren();
  if (!data.reviews?.length) {
    const p = document.createElement("p");
    p.className = "empty-state";
    p.textContent = "No reviews yet.";
    list.append(p);
    return;
  }
  for (const r of data.reviews) {
    const { card } = renderSimpleCard(`${r.buyerName} — ${"★".repeat(r.rating)}`, r.comment || "", null);
    list.append(card);
  }
}

async function checkGatewayHealth() {
  const badge = document.querySelector(".service-status");
  const text = document.querySelector("#service-status");
  try {
    const res = await fetch("/actuator/health");
    const data = await res.json();
    const ok = res.ok && data.status === "UP";
    if (badge) badge.dataset.state = ok ? "online" : "offline";
    if (text) text.textContent = ok ? "All platform services reachable" : "Platform degraded";
  } catch {
    if (badge) badge.dataset.state = "offline";
    if (text) text.textContent = "Gateway unreachable";
  }
}

document.addEventListener("DOMContentLoaded", async () => {
  initThemeToggle();
  initNotificationBell();
  initBuyerHandlers(loadPublicMarketplace);
  initSellerHandlers(loadPublicMarketplace);
  initGarageHandlers();

  document.querySelector("#close-garage-reviews")?.addEventListener("click", () => {
    document.querySelector("#garage-reviews-drawer").hidden = true;
  });
  document.querySelector("#listing-search")?.addEventListener("input", renderListings);
  document.querySelector("#garage-search")?.addEventListener("submit", (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    searchGarages(Number(fd.get("latitude")), Number(fd.get("longitude")), Number(fd.get("radiusKm")));
  });

  for (const id of ["#signout-button", "#seller-signout-button", "#garage-signout-button", "#admin-signout-button"]) {
    document.querySelector(id)?.addEventListener("click", signOut);
  }

  document.querySelector("#register-button")?.addEventListener("click", () => {
    registering = !registering;
    document.querySelector("#role-field").hidden = !registering;
    document.querySelector("#sign-in-button").textContent = registering ? "Create account →" : "Sign in →";
    document.querySelector("#register-button").textContent = registering
      ? "Already have an account? Sign in" : "New here? Create an account";
  });

  authForm?.addEventListener("submit", async (e) => {
    e.preventDefault();
    const fd = new FormData(authForm);
    const email = String(fd.get("email") || "").trim();
    const password = String(fd.get("password") || "");
    const role = String(fd.get("role") || "BUYER");
    try {
      if (registering) {
        await api("/api/auth/register", {
          method: "POST",
          body: JSON.stringify({ email, password, role }),
        });
      }
      const data = await api("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password }),
      });
      setSession(data.accessToken, data.user);
      showMessage(authMessage, `Signed in as ${data.user.email} (${data.user.role}).`);
      await loadRoleWorkspace(data.user.role);
    } catch (err) {
      showMessage(authMessage, err.message, true);
    }
  });

  await Promise.all([
    checkGatewayHealth(),
    loadPublicMarketplace(),
    searchGarages(36.8, 10.18, 50),
  ]);

  if (await refreshSession()) {
    const me = await api("/api/auth/me").catch(() => null);
    if (me?.role) {
      await loadRoleWorkspace(me.role);
    }
  }
});
