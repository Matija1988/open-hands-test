import { useEffect, useMemo, useRef, useState } from "react";
import type { FormEvent } from "react";
import { api, ApiError } from "../api/client";
import { CARD_FONTS, FONT_KEYS, fontClass } from "../cardFonts";
import type { CardFont } from "../cardFonts";
import { CARD_TEMPLATES, TEMPLATE_KEYS, templateClass } from "../cardTemplates";
import type { CardTemplate } from "../cardTemplates";
import { useAuth } from "../auth/AuthContext";
import { CardFace } from "../components/CardFace";
import { useI18n } from "../i18n/I18nContext";
import { LANGUAGES } from "../i18n/languages";
import type { Language } from "../i18n/languages";
import { translate } from "../i18n/messages";
import type { CardSummary, CreatedCard } from "../types";
import { copyText, formatDate } from "../utils";

const MESSAGE_LIMIT = 2000;

function DeliveryNote({ card }: { card: CreatedCard }) {
  const { t } = useI18n();

  if (card.emailStatus === "SENT") {
    return <p className="delivery-note is-sent">{t("dash.deliverySent", { email: card.recipientEmail })}</p>;
  }
  if (card.emailStatus === "FAILED") {
    return (
      <p className="delivery-note is-failed">
        {t("dash.deliveryFailed", { email: card.recipientEmail })}
      </p>
    );
  }
  return <p className="delivery-note">{t("dash.deliveryDisabled")}</p>;
}

export function DashboardPage() {
  const { token, user } = useAuth();
  const { language, locale, t } = useI18n();

  const [cards, setCards] = useState<CardSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [recipientName, setRecipientName] = useState("");
  const [recipientEmail, setRecipientEmail] = useState("");
  const [message, setMessage] = useState("");
  const [template, setTemplate] = useState<CardTemplate>("CLASSIC");
  const [font, setFont] = useState<CardFont>("ELEGANT");
  const [cardLanguage, setCardLanguage] = useState<Language>(language);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [sealing, setSealing] = useState(false);
  const [freshCard, setFreshCard] = useState<CreatedCard | null>(null);

  const [copied, setCopied] = useState<string | null>(null);
  const [newCode, setNewCode] = useState<{ cardId: number; code: string } | null>(null);
  const [rotating, setRotating] = useState<number | null>(null);
  const copyTimer = useRef<number | undefined>(undefined);

  // The preview is "sealed today"; keeping the stamp stable stops the date re-rendering on every key.
  const previewedAt = useMemo(() => new Date().toISOString(), []);
  const nameMissing = recipientName.trim().length === 0;
  const messageMissing = message.trim().length === 0;

  useEffect(() => () => window.clearTimeout(copyTimer.current), []);

  useEffect(() => {
    if (!token) return;
    let active = true;
    setLoading(true);
    api
      .listCards(token)
      .then((data) => {
        if (active) setCards(data);
      })
      .catch((error: unknown) => {
        if (active) {
          setLoadError(error instanceof ApiError ? error.message : t("dash.loadError"));
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [token, t]);

  const handleCopy = async (key: string, value: string) => {
    if (await copyText(value)) {
      setCopied(key);
      window.clearTimeout(copyTimer.current);
      copyTimer.current = window.setTimeout(() => setCopied(null), 2000);
    }
  };

  const handleCreate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!token) return;
    setSealing(true);
    setFieldErrors({});
    setFormError(null);
    try {
      const created = await api.createCard(token, {
        recipientName,
        recipientEmail,
        message,
        template,
        language: cardLanguage,
        font,
      });
      setFreshCard(created);
      setCards((current) => [
        {
          id: created.id,
          recipientName: created.recipientName,
          recipientEmail: created.recipientEmail,
          shareUrl: created.shareUrl,
          createdAt: created.createdAt,
          openCount: 0,
          template: created.template,
          language: created.language,
          font: created.font,
        },
        ...current,
      ]);
      setRecipientName("");
      setRecipientEmail("");
      setMessage("");
    } catch (error) {
      if (error instanceof ApiError) {
        setFieldErrors(error.fieldErrors);
        setFormError(error.message);
      } else {
        setFormError(t("dash.loadError"));
      }
    } finally {
      setSealing(false);
    }
  };

  const handleRotate = async (cardId: number) => {
    if (!token) return;
    setRotating(cardId);
    setFormError(null);
    try {
      const { accessCode } = await api.rotateCode(token, cardId);
      setNewCode({ cardId, code: accessCode });
    } catch (error) {
      setFormError(error instanceof ApiError ? error.message : t("dash.newCodeError"));
    } finally {
      setRotating(null);
    }
  };

  return (
    <div className="page dashboard">
      <header className="page-head">
        <p className="eyebrow">{t("dash.eyebrow")}</p>
        <h1>{t("dash.title", { name: user?.displayName ?? t("dash.friend") })}</h1>
        <p className="lede">{t("dash.lede")}</p>
      </header>

      {freshCard && (
        <section className="sealed-callout panel" aria-live="polite">
          <div className="sealed-callout-head">
            <span className="seal-badge" aria-hidden="true">
              ❄
            </span>
            <div>
              <p className="eyebrow">{t("dash.cardSealed")}</p>
              <h2>{t("dash.readyFor", { name: freshCard.recipientName })}</h2>
            </div>
          </div>
          <DeliveryNote card={freshCard} />

          <div className="share-row">
            <code className="share-url">{freshCard.shareUrl}</code>
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => handleCopy("fresh-link", freshCard.shareUrl)}
            >
              {copied === "fresh-link" ? t("dash.copied") : t("dash.copyLink")}
            </button>
          </div>

          <div className="code-card">
            <div>
              <span className="code-label">{t("dash.accessCode")}</span>
              <strong className="access-code">{freshCard.accessCode}</strong>
            </div>
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => handleCopy("fresh-code", freshCard.accessCode)}
            >
              {copied === "fresh-code" ? t("dash.copied") : t("dash.copyCode")}
            </button>
          </div>
        </section>
      )}

      <div className="dashboard-grid">
        <section className="compose-panel panel">
          <h2>{t("dash.composeTitle")}</h2>
          <form onSubmit={handleCreate} noValidate>
            <div className="field">
              <label htmlFor="recipientName">{t("dash.recipientName")}</label>
              <input
                id="recipientName"
                value={recipientName}
                onChange={(event) => setRecipientName(event.target.value)}
                aria-invalid={Boolean(fieldErrors.recipientName)}
                maxLength={80}
                required
              />
              {fieldErrors.recipientName && (
                <p className="field-error">{fieldErrors.recipientName}</p>
              )}
            </div>

            <div className="field">
              <label htmlFor="recipientEmail">{t("dash.recipientEmail")}</label>
              <input
                id="recipientEmail"
                type="email"
                value={recipientEmail}
                onChange={(event) => setRecipientEmail(event.target.value)}
                aria-invalid={Boolean(fieldErrors.recipientEmail)}
                required
              />
              {fieldErrors.recipientEmail && (
                <p className="field-error">{fieldErrors.recipientEmail}</p>
              )}
            </div>

            <fieldset className="field template-field">
              <legend>{t("dash.design")}</legend>
              <div className="template-grid">
                {CARD_TEMPLATES.map((option) => (
                  <label
                    key={option.id}
                    className={`template-option${template === option.id ? " is-selected" : ""}`}
                  >
                    <input
                      type="radio"
                      name="template"
                      value={option.id}
                      checked={template === option.id}
                      onChange={() => setTemplate(option.id)}
                    />
                    <span
                      className={`template-swatch ${templateClass(option.id)}`}
                      aria-hidden="true"
                    >
                      {option.glyph}
                    </span>
                    <span className="template-name">{t(TEMPLATE_KEYS[option.id].name)}</span>
                    <span className="template-blurb">{t(TEMPLATE_KEYS[option.id].blurb)}</span>
                  </label>
                ))}
              </div>
            </fieldset>

            <div className="field">
              <label htmlFor="cardLanguage">{t("dash.cardLanguage")}</label>
              <select
                id="cardLanguage"
                className="language-select"
                value={cardLanguage}
                onChange={(event) => setCardLanguage(event.target.value as Language)}
              >
                {LANGUAGES.map((option) => (
                  <option key={option.code} value={option.code}>
                    {option.label}
                  </option>
                ))}
              </select>
              <p className="field-hint">{t("dash.cardLanguageHint")}</p>
            </div>

            <fieldset className="field font-field">
              <legend>{t("dash.cardFont")}</legend>
              <div className="font-grid">
                {CARD_FONTS.map((option) => (
                  <label
                    key={option.id}
                    className={`font-option ${fontClass(option.id)}${
                      font === option.id ? " is-selected" : ""
                    }`}
                  >
                    <input
                      type="radio"
                      name="font"
                      value={option.id}
                      checked={font === option.id}
                      onChange={() => setFont(option.id)}
                    />
                    <span className="font-sample" aria-hidden="true">
                      Aa
                    </span>
                    <span className="font-name">{t(FONT_KEYS[option.id].name)}</span>
                  </label>
                ))}
              </div>
              <p className="field-hint">{t("dash.cardFontHint")}</p>
            </fieldset>

            <div className="preview-block">
              <div className="panel-head">
                <h2>{t("dash.previewTitle")}</h2>
                <span className="preview-badge">{t("dash.previewBadge")}</span>
              </div>

              <div className="card-preview">
                <CardFace
                  template={template}
                  font={font}
                  language={cardLanguage}
                  recipientName={
                    nameMissing ? translate(cardLanguage, "dash.previewRecipient") : recipientName
                  }
                  message={
                    messageMissing ? translate(cardLanguage, "dash.previewMessage") : message
                  }
                  senderName={user?.displayName ?? t("dash.friend")}
                  createdAt={previewedAt}
                  headingLevel={2}
                  placeholderName={nameMissing}
                  placeholderMessage={messageMissing}
                />
              </div>

              <p className="preview-note muted">{t("dash.previewNote")}</p>
            </div>

            <div className="field">
              <div className="label-row">
                <label htmlFor="message">{t("dash.message")}</label>
                <span className="field-hint">
                  {message.length}/{MESSAGE_LIMIT}
                </span>
              </div>
              <textarea
                id="message"
                rows={7}
                value={message}
                onChange={(event) => setMessage(event.target.value)}
                aria-invalid={Boolean(fieldErrors.message)}
                maxLength={MESSAGE_LIMIT}
                placeholder={t("dash.messagePlaceholder")}
                required
              />
              {fieldErrors.message ? (
                <p className="field-error">{fieldErrors.message}</p>
              ) : (
                <p className="field-hint">{t("dash.noLinksHint")}</p>
              )}
            </div>

            {formError && (
              <p className="form-error" role="alert">
                {formError}
              </p>
            )}

            <button type="submit" className="btn btn-primary btn-block" disabled={sealing}>
              {sealing ? t("dash.sealing") : t("dash.sealAndSend")}
            </button>
          </form>
        </section>

        <div className="dashboard-side">
          <section className="sent-panel panel">
            <div className="panel-head">
              <h2>{t("dash.sentTitle")}</h2>
              <span className="count">{cards.length}</span>
            </div>

            {loading ? (
              <p className="muted" role="status">
                {t("dash.loading")}
              </p>
            ) : loadError ? (
              <p className="form-error" role="alert">
                {loadError}
              </p>
            ) : cards.length === 0 ? (
              <div className="empty-state">
                <span aria-hidden="true">❄</span>
                <p>{t("dash.empty")}</p>
              </div>
            ) : (
              <ul className="card-list">
                {cards.map((card) => (
                  <li className="card-row" key={card.id}>
                    <div className="card-row-main">
                      <p className="card-row-name">{t("dash.to", { name: card.recipientName })}</p>
                      <p className="card-row-meta">
                        {card.recipientEmail} · {t(TEMPLATE_KEYS[card.template].name)} ·{" "}
                        {t("dash.sealedAt", { date: formatDate(card.createdAt, locale) })}
                      </p>
                      <div className="card-row-status">
                        {card.openedAt ? (
                          <span className="pill pill-open">
                            {t("dash.opened", { date: formatDate(card.openedAt, locale) })}
                          </span>
                        ) : (
                          <span className="pill pill-sealed">{t("dash.sealedBadge")}</span>
                        )}
                        <span className="muted">
                          {card.openCount === 1
                            ? t("dash.viewsOne", { count: card.openCount })
                            : t("dash.viewsMany", { count: card.openCount })}
                        </span>
                      </div>
                    </div>

                    <div className="card-row-actions">
                      <button
                        type="button"
                        className="btn btn-ghost btn-sm"
                        onClick={() => handleCopy(`link-${card.id}`, card.shareUrl)}
                      >
                        {copied === `link-${card.id}` ? t("dash.copied") : t("dash.copyLink")}
                      </button>
                      <button
                        type="button"
                        className="btn btn-quiet btn-sm"
                        onClick={() => handleRotate(card.id)}
                        disabled={rotating === card.id}
                      >
                        {rotating === card.id ? t("dash.rotating") : t("dash.newCode")}
                      </button>
                    </div>

                    {newCode?.cardId === card.id && (
                      <div className="code-card code-card-inline" aria-live="polite">
                        <div>
                          <span className="code-label">{t("dash.newCodeLabel")}</span>
                          <strong className="access-code">{newCode.code}</strong>
                        </div>
                        <button
                          type="button"
                          className="btn btn-ghost btn-sm"
                          onClick={() => handleCopy(`code-${card.id}`, newCode.code)}
                        >
                          {copied === `code-${card.id}` ? t("dash.copied") : t("dash.copyCode")}
                        </button>
                      </div>
                    )}
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      </div>
    </div>
  );
}
