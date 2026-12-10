import { fontClass } from "../cardFonts";
import type { CardFont } from "../cardFonts";
import { templateClass, templateGlyph } from "../cardTemplates";
import type { CardTemplate } from "../cardTemplates";
import { localeOf } from "../i18n/languages";
import type { Language } from "../i18n/languages";
import { translate } from "../i18n/messages";
import { formatDate } from "../utils";

type CardFaceProps = {
  template: CardTemplate;
  font?: CardFont;
  language: Language;
  recipientName: string;
  message: string;
  senderName: string;
  createdAt: string;
  /** Announced when it appears, so a screen reader hears the card on the shared page. */
  live?: boolean;
  /** Muted styling for the composer preview before the sender has typed anything. */
  placeholderName?: boolean;
  placeholderMessage?: boolean;
  /** The recipient page owns the h1; the composer preview sits under its own heading. */
  headingLevel?: 1 | 2;
};

/**
 * The card as the recipient sees it. The shared page and the composer preview both render this,
 * so the preview cannot drift from the real thing.
 */
export function CardFace({
  template,
  font,
  language,
  recipientName,
  message,
  senderName,
  createdAt,
  live = false,
  placeholderName = false,
  placeholderMessage = false,
  headingLevel = 1,
}: CardFaceProps) {
  const Heading = headingLevel === 1 ? "h1" : "h2";
  const text = (key: Parameters<typeof translate>[1], values?: Record<string, string | number>) =>
    translate(language, key, values);

  return (
    <article
      className={`greeting-card ${templateClass(template)} ${fontClass(font)}`}
      lang={localeOf(language)}
      aria-live={live ? "polite" : undefined}
    >
      <span className="corner corner-tl" aria-hidden="true">
        {templateGlyph(template)}
      </span>
      <span className="corner corner-tr" aria-hidden="true">
        {templateGlyph(template)}
      </span>
      <span className="corner corner-bl" aria-hidden="true">
        {templateGlyph(template)}
      </span>
      <span className="corner corner-br" aria-hidden="true">
        {templateGlyph(template)}
      </span>

      <div className="greeting-inner">
        <p className={`greeting-to${placeholderName ? " is-placeholder" : ""}`}>
          {text("card.to", { name: recipientName })}
        </p>
        <Heading className="greeting-title">{text("card.title")}</Heading>
        <div className="greeting-rule" aria-hidden="true">
          <span>❄</span>
        </div>
        <p className={`greeting-message${placeholderMessage ? " is-placeholder" : ""}`}>{message}</p>
        <p className="greeting-from">— {senderName}</p>
        <p className="greeting-date">
          {text("card.sealedOn", { date: formatDate(createdAt, localeOf(language)) })}
        </p>
      </div>
    </article>
  );
}
