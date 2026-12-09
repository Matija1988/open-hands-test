import { Link } from "react-router-dom";
import { SleighGame } from "../game/SleighGame";
import { useI18n } from "../i18n/I18nContext";

const rules = [
  { title: "game.rule1Title", body: "game.rule1Body" },
  { title: "game.rule2Title", body: "game.rule2Body" },
  { title: "game.rule3Title", body: "game.rule3Body" },
  { title: "game.rule4Title", body: "game.rule4Body" },
] as const;

export function GamePage() {
  const { t } = useI18n();

  return (
    <div className="page game-page">
      <header className="page-head">
        <p className="eyebrow">{t("game.pageEyebrow")}</p>
        <h1>{t("game.pageTitle")}</h1>
        <p className="lede">{t("game.pageLede")}</p>
      </header>

      <SleighGame />

      <section className="game-rules panel" aria-label={t("game.rulesTitle")}>
        <h2>{t("game.rulesTitle")}</h2>
        <ol>
          {rules.map((rule, index) => (
            <li key={rule.title}>
              <span className="step-number">{index + 1}</span>
              <div>
                <h3>{t(rule.title)}</h3>
                <p>{t(rule.body)}</p>
              </div>
            </li>
          ))}
        </ol>
      </section>

      <p className="game-back">
        <Link className="btn btn-ghost" to="/">
          {t("game.backToCards")}
        </Link>
      </p>
    </div>
  );
}
