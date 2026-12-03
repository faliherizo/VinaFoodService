import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link, useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useDemanderReinitialisation } from "../../application/cas-utilisation/useConnexionLocale";
import { cheminAvecOrganisation, CHEMIN_CONNEXION } from "../../domaine/regle/cheminConnexionLocale";
import { ChampConnexion } from "../composant/ChampConnexion";
import { useErreursDeChamp } from "../composant/useErreursDeChamp";

/**
 * Mot de passe oublié (VM-02, CA-5) : organisation et identifiant, puis un message neutre, le même que le compte existe ou non
 * (anti-énumération) ; un compte local actif reçoit par courriel un lien à usage unique, valide quelques minutes.
 */
export function PageMotDePasseOublie() {
  const { t } = useTranslation();
  const [parametres] = useSearchParams();
  const organisation = parametres.get("organisation");
  const demande = useDemanderReinitialisation();
  const { formulaire, messages } = useErreursDeChamp(demande.error);
  const demander = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    demande.mutate({ organisation: valeurDuChamp(formulaire, "organisation").trim(), identifiant: valeurDuChamp(formulaire, "identifiant").trim() });
  };
  return (
    <>
      <header className="bandeau"><p>{t("application.titre")}</p></header>
      <main className="connexion">
        <h1>{t("connexion.oublie.titre")}</h1>
        <p>{t("connexion.oublie.explication")}</p>
        <form ref={formulaire} onSubmit={demander} noValidate>
          {demande.isError && <AlerteErreur erreur={demande.error} />}
          <ChampConnexion libelle={t("connexion.locale.organisation")} nom="organisation" autocomplete="off" valeurInitiale={organisation ?? ""}
            erreurs={messages("organisation")} />
          <ChampConnexion libelle={t("connexion.locale.identifiant")} nom="identifiant" autocomplete="username" erreurs={messages("identifiant")} />
          <button type="submit" className="principal" disabled={demande.isPending}>{t("connexion.oublie.bouton")}</button>
        </form>
        {/* Région présente dès l'affichage : le message ajouté ensuite est annoncé par les lecteurs d'écran (WCAG 4.1.3). */}
        <div role="status">{demande.isSuccess && <p className="avis">{t("connexion.oublie.envoye")}</p>}</div>
        <p><Link to={cheminAvecOrganisation(CHEMIN_CONNEXION, organisation)}>{t("connexion.oublie.retour")}</Link></p>
      </main>
    </>
  );
}
