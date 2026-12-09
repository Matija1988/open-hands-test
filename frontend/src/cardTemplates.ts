export const CARD_TEMPLATES = [
  {
    id: "CLASSIC",
    name: "Classic",
    blurb: "Cream paper, burgundy ink",
    glyph: "❅",
  },
  {
    id: "MIDNIGHT",
    name: "Midnight",
    blurb: "Night sky, gold stars",
    glyph: "✦",
  },
  {
    id: "FROST",
    name: "Frost",
    blurb: "Ice blue and silver",
    glyph: "❄",
  },
  {
    id: "CANDY_CANE",
    name: "Candy cane",
    blurb: "Evergreen, peppermint stripes",
    glyph: "❆",
  },
] as const;

export type CardTemplate = (typeof CARD_TEMPLATES)[number]["id"];

const FALLBACK: CardTemplate = "CLASSIC";

/** CSS class carrying the palette; unknown or missing values fall back to Classic. */
export function templateClass(template?: CardTemplate): string {
  const known = CARD_TEMPLATES.some((option) => option.id === template);
  return `template-${(known ? template : FALLBACK)!.toLowerCase().replace("_", "-")}`;
}

export function templateName(template?: CardTemplate): string {
  return CARD_TEMPLATES.find((option) => option.id === template)?.name ?? "Classic";
}

export function templateGlyph(template?: CardTemplate): string {
  return CARD_TEMPLATES.find((option) => option.id === template)?.glyph ?? "❅";
}
