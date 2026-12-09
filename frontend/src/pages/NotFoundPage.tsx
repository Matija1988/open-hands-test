import { Link } from "react-router-dom";
import { useI18n } from "../i18n/I18nContext";

export function NotFoundPage() {
  const { t } = useI18n();

  return (
    <div className="page not-found">
      <p className="eyebrow">{t("nf.eyebrow")}</p>
      <h1>{t("nf.title")}</h1>
      <p className="lede">{t("nf.lede")}</p>
      <Link className="btn btn-primary" to="/">
        {t("nf.back")}
      </Link>
    </div>
  );
}
