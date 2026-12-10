import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useParams } from "react-router-dom";
import { api, ApiError } from "../api/client";
import { CardFace } from "../components/CardFace";
import { useI18n } from "../i18n/I18nContext";
import type { SharedCard } from "../types";
import { formatDate } from "../utils";

export function SharedCardPage() {
  const { shareToken } = useParams<{ shareToken: string }>();
  const { locale, t } = useI18n();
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
        setError(t("card.genericError"));
      }
    } finally {
      setSubmitting(false);
    }
  };

  if (card) {
    return (
      <div className="page shared-page">
        <div className="greeting-wrap">
          <CardFace
            template={card.template}
            font={card.font}
            language={card.language}
            recipientName={card.recipientName}
            message={card.message}
            senderName={card.senderName}
            createdAt={card.createdAt}
            live
          />

          <div className="after-card">
            <p className="muted">
              {t("card.openedOn", { date: formatDate(card.openedAt, locale) })} ·{" "}
              {card.openCount === 1
                ? t("card.visitsOne", { count: card.openCount })
                : t("card.visitsMany", { count: card.openCount })}
            </p>
            <Link className="btn btn-ghost" to="/register">
              {t("card.sendBack")}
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
          <p className="eyebrow">{t("card.waiting")}</p>
          <h1>{t("card.breakSeal")}</h1>
          <p className="lede">
            {t("card.ledeBefore")}
            <strong>ABCD-EFGH</strong>
            {t("card.ledeAfter")}
          </p>

          <form onSubmit={handleSubmit} noValidate>
            <div className="field">
              <label htmlFor="accessCode">{t("card.accessCode")}</label>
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
              {submitting ? t("card.unsealing") : locked ? t("card.locked") : t("card.open")}
            </button>
          </form>

          <p className="auth-switch">
            {t("card.senderPrompt")} <Link to="/login">{t("card.signIn")}</Link>{" "}
            {t("card.signInToCheck")}
          </p>
        </div>
      </div>
    </div>
  );
}
