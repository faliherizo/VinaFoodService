import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerUnite } from "../../application/cas-utilisation/useCreerUnite";
import { useUnites } from "../../application/cas-utilisation/useUnites";
import { peutEtreFermee, type Installation } from "../../domaine/modele/Installation";
import { normaliserCode } from "../../domaine/regle/normaliserCode";

interface Proprietes {
  readonly installation: Installation;
  readonly onFermer: () => void;
}

/** Unités d'une installation et ajout d'une unité (MT-03, CA-3) ; aucun ajout dans une installation fermée (CA-4). */
export function ModaleUnites({ installation, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const unites = useUnites(installation.id);
  const creation = useCreerUnite(installation.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const donnees = new FormData(formulaire);
    creation.mutate({ code: normaliserCode(valeurDuChamp(donnees, "code")), nom: valeurDuChamp(donnees, "nom") },
      { onSuccess: () => formulaire.reset() });
  };
  return (
    <ModaleDialogue titre={t("organisation.unites.titre", { code: installation.code })} onFermer={onFermer}>
      {unites.isPending && <p role="status">{t("commun.chargement")}</p>}
      {unites.isError && <AlerteErreur erreur={unites.error} />}
      {unites.data?.length === 0 && <p>{t("organisation.unites.aucune")}</p>}
      {unites.data !== undefined && unites.data.length > 0 && (
        <ul aria-label={t("organisation.unites.liste")}>
          {unites.data.map((unite) => <li key={unite.id}>{`${unite.code} — ${unite.nom}`}</li>)}
        </ul>
      )}
      {peutEtreFermee(installation) ? (
        <form onSubmit={soumettre} noValidate>
          {creation.isError && <AlerteErreur erreur={creation.error} />}
          <ChampFormulaire libelle={t("organisation.champ.code")} aide={t("organisation.champ.aideCode")} nom="code" erreur={creation.error} />
          <ChampFormulaire libelle={t("organisation.champ.nom")} nom="nom" erreur={creation.error} />
          <button type="submit" disabled={creation.isPending}>{t("organisation.unites.ajouter")}</button>
        </form>
      ) : (
        <p>{t("organisation.unites.fermee")}</p>
      )}
    </ModaleDialogue>
  );
}
