import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerRegion, useRegions } from "../../application/cas-utilisation/useRegions";
import { normaliserCode } from "../../domaine/regle/normaliserCode";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Régions du tenant et ajout d'une région (VF-01a, CA-1) ; le formulaire se vide une fois la région enregistrée. */
export function ModaleRegions({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const regions = useRegions();
  const creation = useCreerRegion();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const donnees = new FormData(formulaire);
    creation.mutate({ code: normaliserCode(valeurDuChamp(donnees, "code")), nom: valeurDuChamp(donnees, "nom") },
      { onSuccess: () => formulaire.reset() });
  };
  return (
    <ModaleDialogue titre={t("organisation.regions.titre")} onFermer={onFermer}>
      {regions.isPending && <p role="status">{t("commun.chargement")}</p>}
      {regions.isError && <AlerteErreur erreur={regions.error} />}
      {regions.data?.length === 0 && <p>{t("organisation.regions.aucune")}</p>}
      {regions.data !== undefined && regions.data.length > 0 && (
        <ul aria-label={t("organisation.regions.liste")}>
          {regions.data.map((region) => <li key={region.id}>{t("organisation.regions.element", { code: region.code, nom: region.nom })}</li>)}
        </ul>
      )}
      <form onSubmit={soumettre} noValidate>
        {creation.isError && <AlerteErreur erreur={creation.error} />}
        <ChampFormulaire libelle={t("organisation.champ.code")} aide={t("organisation.champ.aideCode")} nom="code" erreur={creation.error} />
        <ChampFormulaire libelle={t("organisation.champ.nom")} nom="nom" erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("organisation.regions.ajouter")}</button>
      </form>
    </ModaleDialogue>
  );
}
