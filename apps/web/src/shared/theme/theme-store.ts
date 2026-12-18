export type Theme = "light" | "dark";

/** Keep in sync with the inline script in index.html, which applies the theme before first paint. */
export const THEME_STORAGE_KEY = "dbmind.theme";

const DARK_QUERY = "(prefers-color-scheme: dark)";

const listeners = new Set<() => void>();
let current: Theme = resolve();
let listening = false;

function stored(): Theme | undefined {
  try {
    const value = localStorage.getItem(THEME_STORAGE_KEY);
    return value === "light" || value === "dark" ? value : undefined;
  } catch {
    return undefined; // storage can be unavailable (privacy modes); fall back to the system
  }
}

function system(): Theme {
  return typeof matchMedia === "function" && matchMedia(DARK_QUERY).matches ? "dark" : "light";
}

/** The user's choice on this device, or the operating system's until they make one. */
function resolve(): Theme {
  return stored() ?? system();
}

/** Puts the theme on <html>. Colour transitions are paused for a frame, so nothing fades unevenly. */
function apply(theme: Theme) {
  const root = document.documentElement;
  const pause = document.createElement("style");
  pause.textContent = "*,*::before,*::after{transition:none!important}";
  document.head.appendChild(pause);
  root.classList.toggle("dark", theme === "dark");
  root.style.colorScheme = theme;
  // Force a style recalculation before transitions come back. (React Flow and native controls
  // follow color-scheme through CSS light-dark(), so they switch with it.)
  root.getBoundingClientRect();
  requestAnimationFrame(() => {
    pause.remove();
  });
}

function update(next: Theme) {
  if (next === current && document.documentElement.classList.contains("dark") === (next === "dark")) return;
  current = next;
  apply(next);
  listeners.forEach((listener) => {
    listener();
  });
}

function onSystemChange() {
  if (stored() === undefined) update(system()); // follow the system only until the user chooses
}

function onStorage(event: StorageEvent) {
  if (event.key === THEME_STORAGE_KEY || event.key === null) update(resolve()); // another tab chose
}

export function getTheme(): Theme {
  return current;
}

/** Remembers the choice on this device and applies it. */
export function setTheme(theme: Theme) {
  try {
    localStorage.setItem(THEME_STORAGE_KEY, theme);
  } catch {
    // not remembered, but still applied for this visit
  }
  update(theme);
}

export function toggleTheme() {
  setTheme(current === "dark" ? "light" : "dark");
}

export function subscribe(listener: () => void): () => void {
  listeners.add(listener);
  if (!listening) {
    listening = true;
    if (typeof matchMedia === "function") matchMedia(DARK_QUERY).addEventListener("change", onSystemChange);
    window.addEventListener("storage", onStorage);
  }
  return () => {
    listeners.delete(listener);
    if (listeners.size === 0 && listening) {
      listening = false;
      if (typeof matchMedia === "function")
        matchMedia(DARK_QUERY).removeEventListener("change", onSystemChange);
      window.removeEventListener("storage", onStorage);
    }
  };
}

/** Re-reads storage and the system; for start-up and tests. */
export function syncTheme() {
  update(resolve());
}
