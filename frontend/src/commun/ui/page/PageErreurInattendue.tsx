import { useTranslation } from "react-i18next";

/**
 * Erreur de rendu inattendue (MT-02 bis, règle 7) : page générique accessible au lieu d'un écran blanc, sans détail technique ;
 * le retour recharge l'application depuis l'accueil.
 */
export function PageErreurInattendue() {
  const { t } = useTranslation();
  return (
    <main>
      <h1>{t("application.erreurInattendue.titre")}</h1>
      <p>{t("application.erreurInattendue.explication")}</p>
      <p><a href="/">{t("application.erreurInattendue.retour")}</a></p>
    </main>
  );
}
