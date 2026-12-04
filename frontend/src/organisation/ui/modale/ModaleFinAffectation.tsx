import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useTerminerAffectation } from "../../application/cas-utilisation/useAffectations";
import type { Affectation, Partenaire } from "../../domaine/modele/Partenaire";

interface Proprietes {
  readonly partenaire: Partenaire;
  readonly affectation: Affectation;
  /** Libellé du site desservi, pour le titre. */
  readonly site: string;
  readonly onFermer: () => void;
  /** Appelé une fois la fin enregistrée, à la place de `onFermer`. */
  readonly onTerminee: () => void;
}

/** Fin d'une affectation (VF-01b, CA-4) : le prestataire dessert le site jusqu'à la veille de la date saisie. */
export function ModaleFinAffectation({ partenaire, affectation, site, onFermer, onTerminee }: Proprietes) {
  const { t } = useTranslation();
  const fin = useTerminerAffectation(partenaire.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    fin.mutate({ affectation: affectation.id, date: valeurDuChamp(new FormData(evenement.currentTarget), "date") }, { onSuccess: onTerminee });
  };
  return (
    <ModaleDialogue titre={t("organisation.partenaires.fin.titre", { site })} onFermer={onFermer}>
      <p>{t("organisation.partenaires.fin.explication", { nom: partenaire.nom, debut: affectation.debut })}</p>
      {fin.isError && <AlerteErreur erreur={fin.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("organisation.partenaires.fin.date")} nom="date" type="date" erreur={fin.error} />
        <button type="submit" disabled={fin.isPending}>{t("organisation.partenaires.fin.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
