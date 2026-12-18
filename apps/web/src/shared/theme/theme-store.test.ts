import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

/** A matchMedia whose "prefers dark" answer the test controls. */
function systemPrefers(dark: boolean) {
  const listeners = new Set<() => void>();
  const query = {
    matches: dark,
    addEventListener: (_: string, listener: () => void) => listeners.add(listener),
    removeEventListener: (_: string, listener: () => void) => listeners.delete(listener),
  };
  vi.stubGlobal("matchMedia", () => query);
  return {
    change(nowDark: boolean) {
      query.matches = nowDark;
      listeners.forEach((listener) => {
        listener();
      });
    },
  };
}

/** A fresh copy of the store, as on page load. */
async function load() {
  vi.resetModules();
  return import("./theme-store");
}

const html = document.documentElement;

beforeEach(() => {
  localStorage.clear();
  html.className = "";
  html.style.colorScheme = "";
});

afterEach(() => {
  vi.unstubAllGlobals();
});

describe("theme", () => {
  it("follows the operating system until the user chooses", async () => {
    const system = systemPrefers(true);
    const store = await load();
    const unsubscribe = store.subscribe(() => undefined);

    expect(store.getTheme()).toBe("dark");
    system.change(false);
    expect(store.getTheme()).toBe("light");
    expect(html.classList.contains("dark")).toBe(false);

    store.setTheme("dark");
    system.change(false);
    expect(store.getTheme()).toBe("dark"); // the choice wins from now on
    unsubscribe();
  });

  it("remembers the choice on this device and applies it to the page", async () => {
    systemPrefers(false);
    const store = await load();

    store.toggleTheme();

    expect(localStorage.getItem(store.THEME_STORAGE_KEY)).toBe("dark");
    expect(html.classList.contains("dark")).toBe(true);
    expect(html.style.colorScheme).toBe("dark");
    expect((await load()).getTheme()).toBe("dark"); // next visit
  });

  it("switches when another tab chooses", async () => {
    systemPrefers(false);
    const store = await load();
    const listener = vi.fn();
    const unsubscribe = store.subscribe(listener);

    localStorage.setItem(store.THEME_STORAGE_KEY, "dark");
    window.dispatchEvent(new StorageEvent("storage", { key: store.THEME_STORAGE_KEY }));

    expect(store.getTheme()).toBe("dark");
    expect(listener).toHaveBeenCalled();
    unsubscribe();
  });

  it("ignores a stored value it does not know", async () => {
    systemPrefers(true);
    localStorage.setItem("dbmind.theme", "sepia");

    expect((await load()).getTheme()).toBe("dark");
  });

  it("uses the same key as the script that applies the theme before first paint", async () => {
    const { THEME_STORAGE_KEY } = await load();
    const indexHtml = readFileSync(resolve(__dirname, "../../../index.html"), "utf8");

    expect(indexHtml).toContain(`localStorage.getItem("${THEME_STORAGE_KEY}")`);
  });
});
