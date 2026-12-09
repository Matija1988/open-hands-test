import { useEffect, useRef, useState } from "react";
import type { FormEvent } from "react";
import { api, ApiError } from "../api/client";
import { CARD_TEMPLATES, templateClass, templateName } from "../cardTemplates";
import type { CardTemplate } from "../cardTemplates";
import { useAuth } from "../auth/AuthContext";
import type { CardSummary, CreatedCard } from "../types";
import { copyText, formatDate } from "../utils";

const MESSAGE_LIMIT = 2000;

function DeliveryNote({ card }: { card: CreatedCard }) {
  if (card.emailStatus === "SENT") {
    return (
      <p className="delivery-note is-sent">
        Emailed to {card.recipientEmail}. We only show the code once, so copy it below in case the
        message lands in spam.
      </p>
    );
  }
  if (card.emailStatus === "FAILED") {
    return (
      <p className="delivery-note is-failed">
        We could not email {card.recipientEmail}. Send them the link and code below yourself — the
        code is only shown once.
      </p>
    );
  }
  return (
    <p className="delivery-note">
      Email delivery is not configured, so nothing was sent. Pass on the link and code below — the
      code is only shown once.
    </p>
  );
}

export function DashboardPage() {
  const { token, user } = useAuth();

  const [cards, setCards] = useState<CardSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  const [recipientName, setRecipientName] = useState("");
  const [recipientEmail, setRecipientEmail] = useState("");
  const [message, setMessage] = useState("");
  const [template, setTemplate] = useState<CardTemplate>("CLASSIC");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [sealing, setSealing] = useState(false);
  const [freshCard, setFreshCard] = useState<CreatedCard | null>(null);

  const [copied, setCopied] = useState<string | null>(null);
  const [newCode, setNewCode] = useState<{ cardId: number; code: string } | null>(null);
  const [rotating, setRotating] = useState<number | null>(null);
  const copyTimer = useRef<number | undefined>(undefined);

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
          setLoadError(error instanceof ApiError ? error.message : "Could not load your cards.");
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [token]);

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
      const created = await api.createCard(token, { recipientName, recipientEmail, message, template });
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
        setFormError("Could not seal your card. Please try again.");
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
      setFormError(error instanceof ApiError ? error.message : "Could not create a new code.");
    } finally {
      setRotating(null);
    }
  };

  return (
    <div className="page dashboard">
      <header className="page-head">
        <p className="eyebrow">Your workshop</p>
        <h1>Season&apos;s greetings, {user?.displayName ?? "friend"}.</h1>
        <p className="lede">Write a card, seal it with a code, and hand-deliver the link.</p>
      </header>

      {freshCard && (
        <section className="sealed-callout panel" aria-live="polite">
          <div className="sealed-callout-head">
            <span className="seal-badge" aria-hidden="true">
              ❄
            </span>
            <div>
              <p className="eyebrow">Card sealed</p>
              <h2>Ready for {freshCard.recipientName}</h2>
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
              {copied === "fresh-link" ? "Copied ✓" : "Copy link"}
            </button>
          </div>

          <div className="code-card">
            <div>
              <span className="code-label">Access code</span>
              <strong className="access-code">{freshCard.accessCode}</strong>
            </div>
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => handleCopy("fresh-code", freshCard.accessCode)}
            >
              {copied === "fresh-code" ? "Copied ✓" : "Copy code"}
            </button>
          </div>
        </section>
      )}

      <div className="dashboard-grid">
        <section className="compose-panel panel">
          <h2>Write a new card</h2>
          <form onSubmit={handleCreate} noValidate>
            <div className="field">
              <label htmlFor="recipientName">Recipient&apos;s name</label>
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
              <label htmlFor="recipientEmail">Recipient&apos;s email</label>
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
              <legend>Card design</legend>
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
                    <span className={`template-swatch ${templateClass(option.id)}`} aria-hidden="true">
                      {option.glyph}
                    </span>
                    <span className="template-name">{option.name}</span>
                    <span className="template-blurb">{option.blurb}</span>
                  </label>
                ))}
              </div>
            </fieldset>

            <div className="field">
              <div className="label-row">
                <label htmlFor="message">Your message</label>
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
                placeholder="Wishing you a quiet morning, a warm fire, and far too much pudding…"
                required
              />
              {fieldErrors.message && <p className="field-error">{fieldErrors.message}</p>}
            </div>

            {formError && (
              <p className="form-error" role="alert">
                {formError}
              </p>
            )}

            <button type="submit" className="btn btn-primary btn-block" disabled={sealing}>
              {sealing ? "Sealing…" : "Seal and send"}
            </button>
          </form>
        </section>

        <section className="sent-panel panel">
          <div className="panel-head">
            <h2>Sent cards</h2>
            <span className="count">{cards.length}</span>
          </div>

          {loading ? (
            <p className="muted" role="status">
              Gathering your cards…
            </p>
          ) : loadError ? (
            <p className="form-error" role="alert">
              {loadError}
            </p>
          ) : cards.length === 0 ? (
            <div className="empty-state">
              <span aria-hidden="true">❄</span>
              <p>No cards sent yet. Your first one is a form away.</p>
            </div>
          ) : (
            <ul className="card-list">
              {cards.map((card) => (
                <li className="card-row" key={card.id}>
                  <div className="card-row-main">
                    <p className="card-row-name">To {card.recipientName}</p>
                    <p className="card-row-meta">
                      {card.recipientEmail} · {templateName(card.template)} · sealed{" "}
                      {formatDate(card.createdAt)}
                    </p>
                    <div className="card-row-status">
                      {card.openedAt ? (
                        <span className="pill pill-open">Opened {formatDate(card.openedAt)}</span>
                      ) : (
                        <span className="pill pill-sealed">Sealed</span>
                      )}
                      <span className="muted">
                        {card.openCount} {card.openCount === 1 ? "view" : "views"}
                      </span>
                    </div>
                  </div>

                  <div className="card-row-actions">
                    <button
                      type="button"
                      className="btn btn-ghost btn-sm"
                      onClick={() => handleCopy(`link-${card.id}`, card.shareUrl)}
                    >
                      {copied === `link-${card.id}` ? "Copied ✓" : "Copy link"}
                    </button>
                    <button
                      type="button"
                      className="btn btn-quiet btn-sm"
                      onClick={() => handleRotate(card.id)}
                      disabled={rotating === card.id}
                    >
                      {rotating === card.id ? "Rotating…" : "New code"}
                    </button>
                  </div>

                  {newCode?.cardId === card.id && (
                    <div className="code-card code-card-inline" aria-live="polite">
                      <div>
                        <span className="code-label">New access code</span>
                        <strong className="access-code">{newCode.code}</strong>
                      </div>
                      <button
                        type="button"
                        className="btn btn-ghost btn-sm"
                        onClick={() => handleCopy(`code-${card.id}`, newCode.code)}
                      >
                        {copied === `code-${card.id}` ? "Copied ✓" : "Copy code"}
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
  );
}
