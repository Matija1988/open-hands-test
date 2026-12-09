import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../api/client";
import type { SharedCard } from "../types";
import { formatDate } from "../utils";
import { templateClass, templateGlyph } from "../cardTemplates";

export function SharedCardPage() {
  const { shareToken } = useParams<{ shareToken: string }>();
  const [code, setCode] = useState("");
  const [card, setCard] = useState<SharedCard | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [locked, setLocked] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!shareToken || locked) return;
    setSubmitting(true);
    setError(null);
    try {
      setCard(await api.openCard(shareToken, code));
    } catch (failure) {
      if (failure instanceof ApiError) {
        setError(failure.message);
        if (failure.status === 429) setLocked(true);
      } else {
        setError("Something went wrong. Please try again.");
      }
    } finally {
      setSubmitting(false);
    }
  };

  if (card) {
    return (
      <div className="page shared-page">
        <div className="greeting-wrap">
          <article
            className={`greeting-card ${templateClass(card.template)}`}
            aria-live="polite"
          >
            <span className="corner corner-tl" aria-hidden="true">
              {templateGlyph(card.template)}
            </span>
            <span className="corner corner-tr" aria-hidden="true">
              {templateGlyph(card.template)}
            </span>
            <span className="corner corner-bl" aria-hidden="true">
              {templateGlyph(card.template)}
            </span>
            <span className="corner corner-br" aria-hidden="true">
              {templateGlyph(card.template)}
            </span>

            <div className="greeting-inner">
              <p className="greeting-to">To {card.recipientName}</p>
              <h1 className="greeting-title">Merry Christmas</h1>
              <div className="greeting-rule" aria-hidden="true">
                <span>❄</span>
              </div>
              <p className="greeting-message">{card.message}</p>
              <p className="greeting-from">— {card.senderName}</p>
              <p className="greeting-date">Sealed {formatDate(card.createdAt)}</p>
            </div>
          </article>

          <div className="after-card">
            <p className="muted">
              Opened {formatDate(card.openedAt)} · {card.openCount}{" "}
              {card.openCount === 1 ? "visit" : "visits"}
            </p>
            <Link className="btn btn-ghost" to="/register">
              Send one back
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="page shared-page">
      <div className="seal-stage">
        <div className="envelope" aria-hidden="true">
          <div className="envelope-body" />
          <div className="envelope-front" />
          <div className="envelope-flap" />
          <div className="wax-seal">❄</div>
        </div>

        <div className="unseal-panel panel">
          <p className="eyebrow">A card is waiting</p>
          <h1>Break the seal</h1>
          <p className="lede">
            Enter the access code the sender shared with you. It looks like <strong>ABCD-EFGH</strong>.
          </p>

          <form onSubmit={handleSubmit} noValidate>
            <div className="field">
              <label htmlFor="accessCode">Access code</label>
              <input
                id="accessCode"
                className="code-input"
                value={code}
                onChange={(event) => setCode(event.target.value.toUpperCase())}
                placeholder="ABCD-EFGH"
                autoComplete="one-time-code"
                inputMode="text"
                maxLength={12}
                autoFocus
                disabled={locked}
                aria-invalid={Boolean(error)}
              />
            </div>

            {error && (
              <p className="form-error" role="alert">
                {error}
              </p>
            )}

            <button
              type="submit"
              className="btn btn-primary btn-block"
              disabled={submitting || locked}
            >
              {submitting ? "Unsealing…" : locked ? "Please try again later" : "Open my card"}
            </button>
          </form>

          <p className="auth-switch">
            Sender? <Link to="/login">Sign in</Link> to check if it has been read.
          </p>
        </div>
      </div>
    </div>
  );
}
