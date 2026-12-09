import { useI18n } from "../i18n/I18nContext";
import { LANGUAGES } from "../i18n/languages";
import type { Language } from "../i18n/languages";

/** UI language, remembered per browser. The language of a card is chosen separately. */
export function LanguageSwitcher() {
  const { language, setLanguage, t } = useI18n();

  return (
    <label className="language-switcher">
      <span className="visually-hidden">{t("lang.label")}</span>
      <select
        className="language-select"
        value={language}
        onChange={(event) => setLanguage(event.target.value as Language)}
        aria-label={t("lang.label")}
      >
        {LANGUAGES.map((option) => (
          <option key={option.code} value={option.code}>
            {option.label}
          </option>
        ))}
      </select>
    </label>
  );
}
