import { BrowserRouter, Route, Routes } from "react-router-dom";
import { AuthProvider } from "./auth/AuthContext";
import { RequireAuth } from "./components/RequireAuth";
import { SiteHeader } from "./components/SiteHeader";
import { Snowfall } from "./components/Snowfall";
import { AuthPage } from "./pages/AuthPage";
import { DashboardPage } from "./pages/DashboardPage";
import { HomePage } from "./pages/HomePage";
import { NotFoundPage } from "./pages/NotFoundPage";
import { SharedCardPage } from "./pages/SharedCardPage";

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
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
              <Route path="/card/:shareToken" element={<SharedCardPage />} />
              <Route path="*" element={<NotFoundPage />} />
            </Routes>
          </main>
          <footer className="site-footer">
            <span>Evergreen &amp; Ink</span>
            <span className="footer-dot" aria-hidden="true">
              ❄
            </span>
            <span>Made for slow mornings and warm wishes.</span>
          </footer>
        </div>
      </AuthProvider>
    </BrowserRouter>
  );
}
