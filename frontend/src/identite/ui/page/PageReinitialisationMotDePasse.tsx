import { useEffect } from "react";
import { useTranslation } from "react-i18next";
import { Link, useLocation, useSearchParams } from "react-router";
import { cheminAvecOrganisation, CHEMIN_MOT_DE_PASSE_OUBLIE } from "../../domaine/regle/cheminConnexionLocale";
import { jetonDuFragment } from "../../domaine/regle/motDePasse";
import { NouveauMotDePasse } from "../composant/NouveauMotDePasse";

/**
 * Nouveau mot de passe (VM-02, CA-4, CA-6, CA-9), atteint par le lien reçu par courriel : l'organisation est dans la requête, le jeton
 * dans le fragment (ni journal serveur, ni `Referer`). Un lien incomplet mène à la demande d'un nouveau lien.
 */
export function PageReinitialisationMotDePasse() {
  const { t } = useTranslation();
  const [parametres] = useSearchParams();
  const organisation = parametres.get("organisation") ?? "";
  const emplacement = useLocation();
  const jeton = jetonDuFragment(emplacement.hash);
  // Le jeton lu, il quitte la barre d'adresse et l'historique du navigateur (OWASP ASVS V6.4) ; le routeur le garde en mémoire.
  useEffect(() => {
    window.history.replaceState(window.history.state, "", emplacement.pathname + emplacement.search);
  }, [emplacement.pathname, emplacement.search]);
  return (
    <>
      <header className="bandeau"><p>{t("application.titre")}</p></header>
      <main className="connexion">
        <h1>{t("connexion.reinitialisation.titre")}</h1>
        {jeton === null || organisation === "" ? (
          <div role="alert" className="alerte-erreur">
            <p>{t("connexion.reinitialisation.sansJeton")}</p>
            <p><Link to={cheminAvecOrganisation(CHEMIN_MOT_DE_PASSE_OUBLIE, organisation)}>{t("connexion.reinitialisation.nouveauLien")}</Link></p>
          </div>
        ) : <NouveauMotDePasse organisation={organisation} jeton={jeton} />}
      </main>
    </>
  );
}
