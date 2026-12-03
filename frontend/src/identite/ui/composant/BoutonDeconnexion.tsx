import { useTranslation } from "react-i18next";
import { useDeconnecter } from "../../application/cas-utilisation/useFinSession";

/**
 * Ferme la session (côté serveur d'abord pour une session locale) et oublie les données en cache ; la garde renvoie alors à la
 * connexion (MT-02 ter, règle 5).
 */
export function BoutonDeconnexion() {
  const { t } = useTranslation();
  const deconnecter = useDeconnecter();
  return <button type="button" className="deconnexion" onClick={() => { void deconnecter(); }}>{t("application.deconnexion")}</button>;
}
