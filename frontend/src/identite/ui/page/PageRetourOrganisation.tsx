import { useTranslation } from "react-i18next";
import { Link, Navigate, useSearchParams } from "react-router";
import { useCompteRattache } from "../../application/cas-utilisation/useConnexion";
import { useRetourOrganisation } from "../../application/cas-utilisation/useConnexionOrganisation";
import { retourApresConnexion } from "../../../commun/domaine/regle/cheminConnexion";
import { CompteNonRattache } from "../composant/CompteNonRattache";

/**
 * Retour du fournisseur d'identité (ST-14, MT-12 a) : le code reçu est échangé une seule fois (état PKCE et nonce vérifiés), la session
 * de l'onglet s'ouvre ; une personne sans compte dans l'application l'apprend ici et peut utiliser une invitation (CA-4, CA-8) ; sinon
 * la page demandée avant la connexion s'affiche. Un refus renvoie à la connexion.
 */
/** État du retour : échange du code, puis lecture du compte de la personne connectée. */
function useEtatRetour() {
  const [parametres] = useSearchParams();
  const echange = useRetourOrganisation(parametres.get("code") ?? "", parametres.get("state") ?? "");
  const compte = useCompteRattache(echange.isSuccess);
  const estRefuse = echange.isError || compte.isError;
  return { echange, compte, estRefuse, estEnCours: !estRefuse && compte.data === undefined };
}

export function PageRetourOrganisation() {
  const { t } = useTranslation();
  const { echange, compte, estRefuse, estEnCours } = useEtatRetour();
  if (echange.isSuccess && compte.data === true) return <Navigate to={retourApresConnexion(echange.data)} replace />;
  return (
    <main className="connexion">
      <h1>{t("connexion.titre")}</h1>
      {estEnCours && <p role="status">{t("connexion.organisation.retour")}</p>}
      {compte.data === false && <CompteNonRattache />}
      {estRefuse && (
        <>
          <p role="alert">{t("connexion.organisation.refus")}</p>
          <Link to="/connexion">{t("connexion.organisation.reessayer")}</Link>
        </>
      )}
    </main>
  );
}
