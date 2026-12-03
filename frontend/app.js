const status = document.querySelector(".service-status");
const statusText = document.querySelector("#service-status");
const authForm = document.querySelector("#auth-form");
const authMessage = document.querySelector("#account-message");
const vehicleMessage = document.querySelector("#vehicle-message");
const accountPanel = document.querySelector("#account-panel");
const buyerPanel = document.querySelector("#booking-panel");
const sellerPanel = document.querySelector("#seller-panel");
const garagePanel = document.querySelector("#garage-panel");
const adminPanel = document.querySelector("#admin-panel");
const packageSelect = document.querySelector('#booking-form select[name="packageId"]');
const vehicleSelect = document.querySelector('#booking-form select[name="vehicleSelection"]');
const garageSelect = document.querySelector('#booking-form select[name="garageId"]');
let accessToken = "";
let userRole = "";
let registering = false;
let vehicles = [];
let listings = [];
let pendingListing = null;
let pendingContact = null;
let publicGarages = [];

function showMessage(element, message, isError = false) {
  element.textContent = message;
  element.dataset.state = isError ? "error" : "success";
}

async function refreshSession() {
  const response = await fetch("/api/auth/refresh", {
    method: "POST",
    headers: { Accept: "application/json" },
    credentials: "same-origin",
  });
  if (!response.ok) {
    accessToken = "";
    return false;
  }
  const data = await response.json();
  accessToken = data.accessToken;
  userRole = data.user.role;
  return true;
}

async function api(path, options = {}, retried = false) {
  const headers = new Headers(options.headers || {});
  headers.set("Accept", "application/json");
  if (options.body) headers.set("Content-Type", "application/json");
  if (accessToken) headers.set("Authorization", `Bearer ${accessToken}`);
  const response = await fetch(path, { ...options, headers, credentials: "same-origin" });
  if (response.status === 401 && !retried && accessToken && !path.startsWith("/api/auth/")) {
    const refreshed = await refreshSession();
    if (refreshed) return api(path, options, true);
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    const error = new Error(problem.detail || problem.message || `Request failed (${response.status})`);
    error.status = response.status;
    throw error;
  }
  return response.status === 204 ? null : response.json();
}

function showRolePanel(role) {
  accountPanel.hidden = true;
  buyerPanel.hidden = role !== "BUYER";
  sellerPanel.hidden = role !== "SELLER";
  garagePanel.hidden = role !== "GARAGE";
  adminPanel.hidden = role !== "ADMIN";
  userRole = role;
}

function resetAuthentication() {
  accessToken = "";
  userRole = "";
  pendingListing = null;
  pendingContact = null;
  authForm.reset();
  registering = false;
  document.querySelector("#role-field").hidden = true;
  document.querySelector("#register-button").textContent = "New here? Create an account";
  document.querySelector("#sign-in-button").textContent = "Sign in →";
  buyerPanel.hidden = true;
  sellerPanel.hidden = true;
  garagePanel.hidden = true;
  adminPanel.hidden = true;
  accountPanel.hidden = false;
}

function renderPackages(packages) {
  packageSelect.replaceChildren();
  for (const item of packages) {
    const option = document.createElement("option");
    option.value = item.id;
    option.textContent = `${item.name} — ${item.price}`;
    packageSelect.append(option);
  }
}

function renderListings() {
  const query = document.querySelector("#listing-search").value.trim().toLowerCase();
  const grid = document.querySelector("#listing-grid");
  grid.replaceChildren();
  const matches = listings.filter((listing) =>
    `${listing.make} ${listing.model} ${listing.location}`.toLowerCase().includes(query));
  if (!matches.length) {
    const empty = document.createElement("p");
    empty.className = "empty-state";
    empty.textContent = query ? "No cars match that search." : "No cars are listed right now. Check back soon.";
    grid.append(empty);
    return;
  }
  for (const listing of matches) {
    const card = document.createElement("article");
    card.className = "listing-card";
    const details = document.createElement("div");
    const title = document.createElement("h3");
    title.textContent = `${listing.year} ${listing.make} ${listing.model}`;
    const description = document.createElement("p");
    description.textContent = listing.description;
    const meta = document.createElement("p");
    meta.className = "listing-meta";
    meta.textContent = `${listing.mileage.toLocaleString()} km · ${listing.fuelType} · ${listing.location}`;
    const price = document.createElement("strong");
    price.className = "listing-price";
    price.textContent = `${Number(listing.askingPrice).toLocaleString()} ${listing.currency}`;
    const actions = document.createElement("div");
    actions.className = "listing-actions";
    const inquire = document.createElement("button");
    inquire.className = "text-button";
    inquire.type = "button";
    inquire.textContent = "Contact seller";
    inquire.addEventListener("click", () => contactSeller(listing));
    const inspect = document.createElement("button");
    inspect.className = "primary-button";
    inspect.type = "button";
    inspect.textContent = "Request inspection →";
    inspect.addEventListener("click", () => requestListingInspection(listing));
    actions.append(inquire, inspect);
    details.append(title, description, meta, price, actions);
    card.append(details);
    grid.append(card);
  }
}

async function loadListings() {
  const message = document.querySelector("#listing-status");
  try {
    listings = await api("/api/listings");
    message.textContent = `${listings.length} available ${listings.length === 1 ? "car" : "cars"}`;
    renderListings();
  } catch (error) {
    message.textContent = error.message;
    showMessage(message, error.message, true);
  }
}

function setGarageOptions(garages, selectedId = "") {
  garageSelect.replaceChildren();
  const placeholder = document.createElement("option");
  placeholder.value = "";
  placeholder.textContent = garages.length ? "Choose a verified garage" : "Search for a nearby garage first";
  garageSelect.append(placeholder);
  for (const garage of garages) {
    const option = document.createElement("option");
    option.value = garage.id;
    option.textContent = `${garage.name} — ${garage.distanceKm.toFixed(1)} km`;
    option.selected = String(garage.id) === String(selectedId);
    garageSelect.append(option);
  }
}

async function loadGarages(latitude, longitude, radiusKm = 200) {
  const query = new URLSearchParams({ latitude, longitude, radiusKm });
  const garages = await api(`/api/garages/nearby?${query}`);
  publicGarages = garages;
  setGarageOptions(garages);
  renderGarages(garages, latitude, longitude);
  return garages;
}

function renderGarages(garages, latitude, longitude) {
  const list = document.querySelector("#garage-list");
  const map = document.querySelector("#garage-map");
  list.replaceChildren();
  if (!garages.length) {
    const empty = document.createElement("p");
    empty.className = "empty-state";
    empty.textContent = "No verified garages found in this radius.";
    list.append(empty);
    map.src = `https://www.openstreetmap.org/export/embed.html?bbox=${longitude - 0.1}%2C${latitude - 0.1}%2C${longitude + 0.1}%2C${latitude + 0.1}&layer=mapnik&marker=${latitude}%2C${longitude}`;
    return;
  }
  for (const garage of garages) {
    const card = document.createElement("article");
    card.className = "garage-card";
    const name = document.createElement("strong");
    name.textContent = garage.name;
    const address = document.createElement("span");
    address.textContent = `${garage.address} · ${garage.distanceKm.toFixed(1)} km`;
    const phone = document.createElement("a");
    phone.href = `tel:${garage.phone}`;
    phone.textContent = garage.phone;
    const choose = document.createElement("button");
    choose.className = "text-button";
    choose.type = "button";
    choose.textContent = "Choose for inspection";
    choose.addEventListener("click", () => {
      garageSelect.value = String(garage.id);
      if (!accessToken) {
        showMessage(authMessage, "Create or sign in to a buyer account to request an inspection.");
        document.querySelector("#booking").scrollIntoView({ behavior: "smooth" });
      } else if (userRole !== "BUYER") {
        showMessage(authMessage, "Inspection requests are available with a buyer account.", true);
        document.querySelector("#booking").scrollIntoView({ behavior: "smooth" });
      }
    });
    card.append(name, address, phone, choose);
    list.append(card);
  }
  const points = garages.map((garage) => [garage.longitude, garage.latitude]);
  const longitudes = points.map(([lng]) => lng);
  const latitudes = points.map(([, lat]) => lat);
  const pad = 0.025;
  const bbox = `${Math.min(...longitudes) - pad}%2C${Math.min(...latitudes) - pad}%2C${Math.max(...longitudes) + pad}%2C${Math.max(...latitudes) + pad}`;
  const closest = garages[0];
  map.src = `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${closest.latitude}%2C${closest.longitude}`;
}

function requireBuyer(actionMessage) {
  if (userRole === "BUYER") return true;
  if (accessToken) {
    showMessage(document.querySelector("#listing-status"),
      "This action requires a buyer account. Sign out from your dashboard to switch accounts.", true);
    return false;
  } else {
    showMessage(authMessage, actionMessage);
  }
  document.querySelector("#booking").scrollIntoView({ behavior: "smooth" });
  document.querySelector("#role-field").hidden = false;
  document.querySelector('#auth-form select[name="role"]').value = "BUYER";
  registering = true;
  document.querySelector("#register-button").textContent = "Already have an account? Sign in";
  document.querySelector("#sign-in-button").textContent = "Create buyer account →";
  return false;
}

async function contactSeller(listing) {
  if (!requireBuyer("Create or sign in to a buyer account to contact the seller.")) {
    pendingContact = listing;
    return;
  }
  try {
    await api(`/api/listings/${listing.id}/inquiries`, {
      method: "POST",
      body: JSON.stringify({ message: "I am interested in this car. Please contact me." }),
    });
    showMessage(vehicleMessage, "Your message was sent to the seller.");
  } catch (error) {
    showMessage(vehicleMessage, error.message, true);
  }
}

async function requestListingInspection(listing) {
  pendingListing = listing;
  if (!requireBuyer("Create or sign in to a buyer account to request an inspection.")) return;
  try {
    await loadBuyerData();
    document.querySelector("#booking").scrollIntoView({ behavior: "smooth" });
  } catch (error) {
    showMessage(vehicleMessage, error.message, true);
  }
}

function selectInspectionTarget(value, latitude, longitude) {
  vehicleSelect.value = value;
  const garageForm = document.querySelector("#garage-search");
  garageForm.elements.latitude.value = latitude;
  garageForm.elements.longitude.value = longitude;
  loadGarages(latitude, longitude).then((garages) => {
    setGarageOptions(garages);
    if (!garages.length) showMessage(vehicleMessage, "No verified garages are close enough for this car.", true);
  }).catch((error) => showMessage(vehicleMessage, error.message, true));
}

async function loadBuyerData() {
  const [account, ownVehicles, bookings, packages] = await Promise.all([
    api("/api/auth/me"), api("/api/vehicles"), api("/api/bookings"), api("/api/packages"),
  ]);
  if (account.role !== "BUYER") throw new Error("This section requires a buyer account.");
  vehicles = ownVehicles;
  renderPackages(packages);
  vehicleSelect.replaceChildren();
  for (const vehicle of vehicles) {
    const option = document.createElement("option");
    option.value = `vehicle:${vehicle.id}`;
    option.textContent = `${vehicle.manufacturingYear} ${vehicle.make} ${vehicle.model}`;
    vehicleSelect.append(option);
  }
  appendListingOptions();
  document.querySelector("#saved-vehicles").hidden = vehicles.length === 0 && listings.length === 0;
  renderBookings(bookings);
  if (pendingListing) {
    selectInspectionTarget(`listing:${pendingListing.id}`, pendingListing.latitude, pendingListing.longitude);
  }
}

function appendListingOptions() {
  for (const listing of listings) {
    const option = document.createElement("option");
    option.value = `listing:${listing.id}`;
    option.textContent = `${listing.year} ${listing.make} ${listing.model} (marketplace)`;
    vehicleSelect.append(option);
  }
}

function renderBookings(bookings) {
  const container = document.querySelector("#request-list");
  container.replaceChildren();
  const heading = document.createElement("h4");
  heading.textContent = "Your requests";
  container.append(heading);
  if (!bookings.length) {
    const empty = document.createElement("p");
    empty.className = "empty-state";
    empty.textContent = "Your inspection requests will appear here.";
    container.append(empty);
    return;
  }
  for (const booking of bookings) {
    const card = document.createElement("article");
    card.className = "request-card";
    const details = document.createElement("div");
    const title = document.createElement("strong");
    title.textContent = `${booking.make} ${booking.model} · ${booking.packageName}`;
    const date = document.createElement("small");
    date.textContent = `${new Date(booking.preferredAt).toLocaleString()} · ${booking.garageName}`;
    details.append(title, date);
    const state = document.createElement("span");
    state.className = "status-pill";
    state.textContent = booking.status.replaceAll("_", " ");
    card.append(details, state);
    if (["CREATED", "PENDING_SELLER_CONFIRMATION", "PENDING_ASSIGNMENT"].includes(booking.status)) {
      const cancel = document.createElement("button");
      cancel.className = "cancel-request";
      cancel.type = "button";
      cancel.textContent = "Cancel request";
      cancel.addEventListener("click", async () => {
        try {
          await api(`/api/bookings/${booking.id}/cancel`, { method: "POST" });
          await loadBuyerData();
        } catch (error) {
          showMessage(vehicleMessage, error.message, true);
        }
      });
      card.append(cancel);
    }
    container.append(card);
  }
}

async function loadSellerData() {
  const [account, ownVehicles, ownListings, inquiries] = await Promise.all([
    api("/api/auth/me"), api("/api/vehicles"), api("/api/listings/mine"), api("/api/seller/inquiries"),
  ]);
  if (account.role !== "SELLER") throw new Error("This section requires a seller account.");
  vehicles = ownVehicles;
  const select = document.querySelector('#seller-listing-form select[name="vehicleId"]');
  select.replaceChildren();
  for (const vehicle of vehicles) {
    const option = document.createElement("option");
    option.value = vehicle.id;
    option.textContent = `${vehicle.manufacturingYear} ${vehicle.make} ${vehicle.model}`;
    select.append(option);
  }
  renderSellerListings(ownListings);
  renderSellerInquiries(inquiries);
}

function renderSellerListings(items) {
  const container = document.querySelector("#seller-listings");
  container.replaceChildren();
  const heading = document.createElement("h4");
  heading.textContent = "Your listings";
  container.append(heading);
  for (const item of items) {
    const card = document.createElement("article");
    card.className = "request-card";
    card.textContent = `${item.make} ${item.model} · ${item.askingPrice} ${item.currency} · ${item.status}`;
    container.append(card);
  }
}

function renderSellerInquiries(items) {
  const container = document.querySelector("#seller-inquiries");
  container.replaceChildren();
  const heading = document.createElement("h4");
  heading.textContent = "Buyer messages";
  container.append(heading);
  for (const item of items) {
    const card = document.createElement("article");
    card.className = "request-card";
    const message = document.createElement("span");
    message.textContent = `${item.make} ${item.model} · ${item.buyerEmail} — ${item.message}`;
    card.append(message);
    if (item.status === "NEW") {
      for (const nextStatus of ["ACCEPTED", "DECLINED"]) {
        const button = document.createElement("button");
        button.className = "text-button";
        button.type = "button";
        button.textContent = nextStatus === "ACCEPTED" ? "Accept" : "Decline";
        button.addEventListener("click", async () => {
          try {
            await api(`/api/seller/inquiries/${item.id}`, {
              method: "PATCH", body: JSON.stringify({ status: nextStatus }),
            });
            await loadSellerData();
          } catch (error) {
            showMessage(document.querySelector("#seller-message"), error.message, true);
          }
        });
        card.append(button);
      }
    }
    container.append(card);
  }
}

async function loadGarageAccount() {
  const account = await api("/api/auth/me");
  if (account.role !== "GARAGE") throw new Error("This section requires a garage account.");
  const applicationState = document.querySelector("#garage-application-state");
  const applicationForm = document.querySelector("#garage-application-form");
  const bookingList = document.querySelector("#garage-bookings");
  try {
    const garage = await api("/api/garages/mine");
    applicationForm.hidden = true;
    applicationState.textContent = `Application status: ${garage.status.toLowerCase()}.`;
    bookingList.hidden = garage.status !== "APPROVED";
    if (garage.status === "APPROVED") await loadGarageBookings();
  } catch (error) {
    if (error.status !== 404) throw error;
    applicationForm.hidden = false;
    applicationState.textContent = "Submit your garage details for verification.";
    bookingList.hidden = true;
  }
}

async function loadGarageBookings() {
  const container = document.querySelector("#garage-bookings");
  const requests = await api("/api/garage/bookings");
  container.replaceChildren();
  const heading = document.createElement("h4");
  heading.textContent = "Inspection requests";
  container.append(heading);
  if (!requests.length) {
    const empty = document.createElement("p");
    empty.className = "empty-state";
    empty.textContent = "No inspection requests yet.";
    container.append(empty);
    return;
  }
  for (const request of requests) {
    const card = document.createElement("article");
    card.className = "request-card";
    const details = document.createElement("span");
    details.textContent = `${request.make} ${request.model} · ${new Date(request.preferredAt).toLocaleString()}`;
    const state = document.createElement("span");
    state.className = "status-pill";
    state.textContent = request.status.replaceAll("_", " ");
    card.append(details, state);
    if (request.status === "PENDING_ASSIGNMENT") {
      for (const decision of ["accept", "reject"]) {
        const button = document.createElement("button");
        button.className = "text-button";
        button.type = "button";
        button.textContent = decision === "accept" ? "Confirm appointment" : "Decline";
        button.addEventListener("click", async () => {
          try {
            await api(`/api/garage/bookings/${request.id}/${decision}`, { method: "POST" });
            await loadGarageBookings();
          } catch (error) {
            showMessage(document.querySelector("#garage-account-message"), error.message, true);
          }
        });
        card.append(button);
      }
    }
    container.append(card);
  }
}

async function loadAdminData() {
  const account = await api("/api/auth/me");
  if (account.role !== "ADMIN") throw new Error("This section requires an administrator account.");
  const container = document.querySelector("#pending-garages");
  const garages = await api("/api/admin/garages/pending");
  container.replaceChildren();
  const heading = document.createElement("h4");
  heading.textContent = "Pending garage applications";
  container.append(heading);
  if (!garages.length) {
    const empty = document.createElement("p");
    empty.className = "empty-state";
    empty.textContent = "No garage applications are waiting for review.";
    container.append(empty);
    return;
  }
  for (const garage of garages) {
    const card = document.createElement("article");
    card.className = "request-card";
    const details = document.createElement("span");
    details.textContent = `${garage.name} · ${garage.address} · ${garage.phone}`;
    card.append(details);
    for (const nextStatus of ["APPROVED", "REJECTED"]) {
      const button = document.createElement("button");
      button.className = "text-button";
      button.type = "button";
      button.textContent = nextStatus === "APPROVED" ? "Approve" : "Reject";
      button.addEventListener("click", async () => {
        try {
          await api(`/api/admin/garages/${garage.id}/status`, {
            method: "PATCH", body: JSON.stringify({ status: nextStatus }),
          });
          await loadAdminData();
        } catch (error) {
          showMessage(document.querySelector("#admin-message"), error.message, true);
        }
      });
      card.append(button);
    }
    container.append(card);
  }
}

async function authenticate(email, password) {
  const creatingAccount = registering;
  const auth = await api("/api/auth/login", {
    method: "POST",
    body: JSON.stringify({ email, password }),
  });
  accessToken = auth.accessToken;
  const account = auth.user;
  showRolePanel(account.role);
  if (account.role === "BUYER") await loadBuyerData();
  if (account.role === "SELLER") await loadSellerData();
  if (account.role === "GARAGE") await loadGarageAccount();
  if (account.role === "ADMIN") await loadAdminData();
  registering = false;
  document.querySelector("#role-field").hidden = true;
  document.querySelector("#register-button").textContent = "Sign out";
  document.querySelector("#sign-in-button").textContent = "Sign in →";
  authForm.elements.password.value = "";
  showMessage(authMessage, `${creatingAccount ? "Account created" : "Signed in"} as ${account.role.toLowerCase()}.`);
}

authForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = new FormData(authForm);
  const email = form.get("email").trim().toLowerCase();
  const password = form.get("password");
  try {
    if (registering) {
      await api("/api/auth/register", {
        method: "POST",
        body: JSON.stringify({ email, password, role: form.get("role") }),
      });
      await authenticate(email, password);
    } else {
      await authenticate(email, password);
    }
    if (pendingContact && userRole === "BUYER") await contactSeller(pendingContact);
  } catch (error) {
    resetAuthentication();
    showMessage(authMessage, error.message || "Sign-in failed.", true);
  }
});

document.querySelector("#register-button").addEventListener("click", async () => {
  if (accessToken) {
    await fetch("/api/auth/logout", { method: "POST", credentials: "same-origin" }).catch(() => {});
    resetAuthentication();
    showMessage(authMessage, "Signed out.");
    return;
  }
  registering = !registering;
  document.querySelector("#role-field").hidden = !registering;
  document.querySelector("#register-button").textContent = registering
    ? "Already have an account? Sign in" : "New here? Create an account";
  document.querySelector("#sign-in-button").textContent = registering ? "Create account →" : "Sign in →";
});

function vehiclePayload(form) {
  const vehicle = Object.fromEntries(new FormData(form).entries());
  vehicle.manufacturingYear = Number(vehicle.manufacturingYear);
  vehicle.mileage = Number(vehicle.mileage);
  vehicle.latitude = vehicle.latitude === "" ? null : Number(vehicle.latitude);
  vehicle.longitude = vehicle.longitude === "" ? null : Number(vehicle.longitude);
  vehicle.vin = vehicle.vin.trim() || null;
  return vehicle;
}

document.querySelector("#vehicle-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    await api("/api/vehicles", { method: "POST", body: JSON.stringify(vehiclePayload(event.currentTarget)) });
    event.currentTarget.reset();
    showMessage(vehicleMessage, "Vehicle saved to your account.");
    await loadBuyerData();
  } catch (error) {
    showMessage(vehicleMessage, error.message, true);
  }
});

document.querySelector("#booking-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = new FormData(event.currentTarget);
  const [targetType, targetId] = form.get("vehicleSelection").split(":");
  try {
    await api("/api/bookings", {
      method: "POST",
      body: JSON.stringify({
        vehicleId: targetType === "vehicle" ? Number(targetId) : null,
        listingId: targetType === "listing" ? Number(targetId) : null,
        packageId: Number(form.get("packageId")),
        garageId: Number(form.get("garageId")),
        preferredAt: new Date(form.get("preferredAt")).toISOString(),
      }),
    });
    event.currentTarget.reset();
    showMessage(vehicleMessage, "Inspection request created.");
    await loadBuyerData();
  } catch (error) {
    showMessage(vehicleMessage, error.message, true);
  }
});

document.querySelector("#seller-vehicle-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  try {
    await api("/api/vehicles", { method: "POST", body: JSON.stringify(vehiclePayload(event.currentTarget)) });
    event.currentTarget.reset();
    showMessage(document.querySelector("#seller-message"), "Vehicle saved. You can now publish it.");
    await loadSellerData();
  } catch (error) {
    showMessage(document.querySelector("#seller-message"), error.message, true);
  }
});

document.querySelector("#seller-listing-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = new FormData(event.currentTarget);
  try {
    await api("/api/listings", {
      method: "POST",
      body: JSON.stringify({
        vehicleId: Number(form.get("vehicleId")),
        askingPrice: Number(form.get("askingPrice")),
        currency: form.get("currency").toUpperCase(),
        description: form.get("description"),
      }),
    });
    event.currentTarget.reset();
    showMessage(document.querySelector("#seller-message"), "Your car is now listed in the marketplace.");
    await Promise.all([loadSellerData(), loadListings()]);
  } catch (error) {
    showMessage(document.querySelector("#seller-message"), error.message, true);
  }
});

document.querySelector("#garage-search").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = new FormData(event.currentTarget);
  const latitude = Number(form.get("latitude"));
  const longitude = Number(form.get("longitude"));
  try {
    const garages = await loadGarages(latitude, longitude, Number(form.get("radiusKm")));
    showMessage(document.querySelector("#garage-message"),
      `${garages.length} verified ${garages.length === 1 ? "garage" : "garages"} found.`);
  } catch (error) {
    showMessage(document.querySelector("#garage-message"), error.message, true);
  }
});

document.querySelector("#garage-application-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const form = Object.fromEntries(new FormData(event.currentTarget).entries());
  form.latitude = Number(form.latitude);
  form.longitude = Number(form.longitude);
  try {
    await api("/api/garages/applications", { method: "POST", body: JSON.stringify(form) });
    showMessage(document.querySelector("#garage-account-message"),
      "Application submitted. Your garage will appear after verification.");
    await loadGarageAccount();
  } catch (error) {
    showMessage(document.querySelector("#garage-account-message"), error.message, true);
  }
});

for (const id of ["signout-button", "seller-signout-button", "garage-signout-button", "admin-signout-button"]) {
  document.querySelector(`#${id}`).addEventListener("click", async () => {
    await fetch("/api/auth/logout", { method: "POST", credentials: "same-origin" }).catch(() => {});
    resetAuthentication();
    showMessage(authMessage, "Signed out.");
  });
}

document.querySelector("#listing-search").addEventListener("input", renderListings);
vehicleSelect.addEventListener("change", () => {
  const [type, id] = vehicleSelect.value.split(":");
  const vehicle = type === "vehicle" ? vehicles.find((item) => item.id === Number(id)) : listings.find((item) => item.id === Number(id));
  if (vehicle?.latitude != null && vehicle?.longitude != null) {
    loadGarages(vehicle.latitude, vehicle.longitude).catch((error) => showMessage(vehicleMessage, error.message, true));
  }
});

loadListings();
document.querySelector("#garage-search").requestSubmit();

fetch("/actuator/health", { headers: { Accept: "application/json" } })
  .then((response) => {
    if (!response.ok) throw new Error(`Health check returned ${response.status}`);
    return response.json();
  })
  .then((health) => {
    const online = health.status === "UP";
    status.dataset.state = online ? "online" : "offline";
    statusText.textContent = online ? "Gateway online" : "Gateway unavailable";
  })
  .catch(() => {
    status.dataset.state = "offline";
    statusText.textContent = "Gateway unavailable";
  });
