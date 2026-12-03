import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useAccepterInvitation } from "../../application/cas-utilisation/useConnexion";

/**
 * Personne authentifiée par son organisation, sans compte dans l'application (MT-12 a, CA-4) : elle n'a accès à rien. Elle peut saisir
 * le code d'invitation reçu de son administrateur (CA-8) ; aucun rattachement n'est fait d'après son courriel.
 */
export function CompteNonRattache() {
  const { t } = useTranslation();
  const acceptation = useAccepterInvitation();
  const accepter = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    acceptation.mutate(valeurDuChamp(new FormData(evenement.currentTarget), "code").trim());
  };
  return (
    <section aria-labelledby="titre-sans-compte">
      <h2 id="titre-sans-compte">{t("connexion.compte.titre")}</h2>
      <p>{t("connexion.compte.explication")}</p>
      <form onSubmit={accepter} noValidate>
        {acceptation.isError && <AlerteErreur erreur={acceptation.error} />}
        <ChampFormulaire libelle={t("connexion.compte.code")} nom="code" erreur={acceptation.error} aide={t("connexion.compte.aideCode")} />
        <button type="submit" className="principal" disabled={acceptation.isPending}>{t("connexion.compte.utiliser")}</button>
      </form>
    </section>
  );
}
