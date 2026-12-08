const STORAGE_KEY = "quick-actions-web-dashboard";
const ACTIONS = [
  {
    id: "volume",
    title: "Volume",
    subtitle: "Adjusts your phone's media volume.",
    icon: "♫",
  },
  {
    id: "brightness",
    title: "Brightness",
    subtitle: "Adjusts your phone's screen brightness.",
    icon: "☼",
  },
  {
    id: "wifi",
    title: "Wi-Fi",
    subtitle: "Opens your device's connectivity controls.",
    icon: "⌁",
  },
  {
    id: "bluetooth",
    title: "Bluetooth",
    subtitle: "Opens your device's Bluetooth settings.",
    icon: "ᛒ",
  },
  {
    id: "flashlight",
    title: "Flashlight",
    subtitle: "Controls your device's flashlight.",
    icon: "ϟ",
  },
  {
    id: "do-not-disturb",
    title: "Do Not Disturb",
    subtitle: "Controls your device's interruption settings.",
    icon: "◐",
  },
  {
    id: "apps",
    title: "Your apps",
    subtitle: "Save websites for one-tap access in your browser.",
    icon: "▦",
  },
];

const elements = {
  grid: document.querySelector("#action-grid"),
  summary: document.querySelector("#dashboard-summary"),
  edit: document.querySelector("#edit-dashboard"),
  dialog: document.querySelector("#customize-dialog"),
  close: document.querySelector("#close-dialog"),
  cancel: document.querySelector("#cancel-dialog"),
  form: document.querySelector("#customize-form"),
  options: document.querySelector("#action-options"),
  bookmarks: document.querySelector("#bookmark-list"),
  title: document.querySelector("#shortcut-title"),
  url: document.querySelector("#shortcut-url"),
  add: document.querySelector("#add-shortcut"),
  notice: document.querySelector("#notice"),
};

let noticeTimer;

function isHttpUrl(value) {
  try {
    const url = new URL(value);
    return url.protocol === "https:" || url.protocol === "http:";
  } catch {
    return false;
  }
}

function loadConfig() {
  const defaultConfig = {
    visibleActions: ACTIONS.map(({ id }) => id),
    bookmarks: [],
  };

  let saved;
  try {
    saved = window.localStorage.getItem(STORAGE_KEY);
  } catch {
    showNotice("This browser does not allow local storage. Dashboard changes won't be saved.");
    return defaultConfig;
  }

  if (saved === null) return defaultConfig;

  try {
    const parsed = JSON.parse(saved);
    return {
      visibleActions: Array.isArray(parsed.visibleActions)
        ? [...new Set(parsed.visibleActions.filter((id) => ACTIONS.some((action) => action.id === id)))]
        : defaultConfig.visibleActions,
      bookmarks: Array.isArray(parsed.bookmarks)
        ? parsed.bookmarks.filter(
          (bookmark) =>
            bookmark &&
            typeof bookmark.title === "string" &&
            typeof bookmark.url === "string" &&
            isHttpUrl(bookmark.url),
        ).slice(0, 20)
        : defaultConfig.bookmarks,
    };
  } catch {
    showNotice("Saved dashboard settings couldn't be read; defaults were loaded.");
    return defaultConfig;
  }
}
let config = loadConfig();
let draft;

function showNotice(message) {
  elements.notice.textContent = message;
  elements.notice.classList.add("visible");
  window.clearTimeout(noticeTimer);
  noticeTimer = window.setTimeout(() => elements.notice.classList.remove("visible"), 3400);
}

function makeElement(tag, className, text) {
  const element = document.createElement(tag);
  if (className) element.className = className;
  if (text !== undefined) element.textContent = text;
  return element;
}

function persistConfig() {
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(config));
  } catch {
    showNotice("Browser storage failed. Changes will last only until you close this page.");
  }
}

function makeCard({ title, subtitle, icon, status }) {
  const card = makeElement("article", "action-card");
  const top = makeElement("div", "card-top");
  const iconBubble = makeElement("span", "card-icon", icon);
  iconBubble.setAttribute("aria-hidden", "true");
  top.append(iconBubble);
  if (status) top.append(makeElement("span", "status", status));
  card.append(top, makeElement("h2", "card-title", title), makeElement("p", "card-subtitle", subtitle));
  return card;
}

function renderAppsCard() {
  const card = makeCard({
    ...ACTIONS.find(({ id }) => id === "apps"),
    subtitle: config.bookmarks.length
      ? `${config.bookmarks.length} web shortcut${config.bookmarks.length === 1 ? "" : "s"}`
      : "Save websites for one-tap access in your browser.",
  });
  const links = makeElement("div", "web-links");

  if (config.bookmarks.length === 0) {
    links.append(makeElement("span", "unavailable", "Add a web shortcut in Edit"));
  } else {
    for (const bookmark of config.bookmarks.slice(0, 3)) {
      const link = makeElement("a", "web-link", bookmark.title);
      link.href = bookmark.url;
      link.target = "_blank";
      link.rel = "noopener noreferrer";
      links.append(link);
    }
    if (config.bookmarks.length > 3) {
      links.append(makeElement("span", "web-link-more", `+${config.bookmarks.length - 3} more`));
    }
  }

  const manage = makeElement("button", "manage-links", "Manage shortcuts");
  manage.type = "button";
  manage.addEventListener("click", openDialog);
  links.append(manage);
  card.append(links);
  return card;
}

function renderDashboard() {
  elements.grid.replaceChildren();
  const visibleActions = ACTIONS.filter(({ id }) => config.visibleActions.includes(id));

  elements.summary.textContent = config.bookmarks.length
    ? `${config.bookmarks.length} web shortcut${config.bookmarks.length === 1 ? "" : "s"} saved · Choose what appears here.`
    : "Choose the controls and web shortcuts you use most.";

  if (visibleActions.length === 0) {
    const empty = makeElement("article", "action-card empty-card");
    empty.append(
      makeElement("h2", "card-title", "No actions shown"),
      makeElement("p", "card-subtitle", "Add the controls you want to your dashboard."),
    );
    const choose = makeElement("button", "button button-primary", "Choose actions");
    choose.type = "button";
    choose.addEventListener("click", openDialog);
    empty.append(choose);
    elements.grid.append(empty);
    return;
  }

  for (const action of visibleActions) {
    if (action.id === "apps") {
      elements.grid.append(renderAppsCard());
      continue;
    }
    const card = makeCard({
      ...action,
      status: "Android app only",
    });
    card.append(makeElement("span", "unavailable", "Use the Android app for this control"));
    elements.grid.append(card);
  }
}

function renderEditor() {
  elements.options.replaceChildren();
  for (const action of ACTIONS) {
    const label = makeElement("label", "option-row");
    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.checked = draft.visibleActions.includes(action.id);
    checkbox.dataset.action = action.id;
    label.append(checkbox, makeElement("span", "", action.title));
    if (action.id !== "apps") label.append(makeElement("span", "option-hint", "Android app only"));
    elements.options.append(label);
  }

  elements.bookmarks.replaceChildren();
  if (draft.bookmarks.length === 0) {
    elements.bookmarks.append(makeElement("p", "field-help", "No web shortcuts added yet."));
    return;
  }
  for (const [index, bookmark] of draft.bookmarks.entries()) {
    const row = makeElement("div", "bookmark-row");
    row.append(makeElement("span", "bookmark-name", bookmark.title));
    row.append(makeElement("span", "bookmark-url", bookmark.url));
    const remove = makeElement("button", "remove-shortcut", "Remove");
    remove.type = "button";
    remove.setAttribute("aria-label", `Remove ${bookmark.title}`);
    remove.addEventListener("click", () => {
      draft.bookmarks.splice(index, 1);
      renderEditor();
    });
    row.append(remove);
    elements.bookmarks.append(row);
  }
}

function openDialog() {
  draft = {
    visibleActions: [...config.visibleActions],
    bookmarks: config.bookmarks.map((bookmark) => ({ ...bookmark })),
  };
  renderEditor();
  elements.dialog.showModal();
}

function closeDialog() {
  elements.dialog.close();
}

elements.edit.addEventListener("click", openDialog);
elements.close.addEventListener("click", closeDialog);
elements.cancel.addEventListener("click", closeDialog);

elements.options.addEventListener("change", (event) => {
  const checkbox = event.target.closest("input[data-action]");
  if (!checkbox) return;

  if (checkbox.checked && !draft.visibleActions.includes(checkbox.dataset.action)) {
    draft.visibleActions.push(checkbox.dataset.action);
  } else if (!checkbox.checked) {
    draft.visibleActions = draft.visibleActions.filter((id) => id !== checkbox.dataset.action);
  }
});

elements.add.addEventListener("click", () => {
  const title = elements.title.value.trim();
  const url = elements.url.value.trim();

  if (!title || !isHttpUrl(url)) {
    showNotice("Enter a name and a valid http:// or https:// web address.");
    return;
  }
  if (draft.bookmarks.length >= 20) {
    showNotice("You can save up to 20 web shortcuts.");
    return;
  }
  draft.bookmarks.push({ title, url: new URL(url).href });
  elements.title.value = "";
  elements.url.value = "";
  renderEditor();
  elements.title.focus();
});

elements.form.addEventListener("submit", (event) => {
  event.preventDefault();
  config = draft;
  persistConfig();
  renderDashboard();
  closeDialog();
});

renderDashboard();
