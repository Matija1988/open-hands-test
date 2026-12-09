export const LANGUAGES = [
  { code: "EN", label: "English", locale: "en" },
  { code: "HR", label: "Hrvatski", locale: "hr" },
  { code: "DE", label: "Deutsch", locale: "de" },
] as const;

export type Language = (typeof LANGUAGES)[number]["code"];

export const DEFAULT_LANGUAGE: Language = "EN";

export function isLanguage(value: unknown): value is Language {
  return LANGUAGES.some((language) => language.code === value);
}

export function localeOf(language: Language): string {
  return LANGUAGES.find((candidate) => candidate.code === language)?.locale ?? "en";
}
