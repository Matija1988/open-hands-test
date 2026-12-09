import { BrowserRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "./auth/AuthContext";
import { RequireAuth } from "./components/RequireAuth";
import { SiteHeader } from "./components/SiteHeader";
import { Snowfall } from "./components/Snowfall";
import { I18nProvider } from "./i18n/I18nContext";
import { useI18n } from "./i18n/I18nContext";
import { AuthPage } from "./pages/AuthPage";
import { DashboardPage } from "./pages/DashboardPage";
import { GamePage } from "./pages/GamePage";
import { HomePage } from "./pages/HomePage";
import { NotFoundPage } from "./pages/NotFoundPage";
import { SharedCardPage } from "./pages/SharedCardPage";

function Shell() {
  const { t } = useI18n();

  return (
    <>
      <Snowfall />
      <div className="aurora" aria-hidden="true" />
      <div className="app-shell">
        <SiteHeader />
        <main className="app-main">
          <Routes>
            <Route path="/" element={<HomePage />} />
            <Route path="/login" element={<AuthPage mode="login" />} />
            <Route path="/register" element={<AuthPage mode="register" />} />
            <Route
              path="/dashboard"
              element={
                <RequireAuth>
                  <DashboardPage />
                </RequireAuth>
              }
            />
            <Route path="/game" element={<GamePage />} />
            <Route path="/card/:shareToken" element={<SharedCardPage />} />
            <Route path="*" element={<NotFoundPage />} />
          </Routes>
        </main>
        <footer className="site-footer">
          <span>Evergreen &amp; Ink</span>
          <span className="footer-dot" aria-hidden="true">
            ❄
          </span>
          <span>{t("footer.tagline")}</span>
        </footer>
      </div>
    </>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <I18nProvider>
        <AuthProvider>
          <Shell />
        </AuthProvider>
      </I18nProvider>
    </BrowserRouter>
  );
}
