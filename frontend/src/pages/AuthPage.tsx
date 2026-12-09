import { useState } from "react";
import type { FormEvent } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { ApiError } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import { useI18n } from "../i18n/I18nContext";

interface AuthPageProps {
  mode: "login" | "register";
}

export function AuthPage({ mode }: AuthPageProps) {
  const isRegister = mode === "register";
  const { signIn, signUp } = useAuth();
  const { t } = useI18n();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = (location.state as { from?: string } | null)?.from ?? "/dashboard";

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [displayName, setDisplayName] = useState("");
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setSubmitting(true);
    setFieldErrors({});
    setFormError(null);
    try {
      if (isRegister) {
        await signUp(email, password, displayName);
      } else {
        await signIn(email, password);
      }
      navigate(redirectTo, { replace: true });
    } catch (error) {
      if (error instanceof ApiError) {
        setFieldErrors(error.fieldErrors);
        setFormError(error.message);
      } else {
        setFormError(t("auth.genericError"));
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="page auth-page">
      <div className="auth-panel panel">
        <p className="eyebrow">
          {isRegister ? t("auth.joinEyebrow") : t("auth.welcomeEyebrow")}
        </p>
        <h1>{isRegister ? t("auth.registerTitle") : t("auth.loginTitle")}</h1>
        <p className="auth-sub">{isRegister ? t("auth.registerSub") : t("auth.loginSub")}</p>

        <form onSubmit={handleSubmit} noValidate>
          {isRegister && (
            <div className="field">
              <label htmlFor="displayName">{t("auth.name")}</label>
              <input
                id="displayName"
                name="displayName"
                type="text"
                autoComplete="name"
                value={displayName}
                onChange={(event) => setDisplayName(event.target.value)}
                aria-invalid={Boolean(fieldErrors.displayName)}
                required
              />
              {fieldErrors.displayName && <p className="field-error">{fieldErrors.displayName}</p>}
            </div>
          )}

          <div className="field">
            <label htmlFor="email">{t("auth.email")}</label>
            <input
              id="email"
              name="email"
              type="email"
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              aria-invalid={Boolean(fieldErrors.email)}
              required
            />
            {fieldErrors.email && <p className="field-error">{fieldErrors.email}</p>}
          </div>

          <div className="field">
            <label htmlFor="password">{t("auth.password")}</label>
            <input
              id="password"
              name="password"
              type="password"
              autoComplete={isRegister ? "new-password" : "current-password"}
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              aria-invalid={Boolean(fieldErrors.password)}
              minLength={isRegister ? 8 : undefined}
              required
            />
            {isRegister && <p className="field-hint">{t("auth.passwordHint")}</p>}
            {fieldErrors.password && <p className="field-error">{fieldErrors.password}</p>}
          </div>

          {formError && (
            <p className="form-error" role="alert">
              {formError}
            </p>
          )}

          <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
            {submitting
              ? t("auth.oneMoment")
              : isRegister
                ? t("auth.createAccount")
                : t("auth.signIn")}
          </button>
        </form>

        <p className="auth-switch">
          {isRegister ? (
            <>
              {t("auth.haveAccount")} <Link to="/login">{t("auth.signIn")}</Link>
            </>
          ) : (
            <>
              {t("auth.newHere")} <Link to="/register">{t("auth.createAccountLink")}</Link>
            </>
          )}
        </p>
      </div>
    </div>
  );
}
