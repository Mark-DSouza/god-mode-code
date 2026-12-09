/**
 * Cloudflare Turnstile, the challenge widget in front of User creation
 * (ADR-0007).
 *
 * Asked once, by a browser that is nobody yet, just before it becomes someone.
 * Nearly everybody passes invisibly; the widget only shows itself — in the
 * corner, for as long as it takes — when Cloudflare wants an interaction.
 *
 * Unconfigured means no widget in this environment, and no token: the backend
 * is unconfigured there too. Every local and CI build is like that until a
 * widget is provisioned, the same stance sign-in takes (see cognito.ts).
 */

interface Turnstile {
  render(
    container: HTMLElement,
    options: {
      sitekey: string;
      callback: (token: string) => void;
      "error-callback": () => void;
      appearance: "interaction-only";
    },
  ): string;
  remove(widgetId: string): void;
}

declare global {
  interface Window {
    turnstile?: Turnstile;
  }
}

const SCRIPT = "https://challenges.cloudflare.com/turnstile/v0/api.js?render=explicit";

/** A token vouching for this browser, or undefined where no widget is configured. */
export async function turnstileToken(): Promise<string | undefined> {
  const sitekey = import.meta.env.VITE_TURNSTILE_SITE_KEY;
  if (!sitekey) return undefined;

  const turnstile = await load();
  const container = document.createElement("div");
  container.style.cssText = "position:fixed;bottom:1rem;right:1rem;z-index:2147483647";
  document.body.append(container);

  let widgetId: string | undefined;
  try {
    return await new Promise<string>((resolve, reject) => {
      widgetId = turnstile.render(container, {
        sitekey,
        callback: resolve,
        "error-callback": () =>
          reject(new Error("The challenge widget could not vouch for this browser")),
        appearance: "interaction-only",
      });
    });
  } finally {
    if (widgetId !== undefined) turnstile.remove(widgetId);
    container.remove();
  }
}

function load(): Promise<Turnstile> {
  if (window.turnstile) return Promise.resolve(window.turnstile);
  return new Promise((resolve, reject) => {
    const script = document.createElement("script");
    script.src = SCRIPT;
    script.async = true;
    script.onload = () =>
      window.turnstile
        ? resolve(window.turnstile)
        : reject(new Error("The challenge widget did not load"));
    script.onerror = () => reject(new Error("The challenge widget did not load"));
    document.head.append(script);
  });
}
