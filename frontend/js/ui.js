export function showMessage(element, message, isError = false) {
  if (!element) return;
  element.textContent = message;
  element.dataset.state = isError ? "error" : "success";
}

export function initThemeToggle() {
  const root = document.documentElement;
  const saved = localStorage.getItem("autoinspect_theme");
  if (saved === "dark" || saved === "light") {
    root.dataset.theme = saved;
  }
  const btn = document.querySelector("#theme-toggle");
  btn?.addEventListener("click", () => {
    const next = root.dataset.theme === "dark" ? "light" : "dark";
    root.dataset.theme = next;
    localStorage.setItem("autoinspect_theme", next);
  });
}

export function renderBarChartSvg(title, entries) {
  const svgNS = "http://www.w3.org/2000/svg";
  const max = Math.max(1, ...entries.map(([, v]) => Number(v) || 0));
  const rowH = 22;
  const height = Math.max(40, entries.length * rowH + 10);
  const svg = document.createElementNS(svgNS, "svg");
  svg.setAttribute("viewBox", `0 0 280 ${height}`);
  svg.setAttribute("class", "svg-chart");
  svg.setAttribute("aria-label", title);

  entries.forEach(([label, raw], idx) => {
    const val = Number(raw) || 0;
    const y = idx * rowH + 4;
    const barW = Math.round((val / max) * 140);

    const text = document.createElementNS(svgNS, "text");
    text.setAttribute("x", "0");
    text.setAttribute("y", String(y + 12));
    text.setAttribute("font-size", "9");
    text.setAttribute("fill", "currentColor");
    text.textContent = label.slice(0, 18);

    const rect = document.createElementNS(svgNS, "rect");
    rect.setAttribute("x", "110");
    rect.setAttribute("y", String(y + 2));
    rect.setAttribute("width", String(Math.max(2, barW)));
    rect.setAttribute("height", "12");
    rect.setAttribute("rx", "3");
    rect.setAttribute("fill", "#88ae45");

    const countText = document.createElementNS(svgNS, "text");
    countText.setAttribute("x", String(115 + Math.max(2, barW)));
    countText.setAttribute("y", String(y + 12));
    countText.setAttribute("font-size", "9");
    countText.setAttribute("fill", "currentColor");
    countText.textContent = String(val);

    svg.append(text, rect, countText);
  });
  return svg;
}

export function renderSimpleCard(title, subtitle, statusText) {
  const card = document.createElement("article");
  card.className = "request-card";
  const info = document.createElement("div");
  const strong = document.createElement("strong");
  strong.textContent = title;
  const small = document.createElement("small");
  small.textContent = subtitle;
  info.append(strong, small);

  const actions = document.createElement("div");
  actions.className = "card-actions";
  if (statusText) {
    const pill = document.createElement("span");
    pill.className = "status-pill";
    pill.textContent = statusText;
    actions.append(pill);
  }
  card.append(info, actions);
  return { card, actions };
}
