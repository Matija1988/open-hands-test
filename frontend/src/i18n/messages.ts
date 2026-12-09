import { de } from "./de";
import { en } from "./en";
import type { MessageKey } from "./en";
import { hr } from "./hr";
import type { Language } from "./languages";

export type { MessageKey };

export const MESSAGES: Record<Language, Record<MessageKey, string>> = { EN: en, HR: hr, DE: de };

export function interpolate(template: string, values?: Record<string, string | number>): string {
  if (!values) return template;
  return template.replace(/\{(\w+)\}/g, (match, key: string) =>
    key in values ? String(values[key]) : match,
  );
}

export function translate(
  language: Language,
  key: MessageKey,
  values?: Record<string, string | number>,
): string {
  // A stale or unknown stored language must not take the page down; fall back to English.
  const dictionary = MESSAGES[language] ?? MESSAGES.EN;
  return interpolate(dictionary[key] ?? MESSAGES.EN[key] ?? key, values);
}
