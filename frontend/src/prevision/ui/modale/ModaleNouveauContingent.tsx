import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerContingent } from "../../application/cas-utilisation/useContingents";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Création d'un contingent (VF-07a, CA-1) : nom et effectif ; se ferme une fois enregistré. */
export function ModaleNouveauContingent({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const creation = useCreerContingent();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate({ nom: valeurDuChamp(donnees, "nom"), effectif: valeurDuChamp(donnees, "effectif") }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("prevision.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("prevision.creation.nom")} aide={t("prevision.creation.aideNom")} nom="nom" erreur={creation.error} />
        <ChampFormulaire libelle={t("prevision.creation.effectif")} aide={t("prevision.creation.aideEffectif")} nom="effectif" type="number"
          erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("prevision.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
