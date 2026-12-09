import { Link } from "react-router-dom";
import { useAuth } from "../auth/AuthContext";
import { FlakeIcon, LockIcon, MailIcon } from "../components/Icons";
import { Ornaments } from "../components/Ornaments";
import { useI18n } from "../i18n/I18nContext";

const features = [
  { icon: <MailIcon />, title: "home.feature1Title", body: "home.feature1Body" },
  { icon: <FlakeIcon />, title: "home.feature2Title", body: "home.feature2Body" },
  { icon: <LockIcon />, title: "home.feature3Title", body: "home.feature3Body" },
] as const;

const steps = [
  { title: "home.step1Title", body: "home.step1Body" },
  { title: "home.step2Title", body: "home.step2Body" },
  { title: "home.step3Title", body: "home.step3Body" },
] as const;

export function HomePage() {
  const { user } = useAuth();
  const { t } = useI18n();

  return (
    <div className="page home">
      <Ornaments />

      <section className="hero">
        <div className="hero-copy">
          <p className="eyebrow">{t("home.eyebrow")}</p>
          <h1>
            {t("home.titleBefore")}
            <em>{t("home.titleEmphasis")}</em>
            {t("home.titleAfter")}
          </h1>
          <p className="lede">{t("home.lede")}</p>

          <div className="hero-actions">
            {user ? (
              <Link className="btn btn-primary" to="/dashboard">
                {t("home.ctaWrite")}
              </Link>
            ) : (
              <Link className="btn btn-primary" to="/register">
                {t("home.ctaStart")}
              </Link>
            )}
            <Link className="btn btn-ghost" to={user ? "/dashboard" : "/login"}>
              {user ? t("home.ctaWorkshop") : t("home.ctaAccount")}
            </Link>
          </div>

          <p className="hero-note">{t("home.note")}</p>
        </div>

        <div className="hero-art" aria-hidden="true">
          <div className="bauble-cord" />
          <div className="bauble">
            <div className="bauble-shine" />
            <span className="bauble-flake">❄</span>
          </div>
          <div className="bauble-shadow" />
        </div>
      </section>

      <section className="features" aria-label={t("home.featuresLabel")}>
        {features.map((feature) => (
          <article className="feature-card panel" key={feature.title}>
            <span className="feature-icon" aria-hidden="true">
              {feature.icon}
            </span>
            <h2>{t(feature.title)}</h2>
            <p>{t(feature.body)}</p>
          </article>
        ))}
      </section>

      <section className="steps panel" aria-label={t("home.stepsTitle")}>
        <h2 className="steps-title">{t("home.stepsTitle")}</h2>
        <ol>
          {steps.map((step, index) => (
            <li key={step.title}>
              <span className="step-number">{index + 1}</span>
              <div>
                <h3>{t(step.title)}</h3>
                <p>{t(step.body)}</p>
              </div>
            </li>
          ))}
        </ol>
      </section>

      <section className="home-cta">
        <h2>{t("home.ctaTitle")}</h2>
        <Link className="btn btn-primary" to={user ? "/dashboard" : "/register"}>
          {user ? t("home.ctaAnother") : t("home.ctaFirst")}
        </Link>
      </section>
    </div>
  );
}
