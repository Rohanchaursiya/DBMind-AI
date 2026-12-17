import { expect } from "@playwright/test";

const MAILPIT = process.env.MAILPIT_URL ?? "http://localhost:8025";

type MessageSummary = { ID: string; Subject: string };

/** Waits for an email to arrive in Mailpit and returns its plain-text body. */
export async function waitForEmail(to: string, subject: string): Promise<string> {
  let id: string | undefined;
  await expect
    .poll(
      async () => {
        const response = await fetch(`${MAILPIT}/api/v1/search?query=${encodeURIComponent(`to:"${to}"`)}`);
        const { messages } = (await response.json()) as { messages: MessageSummary[] };
        id = messages.find((message) => message.Subject === subject)?.ID;
        return id;
      },
      { timeout: 15_000, message: `email "${subject}" to ${to}` },
    )
    .toBeTruthy();
  const message = (await (await fetch(`${MAILPIT}/api/v1/message/${String(id)}`)).json()) as { Text: string };
  return message.Text;
}

export function linkIn(text: string): string {
  const match = /https?:\/\/\S+/.exec(text);
  if (!match) {
    throw new Error(`No link in email:\n${text}`);
  }
  return match[0];
}
