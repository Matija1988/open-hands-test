import type { MessageKey } from "./i18n/messages";

/**
 * Typefaces a sender can choose. The ids must match CardFont on the server, which rejects anything
 * else; the class names below are the only place a font reaches CSS, so no sender input is ever
 * turned into a font-family.
 */
export const CARD_FONTS = [
  { id: "ELEGANT" },
  { id: "SCRIPT" },
  { id: "FESTIVE" },
  { id: "HANDWRITTEN" },
] as const;

export type CardFont = (typeof CARD_FONTS)[number]["id"];

export const FONT_KEYS: Record<CardFont, { name: MessageKey }> = {
  ELEGANT: { name: "font.ELEGANT.name" },
  SCRIPT: { name: "font.SCRIPT.name" },
  FESTIVE: { name: "font.FESTIVE.name" },
  HANDWRITTEN: { name: "font.HANDWRITTEN.name" },
};

const FALLBACK: CardFont = "ELEGANT";

/** CSS class carrying the typeface; unknown or missing values fall back to Elegant. */
export function fontClass(font?: CardFont): string {
  const known = CARD_FONTS.some((option) => option.id === font);
  return `font-${(known ? font : FALLBACK)!.toLowerCase()}`;
}
