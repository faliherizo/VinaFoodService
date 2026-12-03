import { useTranslation } from "react-i18next";
import { Link } from "react-router";

/** Chemin inconnu : présenté dans le gabarit, avec un retour à l'accueil (aucune page d'erreur brute du routeur). */
export function PageIntrouvable() {
  const { t } = useTranslation();
  return (
    <main>
      <h1>{t("application.introuvable.titre")}</h1>
      <p>{t("application.introuvable.explication")}</p>
      <p><Link to="/">{t("application.introuvable.retour")}</Link></p>
    </main>
  );
}
