import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";

export function SiteHeader() {
  const { user, signOut } = useAuth();
  const navigate = useNavigate();

  const handleSignOut = () => {
    signOut();
    navigate("/");
  };

  return (
    <header className="site-header">
      <Link to="/" className="brand" aria-label="Evergreen and Ink, home">
        <span className="brand-mark" aria-hidden="true">
          ❄
        </span>
        <span className="brand-text">
          Evergreen <span className="amp">&amp;</span> Ink
        </span>
      </Link>

      <nav className="site-nav" aria-label="Main">
        {user ? (
          <>
            <NavLink to="/dashboard" className="nav-link">
              My cards
            </NavLink>
            <span className="nav-user" title={user.email}>
              {user.displayName}
            </span>
            <button type="button" className="btn btn-ghost btn-sm" onClick={handleSignOut}>
              Sign out
            </button>
          </>
        ) : (
          <>
            <NavLink to="/login" className="nav-link">
              Sign in
            </NavLink>
            <Link to="/register" className="btn btn-primary btn-sm">
              Write a card
            </Link>
          </>
        )}
      </nav>
    </header>
  );
}
