import { useTranslation } from "react-i18next";
import { ChoixOrganisation } from "../composant/ChoixOrganisation";
import { ConnexionOrganisation } from "../composant/ConnexionOrganisation";
import { ConnexionParMotDePasse } from "../composant/ConnexionParMotDePasse";
import { Link, Navigate, useSearchParams } from "react-router";
import { useSessionObservee } from "../../../commun/application/cas-utilisation/useSession";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { retourApresConnexion } from "../../../commun/domaine/regle/cheminConnexion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useOrganisationConnexion, useOuvrirSession, useProfilsConnexion } from "../../application/cas-utilisation/useConnexion";

/** Fournisseur de l'organisation du lien direct (MT-12 a), sinon celui de démonstration. */
function ConnexionParOrganisation({ code, retour }: { readonly code: string | null; readonly retour: string }) {
  const { t } = useTranslation();
  const organisation = useOrganisationConnexion(code);
  if (code === null) return <><ChoixOrganisation retour={retour} /><ConnexionOrganisation retour={retour} /></>;
  if (organisation.isError) return <AlerteErreur erreur={organisation.error} />;
  if (organisation.data === null) return <p role="alert">{t("connexion.organisation.introuvable")}</p>;
  return organisation.data === undefined ? null : <ConnexionOrganisation retour={retour} organisation={organisation.data} />;
}

/**
 * Connexion (MT-02 ter, UI-53) : motif de la fermeture précédente, puis un bouton par profil de démonstration (ADR 0018). Par le lien
 * direct d'une organisation (`?organisation=<code>`, MT-12 a), la connexion passe par le fournisseur d'identité que l'éditeur lui a
 * inscrit ; un code inconnu reçoit la même réponse qu'une organisation suspendue. Un compte local (VM-02) se connecte par
 * organisation, identifiant et mot de passe, comme un compte de l'Active Directory de l'organisme (VM-06), suivis du second facteur
 * hors des plages internes. Une fois la session ouverte, retour à la page demandée.
 */
export function PageConnexion() {
  const { t, i18n } = useTranslation();
  const [parametres] = useSearchParams();
  const session = useSessionObservee();
  const profils = useProfilsConnexion();
  const ouverture = useOuvrirSession();

  if (ouverture.isSuccess && session.estOuverte()) return <Navigate to={retourApresConnexion(parametres.get("retour"))} replace />;
  const [motif, retour] = [parametres.get("motif"), parametres.get("retour") ?? "/"];
  return (
    <>
      <header className="bandeau"><p>{t("application.titre")}</p></header>
      <main className="connexion">
        <h1>{t("connexion.titre")}</h1>
        {motif === "expiree" && <p role="status" className="avis">{t("connexion.expiree")}</p>}
        {motif === "deconnexion" && <p role="status" className="avis">{t("connexion.deconnectee")}</p>}
        <ConnexionParOrganisation code={parametres.get("organisation")} retour={retour} />
        <ConnexionParMotDePasse organisation={parametres.get("organisation")} retour={retour} />
        {profils.isPending && <p role="status">{t("commun.chargement")}</p>}
        {profils.isError && <p>{t("connexion.fournisseur")}</p>}
        {ouverture.isError && <AlerteErreur erreur={ouverture.error} />}
        {profils.data !== undefined && (
          <section aria-labelledby="titre-profils">
            <h2 id="titre-profils">{t("connexion.profils")}</h2>
            <p>{t("connexion.explication")}</p>
            <ul className="profils-connexion">
              {profils.data.map((profil) => (
                <li key={profil.code}>
                  <button type="button" className="principal" disabled={ouverture.isPending} onClick={() => { ouverture.mutate(profil.code); }}>
                    {libelleTraduit(profil.libelles, i18n.language, profil.code)}
                  </button>
                </li>
              ))}
            </ul>
          </section>
        )}
        <p><Link to="/vitrine" data-testid="connexion-vitrine">{t("connexion.vitrine")}</Link></p>
      </main>
    </>
  );
}
