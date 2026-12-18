import "@testing-library/jest-dom/vitest";
import { cleanup } from "@testing-library/react";
import { afterAll, afterEach, beforeAll } from "vitest";
import { server } from "./src/shared/test/server";

// React Flow measures nodes with ResizeObserver and transforms with DOMMatrix; jsdom has neither.
// The stubs are intentionally inert: tests check content, not layout.
class ResizeObserverStub {
  observe(): void {
    // no-op: jsdom has no layout to observe
  }
  unobserve(): void {
    // no-op
  }
  disconnect(): void {
    // no-op
  }
}
class DOMMatrixReadOnlyStub {
  m22: number;
  constructor(transform?: string) {
    const scale = /scale\(([1-9.])/.exec(transform ?? "")?.[1];
    this.m22 = scale ? Number(scale) : 1;
  }
}
Object.assign(globalThis, { ResizeObserver: ResizeObserverStub, DOMMatrixReadOnly: DOMMatrixReadOnlyStub });
// cmdk keeps the selected command in view; jsdom has no layout to scroll.
Element.prototype.scrollIntoView = function scrollIntoView() {
  // no-op
};

// Any request without a handler fails the test, so tests never hit a real network by accident.
beforeAll(() => {
  server.listen({ onUnhandledFrame: "error" });
});
afterEach(() => {
  cleanup();
  server.resetHandlers();
});
afterAll(() => {
  server.close();
});
