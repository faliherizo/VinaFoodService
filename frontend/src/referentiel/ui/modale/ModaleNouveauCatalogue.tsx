import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerCatalogue } from "../../application/cas-utilisation/useCreerCatalogue";
import { normaliserCodeCatalogue } from "../../domaine/regle/normaliserCodes";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Création d'un catalogue (MT-04, CA-1) ; se ferme une fois le catalogue enregistré. */
export function ModaleNouveauCatalogue({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const creation = useCreerCatalogue();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    creation.mutate({
      code: normaliserCodeCatalogue(valeurDuChamp(donnees, "code")),
      libelles: { francais: valeurDuChamp(donnees, "libelles"), anglais: valeurDuChamp(donnees, "libelleAnglais") },
    }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("referentiel.catalogues.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("referentiel.champ.code")} aide={t("referentiel.catalogues.creation.aideCode")} nom="code"
          erreur={creation.error} />
        <ChampFormulaire libelle={t("referentiel.champ.libelleFrancais")} nom="libelles" erreur={creation.error} />
        <ChampFormulaire libelle={t("referentiel.champ.libelleAnglais")} nom="libelleAnglais" erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("referentiel.catalogues.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
