import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRetirerValeur } from "../../application/cas-utilisation/useRetirerValeur";
import type { Catalogue, ValeurCatalogue } from "../../domaine/modele/Catalogue";

interface Proprietes {
  readonly catalogue: Catalogue;
  readonly valeur: ValeurCatalogue;
  readonly onFermer: () => void;
}

/** Confirmation de retrait (MT-04, CA-3) : la valeur reste dans l'historique, en vigueur jusqu'à la veille de la date. */
export function ModaleRetraitValeur({ catalogue, valeur, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const retrait = useRetirerValeur(catalogue.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    retrait.mutate({ valeur: valeur.id, date: valeurDuChamp(new FormData(evenement.currentTarget), "date") }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("referentiel.retrait.titre", { code: valeur.code })} onFermer={onFermer}>
      <p>{t("referentiel.retrait.explication")}</p>
      {retrait.isError && <AlerteErreur erreur={retrait.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("referentiel.retrait.date")} nom="date" type="date" erreur={retrait.error} />
        <button type="submit" disabled={retrait.isPending}>{t("referentiel.retrait.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
