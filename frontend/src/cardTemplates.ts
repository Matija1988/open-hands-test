import type { MessageKey } from "./i18n/messages";

/** Presentation of each design: the palette class, the glyph, and where its labels live. */
export const CARD_TEMPLATES = [
  { id: "CLASSIC", glyph: "❅" },
  { id: "MIDNIGHT", glyph: "✦" },
  { id: "FROST", glyph: "❄" },
  { id: "CANDY_CANE", glyph: "❆" },
  { id: "SNOWMAN", glyph: "☃" },
] as const;

export type CardTemplate = (typeof CARD_TEMPLATES)[number]["id"];

/** Template names and blurbs are translated, so they are addressed by key rather than stored here. */
export const TEMPLATE_KEYS: Record<CardTemplate, { name: MessageKey; blurb: MessageKey }> = {
  CLASSIC: { name: "template.CLASSIC.name", blurb: "template.CLASSIC.blurb" },
  MIDNIGHT: { name: "template.MIDNIGHT.name", blurb: "template.MIDNIGHT.blurb" },
  FROST: { name: "template.FROST.name", blurb: "template.FROST.blurb" },
  CANDY_CANE: { name: "template.CANDY_CANE.name", blurb: "template.CANDY_CANE.blurb" },
  SNOWMAN: { name: "template.SNOWMAN.name", blurb: "template.SNOWMAN.blurb" },
};

const FALLBACK: CardTemplate = "CLASSIC";

/** CSS class carrying the palette; unknown or missing values fall back to Classic. */
export function templateClass(template?: CardTemplate): string {
  const known = CARD_TEMPLATES.some((option) => option.id === template);
  return `template-${(known ? template : FALLBACK)!.toLowerCase().replace("_", "-")}`;
}

export function templateGlyph(template?: CardTemplate): string {
  return CARD_TEMPLATES.find((option) => option.id === template)?.glyph ?? "❅";
}
