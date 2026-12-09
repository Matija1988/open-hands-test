import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { useI18n } from "../i18n/I18nContext";
import { LanguageSwitcher } from "./LanguageSwitcher";

export function SiteHeader() {
  const { user, signOut } = useAuth();
  const { t } = useI18n();
  const navigate = useNavigate();

  const handleSignOut = () => {
    signOut();
    navigate("/");
  };

  return (
    <header className="site-header">
      <Link to="/" className="brand" aria-label={t("brand.homeAria")}>
        <span className="brand-mark" aria-hidden="true">
          ❄
        </span>
        <span className="brand-text">
          Evergreen <span className="amp">&amp;</span> Ink
        </span>
      </Link>

      <nav className="site-nav" aria-label={t("nav.main")}>
        <NavLink to="/game" className="nav-link nav-play">
          {t("nav.play")}
        </NavLink>
        {user ? (
          <>
            <NavLink to="/dashboard" className="nav-link">
              {t("nav.myCards")}
            </NavLink>
            <span className="nav-user" title={user.email}>
              {user.displayName}
            </span>
            <button type="button" className="btn btn-ghost btn-sm" onClick={handleSignOut}>
              {t("nav.signOut")}
            </button>
          </>
        ) : (
          <>
            <NavLink to="/login" className="nav-link">
              {t("nav.signIn")}
            </NavLink>
            <Link to="/register" className="btn btn-primary btn-sm">
              {t("nav.writeCard")}
            </Link>
          </>
        )}
        <LanguageSwitcher />
      </nav>
    </header>
  );
}
